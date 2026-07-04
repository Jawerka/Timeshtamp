package com.timeshtamp.core.storage

import com.timeshtamp.core.domain.StampSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NomediaPolicyTest {
    @Test
    fun hideAll_nomediaOnRootAndOriginalsAlways() {
        val targets = NomediaPolicy.targetsFor(
            StampSettings(hideAllFromGallery = true, hideOriginalsFromGallery = false),
        )
        assertEquals(NomediaTargets(nomediaOnRoot = true, nomediaOnOriginals = true), targets)
    }

    @Test
    fun hideOriginalsSettingIgnored_originalsAlwaysHidden() {
        val targets = NomediaPolicy.targetsFor(
            StampSettings(hideAllFromGallery = false, hideOriginalsFromGallery = false),
        )
        assertEquals(NomediaTargets(nomediaOnRoot = false, nomediaOnOriginals = true), targets)
    }

    @Test
    fun hideAllOnly_rootMarkerWhenHideAll() {
        val targets = NomediaPolicy.targetsFor(
            StampSettings(hideAllFromGallery = false, hideOriginalsFromGallery = true),
        )
        assertTrue(targets.nomediaOnOriginals)
        assertEquals(false, targets.nomediaOnRoot)
    }
}
