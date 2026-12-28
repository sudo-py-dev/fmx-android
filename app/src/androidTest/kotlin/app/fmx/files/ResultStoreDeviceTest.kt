package app.fmx.files

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest

@RunWith(AndroidJUnit4::class)
class ResultStoreDeviceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val store = ResultStore(context, Dispatchers.IO)

    private fun aVideo(
        name: String,
        bytes: ByteArray,
    ): File {
        val file = File(context.cacheDir, name)
        file.writeBytes(bytes)
        return file
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun read(uri: Uri): ByteArray = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }

    @Test
    fun aSavedVideoIsInMoviesAndIsWhole() =
        runBlocking {
            val bytes = ByteArray(64 * 1024) { (it % 251).toByte() }
            val source = aVideo("result.mp4", bytes)
            val uri = store.save(source, Kind.Video, null)
            val row = context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.RELATIVE_PATH), null, null, null)
            row.use {
                assertTrue(it != null && it.moveToFirst())
                assertTrue(it!!.getString(0).startsWith("Movies/FMX"))
            }
            assertEquals(sha256(bytes), sha256(read(uri)))
        }

    @Test
    fun aSecondOneGetsAnotherName() =
        runBlocking {
            val bytes = ByteArray(1024) { it.toByte() }
            val first = store.save(aVideo("twice.mp4", bytes), Kind.Video, null)
            val second = store.save(aVideo("twice.mp4", bytes), Kind.Video, null)
            assertNotEquals(first, second)
        }

    @Test
    fun aFailedSaveLeavesNothing() =
        runBlocking {
            val missing = File(context.cacheDir, "never-there.mp4")
            val before = countVideos()
            runCatching { store.save(missing, Kind.Video, null) }
            assertEquals(before, countVideos())
        }

    private fun countVideos(): Int {
        val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        context.contentResolver.query(collection, arrayOf(MediaStore.MediaColumns._ID), null, null, null).use {
            return it?.count ?: 0
        }
    }
}
