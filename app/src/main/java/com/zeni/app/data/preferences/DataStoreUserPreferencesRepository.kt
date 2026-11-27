package com.zeni.app.data.preferences

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import android.content.Context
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

    private companion object {
        val OpeningBalanceKey = longPreferencesKey("opening_balance_paise")
        val LastExportAtKey = longPreferencesKey("last_export_at_millis")
        val LastExportDisplayNameKey = stringPreferencesKey("last_export_display_name")
    }
}
