package com.timeshtamp.core.storage

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimeshtampMediaQuery @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val collection: Uri
        get() = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    fun queryAll(): List<CatalogFileRef> {
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.RELATIVE_PATH,
            MediaStore.MediaColumns.DATE_TAKEN,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE,
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("${StoragePaths.ROOT}/%")
        val results = mutableListOf<CatalogFileRef>()
        context.contentResolver.query(collection, projection, selection, args, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val pathCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
            val takenCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_TAKEN)
            val modifiedCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            while (cursor.moveToNext()) {
                val displayName = cursor.getString(nameCol) ?: continue
                val relativeDir = cursor.getString(pathCol) ?: continue
                val mimeType = cursor.getString(mimeCol)
                if (!isTimeshtampImage(displayName, mimeType)) continue
                val relativePath = buildRelativePath(relativeDir, displayName)
                if (!relativePath.startsWith("${StoragePaths.ROOT}/")) continue
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(collection, id).toString()
                val dateTaken = cursor.getLong(takenCol).takeIf { it > 0L }
                val dateModified = cursor.getLong(modifiedCol)
                results += CatalogFileRef(
                    relativePath = relativePath,
                    displayName = displayName,
                    contentUri = uri,
                    dateTakenMs = dateTaken,
                    dateModifiedSec = dateModified,
                )
            }
        }
        return results
    }

    fun queryStamped(): List<CatalogFileRef> =
        queryAll().filter { it.isStamped && !it.displayName.equals(StoragePaths.NOMEDIA, ignoreCase = true) }

    companion object {
        fun buildRelativePath(relativeDir: String, displayName: String): String {
            val dir = relativeDir.trimEnd('/')
            return if (dir.endsWith(displayName)) dir else "$dir/$displayName"
        }

        fun isTimeshtampImage(displayName: String, mimeType: String?): Boolean {
            if (displayName.equals(StoragePaths.NOMEDIA, ignoreCase = true)) return false
            if (mimeType != null && mimeType.startsWith("image/")) return true
            val lower = displayName.lowercase()
            return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png")
        }
    }
}
