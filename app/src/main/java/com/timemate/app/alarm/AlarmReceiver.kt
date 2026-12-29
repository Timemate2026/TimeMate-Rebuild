package com.timemate.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val service = Intent(context, AlarmAudioService::class.java).apply { putExtras(intent) }
        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service) else context.startService(service)
        val screen = Intent(context, RingingAlarmActivity::class.java).apply {
            putExtras(intent)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        runCatching { context.startActivity(screen) }
    }
}
