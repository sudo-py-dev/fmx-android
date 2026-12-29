package app.fmx.ui.working

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fmx.R
import app.fmx.queue.Job
import app.fmx.queue.JobState
import app.fmx.queue.Queue
import app.fmx.ui.home.toolName
import app.fmx.ui.kit.AlertIcon
import app.fmx.ui.kit.AppCard
import app.fmx.ui.kit.CheckIcon
import app.fmx.ui.kit.CopyIcon
import app.fmx.ui.kit.RetryIcon
import app.fmx.ui.kit.StopIcon
import app.fmx.ui.kit.ConversionView
import app.fmx.ui.kit.Page
import app.fmx.ui.kit.SideButton
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Type

/** What the queue is doing, and what went wrong when something did. */
@Composable
fun WorkingScreen(
    queue: Queue,
    onBack: () -> Unit,
    onRetry: (String) -> Unit,
    dark: Boolean,
) {
    val jobs by queue.jobsFlow.collectAsStateWithLifecycle()
    val p = LocalPalette.current
    val open = jobs.filterNot { it.isFinished() }
    val front = open.firstOrNull()
    val waiting = (open.size - 1).coerceAtLeast(0)
    Page(title = R.string.converting, onBack = onBack) {
        if (jobs.isEmpty()) {
            AppCard {
                androidx.compose.foundation.layout.Row(
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(app.fmx.ui.theme.Sizes.tight),
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides p.textWeak,
                    ) { CheckIcon() }
                    Text(text = stringResource(R.string.nothing_working), color = p.textWeak, fontSize = Type.small)
                }
            }
        }
        if (front != null) {
            AppCard {
                ConversionView(
                    from = front.name(),
                    to = toolName(front.spec.tool),
                    progress = front.progress(),
                    sizeBefore =
                        front.spec.sources
                            .firstOrNull()
                            ?.size,
                    sizeNow = null,
                    isStill = false,
                )
            }
            SideButton(text = R.string.stop, onClick = { queue.stop(front.spec.id) }, modifier = Modifier.fillMaxWidth(), icon = { StopIcon() })
            if (waiting > 0) {
                Text(text = stringResource(R.string.more_waiting, waiting), color = p.textWeak, fontSize = Type.small)
            }
        }
        jobs.filter { it.isFinished() }.forEach { job ->
            AppCard {
                Text(text = job.name(), color = p.text, fontSize = Type.body)
                Text(text = toolName(job.spec.tool), color = p.textWeak, fontSize = Type.small)
                when (val state = job.state) {
                    is JobState.Done -> {
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(app.fmx.ui.theme.Sizes.tight / 2),
                        ) {
                            androidx.compose.runtime.CompositionLocalProvider(
                                androidx.compose.material3.LocalContentColor provides p.success,
                            ) { CheckIcon() }
                            Text(text = stringResource(R.string.done), color = p.success, fontSize = Type.small)
                        }
                    }

                    is JobState.Failed -> {
                        FailedBlock(job, state.error, onRetry)
                    }

                    else -> {
                        Text(text = stringResource(R.string.stopped), color = p.textWeak, fontSize = Type.small)
                    }
                }
            }
        }
    }
}

/** The reason in full, and a button that puts it on the clipboard. */
@Composable
private fun FailedBlock(
    job: Job,
    error: app.fmx.queue.JobError,
    onRetry: (String) -> Unit,
) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val text = error.text()
    val report = "${job.name()} · ${toolName(job.spec.tool)}\n$text\n\n${error.details(text)}"
    androidx.compose.foundation.layout.Row(
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(app.fmx.ui.theme.Sizes.tight / 2),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides p.danger,
        ) { AlertIcon() }
        Text(text = stringResource(R.string.failed), color = p.danger, fontSize = Type.small)
    }
    Text(text = text, color = p.danger, fontSize = Type.small)
    SideButton(
        text = R.string.try_again,
        onClick = { onRetry(job.spec.id) },
        modifier = Modifier.fillMaxWidth(),
        icon = { RetryIcon() },
    )
    SideButton(
        text = R.string.copy_the_reason,
        onClick = { copy(context, report) },
        modifier = Modifier.fillMaxWidth(),
        icon = { CopyIcon() },
    )
}

private fun copy(
    context: Context,
    text: String,
) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("FMX", text))
}

private fun Job.name(): String = spec.sources.firstOrNull()?.name ?: ""

private fun Job.isFinished(): Boolean = state is JobState.Done || state is JobState.Failed || state is JobState.Stopped

private fun Job.progress(): Float? =
    when (val s = state) {
        is JobState.Running -> s.progress
        is JobState.Copying -> s.progress
        else -> null
    }
