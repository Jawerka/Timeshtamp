package com.timeshtamp.core.domain

enum class PhotoSource {
    CAMERA,
    IMPORT,
    SHARE,
}

data class PhotoRecord(
    val id: String,
    val originalRelativePath: String,
    val stampedRelativePath: String,
    val originalContentUri: String,
    val stampedContentUri: String,
    val appliedTimestampMs: Long,
    val source: PhotoSource,
    val createdAtMs: Long,
    val stampAppearance: StampAppearance? = null,
    val capturedAtMs: Long? = null,
    val albumId: String? = AlbumDefaults.ID,
    val stampCompressed: Boolean = false,
)

data class StampSettings(
    val offsetMinSeconds: Int = TimeOffsetLimits.DEFAULT_MIN_SECONDS,
    val offsetMaxSeconds: Int = TimeOffsetLimits.DEFAULT_MAX_SECONDS,
    val randomizeSeconds: Boolean = true,
    val hideOriginalsFromGallery: Boolean = true,
    val hideAllFromGallery: Boolean = false,
    val syncExifDateTime: Boolean = true,
    val lunchBreak: LunchBreakSettings = LunchBreakSettings(),
    val appearance: StampAppearance = StampPresetDefaults.forPreset(StampPreset.INDUSTRIAL),
    val compression: StampCompressionSettings = StampCompressionSettings(),
)

data class BatchItemResult(
    val sourceUri: String,
    val outputPath: String? = null,
    val success: Boolean = false,
    val error: String? = null,
    val timestampMs: Long = 0L,
)

data class BatchResult(
    val items: List<BatchItemResult> = emptyList(),
    val outputDir: String? = null,
    val aborted: Boolean = false,
    val abortReason: String? = null,
) {
    val successCount: Int get() = items.count { it.success }
    val failureCount: Int get() = items.count { !it.success }
    val failures: List<BatchItemResult> get() = items.filter { !it.success }
}
