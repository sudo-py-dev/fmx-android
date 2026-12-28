package app.fmx.ui.working

import app.fmx.queue.JobError

/**
 * What a failed job says, in words a person can act on, with the program's own
 * words kept: a phone that says "Failed" and nothing else cannot be helped.
 */
fun JobError.text(): String =
    when (this) {
        is JobError.NoSpace -> "Not enough room: ${megabytes(missing)} more is needed."
        JobError.FileGone -> "The file is gone. It was moved or deleted before FMX could read it."
        JobError.EmptyFile -> "The file is empty."
        is JobError.BadFile ->
            if (reason.isBlank()) {
                "FMX could not read this file: it is damaged, or not the kind of file it says it is."
            } else {
                "FMX could not read this file. $reason"
            }
        is JobError.Plan -> "FMX cannot do this to this file: $error."
        JobError.TooBigForMemory -> "This file is too big to do in memory. Try a smaller one, or Smaller."
        is JobError.ToolFailed -> "FFmpeg stopped: ${firstLine(log)}"
        JobError.NoResult -> "FFmpeg finished but wrote no file."
        is JobError.SiteChanged -> "The site changed and the download could not be read."
        JobError.NoInternet -> "No internet."
        is JobError.NotSmaller -> "The result is ${megabytes(
            after,
        )} and the file was ${megabytes(before)}: no smaller. Try a lower target size."
        is JobError.Unknown -> "Something went wrong: ${firstLine(log)}"
    }

/** The whole story of a failure, for the Copy button. */
fun JobError.details(): String =
    when (this) {
        is JobError.ToolFailed -> log
        is JobError.BadFile -> reason.ifBlank { text() }
        is JobError.Unknown -> log
        else -> text()
    }

private fun firstLine(log: String): String = log.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: "no reason given"

private fun megabytes(bytes: Long): String = "${bytes / (1024 * 1024)} MB"
