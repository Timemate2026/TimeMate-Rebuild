package com.timemate.app.medicine

import androidx.activity.ComponentActivity
import android.os.Bundle
import android.view.WindowManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MedicineRingingActivity:ComponentActivity(){
 private var alarmRingtone:Ringtone?=null
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true)}else window.addFlags(524288 or 2097152)
  window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
  val id=intent.getStringExtra("id")?:run{finish();return}
  val x=MedicineStore.all(this).firstOrNull{it.id==id}?:run{finish();return}
  startMedicineSound()
  setContent{MaterialTheme{Column(Modifier.fillMaxSize().background(Color(0xFFF5F4EE)).padding(horizontal=22.dp, vertical=30.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
   Text("💊",fontSize=76.sp)
   Text("زمان مصرف دارو",fontSize=30.sp,fontWeight=FontWeight.Bold,color=Color(0xFF174C4A))
   Spacer(Modifier.height(24.dp))
   Text("نام دارو",fontSize=21.sp,fontWeight=FontWeight.SemiBold,color=Color(0xFF59615D))
   Text(x.name,fontSize=42.sp,lineHeight=50.sp,fontWeight=FontWeight.ExtraBold,color=Color(0xFF145B56),textAlign=TextAlign.Center)
   Spacer(Modifier.height(22.dp))
   Text("نحوه مصرف",fontSize=21.sp,fontWeight=FontWeight.SemiBold,color=Color(0xFF59615D))
   Text(x.dose,fontSize=32.sp,lineHeight=40.sp,fontWeight=FontWeight.Bold,color=Color(0xFF242B29),textAlign=TextAlign.Center)
   Spacer(Modifier.height(34.dp))
   Button({act("com.timemate.medicine.TAKEN",id);finish()},Modifier.fillMaxWidth().height(76.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF236B68)),shape=RoundedCornerShape(18.dp)){Text("مصرف شد",fontSize=25.sp,fontWeight=FontWeight.Bold)}
   Spacer(Modifier.height(12.dp))
   OutlinedButton({act("com.timemate.medicine.SNOOZE",id);finish()},Modifier.fillMaxWidth().height(68.dp),shape=RoundedCornerShape(18.dp)){Text("تعویق • "+x.snoozeMinutes+" دقیقه",fontSize=23.sp,fontWeight=FontWeight.Bold)}
   TextButton({act("com.timemate.medicine.SKIPPED",id);finish()}){Text("رد کردن نوبت",fontSize=19.sp,color=Color(0xFF9B5550))}
  }}}
 }
 private fun startMedicineSound(){
  val uri=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?:RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?:return
  alarmRingtone=runCatching{RingtoneManager.getRingtone(this,uri)?.apply{
   if(Build.VERSION.SDK_INT>=21)setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
   if(Build.VERSION.SDK_INT>=28)isLooping=true
   play()
  }}.getOrNull()
 }
 private fun act(a:String,id:String){sendBroadcast(android.content.Intent(this,MedicineReceiver::class.java).setAction(a).putExtra("id",id))}
 override fun onDestroy(){runCatching{alarmRingtone?.stop()};alarmRingtone=null;super.onDestroy()}
}
