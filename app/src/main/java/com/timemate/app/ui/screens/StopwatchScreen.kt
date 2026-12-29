package com.timemate.app.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val LuxeBg = Color(0xFFF4F6FF)
private val LuxeNavy = Color(0xFF102B59)
private val LuxeBlue = Color(0xFF0879E8)
private val LuxeGold = Color(0xFFD49A32)
private val LuxeGoldLight = Color(0xFFFFE6B2)
private val LuxeMuted = Color(0xFF8994B1)
private val LuxeWhite = Color(0xFFFFFFFF)

@Composable
fun StopwatchScreen(onBack: () -> Unit) {
    var countdownMode by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var countdownStarted by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var countdownMs by remember { mutableLongStateOf(5 * 60_000L) }
    var remainingMs by remember { mutableLongStateOf(countdownMs) }
    var endAt by remember { mutableLongStateOf(0L) }
    val tone = remember { ToneGenerator(AudioManager.STREAM_ALARM, 85) }

    DisposableEffect(tone) { onDispose { tone.release() } }
    BackHandler { if (running) running = false else onBack() }

    LaunchedEffect(running, countdownMode, endAt) {
        if (!running) return@LaunchedEffect
        if (!countdownMode) {
            val startedAt = SystemClock.elapsedRealtime() - elapsedMs
            while (running) {
                elapsedMs = SystemClock.elapsedRealtime() - startedAt
                delay(16)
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
                delay(25)
            }
        }
    }

    val shownMs = if (countdownMode) remainingMs else elapsedMs
    val absMs = kotlin.math.abs(shownMs)
    val totalMinutes = absMs / 60_000L
    val seconds = (absMs / 1_000L) % 60L
    val centis = (absMs % 1_000L) / 10L
    val digital = if (countdownMode) {
        String.format(Locale.US, "%s%02d:%02d", if (shownMs < 0L) "−" else "", totalMinutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d.%02d", totalMinutes, seconds, centis)
    }

    Column(
        Modifier.fillMaxSize().background(LuxeBg).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(76.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val iconMotion = rememberInfiniteTransition(label = "stopwatch_header_icon")
            val iconAngle by iconMotion.animateFloat(
                initialValue = -9f,
                targetValue = 9f,
                animationSpec = infiniteRepeatable(
                    animation = tween(850, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "stopwatch_icon_angle"
            )
            Box(
                Modifier.size(48.dp).background(LuxeWhite, CircleShape)
                    .border(1.5.dp, LuxeGold.copy(alpha = .8f), CircleShape),
                contentAlignment = Alignment.Center
            ) { Text("⏱️", fontSize = 27.sp, modifier = Modifier.rotate(iconAngle)) }
            Spacer(Modifier.width(12.dp))
            Text("زمان‌سنج", color = LuxeNavy, fontSize = 23.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "بازگشت", tint = LuxeNavy)
            }
        }

        Spacer(Modifier.height(18.dp))
        LuxeModeBar(
            selectedCountdown = countdownMode,
            onStopwatch = {
                running = false
                countdownMode = false
                countdownStarted = false
                elapsedMs = 0L
            },
            onCountdown = {
                running = false
                countdownMode = true
                countdownStarted = false
                remainingMs = countdownMs
            }
        )

        Spacer(Modifier.height(14.dp))
        if (!countdownMode) {
            StopwatchFace(elapsedMs = elapsedMs, running = running, digital = digital)
            Spacer(Modifier.height(12.dp))
            Text("عقربه ثانیه‌شمار با دقت پیوسته حرکت می‌کند", color = LuxeMuted, fontSize = 11.sp)
        } else if (!countdownStarted) {
            CountdownSetup(countdownMs = countdownMs, onChange = {
                countdownMs = it.coerceIn(0L, 86_399_000L)
                remainingMs = countdownMs
            })
            Spacer(Modifier.height(12.dp))
            CountdownPreviewRing(timeText = formatCountdown(countdownMs), progress = 1f)
        } else {
            CountdownRunningFace(
                remainingMs = remainingMs,
                totalMs = countdownMs,
                running = running
            )
            Spacer(Modifier.height(12.dp))
            Text(
                if (remainingMs < 0L) "زمان به پایان رسیده" else if (running) "در حال شمارش معکوس" else "متوقف شده",
                color = if (remainingMs < 0L) LuxeGold else LuxeBlue,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.weight(1f))
        if (!countdownMode) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                LuxeAction("بازنشانی", Icons.Rounded.Refresh, LuxeWhite, LuxeNavy, Modifier.weight(1f)) {
                    running = false
                    elapsedMs = 0L
                }
                LuxeAction(
                    if (running) "توقف" else if (elapsedMs > 0L) "ادامه" else "شروع",
                    if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    Brush.horizontalGradient(listOf(LuxeBlue, Color(0xFF0756C5))),
                    Color.White,
                    Modifier.weight(1f)
                ) {
                    running = !running
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                LuxeAction("بازنشانی", Icons.Rounded.Refresh, LuxeWhite, Color(0xFF17233F), Modifier.weight(1f)) {
                    running = false
                    remainingMs = countdownMs
                    countdownStarted = false
                }
                LuxeAction(
                    if (running) "توقف" else if (countdownStarted && remainingMs != countdownMs) "ادامه" else "شروع",
                    if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    Brush.horizontalGradient(listOf(LuxeBlue, Color(0xFF0756C5))),
                    Color.White,
                    Modifier.weight(1.25f)
                ) {
                    if (running) {
                        running = false
                    } else {
                        if (!countdownStarted) {
                            remainingMs = countdownMs.coerceAtLeast(1_000L)
                            countdownStarted = true
                        } else if (remainingMs <= 0L) {
                            remainingMs = countdownMs.coerceAtLeast(1_000L)
                        }
                        endAt = SystemClock.elapsedRealtime() + remainingMs
                        running = true
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun LuxeModeBar(selectedCountdown: Boolean, onStopwatch: () -> Unit, onCountdown: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(24.dp), ambientColor = LuxeNavy.copy(alpha = .08f))
            .background(LuxeWhite, RoundedCornerShape(24.dp))
            .border(1.dp, Color(0xFFE0E5F3), RoundedCornerShape(24.dp)).padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        LuxeModeItem("◷", "کرنومتر", !selectedCountdown, Modifier.weight(1f), onStopwatch)
        LuxeModeItem("⌛", "شمارش معکوس", selectedCountdown, Modifier.weight(1f), onCountdown)
    }
}

@Composable
private fun LuxeModeItem(icon: String, title: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(48.dp).background(
            if (selected) Brush.horizontalGradient(listOf(LuxeBlue, Color(0xFF0756C5))) else Brush.horizontalGradient(listOf(LuxeWhite, LuxeWhite)),
            RoundedCornerShape(19.dp)
        ).clickable(onClick = onClick).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(icon, color = if (selected) Color.White else LuxeMuted, fontSize = 19.sp)
        Spacer(Modifier.width(7.dp))
        Text(title, color = if (selected) Color.White else LuxeNavy, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StopwatchFace(elapsedMs: Long, running: Boolean, digital: String) {
    val handAngle = (elapsedMs % 60_000L).toFloat() / 60_000f * 360f
    Box(Modifier.fillMaxWidth().height(390.dp), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier.padding(top = 4.dp).size(292.dp)
                .shadow(16.dp, CircleShape, ambientColor = LuxeGold.copy(alpha = .28f), spotColor = LuxeNavy.copy(alpha = .12f))
                .background(Brush.radialGradient(listOf(Color.White, Color(0xFFF1F3FF))), CircleShape)
                .border(5.dp, Brush.sweepGradient(listOf(LuxeGoldLight, LuxeGold, Color(0xFFFFF1D2), LuxeGold)), CircleShape)
                .padding(9.dp).border(1.dp, LuxeGold.copy(alpha = .45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension * .43f
                for (i in 0 until 60) {
                    val angle = (i * 6f - 90f) * (PI / 180f).toFloat()
                    val major = i % 5 == 0
                    val inner = radius * if (major) .83f else .89f
                    val outer = radius
                    val start = Offset(c.x + cos(angle) * inner, c.y + sin(angle) * inner)
                    val end = Offset(c.x + cos(angle) * outer, c.y + sin(angle) * outer)
                    drawLine(
                        color = if (major) LuxeNavy else LuxeMuted.copy(alpha = .65f),
                        start = start, end = end,
                        strokeWidth = if (major) 3.2.dp.toPx() else 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                val a = (handAngle - 90f) * (PI / 180f).toFloat()
                val tip = Offset(c.x + cos(a) * radius * .72f, c.y + sin(a) * radius * .72f)
                drawLine(LuxeGold.copy(alpha = .2f), c, tip, 8.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFFE33D37), c, tip, 3.8.dp.toPx(), StrokeCap.Round)
                drawCircle(LuxeGold, 8.dp.toPx(), c)
                drawCircle(LuxeGoldLight, 3.dp.toPx(), c)
            }
            Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (running) "در حال شمارش" else "کرنومتر",
                    color = LuxeNavy,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.background(Color.White.copy(alpha = .92f), RoundedCornerShape(14.dp))
                        .border(1.dp, LuxeGold.copy(alpha = .45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 13.dp, vertical = 5.dp)
                )
            }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(top = 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(310.dp))
            Text(digital, color = LuxeNavy, fontSize = 40.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            Text("دقیقه  :  ثانیه  :  صدم ثانیه", color = LuxeMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun CountdownSetup(countdownMs: Long, onChange: (Long) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("تنظیم زمان", color = LuxeNavy, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().height(146.dp)
                .shadow(9.dp, RoundedCornerShape(25.dp), ambientColor = LuxeBlue.copy(alpha = .08f))
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF0F3FF))), RoundedCornerShape(25.dp))
                .border(1.5.dp, Color(0xFFDCE4F6), RoundedCornerShape(25.dp))
                .padding(horizontal = 3.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CountdownWheel("ساعت", (countdownMs / 3_600_000L).toInt(), 23) { v ->
                onChange(v * 3_600_000L + countdownMs % 3_600_000L)
            }
            CountdownWheel("دقیقه", ((countdownMs / 60_000L) % 60).toInt(), 59) { v ->
                onChange(countdownMs / 3_600_000L * 3_600_000L + v * 60_000L + countdownMs % 60_000L)
            }
            CountdownWheel("ثانیه", ((countdownMs / 1_000L) % 60).toInt(), 59) { v ->
                onChange(countdownMs / 60_000L * 60_000L + v * 1_000L)
            }
        }
        Spacer(Modifier.height(5.dp))
        Text("برای تنظیم، اعداد را به بالا یا پایین اسکرول کن", color = LuxeMuted, fontSize = 10.sp)
    }
}

@Composable
private fun CountdownPreviewRing(timeText: String, progress: Float) {
    Box(Modifier.size(238.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 8.dp.toPx()
            drawArc(LuxeMuted.copy(alpha = .18f), -90f, 360f, false, style = Stroke(sw, cap = StrokeCap.Round))
            drawArc(Brush.sweepGradient(listOf(LuxeBlue, Color(0xFF26B8FF), LuxeBlue)), -90f, 360f * progress, false, style = Stroke(sw, cap = StrokeCap.Round))
            for (i in 0 until 60) {
                val a = (i * 6f - 90f) * (PI / 180f).toFloat()
                val r1 = size.minDimension * .43f
                val r2 = size.minDimension * .47f
                drawLine(LuxeMuted.copy(alpha = .65f), Offset(size.width / 2 + cos(a) * r1, size.height / 2 + sin(a) * r1), Offset(size.width / 2 + cos(a) * r2, size.height / 2 + sin(a) * r2), if (i % 5 == 0) 2.dp.toPx() else 1.dp.toPx(), StrokeCap.Round)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⌛", color = LuxeBlue, fontSize = 29.sp)
            Text(timeText, color = LuxeNavy, fontSize = 35.sp, fontWeight = FontWeight.Black)
            Text("زمان انتخاب‌شده", color = LuxeMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun CountdownRunningFace(remainingMs: Long, totalMs: Long, running: Boolean) {
    val absolute = kotlin.math.abs(remainingMs)
    val text = String.format(Locale.US, "%s%02d:%02d", if (remainingMs < 0L) "−" else "", absolute / 60_000L, (absolute / 1_000L) % 60L)
    val progress = if (remainingMs < 0L || totalMs <= 0L) 0f else (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(340.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(292.dp).shadow(14.dp, CircleShape, ambientColor = LuxeBlue.copy(alpha = .15f))
                .background(Color.White, CircleShape).border(1.dp, Color(0xFFE2E9F8), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                val sw = 10.dp.toPx()
                drawArc(LuxeMuted.copy(alpha = .18f), -90f, 360f, false, style = Stroke(sw, cap = StrokeCap.Round))
                if (progress > 0f) drawArc(Brush.sweepGradient(listOf(LuxeBlue, Color(0xFF21C5F5), LuxeBlue)), -90f, 360f * progress, false, style = Stroke(sw, cap = StrokeCap.Round))
                for (i in 0 until 60) {
                    val a = (i * 6f - 90f) * (PI / 180f).toFloat()
                    val r1 = size.minDimension * .43f
                    val r2 = size.minDimension * .47f
                    drawLine(if (i % 5 == 0) LuxeNavy.copy(alpha = .6f) else LuxeMuted.copy(alpha = .5f), Offset(size.width / 2 + cos(a) * r1, size.height / 2 + sin(a) * r1), Offset(size.width / 2 + cos(a) * r2, size.height / 2 + sin(a) * r2), if (i % 5 == 0) 2.dp.toPx() else 1.dp.toPx(), StrokeCap.Round)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("⌛", color = LuxeBlue, fontSize = 30.sp)
                Text(text, color = LuxeNavy, fontSize = 43.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Text("زمان باقی‌مانده", color = LuxeMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CountdownWheel(label: String, value: Int, maxValue: Int, onValue: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(88.dp)) {
        Text(label, color = LuxeNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        AndroidView(
            factory = { context ->
                android.widget.NumberPicker(context).apply {
                    setMinValue(0)
                    setMaxValue(maxValue)
                    wrapSelectorWheel = true
                    descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    setOnValueChangedListener { _, _, next -> onValue(next) }
                    applyLuxeWheelStyle()
                }
            },
            update = { picker ->
                if (picker.maxValue != maxValue) picker.setMaxValue(maxValue)
                if (picker.value != value) picker.setValue(value)
                picker.setOnValueChangedListener { _, _, next -> onValue(next) }
                picker.applyLuxeWheelStyle()
            },
            modifier = Modifier.width(82.dp).height(104.dp)
        )
    }
}

private fun android.widget.NumberPicker.applyLuxeWheelStyle() {
    val px = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 27f, resources.displayMetrics)
    try {
        val field = android.widget.NumberPicker::class.java.getDeclaredField("mSelectorWheelPaint")
        field.isAccessible = true
        (field.get(this) as? android.graphics.Paint)?.apply {
            textSize = px
            color = android.graphics.Color.rgb(16, 43, 89)
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
    } catch (_: Exception) { }
    try {
        val field = android.widget.NumberPicker::class.java.getDeclaredField("mSelectionDivider")
        field.isAccessible = true
        field.set(this, android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
    } catch (_: Exception) { }
    for (i in 0 until childCount) {
        val child = getChildAt(i)
        if (child is android.widget.EditText) {
            child.setTextColor(android.graphics.Color.rgb(8, 121, 232))
            child.textSize = 27f
            child.typeface = android.graphics.Typeface.DEFAULT_BOLD
            child.gravity = android.view.Gravity.CENTER
            child.isCursorVisible = false
        }
    }
    invalidate()
}

@Composable
private fun LuxeAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    background: Color,
    foreground: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    LuxeActionContent(label, icon, foreground, modifier, onClick) {
        Box(Modifier.fillMaxSize().background(background, RoundedCornerShape(20.dp))
            .border(1.dp, LuxeNavy.copy(alpha = .12f), RoundedCornerShape(20.dp)))
    }
}

@Composable
private fun LuxeAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    background: Brush,
    foreground: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    LuxeActionContent(label, icon, foreground, modifier, onClick) {
        Box(Modifier.fillMaxSize().background(background, RoundedCornerShape(20.dp)))
    }
}

@Composable
private fun LuxeActionContent(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    foreground: Color,
    modifier: Modifier,
    onClick: () -> Unit,
    backgroundContent: @Composable BoxScope.() -> Unit
) {
    Box(modifier.height(62.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        backgroundContent()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = null, tint = foreground, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, color = foreground, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

private fun formatCountdown(ms: Long): String =
    String.format(Locale.US, "%02d:%02d:%02d", ms / 3_600_000L, (ms / 60_000L) % 60L, (ms / 1_000L) % 60L)
