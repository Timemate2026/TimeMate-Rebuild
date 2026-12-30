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
import com.timemate.app.ui.screens.formatJalaliDate
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val jalaliMonthNames = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)

@Composable
fun DigitalClock(modifier: Modifier = Modifier) {
    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    var currentDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showJalali by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            currentDateMillis = System.currentTimeMillis()
            delay(1000)
        }
    }

    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    val jalaliParts = formatJalaliDate(currentDateMillis).split("/")
    val jalaliMonthNumber = jalaliParts.getOrNull(1)?.map { ch ->
        if (ch in '۰'..'۹') ('0'.code + ch.code - '۰'.code).toChar() else ch
    }?.joinToString("")?.toIntOrNull()
    val jalaliMonth = jalaliMonthNumber?.let { jalaliMonthNames.getOrNull(it - 1) }.orEmpty()
    val jalaliDay = jalaliParts.getOrNull(2).orEmpty()
    val jalaliYear = jalaliParts.getOrNull(0).orEmpty()
    val gregorianDayMonth = java.text.SimpleDateFormat("d MMMM", Locale("fa"))
        .format(java.util.Date(currentDateMillis))
    val gregorianNumericDate = java.text.SimpleDateFormat("yyyy/MM/dd", Locale.ENGLISH)
        .format(java.util.Date(currentDateMillis))
        .map { ch -> if (ch in '0'..'9') ('۰'.code + ch.code - '0'.code).toChar() else ch }
        .joinToString("")

    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp).clickable { showJalali = !showJalali },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = currentTime.format(timeFormatter),
            fontSize = 42.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        if (showJalali) {
            Text(
                text = "${jalaliDay.trimStart('۰')} $jalaliMonth",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
                modifier = Modifier.padding(top = 5.dp)
            )
            Text(
                text = "$jalaliYear/${jalaliParts.getOrNull(1).orEmpty()}/$jalaliDay",
                fontSize = 14.sp,
                color = TextSecondary
            )
        } else {
            Text(
                text = gregorianDayMonth,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
                modifier = Modifier.padding(top = 5.dp)
            )
            Text(
                text = gregorianNumericDate,
                fontSize = 14.sp,
                color = TextSecondary
            )
        }
    }
}
