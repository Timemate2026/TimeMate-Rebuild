package com.timemate.app.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import com.timemate.app.R
import java.io.File

class AlarmAudioService : Service() {
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var startedAt = 0L
    private var targetVolume = .8f
    private var fade = true
    private val ramp = object : Runnable {
        override fun run() {
            val p = player ?: return
            val fraction = if (fade) ((System.currentTimeMillis() - startedAt) / 60_000f).coerceIn(0f, 1f) else 1f
            val v = targetVolume * fraction
            runCatching { p.setVolume(v, v) }
            if (fraction < 1f) handler.postDelayed(this, 500)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
            NotificationChannel("timemate_alarm", "آلارم TimeMate", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "هشدارهای بیدارباش TimeMate"; lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null); enableVibration(false)
            })
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP_ALARM") { stopSelf(); return START_NOT_STICKY }
        val label = intent?.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "زمان بیدار شدن است"
        val open = PendingIntent.getActivity(this, 9001,
            Intent(this, RingingAlarmActivity::class.java).apply { intent?.extras?.let { putExtras(it) }; addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP) },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, "timemate_alarm")
            .setSmallIcon(R.drawable.timemate_launcher).setContentTitle("TimeMate • بیدارباش")
            .setContentText(label).setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX).setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true).setFullScreenIntent(open, true).setContentIntent(open).build()
        startForeground(4107, notification)
        play(intent)
        return START_STICKY
    }

    private fun play(intent: Intent?) {
        releasePlayer()
        val tone = intent?.getStringExtra(AlarmScheduler.EXTRA_TONE) ?: "default"
        targetVolume = (intent?.getIntExtra(AlarmScheduler.EXTRA_VOLUME, 80) ?: 80).coerceIn(0,100) / 100f
        fade = intent?.getBooleanExtra(AlarmScheduler.EXTRA_FADE, true) ?: true
        try {
            val p = MediaPlayer()
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            when {
                tone == "default" -> p.setDataSource(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                tone.startsWith("asset:") -> {
                    val file = File(cacheDir, "alarm_runtime_" + tone.substringAfterLast('/'))
                    assets.open("alarm_sounds/" + tone.removePrefix("asset:")).use { input -> file.outputStream().use { input.copyTo(it) } }
                    p.setDataSource(file.absolutePath)
                }
                else -> p.setDataSource(this, Uri.parse(tone))
            }
            p.isLooping = true
            p.setOnPreparedListener {
                player = it; startedAt = System.currentTimeMillis()
                it.setVolume(if (fade) 0f else targetVolume, if (fade) 0f else targetVolume)
                it.start(); handler.removeCallbacks(ramp); handler.post(ramp)
            }
            p.prepareAsync()
            if (intent?.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true) == true) {
                val vibrator = getSystemService(Vibrator::class.java)
                if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0,700,500,700), 0))
                else @Suppress("DEPRECATION") vibrator.vibrate(longArrayOf(0,700,500,700), 0)
            }
        } catch (_: Exception) { }
    }

    private fun releasePlayer() { handler.removeCallbacks(ramp); runCatching { player?.stop() }; player?.release(); player = null }
    override fun onDestroy() { releasePlayer(); runCatching { getSystemService(Vibrator::class.java).cancel() }; super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
