package com.timeshtamp.core.storage

import android.graphics.Bitmap
import android.net.Uri
import androidx.core.net.toUri
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.ProcessingError
import com.timeshtamp.core.domain.ProcessingException
import com.timeshtamp.core.stamp.BitmapUtils
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SavedPdf(
    val uri: Uri,
    val displayName: String,
    val relativePath: String,
)

@Singleton
class PhotoPdfExporter @Inject constructor(
    private val mediaStoreStorage: MediaStoreStorage,
    private val pdfDocumentEncoder: PdfDocumentEncoder,
) {
    suspend fun export(photos: List<PhotoRecord>, albumName: String?): Result<SavedPdf> =
        withContext(Dispatchers.IO) {
            if (photos.isEmpty()) {
                return@withContext Result.failure(
                    ProcessingException(ProcessingError.NoSource),
                )
            }
            runCatching {
                buildPdf(photos, albumName)
            }.fold(
                onSuccess = { Result.success(it) },
                onFailure = { ex ->
                    when (ex) {
                        is ProcessingException -> Result.failure(ex)
                        else -> Result.failure(ProcessingException(ProcessingError.Unknown(ex)))
                    }
                },
            )
        }

    private fun buildPdf(photos: List<PhotoRecord>, albumName: String?): SavedPdf {
        val bitmaps = mutableListOf<Bitmap>()
        try {
            photos.forEach { photo ->
                val fileLabel = photo.stampedRelativePath.substringAfterLast('/')
                val bitmap = try {
                    mediaStoreStorage.openInputStream(photo.stampedContentUri.toUri()).use { input ->
                        BitmapUtils.decodeWithExifRotation(input, maxDimension = MAX_PDF_DECODE_DIMENSION)
                    }
                } catch (_: Exception) {
                    throw ProcessingException(
                        ProcessingError.Unknown(IllegalArgumentException("Не удалось прочитать: $fileLabel")),
                    )
                }
                bitmaps.add(bitmap)
            }
            val pdfBytes = pdfDocumentEncoder.encode(bitmaps)
            val displayName = buildFileName(albumName)
            val saved = mediaStoreStorage.savePdf(pdfBytes, displayName)
            return SavedPdf(
                uri = saved.uri,
                displayName = saved.displayName,
                relativePath = saved.relativePath,
            )
        } finally {
            bitmaps.forEach { it.recycle() }
        }
    }

    private fun buildFileName(albumName: String?): String {
        val slug = slugAlbumName(albumName)
        val timestamp = LocalDateTime.now().format(FILE_TIMESTAMP)
        return "Timeshtamp_${slug}_$timestamp.pdf"
    }

    private fun slugAlbumName(name: String?): String {
        val base = name?.trim()?.takeIf { it.isNotEmpty() } ?: "photos"
        return base
            .replace(Regex("[^a-zA-Z0-9а-яА-ЯёЁ]+"), "_")
            .trim('_')
            .take(32)
            .ifEmpty { "photos" }
    }

    companion object {
        const val MAX_PDF_DECODE_DIMENSION = 2048
        private val FILE_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    }
}
