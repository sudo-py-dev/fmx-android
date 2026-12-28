package app.fmx.queue

import android.content.Context
import app.fmx.files.CopyResult
import app.fmx.files.Inbox
import app.fmx.files.Kind
import app.fmx.files.Picked
import app.fmx.files.ResultStore
import app.fmx.recipes.PlanException
import app.fmx.recipes.buildPlan
import app.fmx.run.FfmpegRunner
import app.fmx.run.Probe
import app.fmx.run.ProcessRunner
import app.fmx.run.Programs
import app.fmx.run.fitsInMemory
import app.fmx.tools.Input
import app.fmx.tools.MediaInfo
import app.fmx.tools.Tool
import kotlinx.coroutines.CoroutineDispatcher
import java.io.File

/** One media job from the copy to the saved result, with nothing half-done left behind. */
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
        val work = File(context.cacheDir, "work/${spec.id}")
        work.deleteRecursively()
        work.mkdirs()
        try {
            return convert(spec, work, onState)
        } finally {
            work.deleteRecursively()
        }
    }

    private suspend fun convert(
        spec: JobSpec,
        work: File,
        onState: (JobState) -> Unit,
    ): JobState {
        // FFmpeg, FFprobe and yt-dlp are unpacked and their libraries put on the
        // path here: the screens never do it, and without it nothing starts.
        programs.prepare()
        onState(JobState.Copying(null))
        val files = mutableListOf<File>()
        spec.sources.forEach { source ->
            val picked = Picked(source.uri, source.name, source.size, source.mime)
            val copied = inbox.copyIn(picked, spec.id) { share -> onState(JobState.Copying(share)) }
            when (copied) {
                is CopyResult.Copied -> files.add(copied.file)
                is CopyResult.NoSpace -> return JobState.Failed(JobError.NoSpace(copied.missing))
                CopyResult.Gone -> return JobState.Failed(JobError.FileGone)
                CopyResult.Empty -> return JobState.Failed(JobError.EmptyFile)
            }
        }

        val probe = Probe(processRunner, programs)
        val inputs = mutableListOf<Input>()
        for (file in files) {
            val info = probe.inspect(file) ?: return JobState.Failed(JobError.BadFile(probe.lastReason))
            inputs.add(Input(file.path, info))
        }

        val output = File(work, "out").apply { mkdirs() }
        val target = File(output, resultFileName(spec, inputs.firstOrNull()?.info))
        val plan =
            try {
                buildPlan(spec.tool, inputs, target.path, spec.options, fontsDir())
            } catch (e: PlanException) {
                return JobState.Failed(JobError.Plan(e.error))
            }
        if (!fitsInMemory(plan, inputs.first().info)) return JobState.Failed(JobError.TooBigForMemory)

        onState(JobState.Running(null, null))
        val ran =
            FfmpegRunner(processRunner, programs).run(plan, work) { share ->
                onState(JobState.Running(share, null))
            }
        if (ran.exitCode != 0) return JobState.Failed(JobError.ToolFailed(ran.errorTail))
        if (!target.exists() || target.length() == 0L) return JobState.Failed(JobError.NoResult)

        val before = files.sumOf { it.length() }
        if (spec.tool == Tool.Simple.Compress && target.length() >= before && !spec.keepLarger) {
            return JobState.Failed(JobError.NotSmaller(before, target.length()))
        }

        val uri = store.save(target, kindOf(spec.tool), null)
        return JobState.Done(listOf(Result(uri.toString(), target.name, target.length())), before)
    }

    private fun fontsDir(): String? = File(context.filesDir, "fonts").takeIf { it.isDirectory }?.path

    private fun resultFileName(
        spec: JobSpec,
        info: MediaInfo?,
    ): String {
        val base =
            spec.sources
                .firstOrNull()
                ?.name
                ?.substringBeforeLast('.') ?: "result"
        val ext =
            when (val tool = spec.tool) {
                is Tool.ToVideo -> tool.format.ext
                is Tool.ToAudio -> tool.format.ext
                is Tool.ToImage -> tool.format.ext
                is Tool.ToDevice -> "mp4"
                else -> if (info?.hasVideo == true) "mp4" else "mp3"
            }
        return app.fmx.files.resultName(base + ".x", ext)
    }

    private fun kindOf(tool: Tool): Kind =
        when (tool) {
            is Tool.ToAudio -> Kind.Audio
            is Tool.ToImage -> Kind.Picture
            Tool.Simple.RemoveImageMetadata, Tool.Simple.ExtractFrames, Tool.Simple.ThumbnailSheet -> Kind.Picture
            Tool.Simple.Volume, Tool.Simple.AudioMix, Tool.Simple.AudioDenoise, Tool.Simple.TrimSilence,
            Tool.Simple.Karaoke, Tool.Simple.Normalize, Tool.Simple.JoinAudio, Tool.Simple.EditTags,
            Tool.Simple.WaveformVideo,
            -> Kind.Audio
            else -> Kind.Video
        }
}
