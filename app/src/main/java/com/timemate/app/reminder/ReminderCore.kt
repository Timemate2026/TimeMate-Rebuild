package com.timemate.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

data class ReminderItem(
    val id:String, val title:String, val note:String, val at:Long,
    val repeat:Int, val enabled:Boolean, val volume:Int=70, val snooze:Int=10
)

object ReminderStore {
    private const val PREFS="timemate_reminders"
    fun all(c:Context):List<ReminderItem> = runCatching {
        val a=JSONArray(c.getSharedPreferences(PREFS,0).getString("items","[]") ?: "[]")
        (0 until a.length()).map { i -> a.getJSONObject(i).let { o ->
            ReminderItem(o.optString("id"),o.optString("title"),o.optString("note"),o.optLong("at"),
                o.optInt("repeat"),o.optBoolean("enabled",true),o.optInt("volume",70),o.optInt("snooze",10))
        } }
    }.getOrDefault(emptyList())
    fun save(c:Context, items:List<ReminderItem>) {
        val a=JSONArray()
        items.forEach { x -> a.put(JSONObject().put("id",x.id).put("title",x.title).put("note",x.note)
            .put("at",x.at).put("repeat",x.repeat).put("enabled",x.enabled).put("volume",x.volume).put("snooze",x.snooze)) }
        c.getSharedPreferences(PREFS,0).edit().putString("items",a.toString()).apply()
    }
    fun put(c:Context,item:ReminderItem) {
        val list=all(c).toMutableList(); val i=list.indexOfFirst{it.id==item.id}
        if(i<0) list.add(item) else list[i]=item
        save(c,list); if(item.enabled) schedule(c,item) else cancel(c,item.id)
    }
    fun delete(c:Context,id:String) { cancel(c,id); save(c,all(c).filterNot{it.id==id}) }
    fun next(item:ReminderItem,now:Long=System.currentTimeMillis()):Long {
        if(item.repeat==0) return item.at
        val cal=Calendar.getInstance().apply{timeInMillis=item.at}
        while(cal.timeInMillis<=now) cal.add(if(item.repeat==1) Calendar.DAY_OF_YEAR else Calendar.WEEK_OF_YEAR,1)
        return cal.timeInMillis
    }
    fun schedule(c:Context,item:ReminderItem) {
        val at=next(item)
        val am=c.getSystemService(AlarmManager::class.java)
        val pi=pending(c,item.id)
        if(Build.VERSION.SDK_INT>=31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)
        else if(Build.VERSION.SDK_INT>=23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)
        else am.setExact(AlarmManager.RTC_WAKEUP,at,pi)
    }
    private fun pending(c:Context,id:String):PendingIntent = PendingIntent.getBroadcast(c,id.hashCode(),
        Intent(c,ReminderReceiver::class.java).putExtra("reminder_id",id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun cancel(c:Context,id:String) { c.getSystemService(AlarmManager::class.java).cancel(pending(c,id)) }
    fun snooze(c:Context,item:ReminderItem) {
        val at=System.currentTimeMillis()+item.snooze*60_000L
        val pi=PendingIntent.getBroadcast(c,item.id.hashCode() xor 0x35791,
            Intent(c,ReminderReceiver::class.java).putExtra("reminder_id",item.id).putExtra("snooze",true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        c.getSystemService(AlarmManager::class.java).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)
    }
    fun id()=UUID.randomUUID().toString()
}

class ReminderReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        if(intent.action=="com.timemate.reminder.SNOOZE" || intent.action=="com.timemate.reminder.DONE") {
            val actionId=intent.getStringExtra("reminder_id") ?: return
            val actionItem=ReminderStore.all(context).firstOrNull{it.id==actionId} ?: return
            if(intent.action=="com.timemate.reminder.SNOOZE") ReminderStore.snooze(context,actionItem)
            context.getSystemService(android.app.NotificationManager::class.java).cancel(actionId.hashCode())
            val close=Intent(context,ReminderRingingActivity::class.java).apply {
                action="com.timemate.reminder.DISMISS_FROM_NOTIFICATION"
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            runCatching { context.startActivity(close) }
            return
        }
        if(intent.action==Intent.ACTION_BOOT_COMPLETED || intent.action==Intent.ACTION_MY_PACKAGE_REPLACED) {
            ReminderStore.all(context).filter{it.enabled}.forEach{ReminderStore.schedule(context,it)}; return
        }
        val id=intent.getStringExtra("reminder_id") ?: return
        val isSnooze=intent.getBooleanExtra("snooze",false)
        val item=ReminderStore.all(context).firstOrNull{it.id==id && (it.enabled || isSnooze)} ?: return
        val open=Intent(context,ReminderRingingActivity::class.java).putExtra("reminder_id",id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val channel="timemate_reminder_alerts"
        val nm=context.getSystemService(android.app.NotificationManager::class.java)
        if(Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(android.app.NotificationChannel(channel,"یادآورهای TimeMate",android.app.NotificationManager.IMPORTANCE_HIGH).apply {
            lockscreenVisibility=android.app.Notification.VISIBILITY_PUBLIC; setSound(null,null)
        })
        val pi=PendingIntent.getActivity(context,id.hashCode(),open,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder=if(Build.VERSION.SDK_INT>=26) android.app.Notification.Builder(context,channel) else android.app.Notification.Builder(context)
        val snoozeAction=PendingIntent.getBroadcast(context,id.hashCode() xor 0x1357,
            Intent(context,ReminderReceiver::class.java).setAction("com.timemate.reminder.SNOOZE").putExtra("reminder_id",id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val doneAction=PendingIntent.getBroadcast(context,id.hashCode() xor 0x2468,
            Intent(context,ReminderReceiver::class.java).setAction("com.timemate.reminder.DONE").putExtra("reminder_id",id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        nm.notify(id.hashCode(),builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(item.title)
            .setContentText(item.note.ifBlank{"زمان یادآوری فرا رسیده است"}).setCategory(android.app.Notification.CATEGORY_ALARM)
            .setVisibility(android.app.Notification.VISIBILITY_PUBLIC).setOngoing(true).setAutoCancel(false)
            .setContentIntent(pi).setFullScreenIntent(pi,true)
            .addAction(0,"تعویق",snoozeAction).addAction(0,"انجام شد",doneAction).build())
        if(!isSnooze) {
            if(item.repeat==0) ReminderStore.save(context,ReminderStore.all(context).map{if(it.id==id) it.copy(enabled=false) else it})
            else ReminderStore.schedule(context,item)
        }
    }
}
