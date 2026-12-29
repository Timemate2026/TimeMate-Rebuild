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
    var activeAlarmCount by remember { mutableIntStateOf(0) }
    fun refreshActiveAlarms() {
        val raw = context.getSharedPreferences("timemate_alarms", 0).getString("items", "[]") ?: "[]"
        activeAlarmCount = runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).count { array.optJSONObject(it)?.optBoolean("enabled", true) == true }
        }.getOrDefault(0)
    }
    DisposableEffect(lifecycleOwner) {
        refreshActiveAlarms()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshActiveAlarms()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
        DigitalClock()
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(bottom = 16.dp)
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

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(items) { item ->
                HomeMenuCard(
                    modifier = Modifier.fillMaxWidth().height(130.dp),
                    onClick = { onNavigate(item.route) }
                ) {
                    Box(Modifier.fillMaxSize()) {
                    if (item.route == "alarm" && activeAlarmCount > 0) {
                        Row(
                            modifier = Modifier.align(Alignment.TopEnd)
                                .background(Color(0xFFF7F0E2), RoundedCornerShape(20.dp))
                                .border(1.dp, Color(0xFFB89453), RoundedCornerShape(20.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = Color(0xFF9A773C), modifier = Modifier.size(12.dp))
                            Text("$activeAlarmCount فعال", color = Color(0xFF765A2D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
