package com.timeshtamp.core.storage

object StoragePaths {
    const val ROOT = "DCIM/Timeshtamp"
    const val ORIGINALS = "$ROOT/originals"
    const val STAMPED = "$ROOT/stamped"
    const val IMPORTED_ORIGINALS = "$ROOT/originals/imported"
    const val NOMEDIA = ".nomedia"
    const val PDF_EXPORTS = "Download/Timeshtamp"

    fun stampedDirForAlbum(slug: String): String =
        if (slug.isBlank()) STAMPED else "$STAMPED/$slug"

    fun originalsDirForAlbum(slug: String): String =
        if (slug.isBlank()) ORIGINALS else "$ORIGINALS/$slug"
}
