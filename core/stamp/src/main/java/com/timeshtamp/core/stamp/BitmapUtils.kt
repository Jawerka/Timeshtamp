package com.timeshtamp.core.stamp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

object BitmapUtils {
    /** Longest edge after decode; 8192 keeps ~50 MP sensors at full resolution. */
    const val MAX_DECODE_DIMENSION = 8192
    const val JPEG_OUTPUT_QUALITY = 100

    private val exifDateTimeFormatter = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")
    private val exifDateTimeParser = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

    fun decodeWithExifRotation(bytes: ByteArray): Bitmap {
        return decodeWithExifRotation(ByteArrayInputStream(bytes))
    }

    fun decodeWithExifRotation(inputStream: InputStream, maxDimension: Int = MAX_DECODE_DIMENSION): Bitmap {
        val bytes = inputStream.readBytes()
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOptions)
        val sampleSize = calculateInSampleSize(
            width = boundsOptions.outWidth,
            height = boundsOptions.outHeight,
            maxDimension = maxDimension,
        )
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
            ?: throw IllegalArgumentException("Unable to decode image")
        val rotation = readExifRotation(ByteArrayInputStream(bytes))
        if (rotation == 0) return bitmap
        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sampleSize = 1
        var longest = maxOf(width, height)
        while (longest / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        return sampleSize.coerceAtLeast(1)
    }

    fun readExifRotation(inputStream: InputStream): Int {
        return try {
            when (ExifInterface(inputStream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } catch (_: Exception) {
            0
        }
    }

    fun readExifDateTimeMs(bytes: ByteArray, zoneId: ZoneId = ZoneId.systemDefault()): Long? {
        return readExifDateTimeString(bytes)?.let { parseExifDateTimeMs(it, zoneId) }
    }

    fun readExifDateTimeString(bytes: ByteArray): String? {
        return try {
            val exif = ExifInterface(ByteArrayInputStream(bytes))
            exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
        } catch (_: Exception) {
            null
        }
    }

    fun applyStampDateTimeExif(jpegBytes: ByteArray, dateTime: LocalDateTime): ByteArray {
        val tempFile = File.createTempFile("timeshtamp_exif_", ".jpg")
        try {
            tempFile.writeBytes(jpegBytes)
            val exif = ExifInterface(tempFile.absolutePath)
            val formatted = exifDateTimeFormatter.format(dateTime)
            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, formatted)
            exif.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, formatted)
            exif.setAttribute(ExifInterface.TAG_DATETIME, formatted)
            exif.saveAttributes()
            return tempFile.readBytes()
        } finally {
            tempFile.delete()
        }
    }

    fun parseExifDateTimeMs(value: String, zoneId: ZoneId = ZoneId.systemDefault()): Long? {
        return try {
            val local = LocalDateTime.parse(value, exifDateTimeParser)
            local.atZone(zoneId).toInstant().toEpochMilli()
        } catch (_: DateTimeParseException) {
            null
        }
    }

    fun compressJpeg(bitmap: Bitmap, quality: Int = JPEG_OUTPUT_QUALITY): ByteArray {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
        return stream.toByteArray()
    }
}
