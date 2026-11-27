package com.zeni.app.presentation.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeni.app.backup.BackupManager
import com.zeni.app.backup.RestoreManager
import com.zeni.app.backup.RestorePreview
import com.zeni.app.domain.repository.LastExportInfo
import com.zeni.app.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

data class SettingsUiState(
    val isBusy: Boolean = false,
    val lastExportInfo: LastExportInfo? = null,
    val restorePreview: RestorePreview? = null,
    val confirmationVisible: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class SettingsViewModel(
    private val backupManager: BackupManager,
    private val restoreManager: RestoreManager,
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState
    private val actionGuard = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            userPreferencesRepository.lastExportInfo.collect { info ->
                _uiState.update { it.copy(lastExportInfo = info) }
            }
        }
    }

    fun exportBackup(location: String) = launchGuarded(
        fallbackError = "Unable to export the backup. Please choose a writable location and try again.",
    ) {
        val summary = backupManager.exportTo(location)
        "Backup exported: ${summary.categoryCount} categories, ${summary.budgetCount} budgets and " +
            "${summary.transactionCount} transactions."
    }

    fun onRestoreFileSelected(location: String) = launchGuarded(
        fallbackError = "Unable to read this backup file.",
    ) {
        val preview = restoreManager.preview(location)
        _uiState.update { it.copy(restorePreview = preview, confirmationVisible = true) }
        null
    }

    fun confirmRestore() {
        val preview = _uiState.value.restorePreview ?: return
        launchGuarded(fallbackError = "Unable to restore this backup.") {
            try {
                restoreManager.restore(preview)
            } finally {
                _uiState.update { it.copy(restorePreview = null, confirmationVisible = false) }
            }
            "Backup restored successfully."
        }
    }

    fun dismissRestoreConfirmation() {
        // Do not clear the confirmation while a restore is still being applied.
        if (actionGuard.get()) return
        _uiState.update { it.copy(restorePreview = null, confirmationVisible = false) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    /**
     * Compare-and-set makes duplicate taps impossible: only the first caller can start
     * an action, and the busy state is cleared on every exit path.
     */
    private fun launchGuarded(
        fallbackError: String,
        block: suspend () -> String?,
    ) {
        if (!actionGuard.compareAndSet(false, true)) return
        _uiState.update { it.copy(isBusy = true, error = null, message = null) }
        viewModelScope.launch {
            try {
                val successMessage = block()
                _uiState.update { it.copy(message = successMessage) }
            } catch (error: Exception) {
                _uiState.update { it.copy(error = messageFor(error, fallbackError)) }
            } finally {
                _uiState.update { it.copy(isBusy = false) }
                actionGuard.set(false)
            }
        }
    }

    private fun messageFor(error: Throwable, fallback: String): String =
        error.message?.takeIf { it.isNotBlank() } ?: fallback
}
