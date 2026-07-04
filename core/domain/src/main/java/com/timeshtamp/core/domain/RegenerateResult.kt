package com.timeshtamp.core.domain

data class RegenerateProgress(
    val current: Int,
    val total: Int,
    val photoId: String,
)

data class RegenerateResult(
    val total: Int,
    val successCount: Int,
    val failureCount: Int,
    val cancelled: Boolean = false,
)
