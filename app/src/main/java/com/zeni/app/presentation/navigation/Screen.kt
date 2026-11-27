package com.zeni.app.presentation.navigation

import com.zeni.app.domain.model.TransactionType

/** Destinations for the app. The dashboard is the start destination. */
sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Transactions : Screen("transactions")
    data object Budgets : Screen("budgets")
    data object Reports : Screen("reports")
    data object Settings : Screen("settings")
    data object Profile : Screen("profile")
    data object AddTransaction : Screen("add_transaction") {
        const val TypeArg = "type"
        const val RouteWithType = "add_transaction?type={$TypeArg}"

        fun routeFor(type: TransactionType): String = "add_transaction?type=${type.name}"
    }

    data class EditTransaction(val transactionId: Long) : Screen(createRoute(transactionId)) {
        companion object {
            const val Route = "edit_transaction/{transactionId}"
            const val Arg = "transactionId"

            fun createRoute(transactionId: Long): String = "edit_transaction/$transactionId"
        }
    }
}
