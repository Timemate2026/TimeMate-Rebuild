package com.timemate.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Calendar

class MainActivity : Activity() {
    private var dark = false
    private var showJalaliDate = true
    private val gold = Color.rgb(205, 164, 75)
    private val labels = listOf("بیدارباش", "یادآورها", "یادآور دارو", "ساعت جهانی", "کرنومتر", "تنظیمات")
    private val marks = listOf("◷", "✓", "✚", "◎", "◴", "⚙")
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dark = getPreferences(0).getBoolean("dark", false)
        render()
    }

    private fun render() {
        val bg = if (dark) Color.rgb(20,20,22) else Color.rgb(247,246,242)
        val ink = if (dark) Color.rgb(246,239,222) else Color.rgb(54,49,43)
        val muted = if (dark) Color.rgb(183,174,155) else Color.rgb(135,126,112)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = if (dark) 0 else
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(28), dp(16), dp(12))
            setBackgroundColor(bg)
        }
        setContentView(root)

        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.timemate_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        header.addView(TextView(this).apply {
            text = "TimeMate"; textSize = 22f; setTextColor(ink)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(9),0,0,0)
        })
        header.addView(View(this), LinearLayout.LayoutParams(0,1,1f))
        header.addView(TextView(this).apply {
            text = "☰"; textSize = 29f; gravity = Gravity.CENTER
            setTextColor(if (dark) gold else ink)
            setOnClickListener { showMenu() }
        }, LinearLayout.LayoutParams(dp(44),dp(44)))
        root.addView(header, LinearLayout.LayoutParams(-1,dp(48)))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4),dp(5),dp(4),dp(5))
        }
        val clockBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = surface()
            setPadding(dp(8), dp(7), dp(8), dp(7))
            elevation = dp(4).toFloat()
        }
        clockBox.addView(TextClock(this).apply {
            format12Hour = "hh:mm"; format24Hour = "HH:mm"
            textSize = 38f; gravity = Gravity.CENTER
            setTextColor(if (dark) gold else Color.rgb(151,111,40))
            typeface = Typeface.create("sans-serif-light",Typeface.NORMAL)
        })
        val dateLabel = TextView(this).apply {
            text = dateText()
            textSize = 11f; gravity = Gravity.CENTER; setTextColor(muted)
            setPadding(dp(6), dp(3), dp(6), dp(3))
            setOnClickListener {
                showJalaliDate = !showJalaliDate
                text = dateText()
                animate().alpha(0.35f).setDuration(90).withEndAction {
                    animate().alpha(1f).setDuration(180).start()
                }.start()
            }
        }
        clockBox.addView(dateLabel)
        hero.addView(clockBox, LinearLayout.LayoutParams(0,dp(104),1.08f).apply { marginEnd=dp(10) })

        val welcome = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER }
        welcome.addView(TextView(this).apply {
            text="روزت زیبا 🌟"; textSize=18f; setTextColor(ink); gravity=Gravity.CENTER
            typeface=Typeface.DEFAULT_BOLD
        })
        welcome.addView(TextView(this).apply {
            text="من یوزی‌ام؛ همراه لحظه‌هات"; textSize=11f; setTextColor(muted); gravity=Gravity.CENTER
        })
        welcome.addView(YooziView())
        hero.addView(welcome,LinearLayout.LayoutParams(0,dp(112),0.92f))
        root.addView(hero,LinearLayout.LayoutParams(-1,dp(122)))

        root.addView(TextView(this).apply {
            text="دسترسی سریع"; textSize=15f; setTextColor(ink)
            typeface=Typeface.DEFAULT_BOLD; gravity=Gravity.CENTER_VERTICAL
        },LinearLayout.LayoutParams(-1,dp(27)))

        val grid=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        for (r in 0..2) {
            val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
            for (c in 0..1) {
                val i=r*2+c
                val card=LinearLayout(this).apply {
                    orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
                    background=surface(); elevation=dp(3).toFloat()
                    setPadding(dp(10),dp(4),dp(10),dp(4))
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
                    text=marks[i]; textSize=24f; gravity=Gravity.CENTER
                    setTextColor(if(dark) gold else Color.rgb(166,125,50))
                },LinearLayout.LayoutParams(dp(35),-1))
                card.addView(TextView(this).apply {
                    text=labels[i]; textSize=12f; setTextColor(ink)
                    typeface=Typeface.DEFAULT_BOLD; gravity=Gravity.CENTER_VERTICAL
                },LinearLayout.LayoutParams(0,-1,1f))
                row.addView(card,LinearLayout.LayoutParams(0,0,1f).apply {
                    if(c==0) marginEnd=dp(8)
                    bottomMargin=dp(8)
                })
            }
            grid.addView(row,LinearLayout.LayoutParams(-1,0,1f))
        }
        root.addView(grid,LinearLayout.LayoutParams(-1,0,1f))

        val voice=LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER
            background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                if(dark) intArrayOf(Color.rgb(65,51,29),Color.rgb(39,34,27))
                else intArrayOf(Color.rgb(248,239,218),Color.rgb(232,224,207))
            ).apply { cornerRadius=dp(18).toFloat(); setStroke(dp(1),if(dark) gold else Color.rgb(211,190,151)) }
            setOnClickListener { startVoice() }
        }
        voice.addView(TextView(this).apply { text="🎙"; textSize=22f; setPadding(0,0,dp(10),0) })
        voice.addView(TextView(this).apply {
            text="دستیار صوتی  ·  برای صحبت لمس کن"; textSize=13f
            setTextColor(if(dark) Color.rgb(245,220,166) else Color.rgb(105,78,35))
            typeface=Typeface.DEFAULT_BOLD
        })
        root.addView(voice,LinearLayout.LayoutParams(-1,dp(54)).apply { topMargin=dp(3) })
    }

    private fun dateText(): String {
        val c = Calendar.getInstance()
        val weekdays = arrayOf("یکشنبه","دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه","شنبه")
        val jalaliMonths = arrayOf("فروردین","اردیبهشت","خرداد","تیر","مرداد","شهریور","مهر","آبان","آذر","دی","بهمن","اسفند")
        val gy = c.get(Calendar.YEAR)
        val gm = c.get(Calendar.MONTH) + 1
        val gd = c.get(Calendar.DAY_OF_MONTH)
        val weekday = weekdays[c.get(Calendar.DAY_OF_WEEK) - 1]
        if (!showJalaliDate) {
            val names = arrayOf("ژانویه","فوریه","مارس","آوریل","مه","ژوئن","ژوئیه","اوت","سپتامبر","اکتبر","نوامبر","دسامبر")
            return "$weekday، $gd ${names[gm-1]} $gy  ·  لمس برای شمسی"
        }
        val gdm = intArrayOf(0,31,if (isLeap(gy)) 29 else 28,31,30,31,30,31,31,30,31,30,31)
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
        return "$weekday، $jd ${jalaliMonths[jm-1]} $jy  ·  لمس برای میلادی"
    }

    private fun isLeap(year: Int): Boolean =
        year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
    private fun surface()=GradientDrawable().apply {
        cornerRadius=dp(17).toFloat()
        setColor(if(dark) Color.rgb(39,39,42) else Color.rgb(255,254,251))
        setStroke(dp(1),if(dark) Color.rgb(65,59,48) else Color.rgb(231,224,211))
    }

    private fun showMenu() {
        val opts=arrayOf(if(dark) "فعال‌کردن تم روشن" else "فعال‌کردن تم مشکی و طلایی","درباره TimeMate")
        AlertDialog.Builder(this).setItems(opts) { _,which ->
            if(which==0) {
                dark=!dark
                getPreferences(0).edit().putBoolean("dark",dark).apply()
                render()
            } else AlertDialog.Builder(this).setMessage("TimeMate 1.0\nهمراه مدیریت زمان")
                .setPositiveButton("باشه",null).show()
        }.show()
    }

    private fun openFeature(i:Int) {
        if(i==5) { showMenu(); return }
        val msgs=arrayOf("بخش بیدارباش در مرحله بعد تکمیل می‌شود.",
            "بخش یادآورها در مرحله بعد تکمیل می‌شود.","یادآور دارو در مرحله بعد تکمیل می‌شود.",
            "ساعت جهانی در مرحله بعد تکمیل می‌شود.","کرنومتر در مرحله بعد تکمیل می‌شود.")
        Toast.makeText(this,msgs[i],Toast.LENGTH_SHORT).show()
    }

    private fun startVoice() {
        try {
            val intent=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE,"fa-IR")
                putExtra(RecognizerIntent.EXTRA_PROMPT,"چه کاری برات انجام بدم؟")
            }
            startActivityForResult(intent,71)
        } catch (_:Exception) {
            Toast.makeText(this,"سرویس تشخیص گفتار روی این دستگاه در دسترس نیست.",Toast.LENGTH_LONG).show()
        }
    }

    inner class YooziView:View(this@MainActivity) {
        private val p=Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas:Canvas) {
            super.onDraw(canvas)
            val cx=width/2f; val cy=height*.53f; val s=minOf(width,height)*.42f
            p.color=Color.rgb(191,139,66)
            canvas.drawCircle(cx-s*.68f,cy-s*.65f,s*.43f,p)
            canvas.drawCircle(cx+s*.68f,cy-s*.65f,s*.43f,p)
            p.color=Color.rgb(218,174,111)
            canvas.drawOval(cx-s,cy-s*.9f,cx+s,cy+s*.95f,p)
            p.color=Color.rgb(80,52,33)
            canvas.drawOval(cx-s*.72f,cy-s*.05f,cx-s*.1f,cy+s*.62f,p)
            canvas.drawOval(cx+s*.1f,cy-s*.05f,cx+s*.72f,cy+s*.62f,p)
            p.color=Color.rgb(46,132,91)
            canvas.drawCircle(cx-s*.34f,cy-s*.08f,s*.16f,p)
            canvas.drawCircle(cx+s*.34f,cy-s*.08f,s*.16f,p)
            p.color=Color.WHITE
            canvas.drawCircle(cx-s*.34f,cy-s*.08f,s*.065f,p)
            canvas.drawCircle(cx+s*.34f,cy-s*.08f,s*.065f,p)
            p.color=Color.rgb(65,43,35)
            canvas.drawOval(cx-s*.18f,cy+s*.28f,cx+s*.18f,cy+s*.49f,p)
        }
    }
}
