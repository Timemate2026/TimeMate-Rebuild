package com.timemate.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.timemate.app.ui.screens.AlarmScreen
import com.timemate.app.ui.screens.HomeScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            HomeScreen(
                onNavigate = { route ->
                    // Keep navigation deterministic when returning to the home menu
                    // or tapping the alarm card more than once.
                    navController.navigate(route) {
                        launchSingleTop = true
                        restoreState = true
                        popUpTo("home") { saveState = true }
                    }
                }
            )
        }

        composable("alarm") {
            AlarmScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // بقیه صفحات رو بعداً اضافه می‌کنیم
        composable("reminder") {
            // فعلاً خالی
            HomeScreen(onNavigate = {})
        }
        composable("medicine") {
            HomeScreen(onNavigate = {})
        }
        composable("stopwatch") {
            HomeScreen(onNavigate = {})
        }
        composable("worldclock") {
            HomeScreen(onNavigate = {})
        }
        composable("assistant") {
            HomeScreen(onNavigate = {})
        }
    }
}
