package com.timemate.app.data

data class Alarm(
    val id: Long = System.currentTimeMillis(),
    val hour: Int,
    val minute: Int,
    val days: List<Boolean> = List(7) { false }, // شنبه تا جمعه
    val isEnabled: Boolean = true,
    val label: String = "آلارم"
)
