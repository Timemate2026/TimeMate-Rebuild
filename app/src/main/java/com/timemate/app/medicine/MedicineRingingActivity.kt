package com.timemate.app.medicine
import androidx.activity.ComponentActivity
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
class MedicineRingingActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.addFlags(524288 or 4194304 or 2097152);val id=intent.getStringExtra("id")?:run{finish();return};val x=MedicineStore.all(this).firstOrNull{it.id==id}?:run{finish();return};setContent{MaterialTheme{Column(Modifier.fillMaxSize().background(Color(0xFFF5F4EE)).padding(25.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Text("💊",fontSize=64.sp);Text("زمان مصرف دارو",fontSize=25.sp,fontWeight=FontWeight.Bold,color=Color(0xFF174C4A));Text(x.name,fontSize=28.sp,fontWeight=FontWeight.Bold,color=Color(0xFF236B68));Text(x.dose,fontSize=19.sp);Spacer(Modifier.height(30.dp));Button({act("com.timemate.medicine.TAKEN",id);finish()},Modifier.fillMaxWidth().height(58.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF236B68)),shape=RoundedCornerShape(16.dp)){Text("مصرف شد",fontSize=18.sp)};OutlinedButton({act("com.timemate.medicine.SNOOZE",id);finish()},Modifier.fillMaxWidth().height(54.dp)){Text("تعویق "+x.snoozeMinutes+" دقیقه")};TextButton({act("com.timemate.medicine.SKIPPED",id);finish()}){Text("رد کردن نوبت",color=Color(0xFF9B5550))}}}}}
 private fun act(a:String,id:String){sendBroadcast(android.content.Intent(this,MedicineReceiver::class.java).setAction(a).putExtra("id",id))}
}
