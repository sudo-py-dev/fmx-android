package app.fmx.ui.done

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.fmx.R
import app.fmx.queue.Job
import app.fmx.queue.JobState
import app.fmx.queue.Result
import app.fmx.ui.home.toolName
import app.fmx.ui.kit.AppCard
import app.fmx.ui.kit.CheckIcon
import app.fmx.ui.kit.ConvertIcon
import app.fmx.ui.kit.OpenIcon
import app.fmx.ui.kit.ShareIcon
import app.fmx.ui.kit.MainButton
import app.fmx.ui.kit.Page
import app.fmx.ui.kit.SideButton
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Type
import java.util.Locale

/** A finished job: how much smaller it is, and what can be done with it. */
@Composable
fun DoneScreen(
    job: Job,
    onMore: () -> Unit,
) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val state = job.state as? JobState.Done
    val results = state?.results.orEmpty()
    val before = state?.sizeBefore
    Page(title = R.string.done, onBack = onMore, buttons = { MainButton(text = R.string.convert_more, onClick = onMore, icon = { ConvertIcon() }) }) {
        AppCard {
            if (results.isEmpty()) {
                Text(
                    text =
                        job.spec.sources
                            .firstOrNull()
                            ?.name
                            .orEmpty(),
                    color = p.text,
                    fontSize = Type.body,
                )
            }
            results.forEach { result ->
                androidx.compose.foundation.layout.Row(
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(app.fmx.ui.theme.Sizes.tight),
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides p.success,
                    ) { CheckIcon() }
                    androidx.compose.foundation.layout.Column {
                        Text(text = result.name, color = p.text, fontSize = Type.body)
                        Text(text = sizeText(result.size), color = p.textWeak, fontSize = Type.small)
                    }
                }
            }
            Text(text = toolName(job.spec.tool), color = p.textWeak, fontSize = Type.small)
            val sizes = sizeLine(before, results.sumOf { it.size }.takeIf { results.isNotEmpty() })
            if (sizes != null) Text(text = sizes, color = p.textWeak, fontSize = Type.small)
        }
        if (results.isNotEmpty()) {
            SideButton(
                text = R.string.share,
                onClick = { share(context, results) },
                modifier = Modifier.fillMaxWidth(),
                icon = { ShareIcon() },
            )
            SideButton(
                text = R.string.open,
                onClick = { open(context, results.first()) },
                modifier = Modifier.fillMaxWidth(),
                icon = { OpenIcon() },
            )
        }
    }
}

/** Every result, under its real kind, with the read grant riding in the clip. */
private fun share(
    context: Context,
    results: List<Result>,
) {
    val uris = ArrayList(results.map { Uri.parse(it.uri) })
    val send =
        if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.single())
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        }
    send.type = commonMime(results.map { it.name })
    send.clipData = clipOf(context, results)
    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    val chooser = Intent.createChooser(send, context.getString(R.string.share_results))
    runCatching { context.startActivity(chooser) }
        .onFailure { Toast.makeText(context, R.string.no_app_to_share, Toast.LENGTH_LONG).show() }
}

private fun open(
    context: Context,
    result: Result,
) {
    val view =
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(result.uri), mimeForName(result.name))
            clipData = clipOf(context, listOf(result))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    runCatching { context.startActivity(view) }
        .onFailure { Toast.makeText(context, R.string.no_app_to_open, Toast.LENGTH_LONG).show() }
}

private fun clipOf(
    context: Context,
    results: List<Result>,
): ClipData {
    val first = results.first()
    val clip = ClipData.newUri(context.contentResolver, first.name, Uri.parse(first.uri))
    results.drop(1).forEach { clip.addItem(ClipData.Item(Uri.parse(it.uri))) }
    return clip
}

@androidx.compose.runtime.Composable
private fun sizeLine(
    before: Long?,
    after: Long?,
): String? {
    val a = before?.let { sizeText(it) } ?: return null
    val b = after?.let { sizeText(it) } ?: return a
    return stringResource(R.string.size_to_size, a, b)
}

private fun sizeText(bytes: Long): String =
    when {
        bytes >= 1024 * 1024 -> String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024 -> "${bytes / 1024} KB"
        else -> "$bytes B"
    }
