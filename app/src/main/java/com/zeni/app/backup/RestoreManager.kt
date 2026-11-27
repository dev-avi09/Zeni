package com.zeni.app.backup

import com.zeni.app.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first

class RestoreFailedException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

data class RestorePreview(
    val location: String,
    val displayName: String?,
    val backup: ZeniBackup,
    val summary: BackupSummary,
)

/**
 * Validates a backup before the user confirms, then replaces financial data through
 * the atomic [RestorationDestination]. Preferences are applied after the Room
 * transaction; if that fails, the previous database snapshot is put back.
 */
class RestoreManager(
    private val fileStorage: BackupFileStorage,
    private val destination: RestorationDestination,
    private val userPreferencesRepository: UserPreferencesRepository,
) {

    /** Reads and fully validates the file. No data is changed here. */
    suspend fun preview(location: String): RestorePreview {
        val rawJson = fileStorage.read(location)
        val backup = BackupJson.parse(rawJson)
        return RestorePreview(
            location = location,
            displayName = runCatching { fileStorage.displayName(location) }.getOrNull(),
            backup = backup,
            summary = BackupSummary.from(backup),
        )
    }

    suspend fun restore(preview: RestorePreview) {
        val previousData = try {
            destination.snapshot()
        } catch (error: Exception) {
            throw RestoreFailedException("Restore could not read the current data. Nothing was changed.", error)
        }
        val previousOpeningBalance = try {
            userPreferencesRepository.openingBalancePaise.first()
        } catch (error: Exception) {
            throw RestoreFailedException("Restore could not read current preferences. Nothing was changed.", error)
        }

        try {
            destination.replaceAll(preview.backup.toRestorableData())
        } catch (error: Exception) {
            throw RestoreFailedException("Restore failed. Your existing data was preserved.", error)
        }

        try {
            userPreferencesRepository.setOpeningBalance(
                preview.backup.preferences.openingBalancePaise,
            )
        } catch (error: Exception) {
            try {
                destination.replaceAll(previousData)
                userPreferencesRepository.setOpeningBalance(previousOpeningBalance)
            } catch (rollbackError: Exception) {
                error.addSuppressed(rollbackError)
                throw RestoreFailedException(
                    "Restore failed and automatic rollback could not be completed. Check your data before continuing.",
                    error,
                )
            }
            throw RestoreFailedException(
                "Restore failed while applying preferences. Your existing data was restored.",
                error,
            )
        }
    }
}
