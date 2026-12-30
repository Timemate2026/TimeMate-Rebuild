package com.timemate.app.alarm

import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class RingingAlarmActivity : Activity() {
    private var alarmIntent: Intent? = null
    private val gold = Color.rgb(211, 176, 111)
    private val goldBright = Color.rgb(244, 220, 171)
    private val dark = Color.rgb(13, 14, 19)
    private val panel = Color.rgb(29, 30, 37)
    private val animations = mutableListOf<ObjectAnimator>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if(intent.action=="com.timemate.app.alarm.DISMISS_FROM_NOTIFICATION"){finish();return}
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
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = dark
        window.navigationBarColor = dark
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }

    private fun draw() {
        animations.forEach { it.cancel() }
        animations.clear()
        val label = alarmIntent?.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "زمان بیدار شدن است"
        val snooze = alarmIntent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE, 5) ?: 5

        val root = FrameLayout(this).apply {
            setBackground(GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(35, 35, 42), Color.rgb(19, 20, 26), dark)
            ))
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(26), dp(76), dp(26), dp(12))
        }

        val headingRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        val clockEmoji = TextView(this).apply {
            text = "⏰"
            textSize = 30f
            gravity = Gravity.CENTER
        }
        headingRow.addView(clockEmoji, LinearLayout.LayoutParams(dp(48), dp(48)))
        animateFloat(clockEmoji, "translationY", -dp(4).toFloat(), dp(4).toFloat(), 900)

        val name = TextView(this).apply {
            text = label
            textSize = 23f
            setTextColor(goldBright)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        headingRow.addView(name, LinearLayout.LayoutParams(-2, -2))
        content.addView(headingRow, LinearLayout.LayoutParams(-1, dp(54)))

        val alarmTime = TextView(this).apply {
            val hour = alarmIntent?.getIntExtra(AlarmScheduler.EXTRA_HOUR, -1) ?: -1
            val minute = alarmIntent?.getIntExtra(AlarmScheduler.EXTRA_MINUTE, -1) ?: -1
            text = if (hour >= 0 && minute >= 0) String.format(Locale.US, "%02d:%02d", hour, minute) else "--:--"
            textSize = 48f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            letterSpacing = .045f
            gravity = Gravity.CENTER
        }
        content.addView(alarmTime, LinearLayout.LayoutParams(-1, dp(70)).apply { topMargin = dp(7) })

        val snoozeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = dp(25).toFloat()
                setColor(panel)
                setStroke(dp(1), gold)
            }
            elevation = dp(8).toFloat()
            setPadding(dp(14), dp(8), dp(14), dp(8))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                AlarmScheduler.scheduleSnooze(this@RingingAlarmActivity, alarmIntent ?: Intent(), snooze)
                stopAudio()
                finish()
            }
        }

        val sleepEmoji = TextView(this).apply {
            text = "😴"
            textSize = 37f
            gravity = Gravity.CENTER
        }
        snoozeCard.addView(sleepEmoji, LinearLayout.LayoutParams(-1, dp(48)))
        animateFloat(sleepEmoji, "translationY", -dp(3).toFloat(), dp(5).toFloat(), 850)

        val snoozeTitle = TextView(this).apply {
            text = "SNOOZE"
            textSize = 12f
            letterSpacing = .2f
            setTextColor(gold)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        snoozeCard.addView(snoozeTitle, LinearLayout.LayoutParams(-1, dp(22)))

        val snoozeText = TextView(this).apply {
            text = "چرت زدن  •  $snooze دقیقه"
            textSize = 16f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        snoozeCard.addView(snoozeText, LinearLayout.LayoutParams(-1, dp(34)))

        val snoozeParams = FrameLayout.LayoutParams(-1, dp(132), Gravity.CENTER).apply {
            leftMargin = dp(30)
            rightMargin = dp(30)
            topMargin = -dp(75)
        }
        root.addView(snoozeCard, snoozeParams)

        val slider = SlideToStopView()
        val sliderParams = FrameLayout.LayoutParams(-1, dp(76), Gravity.BOTTOM).apply {
            leftMargin = dp(25)
            rightMargin = dp(25)
            bottomMargin = dp(114)
        }
        root.addView(content, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
        root.addView(slider, sliderParams)

        val hint = TextView(this).apply {
            text = "برای خاموش‌کردن آلارم، دستگیره را به راست بکشید"
            textSize = 11f
            setTextColor(Color.rgb(135, 135, 145))
            gravity = Gravity.CENTER
        }
        root.addView(hint, FrameLayout.LayoutParams(-1, dp(28), Gravity.BOTTOM).apply {
            leftMargin = dp(18)
            rightMargin = dp(18)
            bottomMargin = dp(78)
        })

        val footer = TextView(this).apply {
            text = "TIMEMATE  •  MAKE TODAY COUNT"
            textSize = 9f
            letterSpacing = .18f
            setTextColor(Color.rgb(95, 95, 105))
            gravity = Gravity.CENTER
        }
        root.addView(footer, FrameLayout.LayoutParams(-1, dp(28), Gravity.BOTTOM).apply {
            bottomMargin = dp(18)
        })

        slider.onStop = {
            stopAudio()
            finish()
        }
        setContentView(root)
    }

    private fun animateFloat(view: View, property: String, from: Float, to: Float, duration: Long) {
        val animator = ObjectAnimator.ofFloat(view, property, from, to).apply {
            this.duration = duration
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            start()
        }
        animations.add(animator)
    }

    private inner class SlideToStopView : View(this@RingingAlarmActivity) {
        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = dp(13).toFloat()
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        private val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = dp(23).toFloat()
            textAlign = Paint.Align.CENTER
        }
        private var handleX = 0f
        private var dragging = false
        private var completed = false
        var onStop: (() -> Unit)? = null

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val h = height.toFloat()
            val radius = h / 2f
            val left = dp(2).toFloat()
            val right = width - dp(2).toFloat()
            trackPaint.color = Color.rgb(48, 42, 37)
            canvas.drawRoundRect(left, dp(5).toFloat(), right, h - dp(5), radius, radius, trackPaint)

            trackPaint.color = Color.rgb(117, 91, 56)
            trackPaint.style = Paint.Style.STROKE
            trackPaint.strokeWidth = dp(1).toFloat()
            canvas.drawRoundRect(left, dp(5).toFloat(), right, h - dp(5), radius, radius, trackPaint)
            trackPaint.style = Paint.Style.FILL

            val centerY = h / 2f
            val minX = radius + dp(5)
            val maxX = width - radius - dp(5)
            if (handleX == 0f) handleX = minX
            val progress = ((handleX - minX) / max(1f, maxX - minX)).coerceIn(0f, 1f)

            textPaint.color = Color.argb((255 * (1f - progress * .65f)).toInt(), 235, 211, 170)
            canvas.drawText("برای قطع آلارم به راست بکشید", width / 2f + dp(8), centerY + dp(5).toFloat(), textPaint)

            handlePaint.color = goldBright
            canvas.drawCircle(handleX, centerY, radius - dp(7), handlePaint)
            handlePaint.color = Color.rgb(90, 68, 40)
            handlePaint.style = Paint.Style.STROKE
            handlePaint.strokeWidth = dp(1).toFloat()
            canvas.drawCircle(handleX, centerY, radius - dp(7), handlePaint)
            handlePaint.style = Paint.Style.FILL
            emojiPaint.color = Color.rgb(35, 31, 25)
            canvas.drawText("⟶", handleX, centerY + dp(8).toFloat(), emojiPaint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (completed) return true
            val h = height.toFloat()
            val radius = h / 2f
            val minX = radius + dp(5)
            val maxX = width - radius - dp(5)
            if (handleX == 0f) handleX = minX
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (kotlin.math.abs(event.x - handleX) <= radius + dp(12)) {
                        dragging = true
                        parent?.requestDisallowInterceptTouchEvent(true)
                        return true
                    }
                    return false
                }
                MotionEvent.ACTION_MOVE -> if (dragging) {
                    handleX = min(maxX, max(minX, event.x))
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dragging) {
                    dragging = false
                    if (handleX >= maxX - (maxX - minX) * .16f) {
                        completed = true
                        onStop?.invoke()
                    } else {
                        handleX = minX
                        invalidate()
                    }
                    return true
                }
            }
            return true
        }
    }

    private fun stopAudio() {
        startService(Intent(this, AlarmAudioService::class.java).apply { action = "STOP_ALARM" })
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        alarmIntent = intent
        setIntent(intent)
        if(intent.action=="com.timemate.app.alarm.DISMISS_FROM_NOTIFICATION"){stopAudio();finish();return}
        draw()
    }

    override fun onDestroy() {
        animations.forEach { it.cancel() }
        animations.clear()
        super.onDestroy()
    }
}
