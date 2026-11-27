package com.zeni.app.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

private const val DATA_STORE_NAME = "zeni_preferences"

/** Single on-device DataStore instance for user settings (never synced anywhere). */
val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = DATA_STORE_NAME,
)
