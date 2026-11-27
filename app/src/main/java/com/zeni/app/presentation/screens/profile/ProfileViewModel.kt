package com.zeni.app.presentation.screens.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeni.app.data.profile.ProfileImageStorage
import com.zeni.app.domain.model.ProfileAvatarPreset
import com.zeni.app.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val displayName: String = "",
    val avatarPath: String? = null,
    val avatarPreset: ProfileAvatarPreset? = null,
    val isBusy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class ProfileViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val imageStorage: ProfileImageStorage? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())

    val uiState: StateFlow<ProfileUiState> = _uiState

    init {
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
                    )
                }
            } catch (error: Exception) {
                _uiState.update { it.copy(error = readableError(error, "Unable to save your name.")) }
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
                    _uiState.update { it.copy(error = "That image could not be opened. Please try another.") }
                    return@launch
                }
                userPreferencesRepository.setAvatarPath(path)
                userPreferencesRepository.setAvatarPreset(null)
                if (previousPath != null && previousPath != path) storage.remove(previousPath)
                _uiState.update { it.copy(avatarPath = path, avatarPreset = null, message = "Profile picture updated.") }
            } catch (error: Exception) {
                _uiState.update { it.copy(error = readableError(error, "Unable to update your profile picture.")) }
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
                _uiState.update { it.copy(error = readableError(error, "Unable to update your avatar.")) }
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
                _uiState.update { it.copy(error = readableError(error, "Unable to remove your profile picture.")) }
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    fun clearMessage() = _uiState.update { it.copy(message = null) }

    fun clearError() = _uiState.update { it.copy(error = null) }

    private fun readableError(error: Throwable, fallback: String): String =
        error.message?.takeIf { it.isNotBlank() } ?: fallback
}
