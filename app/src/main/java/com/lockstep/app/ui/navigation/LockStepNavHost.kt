package com.lockstep.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lockstep.app.AppContainer
import com.lockstep.app.ui.screens.alarms.AlarmsScreen
import com.lockstep.app.ui.screens.alarms.AlarmsViewModel
import com.lockstep.app.ui.screens.reminders.RemindersScreen
import com.lockstep.app.ui.screens.reminders.RemindersViewModel
import com.lockstep.app.ui.screens.routines.RoutineEditorScreen
import com.lockstep.app.ui.screens.routines.RoutineEditorViewModel
import com.lockstep.app.ui.screens.settings.SettingsScreen
import com.lockstep.app.ui.screens.settings.SettingsViewModel
import com.lockstep.app.ui.screens.today.TodayScreen
import com.lockstep.app.ui.screens.today.TodayViewModel

sealed class LockStepTab(val route: String, val label: String, val icon: ImageVector) {
    data object Today : LockStepTab("today", "Today", Icons.Rounded.PlayCircle)
    data object Alarms : LockStepTab("alarms", "Alarms", Icons.Rounded.Alarm)
    data object Reminders : LockStepTab("reminders", "Reminders", Icons.Rounded.NotificationsActive)
    data object Settings : LockStepTab("settings", "Settings", Icons.Rounded.Settings)
}

private val tabs = listOf(
    LockStepTab.Today,
    LockStepTab.Alarms,
    LockStepTab.Reminders,
    LockStepTab.Settings
)

@Composable
fun LockStepNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val showBottomBar = tabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = LockStepTab.Today.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(LockStepTab.Today.route) {
                val vm: TodayViewModel = viewModel(factory = TodayViewModel.Factory(container))
                TodayScreen(
                    viewModel = vm,
                    onCreateRoutine = { navController.navigate("routine_editor/0") },
                    onEditRoutine = { id -> navController.navigate("routine_editor/$id") }
                )
            }
            composable(LockStepTab.Alarms.route) {
                val vm: AlarmsViewModel = viewModel(factory = AlarmsViewModel.Factory(container))
                AlarmsScreen(viewModel = vm)
            }
            composable(LockStepTab.Reminders.route) {
                val vm: RemindersViewModel = viewModel(factory = RemindersViewModel.Factory(container))
                RemindersScreen(viewModel = vm)
            }
            composable(LockStepTab.Settings.route) {
                val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(container))
                SettingsScreen(viewModel = vm)
            }
            composable(
                route = "routine_editor/{routineId}",
                arguments = listOf(navArgument("routineId") { type = NavType.LongType })
            ) { entry ->
                val routineId = entry.arguments?.getLong("routineId") ?: 0L
                val vm: RoutineEditorViewModel = viewModel(
                    factory = RoutineEditorViewModel.Factory(container)
                )
                RoutineEditorScreen(
                    routineId = routineId,
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
