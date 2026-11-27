package com.zeni.app.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.zeni.app.R
import com.zeni.app.presentation.theme.NavigationPalette
import com.zeni.app.presentation.theme.navBudgetPalette
import com.zeni.app.presentation.theme.navHistoryPalette
import com.zeni.app.presentation.theme.navHomePalette
import com.zeni.app.presentation.theme.navReportsPalette

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val iconRes: Int,
    val palette: NavigationPalette,
)

@Composable
fun ZeniBottomNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val destinations = listOf(
        NavDestination(
            route = Screen.Home.route,
            labelRes = R.string.home,
            iconRes = R.drawable.ic_nav_home,
            palette = MaterialTheme.colorScheme.navHomePalette,
        ),
        NavDestination(
            route = Screen.Transactions.route,
            labelRes = R.string.history,
            iconRes = R.drawable.ic_nav_history,
            palette = MaterialTheme.colorScheme.navHistoryPalette,
        ),
        NavDestination(
            route = Screen.Budgets.route,
            labelRes = R.string.budget,
            iconRes = R.drawable.ic_nav_budget,
            palette = MaterialTheme.colorScheme.navBudgetPalette,
        ),
        NavDestination(
            route = Screen.Reports.route,
            labelRes = R.string.reports,
            iconRes = R.drawable.ic_nav_reports,
            palette = MaterialTheme.colorScheme.navReportsPalette,
        ),
    )

    NavigationBar(modifier = modifier) {
        destinations.forEach { destination ->
            val selected = currentRoute == destination.route
            NavigationBarItem(
                selected = selected,
                onClick = { navController.navigateTopLevel(destination.route) },
                icon = {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) {
                                    destination.palette.container
                                } else {
                                    Color.Transparent
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(destination.iconRes),
                            contentDescription = null,
                            tint = if (selected) {
                                destination.palette.icon
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                label = { Text(stringResource(destination.labelRes)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.Unspecified,
                    unselectedIconColor = Color.Unspecified,
                    selectedTextColor = destination.palette.icon,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = Color.Transparent,
                ),
            )
        }
    }
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
