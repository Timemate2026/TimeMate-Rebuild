package com.timemate.app.medicine

import android.app.*
import android.content.*
import android.media.AudioManager
import android.media.ToneGenerator
import android.app.KeyguardManager
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class MedicineItem(val id:String,val name:String,val dose:String,val startAt:Long,val intervalMinutes:Int,val stopMode:Int,val doseLimit:Int,val endAt:Long,val volume:Int,val snoozeMinutes:Int,val enabled:Boolean,val tone:String="default",val toneTitle:String="صدای پیش‌فرض",val fadeIn:Boolean=true)
data class MedicineHistory(val id:String,val medicineId:String,val medicineName:String,val dose:String,val actionAt:Long,val status:String)

object MedicineStore {
 private const val P="timemate_medicine_v1"
 fun all(c:Context)=runCatching { val a=JSONArray(c.getSharedPreferences(P,0).getString("items","[]")); (0 until a.length()).map { a.getJSONObject(it).let { o -> MedicineItem(o.optString("id"),o.optString("name"),o.optString("dose"),o.optLong("startAt"),o.optInt("intervalMinutes",480),o.optInt("stopMode"),o.optInt("doseLimit",10),o.optLong("endAt"),o.optInt("volume",70),o.optInt("snoozeMinutes",5),o.optBoolean("enabled",true),o.optString("tone","default"),o.optString("toneTitle","صدای پیش‌فرض"),o.optBoolean("fadeIn",true)) } } }.getOrDefault(emptyList())
 private fun save(c:Context,l:List<MedicineItem>){ val a=JSONArray();l.forEach{x->a.put(JSONObject().put("id",x.id).put("name",x.name).put("dose",x.dose).put("startAt",x.startAt).put("intervalMinutes",x.intervalMinutes).put("stopMode",x.stopMode).put("doseLimit",x.doseLimit).put("endAt",x.endAt).put("volume",x.volume).put("snoozeMinutes",x.snoozeMinutes).put("enabled",x.enabled).put("tone",x.tone).put("toneTitle",x.toneTitle).put("fadeIn",x.fadeIn))};c.getSharedPreferences(P,0).edit().putString("items",a.toString()).apply() }
 fun put(c:Context,x:MedicineItem){val l=all(c).toMutableList();val i=l.indexOfFirst{it.id==x.id};if(i<0)l.add(x)else l[i]=x;save(c,l);if(x.enabled)schedule(c,x,x.startAt)else cancel(c,x.id)}
 fun update(c:Context,x:MedicineItem){save(c,all(c).map{if(it.id==x.id)x else it})}
 fun delete(c:Context,id:String){cancel(c,id);save(c,all(c).filterNot{it.id==id})}
 fun history(c:Context)=runCatching{val a=JSONArray(c.getSharedPreferences(P,0).getString("history","[]"));(0 until a.length()).map{a.getJSONObject(it).let{o->MedicineHistory(o.optString("id"),o.optString("medicineId"),o.optString("medicineName"),o.optString("dose"),o.optLong("actionAt"),o.optString("status"))}}.sortedByDescending{it.actionAt}}.getOrDefault(emptyList())
 fun record(c:Context,x:MedicineItem,status:String){val l=history(c).toMutableList();l.add(MedicineHistory(UUID.randomUUID().toString(),x.id,x.name,x.dose,System.currentTimeMillis(),status));val a=JSONArray();l.take(500).forEach{a.put(JSONObject().put("id",it.id).put("medicineId",it.medicineId).put("medicineName",it.medicineName).put("dose",it.dose).put("actionAt",it.actionAt).put("status",it.status))};c.getSharedPreferences(P,0).edit().putString("history",a.toString()).apply()}
 fun taken(c:Context,id:String)=history(c).count{it.medicineId==id&&it.status=="taken"}
 fun schedule(c:Context,x:MedicineItem,at:Long){val pi=PendingIntent.getBroadcast(c,x.id.hashCode(),Intent(c,MedicineReceiver::class.java).setAction("com.timemate.medicine.ALARM").putExtra("id",x.id),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);val am=c.getSystemService(AlarmManager::class.java);if(Build.VERSION.SDK_INT>=31&&!am.canScheduleExactAlarms())am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at.coerceAtLeast(System.currentTimeMillis()+2000),pi) else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at.coerceAtLeast(System.currentTimeMillis()+2000),pi)}
 fun cancel(c:Context,id:String){val pi=PendingIntent.getBroadcast(c,id.hashCode(),Intent(c,MedicineReceiver::class.java).setAction("com.timemate.medicine.ALARM"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);c.getSystemService(AlarmManager::class.java).cancel(pi)}
 fun next(c:Context,x:MedicineItem):Long {val last=history(c).firstOrNull{it.medicineId==x.id&&it.status=="taken"}?.actionAt?:x.startAt;return if(last==x.startAt)x.startAt else last+x.intervalMinutes*60000L}
 fun advance(c:Context,x:MedicineItem){val n=taken(c,x.id);val at=next(c,x);val keep=when(x.stopMode){1->n<x.doseLimit;2->at<=x.endAt;else->true};if(x.enabled&&keep)schedule(c,x,at)else{update(c,x.copy(enabled=false));cancel(c,x.id)}}
 fun id()=UUID.randomUUID().toString()
}

class MedicineReceiver:BroadcastReceiver(){
 override fun onReceive(c:Context,i:Intent){
  if(i.action=="android.intent.action.BOOT_COMPLETED"||i.action=="android.intent.action.MY_PACKAGE_REPLACED"){MedicineStore.all(c).filter{it.enabled}.forEach{MedicineStore.schedule(c,it,MedicineStore.next(c,it).coerceAtLeast(System.currentTimeMillis()+5000))};return}
  val action=i.action?:return
  val id=i.getStringExtra("id")?:return
  val x=MedicineStore.all(c).firstOrNull{it.id==id}?:return
  when(action){
   "com.timemate.medicine.ESCALATE"->escalate(c,x)
   "com.timemate.medicine.TAKEN","com.timemate.medicine.SKIPPED"->{cancelEscalation(c,id);val taken=action.endsWith("TAKEN");MedicineStore.record(c,x,if(taken)"taken" else "skipped");c.getSystemService(NotificationManager::class.java).cancel(id.hashCode());if(taken)MedicineStore.advance(c,x)else MedicineStore.schedule(c,x,System.currentTimeMillis()+x.intervalMinutes*60000L)}
   "com.timemate.medicine.SNOOZE"->{cancelEscalation(c,id);MedicineStore.schedule(c,x,System.currentTimeMillis()+x.snoozeMinutes*60000L);c.getSystemService(NotificationManager::class.java).cancel(id.hashCode())}
   "com.timemate.medicine.ALARM"->notify(c,x)
  }
 }
 private fun escalationPending(c:Context,x:MedicineItem):PendingIntent = PendingIntent.getBroadcast(c,x.id.hashCode() xor 0x4D31,Intent(c,MedicineReceiver::class.java).setAction("com.timemate.medicine.ESCALATE").putExtra("id",x.id),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
 private fun scheduleEscalation(c:Context,x:MedicineItem,delay:Long=30000L){val at=System.currentTimeMillis()+delay;val am=c.getSystemService(AlarmManager::class.java);val pi=escalationPending(c,x);if(Build.VERSION.SDK_INT>=23)am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)else am.set(AlarmManager.RTC_WAKEUP,at,pi)}
 private fun cancelEscalation(c:Context,id:String){val pi=PendingIntent.getBroadcast(c,id.hashCode() xor 0x4D31,Intent(c,MedicineReceiver::class.java).setAction("com.timemate.medicine.ESCALATE"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);c.getSystemService(AlarmManager::class.java).cancel(pi)}
 private fun escalate(c:Context,x:MedicineItem){
  val locked=runCatching{c.getSystemService(KeyguardManager::class.java).isKeyguardLocked}.getOrDefault(false)
  if(!locked){scheduleEscalation(c,x);return}
  val audio=c.getSystemService(AudioManager::class.java)
  val inCall=audio.mode==AudioManager.MODE_IN_CALL||audio.mode==AudioManager.MODE_IN_COMMUNICATION
  if(inCall){runCatching{val tone=ToneGenerator(AudioManager.STREAM_NOTIFICATION,65);tone.startTone(ToneGenerator.TONE_PROP_BEEP,180);android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({runCatching{tone.release()}},250)};scheduleEscalation(c,x,15000L);return}
  c.getSystemService(NotificationManager::class.java).cancel(x.id.hashCode())
  notify(c,x)
 }
 private fun notify(c:Context,x:MedicineItem){
  val ch="timemate_medicine";val nm=c.getSystemService(NotificationManager::class.java)
  if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel(ch,"یادآور دارو",NotificationManager.IMPORTANCE_HIGH).apply{description="هشدار مصرف دارو";lockscreenVisibility=Notification.VISIBILITY_PUBLIC})
  fun pi(action:String,k:Int)=PendingIntent.getBroadcast(c,x.id.hashCode() xor k,Intent(c,MedicineReceiver::class.java).setAction(action).putExtra("id",x.id),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  val open=PendingIntent.getActivity(c,x.id.hashCode(),Intent(c,MedicineRingingActivity::class.java).putExtra("id",x.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  val locked=runCatching{c.getSystemService(KeyguardManager::class.java).isKeyguardLocked}.getOrDefault(false)
  val n=Notification.Builder(c,ch).setSmallIcon(android.R.drawable.ic_menu_info_details).setContentTitle("زمان مصرف دارو • "+x.name).setContentText(x.dose).setStyle(Notification.BigTextStyle().bigText("دارو: "+x.name+"\nنحوه مصرف: "+x.dose)).setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true).setContentIntent(open).apply{if(locked)setFullScreenIntent(open,true)}.addAction(0,"مصرف شد",pi("com.timemate.medicine.TAKEN",11)).addAction(0,"تعویق",pi("com.timemate.medicine.SNOOZE",22)).addAction(0,"رد کردن",pi("com.timemate.medicine.SKIPPED",33)).build()
  nm.notify(x.id.hashCode(),n)
  scheduleEscalation(c,x)
  val nextAt=System.currentTimeMillis()+x.intervalMinutes*60000L
  val shouldContinue=when(x.stopMode){1->MedicineStore.taken(c,x.id)<x.doseLimit;2->nextAt<=x.endAt;else->true}
  if(shouldContinue)MedicineStore.schedule(c,x,nextAt)else MedicineStore.update(c,x.copy(enabled=false))
 }
}
