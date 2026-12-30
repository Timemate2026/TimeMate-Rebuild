package com.timemate.app.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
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
    private var activeIntent: Intent? = null
    private var waitingForCall = false
    private var nextCallBeepAt = 0L
    private var callTone: ToneGenerator? = null

    private val ramp = object : Runnable {
        override fun run() {
            val p = player ?: return
            val fraction = if (fade) ((System.currentTimeMillis() - startedAt) / 60_000f).coerceIn(0f, 1f) else 1f
            // Start audibly instead of remaining almost silent during the first seconds.
            val volume = targetVolume * if (fade) (0.12f + 0.88f * fraction) else 1f
            runCatching { p.setVolume(volume, volume) }
            if (fraction < 1f) handler.postDelayed(this, 400)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel("timemate_alarm", "آلارم TimeMate", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "هشدارهای بیدارباش TimeMate"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setSound(null, null)
                    enableVibration(false)
                }
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP_ALARM") {
            stopSelf()
            return START_NOT_STICKY
        }

        activeIntent = intent
        val inCall = isCallActive()
        waitingForCall = inCall
        startForeground(4107, buildNotification(intent, showFullScreen = !inCall))
        if (inCall) {
            startCallWaitingBeep()
            nextCallBeepAt = System.currentTimeMillis() + 15_000L
            scheduleCallCheck()
        } else {
            play(intent)
            showAlarmScreen(intent)
        }
        return START_NOT_STICKY
    }


    private fun buildNotification(source: Intent?, showFullScreen: Boolean): Notification {
        val label = source?.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "زمان بیدار شدن است"
        val open = PendingIntent.getActivity(this, 9001,
            Intent(this, RingingAlarmActivity::class.java).apply {
                source?.extras?.let { putExtras(it) }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, "timemate_alarm")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("TimeMate • بیدارباش")
            .setContentText(if (showFullScreen) label else "$label • در انتظار پایان تماس")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true).setAutoCancel(false)
            .apply { if (showFullScreen) setFullScreenIntent(open, true) }
            .setContentIntent(open)
            .addAction(0, "تعویق", alarmActionPending(source, "SNOOZE"))
            .addAction(0, "انجام شد", alarmActionPending(source, "DONE"))
            .build()
    }

    private fun isCallActive(): Boolean {
        val mode = getSystemService(AudioManager::class.java).mode
        return mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
    }

    private fun startCallWaitingBeep() {
        if (callTone == null) callTone = runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 65) }.getOrNull()
        callTone?.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
    }

    private fun scheduleCallCheck() {
        handler.removeCallbacks(callCheck)
        handler.postDelayed(callCheck, 1000)
    }

    private val callCheck = object : Runnable {
        override fun run() {
            if (!waitingForCall) return
            if (!isCallActive()) {
                waitingForCall = false
                runCatching { callTone?.release() }
                callTone = null
                getSystemService(NotificationManager::class.java).notify(4107, buildNotification(activeIntent, true))
                play(activeIntent)
                showAlarmScreen(activeIntent)
                return
            }
            if (System.currentTimeMillis() >= nextCallBeepAt) {
                startCallWaitingBeep()
                nextCallBeepAt = System.currentTimeMillis() + 15_000L
            }
            handler.postDelayed(this, 1000)
        }
    }

    private fun showAlarmScreen(source: Intent?) {
        val screen = Intent(this, RingingAlarmActivity::class.java).apply {
            source?.extras?.let { putExtras(it) }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(screen) }
    }


    private fun alarmActionPending(source: Intent?, action: String): PendingIntent {
        val actionIntent = Intent(this, AlarmNotificationActionReceiver::class.java).apply {
            this.action = action
            source?.extras?.let { putExtras(it) }
        }
        val id = source?.getLongExtra(AlarmScheduler.EXTRA_ID, 0L) ?: 0L
        return PendingIntent.getBroadcast(this, id.toInt() xor if (action == "SNOOZE") 0x1357 else 0x2468,
            actionIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun play(intent: Intent?) {
        releasePlayer()
        val tone = intent?.getStringExtra(AlarmScheduler.EXTRA_TONE) ?: "default"
        targetVolume = (intent?.getIntExtra(AlarmScheduler.EXTRA_VOLUME, 80) ?: 80).coerceIn(0, 100) / 100f
        fade = intent?.getBooleanExtra(AlarmScheduler.EXTRA_FADE, true) ?: true

        val p = MediaPlayer()
        try {
            p.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            p.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK)
            p.isLooping = true
            p.setOnPreparedListener { prepared ->
                player = prepared
                startedAt = System.currentTimeMillis()
                val initial = targetVolume * if (fade) 0.12f else 1f
                prepared.setVolume(initial, initial)
                prepared.start()
                handler.removeCallbacks(ramp)
                handler.post(ramp)
            }
            p.setOnErrorListener { failed, _, _ ->
                if (player === failed) player = null
                runCatching { failed.reset(); failed.release() }
                if (tone != "default") playDefaultFallback()
                true
            }

            when {
                tone == "default" -> {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    requireNotNull(uri) { "No default alarm sound is configured" }
                    p.setDataSource(this, uri)
                }
                tone.startsWith("asset:") -> {
                    val assetName = tone.removePrefix("asset:")
                    val file = File(cacheDir, "alarm_runtime_" + assetName.substringAfterLast('/'))
                    assets.open("alarm_sounds/$assetName").use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    }
                    p.setDataSource(file.absolutePath)
                }
                else -> p.setDataSource(this, Uri.parse(tone))
            }
            p.prepareAsync()
        } catch (_: Exception) {
            runCatching { p.reset(); p.release() }
            if (tone != "default") playDefaultFallback()
        }

        if (intent?.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true) == true) {
            runCatching {
                val vibrator = getSystemService(Vibrator::class.java)
                if (Build.VERSION.SDK_INT >= 26) {
                    vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 700, 500, 700), 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 700, 500, 700), 0)
                }
            }
        }
    }

    private fun playDefaultFallback() {
        releasePlayer()
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return
        val fallback = MediaPlayer()
        runCatching {
            fallback.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            )
            fallback.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK)
            fallback.isLooping = true
            fallback.setDataSource(this, uri)
            fallback.setOnPreparedListener {
                player = it
                startedAt = System.currentTimeMillis()
                val initial = targetVolume * if (fade) 0.12f else 1f
                it.setVolume(initial, initial)
                it.start()
                handler.removeCallbacks(ramp)
                handler.post(ramp)
            }
            fallback.prepareAsync()
        }.onFailure { runCatching { fallback.release() } }
    }

    private fun releasePlayer() {
        handler.removeCallbacks(ramp)
        val old = player
        player = null
        runCatching { old?.stop() }
        runCatching { old?.release() }
    }

    override fun onDestroy() {
        handler.removeCallbacks(callCheck)
        runCatching { callTone?.release() }
        callTone = null
        releasePlayer()
        runCatching { getSystemService(Vibrator::class.java).cancel() }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
