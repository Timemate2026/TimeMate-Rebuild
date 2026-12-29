package com.timemate.app.alarm

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RingingAlarmActivity : Activity() {
    private var alarmIntent: Intent? = null
    private val gold = Color.rgb(205, 169, 102)
    private val goldLight = Color.rgb(235, 211, 160)
    private val backgroundTop = Color.rgb(31, 32, 38)
    private val backgroundBottom = Color.rgb(10, 11, 15)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        alarmIntent = intent
        configureLockScreen()
        draw()
    }

    private fun configureLockScreen() {
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = backgroundTop
        window.navigationBarColor = backgroundBottom
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }

    private fun draw() {
        val label = alarmIntent?.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "زمان بیدار شدن است"
        val snooze = alarmIntent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE, 5) ?: 5

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackground(
                GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(backgroundTop, Color.rgb(20, 21, 27), backgroundBottom)
                )
            )
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(27), dp(24), dp(27), dp(24))
        }

        val brand = TextView(this).apply {
            text = "T I M E M A T E"
            textSize = 13f
            letterSpacing = .24f
            setTextColor(gold)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        root.addView(brand, LinearLayout.LayoutParams(-1, dp(28)))

        val eyebrow = TextView(this).apply {
            text = "WAKE UP  •  TIME TO SHINE"
            textSize = 10f
            letterSpacing = .18f
            setTextColor(Color.rgb(151, 151, 158))
            gravity = Gravity.CENTER
        }
        root.addView(eyebrow, LinearLayout.LayoutParams(-1, dp(24)))

        val emblem = TextView(this).apply {
            text = "◷"
            textSize = 54f
            gravity = Gravity.CENTER
            setTextColor(goldLight)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(42, 40, 35))
                setStroke(dp(1), gold)
            }
        }
        val emblemParams = LinearLayout.LayoutParams(dp(104), dp(104)).apply {
            gravity = Gravity.CENTER
            topMargin = dp(15)
            bottomMargin = dp(12)
        }
        root.addView(emblem, emblemParams)

        val time = TextView(this).apply {
            val now = java.util.Calendar.getInstance()
            text = String.format(Locale.US, "%02d:%02d", now.get(java.util.Calendar.HOUR_OF_DAY), now.get(java.util.Calendar.MINUTE))
            textSize = 66f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            letterSpacing = .025f
            gravity = Gravity.CENTER
        }
        root.addView(time, LinearLayout.LayoutParams(-1, dp(88)))

        val date = TextView(this).apply {
            text = SimpleDateFormat("EEEE، d MMMM", Locale("fa", "IR")).format(Date())
            textSize = 13f
            setTextColor(Color.rgb(170, 170, 177))
            gravity = Gravity.CENTER
        }
        root.addView(date, LinearLayout.LayoutParams(-1, dp(27)))

        val alarmName = TextView(this).apply {
            text = label
            textSize = 18f
            setTextColor(goldLight)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(8), dp(9), dp(8), dp(15))
        }
        root.addView(alarmName, LinearLayout.LayoutParams(-1, -2))

        val divider = View(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(2).toFloat()
                setColor(Color.rgb(92, 76, 49))
            }
        }
        root.addView(divider, LinearLayout.LayoutParams(dp(76), dp(2)).apply {
            gravity = Gravity.CENTER
            bottomMargin = dp(20)
        })

        val snoozeButton = Button(this).apply {
            text = "😴   چرت زدن  •  $snooze دقیقه"
            textSize = 16f
            isAllCaps = false
            setTextColor(Color.rgb(24, 23, 20))
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(goldLight, gold)
            ).apply { cornerRadius = dp(19).toFloat() }
            setPadding(dp(12), 0, dp(12), 0)
            setOnClickListener {
                AlarmScheduler.scheduleSnooze(
                    this@RingingAlarmActivity,
                    alarmIntent ?: Intent(),
                    snooze
                )
                stopAudio()
                finish()
            }
        }
        root.addView(snoozeButton, LinearLayout.LayoutParams(-1, dp(64)).apply {
            bottomMargin = dp(12)
        })

        val stopButton = Button(this).apply {
            text = "■    قطع کامل آلارم"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                cornerRadius = dp(19).toFloat()
                setColor(Color.TRANSPARENT)
                setStroke(dp(1), Color.rgb(139, 103, 91))
            }
            setOnClickListener {
                stopAudio()
                finish()
            }
        }
        root.addView(stopButton, LinearLayout.LayoutParams(-1, dp(58)))

        val footer = TextView(this).apply {
            text = "با آرزوی روزی آرام و پربار"
            textSize = 11f
            setTextColor(Color.rgb(117, 117, 125))
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(4))
        }
        root.addView(footer, LinearLayout.LayoutParams(-1, -2))

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun stopAudio() {
        startService(Intent(this, AlarmAudioService::class.java).apply { action = "STOP_ALARM" })
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        alarmIntent = intent
        setIntent(intent)
        draw()
    }
}
