package com.timeshtamp.core.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StampedOriginalMatcherTest {
    @Test
    fun stampedToOriginalName_prefixesOrig() {
        assertEquals("orig_01.jpg", StampedOriginalMatcher.stampedToOriginalName("01.jpg"))
    }

    @Test
    fun extractAlbumSlug_defaultAlbum_emptySlug() {
        assertEquals("", StampedOriginalMatcher.extractAlbumSlug("DCIM/Timeshtamp/stamped/01.jpg"))
    }

    @Test
    fun extractAlbumSlug_namedAlbum_returnsSlug() {
        assertEquals(
            "album_abc123",
            StampedOriginalMatcher.extractAlbumSlug("DCIM/Timeshtamp/stamped/album_abc123/01.jpg"),
        )
    }

    @Test
    fun findOriginal_exactMatchInAlbumFolder() {
        val stamped = ref("DCIM/Timeshtamp/stamped/album_x/01.jpg", "01.jpg")
        val original = ref("DCIM/Timeshtamp/originals/album_x/orig_01.jpg", "orig_01.jpg")
        val all = mapOf(stamped.relativePath to stamped, original.relativePath to original)
        val match = StampedOriginalMatcher.findOriginal(stamped, all, emptySet())
        assertEquals(original.relativePath, match?.relativePath)
    }

    @Test
    fun findOriginal_defaultAlbum_checksImportedAndRootOriginals() {
        val stamped = ref("DCIM/Timeshtamp/stamped/02.jpg", "02.jpg")
        val imported = ref("DCIM/Timeshtamp/originals/imported/orig_02.jpg", "orig_02.jpg")
        val all = mapOf(stamped.relativePath to stamped, imported.relativePath to imported)
        val match = StampedOriginalMatcher.findOriginal(stamped, all, emptySet())
        assertEquals(imported.relativePath, match?.relativePath)
    }

    @Test
    fun findOriginal_skipsAlreadyUsedOriginals() {
        val stamped = ref("DCIM/Timeshtamp/stamped/01.jpg", "01.jpg")
        val original = ref("DCIM/Timeshtamp/originals/orig_01.jpg", "orig_01.jpg")
        val all = mapOf(stamped.relativePath to stamped, original.relativePath to original)
        val match = StampedOriginalMatcher.findOriginal(stamped, all, setOf(original.relativePath))
        assertNull(match)
    }

    @Test
    fun sequenceKey_extractsNumericPrefix() {
        assertEquals("01", StampedOriginalMatcher.sequenceKey("orig_01.jpg"))
        assertEquals("100", StampedOriginalMatcher.sequenceKey("Trip-100.jpg"))
    }

    private fun ref(relativePath: String, displayName: String) = CatalogFileRef(
        relativePath = relativePath,
        displayName = displayName,
        contentUri = "content://test/$displayName",
        dateModifiedSec = 1_700_000_000L,
    )
}
