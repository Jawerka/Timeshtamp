package com.timeshtamp.core.storage

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.timeshtamp.core.domain.Album
import com.timeshtamp.core.domain.AlbumDefaults
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.storage.db.TimeshtampDatabase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class PhotoCatalogSyncServiceTest {
    private lateinit var db: TimeshtampDatabase
    private lateinit var photoRepository: PhotoRepository
    private lateinit var albumRepository: AlbumRepository
    private val mediaQuery = mockk<TimeshtampMediaQuery>()
    private val folderAccess = mockk<TimeshtampFolderAccess>()
    private val mediaStoreStorage = mockk<MediaStoreStorage>(relaxed = true)
    private lateinit var service: PhotoCatalogSyncService

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TimeshtampDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        photoRepository = PhotoRepository(db.photoDao(), mockk(relaxed = true))
        albumRepository = AlbumRepository(db.albumDao())
        coEvery { folderAccess.listImages() } returns emptyList()
        service = PhotoCatalogSyncService(
            timeshtampMediaQuery = mediaQuery,
            folderAccess = folderAccess,
            photoRepository = photoRepository,
            albumRepository = albumRepository,
            mediaStoreStorage = mediaStoreStorage,
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun sync_importsNewStampedPair() = runTest {
        val stamped = catalogRef("DCIM/Timeshtamp/stamped/01.jpg", "01.jpg", "content://s/1", dateTakenMs = 1_700_000_000_000L)
        val original = catalogRef("DCIM/Timeshtamp/originals/orig_01.jpg", "orig_01.jpg", "content://s/2")
        every { mediaQuery.queryAll() } returns listOf(stamped, original)

        val result = service.sync()

        assertEquals(1, result.imported)
        val saved = photoRepository.getAllPhotos().single()
        assertEquals(stamped.contentUri, saved.stampedContentUri)
        assertEquals(original.contentUri, saved.originalContentUri)
        assertEquals(1_700_000_000_000L, saved.appliedTimestampMs)
        assertEquals(AlbumDefaults.ID, saved.albumId)
    }

    @Test
    fun sync_updatesChangedUrisWithoutTouchingTimestamp() = runTest {
        val existing = PhotoRecord(
            id = "existing",
            originalRelativePath = "DCIM/Timeshtamp/originals/orig_01.jpg",
            stampedRelativePath = "DCIM/Timeshtamp/stamped/01.jpg",
            originalContentUri = "content://old/orig",
            stampedContentUri = "content://old/stamped",
            appliedTimestampMs = 42L,
            source = PhotoSource.CAMERA,
            createdAtMs = 1L,
            albumId = AlbumDefaults.ID,
        )
        photoRepository.save(existing)

        val stamped = catalogRef("DCIM/Timeshtamp/stamped/01.jpg", "01.jpg", "content://new/stamped")
        val original = catalogRef("DCIM/Timeshtamp/originals/orig_01.jpg", "orig_01.jpg", "content://new/orig")
        every { mediaQuery.queryAll() } returns listOf(stamped, original)

        val result = service.sync()

        assertEquals(1, result.updated)
        val saved = photoRepository.getPhoto("existing")!!
        assertEquals("content://new/stamped", saved.stampedContentUri)
        assertEquals("content://new/orig", saved.originalContentUri)
        assertEquals(42L, saved.appliedTimestampMs)
    }

    @Test
    fun sync_resolvesAlbumBySlug() = runTest {
        val album = Album(
            id = "album-1",
            name = "Trip",
            slug = "album_trip001",
            createdAtMs = 1L,
        )
        db.albumDao().upsert(
            com.timeshtamp.core.storage.db.AlbumEntity(
                id = album.id,
                name = album.name,
                slug = album.slug,
                createdAtMs = album.createdAtMs,
            ),
        )
        val stamped = catalogRef(
            "DCIM/Timeshtamp/stamped/album_trip001/01.jpg",
            "01.jpg",
            "content://s/1",
        )
        val original = catalogRef(
            "DCIM/Timeshtamp/originals/album_trip001/orig_01.jpg",
            "orig_01.jpg",
            "content://s/2",
        )
        every { mediaQuery.queryAll() } returns listOf(stamped, original)

        val result = service.sync()

        assertEquals(1, result.imported)
        assertEquals("album-1", photoRepository.getAllPhotos().single().albumId)
    }

    private fun catalogRef(
        relativePath: String,
        displayName: String,
        uri: String,
        dateTakenMs: Long? = null,
    ) = CatalogFileRef(
        relativePath = relativePath,
        displayName = displayName,
        contentUri = uri,
        dateTakenMs = dateTakenMs,
        dateModifiedSec = 1_700_000L,
    )
}
