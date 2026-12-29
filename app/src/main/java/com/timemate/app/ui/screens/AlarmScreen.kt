package com.timemate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.timemate.app.data.Alarm
import com.timemate.app.ui.components.NeoCard
import com.timemate.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreen(
    onBack: () -> Unit
) {
    var alarms by remember { mutableStateOf(listOf<Alarm>()) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("بیدارباش", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "بازگشت")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundLight
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = PrimaryBlue
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "افزودن آلارم", tint = SoftWhite)
            }
        },
        containerColor = BackgroundLight
    ) { padding ->
        if (alarms.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "هنوز آلارمی ثبت نشده\nروی + بزنید",
                    color = TextSecondary,
                    fontSize = 16.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(alarms, key = { it.id }) { alarm ->
                    AlarmItem(
                        alarm = alarm,
                        onDelete = {
                            alarms = alarms.filter { it.id != alarm.id }
                        },
                        onToggle = {
                            alarms = alarms.map {
                                if (it.id == alarm.id) it.copy(isEnabled = !it.isEnabled)
                                else it
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddAlarmDialog(
            onDismiss = { showAddDialog = false },
            onSave = { hour, minute, days ->
                val newAlarm = Alarm(hour = hour, minute = minute, days = days)
                alarms = alarms + newAlarm
                showAddDialog = false
            }
        )
    }
}

@Composable
fun AlarmItem(
    alarm: Alarm,
    onDelete: () -> Unit,
    onToggle: () -> Unit
) {
    val daysName = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    NeoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = String.format("%02d:%02d", alarm.hour, alarm.minute),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row {
                    daysName.forEachIndexed { index, day ->
                        Text(
                            text = day,
                            fontSize = 12.sp,
                            color = if (alarm.days.getOrElse(index) { false }) PrimaryBlue else TextSecondary,
                            modifier = Modifier.padding(end = 6.dp),
                            fontWeight = if (alarm.days.getOrElse(index) { false }) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SoftWhite,
                        checkedTrackColor = PrimaryBlue
                    )
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = TextSecondary)
                }
            }
        }
    }
}

@Composable
fun AddAlarmDialog(
    onDismiss: () -> Unit,
    onSave: (hour: Int, minute: Int, days: List<Boolean>) -> Unit
) {
    var hour by remember { mutableStateOf(7) }
    var minute by remember { mutableStateOf(0) }
    var selectedDays by remember { mutableStateOf(List(7) { false }) }

    val daysName = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن آلارم جدید", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                // انتخاب ساعت و دقیقه (ساده)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // ساعت
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = { if (hour < 23) hour++ else hour = 0 }) {
                            Text("▲", fontSize = 18.sp)
                        }
                        Text(
                            text = String.format("%02d", hour),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { if (hour > 0) hour-- else hour = 23 }) {
                            Text("▼", fontSize = 18.sp)
                        }
                    }

                    Text(" : ", fontSize = 36.sp, fontWeight = FontWeight.Bold)

                    // دقیقه
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = { if (minute < 59) minute++ else minute = 0 }) {
                            Text("▲", fontSize = 18.sp)
                        }
                        Text(
                            text = String.format("%02d", minute),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { if (minute > 0) minute-- else minute = 59 }) {
                            Text("▼", fontSize = 18.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text("روزهای هفته:", fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))

                daysName.forEachIndexed { index, day ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = selectedDays[index],
                            onCheckedChange = { isChecked ->
                                selectedDays = selectedDays.toMutableList().also { days ->
                                    days[index] = isChecked
                                }
                            }
                        )
                        Text(day)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(hour, minute, selectedDays) }) {
                Text("ثبت آلارم", color = PrimaryBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
