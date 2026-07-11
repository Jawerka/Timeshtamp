package com.timeshtamp.core.storage.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.timeshtamp.core.domain.AppThemeMode
import com.timeshtamp.core.domain.GallerySortMode
import com.timeshtamp.core.domain.StampSettings
import com.timeshtamp.core.domain.TimeAdvance
import com.timeshtamp.core.domain.TimeOffsetLimits
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "timeshtamp_settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val settings: Flow<StampSettings> = context.dataStore.data.map { prefs ->
        readStampSettings(prefs)
    }

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map {
        it[SettingsRepositoryKeys.onboardingDone] ?: false
    }

    val themeMode: Flow<AppThemeMode> = context.dataStore.data.map { prefs ->
        prefs[SettingsRepositoryKeys.themeMode]?.let { name ->
            runCatching { AppThemeMode.valueOf(name) }.getOrNull()
        } ?: AppThemeMode.SYSTEM
    }

    val lastStampDateTime: Flow<LocalDateTime?> = context.dataStore.data.map { prefs ->
        readLastStampDateTime(prefs)
    }

    val gallerySortMode: Flow<GallerySortMode> = context.dataStore.data.map { prefs ->
        readGallerySortMode(prefs)
    }

    val selectedAlbumId: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[SettingsRepositoryKeys.selectedAlbumId]
    }

    val folderTreeUri: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[SettingsRepositoryKeys.folderTreeUri]
    }

    suspend fun setGallerySortMode(mode: GallerySortMode) {
        context.dataStore.edit { it[SettingsRepositoryKeys.gallerySortMode] = mode.name }
    }

    suspend fun setSelectedAlbumId(albumId: String?) {
        context.dataStore.edit { prefs ->
            if (albumId == null) {
                prefs.remove(SettingsRepositoryKeys.selectedAlbumId)
            } else {
                prefs[SettingsRepositoryKeys.selectedAlbumId] = albumId
            }
        }
    }

    suspend fun setLastStampDateTime(dateTime: LocalDateTime) {
        context.dataStore.edit {
            it[SettingsRepositoryKeys.lastStampDateTimeMs] = TimeAdvance.toEpochMillis(dateTime)
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[SettingsRepositoryKeys.themeMode] = mode.name }
    }

    suspend fun updateSettings(transform: (StampSettings) -> StampSettings) {
        context.dataStore.edit { prefs ->
            val current = readStampSettings(prefs)
            val updated = transform(current)
            val (offsetMinSeconds, offsetMaxSeconds) = TimeOffsetLimits.normalize(
                updated.offsetMinSeconds,
                updated.offsetMaxSeconds,
            )
            prefs[SettingsRepositoryKeys.offsetMinSeconds] = offsetMinSeconds
            prefs[SettingsRepositoryKeys.offsetMaxSeconds] = offsetMaxSeconds
            prefs[SettingsRepositoryKeys.randomizeSeconds] = updated.randomizeSeconds
            prefs[SettingsRepositoryKeys.hideAll] = updated.hideAllFromGallery
            prefs[SettingsRepositoryKeys.syncExif] = updated.syncExifDateTime
            writeLunchBreak(prefs, updated.lunchBreak)
            writeAppearance(prefs, updated.appearance)
            writeCompression(prefs, updated.compression)
        }
    }

    suspend fun setOnboardingDone() {
        context.dataStore.edit { it[SettingsRepositoryKeys.onboardingDone] = true }
    }

    suspend fun setFolderTreeUri(uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri == null) {
                prefs.remove(SettingsRepositoryKeys.folderTreeUri)
            } else {
                prefs[SettingsRepositoryKeys.folderTreeUri] = uri
            }
        }
    }
}
