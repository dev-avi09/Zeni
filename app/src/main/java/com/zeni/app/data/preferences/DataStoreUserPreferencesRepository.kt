package com.zeni.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zeni.app.domain.model.ProfileAvatarPreset
import com.zeni.app.domain.model.ThemeMode
import com.zeni.app.domain.repository.LastExportInfo
import com.zeni.app.domain.repository.UserPreferencesRepository
import com.zeni.app.preferences.userPreferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStoreUserPreferencesRepository(
    context: Context,
) : UserPreferencesRepository {

    private val dataStore = context.applicationContext.userPreferencesDataStore

    override val openingBalancePaise: Flow<Long?> = dataStore.data.map { preferences ->
        preferences[OpeningBalanceKey]
    }

    override val lastExportInfo: Flow<LastExportInfo?> = dataStore.data.map { preferences ->
        val exportedAt = preferences[LastExportAtKey] ?: return@map null
        LastExportInfo(
            exportedAtMillis = exportedAt,
            displayName = preferences[LastExportDisplayNameKey],
        )
    }

    override val displayName: Flow<String?> = dataStore.data.map { preferences ->
        preferences[DisplayNameKey]?.takeIf { it.isNotBlank() }
    }

    override val avatarPath: Flow<String?> = dataStore.data.map { preferences ->
        preferences[AvatarPathKey]?.takeIf { it.isNotBlank() }
    }

    override val avatarPreset: Flow<ProfileAvatarPreset?> = dataStore.data.map { preferences ->
        preferences[AvatarPresetKey]?.let { raw ->
            runCatching { ProfileAvatarPreset.valueOf(raw) }.getOrNull()
        }
    }

    override val themeMode: Flow<ThemeMode> = dataStore.data.map { preferences ->
        runCatching { ThemeMode.valueOf(preferences[ThemeModeKey] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    override suspend fun setOpeningBalance(paise: Long?) {
        dataStore.edit { preferences ->
            if (paise == null) {
                preferences.remove(OpeningBalanceKey)
            } else {
                preferences[OpeningBalanceKey] = paise
            }
        }
    }

    override suspend fun setLastExportInfo(info: LastExportInfo?) {
        dataStore.edit { preferences ->
            if (info == null) {
                preferences.remove(LastExportAtKey)
                preferences.remove(LastExportDisplayNameKey)
            } else {
                preferences[LastExportAtKey] = info.exportedAtMillis
                if (info.displayName == null) {
                    preferences.remove(LastExportDisplayNameKey)
                } else {
                    preferences[LastExportDisplayNameKey] = info.displayName
                }
            }
        }
    }

    override suspend fun setDisplayName(name: String?) {
        dataStore.edit { preferences ->
            val cleaned = name?.trim()?.takeIf { it.isNotEmpty() }
            if (cleaned == null) {
                preferences.remove(DisplayNameKey)
            } else {
                preferences[DisplayNameKey] = cleaned
            }
        }
    }

    override suspend fun setAvatarPath(path: String?) {
        dataStore.edit { preferences ->
            if (path.isNullOrBlank()) {
                preferences.remove(AvatarPathKey)
            } else {
                preferences[AvatarPathKey] = path
            }
        }
    }

    override suspend fun setAvatarPreset(preset: ProfileAvatarPreset?) {
        dataStore.edit { preferences ->
            if (preset == null) {
                preferences.remove(AvatarPresetKey)
            } else {
                preferences[AvatarPresetKey] = preset.name
            }
        }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[ThemeModeKey] = mode.name
        }
    }

    private companion object {
        val OpeningBalanceKey = longPreferencesKey("opening_balance_paise")
        val LastExportAtKey = longPreferencesKey("last_export_at_millis")
        val LastExportDisplayNameKey = stringPreferencesKey("last_export_display_name")
        val DisplayNameKey = stringPreferencesKey("profile_display_name")
        val AvatarPathKey = stringPreferencesKey("profile_avatar_path")
        val AvatarPresetKey = stringPreferencesKey("profile_avatar_preset")
        val ThemeModeKey = stringPreferencesKey("appearance_mode")
    }
}
