package com.timemate.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.NotificationManager

class AlarmNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, -1L)
        when (action) {
            "SNOOZE" -> if (id != -1L) {
                AlarmScheduler.scheduleSnooze(context, intent, intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE, 5))
            }
            "DONE" -> Unit
            else -> return
        }
        context.getSystemService(NotificationManager::class.java).cancel(4107)
        context.startService(Intent(context, AlarmAudioService::class.java).setAction("STOP_ALARM"))
        val close = Intent(context, RingingAlarmActivity::class.java).apply {
            this.action = "com.timemate.app.alarm.DISMISS_FROM_NOTIFICATION"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { context.startActivity(close) }
    }
}
