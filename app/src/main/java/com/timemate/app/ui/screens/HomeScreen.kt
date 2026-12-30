package com.timemate.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.json.JSONArray
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.timemate.app.R
import com.timemate.app.ui.components.DigitalClock
import com.timemate.app.ui.components.NeoCard
import com.timemate.app.ui.theme.BackgroundLight
import com.timemate.app.ui.theme.PrimaryBlue
import com.timemate.app.ui.theme.TextPrimary

data class HomeItem(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val route: String
)

@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val alarmPrefs = remember(context) { context.getSharedPreferences("timemate_alarms", 0) }
    var activeAlarmCount by remember { mutableIntStateOf(0) }
    var activeReminderCount by remember { mutableIntStateOf(0) }
    var activeMedicineCount by remember { mutableIntStateOf(0) }
    val medicinePrefs = remember(context) { context.getSharedPreferences("timemate_medicine_v1", 0) }
    val reminderPrefs = remember(context) { context.getSharedPreferences("timemate_reminders", 0) }
    fun refreshActiveAlarms() {
        val raw = alarmPrefs.getString("items", "[]") ?: "[]"
        activeAlarmCount = runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).count { array.optJSONObject(it)?.optBoolean("enabled", true) == true }
        }.getOrDefault(0)
    }
    fun refreshActiveReminders() {
        val raw = reminderPrefs.getString("items", "[]") ?: "[]"
        activeReminderCount = runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).count { array.optJSONObject(it)?.optBoolean("enabled", true) == true }
        }.getOrDefault(0)
    }
    fun refreshActiveMedicines() {
        val raw = medicinePrefs.getString("items", "[]") ?: "[]"
        activeMedicineCount = runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).count { array.optJSONObject(it)?.optBoolean("enabled", true) == true }
        }.getOrDefault(0)
    }
    DisposableEffect(lifecycleOwner, alarmPrefs, reminderPrefs, medicinePrefs) {
        refreshActiveAlarms()
        refreshActiveReminders()
        refreshActiveMedicines()
        val alarmListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "items") refreshActiveAlarms()
        }
        val reminderListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "items") refreshActiveReminders()
        }
        alarmPrefs.registerOnSharedPreferenceChangeListener(alarmListener)
        reminderPrefs.registerOnSharedPreferenceChangeListener(reminderListener)
        val medicineListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "items") refreshActiveMedicines()
        }
        medicinePrefs.registerOnSharedPreferenceChangeListener(medicineListener)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshActiveAlarms()
                refreshActiveReminders()
                refreshActiveMedicines()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            alarmPrefs.unregisterOnSharedPreferenceChangeListener(alarmListener)
            reminderPrefs.unregisterOnSharedPreferenceChangeListener(reminderListener)
            medicinePrefs.unregisterOnSharedPreferenceChangeListener(medicineListener)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val items = listOf(
        HomeItem("بیدارباش", Icons.Rounded.Alarm, "alarm"),
        HomeItem("یادآور", Icons.Rounded.Notifications, "reminder"),
        HomeItem("یادآور دارو", Icons.Rounded.Medication, "medicine"),
        HomeItem("کرنومتر", Icons.Rounded.Timer, "stopwatch"),
        HomeItem("ساعت جهانی", Icons.Rounded.Public, "worldclock"),
        HomeItem("دستیار صوتی", Icons.Rounded.Mic, "assistant")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(top = 20.dp, bottom = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(13.dp, RoundedCornerShape(17.dp), clip = false)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFFFFDF7), Color(0xFFE7D8B8), Color(0xFFB99A62))
                        ),
                        RoundedCornerShape(17.dp)
                    )
                    .border(1.dp, Color(0xFFB99A62), RoundedCornerShape(17.dp))
                    .padding(4.dp)
                    .graphicsLayer {
                        rotationY = -9f
                        rotationX = 5f
                        cameraDistance = 18f * density
                        shadowElevation = 9.dp.toPx()
                        shape = RoundedCornerShape(13.dp)
                        clip = true
                    }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.timemate_launcher),
                    contentDescription = "TimeMate",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = "TimeMate",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .wrapContentWidth()
                .border(1.dp, Color(0xFFD8C8A6), RoundedCornerShape(22.dp))
                .background(Color(0xFFFFFEFB), RoundedCornerShape(22.dp))
        ) {
            DigitalClock()
        }
        Spacer(modifier = Modifier.height(24.dp))

        // Anchor all six cards near the bottom edge of the screen.
        Spacer(modifier = Modifier.weight(1f))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            userScrollEnabled = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(460.dp)
                .padding(bottom = 38.dp)
        ) {
            items(items) { item ->
                HomeMenuCard(
                    modifier = Modifier.fillMaxWidth().height(130.dp),
                    onClick = { onNavigate(item.route) }
                ) {
                    Box(Modifier.fillMaxSize()) {
                    val badgeCount = when (item.route) {
                        "alarm" -> activeAlarmCount
                        "reminder" -> activeReminderCount
                        "medicine" -> activeMedicineCount
                        else -> 0
                    }
                    if (badgeCount > 0) {
                        val badgeBackground = when (item.route) {
                            "reminder" -> Color(0xFFEDE7FA)
                            "medicine" -> Color(0xFFE2F0EA)
                            else -> Color(0xFFF7F0E2)
                        }
                        val badgeBorder = when (item.route) {
                            "reminder" -> Color(0xFF9A87D1)
                            "medicine" -> Color(0xFF5C9B83)
                            else -> Color(0xFFB89453)
                        }
                        val badgeText = when (item.route) {
                            "reminder" -> Color(0xFF59468F)
                            "medicine" -> Color(0xFF236B55)
                            else -> Color(0xFF765A2D)
                        }
                        Box(
                            modifier = Modifier.align(Alignment.TopEnd)
                                .sizeIn(minWidth = 27.dp, minHeight = 27.dp)
                                .background(badgeBackground, RoundedCornerShape(50))
                                .border(1.dp, badgeBorder, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$badgeCount", color = badgeText, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = item.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                    }
                }
            }
        }
    }
}


@Composable
private fun HomeMenuCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val outerShape = RoundedCornerShape(20.dp)
    val innerShape = RoundedCornerShape(15.dp)

    Box(
        modifier = modifier
            .clip(outerShape)
            .background(Color.White)
            .border(2.dp, Color(0xFF171717), outerShape)
            .clickable(onClick = onClick)
            .padding(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .background(Color.White)
                .border(1.dp, Color(0xFF444444), innerShape)
                .padding(10.dp),
            content = content
        )
    }
}
