package com.timeshtamp.core.storage

import com.timeshtamp.core.domain.StampSettings
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regression: .nomedia must be created via MediaStore policy branches,
 * not conflating hide-all vs hide-originals (Operation not permitted fix).
 */
class NomediaPolicyTest {
    @Test
    fun hideAll_nomediaOnRootOnly() {
        val targets = NomediaPolicy.targetsFor(
            StampSettings(hideAllFromGallery = true, hideOriginalsFromGallery = true),
        )
        assertEquals(NomediaTargets(nomediaOnRoot = true, nomediaOnOriginals = false), targets)
    }

    @Test
    fun hideOriginalsOnly_nomediaOnOriginalsOnly() {
        val targets = NomediaPolicy.targetsFor(
            StampSettings(hideAllFromGallery = false, hideOriginalsFromGallery = true),
        )
        assertEquals(NomediaTargets(nomediaOnRoot = false, nomediaOnOriginals = true), targets)
    }

    @Test
    fun showAll_noNomedia() {
        val targets = NomediaPolicy.targetsFor(
            StampSettings(hideAllFromGallery = false, hideOriginalsFromGallery = false),
        )
        assertEquals(NomediaTargets(nomediaOnRoot = false, nomediaOnOriginals = false), targets)
    }
}
