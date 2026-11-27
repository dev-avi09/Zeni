package com.zeni.app.presentation.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeni.app.R
import com.zeni.app.backup.BACKUP_FORMAT_VERSION
import com.zeni.app.core.util.Formatters
import com.zeni.app.presentation.components.ZeniTopBar

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri.toString())
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.onRestoreFileSelected(uri.toString())
    }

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
            ZeniTopBar(title = stringResource(R.string.settings_title))
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.data_management),
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            item {
                ActionCard(
                    title = stringResource(R.string.export_backup),
                    description = stringResource(R.string.export_backup_description),
                    buttonLabel = stringResource(R.string.export_backup),
                    enabled = !state.isBusy,
                    onClick = { exportLauncher.launch("zeni-backup.json") },
                    isBusy = state.isBusy,
                )
            }

            item {
                ActionCard(
                    title = stringResource(R.string.restore_backup),
                    description = stringResource(R.string.restore_backup_description),
                    buttonLabel = stringResource(R.string.restore_backup),
                    enabled = !state.isBusy,
                    onClick = {
                        restoreLauncher.launch(arrayOf("application/json"))
                    },
                    isBusy = state.isBusy,
                )
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.backup_information),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        InfoRow(
                            label = stringResource(R.string.backup_format_version, BACKUP_FORMAT_VERSION),
                            value = stringResource(R.string.backup_contents_value),
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.last_export),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        val lastExport = state.lastExportInfo
                        if (lastExport == null) {
                            Text(
                                text = stringResource(R.string.no_export_yet),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        } else {
                            Text(
                                text = stringResource(
                                    R.string.exported_on,
                                    Formatters.formatDateTime(lastExport.exportedAtMillis),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            lastExport.displayName?.let { name ->
                                Text(
                                    text = stringResource(R.string.exported_file, name),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.confirmationVisible) {
        state.restorePreview?.let { preview ->
            AlertDialog(
                onDismissRequest = viewModel::dismissRestoreConfirmation,
                title = { Text(stringResource(R.string.restore_confirm_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.restore_confirm_message))
                        Text(
                            text = stringResource(
                                R.string.restore_confirm_summary,
                                preview.summary.formatVersion,
                                preview.summary.categoryCount,
                                preview.summary.budgetCount,
                                preview.summary.transactionCount,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = stringResource(
                                R.string.restore_confirm_date,
                                Formatters.formatDateTime(preview.summary.exportedAtMillis),
                            ),
                            style = MaterialTheme.typography.bodySmall,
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
                        enabled = !state.isBusy,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun ActionCard(
    title: String,
    description: String,
    buttonLabel: String,
    enabled: Boolean,
    isBusy: Boolean,
    onClick: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = description, style = MaterialTheme.typography.bodyMedium)
            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                enabled = enabled,
            ) {
                Text(buttonLabel)
            }
            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}
