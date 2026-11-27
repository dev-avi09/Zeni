package com.zeni.app

import com.zeni.app.backup.BACKUP_FORMAT_VERSION
import com.zeni.app.backup.BackupJson
import com.zeni.app.backup.BackupManager
import com.zeni.app.backup.BackupSummary
import com.zeni.app.backup.BackupValidationException
import com.zeni.app.backup.RestorableData
import com.zeni.app.backup.RestoreFailedException
import com.zeni.app.backup.RestoreManager
import com.zeni.app.backup.toRestorableData
import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.repository.LastExportInfo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackupRestoreTest {

    private val location = "Downloads/zeni-backup.json"

    @Test
    fun exportBackup_includesAllDataPreferencesVersionAndTimestamp() = runTest {
        val storage = FakeBackupFileStorage()
        val preferences = FakeUserPreferencesRepository().apply { seed(15_000L) }
        val manager = backupManager(storage, preferences)

        val summary = manager.exportTo(location)

        val exported = BackupJson.parse(storage.files.getValue(location))
        assertEquals(sampleBackup(), exported)
        assertEquals(BackupSummary.from(sampleBackup()), summary)
        assertEquals(
            LastExportInfo(EXPORTED_AT, "zeni-backup.json"),
            preferences.lastExportInfo.first(),
        )
    }

    @Test
    fun restoreBackup_preservesOpeningBalance() = runTest {
        val storage = writeBackup(sampleBackup())
        val destination = FakeRestorationDestination(existingData())
        val preferences = FakeUserPreferencesRepository().apply { seed(777L) }
        val manager = restoreManager(storage, destination, preferences)

        val preview = manager.preview(location)
        manager.restore(preview)

        assertEquals(15_000L, preferences.openingBalancePaise.first())
        assertEquals(sampleBackup().toRestorableData(), destination.data)
    }

    @Test
    fun restoreBackup_preservesCategoryTransactionRelationship() = runTest {
        val storage = writeBackup(sampleBackup())
        val destination = FakeRestorationDestination(existingData())
        val manager = restoreManager(storage, destination, FakeUserPreferencesRepository())

        manager.restore(manager.preview(location))

        val transaction = destination.data.transactions.single()
        val category = destination.data.categories.single { it.id == transaction.categoryId }
        assertEquals(2L, category.id)
        assertEquals("Food", category.name)
        assertEquals(TransactionType.EXPENSE, category.type)
        assertEquals(transaction.type, category.type)
    }

    @Test
    fun restoreBackup_restoresBudgets() = runTest {
        val storage = writeBackup(sampleBackup())
        val destination = FakeRestorationDestination(existingData())
        val manager = restoreManager(storage, destination, FakeUserPreferencesRepository())

        manager.restore(manager.preview(location))

        assertEquals(sampleBackup().data.budgets, destination.data.budgets)
        assertEquals(10L, destination.data.budgets.single().id)
        assertEquals(5_000L, destination.data.budgets.single().amount)
    }

    @Test
    fun restoreBackup_rejectsCorruptedJson() = runTest {
        val storage = FakeBackupFileStorage().apply {
            files[location] = "{ this is not valid JSON"
        }
        val manager = restoreManager(storage, FakeRestorationDestination(), FakeUserPreferencesRepository())

        val error = assertFailsWith<BackupValidationException> { manager.preview(location) }
        assertTrue(error.message.orEmpty().contains("corrupted", ignoreCase = true))
    }

    @Test
    fun restoreBackup_rejectsUnsupportedVersion() = runTest {
        val backup = sampleBackup().copy(formatVersion = BACKUP_FORMAT_VERSION + 1)
        val manager = restoreManager(writeBackup(backup), FakeRestorationDestination(), FakeUserPreferencesRepository())

        val error = assertFailsWith<BackupValidationException> { manager.preview(location) }
        assertTrue(error.message.orEmpty().contains("Unsupported backup version", ignoreCase = true))
    }

    @Test
    fun restoreBackup_rejectsDuplicateIdentifiers() = runTest {
        val backup = sampleBackup()
        val duplicated = backup.copy(
            data = backup.data.copy(
                transactions = backup.data.transactions +
                    backup.data.transactions.first().copy(description = "Duplicate"),
            ),
        )
        val manager = restoreManager(writeBackup(duplicated), FakeRestorationDestination(), FakeUserPreferencesRepository())

        val error = assertFailsWith<BackupValidationException> { manager.preview(location) }
        assertTrue(error.message.orEmpty().contains("Duplicate transaction identifier", ignoreCase = true))
    }

    @Test
    fun restoreBackup_rejectsInvalidMonetaryValues() = runTest {
        val backup = sampleBackup()
        val invalidTransaction = backup.copy(
            data = backup.data.copy(
                transactions = listOf(backup.data.transactions.first().copy(amount = 0L)),
            ),
        )
        val invalidBudget = backup.copy(
            data = backup.data.copy(
                budgets = listOf(backup.data.budgets.first().copy(amount = -1L)),
            ),
        )
        val invalidOpeningBalance = backup.copy(
            preferences = backup.preferences.copy(openingBalancePaise = -1L),
        )

        listOf(invalidTransaction, invalidBudget, invalidOpeningBalance).forEach { invalid ->
            val manager = restoreManager(
                writeBackup(invalid),
                FakeRestorationDestination(),
                FakeUserPreferencesRepository(),
            )
            assertFailsWith<BackupValidationException> { manager.preview(location) }
        }
    }

    @Test
    fun restoreBackup_failedDatabaseReplaceKeepsExistingData() = runTest {
        val storage = writeBackup(sampleBackup())
        val oldData = existingData()
        val destination = FakeRestorationDestination(oldData).apply { failOnReplace = true }
        val preferences = FakeUserPreferencesRepository().apply { seed(777L) }
        val manager = restoreManager(storage, destination, preferences)

        val error = assertFailsWith<RestoreFailedException> {
            manager.restore(manager.preview(location))
        }

        assertTrue(error.message.orEmpty().contains("existing data was preserved", ignoreCase = true))
        assertEquals(oldData, destination.data)
        assertEquals(777L, preferences.openingBalancePaise.first())
        assertTrue(preferences.savedValues.isEmpty())
    }

    @Test
    fun restoreBackup_failedPreferenceWriteRollsBackDatabase() = runTest {
        val storage = writeBackup(sampleBackup())
        val oldData = existingData()
        val destination = FakeRestorationDestination(oldData)
        val preferences = FakeUserPreferencesRepository().apply {
            seed(777L)
            failNextSet = true
        }
        val manager = restoreManager(storage, destination, preferences)

        val error = assertFailsWith<RestoreFailedException> {
            manager.restore(manager.preview(location))
        }

        assertTrue(error.message.orEmpty().contains("existing data was restored", ignoreCase = true))
        assertEquals(oldData, destination.data)
        assertEquals(777L, preferences.openingBalancePaise.first())
    }

    @Test
    fun restoreBackup_rejectsEmptyBackupFile() = runTest {
        val storage = FakeBackupFileStorage()
        val manager = restoreManager(storage, FakeRestorationDestination(), FakeUserPreferencesRepository())

        listOf("", "   \n\t").forEach { content ->
            storage.files[location] = content
            val error = assertFailsWith<BackupValidationException> { manager.preview(location) }
            assertTrue(error.message.orEmpty().contains("empty", ignoreCase = true))
        }
    }

    @Test
    fun restoreBackup_rejectsMissingRequiredFields() = runTest {
        val root = Json.parseToJsonElement(BackupJson.serialize(sampleBackup())) as JsonObject
        val jsonWithoutPreferences = JsonObject(root.toMap() - "preferences").toString()
        val storage = FakeBackupFileStorage().apply { files[location] = jsonWithoutPreferences }
        val manager = restoreManager(storage, FakeRestorationDestination(), FakeUserPreferencesRepository())

        val error = assertFailsWith<BackupValidationException> { manager.preview(location) }
        assertTrue(error.message.orEmpty().contains("Missing required field", ignoreCase = true))
    }

    @Test
    fun restoreBackup_rejectsInvalidCategoryReferences() = runTest {
        val backup = sampleBackup()
        val invalid = backup.copy(
            data = backup.data.copy(
                transactions = listOf(backup.data.transactions.first().copy(categoryId = 999L)),
            ),
        )
        val manager = restoreManager(
            writeBackup(invalid),
            FakeRestorationDestination(),
            FakeUserPreferencesRepository(),
        )

        val error = assertFailsWith<BackupValidationException> { manager.preview(location) }
        assertTrue(error.message.orEmpty().contains("missing category", ignoreCase = true))
    }

    @Test
    fun restoreBackup_invalidFileLeavesExistingDataUntouched() = runTest {
        val oldData = existingData()
        val destination = FakeRestorationDestination(oldData)
        val preferences = FakeUserPreferencesRepository().apply { seed(777L) }
        val storage = FakeBackupFileStorage().apply { files[location] = "{ broken json" }
        val manager = restoreManager(storage, destination, preferences)

        assertFailsWith<BackupValidationException> { manager.preview(location) }

        assertEquals(oldData, destination.data)
        assertTrue(destination.replacements.isEmpty())
        assertTrue(preferences.savedValues.isEmpty())
    }

    @Test
    fun restoreBackup_missingOrUnreadableFileLeavesExistingDataUntouched() = runTest {
        val oldData = existingData()
        val destination = FakeRestorationDestination(oldData)
        val preferences = FakeUserPreferencesRepository().apply { seed(777L) }

        val missingManager = restoreManager(FakeBackupFileStorage(), destination, preferences)
        val missingError = assertFailsWith<RuntimeException> { missingManager.preview(location) }
        assertTrue(missingError.message.orEmpty().contains("no longer exists", ignoreCase = true))

        val unreadableManager = restoreManager(
            writeBackup().apply { failOnRead = true },
            destination,
            preferences,
        )
        val readError = assertFailsWith<RuntimeException> { unreadableManager.preview(location) }
        assertTrue(readError.message.orEmpty().contains("cannot be read", ignoreCase = true))

        assertEquals(oldData, destination.data)
        assertTrue(destination.replacements.isEmpty())
        assertTrue(preferences.savedValues.isEmpty())
    }

    @Test
    fun exportBackup_storageFailureDoesNotRecordExport() = runTest {
        val storage = FakeBackupFileStorage().apply { failOnWrite = true }
        val preferences = FakeUserPreferencesRepository().apply { seed(15_000L) }
        val manager = backupManager(storage, preferences)

        val error = assertFailsWith<RuntimeException> { manager.exportTo(location) }

        assertTrue(error.message.orEmpty().contains("not writable", ignoreCase = true))
        assertEquals(1, storage.writeCount)
        assertTrue(storage.files.isEmpty())
        assertNull(preferences.lastExportInfo.first())
    }

    @Test
    fun restoreBackup_rejectsDuplicateBudgets() = runTest {
        val backup = sampleBackup()
        val duplicated = backup.copy(
            data = backup.data.copy(
                budgets = backup.data.budgets + backup.data.budgets.first().copy(id = 11L),
            ),
        )
        val manager = restoreManager(
            writeBackup(duplicated),
            FakeRestorationDestination(),
            FakeUserPreferencesRepository(),
        )

        val error = assertFailsWith<BackupValidationException> { manager.preview(location) }
        assertTrue(error.message.orEmpty().contains("Duplicate budget", ignoreCase = true))
    }

    @Test
    fun restoreBackup_preservesArchivedCategoryState() = runTest {
        val backup = sampleBackup()
        val archived = backup.copy(
            data = backup.data.copy(
                categories = backup.data.categories.map { it.copy(isArchived = true) },
            ),
        )
        val destination = FakeRestorationDestination(existingData())
        val manager = restoreManager(writeBackup(archived), destination, FakeUserPreferencesRepository())

        manager.restore(manager.preview(location))

        assertTrue(destination.data.categories.isNotEmpty())
        assertTrue(destination.data.categories.all { it.isArchived })
    }

    private fun writeBackup(
        backup: com.zeni.app.backup.ZeniBackup = sampleBackup(),
    ): FakeBackupFileStorage = FakeBackupFileStorage().apply {
        files[location] = BackupJson.serialize(backup)
    }

    private fun backupManager(
        storage: FakeBackupFileStorage,
        preferences: FakeUserPreferencesRepository,
    ): BackupManager {
        val transactions = FakeTransactionRepository().apply {
            seed(*domainTransactions().toTypedArray())
        }
        val categories = FakeCategoryRepository().apply {
            seed(*domainCategories().toTypedArray())
        }
        val budgets = FakeBudgetRepository().apply {
            seed(*domainBudgets().toTypedArray())
        }
        return BackupManager(
            userPreferencesRepository = preferences,
            transactionRepository = transactions,
            categoryRepository = categories,
            budgetRepository = budgets,
            fileStorage = storage,
            clock = { EXPORTED_AT },
        )
    }

    private fun restoreManager(
        storage: FakeBackupFileStorage,
        destination: FakeRestorationDestination,
        preferences: FakeUserPreferencesRepository,
    ): RestoreManager = RestoreManager(storage, destination, preferences)

    private fun sampleBackup(openingBalancePaise: Long? = 15_000L) =
        com.zeni.app.backup.ZeniBackup(
            formatVersion = BACKUP_FORMAT_VERSION,
            exportedAtMillis = EXPORTED_AT,
            preferences = com.zeni.app.backup.BackupPreferences(openingBalancePaise),
            data = com.zeni.app.backup.BackupData(
                categories = listOf(
                    com.zeni.app.backup.BackupCategory(
                        id = 1L,
                        name = "Salary",
                        icon = "wallet",
                        type = TransactionType.INCOME,
                        isDefault = true,
                        isArchived = false,
                    ),
                    com.zeni.app.backup.BackupCategory(
                        id = 2L,
                        name = "Food",
                        icon = "restaurant",
                        type = TransactionType.EXPENSE,
                        isDefault = false,
                        isArchived = false,
                    ),
                ),
                budgets = listOf(
                    com.zeni.app.backup.BackupBudget(
                        id = 10L,
                        categoryId = 2L,
                        amount = 5_000L,
                        month = 11,
                        year = 2026,
                    ),
                ),
                transactions = listOf(
                    com.zeni.app.backup.BackupTransaction(
                        id = 100L,
                        amount = 1_250L,
                        type = TransactionType.EXPENSE,
                        categoryId = 2L,
                        description = "Lunch",
                        date = 1_000L,
                        paymentMethod = "Cash",
                        createdAt = 500L,
                        updatedAt = 600L,
                    ),
                ),
            ),
        )

    private fun existingData(): RestorableData {
        val backup = sampleBackup(openingBalancePaise = 0L)
        return backup.copy(
            data = backup.data.copy(
                categories = listOf(
                    com.zeni.app.backup.BackupCategory(
                        id = 77L,
                        name = "Old category",
                        icon = "wallet",
                        type = TransactionType.EXPENSE,
                        isDefault = false,
                        isArchived = false,
                    ),
                ),
                budgets = emptyList(),
                transactions = emptyList(),
            ),
        ).toRestorableData()
    }

    private fun domainCategories() = listOf(
        Category(id = 1L, name = "Salary", icon = "wallet", type = TransactionType.INCOME, isDefault = true),
        Category(id = 2L, name = "Food", icon = "restaurant", type = TransactionType.EXPENSE),
    )

    private fun domainBudgets() = listOf(
        Budget(id = 10L, categoryId = 2L, amount = 5_000L, month = 11, year = 2026),
    )

    private fun domainTransactions() = listOf(
        Transaction(
            id = 100L,
            amount = 1_250L,
            type = TransactionType.EXPENSE,
            categoryId = 2L,
            description = "Lunch",
            date = 1_000L,
            paymentMethod = "Cash",
            createdAt = 500L,
            updatedAt = 600L,
        ),
    )

    private companion object {
        const val EXPORTED_AT = 1_700_000_000_000L
    }
}
