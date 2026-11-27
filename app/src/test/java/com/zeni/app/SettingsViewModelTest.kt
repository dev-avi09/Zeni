package com.zeni.app

import com.zeni.app.backup.BACKUP_FORMAT_VERSION
import com.zeni.app.backup.BackupCategory
import com.zeni.app.backup.BackupData
import com.zeni.app.backup.BackupJson
import com.zeni.app.backup.BackupManager
import com.zeni.app.backup.BackupPreferences
import com.zeni.app.backup.RestoreManager
import com.zeni.app.backup.ZeniBackup
import com.zeni.app.domain.model.ThemeMode
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.presentation.screens.settings.SettingsViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val location = "Downloads/zeni-backup.json"
    private lateinit var storage: FakeBackupFileStorage
    private lateinit var destination: FakeRestorationDestination
    private lateinit var preferences: FakeUserPreferencesRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        storage = FakeBackupFileStorage().apply {
            files[location] = BackupJson.serialize(validBackup())
        }
        destination = FakeRestorationDestination()
        preferences = FakeUserPreferencesRepository().apply { seed(777L) }
        viewModel = SettingsViewModel(
            backupManager = BackupManager(
                userPreferencesRepository = preferences,
                transactionRepository = FakeTransactionRepository(),
                categoryRepository = FakeCategoryRepository(),
                budgetRepository = FakeBudgetRepository(),
                fileStorage = storage,
                clock = { EXPORTED_AT },
            ),
            restoreManager = RestoreManager(storage, destination, preferences),
            userPreferencesRepository = preferences,
        )
    }

    @Test
    fun rapidExportTapsWriteOnce() = runTest {
        val gate = CompletableDeferred<Unit>()
        storage.beforeWrite = { gate.await() }
        val exportLocation = "Downloads/first.json"

        viewModel.exportBackup(exportLocation)
        viewModel.exportBackup("Downloads/second.json")
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, storage.writeCount)
        assertTrue(storage.files.containsKey(exportLocation))
        assertFalse(storage.files.containsKey("Downloads/second.json"))
        assertFalse(viewModel.uiState.value.isBusy)
    }

    @Test
    fun rapidPreviewSelectionsReadOnce() = runTest {
        val gate = CompletableDeferred<Unit>()
        storage.beforeRead = { gate.await() }

        viewModel.onRestoreFileSelected(location)
        viewModel.onRestoreFileSelected(location)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, storage.readCount)
        assertTrue(viewModel.uiState.value.confirmationVisible)
        assertNotNull(viewModel.uiState.value.restorePreview)
        assertFalse(viewModel.uiState.value.isBusy)
    }

    @Test
    fun rapidConfirmTapsRestoreOnceAndDismissIsIgnoredWhileBusy() = runTest {
        viewModel.onRestoreFileSelected(location)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.confirmationVisible)

        val gate = CompletableDeferred<Unit>()
        destination.beforeReplace = { gate.await() }

        viewModel.confirmRestore()
        viewModel.confirmRestore()
        viewModel.dismissRestoreConfirmation()
        assertTrue("Dismissal must not interrupt an in-flight restore", viewModel.uiState.value.confirmationVisible)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, destination.replacements.size)
        assertFalse(viewModel.uiState.value.confirmationVisible)
        assertFalse(viewModel.uiState.value.isBusy)
        assertEquals("Backup restored successfully.", viewModel.uiState.value.message)
    }

    @Test
    fun storageWriteFailureIsReportedAndBusyStateIsCleared() = runTest {
        storage.failOnWrite = true

        viewModel.exportBackup(location)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.error)
        assertTrue(state.error!!.contains("not writable", ignoreCase = true))
        assertFalse(state.isBusy)

        // A failed action must not leave the guard latched shut.
        storage.failOnWrite = false
        viewModel.exportBackup(location)
        advanceUntilIdle()

        assertEquals(2, storage.writeCount)
        assertTrue(storage.files.containsKey(location))
        assertFalse(viewModel.uiState.value.isBusy)
    }

    @Test
    fun corruptedBackupPreviewSurfacesErrorWithoutOpeningConfirmation() = runTest {
        storage.files[location] = "{ not json"

        viewModel.onRestoreFileSelected(location)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.error)
        assertTrue(state.error!!.contains("corrupted", ignoreCase = true))
        assertFalse(state.confirmationVisible)
        assertFalse(state.isBusy)
        assertTrue(destination.replacements.isEmpty())
    }

    @Test
    fun restoreFailureClosesConfirmationAndSurfacesError() = runTest {
        destination.failOnReplace = true
        viewModel.onRestoreFileSelected(location)
        advanceUntilIdle()

        viewModel.confirmRestore()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.error)
        assertTrue(state.error!!.contains("existing data was preserved", ignoreCase = true))
        assertFalse(state.confirmationVisible)
        assertFalse(state.isBusy)
        assertTrue(preferences.savedValues.isEmpty())
    }

    @Test
    fun appearanceAndNamePreferencesArePersistedLocally() = runTest {
        preferences.seedProfile(name = "Old Name", mode = ThemeMode.SYSTEM)

        viewModel.setThemeMode(ThemeMode.NIGHT)
        viewModel.onDisplayNameChanged("  Avi Sharma  ")
        viewModel.saveDisplayName()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(ThemeMode.NIGHT, state.themeMode)
        assertEquals("Avi Sharma", state.displayName)
        assertEquals(listOf(ThemeMode.NIGHT), preferences.savedThemeModes)
        assertEquals(listOf("Avi Sharma"), preferences.savedDisplayNames)
    }

    @Test
    fun clearingDisplayNameRemovesItFromLocalPreferences() = runTest {
        preferences.seedProfile(name = "Avi Sharma")

        viewModel.onDisplayNameChanged("   ")
        viewModel.saveDisplayName()
        advanceUntilIdle()

        assertEquals("", viewModel.uiState.value.displayName)
        assertEquals(listOf<String?>(null), preferences.savedDisplayNames)
    }

    private fun validBackup() = ZeniBackup(
        formatVersion = BACKUP_FORMAT_VERSION,
        exportedAtMillis = EXPORTED_AT,
        preferences = BackupPreferences(1_000L),
        data = BackupData(
            categories = listOf(
                BackupCategory(
                    id = 1L,
                    name = "Salary",
                    icon = "wallet",
                    type = TransactionType.INCOME,
                    isDefault = true,
                    isArchived = false,
                ),
            ),
            budgets = emptyList(),
            transactions = emptyList(),
        ),
    )

    private companion object {
        const val EXPORTED_AT = 1_700_000_000_000L
    }
}
