package com.timeshtamp.core.storage

import android.net.Uri
import com.timeshtamp.core.domain.GallerySortMode
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.storage.db.PhotoDao
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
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
class PhotoRenameServiceTest {
    private val photoDao = mockk<PhotoDao>(relaxed = true)
    private val mediaStore = mockk<MediaStoreStorage>()
    private lateinit var service: PhotoRenameService

    private val photoA = samplePhoto("a", "a.jpg")
    private val photoB = samplePhoto("b", "b.jpg")

    @Before
    fun setUp() {
        service = PhotoRenameService(photoDao, mediaStore)
        coEvery { photoDao.upsert(any()) } returns Unit
        every { mediaStore.rename(any(), any(), any(), any()) } answers {
            val displayName = thirdArg<String>()
            val relativeDir = secondArg<String>()
            SavedImage(
                uri = Uri.parse("content://media/$displayName"),
                relativePath = "$relativeDir/$displayName",
                displayName = displayName,
            )
        }
    }

    @Test
    fun renameBySortOrder_defaultAlbum_usesNumericNames() = runTest {
        val displayNames = mutableListOf<String>()
        every { mediaStore.rename(any(), any(), capture(displayNames), any()) } answers {
            val displayName = displayNames.last()
            val relativeDir = secondArg<String>()
            SavedImage(
                uri = Uri.parse("content://media/$displayName"),
                relativePath = "$relativeDir/$displayName",
                displayName = displayName,
            )
        }

        val outcome = service.renameBySortOrder(
            photos = listOf(photoA, photoB),
            sortMode = GallerySortMode.ASSIGNED_DESC,
            albumName = "Общее",
            isDefaultAlbum = true,
        )

        assertTrue(outcome.isSuccess)
        assertEquals(2, outcome.getOrNull())
        assertTrue(displayNames.contains("01.jpg"))
        assertTrue(displayNames.contains("02.jpg"))
        assertTrue(displayNames.none { it.contains("-") && !it.startsWith("orig_") && !it.startsWith("__tmp_") })
    }

    @Test
    fun renameBySortOrder_customAlbum_usesAlbumPrefix() = runTest {
        val stampedNames = mutableListOf<String>()
        every { mediaStore.rename(any(), any(), capture(stampedNames), any()) } answers {
            val displayName = stampedNames.last()
            val relativeDir = secondArg<String>()
            SavedImage(
                uri = Uri.parse("content://media/$displayName"),
                relativePath = "$relativeDir/$displayName",
                displayName = displayName,
            )
        }

        val outcome = service.renameBySortOrder(
            photos = listOf(photoA, photoB),
            sortMode = GallerySortMode.ASSIGNED_DESC,
            albumName = "Отпуск",
            isDefaultAlbum = false,
        )

        assertTrue(outcome.isSuccess)
        assertTrue(stampedNames.contains("Отпуск-01.jpg"))
        assertTrue(stampedNames.contains("Отпуск-02.jpg"))
    }

    private fun samplePhoto(id: String, fileName: String) = PhotoRecord(
        id = id,
        originalRelativePath = "DCIM/Timeshtamp/originals/orig_$fileName",
        stampedRelativePath = "DCIM/Timeshtamp/stamped/album/$fileName",
        originalContentUri = "content://orig/$id",
        stampedContentUri = "content://stamped/$id",
        appliedTimestampMs = TimeAdvance.toEpochMillis(LocalDateTime.of(2026, 7, 3, 12, 0, 0)),
        source = PhotoSource.CAMERA,
        createdAtMs = 1L,
    )
}
