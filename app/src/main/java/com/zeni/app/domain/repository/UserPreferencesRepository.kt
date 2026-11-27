package com.zeni.app.domain.repository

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
}

data class LastExportInfo(
    val exportedAtMillis: Long,
    val displayName: String?,
)
