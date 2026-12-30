package com.timemate.app.ui.screens

import android.icu.util.PersianCalendar
import android.view.ViewGroup
import android.widget.NumberPicker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.util.Date
import java.util.Locale

private val JalaliPurple = Color(0xFF7762B8)
private val JalaliInk = Color(0xFF28223A)
private val JalaliMonths = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)

fun formatJalaliDate(millis: Long): String {
    val c = PersianCalendar().apply { timeInMillis = millis }
    return "${faDigits(c.get(PersianCalendar.YEAR))}/${faDigits((c.get(PersianCalendar.MONTH) + 1).toString().padStart(2, '0'))}/${faDigits(c.get(PersianCalendar.DAY_OF_MONTH).toString().padStart(2, '0'))}"
}

private fun faDigits(value: String): String = value.map { ch ->
    if (ch in '0'..'9') ('۰'.code + (ch.code - '0'.code)).toChar() else ch
}.joinToString("")

@Composable
fun JalaliDatePickerDialog(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onDateSelected: (Long) -> Unit
) {
    val initial = remember(initialMillis) { PersianCalendar().apply { timeInMillis = initialMillis } }
    var year by remember(initialMillis) { mutableIntStateOf(initial.get(PersianCalendar.YEAR)) }
    var month by remember(initialMillis) { mutableIntStateOf(initial.get(PersianCalendar.MONTH)) }
    var day by remember(initialMillis) { mutableIntStateOf(initial.get(PersianCalendar.DAY_OF_MONTH)) }

    val maxDay = remember(year, month) {
        PersianCalendar().apply { set(PersianCalendar.YEAR, year); set(PersianCalendar.MONTH, month); set(PersianCalendar.DAY_OF_MONTH, 1) }
            .getActualMaximum(PersianCalendar.DAY_OF_MONTH)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFBFAFF),
        shape = RoundedCornerShape(26.dp),
        title = { Text("انتخاب تاریخ شمسی", color = JalaliInk, fontSize = 20.sp) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("تاریخ را به تقویم هجری شمسی انتخاب کن", color = JalaliPurple, fontSize = 13.sp)
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JalaliNumberPicker(day, 1, maxDay, { day = it.coerceAtMost(maxDay) }, Modifier.width(64.dp))
                    JalaliNumberPicker(month + 1, 1, 12, { month = it - 1; day = day.coerceAtMost(31) }, Modifier.width(112.dp), JalaliMonths)
                    JalaliNumberPicker(year, 1300, 1500, { year = it }, Modifier.width(82.dp))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val selected = PersianCalendar().apply {
                        timeInMillis = initialMillis
                        set(PersianCalendar.YEAR, year)
                        set(PersianCalendar.MONTH, month)
                        set(PersianCalendar.DAY_OF_MONTH, day.coerceAtMost(maxDay))
                        set(PersianCalendar.SECOND, 0)
                        set(PersianCalendar.MILLISECOND, 0)
                    }
                    onDateSelected(selected.timeInMillis)
                },
                colors = ButtonDefaults.buttonColors(containerColor = JalaliPurple)
            ) { Text("تأیید تاریخ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = JalaliInk) } }
    )
}

@Composable
private fun JalaliNumberPicker(
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier,
    displayed: List<String>? = null
) {
    AndroidView(
        modifier = modifier.height(142.dp),
        factory = { context ->
            NumberPicker(context).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                wrapSelectorWheel = true
                descendantFocusability = NumberPicker.FOCUS_BLOCK_DESCENDANTS
                setOnValueChangedListener { _, _, newValue -> onValueChange(newValue) }
            }
        },
        update = { picker ->
            picker.minValue = min
            picker.maxValue = max
            picker.displayedValues = null
            picker.value = value.coerceIn(min, max)
            if (displayed != null && displayed.size == max - min + 1) picker.displayedValues = displayed.toTypedArray()
            picker.setFormatter { n -> faDigits(n.toString()) }
        }
    )
}
