package com.timemate.app

import android.app.*
import android.content.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.*
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.Locale

data class AlarmItem(val id:Int, val name:String, val hour:Int, val minute:Int, val days:Set<Int>,
    val mode:String, val sound:String, val uri:String, val volume:Int, val vibrate:Boolean, val enabled:Boolean=true)

object AlarmStore {
    private const val P="timemate_alarms"
    fun all(c:Context):MutableList<AlarmItem>{
        val out= mutableListOf<AlarmItem>()
        try {
            val a=JSONArray(c.getSharedPreferences(P,0).getString("items","[]"))
            for(i in 0 until a.length()){
                val o=a.getJSONObject(i); val d=mutableSetOf<Int>(); val da=o.optJSONArray("days")?:JSONArray()
                for(j in 0 until da.length()) d.add(da.getInt(j))
                out.add(AlarmItem(o.getInt("id"),o.optString("name"),o.getInt("hour"),o.getInt("minute"),d,
                    o.optString("mode","default"),o.optString("sound"),o.optString("uri"),o.optInt("volume",80),o.optBoolean("vibrate",true),o.optBoolean("enabled",true)))
            }
        }catch(_:Exception){}
        return out
    }
    fun save(c:Context,items:List<AlarmItem>){
        val a=JSONArray()
        items.forEach { x ->
            val o=JSONObject(); o.put("id",x.id);o.put("name",x.name);o.put("hour",x.hour);o.put("minute",x.minute)
            o.put("days",JSONArray(x.days.toList()));o.put("mode",x.mode);o.put("sound",x.sound);o.put("uri",x.uri)
            o.put("volume",x.volume);o.put("vibrate",x.vibrate);o.put("enabled",x.enabled);a.put(o)
        }
        c.getSharedPreferences(P,0).edit().putString("items",a.toString()).apply()
    }
    fun get(c:Context,id:Int)=all(c).firstOrNull{it.id==id}
}
object AlarmScheduler {
    private fun pi(c:Context,id:Int)=PendingIntent.getBroadcast(c,id,Intent(c,AlarmReceiver::class.java).putExtra("id",id),
        PendingIntent.FLAG_UPDATE_CURRENT or if(Build.VERSION.SDK_INT>=23) PendingIntent.FLAG_IMMUTABLE else 0)
    fun next(a:AlarmItem,from:Long):Long{
        val c=Calendar.getInstance().apply{timeInMillis=from;set(Calendar.HOUR_OF_DAY,a.hour);set(Calendar.MINUTE,a.minute);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}
        if(a.days.isEmpty()){if(c.timeInMillis<=from)c.add(Calendar.DATE,1);return c.timeInMillis}
        for(n in 0..7){val t=c.clone() as Calendar;t.add(Calendar.DATE,n);if(a.days.contains(t.get(Calendar.DAY_OF_WEEK))&&t.timeInMillis>from)return t.timeInMillis}
        c.add(Calendar.DATE,7);return c.timeInMillis
    }
    fun set(c:Context,a:AlarmItem){
        val am=c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if(!a.enabled){am.cancel(pi(c,a.id));return}
        try{if(Build.VERSION.SDK_INT>=23)am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next(a,System.currentTimeMillis()),pi(c,a.id))
            else am.setExact(AlarmManager.RTC_WAKEUP,next(a,System.currentTimeMillis()),pi(c,a.id))}
        catch(_:SecurityException){am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next(a,System.currentTimeMillis()),pi(c,a.id))}
    }
    fun cancel(c:Context,id:Int){(c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi(c,id))}
}
class AlarmReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        val id=i.getIntExtra("id",-1);val a=AlarmStore.get(c,id)?:return
        if(a.days.isEmpty()){val all=AlarmStore.all(c);val k=all.indexOfFirst{it.id==id};if(k>=0){all[k]=a.copy(enabled=false);AlarmStore.save(c,all)}}
        else AlarmScheduler.set(c,a)
        val s=Intent(c,AlarmRingingService::class.java).putExtra("id",id)
        if(Build.VERSION.SDK_INT>=26)c.startForegroundService(s) else c.startService(s)
    }
}
class AlarmBootReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){if(i.action==Intent.ACTION_BOOT_COMPLETED||i.action=="android.intent.action.MY_PACKAGE_REPLACED")AlarmStore.all(c).filter{it.enabled}.forEach{AlarmScheduler.set(c,it)}}
}
class AlarmRingingService:Service(){
    private var mp:MediaPlayer?=null
    private val h=Handler(Looper.getMainLooper())
    private var sec=0
    private var alarm:AlarmItem?=null
    override fun onBind(i:Intent?)=null
    override fun onStartCommand(i:Intent?,f:Int,start:Int):Int{
        if(i?.action=="STOP"){stopAlarm();return START_NOT_STICKY}
        alarm=AlarmStore.get(this,i?.getIntExtra("id",-1)?:-1);val a=alarm?:return START_NOT_STICKY
        if(Build.VERSION.SDK_INT>=26)getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("tm_alarm","آلارم TimeMate",NotificationManager.IMPORTANCE_HIGH))
        val stop=PendingIntent.getService(this,990,Intent(this,AlarmRingingService::class.java).setAction("STOP"),PendingIntent.FLAG_UPDATE_CURRENT or if(Build.VERSION.SDK_INT>=23)PendingIntent.FLAG_IMMUTABLE else 0)
        val n=Notification.Builder(this,"tm_alarm").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(a.name).setContentText("زمان بیدار شدن رسیده است").setOngoing(true).addAction(Notification.Action.Builder(null,"توقف",stop).build()).build()
        if(Build.VERSION.SDK_INT>=29)startForeground(501,n,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(501,n)
        play(a);return START_STICKY
    }
    private fun play(a:AlarmItem){
        try{
            mp=MediaPlayer()
            when(a.mode){
                "phone"->mp!!.setDataSource(this,Uri.parse(a.uri))
                "app"->{val f=File(cacheDir,"tm_alarm_audio");assets.open("alarm_sounds/"+a.sound).use{input->f.outputStream().use{input.copyTo(it)}};mp!!.setDataSource(f.absolutePath)}
                else->mp!!.setDataSource(this,RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
            }
            mp!!.isLooping=true
            mp!!.setOnPreparedListener{p->p.setVolume(0f,0f);p.start();sec=0;h.post(object:Runnable{override fun run(){sec++;val v=a.volume/100f*(sec.coerceAtMost(60)/60f);try{p.setVolume(v,v)}catch(_:Exception){};if(sec<60)h.postDelayed(this,1000)}})}
            mp!!.prepareAsync()
        }catch(_:Exception){}
        if(a.vibrate){try{val v=if(Build.VERSION.SDK_INT>=31)getSystemService(VibratorManager::class.java).defaultVibrator else @Suppress("DEPRECATION") getSystemService(VIBRATOR_SERVICE) as Vibrator
            if(Build.VERSION.SDK_INT>=26)v.vibrate(VibrationEffect.createWaveform(longArrayOf(0,700,500),0)) else @Suppress("DEPRECATION") v.vibrate(longArrayOf(0,700,500),0)
        }catch(_:Exception){}}
    }
    private fun stopAlarm(){h.removeCallbacksAndMessages(null);try{mp?.stop()}catch(_:Exception){};mp?.release();mp=null
        if(Build.VERSION.SDK_INT>=24)stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true);stopSelf()}
    override fun onDestroy(){h.removeCallbacksAndMessages(null);mp?.release();super.onDestroy()}
}

private class AccessibleNumberPicker(context:Context):NumberPicker(context){
    // Draw the active center value independently so it stays 50dp while the wheel moves.
    private val selectedSizeDp = 50f
    private val wheelSizeDp = 20f
    private val selectedTypeface = Typeface.create("sans-serif",Typeface.BOLD)
    private val wheelTypeface = Typeface.create("sans-serif",Typeface.NORMAL)
    private val numberColor = Color.rgb(48,50,54)
    private val selectedPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textSize=selectedSizeDp*resources.displayMetrics.density
        typeface=selectedTypeface
        color=numberColor
        textAlign=android.graphics.Paint.Align.CENTER
    }
    // Covers only the small wheel value immediately below the selected number.
    private val lowerNumberMask = android.graphics.Paint().apply { color=Color.WHITE; style=android.graphics.Paint.Style.FILL }

    init {
        // Keep the native input text available for NumberPicker behavior/accessibility,
        // but draw its visible centered value ourselves during both idle and scrolling.
        setOnValueChangedListener { _, _, _ -> refreshAfterWheelUpdate() }
        setOnScrollListener { _, state ->
            if(state==OnScrollListener.SCROLL_STATE_IDLE) refreshAfterWheelUpdate()
        }
        post { applySelectedTextStyle() }
    }

    private fun refreshAfterWheelUpdate(){
        post {
            applySelectedTextStyle()
            invalidate()
            postDelayed({
                applySelectedTextStyle()
                invalidate()
            },80)
        }
    }

    private fun applySelectedTextStyle(){
        for(i in 0 until childCount){
            val child=getChildAt(i)
            if(child is EditText){
                child.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,selectedSizeDp)
                child.typeface=selectedTypeface
                child.setTextColor(Color.TRANSPARENT)
                child.includeFontPadding=false
                child.gravity=Gravity.CENTER
            }
        }
    }

    private fun applyWheelPaintStyle(){
        val size=wheelSizeDp*resources.displayMetrics.density
        try{
            NumberPicker::class.java.getDeclaredField("mTextSize").apply{isAccessible=true}.setFloat(this,size)
        }catch(_:Exception){}
        try{
            val paint=NumberPicker::class.java.getDeclaredField("mSelectorWheelPaint")
                .apply{isAccessible=true}.get(this) as android.graphics.Paint
            paint.textSize=size
            paint.typeface=wheelTypeface
            paint.color=numberColor
            paint.isFakeBoldText=false
        }catch(_:Exception){}
    }

    override fun onDraw(canvas:android.graphics.Canvas){
        applyWheelPaintStyle()
        super.onDraw(canvas)
    }

    override fun dispatchDraw(canvas:android.graphics.Canvas){
        applySelectedTextStyle()
        super.dispatchDraw(canvas)
        // NumberPicker updates value as each item crosses the center. Drawing this
        // value last guarantees the newly centered number is always 50dp and bold.
        val shown=String.format(Locale.US,"%02d",value)
        val metrics=selectedPaint.fontMetrics
        val baseline=height/2f-(metrics.ascent+metrics.descent)/2f
        val density=resources.displayMetrics.density
        val maskSize=30f*density
        // Place the 30dp mask immediately below the centered 50dp value,
        // covering the next small wheel number in both hour and minute pickers.
        val maskTop=height/2f+24f*density
        canvas.drawRect(width/2f-maskSize/2f,maskTop,width/2f+maskSize/2f,maskTop+maskSize,lowerNumberMask)
        // Redraw the selected value last so the mask never covers its glyph.
        canvas.drawText(shown,width/2f,baseline,selectedPaint)
    }

    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int){
        super.onSizeChanged(w,h,oldw,oldh)
        post { applySelectedTextStyle(); invalidate() }
    }
}
class AlarmActivity:Activity(){
    private val gold=Color.rgb(174,142,78);private val ink=Color.rgb(48,50,54);private val muted=Color.rgb(126,130,136)
    private lateinit var rows:LinearLayout;private lateinit var action:TextView;private val selected=mutableSetOf<Int>();private var selecting=false
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    override fun onCreate(b:Bundle?){super.onCreate(b);window.statusBarColor=Color.WHITE;window.navigationBarColor=Color.WHITE;window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0)requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),8)
        draw()}
    private fun draw(){
        val root=LinearLayout(this).apply{orientation=1;setPadding(dp(19),dp(38),dp(19),dp(8));setBackgroundColor(-1)}
        val header=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER;layoutDirection=View.LAYOUT_DIRECTION_RTL}
        header.addView(TextView(this).apply{text="بیدار باش";textSize=23f;gravity=Gravity.CENTER;setTextColor(ink);typeface=Typeface.DEFAULT_BOLD})
        val alarmMark=TextView(this).apply{text=" ⏰";textSize=24f;gravity=Gravity.CENTER;setTextColor(ink)}
        header.addView(alarmMark)
        android.animation.ObjectAnimator.ofFloat(alarmMark,"rotation",-9f,9f).apply{duration=900;repeatCount=android.animation.ValueAnimator.INFINITE;repeatMode=android.animation.ValueAnimator.REVERSE;start()}
        root.addView(header,LinearLayout.LayoutParams(-1,dp(50)))
        val scroll=ScrollView(this).apply{isFillViewport=true;clipToPadding=false};rows=LinearLayout(this).apply{orientation=1;setPadding(0,0,0,dp(8))};scroll.addView(rows);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val footer=FrameLayout(this).apply{setBackgroundColor(Color.TRANSPARENT);clipChildren=false;clipToPadding=false}
        action=TextView(this).apply{text="+";textSize=43f;gravity=Gravity.CENTER;includeFontPadding=false;setTextColor(-1);background=circle(gold);foreground=null;setOnClickListener{if(selecting)deleteSelected()else startActivity(Intent(this@AlarmActivity,AlarmEditorActivity::class.java));animate().scaleX(.9f).scaleY(.9f).setDuration(80).withEndAction{animate().scaleX(1f).scaleY(1f).setDuration(130).start()}.start()}}
        footer.addView(action,FrameLayout.LayoutParams(dp(76),dp(76),Gravity.CENTER))
        root.addView(footer,LinearLayout.LayoutParams(dp(76),dp(82)).apply{gravity=Gravity.END})
        setContentView(root);refresh()
    }
    private fun circle(c:Int)=GradientDrawable().apply{shape=GradientDrawable.OVAL;setColor(c);setStroke(dp(2),Color.rgb(235,220,184))}
    private fun refresh(){
        rows.removeAllViews();val all=AlarmStore.all(this);action.text=if(selecting)"🗑" else "+"
        if(all.isEmpty())rows.addView(TextView(this).apply{text="هیچ آلارمی ثبت نشده است.\nبرای ثبت دکمه + پایین صفحه را لمس کنید.";textSize=16f;gravity=Gravity.CENTER;setTextColor(muted);setLineSpacing(dp(7).toFloat(),1f)},LinearLayout.LayoutParams(-1,dp(300)))
        all.forEach{a->
            val row=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;layoutDirection=View.LAYOUT_DIRECTION_LTR;background=GradientDrawable().apply{cornerRadius=dp(16).toFloat();setColor(-1);setStroke(dp(1),Color.rgb(220,210,190))};setPadding(dp(10),dp(9),dp(10),dp(9))}
            if(selecting)row.addView(CheckBox(this).apply{isChecked=selected.contains(a.id);buttonTintList=android.content.res.ColorStateList.valueOf(gold);setOnCheckedChangeListener{_,v->if(v)selected.add(a.id)else selected.remove(a.id)} })
            val detail=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER_VERTICAL;layoutDirection=View.LAYOUT_DIRECTION_RTL}
            detail.addView(TextView(this).apply{text=String.format(Locale.US,"%02d:%02d",a.hour,a.minute);textSize=36f;setTextColor(ink);typeface=Typeface.DEFAULT_BOLD})
            val repeatText=if(a.days.isEmpty())"فقط یک‌بار" else {
                val dayNames=listOf(Calendar.SUNDAY to "یکشنبه",Calendar.MONDAY to "دوشنبه",Calendar.TUESDAY to "سه‌شنبه",Calendar.WEDNESDAY to "چهارشنبه",Calendar.THURSDAY to "پنجشنبه",Calendar.FRIDAY to "جمعه",Calendar.SATURDAY to "شنبه")
                "تکرار هفتگی ("+dayNames.filter{a.days.contains(it.first)}.joinToString("، "){it.second}+")"
            }
            detail.addView(TextView(this).apply{text=a.name+"  •  "+repeatText;textSize=13f;setTextColor(muted)})
            val delta=AlarmScheduler.next(a,System.currentTimeMillis())-System.currentTimeMillis();val h=delta/3600000;val m=(delta%3600000)/60000
            detail.addView(TextView(this).apply{text=if(a.enabled)"تا زنگ بعدی: "+h+" ساعت و "+m+" دقیقه" else "غیرفعال";textSize=12f;setTextColor(gold)})
            row.addView(detail,LinearLayout.LayoutParams(0,-2,1f).apply{marginEnd=dp(19)})
            row.addView(Switch(this).apply{isChecked=a.enabled;buttonTintList=android.content.res.ColorStateList.valueOf(gold);setOnCheckedChangeListener{_,v->val l=AlarmStore.all(this@AlarmActivity);val ix=l.indexOfFirst{it.id==a.id};if(ix>=0)l[ix]=l[ix].copy(enabled=v);AlarmStore.save(this@AlarmActivity,l);if(v)AlarmScheduler.set(this@AlarmActivity,a.copy(enabled=true))else AlarmScheduler.cancel(this@AlarmActivity,a.id);refresh()}})
            row.setOnLongClickListener{selecting=true;selected.clear();selected.add(a.id);refresh();true}
            row.setOnClickListener{if(selecting){if(selected.contains(a.id))selected.remove(a.id)else selected.add(a.id);refresh()}else{startActivity(Intent(this@AlarmActivity,AlarmEditorActivity::class.java).putExtra("alarm_id",a.id))}}
            rows.addView(row,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(10)})
        }
    }
    private fun deleteSelected(){if(selected.isEmpty())return;AlertDialog.Builder(this).setTitle("حذف آلارم‌ها؟").setMessage(selected.size.toString()+" آلارم انتخاب شده است.").setNegativeButton("انصراف",null).setPositiveButton("حذف"){_,_->selected.forEach{AlarmScheduler.cancel(this,it)};AlarmStore.save(this,AlarmStore.all(this).filterNot{selected.contains(it.id)});selected.clear();selecting=false;refresh()}.show()}
    override fun onBackPressed(){if(selecting){selecting=false;selected.clear();refresh()}else super.onBackPressed()}
    override fun onResume(){super.onResume();if(::rows.isInitialized)refresh()}
}

class AlarmEditorActivity:Activity(){
    private val gold=Color.rgb(174,142,78);private val ink=Color.rgb(48,50,54);private lateinit var name:EditText;private lateinit var hour:NumberPicker;private lateinit var minute:NumberPicker;private lateinit var volume:SeekBar;private lateinit var volText:TextView;private lateinit var vibrate:Switch
    private val dayButtons=linkedMapOf<Int,ToggleButton>();private var mode="default";private var sound="";private var uri="";private var player:MediaPlayer?=null;private var editingId=-1
    private val days=listOf(Calendar.SATURDAY to "شنبه",Calendar.SUNDAY to "یکشنبه",Calendar.MONDAY to "دوشنبه",Calendar.TUESDAY to "سه‌شنبه",Calendar.WEDNESDAY to "چهارشنبه",Calendar.THURSDAY to "پنجشنبه",Calendar.FRIDAY to "جمعه")
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun outline()=GradientDrawable().apply{cornerRadius=dp(13).toFloat();setColor(-1);setStroke(dp(2),Color.rgb(190,178,153))}
    private fun label(t:String)=TextView(this).apply{text=t;textSize=15f;setTextColor(ink);typeface=Typeface.DEFAULT_BOLD;setPadding(0,dp(17),0,dp(8))}
    override fun onCreate(b:Bundle?){super.onCreate(b);window.statusBarColor=-1;window.navigationBarColor=-1;window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;editingId=intent.getIntExtra("alarm_id",-1);draw();if(editingId!=-1)loadExisting()}
    private fun draw(){
        val root=LinearLayout(this).apply{orientation=1;setBackgroundColor(-1)}
        val scroll=ScrollView(this);val body=LinearLayout(this).apply{orientation=1;layoutDirection=View.LAYOUT_DIRECTION_RTL;setPadding(dp(20),dp(28),dp(20),dp(16))}
        body.addView(TextView(this).apply{text=if(editingId==-1)"تنظیم آلارم جدید" else "ویرایش آلارم";textSize=23f;gravity=Gravity.CENTER;setTextColor(ink);typeface=Typeface.DEFAULT_BOLD},LinearLayout.LayoutParams(-1,dp(48)))
        body.addView(label("نام آلارم"));name=EditText(this).apply{hint="مثلاً بیدار شدن برای ورزش";textSize=17f;isSingleLine=true;background=outline();setPadding(dp(12),0,dp(12),0)};body.addView(name,LinearLayout.LayoutParams(-1,dp(54)))
        body.addView(label("انتخاب ساعت"))
        val pick=LinearLayout(this).apply{orientation=0;layoutDirection=View.LAYOUT_DIRECTION_LTR;gravity=Gravity.CENTER;background=outline()}
        hour=AccessibleNumberPicker(this).apply{minValue=0;maxValue=23;wrapSelectorWheel=true;setFormatter{String.format(Locale.US,"%02d",it)};descendantFocusability=NumberPicker.FOCUS_BLOCK_DESCENDANTS}
        minute=AccessibleNumberPicker(this).apply{minValue=0;maxValue=59;wrapSelectorWheel=true;setFormatter{String.format(Locale.US,"%02d",it)};descendantFocusability=NumberPicker.FOCUS_BLOCK_DESCENDANTS}
        pick.addView(hour,LinearLayout.LayoutParams(0,dp(135),1f));pick.addView(TextView(this).apply{text=":";textSize=32f;gravity=Gravity.CENTER;setTextColor(gold)},LinearLayout.LayoutParams(dp(25),-1));pick.addView(minute,LinearLayout.LayoutParams(0,dp(135),1f));body.addView(pick,LinearLayout.LayoutParams(-1,dp(140)))
        body.addView(label("تکرار در روزهای هفته"))
        val dr=LinearLayout(this).apply{orientation=0;layoutDirection=View.LAYOUT_DIRECTION_RTL}
        days.forEach{(d,t)->val b=ToggleButton(this).apply{textOn=t;textOff=t;text=t;isAllCaps=false;textSize=10f;background=dayBg(false);setTextColor(ink);setOnCheckedChangeListener{v,on->v.text=t;v.background=dayBg(on);v.setTextColor(if(on)-1 else ink)}};dayButtons[d]=b;dr.addView(b,LinearLayout.LayoutParams(0,dp(48),1f).apply{marginEnd=dp(2);marginStart=dp(2)})};body.addView(dr)
        body.addView(label("صدای زنگ"));body.addView(Button(this).apply{text="انتخاب صدای زنگ  ›";isAllCaps=false;background=outline();setTextColor(ink);setOnClickListener{chooseSound()}},LinearLayout.LayoutParams(-1,dp(52)))
        
        body.addView(label("بلندی صدا  •  افزایش تدریجی طی ۶۰ ثانیه"))
        val vr=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL}
        volume=SeekBar(this).apply{max=100;progress=80;progressTintList=android.content.res.ColorStateList.valueOf(gold);thumbTintList=android.content.res.ColorStateList.valueOf(gold)}
        volText=TextView(this).apply{text="80٪";textSize=16f;setTextColor(ink)}
        volume.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,p:Int,u:Boolean){volText.text=p.toString()+"٪"};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){}})
        vr.addView(volume,LinearLayout.LayoutParams(0,dp(48),1f));vr.addView(volText);body.addView(vr)
        vibrate=Switch(this).apply{text="لرزش هنگام زنگ";isChecked=true;setTextColor(ink)};body.addView(vibrate,LinearLayout.LayoutParams(-1,dp(52)))
        scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val buttons=LinearLayout(this).apply{orientation=0;setPadding(dp(14),dp(8),dp(14),dp(12))}
        buttons.addView(Button(this).apply{text="انصراف";isAllCaps=false;setOnClickListener{stopPreview();finish()}},LinearLayout.LayoutParams(0,dp(52),1f))
        buttons.addView(Button(this).apply{text="ذخیره آلارم";isAllCaps=false;setTextColor(-1);background=GradientDrawable().apply{cornerRadius=dp(12).toFloat();setColor(gold)};setOnClickListener{saveAlarm()}},LinearLayout.LayoutParams(0,dp(52),1f))
        root.addView(buttons);setContentView(root)
    }
    private fun dayBg(on:Boolean)=GradientDrawable().apply{cornerRadius=dp(9).toFloat();setColor(if(on)gold else -1);setStroke(dp(1),gold)}
    private fun chooseSound(){AlertDialog.Builder(this).setTitle("انتخاب صدای آلارم").setItems(arrayOf("صدای پیش‌فرض گوشی","انتخاب آهنگ از گوشی","آهنگ‌های داخل TimeMate")){_,n->
        when(n){0->{mode="default";sound="";uri=""}
            1->{val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="audio/*";addCategory(Intent.CATEGORY_OPENABLE);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)};startActivityForResult(i,71)}
            2->appSounds()}
    }.setNegativeButton("بستن",null).show()}
    private fun appSounds(){val files=try{assets.list("alarm_sounds")?.filter{it.contains(".")}?: emptyList()}catch(_:Exception){emptyList()}
        if(files.isEmpty()){Toast.makeText(this,"فایل صوتی برنامه پیدا نشد.",Toast.LENGTH_LONG).show();return}
        val panel=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(8),dp(16),dp(8))}
        val dialog=AlertDialog.Builder(this).setTitle("آهنگ‌های TimeMate").setView(ScrollView(this).apply{addView(panel)}).setNegativeButton("بستن",null).create()
        files.forEach{file->
            val row=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(0,dp(5),0,dp(5))}
            row.addView(TextView(this).apply{text=file.substringBeforeLast('.');textSize=15f;setTextColor(ink);gravity=Gravity.CENTER_VERTICAL},LinearLayout.LayoutParams(0,dp(48),1f))
            row.addView(Button(this).apply{text="▶";isAllCaps=false;minWidth=dp(48);setOnClickListener{mode="app";sound=file;uri="";preview()}},LinearLayout.LayoutParams(dp(56),dp(44)))
            row.addView(Button(this).apply{text=if(mode=="app"&&sound==file)"✓ انتخاب‌شده" else "انتخاب";isAllCaps=false;setOnClickListener{stopPreview();mode="app";sound=file;uri="";dialog.dismiss();Toast.makeText(this@AlarmEditorActivity,"آهنگ انتخاب شد",Toast.LENGTH_SHORT).show()}},LinearLayout.LayoutParams(dp(100),dp(44)).apply{marginStart=dp(6)})
            panel.addView(row)
            panel.addView(View(this).apply{setBackgroundColor(Color.rgb(225,220,210))},LinearLayout.LayoutParams(-1,dp(1)))
        }
        dialog.show()}
    override fun onActivityResult(r:Int,c:Int,d:Intent?){super.onActivityResult(r,c,d);if(r==71&&c==RESULT_OK){val u=d?.data?:return;try{contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){};mode="phone";uri=u.toString();sound=""}}
    private fun preview(){stopPreview();try{player=MediaPlayer();when(mode){"phone"->player!!.setDataSource(this,Uri.parse(uri));"app"->{val f=File(cacheDir,"tm_preview");assets.open("alarm_sounds/"+sound).use{input->f.outputStream().use{input.copyTo(it)}};player!!.setDataSource(f.absolutePath)};else->player!!.setDataSource(this,RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))}
        player!!.setVolume(volume.progress/100f,volume.progress/100f);player!!.isLooping=false;player!!.setOnPreparedListener{it.start()};player!!.prepareAsync()
    }catch(_:Exception){Toast.makeText(this,"پخش این صدا ممکن نشد.",Toast.LENGTH_SHORT).show()}}
    private fun stopPreview(){try{player?.stop()}catch(_:Exception){};player?.release();player=null}
    private fun loadExisting(){val a=AlarmStore.get(this,editingId)?:return;name.setText(a.name);hour.value=a.hour;minute.value=a.minute;mode=a.mode;sound=a.sound;uri=a.uri;volume.progress=a.volume;volText.text=a.volume.toString()+"٪";vibrate.isChecked=a.vibrate;dayButtons.forEach{(d,b)->b.isChecked=a.days.contains(d);b.text=days.first{it.first==d}.second;b.background=dayBg(b.isChecked);b.setTextColor(if(b.isChecked)-1 else ink)}}
    private fun saveAlarm(){val n=name.text.toString().trim();if(n.isEmpty()){name.error="نام آلارم را وارد کنید";return}
        val ds=dayButtons.filterValues{it.isChecked}.keys.toSet();val h=hour.value;val m=minute.value
        val snd=if(mode=="app")sound.substringBeforeLast('.') else if(mode=="phone")"آهنگ گوشی" else "پیش‌فرض گوشی"
        val all=AlarmStore.all(this);val id=if(editingId!=-1)editingId else (all.maxOfOrNull{it.id}?:0)+1;val a=AlarmItem(id,n,h,m,ds,mode,sound,uri,volume.progress,vibrate.isChecked)
        if(editingId!=-1){AlarmScheduler.cancel(this,id);val ix=all.indexOfFirst{it.id==id};if(ix>=0)all[ix]=a else all.add(a)}else all.add(a)
        AlarmStore.save(this,all);AlarmScheduler.set(this,a);stopPreview();finish()}
    override fun onBackPressed(){stopPreview();super.onBackPressed()}
    override fun onDestroy(){stopPreview();super.onDestroy()}
}
