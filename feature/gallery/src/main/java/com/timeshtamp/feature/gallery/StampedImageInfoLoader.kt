package com.timeshtamp.feature.gallery

import android.content.Context
import androidx.core.net.toUri
import com.timeshtamp.core.stamp.BitmapUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class StampedImageInfo(
    val width: Int,
    val height: Int,
    val bytes: Long,
)

suspend fun loadStampedImageInfo(context: Context, contentUri: String): StampedImageInfo? {
    return withContext(Dispatchers.IO) {
        runCatching {
            val uri = contentUri.toUri()
            val fileBytes = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { descriptor ->
                descriptor.length.takeIf { it > 0 }
            }
            val dimensions = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapUtils.readJpegDimensions(input)
            } ?: return@withContext null
            val bytes = fileBytes
                ?: context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes().size.toLong()
                }
                ?: return@withContext null
            StampedImageInfo(
                width = dimensions.width,
                height = dimensions.height,
                bytes = bytes,
            )
        }.getOrNull()
    }
}
