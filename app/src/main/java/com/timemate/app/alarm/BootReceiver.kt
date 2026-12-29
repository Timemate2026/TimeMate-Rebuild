package com.timemate.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.json.JSONArray
import java.util.Calendar

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED && intent.action != "android.intent.action.TIME_SET" && intent.action != "android.intent.action.TIMEZONE_CHANGED") return
        val raw = context.getSharedPreferences("timemate_alarms",0).getString("items",null) ?: return
        runCatching {
            val arr=JSONArray(raw)
            for(i in 0 until arr.length()) {
                val o=arr.getJSONObject(i); if(!o.optBoolean("enabled",true)) continue
                val d=o.optJSONArray("days") ?: JSONArray()
                val days=List(7){d.optBoolean(it,false)}
                AlarmScheduler.schedule(context,o.optLong("id"),o.optInt("hour",7),o.optInt("minute",0),days,
                    o.optString("label","هشدار"),o.optString("tone","default"),o.optString("toneTitle","صدای پیش‌فرض"),
                    o.optInt("volume",80),o.optBoolean("fade",true),o.optBoolean("vibrate",true),o.optInt("snooze",5))
            }
        }
    }
}
