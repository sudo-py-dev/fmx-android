package app.fmx.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.fmx.queue.JobSpec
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

/** Where the person is: the way in, the files they picked, or the work going on. */
enum class Screen { Home, Choose, Options, Working, Done }

/**
 * What the screens hold, kept where turning the phone does not lose it, and
 * written into the saved state so Android can bring the app back as it was.
 */
class FmxViewModel(
    application: Application,
    private val saved: SavedStateHandle,
) : AndroidViewModel(application) {
    private val app = application.fmxApp()

    private val _screen = MutableStateFlow(screenOf(saved[KEY_SCREEN]))
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _files = MutableStateFlow(filesOf(saved[KEY_FILES]))
    val files: StateFlow<List<Source>> = _files.asStateFlow()

    val queue get() = app.queue

    private val _tool = MutableStateFlow<Tool?>(null)
    val tool: StateFlow<Tool?> = _tool.asStateFlow()

    private val _options = MutableStateFlow(Options())
    val options: StateFlow<Options> = _options.asStateFlow()

    private val _finished = MutableStateFlow<app.fmx.queue.Job?>(null)
    val finished: StateFlow<app.fmx.queue.Job?> = _finished.asStateFlow()

    private var watching: kotlinx.coroutines.Job? = null

    /** True when there is a screen to go back to, so back never closes the app from one. */
    val canGoBack: Boolean get() = _screen.value != Screen.Home

    fun picked(sources: List<Source>) {
        if (sources.isEmpty()) return
        _files.value = sources
        go(Screen.Choose)
    }

    fun chooseTool(tool: Tool) {
        if (_files.value.isEmpty()) return
        _tool.value = tool
        go(Screen.Options)
    }

    fun setOptions(options: Options) {
        _options.value = options
    }

    /** Starts the tool with the options on screen, and follows the job to its end. */
    fun start() {
        val tool = _tool.value ?: return
        val sources = _files.value
        if (sources.isEmpty()) return
        val id = UUID.randomUUID().toString()
        app.queue.add(listOf(JobSpec(id = id, tool = tool, sources = sources, options = _options.value)))
        QueueService.start(getApplication())
        go(Screen.Working)
        watching?.cancel()
        watching =
            viewModelScope.launch {
                app.queue.jobsFlow.collect { jobs ->
                    val job = jobs.firstOrNull { it.spec.id == id } ?: return@collect
                    val state = job.state
                    if (state is app.fmx.queue.JobState.Done || state is app.fmx.queue.JobState.Failed) {
                        _finished.value = job
                        if (_screen.value == Screen.Working) go(Screen.Done)
                    }
                }
            }
    }

    fun back() {
        when (_screen.value) {
            Screen.Working, Screen.Done -> {
                _files.value = emptyList()
                _finished.value = null
                go(Screen.Home)
            }
            Screen.Options -> {
                _tool.value = null
                go(Screen.Choose)
            }
            Screen.Choose -> {
                _files.value = emptyList()
                go(Screen.Home)
            }
            Screen.Home -> Unit
        }
    }

    private fun go(screen: Screen) {
        _screen.value = screen
        saved[KEY_SCREEN] = screen.name
        saved[KEY_FILES] = _files.value.map { "${it.uri}\u001F${it.name}\u001F${it.size ?: -1}\u001F${it.mime ?: ""}" }
    }

    private fun screenOf(text: String?): Screen = Screen.entries.firstOrNull { it.name == text } ?: Screen.Home

    private fun filesOf(saved: List<String>?): List<Source> =
        saved.orEmpty().mapNotNull { line ->
            val parts = line.split('\u001F')
            if (parts.size < 4) return@mapNotNull null
            Source(
                uri = parts[0],
                name = parts[1],
                size = parts[2].toLongOrNull()?.takeIf { it >= 0 },
                mime = parts[3].ifEmpty { null },
            )
        }

    private companion object {
        const val KEY_SCREEN = "screen"
        const val KEY_FILES = "files"
    }
}
