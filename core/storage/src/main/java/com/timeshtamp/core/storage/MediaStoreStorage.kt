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
    ): SavedImage = saveViaMediaStore(bytes, relativeDir, displayName, mimeType)

    fun openInputStream(uri: Uri): InputStream {
        return context.contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open $uri")
    }

    fun delete(uri: Uri) {
        context.contentResolver.delete(uri, null, null)
    }

    fun copyToAppStorage(sourceUri: Uri, relativeDir: String, displayName: String): SavedImage {
        openInputStream(sourceUri).use { input ->
            return saveBytes(input.readBytes(), relativeDir, displayName)
        }
    }

    private fun saveViaMediaStore(
        bytes: ByteArray,
        relativeDir: String,
        displayName: String,
        mimeType: String,
    ): SavedImage {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$relativeDir/")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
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
