package app.fmx.ui.working

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fmx.R
import app.fmx.queue.Job
import app.fmx.queue.JobState
import app.fmx.queue.Queue
import app.fmx.ui.home.toolName
import app.fmx.ui.kit.AppCard
import app.fmx.ui.kit.ConversionView
import app.fmx.ui.kit.Page
import app.fmx.ui.kit.SideButton
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Type

/** What the queue is doing, one job in front and the rest waiting behind it. */
@Composable
fun WorkingScreen(
    queue: Queue,
    onBack: () -> Unit,
) {
    val jobs by queue.jobsFlow.collectAsStateWithLifecycle()
    val p = LocalPalette.current
    val open = jobs.filterNot { it.isFinished() }
    val front = open.firstOrNull()
    val waiting = (open.size - 1).coerceAtLeast(0)
    Page(title = R.string.converting, onBack = onBack) {
        if (front != null) {
            AppCard {
                ConversionView(
                    from =
                        front.spec.sources
                            .firstOrNull()
                            ?.name ?: "",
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
            SideButton(text = R.string.stop, onClick = { queue.stop(front.spec.id) }, modifier = Modifier.fillMaxWidth())
            if (waiting > 0) {
                Text(
                    text = stringResource(R.string.more_waiting, waiting),
                    color = p.textWeak,
                    fontSize = Type.small,
                )
            }
        }
        jobs.filter { it.isFinished() }.forEach { job ->
            AppCard {
                Text(
                    text =
                        job.spec.sources
                            .firstOrNull()
                            ?.name ?: "",
                    color = p.text,
                    fontSize = Type.body,
                )
                Text(
                    text =
                        when (job.state) {
                            is JobState.Done -> stringResource(R.string.done)
                            is JobState.Failed -> stringResource(R.string.failed)
                            else -> stringResource(R.string.stop)
                        },
                    color = if (job.state is JobState.Done) p.success else p.textWeak,
                    fontSize = Type.small,
                )
            }
        }
    }
}

private fun Job.isFinished(): Boolean = state is JobState.Done || state is JobState.Failed || state is JobState.Stopped

private fun Job.progress(): Float? =
    when (val s = state) {
        is JobState.Running -> s.progress
        is JobState.Copying -> s.progress
        else -> null
    }
