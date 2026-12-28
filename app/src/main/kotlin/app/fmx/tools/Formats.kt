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

enum class ImageFormat(
    val ext: String,
) {
    Png("png"),
    Jpeg("jpg"),
    Webp("webp"),
    Bmp("bmp"),
    Tiff("tiff"),
    Gif("gif"),
    Avif("avif"),
}
