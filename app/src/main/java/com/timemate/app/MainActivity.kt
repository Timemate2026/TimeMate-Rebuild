package com.timemate.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.timemate.app.navigation.AppNavigation
import com.timemate.app.ui.theme.BackgroundLight
import com.timemate.app.ui.theme.TimeMateTheme

class MainActivity : ComponentActivity() {
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (Build.VERSION.SDK_INT >= 31) {
            val manager = getSystemService(AlarmManager::class.java)
            val prompted = getSharedPreferences("timemate_permissions", MODE_PRIVATE)
                .getBoolean("exact_prompted", false)
            if (!manager.canScheduleExactAlarms() && !prompted) {
                getSharedPreferences("timemate_permissions", MODE_PRIVATE).edit()
                    .putBoolean("exact_prompted", true).apply()
                runCatching {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                }
            }
        }

        // Android 14+ may keep full-screen alarm intents disabled until the user grants access.
        if (Build.VERSION.SDK_INT >= 34) {
            val manager = getSystemService(NotificationManager::class.java)
            val prompted = getSharedPreferences("timemate_permissions", MODE_PRIVATE)
                .getBoolean("fullscreen_prompted", false)
            if (!manager.canUseFullScreenIntent() && !prompted) {
                getSharedPreferences("timemate_permissions", MODE_PRIVATE).edit()
                    .putBoolean("fullscreen_prompted", true).apply()
                runCatching {
                    startActivity(
                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                            .setData(Uri.parse("package:$packageName"))
                    )
                }
            }
        }

        setContent {
            TimeMateTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = BackgroundLight) {
                    AppNavigation()
                }
            }
        }
    }
}
