package com.timemate.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.animation.ObjectAnimator
import android.animation.ValueAnimator

class AlarmActivity : Activity() {
    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val white = Color.rgb(255, 255, 255)
        val ink = Color.rgb(48, 50, 54)
        val muted = Color.rgb(126, 130, 136)
        val gold = Color.rgb(174, 142, 78)

        window.statusBarColor = white
        window.navigationBarColor = white
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = FrameLayout(this).apply {
            setBackgroundColor(white)
            // About 1 cm below the status bar/camera area.
            setPadding(dp(19), dp(38), dp(19), 0)
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }

        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val title = TextView(this).apply {
            text = "بیدار باش"
            textSize = 23f
            setTextColor(ink)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        heading.addView(title)

        val emoji = TextView(this).apply {
            text = "⏰"
            textSize = 25f
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, 0, 0)
        }
        heading.addView(emoji)
        content.addView(heading, LinearLayout.LayoutParams(-1, dp(48)))

        val emptyMessage = TextView(this).apply {
            text = "هیچ آلارمی ثبت نشده است.\nبرای ثبت دکمه + پایین صفحه را لمس کنید."
            textSize = 16f
            setTextColor(muted)
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setLineSpacing(dp(7).toFloat(), 1f)
        }
        content.addView(emptyMessage, LinearLayout.LayoutParams(-1, 0, 1f))

        root.addView(content, FrameLayout.LayoutParams(-1, -1))

        val addButton = TextView(this).apply {
            text = "+"
            textSize = 43f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(gold)
                setStroke(dp(2), Color.rgb(235, 220, 184))
            }
            elevation = dp(7).toFloat()
            isClickable = true
            isFocusable = true
            contentDescription = "ثبت آلارم جدید"
            setOnClickListener {
                animate().cancel()
                animate().scaleX(0.88f).scaleY(0.88f).rotation(12f)
                    .setDuration(90).withEndAction {
                        animate().scaleX(1f).scaleY(1f).rotation(0f)
                            .setDuration(150).start()
                    }.start()
                Toast.makeText(
                    this@AlarmActivity,
                    "فرم ثبت آلارم در مرحله بعد ساخته می‌شود.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val buttonSize = dp(64)
        val buttonParams = FrameLayout.LayoutParams(buttonSize, buttonSize, Gravity.BOTTOM or Gravity.RIGHT).apply {
            // About 2 cm above the bottom edge and 0.5 cm from the right edge.
            rightMargin = dp(19)
            bottomMargin = dp(76)
        }
        root.addView(addButton, buttonParams)

        setContentView(root)

        ObjectAnimator.ofFloat(emoji, View.ROTATION, -7f, 7f).apply {
            duration = 950
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
    }
}
