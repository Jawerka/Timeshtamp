package com.timeshtamp.core.storage

import com.timeshtamp.core.domain.StampSettings

/**
 * Pure mapping from gallery visibility settings to `.nomedia` placement.
 * Used by [StorageVisibilityManager] — must stay in sync with MediaStore writes.
 */
data class NomediaTargets(
    val nomediaOnRoot: Boolean,
    val nomediaOnOriginals: Boolean,
)

object NomediaPolicy {
    fun targetsFor(settings: StampSettings): NomediaTargets = when {
        settings.hideAllFromGallery -> NomediaTargets(nomediaOnRoot = true, nomediaOnOriginals = false)
        settings.hideOriginalsFromGallery -> NomediaTargets(nomediaOnRoot = false, nomediaOnOriginals = true)
        else -> NomediaTargets(nomediaOnRoot = false, nomediaOnOriginals = false)
    }
}
