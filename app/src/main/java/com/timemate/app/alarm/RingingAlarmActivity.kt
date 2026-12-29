package com.timemate.app.alarm

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.content.Intent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.View
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.view.animation.LinearInterpolator
import java.util.Locale

class RingingAlarmActivity : Activity() {
    private var alarmIntent: Intent? = null
    private val gold = Color.rgb(184,148,83)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        alarmIntent = intent
        if (android.os.Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true)
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
        window.statusBarColor = Color.rgb(20,21,25); window.navigationBarColor = Color.rgb(20,21,25)
        draw()
    }
    private fun draw() {
        val root = LinearLayout(this).apply { orientation=1; gravity=Gravity.CENTER; setPadding(28,36,28,30); setBackgroundColor(Color.rgb(20,21,25)) }
        val label = alarmIntent?.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "زمان بیدار شدن است"
        val bell = TextView(this).apply { text="⏰"; textSize=76f; gravity=Gravity.CENTER }
        root.addView(bell)
        ObjectAnimator.ofPropertyValuesHolder(bell, PropertyValuesHolder.ofFloat(View.ROTATION, -10f, 10f, -10f)).apply { duration=900; repeatCount=ObjectAnimator.INFINITE; repeatMode=ObjectAnimator.REVERSE; interpolator=LinearInterpolator(); start() }
        root.addView(TextView(this).apply { text="TimeMate"; textSize=22f; setTextColor(gold); typeface=Typeface.DEFAULT_BOLD; gravity=Gravity.CENTER })
        root.addView(TextView(this).apply { text=String.format(Locale.US,"%02d:%02d",java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY),java.util.Calendar.getInstance().get(java.util.Calendar.MINUTE)); textSize=64f; setTextColor(Color.WHITE); typeface=Typeface.DEFAULT_BOLD; gravity=Gravity.CENTER; setPadding(0,35,0,10) })
        root.addView(TextView(this).apply { text=label; textSize=20f; setTextColor(Color.LTGRAY); gravity=Gravity.CENTER; setPadding(0,0,0,48) })
        root.addView(Button(this).apply {
            text="😴  تعویق " + (alarmIntent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE,5) ?: 5) + " دقیقه"; isAllCaps=false; textSize=18f
            background=GradientDrawable().apply { cornerRadius=28f; setColor(gold) }; setTextColor(Color.WHITE)
            ObjectAnimator.ofPropertyValuesHolder(this, PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.035f, 1f), PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.035f, 1f)).apply { duration=1100; repeatCount=ObjectAnimator.INFINITE; repeatMode=ObjectAnimator.RESTART; start() }
            setOnClickListener {
                AlarmScheduler.scheduleSnooze(this@RingingAlarmActivity, alarmIntent ?: Intent(), alarmIntent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE,5) ?: 5)
                stopAudio(); finish()
            }
        }, LinearLayout.LayoutParams(-1,150).apply { bottomMargin=20 })
        root.addView(Button(this).apply {
            text="توقف آلارم"; isAllCaps=false; textSize=17f
            setOnClickListener { stopAudio(); finish() }
        }, LinearLayout.LayoutParams(-1,130))
        setContentView(root)
    }
    private fun stopAudio() { startService(Intent(this, AlarmAudioService::class.java).apply { action="STOP_ALARM" }) }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); alarmIntent=intent; draw() }
}
