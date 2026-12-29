package com.timemate.app.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import java.util.Locale

private val TimerInk = Color(0xFF202331)
private val TimerAccent = Color(0xFF6D5BD0)
private val TimerMint = Color(0xFF19A58B)

@Composable
fun StopwatchScreen(onBack: () -> Unit) {
    var countdownMode by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var countdownMs by remember { mutableLongStateOf(5 * 60_000L) }
    var remainingMs by remember { mutableLongStateOf(countdownMs) }
    var endAt by remember { mutableLongStateOf(0L) }
    var lastBeepAt by remember { mutableLongStateOf(-1L) }
    val context = LocalContext.current
    val tone = remember { ToneGenerator(AudioManager.STREAM_ALARM, 85) }

    DisposableEffect(tone) { onDispose { tone.release() } }
    BackHandler { if (running) running = false else onBack() }

    LaunchedEffect(running, countdownMode, endAt) {
        if (!running) return@LaunchedEffect
        if (!countdownMode) {
            val startedAt = SystemClock.elapsedRealtime() - elapsedMs
            while (running) {
                elapsedMs = SystemClock.elapsedRealtime() - startedAt
                delay(30)
            }
        } else {
            var nextAlertAt = 0L
            var alerting = false
            while (running) {
                val now = SystemClock.elapsedRealtime()
                remainingMs = endAt - now
                if (remainingMs <= 0L) {
                    remainingMs = -(now - endAt)
                    if (!alerting || now - nextAlertAt >= 5_000L) {
                        alerting = true
                        nextAlertAt = now
                        repeat(3) { index ->
                            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
                            if (index < 2) delay(260)
                        }
                    }
                }
                delay(30)
            }
        }
    }

    val shownMs = if (countdownMode) remainingMs else elapsedMs
    val absMs = kotlin.math.abs(shownMs)
    val minutes = absMs / 60_000
    val seconds = (absMs / 1_000) % 60
    val centis = (absMs % 1_000) / 10
    val clockText = String.format(Locale.US, "%s%02d:%02d.%02d", if (shownMs < 0) "−" else "", minutes, seconds, centis)
    val transition = rememberInfiniteTransition(label = "timerEmoji")
    val tilt by transition.animateFloat(-8f, 8f, infiniteRepeatable(tween(750), RepeatMode.Reverse), label = "timerTilt")
    val accent = if (countdownMode) TimerMint else TimerAccent

    Column(
        Modifier.fillMaxSize().background(Color(0xFFF8F8FC)).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(76.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("⏱️", fontSize = 31.sp, modifier = Modifier.rotate(tilt))
            Spacer(Modifier.width(12.dp))
            Text("زمان‌سنج", fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, color = TimerInk, modifier = Modifier.weight(1f))
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "بازگشت", tint = TimerInk) }
        }
        Spacer(Modifier.height(34.dp))
        Row(
            Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(20.dp))
                .border(1.5.dp, Color(0xFFE0DFE9), RoundedCornerShape(20.dp)).padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TimerModeButton("کرنومتر", !countdownMode, TimerAccent, Modifier.weight(1f)) {
                running = false; countdownMode = false; elapsedMs = 0L
            }
            TimerModeButton("شمارش معکوس", countdownMode, TimerMint, Modifier.weight(1f)) {
                running = false; countdownMode = true; remainingMs = countdownMs
            }
        }
        Spacer(Modifier.height(28.dp))
        Box(
            Modifier.fillMaxWidth().height(238.dp)
                .background(Brush.linearGradient(listOf(Color.White, Color(0xFFF0EFF8))), RoundedCornerShape(30.dp))
                .border(2.dp, accent, RoundedCornerShape(30.dp)).padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (countdownMode) "زمان باقی‌مانده" else "زمان سپری‌شده", color = Color(0xFF858595), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(14.dp))
                Text(clockText, color = TimerInk, fontSize = 43.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 1)
                Spacer(Modifier.height(12.dp))
                Text(if (running) "در حال اجرا" else if (shownMs < 0) "زمان به پایان رسیده" else "آماده", color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (countdownMode && !running && remainingMs >= 0L) {
            Spacer(Modifier.height(18.dp))
            Text("تنظیم زمان", color = TimerInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().height(148.dp)
                    .background(Color.White, RoundedCornerShape(24.dp))
                    .border(1.5.dp, Color(0xFFD8E8E3), RoundedCornerShape(24.dp))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CountdownWheel("ساعت", (countdownMs / 3_600_000L).toInt(), 23, TimerMint) { value ->
                    countdownMs = value * 3_600_000L + countdownMs % 3_600_000L; remainingMs = countdownMs
                }
                CountdownWheel("دقیقه", ((countdownMs / 60_000L) % 60).toInt(), 59, TimerMint) { value ->
                    countdownMs = countdownMs / 3_600_000L * 3_600_000L + value * 60_000L + countdownMs % 60_000L; remainingMs = countdownMs
                }
                CountdownWheel("ثانیه", ((countdownMs / 1_000L) % 60).toInt(), 59, TimerMint) { value ->
                    countdownMs = countdownMs / 60_000L * 60_000L + value * 1_000L; remainingMs = countdownMs
                }
            }
            Text("برای تنظیم، اعداد را به بالا یا پایین اسکرول کن", color = Color(0xFF858595), fontSize = 11.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            TimerAction("بازنشانی", Icons.Rounded.Refresh, TimerInk, Modifier.weight(1f)) {
                running = false
                if (countdownMode) remainingMs = countdownMs else elapsedMs = 0L
            }
            TimerAction(if (running) "توقف" else "شروع", if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, accent, Modifier.weight(1.35f)) {
                if (running) {
                    // Pause preserves the current remaining time, but never
                    // overwrites the user's configured countdown duration.
                    running = false
                } else {
                    if (countdownMode) {
                        if (remainingMs <= 0L) remainingMs = countdownMs.coerceAtLeast(1_000L)
                        endAt = SystemClock.elapsedRealtime() + remainingMs
                    }
                    running = true
                }
            }
        }
        Spacer(Modifier.height(36.dp))
    }
}

@Composable
private fun TimerModeButton(label: String, selected: Boolean, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.background(if (selected) accent else Color.Transparent, RoundedCornerShape(15.dp))
        .clickable(onClick = onClick).padding(vertical = 15.dp), contentAlignment = Alignment.Center) {
        Text(label, color = if (selected) Color.White else TimerInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TimeAdjuster(label: String, value: Int, onDelta: (Int) -> Unit, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color(0xFF777787), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("−", color = accent, fontSize = 28.sp, fontWeight = FontWeight.Black, modifier = Modifier.clickable { onDelta(-1) }.padding(8.dp))
            Text(String.format(Locale.US, "%02d", value), color = TimerInk, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            Text("+", color = accent, fontSize = 25.sp, fontWeight = FontWeight.Black, modifier = Modifier.clickable { onDelta(1) }.padding(8.dp))
        }
    }
}

@Composable
private fun TimerAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Row(modifier.height(62.dp).background(color, RoundedCornerShape(18.dp)).clickable(onClick = onClick)
        .padding(horizontal = 14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}
@Composable
private fun CountdownWheel(label: String, value: Int, maxValue: Int, accent: Color, onValue: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(88.dp)) {
        Text(label, color = Color(0xFF777787), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        AndroidView(
            factory = { context ->
                android.widget.NumberPicker(context).apply {
                    setMinValue(0)
                    setMaxValue(maxValue)
                    wrapSelectorWheel = true
                    descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    setOnValueChangedListener { _, _, next -> onValue(next) }
                    applyLargeWheelNumberStyle()
                }
            },
            update = { picker ->
                if (picker.maxValue != maxValue) picker.setMaxValue(maxValue)
                if (picker.value != value) picker.setValue(value)
                picker.setOnValueChangedListener { _, _, next -> onValue(next) }
                picker.applyLargeWheelNumberStyle()
            },
            modifier = Modifier.width(82.dp).height(104.dp)
        )
    }
}

private fun android.widget.NumberPicker.applyLargeWheelNumberStyle() {
    val largeSizePx = android.util.TypedValue.applyDimension(
        android.util.TypedValue.COMPLEX_UNIT_SP,
        27f,
        resources.displayMetrics
    )
    // The centered value is an EditText; the values above and below it are
    // drawn separately with NumberPicker's selector-wheel Paint.
    try {
        val wheelPaintField = android.widget.NumberPicker::class.java.getDeclaredField("mSelectorWheelPaint")
        wheelPaintField.isAccessible = true
        (wheelPaintField.get(this) as? android.graphics.Paint)?.apply {
            textSize = largeSizePx
            color = android.graphics.Color.rgb(25, 165, 139)
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
    } catch (_: Exception) { }

    try {
        val divider = android.widget.NumberPicker::class.java.getDeclaredField("mSelectionDivider")
        divider.isAccessible = true
        divider.set(this, android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
    } catch (_: Exception) { }

    for (i in 0 until childCount) {
        val child = getChildAt(i)
        if (child is android.widget.EditText) {
            child.setTextColor(android.graphics.Color.rgb(25, 165, 139))
            child.textSize = 27f
            child.typeface = android.graphics.Typeface.DEFAULT_BOLD
            child.gravity = android.view.Gravity.CENTER
            child.isCursorVisible = false
        }
    }
    invalidate()
}