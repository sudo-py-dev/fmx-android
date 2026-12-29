package app.fmx.queue

import android.content.Context
import app.fmx.files.CopyResult
import app.fmx.files.Inbox
import app.fmx.files.Kind
import app.fmx.files.Picked
import app.fmx.files.ResultStore
import app.fmx.files.resultName
import app.fmx.recipes.PlanException
import app.fmx.recipes.ResultKind
import app.fmx.recipes.ResultShape
import app.fmx.recipes.buildPlan
import app.fmx.recipes.resultShape
import app.fmx.run.FfmpegRunner
import app.fmx.run.Probe
import app.fmx.run.ProcessRunner
import app.fmx.run.Programs
import app.fmx.run.fitsInMemory
import app.fmx.tools.Input
import app.fmx.tools.Tool
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File

/**
 * One media job from the copy to the saved results, with nothing half-done
 * left behind: the work folder and the inbox copies go when the job ends,
 * however it ends. Work lives in filesDir, which Android does not purge
 * under a running conversion the way it may purge the cache.
 */
class MediaJobRunner(
    private val context: Context,
    private val programs: Programs,
    private val inbox: Inbox,
    private val store: ResultStore,
    private val processRunner: ProcessRunner,
    private val io: CoroutineDispatcher,
) : JobRunner {
    override suspend fun run(
        spec: JobSpec,
        onState: (JobState) -> Unit,
    ): JobState {
        val work = File(context.filesDir, "work/${spec.id}")
        work.deleteRecursively()
        work.mkdirs()
        try {
            return convert(spec, work, onState)
        } finally {
            work.deleteRecursively()
            inbox.clear(spec.id)
        }
    }

    private suspend fun convert(
        spec: JobSpec,
        work: File,
        onState: (JobState) -> Unit,
    ): JobState {
        if (spec.sources.isEmpty()) return JobState.Failed(JobError.EmptyFile)
        // FFmpeg, FFprobe and yt-dlp are unpacked and their libraries put on the
        // path here: the screens never do it, and without it nothing starts.
        programs.prepare()
        onState(JobState.Copying(null))
        val files = copySources(spec, onState)
        if (files is CopyOutcome.Failed) return JobState.Failed(files.error)
        val copied = (files as CopyOutcome.Copied).files

        val probe = Probe(processRunner, programs)
        val inputs = mutableListOf<Input>()
        for (file in copied) {
            val info = probe.inspect(file) ?: return JobState.Failed(JobError.BadFile(probe.lastReason))
            inputs.add(Input(file.path, info))
        }

        val shape = resultShape(spec.tool, inputs, spec.options)
        val output = File(work, "out").apply { mkdirs() }
        val base = baseName(spec)
        // A many-files tool is handed the folder itself; its recipe names
        // the parts inside it. A one-file tool is handed its file.
        val target = if (shape.many) output else File(output, resultName("$base.x", shape.ext))
        val plan =
            try {
                buildPlan(spec.tool, inputs, target.path, spec.options, fontsDir())
            } catch (e: PlanException) {
                return JobState.Failed(JobError.Plan(e.error))
            }
        val first = inputs.firstOrNull()
        if (first != null && !fitsInMemory(plan, first.info)) {
            return JobState.Failed(JobError.TooBigForMemory)
        }

        onState(JobState.Running(null, null))
        val ran =
            FfmpegRunner(processRunner, programs).run(plan, work) { share ->
                onState(JobState.Running(share, null))
            }
        currentCoroutineContext().ensureActive()
        if (ran.exitCode != 0) return JobState.Failed(JobError.ToolFailed(ran.errorTail))

        val made =
            if (shape.many) {
                output
                    .listFiles()
                    ?.filter { it.isFile && it.length() > 0 }
                    ?.sortedBy { it.name }
                    ?: emptyList()
            } else {
                listOf(target).filter { it.isFile && it.length() > 0 }
            }
        if (made.isEmpty()) return JobState.Failed(JobError.NoResult)

        val before = copied.sumOf { it.length() }
        if (spec.tool == Tool.Simple.Compress && made.first().length() >= before && !spec.keepLarger) {
            return JobState.Failed(JobError.NotSmaller(before, made.first().length()))
        }

        val results = saveAll(made, shape, base)
        return JobState.Done(results, before)
    }

    /** Every made file saved under the source's name; a cancel stops between files. */
    private suspend fun saveAll(
        made: List<File>,
        shape: ResultShape,
        base: String,
    ): List<Result> {
        val kind =
            when (shape.kind) {
                ResultKind.Video -> Kind.Video
                ResultKind.Audio -> Kind.Audio
                ResultKind.Picture -> Kind.Picture
                ResultKind.Document -> Kind.Download
            }
        val results = mutableListOf<Result>()
        made.forEach { file ->
            currentCoroutineContext().ensureActive()
            val named =
                if (shape.many) {
                    // part_001 / frame_00001 keeps its order after the name.
                    File(file.parentFile, resultName("${base}_${file.nameWithoutExtension}.x", shape.ext))
                        .takeIf { named -> named == file || file.renameTo(named) } ?: file
                } else {
                    file
                }
            val uri = store.save(named, kind, null)
            results.add(Result(uri.toString(), named.name, named.length()))
        }
        return results
    }

    private sealed interface CopyOutcome {
        data class Copied(
            val files: List<File>,
        ) : CopyOutcome

        data class Failed(
            val error: JobError,
        ) : CopyOutcome
    }

    /**
     * Copies every source in. Progress is over all of them together, by size
     * when sizes are known and by count when they are not, so it never jumps
     * back at the next file and never passes the whole.
     */
    private suspend fun copySources(
        spec: JobSpec,
        onState: (JobState) -> Unit,
    ): CopyOutcome {
        val files = mutableListOf<File>()
        val sizes = spec.sources.map { it.size?.takeIf { size -> size > 0 } }
        val total = if (sizes.all { it != null }) sizes.sumOf { it ?: 0L } else null
        var doneBytes = 0L
        spec.sources.forEachIndexed { index, source ->
            val picked = Picked(source.uri, source.name, source.size, source.mime)
            val copied =
                inbox.copyIn(picked, spec.id) { share ->
                    val part = share?.coerceIn(0f, 1f)
                    val overall =
                        when {
                            total != null && part != null -> {
                                ((doneBytes + part * (sizes[index] ?: 0L)) / total).toFloat()
                            }

                            part != null -> {
                                (index + part) / spec.sources.size
                            }

                            else -> {
                                null
                            }
                        }
                    onState(JobState.Copying(overall?.coerceIn(0f, 1f)))
                }
            when (copied) {
                is CopyResult.Copied -> {
                    files.add(copied.file)
                    doneBytes += sizes[index] ?: copied.file.length()
                }

                is CopyResult.NoSpace -> {
                    return CopyOutcome.Failed(JobError.NoSpace(copied.missing))
                }

                CopyResult.Gone -> {
                    return CopyOutcome.Failed(JobError.FileGone)
                }

                CopyResult.Empty -> {
                    return CopyOutcome.Failed(JobError.EmptyFile)
                }
            }
        }
        return CopyOutcome.Copied(files)
    }

    private fun baseName(spec: JobSpec): String =
        spec.sources
            .firstOrNull()
            ?.name
            ?.substringBeforeLast('.')
            ?.ifBlank { null } ?: "result"

    private fun fontsDir(): String? = File(context.filesDir, "fonts").takeIf { it.isDirectory }?.path
}
