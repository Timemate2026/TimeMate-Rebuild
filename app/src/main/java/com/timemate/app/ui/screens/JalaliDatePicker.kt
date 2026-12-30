package com.timemate.app.ui.screens

import android.view.ViewGroup
import android.widget.NumberPicker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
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
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

private val JalaliPurple = Color(0xFF7762B8)
private val JalaliInk = Color(0xFF28223A)
private val JalaliMonths = listOf("فروردین","اردیبهشت","خرداد","تیر","مرداد","شهریور","مهر","آبان","آذر","دی","بهمن","اسفند")

private data class JalaliDate(val year: Int, val month: Int, val day: Int)

private fun gregorianToJalali(gy0: Int, gm0: Int, gd: Int): JalaliDate {
    val gdm = intArrayOf(0,31,if (isGregorianLeap(gy0)) 60 else 59,if (isGregorianLeap(gy0)) 91 else 90,
        if (isGregorianLeap(gy0)) 121 else 120,if (isGregorianLeap(gy0)) 152 else 151,
        if (isGregorianLeap(gy0)) 182 else 181,if (isGregorianLeap(gy0)) 213 else 212,
        if (isGregorianLeap(gy0)) 244 else 243,if (isGregorianLeap(gy0)) 274 else 273,
        if (isGregorianLeap(gy0)) 305 else 304,if (isGregorianLeap(gy0)) 335 else 334)
    var gy = gy0 - 1600
    val gm = gm0 - 1
    val gd0 = gd - 1
    var gDayNo = 365 * gy + (gy + 3) / 4 - (gy + 99) / 100 + (gy + 399) / 400
    gDayNo += gdm[gm] + gd0
    var jDayNo = gDayNo - 79
    val jNp = jDayNo / 12053
    jDayNo %= 12053
    var jy = 979 + 33 * jNp + 4 * (jDayNo / 1461)
    jDayNo %= 1461
    if (jDayNo >= 366) {
        jy += (jDayNo - 1) / 365
        jDayNo = (jDayNo - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (jDayNo < 186) {
        jm = 1 + jDayNo / 31
        jd = 1 + jDayNo % 31
    } else {
        jm = 7 + (jDayNo - 186) / 30
        jd = 1 + (jDayNo - 186) % 30
    }
    return JalaliDate(jy, jm, jd)
}

private fun jalaliToGregorian(jy0: Int, jm: Int, jd: Int): Triple<Int,Int,Int> {
    var jy = jy0 - 979
    var jDayNo = 365 * jy + (jy / 33) * 8 + ((jy % 33 + 3) / 4)
    jDayNo += if (jm <= 6) (jm - 1) * 31 else 186 + (jm - 7) * 30
    jDayNo += jd - 1
    var gDayNo = jDayNo + 79
    var gy = 1600 + 400 * (gDayNo / 146097)
    gDayNo %= 146097
    var leap = true
    if (gDayNo >= 36525) {
        gDayNo--
        gy += 100 * (gDayNo / 36524)
        gDayNo %= 36524
        if (gDayNo >= 365) gDayNo++ else leap = false
    }
    gy += 4 * (gDayNo / 1461)
    gDayNo %= 1461
    if (gDayNo >= 366) {
        leap = false
        gDayNo--
        gy += gDayNo / 365
        gDayNo %= 365
    }
    val monthDays = intArrayOf(31,if (leap) 29 else 28,31,30,31,30,31,31,30,31,30,31)
    var gm = 0
    while (gm < 12 && gDayNo >= monthDays[gm]) { gDayNo -= monthDays[gm]; gm++ }
    return Triple(gy, gm + 1, gDayNo + 1)
}

private fun isGregorianLeap(y: Int) = y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)
private fun jalaliMonthLength(y: Int, m: Int): Int = when (m) {
    in 1..6 -> 31
    in 7..11 -> 30
    else -> {
        val next = jalaliToGregorian(y + 1, 1, 1)
        val start = jalaliToGregorian(y, 1, 1)
        val days = (GregorianCalendar(next.first,next.second-1,next.third).timeInMillis -
            GregorianCalendar(start.first,start.second-1,start.third).timeInMillis) / 86400000L
        if (days == 366L) 30 else 29
    }
}

private fun faDigits(value: String): String = value.map { if (it in '0'..'9') ('۰'.code + it.code - '0'.code).toChar() else it }.joinToString("")

fun formatJalaliDate(millis: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = millis }
    val j = gregorianToJalali(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    return "${faDigits(j.year.toString())}/${faDigits(j.month.toString().padStart(2,'0'))}/${faDigits(j.day.toString().padStart(2,'0'))}"
}

@Composable
fun JalaliDatePickerDialog(initialMillis: Long, onDismiss: () -> Unit, onDateSelected: (Long) -> Unit) {
    val initial = remember(initialMillis) {
        Calendar.getInstance().apply { timeInMillis = initialMillis }.let {
            gregorianToJalali(it.get(Calendar.YEAR),it.get(Calendar.MONTH)+1,it.get(Calendar.DAY_OF_MONTH))
        }
    }
    var year by remember(initialMillis) { mutableIntStateOf(initial.year) }
    var month by remember(initialMillis) { mutableIntStateOf(initial.month) }
    var day by remember(initialMillis) { mutableIntStateOf(initial.day) }
    val maxDay = jalaliMonthLength(year,month)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFBFAFF),
        title = { Text("انتخاب تاریخ شمسی", color = JalaliInk, fontSize = 20.sp) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("تاریخ را به تقویم هجری شمسی انتخاب کن", color = JalaliPurple, fontSize = 13.sp)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically) {
                    JalaliNumberPicker(day,1,maxDay,{day=it.coerceAtMost(maxDay)},Modifier.width(64.dp))
                    JalaliNumberPicker(month,1,12,{month=it;day=day.coerceAtMost(jalaliMonthLength(year,month))},Modifier.width(112.dp),JalaliMonths)
                    JalaliNumberPicker(year,1300,1500,{year=it;day=day.coerceAtMost(jalaliMonthLength(year,month))},Modifier.width(82.dp))
                }
            }
        },
        confirmButton = {
            Button(onClick={
                val g=jalaliToGregorian(year,month,day.coerceAtMost(maxDay))
                val selected=Calendar.getInstance().apply {
                    timeInMillis=initialMillis
                    set(Calendar.YEAR,g.first);set(Calendar.MONTH,g.second-1);set(Calendar.DAY_OF_MONTH,g.third)
                    set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)
                }
                onDateSelected(selected.timeInMillis)
            },colors=ButtonDefaults.buttonColors(containerColor=JalaliPurple)){Text("تأیید تاریخ")}
        },
        dismissButton={TextButton(onClick=onDismiss){Text("انصراف",color=JalaliInk)}}
    )
}

@Composable
private fun JalaliNumberPicker(value:Int,min:Int,max:Int,onValueChange:(Int)->Unit,modifier:Modifier,displayed:List<String>?=null) {
    AndroidView(modifier=modifier.height(142.dp),factory={context->
        NumberPicker(context).apply {
            layoutParams=ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT)
            wrapSelectorWheel=true
            descendantFocusability=NumberPicker.FOCUS_BLOCK_DESCENDANTS
            setOnValueChangedListener{_,_,newValue->onValueChange(newValue)}
        }
    },update={picker->
        picker.displayedValues=null
        picker.minValue=min
        picker.maxValue=max
        picker.value=value.coerceIn(min,max)
        picker.displayedValues=displayed?.toTypedArray()
        if(displayed==null) picker.setFormatter{n->faDigits(n.toString())}
    })
}
