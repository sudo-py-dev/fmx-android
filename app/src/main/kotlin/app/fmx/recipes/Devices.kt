package app.fmx.recipes

import app.fmx.tools.Device
import app.fmx.tools.Input
import app.fmx.tools.Options
import app.fmx.tools.Resolution
import app.fmx.tools.VideoFormat

internal data class DeviceProfile(
    val maxWidth: Int,
    val maxHeight: Int,
    val profile: String,
    val level: String,
    val maxFps: Int?,
    val maxKbps: Int,
    val audioKbps: Int,
)

internal fun Device.profile(): DeviceProfile =
    when (this) {
        Device.Iphone -> DeviceProfile(1920, 1080, "high", "4.1", null, 8000, 160)
        Device.Ipad -> DeviceProfile(2048, 1536, "high", "4.2", null, 10000, 160)
        Device.AndroidPhone -> DeviceProfile(1280, 720, "main", "4.0", 30, 4000, 128)
        Device.AndroidTablet -> DeviceProfile(1920, 1080, "high", "4.1", 30, 6000, 160)
        Device.Psp -> DeviceProfile(480, 272, "main", "3.0", 30, 768, 128)
        Device.PsVita -> DeviceProfile(960, 544, "main", "3.1", 30, 2500, 128)
        Device.Xbox -> DeviceProfile(1920, 1080, "high", "4.1", null, 10000, 192)
        Device.SmartTv -> DeviceProfile(1920, 1080, "high", "4.1", null, 12000, 192)
        Device.Youtube -> DeviceProfile(3840, 2160, "high", "5.1", null, 40000, 192)
        Device.Whatsapp -> DeviceProfile(854, 480, "baseline", "3.1", 30, 1200, 96)
    }

/** MP4 tuned for a device: size box, H.264 profile and level, bitrate and frame-rate caps. */
internal fun toDevice(
    device: Device,
    input: Input,
    output: String,
    opts: Options,
): Plan {
    val profile = device.profile()
    val edit = opts.edit
    edit.crop?.let { checkRect(it, input.info) }
    val (args, expected, watermark) = conversionInputs(input, edit, opts)
    // The device box replaces the resolution choice.
    val boxed = opts.copy(resolution = Resolution.Original)
    val filters =
        VideoGraph
            .of(
                VideoFormat.Mp4,
                boxed,
                edit,
                input.info,
                listOf(fitFilter(profile.maxWidth, profile.maxHeight)),
                watermark,
                null,
            ).args()
    val kbps = profile.maxKbps
    val codec =
        mutableListOf(
            "-c:v",
            "libx264",
            "-preset",
            "faster",
            "-profile:v",
            profile.profile,
            "-level",
            profile.level,
            "-crf",
            opts.quality.pick("19", "23", "27"),
            "-maxrate",
            "${kbps}k",
            "-bufsize",
            "${kbps * 2}k",
            "-pix_fmt",
            "yuv420p",
        )
    val cap = profile.maxFps
    val fps = input.info.fps
    if (cap != null && fps != null && fps > cap + 0.5) codec.addAll(listOf("-r", cap.toString()))
    return args
        .extend(filters)
        .extend(codec)
        .extend(listOf("-c:a", "aac", "-b:a", "${profile.audioKbps}k", "-ac", "2", "-movflags", "+faststart"))
        .output(output)
        .expect(expected)
}
