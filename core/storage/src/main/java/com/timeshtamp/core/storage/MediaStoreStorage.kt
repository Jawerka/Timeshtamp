package com.timeshtamp.core.storage

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

data class SavedImage(
    val uri: Uri,
    val relativePath: String,
    val displayName: String,
)

@Singleton
class MediaStoreStorage @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun saveBytes(
        bytes: ByteArray,
        relativeDir: String,
        displayName: String,
        mimeType: String = "image/jpeg",
        dateTakenMs: Long? = null,
    ): SavedImage = saveViaMediaStore(bytes, relativeDir, displayName, mimeType, dateTakenMs)

    fun savePdf(bytes: ByteArray, displayName: String): SavedImage =
        saveViaMediaStore(
            bytes = bytes,
            relativeDir = StoragePaths.PDF_EXPORTS,
            displayName = displayName,
            mimeType = "application/pdf",
            dateTakenMs = null,
            collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
        )

    fun openInputStream(uri: Uri): InputStream {
        return context.contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open $uri")
    }

    fun delete(uri: Uri): Boolean {
        return context.contentResolver.delete(uri, null, null) > 0
    }

    fun rename(uri: Uri, relativeDir: String, newDisplayName: String, dateTakenMs: Long? = null): SavedImage {
        if (renameInPlace(uri, newDisplayName)) {
            return SavedImage(
                uri = uri,
                relativePath = "$relativeDir/$newDisplayName",
                displayName = newDisplayName,
            )
        }
        return renameByCopy(uri, relativeDir, newDisplayName, dateTakenMs)
    }

    private fun renameInPlace(uri: Uri, newDisplayName: String): Boolean {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, newDisplayName)
        }
        return try {
            context.contentResolver.update(uri, values, null, null) > 0
        } catch (_: SecurityException) {
            false
        }
    }

    private fun renameByCopy(
        uri: Uri,
        relativeDir: String,
        newDisplayName: String,
        dateTakenMs: Long?,
    ): SavedImage {
        val bytes = openInputStream(uri).readBytes()
        val saved = saveBytes(bytes, relativeDir, newDisplayName, dateTakenMs = dateTakenMs)
        runCatching { delete(uri) }
        return saved
    }

    private fun saveViaMediaStore(
        bytes: ByteArray,
        relativeDir: String,
        displayName: String,
        mimeType: String,
        dateTakenMs: Long?,
        collection: Uri = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
    ): SavedImage {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$relativeDir/")
            dateTakenMs?.let { put(MediaStore.MediaColumns.DATE_TAKEN, it) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(collection, values)
            ?: throw IOException("MediaStore insert failed")

        try {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.write(bytes)
            } ?: throw IOException("Cannot open output stream")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
        } catch (ex: Exception) {
            context.contentResolver.delete(uri, null, null)
            throw ex
        }

        return SavedImage(uri = uri, relativePath = "$relativeDir/$displayName", displayName = displayName)
    }
}
