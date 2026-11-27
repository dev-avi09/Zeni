package com.zeni.app.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.zeni.app.R
import com.zeni.app.presentation.theme.primaryInk

@Composable
fun ZeniBottomNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Typed add routes are "add_transaction?type=..." and edit routes are separate entries.
    // Both must keep the Add tab selected, otherwise the nav state looks wrong and tapping
    // the tab pushes a duplicate destination.
    val isAddDestination = currentRoute?.startsWith(Screen.AddTransaction.route) == true ||
        currentRoute?.startsWith("edit_transaction") == true

    // Brand sage is 3.6:1 on cream, which is too low for the small selected label;
    // the darker sage ink keeps selection readable without changing the brand colour.
    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primaryInk,
        selectedTextColor = MaterialTheme.colorScheme.primaryInk,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
    )

    NavigationBar(modifier = modifier) {
        NavigationBarItem(
            colors = navItemColors,
            selected = currentRoute == Screen.Home.route,
            onClick = { navController.navigateTopLevel(Screen.Home.route) },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = null,
                )
            },
            label = { Text(stringResource(R.string.home)) },
        )
        NavigationBarItem(
            colors = navItemColors,
            selected = currentRoute == Screen.Transactions.route,
            onClick = { navController.navigateTopLevel(Screen.Transactions.route) },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.List,
                    contentDescription = null,
                )
            },
            label = { Text(stringResource(R.string.history)) },
        )
        NavigationBarItem(
            colors = navItemColors,
            selected = currentRoute == Screen.Budgets.route,
            onClick = { navController.navigateTopLevel(Screen.Budgets.route) },
            icon = {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = null,
                )
            },
            label = { Text(stringResource(R.string.budgets)) },
        )
        NavigationBarItem(
            colors = navItemColors,
            selected = currentRoute == Screen.Reports.route,
            onClick = { navController.navigateTopLevel(Screen.Reports.route) },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                )
            },
            label = { Text(stringResource(R.string.reports)) },
        )
        NavigationBarItem(
            colors = navItemColors,
            selected = currentRoute == Screen.Settings.route,
            onClick = { navController.navigateTopLevel(Screen.Settings.route) },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = null,
                )
            },
            label = { Text(stringResource(R.string.settings)) },
        )
        NavigationBarItem(
            colors = navItemColors,
            selected = isAddDestination,
            onClick = {
                if (!isAddDestination) {
                    navController.navigateTopLevel(Screen.AddTransaction.route)
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                )
            },
            // Short label keeps all six items readable on 360dp screens.
            label = { Text(stringResource(R.string.add_short)) },
        )
    }
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
