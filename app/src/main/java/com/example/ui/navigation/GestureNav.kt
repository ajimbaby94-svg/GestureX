package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.CockpitScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.MappingsScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.TouchPadScreen
import com.example.ui.theme.DeepCyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TacticalSlate
import com.example.ui.viewmodel.GestureViewModel
import kotlinx.serialization.Serializable

@Serializable
sealed interface GestureRoute {
    @Serializable data object Cockpit : GestureRoute
    @Serializable data object Practice : GestureRoute
    @Serializable data object TouchPad : GestureRoute
    @Serializable data object Mappings : GestureRoute
    @Serializable data object Diagnostics : GestureRoute
}

private data class NavItem(
    val route: GestureRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavItem(GestureRoute.Cockpit, "Cockpit", Icons.Filled.Sensors, Icons.Outlined.Sensors, "nav_cockpit"),
    NavItem(GestureRoute.Practice, "Practice", Icons.Filled.School, Icons.Outlined.School, "nav_practice"),
    NavItem(GestureRoute.TouchPad, "Touch", Icons.Filled.TouchApp, Icons.Outlined.TouchApp, "nav_touch"),
    NavItem(GestureRoute.Mappings, "Mappings", Icons.Filled.Tune, Icons.Outlined.Tune, "nav_mappings"),
    NavItem(GestureRoute.Diagnostics, "Health", Icons.Filled.Build, Icons.Outlined.Build, "nav_diagnostics")
)

@Composable
fun GestureXRootScaffold(
    viewModel: GestureViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    fun navigateTo(route: GestureRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val isExpandedWidth = maxWidth >= 840.dp

        Scaffold(
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = TacticalSlate) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = DeepCyanContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = TacticalSlate) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = DeepCyanContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = GestureRoute.Cockpit,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<GestureRoute.Cockpit> {
                        CockpitScreen(
                            viewModel = viewModel,
                            isExpandedWidth = isExpandedWidth
                        )
                    }
                    composable<GestureRoute.Practice> {
                        PracticeScreen(
                            viewModel = viewModel,
                            isExpandedWidth = isExpandedWidth
                        )
                    }
                    composable<GestureRoute.TouchPad> {
                        TouchPadScreen(viewModel = viewModel)
                    }
                    composable<GestureRoute.Mappings> {
                        MappingsScreen(viewModel = viewModel)
                    }
                    composable<GestureRoute.Diagnostics> {
                        DiagnosticsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
