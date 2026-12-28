package app.fmx.recipes

import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitlesTest {
    private fun utf8(text: String): ByteArray = text.toByteArray(Charsets.UTF_8)

    @Test
    fun aFileThatIsAlreadyUtf8StaysAsItIs() {
        val bytes = utf8("1\n00:00:01,000 --> 00:00:02,000\nשלום\n")
        assertEquals(String(bytes, Charsets.UTF_8), Subtitles.text(bytes, "he"))
        assertEquals(bytes.toList(), Subtitles.toUtf8(bytes, "he").toList())
    }

    @Test
    fun anOldHebrewFileIsReadInWindows1255() {
        // "שלום" as windows-1255 writes it.
        val bytes = byteArrayOf(0xF9.toByte(), 0xEC.toByte(), 0xE5.toByte(), 0xED.toByte())
        assertEquals("שלום", Subtitles.text(bytes, "he"))
        assertEquals(utf8("שלום").toList(), Subtitles.toUtf8(bytes, "he").toList())
    }

    @Test
    fun anOldRussianFileIsReadInWindows1251() {
        // "Привет" as windows-1251 writes it.
        val bytes =
            byteArrayOf(
                0xCF.toByte(),
                0xF0.toByte(),
                0xE8.toByte(),
                0xE2.toByte(),
                0xE5.toByte(),
                0xF2.toByte(),
            )
        assertEquals("Привет", Subtitles.text(bytes, "ru"))
        assertEquals(utf8("Привет").toList(), Subtitles.toUtf8(bytes, "ru").toList())
    }

    @Test
    fun anOldArabicFileIsReadInWindows1256() {
        // "مرحبا" as windows-1256 writes it.
        val bytes =
            byteArrayOf(
                0xE3.toByte(),
                0xD1.toByte(),
                0xCD.toByte(),
                0xC8.toByte(),
                0xC7.toByte(),
            )
        assertEquals("مرحبا", Subtitles.text(bytes, "ar"))
    }

    @Test
    fun aFileWithAUtf16MarkIsReadAsUtf16() {
        val mark = byteArrayOf(0xFF.toByte(), 0xFE.toByte())
        // "שלום" in UTF-16 little endian, after the mark.
        val body =
            byteArrayOf(
                0xE9.toByte(),
                0x05,
                0xDC.toByte(),
                0x05,
                0xD5.toByte(),
                0x05,
                0xDD.toByte(),
                0x05,
            )
        assertEquals("שלום", Subtitles.text(mark + body, "he"))
        assertEquals(utf8("שלום").toList(), Subtitles.toUtf8(mark + body, "he").toList())
    }

    @Test
    fun aFileWithAUtf8MarkLosesIt() {
        val mark = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        assertEquals("hello", Subtitles.text(mark + utf8("hello"), "en"))
    }

    @Test
    fun anOldFileInNoKnownLanguageIsReadInWindows1252() {
        val bytes = byteArrayOf(0x63.toByte(), 0x61.toByte(), 0x66.toByte(), 0xE9.toByte())
        assertEquals("café", Subtitles.text(bytes, "en"))
    }
}
