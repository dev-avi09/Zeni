package com.zeni.app.presentation.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeni.app.backup.BackupManager
import com.zeni.app.backup.RestoreManager
import com.zeni.app.backup.RestorePreview
import com.zeni.app.data.profile.ProfileImageStorage
import com.zeni.app.domain.model.ProfileAvatarPreset
import com.zeni.app.domain.model.ThemeMode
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
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val displayName: String = "",
    val avatarPath: String? = null,
    val avatarPreset: ProfileAvatarPreset? = null,
)

class SettingsViewModel(
    private val backupManager: BackupManager,
    private val restoreManager: RestoreManager,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val imageStorage: ProfileImageStorage? = null,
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
        viewModelScope.launch {
            userPreferencesRepository.themeMode.collect { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }
        viewModelScope.launch {
            userPreferencesRepository.displayName.collect { name ->
                _uiState.update { it.copy(displayName = name.orEmpty()) }
            }
        }
        viewModelScope.launch {
            userPreferencesRepository.avatarPath.collect { path ->
                _uiState.update { it.copy(avatarPath = path) }
            }
        }
        viewModelScope.launch {
            userPreferencesRepository.avatarPreset.collect { preset ->
                _uiState.update { it.copy(avatarPreset = preset) }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode, error = null) }
        viewModelScope.launch {
            try {
                userPreferencesRepository.setThemeMode(mode)
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(error = messageFor(error, "Unable to save your appearance preference."))
                }
            }
        }
    }

    fun onDisplayNameChanged(value: String) {
        _uiState.update { it.copy(displayName = value, message = null, error = null) }
    }

    fun saveDisplayName() {
        val name = _uiState.value.displayName.trim()
        viewModelScope.launch {
            try {
                userPreferencesRepository.setDisplayName(name.ifEmpty { null })
                _uiState.update {
                    it.copy(
                        displayName = name,
                        message = if (name.isEmpty()) "Name cleared." else "Name saved.",
                        error = null,
                    )
                }
            } catch (error: Exception) {
                _uiState.update { it.copy(error = messageFor(error, "Unable to save your name.")) }
            }
        }
    }

    fun changePicture(uri: Uri) {
        val storage = imageStorage
        if (storage == null) {
            _uiState.update { it.copy(error = "Profile pictures are unavailable on this device.") }
            return
        }
        val previousPath = _uiState.value.avatarPath
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null, message = null) }
            try {
                val path = storage.save(uri)
                if (path == null) {
                    _uiState.update {
                        it.copy(error = "That image could not be opened. Please try another.")
                    }
                    return@launch
                }
                userPreferencesRepository.setAvatarPath(path)
                userPreferencesRepository.setAvatarPreset(null)
                if (previousPath != null && previousPath != path) storage.remove(previousPath)
                _uiState.update {
                    it.copy(avatarPath = path, avatarPreset = null, message = "Profile picture updated.")
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(error = messageFor(error, "Unable to update your profile picture."))
                }
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    fun selectAvatarPreset(preset: ProfileAvatarPreset) {
        val previousPath = _uiState.value.avatarPath
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null, message = null) }
            try {
                userPreferencesRepository.setAvatarPreset(preset)
                userPreferencesRepository.setAvatarPath(null)
                if (previousPath != null) imageStorage?.remove(previousPath)
                _uiState.update {
                    it.copy(avatarPath = null, avatarPreset = preset, message = "Avatar updated.")
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(error = messageFor(error, "Unable to update your avatar."))
                }
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    fun removePicture() {
        val storage = imageStorage
        val previousPath = _uiState.value.avatarPath
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null, message = null) }
            try {
                userPreferencesRepository.setAvatarPath(null)
                userPreferencesRepository.setAvatarPreset(null)
                if (previousPath != null) storage?.remove(previousPath)
                _uiState.update { it.copy(avatarPath = null, avatarPreset = null, message = "Profile picture removed.") }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(error = messageFor(error, "Unable to remove your profile picture."))
                }
            } finally {
                _uiState.update { it.copy(isBusy = false) }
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
