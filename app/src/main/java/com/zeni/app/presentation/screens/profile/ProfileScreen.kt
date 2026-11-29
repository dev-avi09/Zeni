package com.zeni.app.presentation.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeni.app.R
import com.zeni.app.data.profile.ProfileImageStorage
import com.zeni.app.presentation.components.Stage3Avatar
import com.zeni.app.presentation.components.Stage3Header
import com.zeni.app.presentation.components.Stage3Panel
import com.zeni.app.presentation.components.Stage3PresetPicker
import com.zeni.app.presentation.components.Stage3TileShape
import com.zeni.app.presentation.components.ZeniTopBar
import com.zeni.app.presentation.theme.DeepForest
import com.zeni.app.presentation.theme.LimeGreen

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    imageStorage: ProfileImageStorage,
    onNavigateBack: () -> Unit,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val avatarBitmap = remember(state.avatarPath) { imageStorage.load(state.avatarPath) }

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
                title = stringResource(R.string.profile_title),
                canNavigateBack = true,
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
            item(key = "identity") {
                Stage3Panel {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Stage3Avatar(
                            imageBitmap = avatarBitmap,
                            displayName = state.displayName,
                            avatarPreset = state.avatarPreset,
                            size = 96.dp,
                            contentDescription = stringResource(R.string.profile_picture),
                        )
                        Text(
                            text = state.displayName.ifBlank {
                                stringResource(R.string.profile_name_placeholder)
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.profile_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.profile_local_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onNavigateSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LimeGreen,
                                contentColor = DeepForest,
                            ),
                        ) {
                            Text(stringResource(R.string.settings))
                        }
                    }
                }
            }

            item(key = "name") {
                Stage3Panel {
                    Stage3Header(
                        title = stringResource(R.string.profile_name_title),
                        caption = stringResource(R.string.profile_preferences_description),
                    )
                    OutlinedTextField(
                        value = state.displayName,
                        onValueChange = viewModel::onDisplayNameChanged,
                        label = { Text(stringResource(R.string.profile_name_label)) },
                        placeholder = { Text(stringResource(R.string.profile_name_placeholder)) },
                        singleLine = true,
                        shape = Stage3TileShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    )
                    Button(
                        onClick = viewModel::saveDisplayName,
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 12.dp)
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LimeGreen,
                            contentColor = DeepForest,
                        ),
                    ) {
                        Text(stringResource(R.string.save))
                    }
                }
            }

            item(key = "picture") {
                Stage3Panel {
                    Stage3Header(
                        title = stringResource(R.string.profile_picture_title),
                        caption = stringResource(R.string.profile_picture_description),
                    )
                    Text(
                        text = stringResource(R.string.choose_avatar),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                    Stage3PresetPicker(
                        selectedPreset = if (state.avatarPath == null) state.avatarPreset else null,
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
        }
    }
}
