package com.timemate.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.timemate.app.alarm.AlarmVoiceController
import com.timemate.app.reminder.ReminderItem
import com.timemate.app.reminder.ReminderStore
import com.timemate.app.medicine.MedicineItem
import com.timemate.app.medicine.MedicineStore
import java.util.Calendar
import android.net.Uri
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.timemate.app.ui.screens.AssistantScreen
import com.timemate.app.ui.screens.AlarmScreen
import com.timemate.app.ui.screens.HomeScreen
import com.timemate.app.ui.screens.ReminderScreen
import com.timemate.app.ui.screens.StopwatchScreen
import com.timemate.app.ui.screens.WorldClockScreen
import com.timemate.app.ui.screens.MedicineScreen
import com.timemate.app.ui.screens.GuideScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(onNavigate = { route ->
                navController.navigate(route) { launchSingleTop = true }
            })
        }
        composable("guide") {
            GuideScreen(onBack = { navController.popBackStack() })
        }
        composable("alarm") { AlarmScreen(onBack = { navController.popBackStack() }) }
        composable("stopwatch") { StopwatchScreen(onBack = { navController.popBackStack() }) }
        composable("stopwatch/start") { StopwatchScreen(onBack = { navController.popBackStack() }, autoStart = true) }
        composable("stopwatch/countdown/{duration}") { entry -> StopwatchScreen(onBack = { navController.popBackStack() }, autoCountdownMillis = entry.arguments?.getString("duration")?.toLongOrNull()) }
        composable("reminder") { ReminderScreen(onBack = { navController.popBackStack() }) }
        composable("medicine") { MedicineScreen(onBack = { navController.popBackStack() }) }
        composable("worldclock") { WorldClockScreen(onBack = { navController.popBackStack() }) }
        composable("worldclock/search/{city}") { entry -> WorldClockScreen(onBack = { navController.popBackStack() }, initialQuery = Uri.decode(entry.arguments?.getString("city").orEmpty())) }
        composable("assistant") {
            AssistantScreen(
                onBack = { navController.popBackStack() },
                onStartStopwatch = {
                    navController.navigate("stopwatch/start") { launchSingleTop = true }
                },
                onCreateAlarm = { hour, minute, label ->
                    val saved = AlarmVoiceController.create(context, hour, minute, label)
                    if (saved) navController.navigate("alarm") { launchSingleTop = true }
                    saved
                },
                onCreateReminder = { title, note, hour, minute ->
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                        set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
                        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
                    }
                    val item = ReminderItem(ReminderStore.id(), title, note, cal.timeInMillis, 0, true)
                    runCatching { ReminderStore.put(context, item) }.isSuccess
                },
                onCreateMedicine = { name, dose, interval ->
                    val start = System.currentTimeMillis() + 60_000L
                    val item = MedicineItem(MedicineStore.id(), name, dose, start, interval, 0, 0, 0L, 70, 5, true)
                    runCatching { MedicineStore.put(context, item) }.isSuccess
                },
                onStartCountdown = { duration ->
                    navController.navigate("stopwatch/countdown/" + duration) { launchSingleTop = true }
                },
                onOpenWorldClock = { city ->
                    navController.navigate("worldclock/search/" + Uri.encode(city)) { launchSingleTop = true }
                }
            )
        }
    }
}
