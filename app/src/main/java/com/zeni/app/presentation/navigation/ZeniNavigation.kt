package com.zeni.app.presentation.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.zeni.app.ZeniApplication
import com.zeni.app.backup.BackupManager
import com.zeni.app.backup.RestoreManager
import com.zeni.app.data.profile.ProfileImageStorage
import com.zeni.app.di.AppContainer
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.repository.BudgetRepository
import com.zeni.app.domain.repository.CategoryRepository
import com.zeni.app.domain.repository.TransactionRepository
import com.zeni.app.domain.repository.UserPreferencesRepository
import com.zeni.app.presentation.screens.addtransaction.AddTransactionScreen
import com.zeni.app.presentation.screens.addtransaction.AddTransactionViewModel
import com.zeni.app.presentation.screens.budgets.BudgetsScreen
import com.zeni.app.presentation.screens.budgets.BudgetsViewModel
import com.zeni.app.presentation.screens.dashboard.DashboardScreen
import com.zeni.app.presentation.screens.dashboard.DashboardViewModel
import com.zeni.app.presentation.screens.profile.ProfileScreen
import com.zeni.app.presentation.screens.profile.ProfileViewModel
import com.zeni.app.presentation.screens.reports.ReportsScreen
import com.zeni.app.presentation.screens.reports.ReportsViewModel
import com.zeni.app.presentation.screens.settings.SettingsScreen
import com.zeni.app.presentation.screens.settings.SettingsViewModel
import com.zeni.app.presentation.screens.transactions.TransactionsScreen
import com.zeni.app.presentation.screens.transactions.TransactionsViewModel

private class ZeniViewModelFactory(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val budgetRepository: BudgetRepository,
    private val backupManager: BackupManager,
    private val restoreManager: RestoreManager,
    private val profileImageStorage: ProfileImageStorage,
    private val initialTransactionType: TransactionType = TransactionType.EXPENSE,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(AddTransactionViewModel::class.java) ->
            AddTransactionViewModel(
                transactionRepository = transactionRepository,
                categoryRepository = categoryRepository,
                initialType = initialTransactionType,
            ) as T

        modelClass.isAssignableFrom(TransactionsViewModel::class.java) ->
            TransactionsViewModel(transactionRepository, categoryRepository) as T

        modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
            DashboardViewModel(
                transactionRepository = transactionRepository,
                categoryRepository = categoryRepository,
                budgetRepository = budgetRepository,
                userPreferencesRepository = userPreferencesRepository,
                imageStorage = profileImageStorage,
            ) as T

        modelClass.isAssignableFrom(BudgetsViewModel::class.java) ->
            BudgetsViewModel(
                transactionRepository = transactionRepository,
                categoryRepository = categoryRepository,
                budgetRepository = budgetRepository,
            ) as T

        modelClass.isAssignableFrom(ReportsViewModel::class.java) ->
            ReportsViewModel(
                transactionRepository = transactionRepository,
                categoryRepository = categoryRepository,
                budgetRepository = budgetRepository,
                userPreferencesRepository = userPreferencesRepository,
            ) as T

        modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
            SettingsViewModel(
                backupManager = backupManager,
                restoreManager = restoreManager,
                userPreferencesRepository = userPreferencesRepository,
                imageStorage = profileImageStorage,
            ) as T

        modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
            ProfileViewModel(
                userPreferencesRepository = userPreferencesRepository,
                imageStorage = profileImageStorage,
            ) as T

        else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}

private val TOP_LEVEL_ROUTES = setOf(
    Screen.Home.route,
    Screen.Transactions.route,
    Screen.Budgets.route,
    Screen.Reports.route,
)

@Composable
fun ZeniNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    container: AppContainer = ZeniApplication.container(LocalContext.current),
) {
    fun factory(initialType: TransactionType = TransactionType.EXPENSE) = ZeniViewModelFactory(
        transactionRepository = container.transactionRepository,
        categoryRepository = container.categoryRepository,
        userPreferencesRepository = container.userPreferencesRepository,
        budgetRepository = container.budgetRepository,
        backupManager = container.backupManager,
        restoreManager = container.restoreManager,
        profileImageStorage = container.profileImageStorage,
        initialTransactionType = initialType,
    )

    val appSnackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val showBottomNavigation = backStackEntry?.destination?.route in TOP_LEVEL_ROUTES

    @Composable
    fun addTransactionDestination(initialType: TransactionType) {
        val viewModel: AddTransactionViewModel = viewModel(factory = factory(initialType))
        AddTransactionScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() },
            appSnackbarHostState = appSnackbarHostState,
        )
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(appSnackbarHostState) },
        bottomBar = {
            if (showBottomNavigation) {
                ZeniBottomNavigation(navController = navController)
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Screen.Home.route) {
                val viewModel: DashboardViewModel = viewModel(factory = factory())
                DashboardScreen(
                    viewModel = viewModel,
                    onAddExpense = {
                        navController.navigate(Screen.AddTransaction.routeFor(TransactionType.EXPENSE))
                    },
                    onAddIncome = {
                        navController.navigate(Screen.AddTransaction.routeFor(TransactionType.INCOME))
                    },
                    onEditTransaction = { id ->
                        navController.navigate(Screen.EditTransaction.createRoute(id))
                    },
                    onViewAllTransactions = {
                        navController.navigate(Screen.Transactions.route) {
                            popUpTo(Screen.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenProfile = { navController.navigate(Screen.Profile.route) },
                    onOpenSettings = { navController.navigate(Screen.Settings.route) },
                    onOpenBudgets = {
                        navController.navigate(Screen.Budgets.route) {
                            popUpTo(Screen.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }

            composable(Screen.Transactions.route) {
                val viewModel: TransactionsViewModel = viewModel(factory = factory())
                TransactionsScreen(
                    viewModel = viewModel,
                    onAddTransaction = { navController.navigate(Screen.AddTransaction.route) },
                    onEditTransaction = { id ->
                        navController.navigate(Screen.EditTransaction.createRoute(id))
                    },
                )
            }

            composable(Screen.Budgets.route) {
                val viewModel: BudgetsViewModel = viewModel(factory = factory())
                BudgetsScreen(viewModel = viewModel)
            }

            composable(Screen.Reports.route) {
                val viewModel: ReportsViewModel = viewModel(factory = factory())
                ReportsScreen(viewModel = viewModel)
            }

            composable(Screen.Settings.route) {
                val viewModel: SettingsViewModel = viewModel(factory = factory())
                SettingsScreen(
                    viewModel = viewModel,
                    imageStorage = container.profileImageStorage,
                    canNavigateBack = true,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenProfile = { navController.navigate(Screen.Profile.route) },
                )
            }

            composable(Screen.Profile.route) {
                val viewModel: ProfileViewModel = viewModel(factory = factory())
                ProfileScreen(
                    viewModel = viewModel,
                    imageStorage = container.profileImageStorage,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateSettings = { navController.navigate(Screen.Settings.route) },
                )
            }

            composable(Screen.AddTransaction.route) {
                addTransactionDestination(TransactionType.EXPENSE)
            }

            composable(Screen.AddTransaction.RouteWithType) { entry ->
                val initialType = entry.arguments
                    ?.getString(Screen.AddTransaction.TypeArg)
                    ?.let { value -> runCatching { TransactionType.valueOf(value) }.getOrNull() }
                    ?: TransactionType.EXPENSE
                addTransactionDestination(initialType)
            }

            composable(Screen.EditTransaction.Route) { entry ->
                val transactionId = entry.arguments
                    ?.getString(Screen.EditTransaction.Arg)
                    ?.toLongOrNull()
                    ?: 0L
                val viewModel: AddTransactionViewModel = viewModel(factory = factory())
                LaunchedEffect(transactionId) {
                    viewModel.loadTransaction(transactionId)
                }
                AddTransactionScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    appSnackbarHostState = appSnackbarHostState,
                )
            }
        }
    }
}
