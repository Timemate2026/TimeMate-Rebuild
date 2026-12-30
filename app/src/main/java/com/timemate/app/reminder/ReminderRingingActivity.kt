package com.timemate.app.reminder

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class ReminderRingingActivity:Activity() {
    private val purple=Color.rgb(164,145,226)
    private val mint=Color.rgb(91,211,190)
    private val handler=Handler(Looper.getMainLooper())
    private var tone:ToneGenerator?=null
    private var beep:Runnable?=null
    private var item:ReminderItem?=null
    private val dismissReceiver=object:BroadcastReceiver(){
        override fun onReceive(context:Context,intent:android.content.Intent){
            if(intent.action=="com.timemate.reminder.DISMISS_ACTIVE_ALERT") finishAlert()
        }
    }
    private var dismissReceiverRegistered=false
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        if(intent.action=="com.timemate.reminder.DISMISS_FROM_NOTIFICATION"){finish();return}
        if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true)}
        else { @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON) }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION") window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        val id=intent.getStringExtra("reminder_id") ?: ""
        item=ReminderStore.all(this).firstOrNull{it.id==id}
        val r=item ?: run{finish();return}
        val root=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setPadding(dp(25),dp(45),dp(25),dp(30))
            background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(38,28,65),Color.rgb(18,25,48),Color.rgb(11,31,42)))
        }
        val emoji=TextView(this).apply{text="🔔";textSize=48f;gravity=Gravity.CENTER}
        root.addView(emoji,LinearLayout.LayoutParams(-1,dp(72)))
        root.addView(TextView(this).apply{text="یادآور";textSize=17f;setTextColor(mint);gravity=Gravity.CENTER},LinearLayout.LayoutParams(-1,dp(36)))
        root.addView(TextView(this).apply{text=r.title;textSize=27f;typeface=Typeface.DEFAULT_BOLD;setTextColor(Color.WHITE);gravity=Gravity.CENTER;setPadding(0,dp(12),0,dp(8))})
        if(r.note.isNotBlank()) root.addView(TextView(this).apply{text=r.note;textSize=15f;setTextColor(purple);gravity=Gravity.CENTER})
        root.addView(TextView(this).apply{text=SimpleDateFormat("HH:mm",Locale.US).format(Date(r.at));textSize=49f;typeface=Typeface.create("sans-serif-light",Typeface.NORMAL);setTextColor(Color.WHITE);gravity=Gravity.CENTER;setPadding(0,dp(18),0,dp(22))})
        val snooze=TextView(this).apply{
            text="😴\nتعویق  •  ${r.snooze} دقیقه";textSize=19f;typeface=Typeface.DEFAULT_BOLD;gravity=Gravity.CENTER;setTextColor(Color.WHITE)
            background=GradientDrawable().apply{setColor(Color.rgb(48,43,76));cornerRadius=dp(24).toFloat();setStroke(dp(1),purple)}
            setPadding(dp(12),dp(12),dp(12),dp(12));isClickable=true
            setOnClickListener{ReminderStore.snooze(this@ReminderRingingActivity,r);finishAlert()}
        }
        root.addView(snooze,LinearLayout.LayoutParams(-1,dp(104)).apply{topMargin=dp(18);bottomMargin=dp(26)})
        root.addView(SlideStopView(this).apply{onStop={finishAlert()}},LinearLayout.LayoutParams(-1,dp(76)))
        root.addView(TextView(this).apply{text="برای خاموش‌کردن یادآور، دستگیره را از چپ به راست بکشید";textSize=11f;setTextColor(Color.LTGRAY);gravity=Gravity.CENTER;setPadding(0,dp(10),0,0)})
        setContentView(root)
        startBeeps(r.volume)
    }
    override fun onStart(){
        super.onStart()
        if(!dismissReceiverRegistered){
            val filter=IntentFilter("com.timemate.reminder.DISMISS_ACTIVE_ALERT")
            if(Build.VERSION.SDK_INT>=33) registerReceiver(dismissReceiver,filter,Context.RECEIVER_NOT_EXPORTED)
            else {
                @Suppress("DEPRECATION")
                registerReceiver(dismissReceiver,filter)
            }
            dismissReceiverRegistered=true
        }
    }
    override fun onStop(){
        if(dismissReceiverRegistered){
            runCatching { unregisterReceiver(dismissReceiver) }
            dismissReceiverRegistered=false
        }
        super.onStop()
    }
    override fun onNewIntent(intent:android.content.Intent){
        super.onNewIntent(intent)
        setIntent(intent)
        if(intent.action=="com.timemate.reminder.DISMISS_FROM_NOTIFICATION") finishAlert()
    }
    private fun startBeeps(volume:Int){
        runCatching{tone=ToneGenerator(AudioManager.STREAM_ALARM,volume.coerceIn(0,100))}
        val task=object:Runnable{override fun run(){
            if(volume>0){tone?.startTone(ToneGenerator.TONE_PROP_BEEP,180)
                handler.postDelayed({tone?.startTone(ToneGenerator.TONE_PROP_BEEP,180)},330)
                handler.postDelayed({tone?.startTone(ToneGenerator.TONE_PROP_BEEP,180)},660)}
            handler.postDelayed(this,30_000)
        }}
        beep=task;task.run()
        runCatching{val v=getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if(Build.VERSION.SDK_INT>=26)v.vibrate(VibrationEffect.createWaveform(longArrayOf(0,250,350,250),0))
            else @Suppress("DEPRECATION") v.vibrate(longArrayOf(0,250,350,250),0)}
    }
    private fun finishAlert(){
        item?.let{getSystemService(android.app.NotificationManager::class.java).cancel(it.id.hashCode())}
        finish()
    }
    override fun onDestroy(){beep?.let{handler.removeCallbacks(it)};tone?.release();runCatching{(getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).cancel()};super.onDestroy()}
    private fun dp(v:Int)=(v*resources.displayMetrics.density+.5f).toInt()

    private inner class SlideStopView(c:Context):View(c){
        private val track=Paint(3);private val handle=Paint(3);private val label=Paint(3).apply{color=Color.WHITE;textSize=dp(13).toFloat();textAlign=Paint.Align.CENTER;typeface=Typeface.DEFAULT_BOLD}
        private var x=0f;private var dragging=false;var onStop:(()->Unit)?=null
        override fun onDraw(canvas:Canvas){
            val cy=height/2f;val radius=height/2f-dp(5);val minX=radius+dp(3);val maxX=width-radius-dp(3);if(x==0f)x=minX
            track.color=Color.rgb(53,47,78);canvas.drawRoundRect(0f,dp(4).toFloat(),width.toFloat(),height-dp(4).toFloat(),height/2f,height/2f,track)
            track.color=Color.rgb(126,108,181);track.style=Paint.Style.STROKE;track.strokeWidth=dp(1).toFloat();canvas.drawRoundRect(1f,dp(4).toFloat(),width-1f,height-dp(4).toFloat(),height/2f,height/2f,track);track.style=Paint.Style.FILL
            canvas.drawText("برای قطع یادآور به راست بکشید",width/2f+dp(8),cy+dp(5).toFloat(),label)
            handle.color=mint;canvas.drawCircle(x,cy,radius,handle);handle.color=Color.rgb(28,66,68);canvas.drawText("➜",x,cy+dp(8).toFloat(),label.apply{color=Color.rgb(20,45,48)})
            label.color=Color.WHITE
        }
        override fun onTouchEvent(e:MotionEvent):Boolean{
            val radius=height/2f-dp(5);val minX=radius+dp(3);val maxX=width-radius-dp(3);if(x==0f)x=minX
            when(e.action){
                MotionEvent.ACTION_DOWN->{if(kotlin.math.abs(e.x-x)<radius+dp(12)){dragging=true;parent?.requestDisallowInterceptTouchEvent(true);return true};return false}
                MotionEvent.ACTION_MOVE->if(dragging){x=e.x.coerceIn(minX,maxX);invalidate();return true}
                MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->if(dragging){dragging=false;if(x>=maxX-(maxX-minX)*.15f)onStop?.invoke() else{x=minX;invalidate()};return true}
            };return true
        }
    }
}
