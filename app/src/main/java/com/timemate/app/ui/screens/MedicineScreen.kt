package com.timemate.app.ui.screens

import android.widget.NumberPicker
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import com.timemate.app.medicine.*
import java.text.SimpleDateFormat
import java.util.*

private val BG=Color(0xFFF5F4EE);private val INK=Color(0xFF203A37);private val JADE=Color(0xFF236B68);private val SOFT=Color(0xFFE2ECE6);private val COPPER=Color(0xFFC58A62);private val MUTED=Color(0xFF71817B)
@Composable fun MedicineScreen(onBack:()->Unit){
 val c=LocalContext.current;var meds by remember{mutableStateOf(MedicineStore.all(c))};var hist by remember{mutableStateOf(MedicineStore.history(c))};var history by remember{mutableStateOf(false)};var editor by remember{mutableStateOf(false)};var editing by remember{mutableStateOf<MedicineItem?>(null)}
 fun reload(){meds=MedicineStore.all(c);hist=MedicineStore.history(c)}
 val tr= rememberInfiniteTransition(label="pill");val tilt by tr.animateFloat(-7f,7f,infiniteRepeatable(tween(900),RepeatMode.Reverse),label="tilt")
 Scaffold(containerColor=BG,floatingActionButton={if(!history)FloatingActionButton(onClick={editing=null;editor=true},containerColor=JADE,contentColor=Color.White){Icon(Icons.Rounded.Add,null)}}){p->
 Column(Modifier.fillMaxSize().padding(p).background(BG).padding(horizontal=20.dp)){
 Spacer(Modifier.height(38.dp))
 Row(verticalAlignment=Alignment.CenterVertically){Text("💊",fontSize=31.sp,modifier=Modifier.rotate(tilt));Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text("یادآور دارو",fontSize=25.sp,fontWeight=FontWeight.ExtraBold,color=INK);Text("برنامه منظم مصرف داروها",fontSize=12.sp,color=MUTED)};IconButton(onClick=onBack){Icon(Icons.Rounded.ArrowBack,null,tint=INK)}}
 Spacer(Modifier.height(18.dp))
 Row(Modifier.fillMaxWidth().background(Color.White,RoundedCornerShape(15.dp)).padding(4.dp)){listOf("داروهای من","تاریخچه مصرف").forEachIndexed{i,s->val sel=history==(i==1);Box(Modifier.weight(1f).background(if(sel)JADE else Color.Transparent,RoundedCornerShape(12.dp)).clickable{history=i==1}.padding(12.dp),contentAlignment=Alignment.Center){Text(s,color=if(sel)Color.White else MUTED,fontWeight=FontWeight.Bold)}}}
 Spacer(Modifier.height(14.dp))
 if(history){if(hist.isEmpty())EmptyMed("هنوز سابقه‌ای ثبت نشده","با انتخاب «مصرف شد» تاریخچه اینجا ثبت می‌شود")else LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp)){items(hist, key = { it.id }){h->Column(Modifier.fillMaxWidth().background(Color.White,RoundedCornerShape(16.dp)).border(1.dp,SOFT,RoundedCornerShape(16.dp)).padding(14.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text(h.medicineName,fontSize=17.sp,fontWeight=FontWeight.Bold,color=INK,modifier=Modifier.weight(1f));Text(if(h.status=="taken")"مصرف شد" else "رد شد",color=if(h.status=="taken")JADE else COPPER,fontWeight=FontWeight.Bold)};Text(h.dose,color=MUTED);Text(formatJalaliDate(h.actionAt)+" • "+SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date(h.actionAt)),color=INK,fontWeight=FontWeight.SemiBold)}}}}
 else if(meds.isEmpty())EmptyMed("هنوز دارویی ثبت نکردی","برای افزودن اولین دارو دکمه + را لمس کن")
 else{Row(verticalAlignment=Alignment.CenterVertically){Text("داروهای ثبت‌شده",fontSize=18.sp,fontWeight=FontWeight.Bold,color=INK);Spacer(Modifier.weight(1f));Text(meds.count{it.enabled}.toString()+" فعال",color=JADE,fontWeight=FontWeight.Bold)}
 Spacer(Modifier.height(10.dp));LazyColumn(verticalArrangement=Arrangement.spacedBy(11.dp),contentPadding=PaddingValues(bottom=90.dp)){items(meds, key = { it.id }){m->Column{Column(Modifier.fillMaxWidth().background(Color.White,RoundedCornerShape(18.dp)).border(1.dp,SOFT,RoundedCornerShape(18.dp)).padding(14.dp)){Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(m.name,fontSize=18.sp,fontWeight=FontWeight.ExtraBold,color=INK);Text(m.dose,color=MUTED)};Switch(m.enabled,{MedicineStore.put(c,m.copy(enabled=it));reload()},colors=SwitchDefaults.colors(checkedTrackColor=JADE))};Text("شروع: "+formatJalaliDate(m.startAt)+" • "+SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date(m.startAt)),color=JADE,fontWeight=FontWeight.Bold);Text("هر "+intervalLabel(m.intervalMinutes),color=MUTED);Text("مصرف ثبت‌شده: "+MedicineStore.taken(c,m.id),color=COPPER,fontWeight=FontWeight.Bold)}
 Row(Modifier.align(Alignment.CenterHorizontally).background(SOFT,RoundedCornerShape(bottomStart=12.dp,bottomEnd=12.dp)).padding(5.dp)){Text("ویرایش",Modifier.clickable{editing=m;editor=true}.padding(9.dp),color=JADE,fontWeight=FontWeight.Bold);Text("حذف",Modifier.clickable{MedicineStore.delete(c,m.id);reload()}.padding(9.dp),color=Color.Red,fontWeight=FontWeight.Bold)}
 }}}
 }
 }
 }
 if(editor)MedEditor(editing,{editor=false}){MedicineStore.put(c,it);reload();editor=false}
}
@Composable private fun EmptyMed(a:String,b:String){Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Text("💊",fontSize=60.sp);Text(a,fontSize=19.sp,fontWeight=FontWeight.Bold,color=INK);Text(b,color=MUTED,textAlign=TextAlign.Center)}}}
@Composable private fun MedEditor(old:MedicineItem?,close:()->Unit,save:(MedicineItem)->Unit){
 val c=LocalContext.current;var name by remember(old?.id){mutableStateOf(old?.name?:"")};var dose by remember(old?.id){mutableStateOf(old?.dose?:"")};var interval by remember(old?.id){mutableIntStateOf(old?.intervalMinutes?:480)};var mode by remember(old?.id){mutableIntStateOf(old?.stopMode?:0)};var count by remember(old?.id){mutableIntStateOf(old?.doseLimit?:10)};var intervalUnit by remember(old?.id){mutableIntStateOf(if((old?.intervalMinutes?:480)%60==0)0 else 1)};var intervalValue by remember(old?.id){mutableStateOf(if(intervalUnit==0)((old?.intervalMinutes?:480)/60).toString() else (old?.intervalMinutes?:480).toString())};var tone by remember(old?.id){mutableStateOf(old?.tone?:"default")};var toneTitle by remember(old?.id){mutableStateOf(old?.toneTitle?:"صدای پیش‌فرض")};var fade by remember(old?.id){mutableStateOf(old?.fadeIn?:true)};var musicOpen by remember{mutableStateOf(false)};var vol by remember(old?.id){mutableFloatStateOf((old?.volume?:70).toFloat())};var snooze by remember(old?.id){mutableIntStateOf(old?.snoozeMinutes?:5)}
 val cal=remember(old?.id){Calendar.getInstance().apply{timeInMillis=old?.startAt?:System.currentTimeMillis()+600000}};var date by remember{mutableStateOf(formatJalaliDate(cal.timeInMillis))};var time by remember{mutableStateOf(String.format(Locale.US,"%02d:%02d",cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE)))};val end=remember(old?.id){Calendar.getInstance().apply{timeInMillis=old?.endAt?:cal.timeInMillis+7*86400000L}};var endDate by remember{mutableStateOf(formatJalaliDate(end.timeInMillis))};var pickDate by remember{mutableStateOf(false)};var pickEnd by remember{mutableStateOf(false)};var pickTime by remember{mutableStateOf(false)};var error by remember{mutableStateOf(false)}
 if(pickDate)JalaliDatePickerDialog(cal.timeInMillis,{pickDate=false},{cal.timeInMillis=it;date=formatJalaliDate(it);pickDate=false})
 if(pickEnd)JalaliDatePickerDialog(end.timeInMillis,{pickEnd=false},{end.timeInMillis=it;endDate=formatJalaliDate(it);pickEnd=false})
 if(pickTime)WheelTime(cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE),{pickTime=false},{h,m->cal.set(Calendar.HOUR_OF_DAY,h);cal.set(Calendar.MINUTE,m);time=String.format(Locale.US,"%02d:%02d",h,m);pickTime=false})
 val bundledTones=remember{c.assets.list("alarm_sounds")?.filter{it.endsWith(".mp3",true)||it.endsWith(".wav",true)||it.endsWith(".ogg",true)||it.endsWith(".m4a",true)}?: emptyList()}
 val phonePicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->if(uri!=null){runCatching{c.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)};tone=uri.toString();toneTitle="آهنگ انتخابی گوشی"}}
 if(musicOpen)AlertDialog(onDismissRequest={musicOpen=false},containerColor=Color.White,title={Text("انتخاب آهنگ یادآور",color=INK,fontWeight=FontWeight.Bold)},text={Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
 Row(Modifier.fillMaxWidth().clickable{tone="default";toneTitle="صدای پیش‌فرض";musicOpen=false}.padding(8.dp),verticalAlignment=Alignment.CenterVertically){RadioButton(tone=="default",{tone="default";toneTitle="صدای پیش‌فرض";musicOpen=false});Text("صدای پیش‌فرض",color=INK)}
 if(bundledTones.isNotEmpty())Text("آهنگ‌های برنامه",color=JADE,fontWeight=FontWeight.Bold)
 bundledTones.forEach{file->val key="asset:$file";val title=file.substringBeforeLast('.');Row(Modifier.fillMaxWidth().clickable{tone=key;toneTitle=title;musicOpen=false}.padding(8.dp),verticalAlignment=Alignment.CenterVertically){RadioButton(tone==key,{tone=key;toneTitle=title;musicOpen=false});Text(title,color=INK)}}
 OutlinedButton(onClick={phonePicker.launch(arrayOf("audio/*"))},modifier=Modifier.fillMaxWidth()){Text("انتخاب آهنگ از گوشی")}
 }},confirmButton={TextButton(onClick={musicOpen=false}){Text("تأیید",color=JADE)}})
 AlertDialog(onDismissRequest=close,containerColor=Color(0xFFFFFEFA),title={Text(if(old==null)"ثبت برنامه دارویی" else "ویرایش دارو",color=INK,fontWeight=FontWeight.ExtraBold)},text={Column(Modifier.fillMaxWidth().heightIn(max=570.dp).verticalScroll(rememberScrollState())){
 OutlinedTextField(name,{name=it},label={Text("نام دارو")},singleLine=true,modifier=Modifier.fillMaxWidth());OutlinedTextField(dose,{dose=it},label={Text("مقدار مصرف")},singleLine=true,modifier=Modifier.fillMaxWidth())
 Text("تاریخ و ساعت شروع",color=JADE,fontWeight=FontWeight.Bold);Row{OutlinedButton({pickDate=true},Modifier.weight(1f)){Text(date,color=INK)};OutlinedButton({pickTime=true},Modifier.weight(1f)){Text(time,color=INK)}}
 Text("فاصله تکرار",color=JADE,fontWeight=FontWeight.Bold)
 OutlinedTextField(value=intervalValue,onValueChange={v->if(v.length<=4&&v.all{ch->ch.isDigit()})intervalValue=v},label={Text("عدد فاصله تکرار")},placeholder={Text("مثلاً ۸")},singleLine=true,modifier=Modifier.fillMaxWidth())
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(18.dp),verticalAlignment=Alignment.CenterVertically){
 Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.clickable{intervalUnit=0}){RadioButton(selected=intervalUnit==0,onClick={intervalUnit=0},colors=RadioButtonDefaults.colors(selectedColor=JADE));Text("ساعت",color=INK)}
 Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.clickable{intervalUnit=1}){RadioButton(selected=intervalUnit==1,onClick={intervalUnit=1},colors=RadioButtonDefaults.colors(selectedColor=JADE));Text("دقیقه",color=INK)}
 }
 Text("شرایط پایان",color=JADE,fontWeight=FontWeight.Bold);listOf("توقف دستی","پس از تعداد مصرف","در تاریخ مشخص").forEachIndexed{i,s->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(mode==i,{mode=i});Text(s,color=INK)}}
 if(mode==1)OutlinedTextField(count.toString(),{it.toIntOrNull()?.let{v->count=v.coerceIn(1,999)}},label={Text("تعداد نوبت مصرف")},singleLine=true)
 if(mode==2)OutlinedButton({pickEnd=true},Modifier.fillMaxWidth()){Text("تاریخ پایان: "+endDate,color=INK)}
 Text("آهنگ یادآور دارو",color=JADE,fontWeight=FontWeight.Bold)
 OutlinedButton(onClick={musicOpen=true},modifier=Modifier.fillMaxWidth()){Text("♫  "+toneTitle,color=INK)}
 Row(verticalAlignment=Alignment.CenterVertically){Text("بلندی صدا",Modifier.weight(1f),color=INK,fontWeight=FontWeight.Bold);Text(vol.toInt().toString()+"٪",color=JADE,fontWeight=FontWeight.Bold)}
 Slider(vol,{vol=it},valueRange=0f..100f,colors=SliderDefaults.colors(thumbColor=JADE,activeTrackColor=JADE))
 Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("افزایش تدریجی صدا",color=INK,fontWeight=FontWeight.Bold);Text("رسیدن به ولوم انتخابی طی ۱ دقیقه",fontSize=11.sp,color=MUTED)};Switch(checked=fade,onCheckedChange={fade=it},colors=SwitchDefaults.colors(checkedTrackColor=JADE))}
 Row(verticalAlignment=Alignment.CenterVertically){Text("تعویق",Modifier.weight(1f),color=INK);listOf(3,5,10,15).forEach{FilterChip(snooze==it,{snooze=it},{Text(it.toString()+" دقیقه")})}}
 if(error)Text("نام دارو و زمان شروع معتبر را وارد کن.",color=Color.Red)
 }},confirmButton={TextButton(onClick={cal.set(Calendar.SECOND,0);if(name.isBlank()||cal.timeInMillis<=System.currentTimeMillis())error=true else{end.set(Calendar.HOUR_OF_DAY,23);end.set(Calendar.MINUTE,59);val raw=intervalValue.toIntOrNull();val minutes=if(intervalUnit==0)(raw?:0)*60 else (raw?:0)
 if(raw==null||raw<1||minutes !in 1..10080){error=true}else save(MedicineItem(old?.id?:MedicineStore.id(),name.trim(),dose.trim(),cal.timeInMillis,minutes,mode,count,if(mode==2)end.timeInMillis else 0L,vol.toInt(),snooze,true,tone,toneTitle,fade))}}){Text("ذخیره",color=JADE,fontWeight=FontWeight.Bold)}},dismissButton={TextButton(close){Text("انصراف",color=MUTED)}})
}
private fun intervalLabel(minutes:Int):String = if(minutes%60==0) "${minutes/60} ساعت" else "${minutes} دقیقه"

@Composable
private fun WheelTime(h0:Int,m0:Int,close:()->Unit,done:(Int,Int)->Unit) {
 var hour by remember { mutableIntStateOf(h0) }
 var minute by remember { mutableIntStateOf(m0) }
 AlertDialog(
  onDismissRequest=close,
  title={ Text("انتخاب ساعت") },
  text={
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
    AndroidView(
     factory={ctx -> NumberPicker(ctx).apply {
      minValue=0; maxValue=23; wrapSelectorWheel=true; value=hour
      setFormatter { String.format(Locale.US,"%02d",it) }
      setOnValueChangedListener { _,_,v -> hour=v }
     }},
     modifier=Modifier.width(85.dp).height(145.dp),
     update={it.value=hour}
    )
    Text(":",fontSize=26.sp)
    AndroidView(
     factory={ctx -> NumberPicker(ctx).apply {
      minValue=0; maxValue=59; wrapSelectorWheel=true; value=minute
      setFormatter { String.format(Locale.US,"%02d",it) }
      setOnValueChangedListener { _,_,v -> minute=v }
     }},
     modifier=Modifier.width(85.dp).height(145.dp),
     update={it.value=minute}
    )
   }
  },
  confirmButton={ TextButton(onClick={done(hour,minute)}) { Text("تأیید") } },
  dismissButton={ TextButton(onClick=close) { Text("انصراف") } }
 )
}
