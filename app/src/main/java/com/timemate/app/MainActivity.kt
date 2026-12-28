package com.timemate.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Calendar

class MainActivity : Activity() {
    private var showJalaliDate = true
    private val ink = Color.rgb(48, 50, 54)
    private val muted = Color.rgb(126, 130, 136)
    private val accent = Color.rgb(83, 104, 126)
    private val labels = listOf("بیدارباش", "یادآورها", "یادآور دارو", "ساعت جهانی", "کرنومتر", "تنظیمات")
    private val marks = listOf("⏰", "📝", "💊", "🌍", "⏱️", "⚙️")

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    private fun render() {
        val bg = Color.rgb(255, 255, 255)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(18), dp(38), dp(18), dp(19))
            setBackgroundColor(bg)
        }
        setContentView(root)

        // Upper half: brand, clock and welcome message.
        val upper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(12))
        }

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
        }
        val logoPlate = FrameLayout(this).apply {
            background = layeredOutline(Color.rgb(174, 142, 78), Color.rgb(235, 220, 184), Color.rgb(110, 91, 58), 17)
            elevation = dp(6).toFloat()
        }
        logoPlate.addView(ImageView(this).apply {
            setImageResource(R.drawable.timemate_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }, FrameLayout.LayoutParams(-1, -1))
        brand.addView(logoPlate, LinearLayout.LayoutParams(dp(54), dp(54)))
        brand.addView(TextView(this).apply {
            text = "TimeMate"
            textSize = 25f
            setTextColor(ink)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            letterSpacing = 0.015f
            setPadding(dp(12), 0, 0, 0)
        }, LinearLayout.LayoutParams(-2, -2))
        upper.addView(brand, LinearLayout.LayoutParams(-1, dp(62)))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(0, dp(12), 0, dp(8))
        }

        val clockCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = layeredOutline(Color.rgb(174, 142, 78), Color.rgb(235, 220, 184), Color.rgb(110, 91, 58), 21)
            elevation = 0f
            setPadding(dp(8), dp(10), dp(8), dp(10))
        }
        clockCard.addView(TextClock(this).apply {
            format12Hour = "hh:mm:ss"
            format24Hour = "HH:mm:ss"
            textSize = 37f
            gravity = Gravity.CENTER
            setTextColor(accent)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            letterSpacing = 0.025f
        }, LinearLayout.LayoutParams(-1, -2))
        val date = TextView(this).apply {
            text = dateText()
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(ink)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding(dp(4), dp(7), dp(4), 0)
            setOnClickListener {
                showJalaliDate = !showJalaliDate
                text = dateText()
                animate().alpha(0.35f).setDuration(90).withEndAction {
                    animate().alpha(1f).setDuration(180).start()
                }.start()
            }
        }
        clockCard.addView(date)
        hero.addView(clockCard, LinearLayout.LayoutParams(0, dp(142), 1.12f).apply {
            marginEnd = dp(12)
        })

        val welcome = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(5), 0, dp(5), 0)
        }
        welcome.addView(TextView(this).apply {
            text = "سلام، خوش اومدی"
            textSize = 19f
            setTextColor(ink)
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }, LinearLayout.LayoutParams(-1, -2))
        welcome.addView(TextView(this).apply {
            text = "امروزت رو با نظم و آرامش شروع کن."
            textSize = 12f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, dp(9), 0, 0)
        }, LinearLayout.LayoutParams(-1, -2))
        hero.addView(welcome, LinearLayout.LayoutParams(0, dp(142), 0.88f))
        upper.addView(hero, LinearLayout.LayoutParams(-1, 0, 1f))

        root.addView(upper, LinearLayout.LayoutParams(-1, 0, 1f))

        // A quiet dividing line separates the two equal screen areas.
        root.addView(View(this).apply {
            setBackgroundColor(Color.rgb(235, 237, 240))
        }, LinearLayout.LayoutParams(-1, dp(1)))

        // Lower half: six fixed cards, three rows by two columns, no scrolling.
        val lower = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(13), 0, 0)
        }
        for (r in 0..2) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            for (c in 0..1) {
                val i = r * 2 + c
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    background = layeredOutline(Color.rgb(35, 36, 39), Color.rgb(112, 114, 118), Color.rgb(35, 36, 39), 21)
                    elevation = 0f
                    setPadding(dp(7), dp(5), dp(7), dp(5))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        isEnabled = false
                        animate().scaleX(0.96f).scaleY(0.96f).setDuration(85).withEndAction {
                            animate().scaleX(1f).scaleY(1f).setDuration(130).withEndAction {
                                isEnabled = true
                                openFeature(i)
                            }.start()
                        }.start()
                    }
                }
                card.addView(TextView(this).apply {
                    text = marks[i]
                    textSize = 35f
                    gravity = Gravity.CENTER
                    setTextColor(accent)
                    typeface = Typeface.DEFAULT
                }, LinearLayout.LayoutParams(-1, 0, 1.15f))
                card.addView(TextView(this).apply {
                    text = labels[i]
                    textSize = 15.5f
                    setTextColor(ink)
                    gravity = Gravity.CENTER
                    typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                }, LinearLayout.LayoutParams(-1, 0, 0.85f))
                row.addView(card, LinearLayout.LayoutParams(0, -1, 1f).apply {
                    if (c == 0) marginEnd = dp(9)
                    if (c == 1) marginStart = dp(9)
                })
            }
            lower.addView(row, LinearLayout.LayoutParams(-1, 0, 1f).apply {
                bottomMargin = if (r < 2) dp(11) else 0
            })
        }
        root.addView(lower, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    private fun layeredOutline(outer: Int, middle: Int, inner: Int, radius: Int): LayerDrawable {
        val layers = arrayOf(
            GradientDrawable().apply {
                cornerRadius = dp(radius).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(1), outer)
            },
            GradientDrawable().apply {
                cornerRadius = dp((radius - 3).coerceAtLeast(1)).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(1), middle)
            },
            GradientDrawable().apply {
                cornerRadius = dp((radius - 6).coerceAtLeast(1)).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(1), inner)
            }
        )
        return LayerDrawable(layers).apply {
            setLayerInset(1, dp(3), dp(3), dp(3), dp(3))
            setLayerInset(2, dp(6), dp(6), dp(6), dp(6))
        }
    }

    private fun dateText(): String {
        val c = Calendar.getInstance()
        val weekdays = arrayOf("یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه")
        val jalaliMonths = arrayOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")
        val gy = c.get(Calendar.YEAR)
        val gm = c.get(Calendar.MONTH) + 1
        val gd = c.get(Calendar.DAY_OF_MONTH)
        val weekday = weekdays[c.get(Calendar.DAY_OF_WEEK) - 1]
        if (!showJalaliDate) {
            val names = arrayOf("ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن", "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر")
            return "$weekday، $gd ${names[gm - 1]} $gy "
        }
        val gdm = intArrayOf(0, 31, if (isLeap(gy)) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + 365 * gy + (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 399) / 400 + gd
        for (m in 1 until gm) days += gdm[m]
        var jy = -1595 + 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) { jy += (days - 1) / 365; days = (days - 1) % 365 }
        val jm = if (days < 186) 1 + days / 31 else 7 + (days - 186) / 30
        val jd = 1 + if (days < 186) days % 31 else (days - 186) % 30
        return "$weekday، $jd ${jalaliMonths[jm - 1]} $jy "
    }

    private fun isLeap(year: Int): Boolean =
        year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

    private fun openFeature(i: Int) {
        if (i == 0) {
            startActivity(Intent(this, AlarmActivity::class.java))
            return
        }
        if (i == 5) {
            Toast.makeText(this, "تنظیمات در مرحله بعد تکمیل می‌شود.", Toast.LENGTH_SHORT).show()
            return
        }
        val msgs = arrayOf(
            "بخش بیدارباش در مرحله بعد تکمیل می‌شود.",
            "بخش یادآورها در مرحله بعد تکمیل می‌شود.",
            "یادآور دارو در مرحله بعد تکمیل می‌شود.",
            "ساعت جهانی در مرحله بعد تکمیل می‌شود.",
            "کرنومتر در مرحله بعد تکمیل می‌شود."
        )
        Toast.makeText(this, msgs[i], Toast.LENGTH_SHORT).show()
    }

    private fun startVoice() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "چه کاری برات انجام بدم؟")
            }
            startActivityForResult(intent, 71)
        } catch (_: Exception) {
            Toast.makeText(this, "سرویس تشخیص گفتار روی این دستگاه در دسترس نیست.", Toast.LENGTH_LONG).show()
        }
    }
}
