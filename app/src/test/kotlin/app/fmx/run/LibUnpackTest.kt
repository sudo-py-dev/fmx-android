package app.fmx.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * The zip FFmpeg's libraries come in keeps its links as small text entries,
 * the way `libavdevice.so.61` holds the words `libavdevice.so.61.3.100`. The
 * linker wants a library under that name, not a text file, which is why the
 * phone said `library libavdevice.so.61 not found`.
 */
class LibUnpackTest {
    private fun zipWithLibs(into: File) {
        ZipOutputStream(into.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("usr/lib/"))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("usr/lib/libavdevice.so.61.3.100"))
            zip.write(byteArrayOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte()) + ByteArray(64))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("usr/lib/libavdevice.so.61"))
            zip.write("libavdevice.so.61.3.100".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("usr/lib/libavdevice.so"))
            zip.write("libavdevice.so.61.3.100".toByteArray())
            zip.closeEntry()
        }
    }

    @Test
    fun aLinkInTheZipBecomesALibraryOnDisk() {
        val dir = Files.createTempDirectory("libs").toFile()
        val zip = File(dir, "libffmpeg.zip")
        zipWithLibs(zip)
        val out = File(dir, "out")

        LibUnpack.unpack(zip, out)

        val real = File(out, "libavdevice.so.61.3.100")
        assertTrue("the library itself", real.isFile)
        assertEquals("ELF", String(real.readBytes().copyOfRange(1, 4)))

        val link = File(out, "libavdevice.so.61")
        assertTrue("the name the linker asks for", link.exists())
        assertTrue("a link, not the text of one", Files.isSymbolicLink(link.toPath()) || link.length() > 64)
        assertEquals("ELF", String(link.readBytes().copyOfRange(1, 4)))
    }

    @Test
    fun aZipThatIsNotThereChangesNothing() {
        val dir = Files.createTempDirectory("libs").toFile()
        LibUnpack.unpack(File(dir, "missing.zip"), File(dir, "out"))
        assertTrue(!File(dir, "out/libavdevice.so.61").exists())
    }
}
