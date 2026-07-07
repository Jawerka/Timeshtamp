package com.timeshtamp.core.storage

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PdfDocumentEncoderTest {
    @Test
    fun encode_producesPdfWithOnePagePerBitmap() {
        val bitmaps = listOf(
            Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888),
            Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888),
        )
        try {
            val bytes = PdfDocumentEncoder().encode(bitmaps)
            assertEquals("%PDF", String(bytes, 0, 4, Charsets.US_ASCII))

            val tempFile = File.createTempFile("encoder", ".pdf")
            tempFile.writeBytes(bytes)
            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    assertEquals(2, renderer.pageCount)
                }
            }
            tempFile.delete()
        } finally {
            bitmaps.forEach { it.recycle() }
        }
    }
}
