package com.timemate.app.ui.screens

import android.widget.NumberPicker
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.timemate.app.reminder.ReminderItem
import com.timemate.app.reminder.ReminderStore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val RBg=Color(0xFFF8F6FC)
private val RInk=Color(0xFF28223A)
private val RPurple=Color(0xFF7762B8)
private val RLilac=Color(0xFFEAE4FA)
private val RMint=Color(0xFF55BFAE)
private val RMuted=Color(0xFF827D91)

@Composable
fun ReminderScreen(onBack:()->Unit) {
    val context= LocalContext.current
    var reminders by remember { mutableStateOf(ReminderStore.all(context)) }
    var editor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ReminderItem?>(null) }
    fun reload(){ reminders=ReminderStore.all(context) }
    val transition= rememberInfiniteTransition(label="reminderEmoji")
    val tilt by transition.animateFloat(-8f,8f,infiniteRepeatable(tween(850),RepeatMode.Reverse),label="reminderTilt")
    Scaffold(containerColor=RBg,floatingActionButton={
        FloatingActionButton(onClick={editing=null;editor=true},containerColor=RPurple,contentColor=Color.White,
            shape=CircleShape,modifier=Modifier.size(66.dp)){Icon(Icons.Rounded.Add,null,modifier=Modifier.size(34.dp))}
    }) { padding ->
        Column(Modifier.fillMaxSize().background(RBg).padding(padding).padding(horizontal=21.dp)) {
            Spacer(Modifier.height(34.dp))
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("🔔",fontSize=30.sp,modifier=Modifier.rotate(tilt))
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text("یادآور",fontSize=25.sp,fontWeight=FontWeight.ExtraBold,color=RInk)
                    Text("قرارها و کارهای مهمت را فراموش نکن",fontSize=12.sp,color=RMuted)
                }
                IconButton(onClick=onBack){Icon(Icons.Rounded.ArrowBack,null,tint=RInk)}
            }
            Spacer(Modifier.height(22.dp))
            if(reminders.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(bottom=76.dp),contentAlignment=Alignment.Center) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.size(118.dp).background(RLilac,CircleShape).border(1.5.dp,RPurple,CircleShape),contentAlignment=Alignment.Center) {
                            Text("🔔",fontSize=49.sp)
                        }
                        Spacer(Modifier.height(22.dp))
                        Text("یادآور ثبت نشده است",fontSize=20.sp,fontWeight=FontWeight.Bold,color=RInk)
                        Spacer(Modifier.height(7.dp))
                        Text("برای ساخت اولین یادآور، دکمه + را لمس کن",fontSize=13.sp,color=RMuted,textAlign=TextAlign.Center)
                    }
                }
            } else {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("یادآورهای من",fontSize=18.sp,fontWeight=FontWeight.Bold,color=RInk)
                    Spacer(Modifier.weight(1f))
                    Text("${reminders.size} مورد",fontSize=13.sp,fontWeight=FontWeight.Bold,color=RPurple)
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=100.dp)) {
                    items(reminders.sortedBy{if(it.enabled) ReminderStore.next(it) else Long.MAX_VALUE},key={it.id}) { item ->
                        Column(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().background(Color.White,RoundedCornerShape(20.dp))
                                .border(1.dp,RLilac,RoundedCornerShape(20.dp)).padding(14.dp),
                                verticalAlignment=Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.title,fontSize=17.sp,fontWeight=FontWeight.Bold,color=RInk)
                                    if(item.note.isNotBlank()) {
                                        Spacer(Modifier.height(5.dp))
                                        Text(item.note,fontSize=16.sp,lineHeight=24.sp,fontWeight=FontWeight.Medium,color=RInk)
                                    }
                                    Spacer(Modifier.height(7.dp))
                                    Text(formatJalaliDate(if(item.enabled) ReminderStore.next(item) else item.at)+"  •  "+SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date(if(item.enabled) ReminderStore.next(item) else item.at)),
                                        fontSize=16.sp,lineHeight=22.sp,color=RPurple,fontWeight=FontWeight.Bold)
                                    Text(when(item.repeat){1->"تکرار روزانه";2->"تکرار هفتگی";else->"فقط یک‌بار"} ,
                                        fontSize=12.sp,color=RMuted)
                                }
                                Switch(checked=item.enabled,onCheckedChange={ReminderStore.put(context,item.copy(enabled=it));reload()},
                                    colors=SwitchDefaults.colors(checkedThumbColor=Color.White,checkedTrackColor=RMint))
                            }
                            Row(
                                modifier=Modifier.align(Alignment.CenterHorizontally)
                                    .padding(horizontal=10.dp)
                                    .background(RLilac, RoundedCornerShape(bottomStart=15.dp,bottomEnd=15.dp))
                                    .border(1.dp, Color(0xFFD8CDED), RoundedCornerShape(bottomStart=15.dp,bottomEnd=15.dp))
                                    .padding(horizontal=8.dp, vertical=5.dp),
                                horizontalArrangement=Arrangement.spacedBy(8.dp),
                                verticalAlignment=Alignment.CenterVertically
                            ) {
                                Text("✎  ویرایش",fontSize=14.sp,color=RPurple,fontWeight=FontWeight.Bold,
                                    modifier=Modifier.background(Color.White,RoundedCornerShape(10.dp))
                                        .clickable{editing=item;editor=true}.padding(horizontal=15.dp,vertical=8.dp))
                                Text("🗑  حذف",fontSize=14.sp,color=Color(0xFFBE555E),fontWeight=FontWeight.Bold,
                                    modifier=Modifier.background(Color.White,RoundedCornerShape(10.dp))
                                        .clickable{ReminderStore.delete(context,item.id);reload()}.padding(horizontal=15.dp,vertical=8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
    if(editor) ReminderEditor(existing=editing,onDismiss={editor=false},onSave={item->ReminderStore.put(context,item);reload();editor=false})
}

@Composable
private fun ReminderEditor(existing:ReminderItem?,onDismiss:()->Unit,onSave:(ReminderItem)->Unit) {
    val context= LocalContext.current
    var title by remember(existing?.id){mutableStateOf(existing?.title ?: "")}
    var note by remember(existing?.id){mutableStateOf(existing?.note ?: "")}
    var repeat by remember(existing?.id){mutableIntStateOf(existing?.repeat ?: 0)}
    var volume by remember(existing?.id){mutableFloatStateOf((existing?.volume ?: 70).toFloat())}
    var snooze by remember(existing?.id){mutableIntStateOf(existing?.snooze ?: 10)}
    val cal= remember(existing?.id){Calendar.getInstance().apply{timeInMillis=existing?.at ?: (System.currentTimeMillis()+600_000L)}}
    var dateLabel by remember { mutableStateOf(formatJalaliDate(cal.timeInMillis)) }
    var timeLabel by remember { mutableStateOf(String.format(Locale.US,"%02d:%02d",cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE))) }
    var error by remember{mutableStateOf(false)}
    var showJalaliPicker by remember { mutableStateOf(false) }
    var showScrollTimePicker by remember { mutableStateOf(false) }
    if(showScrollTimePicker) SimpleScrollTimePickerDialog(
        initialHour=cal.get(Calendar.HOUR_OF_DAY), initialMinute=cal.get(Calendar.MINUTE),
        onDismiss={showScrollTimePicker=false},
        onConfirm={h,m->cal.set(Calendar.HOUR_OF_DAY,h);cal.set(Calendar.MINUTE,m);timeLabel=String.format(Locale.US,"%02d:%02d",h,m);showScrollTimePicker=false}
    )
    if(showJalaliPicker) JalaliDatePickerDialog(
        initialMillis=cal.timeInMillis,
        onDismiss={showJalaliPicker=false},
        onDateSelected={millis->
            cal.timeInMillis=millis
            dateLabel=formatJalaliDate(millis)
            showJalaliPicker=false
        }
    )
    AlertDialog(onDismissRequest=onDismiss,containerColor=Color(0xFFFBFAFF),
        title={Text(if(existing==null)"یادآور جدید" else "ویرایش یادآور",fontWeight=FontWeight.ExtraBold,color=RInk)},
        text={
            Column(Modifier.fillMaxWidth().heightIn(max=560.dp)) {
                OutlinedTextField(title,{title=it},label={Text("عنوان یادآور")},singleLine=true,modifier=Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(note,{note=it},label={Text("توضیحات (اختیاری)")},modifier=Modifier.fillMaxWidth(),minLines=2)
                Spacer(Modifier.height(12.dp))
                Text("زمان یادآوری",fontWeight=FontWeight.Bold,color=RPurple)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick={showJalaliPicker=true},modifier=Modifier.weight(1f)) {Text(dateLabel,fontSize=15.sp,fontWeight=FontWeight.Bold)}
                    OutlinedButton(onClick={showScrollTimePicker=true},modifier=Modifier.weight(1f)){Text(timeLabel,fontSize=17.sp,fontWeight=FontWeight.Bold)}
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth().background(RLilac,RoundedCornerShape(13.dp)).padding(horizontal=12.dp,vertical=10.dp),
                    horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    Text("تاریخ و زمان انتخاب‌شده",fontSize=13.sp,color=RInk,fontWeight=FontWeight.SemiBold)
                    Text("$dateLabel  •  $timeLabel",fontSize=17.sp,color=RPurple,fontWeight=FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(12.dp))
                Text("تکرار",fontWeight=FontWeight.Bold,color=RPurple)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    listOf("یک‌بار","روزانه","هفتگی").forEachIndexed{i,s->
                        Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically) {
                            RadioButton(selected=repeat==i,onClick={repeat=i},colors=RadioButtonDefaults.colors(selectedColor=RPurple))
                            Text(s,fontSize=12.sp,color=RInk)
                        }
                    }
                }
                Text("شدت صدای بوق: ${volume.toInt()}٪",fontWeight=FontWeight.Bold,color=RInk)
                Slider(value=volume,onValueChange={volume=it},valueRange=0f..100f,steps=19,colors=SliderDefaults.colors(thumbColor=RPurple,activeTrackColor=RPurple))
                Text("تعویق",fontWeight=FontWeight.Bold,color=RInk)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    listOf(5,10,15).forEach { n->
                        FilterChip(selected=snooze==n,onClick={snooze=n},label={Text("$n دقیقه")},
                            colors=FilterChipDefaults.filterChipColors(selectedContainerColor=RLilac,selectedLabelColor=RPurple))
                    }
                }
                if(error) Text("عنوان را وارد کن و زمان را در آینده انتخاب کن.",color=Color(0xFFCE555B),fontSize=12.sp)
            }
        },
        confirmButton={TextButton(onClick={
            cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0)
            if(title.isBlank() || (repeat==0 && cal.timeInMillis<=System.currentTimeMillis())) error=true
            else onSave(ReminderItem(existing?.id ?: ReminderStore.id(),title.trim(),note.trim(),cal.timeInMillis,repeat,true,volume.toInt(),snooze))
        }){Text("ثبت یادآور",fontWeight=FontWeight.Bold,color=RPurple)}},
        dismissButton={TextButton(onClick=onDismiss){Text("انصراف",color=RMuted)}})
}


@Composable
private fun SimpleScrollTimePickerDialog(
    initialHour:Int,
    initialMinute:Int,
    onDismiss:()->Unit,
    onConfirm:(Int,Int)->Unit
) {
    var hour by remember { mutableIntStateOf(initialHour) }
    var minute by remember { mutableIntStateOf(initialMinute) }
    AlertDialog(
        onDismissRequest=onDismiss,
        containerColor=Color(0xFFFBFAFF),
        title={Text("انتخاب زمان",fontWeight=FontWeight.ExtraBold,color=RInk)},
        text={
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                AndroidView(factory={ctx->NumberPicker(ctx).apply {
                    minValue=0;maxValue=23;wrapSelectorWheel=true;setFormatter{String.format(Locale.US,"%02d",it)}
                    value=hour
                    setOnValueChangedListener{_,_,new->hour=new}
                }},modifier=Modifier.width(90.dp).height(150.dp),update={it.value=hour})
                Text(":",fontSize=28.sp,fontWeight=FontWeight.Bold,color=RPurple)
                AndroidView(factory={ctx->NumberPicker(ctx).apply {
                    minValue=0;maxValue=59;wrapSelectorWheel=true;setFormatter{String.format(Locale.US,"%02d",it)}
                    value=minute
                    setOnValueChangedListener{_,_,new->minute=new}
                }},modifier=Modifier.width(90.dp).height(150.dp),update={it.value=minute})
            }
        },
        confirmButton={TextButton(onClick={onConfirm(hour,minute)}){Text("تأیید",fontWeight=FontWeight.Bold,color=RPurple)}},
        dismissButton={TextButton(onClick=onDismiss){Text("انصراف",color=RMuted)}}
    )
}
