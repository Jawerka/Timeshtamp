package com.timeshtamp.core.storage

import android.graphics.Bitmap
import android.net.Uri
import com.timeshtamp.core.domain.AlbumDefaults
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.stamp.BitmapUtils
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.io.ByteArrayInputStream
import java.io.IOException
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class PhotoPdfExporterTest {
    private val mediaStore = mockk<MediaStoreStorage>()
    private val pdfDocumentEncoder = mockk<PdfDocumentEncoder>()
    private lateinit var exporter: PhotoPdfExporter

    private val jpegBytes = BitmapUtils.compressJpeg(
        Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888),
    )

    private val photoA = samplePhoto("a", "content://stamped/a")
    private val photoB = samplePhoto("b", "content://stamped/b")

    private val samplePdfBytes = "%PDF-1.4".toByteArray(Charsets.US_ASCII)

    @Before
    fun setUp() {
        exporter = PhotoPdfExporter(mediaStore, pdfDocumentEncoder)
        every { mediaStore.openInputStream(any()) } answers {
            ByteArrayInputStream(jpegBytes)
        }
        every { pdfDocumentEncoder.encode(any()) } returns samplePdfBytes
    }

    @Test
    fun export_emptyList_fails() = runTest {
        val outcome = exporter.export(emptyList(), null)
        assertTrue(outcome.isFailure)
    }

    @Test
    fun export_readFailure_includesFileName() = runTest {
        every { mediaStore.openInputStream(any()) } throws IOException("denied")

        val outcome = exporter.export(listOf(photoA), null)

        assertTrue(outcome.isFailure)
        assertTrue(outcome.exceptionOrNull()?.message?.contains("a.jpg") == true)
    }

    @Test
    fun export_encodesEachPhotoAndSavesPdf() = runTest {
        val pdfBytesSlot = slot<ByteArray>()
        val nameSlot = slot<String>()
        every { mediaStore.savePdf(capture(pdfBytesSlot), capture(nameSlot)) } returns SavedImage(
            uri = Uri.parse("content://download/1"),
            relativePath = "Download/Timeshtamp/test.pdf",
            displayName = "test.pdf",
        )

        val outcome = exporter.export(listOf(photoA, photoB), "Album 162")

        assertTrue(outcome.isSuccess)
        assertEquals(samplePdfBytes, pdfBytesSlot.captured)
        assertTrue(nameSlot.captured.startsWith("Timeshtamp_Album_162_"))
        assertTrue(nameSlot.captured.endsWith(".pdf"))
        verify { pdfDocumentEncoder.encode(match { it.size == 2 }) }
    }

    private fun samplePhoto(id: String, stampedUri: String) = PhotoRecord(
        id = id,
        originalRelativePath = "orig/$id.jpg",
        stampedRelativePath = "stamped/$id.jpg",
        originalContentUri = "content://orig/$id",
        stampedContentUri = stampedUri,
        appliedTimestampMs = TimeAdvance.toEpochMillis(LocalDateTime.of(2026, 7, 3, 12, 0, 0)),
        source = PhotoSource.CAMERA,
        createdAtMs = 1L,
        albumId = AlbumDefaults.ID,
    )
}
