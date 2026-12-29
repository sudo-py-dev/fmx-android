package app.fmx.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.fmx.R
import app.fmx.files.CopyResult
import app.fmx.queue.Job
import app.fmx.queue.JobSpec
import app.fmx.queue.JobState
import app.fmx.queue.Source
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.work.QueueService
import app.fmx.work.fmxApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/** Screen state, saved so Android can bring the app back as it was. */
class FmxViewModel(
    application: Application,
    private val saved: SavedStateHandle,
) : AndroidViewModel(application) {
    private val app = application.fmxApp()

    private val _files = MutableStateFlow(filesOfText(saved[SavedKeys.KEY_FILES]))
    val files: StateFlow<List<Source>> = _files.asStateFlow()

    private val _tool = MutableStateFlow(toolOfText(saved[SavedKeys.KEY_TOOL]))
    val tool: StateFlow<Tool?> = _tool.asStateFlow()

    private val _options = MutableStateFlow(optionsOfText(saved[SavedKeys.KEY_OPTIONS]))
    val options: StateFlow<Options> = _options.asStateFlow()

    private val _finished = MutableStateFlow<Job?>(null)
    val finished: StateFlow<Job?> = _finished.asStateFlow()

    private val _failed = MutableStateFlow<Job?>(null)
    val failed: StateFlow<Job?> = _failed.asStateFlow()

    private val _link = MutableStateFlow<LinkInfo?>(null)
    val link: StateFlow<LinkInfo?> = _link.asStateFlow()

    private val _message = MutableStateFlow<Int?>(null)
    val message: StateFlow<Int?> = _message.asStateFlow()

    private var pendingTool: Tool? = toolOfText(saved[SavedKeys.KEY_PENDING])
    private var finishedId: String? = saved[SavedKeys.KEY_FINISHED]
    private var watchId: String? = saved[SavedKeys.KEY_WATCH]

    private val _screen =
        MutableStateFlow(
            repairedScreen(
                screen = screenOfText(saved[SavedKeys.KEY_SCREEN]),
                hasFiles = _files.value.isNotEmpty(),
                hasTool = _tool.value != null,
                hasFinishedId = finishedId != null,
            ),
        )
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    val queue get() = app.queue
    internal val inbox get() = app.inbox
    internal val scope get() = viewModelScope

    val canGoBack: Boolean get() = _screen.value != Screen.Home

    init {
        viewModelScope.launch { app.queue.jobsFlow.collect { jobs -> onJobs(jobs) } }
    }

    fun picked(sources: List<Source>) {
        if (sources.isEmpty()) return
        _files.value = sources
        val pending = pendingTool
        pendingTool = null
        if (pending != null && toolFits(pending, sources)) {
            _tool.value = pending
            go(Screen.Options)
        } else {
            go(Screen.Choose)
        }
    }

    /** Files shared in are copied at receipt: the grant that came with them dies soon. */
    fun shared(uris: List<String>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val batch = "share-" + UUID.randomUUID()
            val copied =
                uris.mapNotNull { text ->
                    val picked = app.inbox.describe(Uri.parse(text))
                    val result = runCatching { app.inbox.copyIn(picked, batch) {} }.getOrNull()
                    val file = (result as? CopyResult.Copied)?.file ?: return@mapNotNull null
                    Source(
                        uri = Uri.fromFile(file).toString(),
                        name = picked.name,
                        size = file.length(),
                        mime = picked.mime,
                    )
                }
            when {
                copied.isEmpty() -> {
                    showMessage(R.string.share_failed)
                }

                copied.size < uris.size -> {
                    showMessage(R.string.share_some_failed)
                    picked(copied)
                }

                else -> {
                    picked(copied)
                }
            }
        }
    }

    fun chooseTool(tool: Tool) {
        if (_files.value.isEmpty()) return
        _tool.value = tool
        go(Screen.Options)
    }

    /** A Home tile before files: remember the tool, ask for the picker (true). */
    fun requestTool(tool: Tool): Boolean {
        if (_files.value.isNotEmpty()) {
            chooseTool(tool)
            return false
        }
        pendingTool = tool
        persist()
        return true
    }

    fun pickCancelled() {
        pendingTool = null
        persist()
    }

    fun setOptions(options: Options) {
        _options.value = options
        persist()
    }

    /** Starts the tool with the options on screen, and follows the job to its end. */
    fun start() {
        if (_screen.value == Screen.Working) return
        val tool = _tool.value ?: return
        val sources = _files.value
        if (sources.isEmpty()) return
        val id = UUID.randomUUID().toString()
        watchId = id
        _finished.value = null
        _failed.value = null
        finishedId = null
        app.queue.add(listOf(JobSpec(id = id, tool = tool, sources = sources, options = _options.value)))
        QueueService.start(getApplication())
        go(Screen.Working)
    }

    fun retry(id: String) {
        watchId = id
        _failed.value = null
        app.queue.retry(id)
        QueueService.start(getApplication())
        go(Screen.Working)
    }

    /** A notification tap: Working while work runs, Done for the ready result. */
    fun openRoute(route: String?) {
        when (screenForRoute(route)) {
            Screen.Working -> {
                go(Screen.Working)
            }

            Screen.Done -> {
                val done = app.queue.snapshot().lastOrNull { it.state is JobState.Done }
                if (done != null) {
                    _finished.value = done
                    finishedId = done.spec.id
                    go(Screen.Done)
                } else {
                    go(Screen.Working)
                }
            }

            else -> {
                Unit
            }
        }
    }

    fun showMessage(text: Int) {
        _message.value = text
    }

    fun openSettings() = go(Screen.Settings)

    /** A shared link: shown with its state, never silently downloaded. */
    fun openLink(info: LinkInfo) {
        _link.value = info
        go(Screen.Link)
    }

    fun clearMessage() {
        _message.value = null
    }

    fun back() {
        when (_screen.value) {
            Screen.Working, Screen.Done -> {
                _files.value = emptyList()
                _finished.value = null
                _failed.value = null
                finishedId = null
                watchId = null
                go(Screen.Home)
            }

            Screen.Options -> {
                _tool.value = null
                go(if (_files.value.isEmpty()) Screen.Home else Screen.Choose)
            }

            Screen.Choose -> {
                _files.value = emptyList()
                pendingTool = null
                go(Screen.Home)
            }

            Screen.Settings, Screen.Link -> {
                go(Screen.Home)
            }

            Screen.Home -> {
                Unit
            }
        }
    }

    private fun onJobs(jobs: List<Job>) {
        val watched = jobs.firstOrNull { it.spec.id == watchId }
        if (watched != null) {
            when (watchRoute(watched.state)) {
                WatchRoute.Done -> {
                    _finished.value = watched
                    finishedId = watched.spec.id
                    if (_screen.value == Screen.Working) go(Screen.Done) else persist()
                }

                WatchRoute.Failed -> {
                    _failed.value = watched
                    // The error and its Retry live on Working; never the Done screen.
                    if (_screen.value == Screen.Done) go(Screen.Working) else persist()
                }

                WatchRoute.Stay -> {
                    Unit
                }
            }
            return
        }
        val restored = jobs.firstOrNull { it.spec.id == finishedId }
        when {
            restored?.state is JobState.Done -> {
                _finished.value = restored
            }

            restored?.state is JobState.Failed -> {
                _failed.value = restored
                if (_screen.value == Screen.Done) go(Screen.Working)
            }

            finishedId != null && jobs.isNotEmpty() && _screen.value == Screen.Done -> {
                go(Screen.Home)
            }
        }
    }

    private fun go(screen: Screen) {
        _screen.value = screen
        persist()
    }

    private fun persist() {
        saved[SavedKeys.KEY_SCREEN] = _screen.value.name
        saved[SavedKeys.KEY_FILES] = _files.value.map { "${it.uri}\u001F${it.name}\u001F${it.size ?: -1}\u001F${it.mime ?: ""}" }
        saved[SavedKeys.KEY_TOOL] = toolToText(_tool.value)
        saved[SavedKeys.KEY_PENDING] = toolToText(pendingTool)
        saved[SavedKeys.KEY_OPTIONS] = optionsToText(_options.value)
        saved[SavedKeys.KEY_FINISHED] = finishedId
        saved[SavedKeys.KEY_WATCH] = watchId
    }
}
