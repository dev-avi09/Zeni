package com.zeni.app.presentation.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeni.app.R
import com.zeni.app.core.util.Formatters
import com.zeni.app.data.profile.ProfileImageStorage
import com.zeni.app.domain.model.ThemeMode
import com.zeni.app.domain.repository.LastExportInfo
import com.zeni.app.presentation.components.Stage3Avatar
import com.zeni.app.presentation.components.Stage3Header
import com.zeni.app.presentation.components.Stage3Panel
import com.zeni.app.presentation.components.Stage3PresetPicker
import com.zeni.app.presentation.components.Stage3TileShape
import com.zeni.app.presentation.components.ZeniTopBar
import com.zeni.app.presentation.theme.DeepForest
import com.zeni.app.presentation.theme.LimeGreen
import com.zeni.app.presentation.theme.expense
import com.zeni.app.presentation.theme.primaryInk
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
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
        containerColor = MaterialTheme.colorScheme.background,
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
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "intro") {
                Text(
                    text = settingsSubtitle(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "appearance") {
                Stage3Panel {
                    Stage3Header(
                        title = stringResource(R.string.appearance),
                        caption = stringResource(R.string.appearance_description),
                    )
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        ThemeOption.entries.forEach { option ->
                            val isSelected = selectedTheme(state.themeMode, option.mode)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clip(Stage3TileShape)
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .clickable(role = Role.RadioButton) {
                                        viewModel.setThemeMode(option.mode)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { viewModel.setThemeMode(option.mode) },
                                )
                                Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                                    Text(
                                        text = stringResource(option.labelRes),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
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

            item(key = "profile") {
                Stage3Panel {
                    Stage3Header(
                        title = stringResource(R.string.profile_preferences),
                        caption = stringResource(R.string.profile_preferences_description),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Stage3Avatar(
                            imageBitmap = avatarBitmap,
                            displayName = state.displayName,
                            avatarPreset = state.avatarPreset,
                            size = 52.dp,
                            contentDescription = stringResource(R.string.profile_picture),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.displayName.ifBlank {
                                    stringResource(R.string.profile_name_placeholder)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.profile_local_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedTextField(
                        value = state.displayName,
                        onValueChange = viewModel::onDisplayNameChanged,
                        label = { Text(stringResource(R.string.profile_name_label)) },
                        placeholder = { Text(stringResource(R.string.profile_name_placeholder)) },
                        singleLine = true,
                        shape = Stage3TileShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            focusManager.clearFocus()
                            viewModel.saveDisplayName()
                        }),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.saveDisplayName()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LimeGreen,
                                contentColor = DeepForest,
                            ),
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
                        modifier = Modifier.padding(top = 14.dp),
                    )
                    Stage3PresetPicker(
                        selectedPreset = if (avatarBitmap == null) state.avatarPreset else null,
                        onSelectPreset = viewModel::selectAvatarPreset,
                        enabled = !state.isBusy,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 14.dp),
                    ) {
                        OutlinedButton(
                            onClick = { pictureLauncher.launch("image/*") },
                            enabled = !state.isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.change_profile_picture))
                        }
                        OutlinedButton(
                            onClick = viewModel::removePicture,
                            enabled = (state.avatarPath != null || state.avatarPreset != null) && !state.isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.remove_profile_picture))
                        }
                    }
                }
            }

            item(key = "data") {
                Stage3Panel {
                    Stage3Header(
                        title = stringResource(R.string.data_management),
                        caption = stringResource(R.string.data_management_description),
                    )
                    if (state.isBusy) {
                        LinearProgressIndicator(
                            color = LimeGreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                        )
                    }
                    Button(
                        onClick = { backupLauncher.launch(defaultBackupFileName()) },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LimeGreen,
                            contentColor = DeepForest,
                        ),
                    ) {
                        Text(stringResource(R.string.export_backup))
                    }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch("application/json") },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.restore_backup))
                    }
                    val exportInfo = state.lastExportInfo
                    Text(
                        text = if (exportInfo == null) {
                            stringResource(R.string.no_export_yet)
                        } else {
                            stringResource(
                                R.string.last_export,
                                formattedExportDate(exportInfo),
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Text(
                        text = stringResource(R.string.account_local_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }

    if (state.confirmationVisible && state.restorePreview != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissRestoreConfirmation,
            title = {
                Text(
                    text = stringResource(R.string.restore_confirm_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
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
                        color = MaterialTheme.colorScheme.onSurface,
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
                        color = MaterialTheme.colorScheme.expense,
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
private fun settingsSubtitle(): String = stringResource(R.string.settings_subtitle)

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
private fun selectedTheme(current: ThemeMode, option: ThemeMode): Boolean = current == option

@Composable
private fun formattedExportDate(info: LastExportInfo): String =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
        .format(Instant.ofEpochMilli(info.exportedAtMillis).atZone(ZoneId.systemDefault()))

private fun defaultBackupFileName(): String {
    val stamp = LocalDateTime.now().format(
        DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"),
    )
    return "zeni-backup-$stamp.json"
}
