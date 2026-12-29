package app.fmx

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import app.fmx.queue.Source

/** What a picked file is called, how big it is, and what kind it is. */
fun sourceOf(
    resolver: ContentResolver,
    uri: String,
): Source {
    val parsed = Uri.parse(uri)
    var name = uri.substringAfterLast('/')
    var size: Long? = null
    runCatching {
        resolver
            .query(parsed, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    name = cursor.getString(0) ?: name
                    if (!cursor.isNull(1)) size = cursor.getLong(1)
                }
            }
    }
    return Source(uri = uri, name = name, size = size, mime = resolver.getType(parsed))
}
