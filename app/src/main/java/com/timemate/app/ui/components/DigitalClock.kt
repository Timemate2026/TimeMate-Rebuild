package com.timemate.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.timemate.app.ui.theme.TextPrimary
import com.timemate.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DigitalClock(
    modifier: Modifier = Modifier
) {
    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    var showJalali by remember { mutableStateOf(true) }

    // به‌روزرسانی ساعت هر ثانیه
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            delay(1000)
        }
    }

    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    val gregorianDate = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.ENGLISH))

    // تاریخ شمسی ساده (نسخه موقت - بعداً دقیق‌تر می‌کنیم)
    val jalaliDate = convertToJalaliSimple(LocalDate.now())

    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = currentTime.format(timeFormatter),
            fontSize = 42.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Text(
            text = if (showJalali) jalaliDate else gregorianDate,
            fontSize = 16.sp,
            color = TextSecondary,
            modifier = Modifier
                .padding(top = 6.dp)
                .clickable { showJalali = !showJalali }
        )
    }
}

// تبدیل ساده به شمسی (نسخه اولیه)
private fun convertToJalaliSimple(date: LocalDate): String {
    // این یک تبدیل تقریبی ساده است. بعداً با کتابخانه دقیق جایگزین می‌کنیم
    val gy = date.year
    val gm = date.monthValue
    val gd = date.dayOfMonth

    val g_d_m = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    var jy = if (gy <= 1600) 0 else 979
    var gy2 = if (gy <= 1600) gy + 621 else gy - 1600
    var days = (365 * gy2) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) - 80 + gd + g_d_m[gm - 1]
    jy += 33 * (days / 12053)
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        jy += (days - 1) / 365
        days = (days - 1) % 365
    }
    val jm = if (days < 186) 1 + days / 31 else 7 + (days - 186) / 30
    val jd = 1 + if (days < 186) days % 31 else (days - 186) % 30

    return String.format("%04d/%02d/%02d", jy, jm, jd)
}
