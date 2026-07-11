package com.timeshtamp.core.storage

data class SyncResult(
    val imported: Int = 0,
    val updated: Int = 0,
    val skipped: Int = 0,
    val errors: Int = 0,
) {
    val totalChanges: Int get() = imported + updated
}
