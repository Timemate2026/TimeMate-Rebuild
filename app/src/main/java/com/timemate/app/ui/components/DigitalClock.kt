package com.timemate.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.time.LocalTime

private val WatchGold = Color(0xFFD8B56A)
private val WatchBrightGold = Color(0xFFFFE6A6)
private val WatchBlack = Color(0xFF090A0D)
private val WatchMonths = listOf("فروردین","اردیبهشت","خرداد","تیر","مرداد","شهریور","مهر","آبان","آذر","دی","بهمن","اسفند")
private val WatchWeekdays = listOf("ش","ی","د","س","چ","پ","ج")
private data class WatchJDate(val year:Int,val month:Int,val day:Int)

private fun watchLeap(y:Int)=y%4==0&&(y%100!=0||y%400==0)
private fun watchToJalali(gy0:Int,gm0:Int,gd:Int):WatchJDate {
    val gdm=intArrayOf(0,31,if(watchLeap(gy0))60 else 59,if(watchLeap(gy0))91 else 90,if(watchLeap(gy0))121 else 120,if(watchLeap(gy0))152 else 151,if(watchLeap(gy0))182 else 181,if(watchLeap(gy0))213 else 212,if(watchLeap(gy0))244 else 243,if(watchLeap(gy0))274 else 273,if(watchLeap(gy0))305 else 304,if(watchLeap(gy0))335 else 334)
    val gy=gy0-1600; val gm=gm0-1; val gd0=gd-1
    var g=365*gy+(gy+3)/4-(gy+99)/100+(gy+399)/400+gdm[gm]+gd0
    var j=g-79; val n=j/12053; j%=12053
    var jy=979+33*n+4*(j/1461); j%=1461
    if(j>=366){jy+=(j-1)/365;j=(j-1)%365}
    val jm:Int; val jd:Int
    if(j<186){jm=1+j/31;jd=1+j%31}else{jm=7+(j-186)/30;jd=1+(j-186)%30}
    return WatchJDate(jy,jm,jd)
}
private fun watchToGregorian(y0:Int,m:Int,d:Int):LocalDate {
    var y=y0-979
    var j=365*y+(y/33)*8+((y%33+3)/4)
    j+=if(m<=6)(m-1)*31 else 186+(m-7)*30
    j+=d-1
    var g=j+79
    var gy=1600+400*(g/146097);g%=146097
    var leap=true
    if(g>=36525){g--;gy+=100*(g/36524);g%=36524;if(g>=365)g++ else leap=false}
    gy+=4*(g/1461);g%=1461
    if(g>=366){leap=false;g--;gy+=g/365;g%=365}
    val md=intArrayOf(31,if(leap)29 else 28,31,30,31,30,31,31,30,31,30,31)
    var gm=0
    while(gm<12&&g>=md[gm]){g-=md[gm];gm++}
    return LocalDate.of(gy,gm+1,g+1)
}
private fun watchMonthLength(y:Int,m:Int)=when(m){in 1..6->31;in 7..11->30;else->ChronoUnit.DAYS.between(watchToGregorian(y,12,1),watchToGregorian(y+1,1,1)).toInt()}
private fun watchAscii(s:String)=s.map{if(it in '۰'..'۹')('0'.code+it.code-'۰'.code).toChar() else it}.joinToString("")

@Composable
fun DigitalClock(modifier:Modifier=Modifier) {
    var now by remember{mutableStateOf(LocalTime.now())}
    var millis by remember{mutableLongStateOf(System.currentTimeMillis())}
    var calendarOpen by remember{mutableStateOf(false)}
    LaunchedEffect(Unit){while(true){now=LocalTime.now();millis=System.currentTimeMillis();delay(1000)}}
    val cal=Calendar.getInstance().apply{timeInMillis=millis}
    val today=watchToJalali(cal.get(Calendar.YEAR),cal.get(Calendar.MONTH)+1,cal.get(Calendar.DAY_OF_MONTH))
    Box(modifier.size(194.dp).shadow(9.dp,CircleShape).clip(CircleShape)
        .background(Brush.radialGradient(listOf(Color(0xFF292A2E),WatchBlack,Color(0xFF020203))))
        .border(2.dp,WatchGold,CircleShape)){
        Canvas(Modifier.fillMaxSize().padding(10.dp)){
            val c=Offset(size.width/2f,size.height/2f);val r=size.minDimension/2f
            for(i in 0 until 60){
                val a=Math.toRadians(i*6.0-90.0);val major=i%5==0
                val inner=r*if(major)0.83f else 0.90f;val outer=r*0.96f
                drawLine(if(major)WatchBrightGold else WatchGold.copy(alpha=.72f),
                    Offset(c.x+kotlin.math.cos(a).toFloat()*inner,c.y+kotlin.math.sin(a).toFloat()*inner),
                    Offset(c.x+kotlin.math.cos(a).toFloat()*outer,c.y+kotlin.math.sin(a).toFloat()*outer),
                    if(major)2.4.dp.toPx() else 1.dp.toPx(),StrokeCap.Round)
            }
            // Paint the aperture before the hands, like a real wristwatch date window.
            val aperture = androidx.compose.ui.geometry.Size(32.dp.toPx(), 21.dp.toPx())
            val apertureTop = Offset(c.x - aperture.width / 2f, c.y + 27.dp.toPx() - aperture.height / 2f)
            drawRoundRect(Color(0xFFFDFDFB), topLeft = apertureTop, size = aperture,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()))
            drawRoundRect(WatchGold, topLeft = apertureTop, size = aperture,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
            val ha=Math.toRadians(((now.hour%12)*30.0+now.minute*.5)-90.0)
            val ma=Math.toRadians((now.minute*6.0+now.second*.1)-90.0)
            val sa=Math.toRadians(now.second*6.0-90.0)
            fun tip(a:Double,l:Float)=Offset(c.x+kotlin.math.cos(a).toFloat()*r*l,c.y+kotlin.math.sin(a).toFloat()*r*l)
            drawLine(WatchGold,c,tip(ha,.43f),5.dp.toPx(),StrokeCap.Round)
            drawLine(WatchBrightGold,c,tip(ma,.66f),3.dp.toPx(),StrokeCap.Round)
            drawLine(Color(0xFFB63D36),c,tip(sa,.77f),1.25.dp.toPx(),StrokeCap.Round)
            drawCircle(WatchBrightGold,5.dp.toPx(),c);drawCircle(WatchBlack,2.dp.toPx(),c)
        }
        Box(Modifier.align(Alignment.Center).offset(y=27.dp).size(width=32.dp,height=21.dp)
            .clickable{calendarOpen=true},contentAlignment=Alignment.Center){
            Text(watchAscii(today.day.toString()),color=Color(0xFF111111),fontSize=15.sp,fontWeight=FontWeight.Bold)
        }
    }
    if(calendarOpen) WatchCalendarDialog(today){calendarOpen=false}
}

@Composable
private fun WatchCalendarDialog(today:WatchJDate,onDismiss:()->Unit){
    var shownYear by remember(today.year,today.month) { mutableIntStateOf(today.year) }
    var shownMonth by remember(today.year,today.month) { mutableIntStateOf(today.month) }
    val first=watchToGregorian(shownYear,shownMonth,1)
    // java.time uses Monday=1 ... Sunday=7; Persian calendar starts on Saturday.
    val offset=(first.dayOfWeek.value+1)%7
    val count=watchMonthLength(shownYear,shownMonth)

    fun moveMonth(delta:Int) {
        val absolute=shownYear*12+(shownMonth-1)+delta
        shownYear=Math.floorDiv(absolute,12)
        shownMonth=Math.floorMod(absolute,12)+1
    }

    Dialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false)){
        Surface(Modifier.fillMaxWidth(.88f),shape=RoundedCornerShape(22.dp),color=Color(0xFFFCFBF7),
            shadowElevation=18.dp,border=androidx.compose.foundation.BorderStroke(1.dp,WatchGold)){
            Column(Modifier.padding(horizontal=16.dp,vertical=18.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Text("تقویم شمسی",color=WatchGold,fontSize=13.sp,fontWeight=FontWeight.Bold)
                Row(Modifier.fillMaxWidth().padding(top=7.dp,bottom=15.dp),
                    horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                    Text("›",modifier=Modifier.clickable{moveMonth(-1)}.padding(horizontal=14.dp,vertical=4.dp),
                        color=WatchGold,fontSize=30.sp,fontWeight=FontWeight.Bold)
                    Text(WatchMonths[shownMonth-1]+" "+watchAscii(shownYear.toString()),
                        color=Color(0xFF171717),fontSize=21.sp,fontWeight=FontWeight.Bold)
                    Text("‹",modifier=Modifier.clickable{moveMonth(1)}.padding(horizontal=14.dp,vertical=4.dp),
                        color=WatchGold,fontSize=30.sp,fontWeight=FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)){
                    WatchWeekdays.forEach{d->Box(Modifier.weight(1f).padding(bottom=7.dp),contentAlignment=Alignment.Center){
                        Text(d,color=WatchGold,fontSize=13.sp,fontWeight=FontWeight.Bold)
                    }}
                }
                val total=((offset+count+6)/7)*7
                repeat(total/7){week->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)){
                        repeat(7){col->
                            val day=week*7+col-offset+1
                            val isToday=shownYear==today.year&&shownMonth==today.month&&day==today.day
                            Box(Modifier.weight(1f).padding(vertical=3.dp).aspectRatio(1f)
                                .then(if(isToday)Modifier.background(WatchGold,CircleShape) else Modifier),
                                contentAlignment=Alignment.Center){
                                if(day in 1..count) Text(watchAscii(day.toString()),
                                    color=if(isToday)Color.White else Color(0xFF292929),
                                    fontSize=14.sp,fontWeight=if(isToday)FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
                Text("امروز",color=WatchGold,fontSize=13.sp,fontWeight=FontWeight.Bold,
                    modifier=Modifier.padding(top=10.dp).clickable {
                        shownYear=today.year
                        shownMonth=today.month
                    }.padding(horizontal=18.dp, vertical=6.dp))
            }
        }
    }
}
