package app.fmx.tools

/** The container a video becomes. The names are the PC's, so the answer key decodes. */
enum class VideoFormat(
    val ext: String,
) {
    Mp4("mp4"),
    Mp4Hevc("mp4"),
    Mkv("mkv"),
    Webm("webm"),
    Mov("mov"),
    Avi("avi"),
    Flv("flv"),
    Wmv("wmv"),
    Mpg("mpg"),
    Vob("vob"),
    Ts("ts"),
    Ogv("ogv"),
    ThreeGp("3gp"),
    Swf("swf"),
    Gif("gif"),
    Webp("webp"),
}

/**
 * The desktop's twenty, minus APE: FFmpeg cannot write Monkey's Audio, so the
 * PC encodes a WAV and hands it to the external `mac` program afterwards.
 * Without that program a `.ape` file would be a WAV with the wrong name, so
 * Android does not offer the format at all.
 */
enum class AudioFormat(
    val ext: String,
) {
    Mp3("mp3"),
    Aac("aac"),
    M4a("m4a"),
    M4r("m4r"),
    Flac("flac"),
    Wav("wav"),
    Ogg("ogg"),
    Opus("opus"),
    Wma("wma"),
    Aiff("aiff"),
    Ac3("ac3"),
    Mp2("mp2"),
    Wv("wv"),
    Mka("mka"),
    Mmf("mmf"),
    Amr("amr"),
    Alac("m4a"),
    Caf("caf"),
    Au("au"),
}

/** The desktop's fifteen, in the desktop's order. JXL is listed but not offered: no libjxl encoder. */
enum class ImageFormat(
    val ext: String,
) {
    Png("png"),
    Jpeg("jpg"),
    Webp("webp"),
    Bmp("bmp"),
    Tiff("tiff"),
    Gif("gif"),
    Ico("ico"),
    Tga("tga"),
    Qoi("qoi"),
    Avif("avif"),
    Jxl("jxl"),
    Pcx("pcx"),
    Ppm("ppm"),
    Pgm("pgm"),
    Pam("pam"),
}
