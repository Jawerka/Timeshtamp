package com.timeshtamp.core.storage.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.timeshtamp.core.domain.AlbumDefaults
import com.timeshtamp.core.domain.GallerySortMode
import com.timeshtamp.core.domain.PhotoRecord
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.TimeAdvance
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class PhotoDaoTest {
    private lateinit var db: TimeshtampDatabase
    private lateinit var dao: PhotoDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TimeshtampDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.photoDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun upsertAndGetById_roundTrip() = runTest {
        val record = sampleRecord("one")
        dao.upsert(record.toEntity())
        val loaded = dao.getById("one")?.toRecord()
        assertEquals(record.id, loaded?.id)
        assertEquals(record.stampedContentUri, loaded?.stampedContentUri)
    }

    @Test
    fun getAll_sortedByCreatedAtDesc() = runTest {
        dao.upsert(sampleRecord("old", createdAtMs = 1L).toEntity())
        dao.upsert(sampleRecord("new", createdAtMs = 2L).toEntity())
        val all = dao.getAll()
        assertEquals("new", all.first().id)
    }

    @Test
    fun deleteById_removesRecord() = runTest {
        dao.upsert(sampleRecord("gone").toEntity())
        dao.deleteById("gone")
        assertNull(dao.getById("gone"))
    }

    @Test
    fun sortPhotos_byAssignedAsc() = runTest {
        val early = sampleRecord("a", appliedMs = 1L)
        val late = sampleRecord("b", appliedMs = 2L)
        dao.upsert(early.toEntity())
        dao.upsert(late.toEntity())
        val sorted = sortPhotos(dao.getByAlbum(AlbumDefaults.ID).map { it.toRecord() }, GallerySortMode.ASSIGNED_ASC)
        assertEquals("a", sorted.first().id)
    }

    @Test
    fun upsert_persistsStampCompressed() = runTest {
        val record = sampleRecord("compressed").copy(stampCompressed = true)
        dao.upsert(record.toEntity())
        assertEquals(true, dao.getById("compressed")?.toRecord()?.stampCompressed)
    }

    private fun sampleRecord(
        id: String,
        createdAtMs: Long = 100L,
        appliedMs: Long = TimeAdvance.toEpochMillis(LocalDateTime.of(2026, 1, 1, 0, 0, 0)),
    ) = PhotoRecord(
        id = id,
        originalRelativePath = "orig/$id.jpg",
        stampedRelativePath = "stamped/$id.jpg",
        originalContentUri = "content://orig/$id",
        stampedContentUri = "content://stamped/$id",
        appliedTimestampMs = appliedMs,
        source = PhotoSource.CAMERA,
        createdAtMs = createdAtMs,
        albumId = AlbumDefaults.ID,
    )
}
