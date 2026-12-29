package com.timemate.app.data

data class Alarm(
    val id: Long = System.currentTimeMillis(),
    val hour: Int,
    val minute: Int,
    val days: List<Boolean> = List(7) { false },
    val isEnabled: Boolean = true,
    val label: String = "هشدار",
    val tone: String = "default",
    val toneTitle: String = "صدای پیش‌فرض",
    val volume: Int = 80,
    val fadeIn: Boolean = true,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 5
)
