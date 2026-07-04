package com.timeshtamp.core.storage

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import com.timeshtamp.core.domain.StampSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StorageVisibilityManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun ensureOriginalsHidden() {
        try {
            createNomedia(StoragePaths.ORIGINALS)
        } catch (ex: Exception) {
            Log.w(TAG, "Failed to ensure .nomedia on originals", ex)
        }
    }

    fun applyRootVisibility(settings: StampSettings) {
        try {
            if (NomediaPolicy.targetsFor(settings).nomediaOnRoot) {
                createNomedia(StoragePaths.ROOT)
            } else {
                deleteNomedia(StoragePaths.ROOT)
            }
        } catch (ex: Exception) {
            Log.w(TAG, "Failed to apply root .nomedia visibility", ex)
        }
    }

    /** @deprecated Use [ensureOriginalsHidden] + [applyRootVisibility] */
    fun apply(settings: StampSettings) {
        ensureOriginalsHidden()
        applyRootVisibility(settings)
    }

    private val collection: android.net.Uri
        get() = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    private fun mediaRelativePath(relativeDir: String): String =
        if (relativeDir.endsWith("/")) relativeDir else "$relativeDir/"

    private fun queryNomediaIds(relativeDir: String): List<Long> {
        val path = mediaRelativePath(relativeDir)
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection =
            "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH}=?"
        val args = arrayOf(StoragePaths.NOMEDIA, path)
        val ids = mutableListOf<Long>()
        context.contentResolver.query(collection, projection, selection, args, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            while (cursor.moveToNext()) {
                ids += cursor.getLong(idCol)
            }
        }
        return ids
    }

    private fun nomediaExists(relativeDir: String): Boolean =
        queryNomediaIds(relativeDir).isNotEmpty()

    private fun createNomedia(relativeDir: String) {
        if (nomediaExists(relativeDir)) return
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, StoragePaths.NOMEDIA)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, mediaRelativePath(relativeDir))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(collection, values)
            ?: throw IllegalStateException("MediaStore insert failed for .nomedia in $relativeDir")
        try {
            context.contentResolver.openOutputStream(uri)?.use { /* empty marker file */ }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val clear = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                context.contentResolver.update(uri, clear, null, null)
            }
        } catch (ex: Exception) {
            context.contentResolver.delete(uri, null, null)
            throw ex
        }
    }

    private fun deleteNomedia(relativeDir: String) {
        queryNomediaIds(relativeDir).forEach { id ->
            val uri = ContentUris.withAppendedId(collection, id)
            context.contentResolver.delete(uri, null, null)
        }
    }

    companion object {
        private const val TAG = "StorageVisibility"
    }
}
