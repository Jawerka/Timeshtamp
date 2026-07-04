package com.timeshtamp.core.storage

import com.timeshtamp.core.domain.StampSettings

/**
 * Pure mapping from gallery visibility settings to `.nomedia` placement.
 * Originals are always hidden from the system gallery (invariant).
 */
data class NomediaTargets(
    val nomediaOnRoot: Boolean,
    val nomediaOnOriginals: Boolean = true,
)

object NomediaPolicy {
    fun targetsFor(settings: StampSettings): NomediaTargets = NomediaTargets(
        nomediaOnRoot = settings.hideAllFromGallery,
        nomediaOnOriginals = true,
    )
}
