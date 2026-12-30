package com.timemate.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.timemate.app.ui.screens.formatJalaliDate
import kotlinx.coroutines.delay
import java.time.LocalTime

private val WatchGold = Color(0xFFD8B56A)
private val WatchBrightGold = Color(0xFFFFE6A6)
private val WatchBlack = Color(0xFF090A0D)

@Composable
fun DigitalClock(modifier: Modifier = Modifier) {
    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    var currentDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            currentDateMillis = System.currentTimeMillis()
            delay(1000)
        }
    }

    val jalaliDateEnglish = formatJalaliDate(currentDateMillis).map { ch ->
        if (ch in '۰'..'۹') ('0'.code + ch.code - '۰'.code).toChar() else ch
    }.joinToString("")

    Box(
        modifier = modifier
            .size(194.dp)
            .shadow(9.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF292A2E), WatchBlack, Color(0xFF020203))
                )
            )
            .border(2.dp, WatchGold, CircleShape)
    ) {
        Canvas(Modifier.fillMaxSize().padding(10.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            for (i in 0 until 60) {
                val angle = Math.toRadians(i * 6.0 - 90.0)
                val major = i % 5 == 0
                val outer = radius * 0.96f
                val inner = radius * if (major) 0.83f else 0.90f
                val start = Offset(c.x + kotlin.math.cos(angle).toFloat() * inner, c.y + kotlin.math.sin(angle).toFloat() * inner)
                val end = Offset(c.x + kotlin.math.cos(angle).toFloat() * outer, c.y + kotlin.math.sin(angle).toFloat() * outer)
                drawLine(
                    color = if (major) WatchBrightGold else WatchGold.copy(alpha = 0.72f),
                    start = start,
                    end = end,
                    strokeWidth = if (major) 2.4.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val hourAngle = Math.toRadians(((currentTime.hour % 12) * 30.0 + currentTime.minute * 0.5) - 90.0)
            val minuteAngle = Math.toRadians((currentTime.minute * 6.0 + currentTime.second * 0.1) - 90.0)
            val secondAngle = Math.toRadians(currentTime.second * 6.0 - 90.0)

            fun hand(angle: Double, length: Float): Offset =
                Offset(c.x + kotlin.math.cos(angle).toFloat() * radius * length,
                    c.y + kotlin.math.sin(angle).toFloat() * radius * length)

            drawLine(WatchGold, c, hand(hourAngle, 0.43f), 5.dp.toPx(), StrokeCap.Round)
            drawLine(WatchBrightGold, c, hand(minuteAngle, 0.66f), 3.dp.toPx(), StrokeCap.Round)
            drawLine(Color(0xFFB63D36), c, hand(secondAngle, 0.77f), 1.25.dp.toPx(), StrokeCap.Round)
            drawCircle(WatchBrightGold, radius = 5.dp.toPx(), center = c)
            drawCircle(WatchBlack, radius = 2.dp.toPx(), center = c)
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 23.dp)
                .width(88.dp)
                .height(25.dp)
                .shadow(2.dp, RoundedCornerShape(5.dp))
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFFFDFDFB))
                .border(1.dp, WatchGold, RoundedCornerShape(5.dp))
                .padding(2.dp)
                .border(1.dp, Color(0xFFB8B8B8), RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = jalaliDateEnglish,
                color = Color(0xFF111111),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
