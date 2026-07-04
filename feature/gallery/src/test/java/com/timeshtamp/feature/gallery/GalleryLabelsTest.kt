package com.timeshtamp.feature.gallery

import org.junit.Assert.assertEquals
import org.junit.Test

class GalleryLabelsTest {
    @Test
    fun photoCount_russianPlural() {
        assertEquals("1 фотография", GalleryLabels.photoCount(1))
        assertEquals("2 фотографии", GalleryLabels.photoCount(2))
        assertEquals("5 фотографий", GalleryLabels.photoCount(5))
        assertEquals("11 фотографий", GalleryLabels.photoCount(11))
    }

    @Test
    fun selectedCount_russianPlural() {
        assertEquals("1 выбрана", GalleryLabels.selectedCount(1))
        assertEquals("3 выбраны", GalleryLabels.selectedCount(3))
        assertEquals("5 выбрано", GalleryLabels.selectedCount(5))
    }

    @Test
    fun deletedCount_russianPlural() {
        assertEquals("1 фото удалено", GalleryLabels.deletedCount(1))
        assertEquals("2 фото удалены", GalleryLabels.deletedCount(2))
        assertEquals("5 фото удалено", GalleryLabels.deletedCount(5))
    }
}
