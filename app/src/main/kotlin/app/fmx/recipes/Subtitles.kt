package app.fmx.recipes

import java.nio.charset.Charset

/**
 * Old subtitle files name no encoding. A file that is UTF-8 stays as it is; one
 * with a UTF-16 mark is read as UTF-16; anything else is read in the encoding
 * the phone's language suggests, and written back out as UTF-8.
 */
object Subtitles {
    private val utf8 = Charsets.UTF_8
    private val utf16le = Charset.forName("UTF-16LE")
    private val utf16be = Charset.forName("UTF-16BE")
    private val hebrew = Charset.forName("windows-1255")
    private val arabic = Charset.forName("windows-1256")
    private val russian = Charset.forName("windows-1251")
    private val western = Charset.forName("windows-1252")

    /** The file's text as UTF-8 bytes, ready for FFmpeg. */
    fun toUtf8(
        bytes: ByteArray,
        language: String,
    ): ByteArray = text(bytes, language).toByteArray(utf8)

    /** The file's text, whatever it was written in. */
    fun text(
        bytes: ByteArray,
        language: String,
    ): String {
        marked(bytes)?.let { (charset, start) -> return String(bytes, start, bytes.size - start, charset) }
        if (isUtf8(bytes)) return String(bytes, utf8)
        return String(bytes, legacy(language))
    }

    /** The encoding an old file of this language is most likely to be in. */
    fun legacy(language: String): Charset =
        when (language.lowercase().substringBefore('-')) {
            "he", "iw" -> hebrew
            "ar" -> arabic
            "ru" -> russian
            else -> western
        }

    /** A mark at the start of the file, and how many bytes it takes. */
    private fun marked(bytes: ByteArray): Pair<Charset, Int>? {
        if (bytes.size < 2) return null
        val a = bytes[0]
        val b = bytes[1]
        return when {
            a == 0xFF.toByte() && b == 0xFE.toByte() -> utf16le to 2
            a == 0xFE.toByte() && b == 0xFF.toByte() -> utf16be to 2
            a == 0xEF.toByte() && b == 0xBB.toByte() && bytes.size > 2 && bytes[2] == 0xBF.toByte() -> utf8 to 3
            else -> null
        }
    }

    /** True when the bytes are valid UTF-8, and so need no guessing. */
    private fun isUtf8(bytes: ByteArray): Boolean {
        var i = 0
        while (i < bytes.size) {
            val byte = bytes[i].toInt() and 0xFF
            val extra =
                when {
                    byte < 0x80 -> 0
                    byte in 0xC2..0xDF -> 1
                    byte in 0xE0..0xEF -> 2
                    byte in 0xF0..0xF4 -> 3
                    else -> return false
                }
            if (i + extra >= bytes.size) return false
            for (k in 1..extra) {
                val next = bytes[i + k].toInt() and 0xFF
                if (next !in 0x80..0xBF) return false
            }
            i += extra + 1
        }
        return true
    }
}
