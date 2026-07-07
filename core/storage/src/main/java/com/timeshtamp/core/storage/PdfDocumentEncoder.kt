package com.timeshtamp.core.storage

import android.graphics.Bitmap
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PdfDocumentEncoder @Inject constructor() {
    fun encode(bitmaps: List<Bitmap>): ByteArray {
        if (bitmaps.isEmpty()) return ByteArray(0)
        val document = PdfDocument()
        try {
            bitmaps.forEachIndexed { index, bitmap ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                val scale = minOf(
                    PAGE_WIDTH.toFloat() / bitmap.width,
                    PAGE_HEIGHT.toFloat() / bitmap.height,
                )
                val width = bitmap.width * scale
                val height = bitmap.height * scale
                val left = (PAGE_WIDTH - width) / 2f
                val top = (PAGE_HEIGHT - height) / 2f
                canvas.drawBitmap(
                    bitmap,
                    null,
                    RectF(left, top, left + width, top + height),
                    null,
                )
                document.finishPage(page)
            }
            return ByteArrayOutputStream().use { output ->
                document.writeTo(output)
                output.toByteArray()
            }
        } finally {
            runCatching { document.close() }
        }
    }

    companion object {
        private const val PAGE_WIDTH = 595
        private const val PAGE_HEIGHT = 842
    }
}
