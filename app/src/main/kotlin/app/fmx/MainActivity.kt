package app.fmx

import android.content.ContentResolver
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.fmx.queue.JobSpec
import app.fmx.queue.Source
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.ui.choose.ChooseScreen
import app.fmx.ui.home.HomeScreen
import app.fmx.ui.theme.FmxTheme
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.working.WorkingScreen
import app.fmx.work.QueueService
import app.fmx.work.fmxApp
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FmxTheme {
                Surface(
                    modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
                    color = LocalPalette.current.panel,
                ) { Fmx() }
            }
        }
    }
}

@Composable
private fun Fmx() {
    val context = LocalContext.current
    val app = context.fmxApp()
    var files by remember { mutableStateOf<List<Source>>(emptyList()) }
    var working by remember { mutableStateOf(false) }

    fun start(tool: Tool) {
        val spec =
            JobSpec(
                id = UUID.randomUUID().toString(),
                tool = tool,
                sources = files,
                options = Options(),
            )
        app.queue.add(listOf(spec))
        QueueService.start(context)
        working = true
    }

    when {
        working ->
            WorkingScreen(
                queue = app.queue,
                onBack = {
                    working = false
                    files = emptyList()
                },
            )
        files.isEmpty() ->
            HomeScreen(
                onPicked = { uris -> files = uris.map { sourceOf(context.contentResolver, it) } },
                onTool = { tool -> start(tool) },
                onPasteLink = {},
            )
        else ->
            ChooseScreen(
                files = files,
                onTool = { tool -> start(tool) },
                onBack = { files = emptyList() },
            )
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
