package com.timeshtamp.core.storage.prefs

import com.timeshtamp.core.domain.GallerySortMode
import com.timeshtamp.core.domain.LunchBreakSettings
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampFontFamily
import com.timeshtamp.core.domain.StampPreset
import com.timeshtamp.core.domain.StampFontSizeSteps
import com.timeshtamp.core.domain.StampLayoutLimits
import com.timeshtamp.core.domain.StampLayoutMigration
import com.timeshtamp.core.domain.StampPresetDefaults
import com.timeshtamp.core.domain.StampCompressionSettings
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.domain.TimeOffsetLimits

internal fun readAppearance(prefs: androidx.datastore.preferences.core.Preferences): StampAppearance {
    val presetName = prefs[SettingsRepositoryKeys.stampPreset]
    val preset = presetName?.let { runCatching { StampPreset.valueOf(it) }.getOrNull() }
        ?: StampPreset.INDUSTRIAL
    val defaults = StampPresetDefaults.forPreset(preset)
    val insetRight = prefs[SettingsRepositoryKeys.stampInsetRightPercent]
        ?: migrateInsetRight(prefs)
    val insetBottom = prefs[SettingsRepositoryKeys.stampInsetBottomPercent]
        ?: migrateInsetBottom(prefs)
    return StampAppearance(
        preset = preset,
        fontFamily = prefs[SettingsRepositoryKeys.stampFont]?.let {
            runCatching { StampFontFamily.valueOf(it) }.getOrNull()
        } ?: defaults.fontFamily,
        textColorArgb = prefs[SettingsRepositoryKeys.stampTextColor] ?: defaults.textColorArgb,
        outlineEnabled = prefs[SettingsRepositoryKeys.stampOutlineEnabled] ?: defaults.outlineEnabled,
        outlineColorArgb = prefs[SettingsRepositoryKeys.stampOutlineColor] ?: defaults.outlineColorArgb,
        fontSizeStep = prefs[SettingsRepositoryKeys.stampFontSizeStep]
            ?.coerceIn(StampFontSizeSteps.MIN, StampFontSizeSteps.MAX) ?: 0,
        insetRightPercent = insetRight.coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX),
        insetBottomPercent = insetBottom.coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX),
    )
}

private fun migrateInsetRight(prefs: androidx.datastore.preferences.core.Preferences): Float {
    val anchor = prefs[SettingsRepositoryKeys.stampAnchor] ?: "BOTTOM_RIGHT"
    val margin = prefs[SettingsRepositoryKeys.stampMarginPercent] ?: 0.04f
    val offsetX = prefs[SettingsRepositoryKeys.stampOffsetXPercent] ?: 0f
    val offsetY = prefs[SettingsRepositoryKeys.stampOffsetYPercent] ?: 0f
    return StampLayoutMigration.fromLegacy(anchor, margin, offsetX, offsetY).first
}

private fun migrateInsetBottom(prefs: androidx.datastore.preferences.core.Preferences): Float {
    val anchor = prefs[SettingsRepositoryKeys.stampAnchor] ?: "BOTTOM_RIGHT"
    val margin = prefs[SettingsRepositoryKeys.stampMarginPercent] ?: 0.04f
    val offsetX = prefs[SettingsRepositoryKeys.stampOffsetXPercent] ?: 0f
    val offsetY = prefs[SettingsRepositoryKeys.stampOffsetYPercent] ?: 0f
    return StampLayoutMigration.fromLegacy(anchor, margin, offsetX, offsetY).second
}

internal fun writeAppearance(
    prefs: androidx.datastore.preferences.core.MutablePreferences,
    appearance: StampAppearance,
) {
    prefs[SettingsRepositoryKeys.stampPreset] = appearance.preset.name
    prefs[SettingsRepositoryKeys.stampFont] = appearance.fontFamily.name
    prefs[SettingsRepositoryKeys.stampTextColor] = appearance.textColorArgb
    prefs[SettingsRepositoryKeys.stampOutlineEnabled] = appearance.outlineEnabled
    prefs[SettingsRepositoryKeys.stampOutlineColor] = appearance.outlineColorArgb
    prefs[SettingsRepositoryKeys.stampFontSizeStep] = appearance.fontSizeStep
        .coerceIn(StampFontSizeSteps.MIN, StampFontSizeSteps.MAX)
    prefs[SettingsRepositoryKeys.stampInsetRightPercent] = appearance.insetRightPercent
        .coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX)
    prefs[SettingsRepositoryKeys.stampInsetBottomPercent] = appearance.insetBottomPercent
        .coerceIn(StampLayoutLimits.INSET_MIN, StampLayoutLimits.INSET_MAX)
}

internal object SettingsRepositoryKeys {
    val offsetMinSeconds = androidx.datastore.preferences.core.intPreferencesKey("offset_min_seconds")
    val offsetMaxSeconds = androidx.datastore.preferences.core.intPreferencesKey("offset_max_seconds")
    /** @deprecated migrated to [offsetMinSeconds] */
    val offsetMin = androidx.datastore.preferences.core.intPreferencesKey("offset_min_minutes")
    /** @deprecated migrated to [offsetMaxSeconds] */
    val offsetMax = androidx.datastore.preferences.core.intPreferencesKey("offset_max_minutes")
    val randomizeSeconds = androidx.datastore.preferences.core.booleanPreferencesKey("randomize_seconds")
    val hideOriginals = androidx.datastore.preferences.core.booleanPreferencesKey("hide_originals_from_gallery")
    val hideAll = androidx.datastore.preferences.core.booleanPreferencesKey("hide_all_from_gallery")
    val syncExif = androidx.datastore.preferences.core.booleanPreferencesKey("sync_exif_datetime")
    val themeMode = androidx.datastore.preferences.core.stringPreferencesKey("theme_mode")
    val onboardingDone = androidx.datastore.preferences.core.booleanPreferencesKey("onboarding_done")
    val stampPreset = androidx.datastore.preferences.core.stringPreferencesKey("stamp_preset")
    val stampFont = androidx.datastore.preferences.core.stringPreferencesKey("stamp_font")
    val stampTextColor = androidx.datastore.preferences.core.intPreferencesKey("stamp_text_color")
    val stampOutlineEnabled = androidx.datastore.preferences.core.booleanPreferencesKey("stamp_outline_enabled")
    val stampOutlineColor = androidx.datastore.preferences.core.intPreferencesKey("stamp_outline_color")
    val stampFontSizeStep = androidx.datastore.preferences.core.intPreferencesKey("stamp_font_size_step")
    val stampInsetRightPercent = androidx.datastore.preferences.core.floatPreferencesKey("stamp_inset_right_percent")
    val stampInsetBottomPercent = androidx.datastore.preferences.core.floatPreferencesKey("stamp_inset_bottom_percent")
    /** @deprecated migrated to [stampInsetRightPercent] / [stampInsetBottomPercent] */
    val stampAnchor = androidx.datastore.preferences.core.stringPreferencesKey("stamp_anchor")
    /** @deprecated migrated to [stampInsetRightPercent] / [stampInsetBottomPercent] */
    val stampMarginPercent = androidx.datastore.preferences.core.floatPreferencesKey("stamp_margin_percent")
    /** @deprecated migrated to [stampInsetRightPercent] / [stampInsetBottomPercent] */
    val stampOffsetXPercent = androidx.datastore.preferences.core.floatPreferencesKey("stamp_offset_x_percent")
    /** @deprecated migrated to [stampInsetBottomPercent] */
    val stampOffsetYPercent = androidx.datastore.preferences.core.floatPreferencesKey("stamp_offset_y_percent")
    val lastStampDateTimeMs = androidx.datastore.preferences.core.longPreferencesKey("last_stamp_datetime_ms")
    val lunchEnabled = androidx.datastore.preferences.core.booleanPreferencesKey("lunch_enabled")
    val lunchStartMinutes = androidx.datastore.preferences.core.intPreferencesKey("lunch_start_minutes")
    val lunchEndMinutes = androidx.datastore.preferences.core.intPreferencesKey("lunch_end_minutes")
    val gallerySortMode = androidx.datastore.preferences.core.stringPreferencesKey("gallery_sort_mode")
    val selectedAlbumId = androidx.datastore.preferences.core.stringPreferencesKey("selected_album_id")
    val folderTreeUri = androidx.datastore.preferences.core.stringPreferencesKey("folder_tree_uri")
    val compressionTargetMegapixels = androidx.datastore.preferences.core.floatPreferencesKey("compression_target_megapixels")
    val compressionTargetSizeKb = androidx.datastore.preferences.core.intPreferencesKey("compression_target_size_kb")
}

internal fun readStampSettings(prefs: androidx.datastore.preferences.core.Preferences): StampSettings {
    val minSeconds = readOffsetSeconds(
        prefs = prefs,
        secondsKey = SettingsRepositoryKeys.offsetMinSeconds,
        minutesKey = SettingsRepositoryKeys.offsetMin,
        defaultSeconds = TimeOffsetLimits.DEFAULT_MIN_SECONDS,
    )
    val maxSeconds = readOffsetSeconds(
        prefs = prefs,
        secondsKey = SettingsRepositoryKeys.offsetMaxSeconds,
        minutesKey = SettingsRepositoryKeys.offsetMax,
        defaultSeconds = TimeOffsetLimits.DEFAULT_MAX_SECONDS,
    )
    val (offsetMinSeconds, offsetMaxSeconds) = TimeOffsetLimits.normalize(minSeconds, maxSeconds)
    return StampSettings(
        offsetMinSeconds = offsetMinSeconds,
        offsetMaxSeconds = offsetMaxSeconds,
        randomizeSeconds = prefs[SettingsRepositoryKeys.randomizeSeconds] ?: true,
        hideOriginalsFromGallery = true,
        hideAllFromGallery = prefs[SettingsRepositoryKeys.hideAll] ?: false,
        syncExifDateTime = prefs[SettingsRepositoryKeys.syncExif] ?: true,
        lunchBreak = readLunchBreak(prefs),
        appearance = readAppearance(prefs),
        compression = readCompression(prefs),
    )
}

internal fun writeCompression(
    prefs: androidx.datastore.preferences.core.MutablePreferences,
    compression: StampCompressionSettings,
) {
    val normalized = compression.normalized()
    prefs[SettingsRepositoryKeys.compressionTargetMegapixels] = normalized.targetMegapixels
    prefs[SettingsRepositoryKeys.compressionTargetSizeKb] = normalized.targetSizeKb
}

internal fun readCompression(prefs: androidx.datastore.preferences.core.Preferences): StampCompressionSettings {
    val megapixels = prefs[SettingsRepositoryKeys.compressionTargetMegapixels]
        ?: StampCompressionSettings.DEFAULT_TARGET_MEGAPIXELS
    val sizeKb = prefs[SettingsRepositoryKeys.compressionTargetSizeKb]
        ?: StampCompressionSettings.DEFAULT_TARGET_SIZE_KB
    return StampCompressionSettings(
        targetMegapixels = megapixels,
        targetSizeKb = sizeKb,
    ).normalized()
}

internal fun readGallerySortMode(prefs: androidx.datastore.preferences.core.Preferences): GallerySortMode {
    val name = prefs[SettingsRepositoryKeys.gallerySortMode] ?: return GallerySortMode.ASSIGNED_DESC
    return runCatching { GallerySortMode.valueOf(name) }.getOrDefault(GallerySortMode.ASSIGNED_DESC)
}

internal fun readLunchBreak(prefs: androidx.datastore.preferences.core.Preferences): LunchBreakSettings {
    val enabled = prefs[SettingsRepositoryKeys.lunchEnabled] ?: false
    val startMinutes = prefs[SettingsRepositoryKeys.lunchStartMinutes] ?: (12 * 60)
    val endMinutes = prefs[SettingsRepositoryKeys.lunchEndMinutes] ?: (13 * 60)
    val start = minutesToLocalTime(startMinutes.coerceIn(0, 23 * 60 + 59))
    val end = minutesToLocalTime(endMinutes.coerceIn(1, 24 * 60 - 1))
    return if (start.isBefore(end)) {
        LunchBreakSettings(enabled = enabled, start = start, end = end)
    } else {
        LunchBreakSettings(enabled = false)
    }
}

internal fun writeLunchBreak(
    prefs: androidx.datastore.preferences.core.MutablePreferences,
    lunchBreak: LunchBreakSettings,
) {
    prefs[SettingsRepositoryKeys.lunchEnabled] = lunchBreak.enabled
    prefs[SettingsRepositoryKeys.lunchStartMinutes] = localTimeToMinutes(lunchBreak.start)
    prefs[SettingsRepositoryKeys.lunchEndMinutes] = localTimeToMinutes(lunchBreak.end)
}

private fun minutesToLocalTime(totalMinutes: Int): java.time.LocalTime {
    val hours = (totalMinutes / 60).coerceIn(0, 23)
    val minutes = (totalMinutes % 60).coerceIn(0, 59)
    return java.time.LocalTime.of(hours, minutes)
}

private fun localTimeToMinutes(time: java.time.LocalTime): Int =
    time.hour * 60 + time.minute

private fun readOffsetSeconds(
    prefs: androidx.datastore.preferences.core.Preferences,
    secondsKey: androidx.datastore.preferences.core.Preferences.Key<Int>,
    minutesKey: androidx.datastore.preferences.core.Preferences.Key<Int>,
    defaultSeconds: Int,
): Int {
    prefs[secondsKey]?.let { return it.coerceIn(TimeOffsetLimits.MIN_SECONDS, TimeOffsetLimits.MAX_SECONDS) }
    prefs[minutesKey]?.let { return (it * 60).coerceIn(TimeOffsetLimits.MIN_SECONDS, TimeOffsetLimits.MAX_SECONDS) }
    return defaultSeconds
}

internal fun readLastStampDateTime(
    prefs: androidx.datastore.preferences.core.Preferences,
): java.time.LocalDateTime? {
    val epochMs = prefs[SettingsRepositoryKeys.lastStampDateTimeMs] ?: return null
    return com.timeshtamp.core.domain.TimeAdvance.fromEpochMillis(epochMs)
}
