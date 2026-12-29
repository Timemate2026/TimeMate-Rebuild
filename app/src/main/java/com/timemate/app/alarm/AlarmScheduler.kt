package com.timemate.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {
    const val EXTRA_ID = "alarm_id"
    const val EXTRA_LABEL = "alarm_label"
    const val EXTRA_TONE = "alarm_tone"
    const val EXTRA_TONE_TITLE = "alarm_tone_title"
    const val EXTRA_VOLUME = "alarm_volume"
    const val EXTRA_FADE = "alarm_fade"
    const val EXTRA_VIBRATE = "alarm_vibrate"
    const val EXTRA_SNOOZE = "snooze_minutes"
    const val EXTRA_HOUR = "alarm_hour"
    const val EXTRA_MINUTE = "alarm_minute"

    fun schedule(context: Context, id: Long, hour: Int, minute: Int, days: List<Boolean>,
                 label: String, tone: String, toneTitle: String, volume: Int,
                 fade: Boolean, vibrate: Boolean, snoozeMinutes: Int) {
        val at = nextTime(hour, minute, days)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ID, id); putExtra(EXTRA_LABEL, label)
            putExtra(EXTRA_HOUR, hour); putExtra(EXTRA_MINUTE, minute)
            putExtra(EXTRA_TONE, tone); putExtra(EXTRA_TONE_TITLE, toneTitle)
            putExtra(EXTRA_VOLUME, volume); putExtra(EXTRA_FADE, fade)
            putExtra(EXTRA_VIBRATE, vibrate); putExtra(EXTRA_SNOOZE, snoozeMinutes)
        }
        val pi = PendingIntent.getBroadcast(context, id.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val manager = context.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            if (Build.VERSION.SDK_INT >= 23) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else manager.setExact(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun scheduleSnooze(context: Context, source: Intent, minutes: Int) {
        val id = source.getLongExtra(EXTRA_ID, System.currentTimeMillis())
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            source.extras?.let { putExtras(it) }
            putExtra(EXTRA_ID, id)
            putExtra("is_snooze", true)
        }
        val pi = PendingIntent.getBroadcast(context, id.toInt() xor 0x5A5A5A5A, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val manager = context.getSystemService(AlarmManager::class.java)
        val at = System.currentTimeMillis() + minutes * 60_000L
        if (Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else if (Build.VERSION.SDK_INT >= 23) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else manager.setExact(AlarmManager.RTC_WAKEUP, at, pi)
    }

    fun cancel(context: Context, id: Long) {
        val pi = PendingIntent.getBroadcast(context, id.toInt(),
            Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        context.getSystemService(AlarmManager::class.java).cancel(pi)
    }

    fun nextTime(hour: Int, minute: Int, days: List<Boolean>): Long {
        val now = Calendar.getInstance()
        for (offset in 0..7) {
            val candidate = (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
                set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val selected = days.size == 7 && days.any { it }
            val index = candidate.get(Calendar.DAY_OF_WEEK) % 7 // Saturday=0
            if (candidate.timeInMillis > now.timeInMillis &&
                (!selected || (index in days.indices && days[index]))) return candidate.timeInMillis
        }
        return now.timeInMillis + 60_000L
    }
}
