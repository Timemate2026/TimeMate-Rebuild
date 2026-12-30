package com.timemate.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.timemate.app.ui.screens.AlarmScreen
import com.timemate.app.ui.screens.HomeScreen
import com.timemate.app.ui.screens.ReminderScreen
import com.timemate.app.ui.screens.StopwatchScreen
import com.timemate.app.ui.screens.WorldClockScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(onNavigate = { route ->
                navController.navigate(route) { launchSingleTop = true }
            })
        }
        composable("alarm") { AlarmScreen(onBack = { navController.popBackStack() }) }
        composable("stopwatch") { StopwatchScreen(onBack = { navController.popBackStack() }) }
        composable("reminder") { ReminderScreen(onBack = { navController.popBackStack() }) }
        composable("medicine") { HomeScreen(onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }) }
        composable("worldclock") { WorldClockScreen(onBack = { navController.popBackStack() }) }
        composable("assistant") { HomeScreen(onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }) }
    }
}
