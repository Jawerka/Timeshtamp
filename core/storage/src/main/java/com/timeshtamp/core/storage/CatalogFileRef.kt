package com.timeshtamp.core.storage

data class CatalogFileRef(
    val relativePath: String,
    val displayName: String,
    val contentUri: String,
    val dateTakenMs: Long? = null,
    val dateModifiedSec: Long = 0,
) {
    val isStamped: Boolean
        get() = relativePath.startsWith("${StoragePaths.STAMPED}/")

    val isOriginal: Boolean
        get() = relativePath.startsWith("${StoragePaths.ORIGINALS}/") &&
            !displayName.equals(StoragePaths.NOMEDIA, ignoreCase = true)
}
