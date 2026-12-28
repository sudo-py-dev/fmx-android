package app.fmx

import android.content.ContentResolver
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fmx.queue.Source
import app.fmx.ui.FmxViewModel
import app.fmx.ui.Screen
import app.fmx.ui.choose.ChooseScreen
import app.fmx.ui.done.DoneScreen
import app.fmx.ui.home.HomeScreen
import app.fmx.ui.options.OptionsScreen
import app.fmx.ui.theme.FmxTheme
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.working.WorkingScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Full screen, with the bars drawn over the app and their icons readable
        // in either theme, as a modern Android app does.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM),
        )
        setContent {
            FmxTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = LocalPalette.current.panel) {
                    Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) { Fmx() }
                }
            }
        }
    }

    private companion object {
        val LIGHT_SCRIM = Color.argb(0xE6, 0xFA, 0xFA, 0xFB)
        val DARK_SCRIM = Color.argb(0x80, 0x22, 0x22, 0x26)
    }
}

@Composable
private fun Fmx() {
    val context = LocalContext.current
    val model: FmxViewModel = viewModel()
    val screen by model.screen.collectAsStateWithLifecycle()
    val files by model.files.collectAsStateWithLifecycle()
    val tool by model.tool.collectAsStateWithLifecycle()
    val options by model.options.collectAsStateWithLifecycle()
    val finished by model.finished.collectAsStateWithLifecycle()
    val dark = isSystemInDarkTheme()

    // Back goes one screen back and never leaves from an inner screen.
    BackHandler(enabled = model.canGoBack) { model.back() }

    when (screen) {
        Screen.Home ->
            HomeScreen(
                onPicked = { uris -> model.picked(uris.map { sourceOf(context.contentResolver, it) }) },
                onTool = { tool -> model.chooseTool(tool) },
            )
        Screen.Choose ->
            ChooseScreen(files = files, onTool = { tool -> model.chooseTool(tool) }, onBack = { model.back() })
        Screen.Options ->
            OptionsScreen(
                tool = tool ?: return,
                options = options,
                onOptions = { model.setOptions(it) },
                onStart = { model.start() },
                onBack = { model.back() },
            )
        Screen.Working ->
            WorkingScreen(queue = model.queue, onBack = { model.back() }, dark = dark)
        Screen.Done ->
            finished?.let { DoneScreen(job = it, onMore = { model.back() }) }
    }
}

/** What a picked file is called, how big it is, and what kind it is. */
private fun sourceOf(
    resolver: ContentResolver,
    uri: String,
): Source {
    val parsed = Uri.parse(uri)
    var name = uri.substringAfterLast('/')
    var size: Long? = null
    runCatching {
        resolver
            .query(parsed, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    name = cursor.getString(0) ?: name
                    if (!cursor.isNull(1)) size = cursor.getLong(1)
                }
            }
    }
    return Source(uri = uri, name = name, size = size, mime = resolver.getType(parsed))
}
