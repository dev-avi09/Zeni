package com.zeni.app.presentation.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeni.app.R
import com.zeni.app.data.profile.ProfileImageStorage
import com.zeni.app.domain.model.ProfileAvatarPreset
import com.zeni.app.domain.model.ThemeMode
import com.zeni.app.presentation.components.AvatarPresetPicker
import com.zeni.app.presentation.components.ProfileAvatar
import com.zeni.app.presentation.components.ZeniTopBar
import com.zeni.app.presentation.theme.primaryInk
import com.zeni.app.core.util.Formatters
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    imageStorage: ProfileImageStorage,
    canNavigateBack: Boolean,
    onNavigateBack: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val avatarBitmap = remember(state.avatarPath) { imageStorage.load(state.avatarPath) }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) viewModel.exportBackup(uri.toString()) }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri -> if (uri != null) viewModel.onRestoreFileSelected(uri.toString()) }

    val pictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri -> if (uri != null) viewModel.changePicture(uri) }

    state.message?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }
    state.error?.let { error ->
        LaunchedEffect(error) {
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            ZeniTopBar(
                title = stringResource(R.string.settings),
                canNavigateBack = canNavigateBack,
                onNavigateBack = onNavigateBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "appearance") {
                SettingsAppearanceCard(
                    selected = state.themeMode,
                    onSelect = viewModel::setThemeMode,
                )
            }

            item(key = "profile") {
                SettingsProfileCard(
                    displayName = state.displayName,
                    avatarBitmap = avatarBitmap,
                    avatarPreset = state.avatarPreset,
                    hasAvatar = state.avatarPath != null || state.avatarPreset != null,
                    isBusy = state.isBusy,
                    onNameChanged = viewModel::onDisplayNameChanged,
                    onSaveName = {
                        focusManager.clearFocus()
                        viewModel.saveDisplayName()
                    },
                    onSelectAvatarPreset = viewModel::selectAvatarPreset,
                    onChangePicture = { pictureLauncher.launch("image/*") },
                    onRemovePicture = viewModel::removePicture,
                    onOpenProfile = onOpenProfile,
                )
            }

            item(key = "data") {
                SettingsDataCard(
                    isBusy = state.isBusy,
                    lastExportInfo = state.lastExportInfo,
                    onExport = { backupLauncher.launch(defaultBackupFileName()) },
                    onRestore = { restoreLauncher.launch("application/json") },
                )
            }

            item(key = "account") {
                SettingsCard(title = stringResource(R.string.account_options)) {
                    Text(
                        text = stringResource(R.string.account_local_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (state.confirmationVisible && state.restorePreview != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissRestoreConfirmation,
            title = { Text(stringResource(R.string.restore_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val preview = state.restorePreview!!
                    Text(
                        text = stringResource(
                            R.string.restore_confirm_summary,
                            preview.summary.formatVersion,
                            preview.summary.categoryCount,
                            preview.summary.budgetCount,
                            preview.summary.transactionCount,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(
                            R.string.restore_confirm_date,
                            Formatters.formatDateTime(preview.backup.exportedAtMillis),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.restore_confirm_message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmRestore,
                    enabled = !state.isBusy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.restore))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissRestoreConfirmation,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    description: String? = null,
    content: @Composable () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SettingsAppearanceCard(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    SettingsCard(
        title = stringResource(R.string.appearance),
        description = stringResource(R.string.appearance_description),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ThemeOption.entries.forEach { option ->
                val isSelected = selected == option.mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.RadioButton) { onSelect(option.mode) }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = isSelected, onClick = { onSelect(option.mode) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(option.labelRes),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(option.descriptionRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primaryInk,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

private enum class ThemeOption(
    val mode: ThemeMode,
    val labelRes: Int,
    val descriptionRes: Int,
) {
    DAY(ThemeMode.DAY, R.string.theme_day, R.string.theme_day_description),
    NIGHT(ThemeMode.NIGHT, R.string.theme_night, R.string.theme_night_description),
    SYSTEM(ThemeMode.SYSTEM, R.string.theme_system, R.string.theme_system_description),
}

@Composable
private fun SettingsProfileCard(
    displayName: String,
    avatarBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    avatarPreset: ProfileAvatarPreset?,
    hasAvatar: Boolean,
    isBusy: Boolean,
    onNameChanged: (String) -> Unit,
    onSaveName: () -> Unit,
    onSelectAvatarPreset: (ProfileAvatarPreset) -> Unit,
    onChangePicture: () -> Unit,
    onRemovePicture: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    SettingsCard(
        title = stringResource(R.string.profile_preferences),
        description = stringResource(R.string.profile_preferences_description),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProfileAvatar(
                imageBitmap = avatarBitmap,
                displayName = displayName,
                avatarPreset = avatarPreset,
                size = 52.dp,
                contentDescription = stringResource(R.string.profile_picture),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName.ifBlank { stringResource(R.string.profile_name_placeholder) },
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.profile_local_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        OutlinedTextField(
            value = displayName,
            onValueChange = onNameChanged,
            label = { Text(stringResource(R.string.profile_name_label)) },
            placeholder = { Text(stringResource(R.string.profile_name_placeholder)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSaveName() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onSaveName,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.save))
            }
            OutlinedButton(
                onClick = onOpenProfile,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.open_profile))
            }
        }
        Text(
            text = stringResource(R.string.choose_avatar),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AvatarPresetPicker(
            selectedPreset = if (avatarBitmap == null) avatarPreset else null,
            onSelectPreset = onSelectAvatarPreset,
            enabled = !isBusy,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onChangePicture,
                enabled = !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.change_profile_picture))
            }
            OutlinedButton(
                onClick = onRemovePicture,
                enabled = hasAvatar && !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.remove_profile_picture))
            }
        }
    }
}

@Composable
private fun SettingsDataCard(
    isBusy: Boolean,
    lastExportInfo: com.zeni.app.domain.repository.LastExportInfo?,
    onExport: () -> Unit,
    onRestore: () -> Unit,
) {
    SettingsCard(
        title = stringResource(R.string.data_management),
        description = stringResource(R.string.data_management_description),
    ) {
        if (isBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Button(
            onClick = onExport,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.export_backup))
        }
        OutlinedButton(
            onClick = onRestore,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.restore_backup))
        }
        if (lastExportInfo != null) {
            val formatted = remember(lastExportInfo.exportedAtMillis) {
                DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
                    .format(java.time.Instant.ofEpochMilli(lastExportInfo.exportedAtMillis)
                        .atZone(java.time.ZoneId.systemDefault()))
            }
            Text(
                text = stringResource(R.string.last_export, formatted),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun defaultBackupFileName(): String {
    val stamp = java.time.LocalDateTime.now().format(
        DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"),
    )
    return "zeni-backup-$stamp.json"
}
