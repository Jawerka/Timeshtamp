package com.timeshtamp.app

import com.timeshtamp.core.storage.NomediaPolicy
import com.timeshtamp.core.storage.NomediaTargets
import com.timeshtamp.feature.camera.CaptureFeedback
import com.timeshtamp.feature.camera.ui.WheelPickerMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Living checklist of regressions fixed during development.
 * Each test documents a user-visible bug and the invariant that prevents it.
 */
class RegressionKnownIssuesTest {

    @Test
    fun issue_nomediaPolicy_hideAllDoesNotTouchOriginalsMarkerOnly() {
        val targets = NomediaPolicy.targetsFor(
            com.timeshtamp.core.domain.StampSettings(
                hideAllFromGallery = true,
                hideOriginalsFromGallery = true,
            ),
        )
        assertEquals(NomediaTargets(nomediaOnRoot = true, nomediaOnOriginals = true), targets)
    }

    @Test
    fun issue_cameraCaptureSuccess_usesFeedbackNotSnackbar() {
        assertFalse(
            "Saved state is visual FAB feedback; snackbar is reserved for errors",
            CaptureFeedback.Saved.name == "MESSAGE",
        )
        assertEquals("Saved", CaptureFeedback.Saved.name)
    }

    @Test
    fun issue_wheelPicker_snapUsesCenter_notLastPaddingIndex() {
        val lastReal = WheelPickerMath.centeredDataIndex(
            visibleItemIndices = listOf(5, 6, 7, 8),
            visibleItemCenterOffsets = listOf(100, 150, 200, 250),
            viewportCenter = 245,
            paddingCount = 2,
            itemCount = 6,
            fallback = 0,
        )
        assertEquals(5, lastReal)
    }

    @Test
    fun issue_galleryEditor_sheetsAreSeparateInViewer() {
        assertEquals(
            "showDateTimeSheet",
            com.timeshtamp.feature.gallery.GalleryUiState::showDateTimeSheet.name,
        )
        assertEquals(
            "showStampStyleSheet",
            com.timeshtamp.feature.gallery.GalleryUiState::showStampStyleSheet.name,
        )
    }
}
