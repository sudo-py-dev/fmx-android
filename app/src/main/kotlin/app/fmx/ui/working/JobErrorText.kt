package app.fmx.ui.working

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.fmx.R
import app.fmx.queue.JobError

/**
 * What a failed job says, in words a person can act on, in the phone's
 * language, with the program's own words kept.
 */
@Composable
fun JobError.text(): String =
    when (this) {
        is JobError.NoSpace -> {
            stringResource(R.string.error_no_space, megabytes(missing))
        }

        JobError.FileGone -> {
            stringResource(R.string.error_file_gone)
        }

        JobError.EmptyFile -> {
            stringResource(R.string.error_empty_file)
        }

        is JobError.BadFile -> {
            if (reason.isBlank()) {
                stringResource(R.string.error_bad_file)
            } else {
                stringResource(R.string.error_bad_file_reason, reason)
            }
        }

        is JobError.Plan -> {
            stringResource(R.string.error_plan, error)
        }

        JobError.TooBigForMemory -> {
            stringResource(R.string.error_too_big)
        }

        is JobError.ToolFailed -> {
            stringResource(R.string.error_tool_failed, firstLine(log))
        }

        JobError.NoResult -> {
            stringResource(R.string.error_no_result)
        }

        is JobError.SiteChanged -> {
            stringResource(R.string.error_site_changed)
        }

        JobError.NoInternet -> {
            stringResource(R.string.error_no_internet)
        }

        is JobError.NotSmaller -> {
            stringResource(R.string.error_not_smaller, megabytes(after), megabytes(before))
        }

        is JobError.Unknown -> {
            stringResource(R.string.error_unknown, firstLine(log))
        }
    }

/** The whole story of a failure, for the Copy button. */
fun JobError.details(fallback: String): String =
    when (this) {
        is JobError.ToolFailed -> log
        is JobError.BadFile -> reason.ifBlank { fallback }
        is JobError.Unknown -> log
        else -> fallback
    }

@Composable
private fun firstLine(log: String): String =
    log.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: stringResource(R.string.error_no_reason)

private fun megabytes(bytes: Long): String = "${bytes / (1024 * 1024)} MB"
