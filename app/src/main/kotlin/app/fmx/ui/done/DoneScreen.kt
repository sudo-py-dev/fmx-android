package app.fmx.ui.done

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.fmx.R
import app.fmx.queue.Job
import app.fmx.queue.JobState
import app.fmx.ui.home.toolName
import app.fmx.ui.kit.AppCard
import app.fmx.ui.kit.MainButton
import app.fmx.ui.kit.Page
import app.fmx.ui.kit.SideButton
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Type

/** A finished job: how much smaller it is, and what can be done with it. */
@Composable
fun DoneScreen(
    job: Job,
    onMore: () -> Unit,
) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val state = job.state as? JobState.Done
    val result = state?.results?.firstOrNull()
    val before = state?.sizeBefore
    Page(title = R.string.done, onBack = onMore, buttons = { MainButton(text = R.string.convert_more, onClick = onMore) }) {
        AppCard {
            Text(
                text =
                    result?.name ?: job.spec.sources
                        .firstOrNull()
                        ?.name
                        .orEmpty(),
                color = p.text,
                fontSize = Type.body,
            )
            Text(text = toolName(job.spec.tool), color = p.textWeak, fontSize = Type.small)
            val sizes = sizeLine(before, result?.size)
            if (sizes != null) Text(text = sizes, color = p.textWeak, fontSize = Type.small)
        }
        if (result != null) {
            val uri = Uri.parse(result.uri)
            SideButton(
                text = R.string.share,
                onClick = {
                    val send =
                        Intent(Intent.ACTION_SEND).apply {
                            type = "application/octet-stream"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    context.startActivity(Intent.createChooser(send, null))
                },
                modifier = Modifier.fillMaxWidth(),
            )
            SideButton(
                text = R.string.open,
                onClick = {
                    val view =
                        Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/octet-stream")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    runCatching { context.startActivity(view) }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun sizeLine(
    before: Long?,
    after: Long?,
): String? {
    val a = before?.let { megabytes(it) } ?: return null
    val b = after?.let { megabytes(it) } ?: return a
    return "$a to $b"
}

private fun megabytes(bytes: Long): String = "${bytes / (1024 * 1024)} MB"
