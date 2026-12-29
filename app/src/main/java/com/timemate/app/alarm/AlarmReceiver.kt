package com.timemate.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, -1L)
        if (!intent.getBooleanExtra("is_snooze", false) && id != -1L) {
            val prefs = context.getSharedPreferences("timemate_alarms", 0)
            val raw = prefs.getString("items", "[]") ?: "[]"
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    if (item.optLong("id") != id) continue
                    val daysJson = item.optJSONArray("days") ?: JSONArray()
                    val days = List(7) { daysJson.optBoolean(it, false) }
                    if (days.any { it }) {
                        AlarmScheduler.schedule(context, id, item.optInt("hour", 7), item.optInt("minute", 0), days,
                            item.optString("label", "هشدار"), item.optString("tone", "default"),
                            item.optString("toneTitle", "صدای پیش‌فرض"), item.optInt("volume", 80),
                            item.optBoolean("fade", true), item.optBoolean("vibrate", true), item.optInt("snooze", 5))
                    } else {
                        item.put("enabled", false)
                        prefs.edit().putString("items", arr.toString()).apply()
                    }
                    break
                }
            }
        }
        val service = Intent(context, AlarmAudioService::class.java).apply { putExtras(intent) }
        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service) else context.startService(service)
        val screen = Intent(context, RingingAlarmActivity::class.java).apply {
            putExtras(intent)
            // The ringing screen gets its own clean task. Finishing it returns to the
            // launcher instead of exposing an already-running TimeMate home screen.
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        runCatching { context.startActivity(screen) }
    }
}
