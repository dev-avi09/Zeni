package com.zeni.app.domain.repository

import com.zeni.app.domain.model.ProfileAvatarPreset
import com.zeni.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Locally persisted user settings. Amounts are always Long integer paise. */
interface UserPreferencesRepository {

    /** Null means the user has not configured an opening balance. */
    val openingBalancePaise: Flow<Long?>

    suspend fun setOpeningBalance(paise: Long?)

    /** Details of the most recent manual JSON export performed on this device. */
    val lastExportInfo: Flow<LastExportInfo?>
        get() = flowOf(null)

    suspend fun setLastExportInfo(info: LastExportInfo?) = Unit

    /** Null means the user has not entered a name yet. */
    val displayName: Flow<String?>
        get() = flowOf(null)

    suspend fun setDisplayName(name: String?) = Unit

    /** Internal file path of the locally stored profile photo. */
    val avatarPath: Flow<String?>
        get() = flowOf(null)

    suspend fun setAvatarPath(path: String?) = Unit

    /** Selected built-in avatar preset, or null to show the initial monogram. */
    val avatarPreset: Flow<ProfileAvatarPreset?>
        get() = flowOf(null)

    suspend fun setAvatarPreset(preset: ProfileAvatarPreset?) = Unit

    /** Day, Night or follow the device setting. Defaults to System for existing users. */
    val themeMode: Flow<ThemeMode>
        get() = flowOf(ThemeMode.SYSTEM)

    suspend fun setThemeMode(mode: ThemeMode) = Unit
}

data class LastExportInfo(
    val exportedAtMillis: Long,
    val displayName: String?,
)
