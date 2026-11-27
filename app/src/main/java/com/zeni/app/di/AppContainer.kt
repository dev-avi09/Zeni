package com.zeni.app.di

import android.content.Context
import com.zeni.app.backup.AndroidBackupFileStorage
import com.zeni.app.backup.BackupFileStorage
import com.zeni.app.backup.BackupManager
import com.zeni.app.backup.RestorationDestination
import com.zeni.app.backup.RestoreManager
import com.zeni.app.backup.RoomRestorationDestination
import com.zeni.app.data.local.database.ZeniDatabase
import com.zeni.app.data.preferences.DataStoreUserPreferencesRepository
import com.zeni.app.data.profile.AndroidProfileImageStorage
import com.zeni.app.data.profile.ProfileImageStorage
import com.zeni.app.data.repository.BudgetRepositoryImpl
import com.zeni.app.data.repository.CategoryRepositoryImpl
import com.zeni.app.data.repository.TransactionRepositoryImpl
import com.zeni.app.domain.repository.BudgetRepository
import com.zeni.app.domain.repository.CategoryRepository
import com.zeni.app.domain.repository.TransactionRepository
import com.zeni.app.domain.repository.UserPreferencesRepository

/**
 * Lightweight manual dependency container. Repositories are created lazily and share
 * the single Room database instance; no DI framework is needed at this stage.
 */
class AppContainer(private val context: Context) {

    val database: ZeniDatabase by lazy {
        ZeniDatabase.getInstance(context)
    }

    val transactionRepository: TransactionRepository by lazy {
        TransactionRepositoryImpl(database.transactionDao())
    }

    val categoryRepository: CategoryRepository by lazy {
        CategoryRepositoryImpl(database.categoryDao(), database.transactionDao())
    }

    val budgetRepository: BudgetRepository by lazy {
        BudgetRepositoryImpl(database.budgetDao())
    }

    val userPreferencesRepository: UserPreferencesRepository by lazy {
        DataStoreUserPreferencesRepository(context.applicationContext)
    }

    val profileImageStorage: ProfileImageStorage by lazy {
        AndroidProfileImageStorage(context.applicationContext)
    }

    val backupFileStorage: BackupFileStorage by lazy {
        AndroidBackupFileStorage(context.applicationContext)
    }

    val backupManager: BackupManager by lazy {
        BackupManager(
            userPreferencesRepository = userPreferencesRepository,
            transactionRepository = transactionRepository,
            categoryRepository = categoryRepository,
            budgetRepository = budgetRepository,
            fileStorage = backupFileStorage,
        )
    }

    val restorationDestination: RestorationDestination by lazy {
        RoomRestorationDestination(database)
    }

    val restoreManager: RestoreManager by lazy {
        RestoreManager(
            fileStorage = backupFileStorage,
            destination = restorationDestination,
            userPreferencesRepository = userPreferencesRepository,
        )
    }
}
