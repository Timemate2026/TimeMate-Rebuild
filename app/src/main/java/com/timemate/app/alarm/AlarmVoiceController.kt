package com.timemate.app.alarm

import android.content.Context
import com.timemate.app.data.Alarm
import org.json.JSONArray
import org.json.JSONObject

/**
 * Writes voice-created alarms in exactly the same SharedPreferences format
 * used by AlarmScreen, then schedules them through the app's normal scheduler.
 */
object AlarmVoiceController {
    fun create(context: Context, hour: Int, minute: Int, label: String): Boolean {
        if (hour !in 0..23 || minute !in 0..59 || label.isBlank()) return false
        return runCatching {
            val prefs = context.getSharedPreferences("timemate_alarms", 0)
            val existing = JSONArray(prefs.getString("items", "[]") ?: "[]")
            val alarm = Alarm(
                id = System.currentTimeMillis(),
                hour = hour,
                minute = minute,
                days = List(7) { false },
                isEnabled = true,
                label = label.trim()
            )
            val item = JSONObject().apply {
                put("id", alarm.id)
                put("hour", alarm.hour)
                put("minute", alarm.minute)
                put("days", JSONArray().apply { alarm.days.forEach { put(it) } })
                put("enabled", alarm.isEnabled)
                put("label", alarm.label)
                put("tone", alarm.tone)
                put("toneTitle", alarm.toneTitle)
                put("volume", alarm.volume)
                put("fade", alarm.fadeIn)
                put("vibrate", alarm.vibrate)
                put("snooze", alarm.snoozeMinutes)
            }
            existing.put(item)
            prefs.edit().putString("items", existing.toString()).commit()
            AlarmScheduler.schedule(
                context, alarm.id, alarm.hour, alarm.minute, alarm.days, alarm.label,
                alarm.tone, alarm.toneTitle, alarm.volume, alarm.fadeIn,
                alarm.vibrate, alarm.snoozeMinutes
            )
            true
        }.getOrDefault(false)
    }
}
