package com.timemate.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val AssistantGold = Color(0xFFD8B56A)
private val AssistantCream = Color(0xFFFFE6A6)
private val AssistantBlack = Color(0xFF090A0D)

@Composable
fun AssistantScreen(
    onBack: () -> Unit,
    onStartStopwatch: () -> Unit,
    onCreateAlarm: (Int, Int, String) -> Boolean,
    onCreateReminder: (String, String, Int, Int) -> Boolean,
    onCreateMedicine: (String, String, Int) -> Boolean,
    onStartCountdown: (Long) -> Unit,
    onOpenWorldClock: (String) -> Unit
) {
    val context = LocalContext.current
    val handler = remember { Handler(Looper.getMainLooper()) }
    var mode by remember { mutableStateOf("لمسی") }
    var recognized by remember { mutableStateOf("") }
    var reply by remember { mutableStateOf("سلام! من همراه صوتی TimeMate هستم. چه کاری برات انجام بدم؟") }
    var status by remember { mutableStateOf("تشخیص آفلاین در اولویت است؛ در صورت نبود، از سرویس گوشی استفاده می‌شود.") }
    var listening by remember { mutableStateOf(false) }
    var continuous by remember { mutableStateOf(false) }
    var wakeCommandPending by remember { mutableStateOf(false) }
    var offline by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var pendingSpeech by remember { mutableStateOf<String?>(null) }
    var pendingCommandPrefix by remember { mutableStateOf<String?>(null) }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun speak(text: String) {
        reply = text
        val engine = tts
        if (engine != null && ttsReady) {
            val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "timemate_reply")
            if (result == TextToSpeech.ERROR) {
                pendingSpeech = text
                status = "پخش صدا انجام نشد؛ وضعیت صدای فارسی گوشی رو بررسی کن."
            }
        } else {
            pendingSpeech = text
            status = "در حال آماده‌سازی صدای فارسی..."
        }
    }

    fun answer(text: String) {
        recognized = text
        val prefix = pendingCommandPrefix
        val wasPending = !prefix.isNullOrBlank()
        val commandText = if (wasPending) "$prefix $text" else text
        pendingCommandPrefix = null
        val normalized = normalizeAssistantText(commandText)

        // Conversation controls are handled before app-feature command parsing.
        if (listOf("توقف", "مکث", "فعلا گوش نده", "گوش دادن رو متوقف کن").any { normalized == it || normalized.startsWith(it + " ") }) {
            continuous = false
            wakeCommandPending = false
            listening = false
            handler.removeCallbacksAndMessages(null)
            pendingCommandPrefix = null
            runCatching { recognizer?.cancel() }
            status = "گوش‌دادن متوقف شد."
            speak("باشه، فعلاً گوش‌دادن رو متوقف کردم. هر وقت گفتی ادامه، دوباره آماده می‌شم.")
            return
        }
        if (listOf("ادامه", "ادامه بده", "دوباره گوش کن", "از سر بگیر").any { normalized == it || normalized.startsWith(it + " ") }) {
            pendingCommandPrefix = null
            continuous = true
            wakeCommandPending = false
            speak("حتماً، ادامه می‌دم. گوشم با توئه.")
            handler.postDelayed({
                val active = recognizer
                if (active != null) {
                    listening = true
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
                        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    }
                    runCatching { active.startListening(intent) }.onFailure {
                        listening = false
                        status = "شروع دوبارهٔ تشخیص گفتار ممکن نشد."
                    }
                } else status = "سرویس تشخیص گفتار در دسترس نیست."
            }, 500)
            return
        }
        if (listOf("لغو", "بیخیال", "بی خیال", "منصرف شدم", "لغوش کن").any { normalized == it || normalized.startsWith(it + " ") }) {
            pendingCommandPrefix = null
            wakeCommandPending = false
            speak("باشه، درخواست قبلی لغو شد.")
            return
        }
        if (normalized == "ویرایش" || normalized.startsWith("ویرایش ")) {
            pendingCommandPrefix = null
            speak("برای ویرایش، بگو کدوم مورد رو می‌خوای تغییر بدی؛ آلارم، یادآور یا برنامه دارویی؟")
            return
        }

        val startVerb = listOf("شروع", "فعال", "روشن", "اجرا", "بزن", "راه بنداز", "راه‌انداز").any { normalized.contains(it) }
        val wantsStopwatch = normalized.contains("کرنومتر") || normalized.contains("زمان سنج") || normalized.contains("زمان‌سنج")
        if (wantsStopwatch && startVerb) {
            speak("حتماً، کرنومتر رو باز می‌کنم و شروعش می‌کنم.")
            handler.postDelayed({ onStartStopwatch() }, 650)
            return
        }

        val wantsCountdown = normalized.contains("شمارش معکوس") || normalized.contains("تایمر") || normalized.contains("معکوس")
        if (wantsCountdown && (startVerb || wasPending)) {
            val duration = parseVoiceDuration(commandText)
            if (duration == null) { pendingCommandPrefix = commandText; speak("مدت زمان رو بگو؛ مثلاً ده دقیقه.") }
            else {
                speak("حتماً، شمارش معکوس رو شروع می‌کنم.")
                handler.postDelayed({ onStartCountdown(duration) }, 500)
            }
            return
        }

        val wantsReminder = normalized.contains("یادآور") || normalized.contains("یادآوری")
        if (wantsReminder && (startVerb || wasPending || normalized.contains("بذار") || normalized.contains("ثبت") || normalized.contains("برای"))) {
            val parsed = parseVoiceAlarm(commandText)
            if (parsed == null) { pendingCommandPrefix = commandText; speak("ساعت یادآور رو بگو؛ مثلاً ساعت ۹ صبح.") }
            else {
                val (hour, minute, title) = parsed
                if (onCreateReminder(title, "", hour, minute)) speak("یادآور " + title + " ثبت شد.")
                else speak("ثبت یادآور انجام نشد؛ دوباره امتحان کن.")
            }
            return
        }

        val wantsMedicine = normalized.contains("دارو") || normalized.contains("داروی")
        if (wantsMedicine && (startVerb || wasPending || normalized.contains("ثبت") || normalized.contains("یادآور"))) {
            val parsed = parseVoiceMedicine(commandText)
            if (parsed == null) {
                pendingCommandPrefix = commandText
                speak("نام دارو، مقدار مصرف و فاصله تکرار رو کامل بگو؛ مثلاً داروی ویتامین، مقدار یک قرص، هر ۸ ساعت.")
            } else if (onCreateMedicine(parsed.first, parsed.second, parsed.third)) {
                speak("برنامه یادآوری داروی " + parsed.first + " ثبت شد. زمان شروع یک دقیقه دیگه تنظیم شد؛ شرایط پایان رو در صفحه دارو بررسی کن.")
            } else speak("ثبت برنامه دارو انجام نشد؛ دوباره امتحان کن.")
            return
        }

        if (normalized.contains("ساعت جهانی") || normalized.contains("ساعت شهر")) {
            val city = extractWorldCity(commandText)
            if (city != null) {
                speak("صفحه ساعت جهانی رو با جست‌وجوی " + city + " باز می‌کنم.")
                handler.postDelayed({ onOpenWorldClock(city) }, 500)
            } else { pendingCommandPrefix = commandText; speak("اسم شهر موردنظرت رو بگو؛ مثلاً تهران یا توکیو.") }
            return
        }

        val wantsAlarm = normalized.contains("آلارم") || normalized.contains("بیدارباش") || normalized.contains("زنگ بیدارباش")
        if (wantsAlarm && (startVerb || wasPending || normalized.contains("بذار") || normalized.contains("تنظیم"))) {
            val parsed = parseVoiceAlarm(commandText)
            if (parsed == null) {
                pendingCommandPrefix = commandText
                speak("حتماً. ساعت آلارم رو بگو؛ مثلاً ساعت ۱۱ شب.")
                return
            }
            val (hour, minute, label) = parsed
            if (onCreateAlarm(hour, minute, label)) {
                val timeText = String.format(Locale.US, "%02d:%02d", hour, minute)
                speak("آلارم $label برای ساعت $timeText ثبت و فعال شد.")
            } else {
                speak("متأسفانه ثبت آلارم انجام نشد. دوباره امتحان کن.")
            }
            return
        }

        val response = when {
            normalized.contains("ساعت") || normalized.contains("time") -> {
                val now = SimpleDateFormat("HH:mm", Locale("fa", "IR")).format(Date())
                "الان ساعت $now هست عزیزم."
            }
            normalized.contains("سلام") -> "سلام عزیزم! خوش اومدی. چه کاری برات انجام بدم؟"
            normalized.contains("کمک") -> "من اینجام تا در کارهای روزمره کمکت کنم. فعلاً می‌تونی ساعت رو ازم بپرسی."
            normalized.contains("خداحافظ") -> "فعلاً عزیزم، هر وقت خواستی من اینجام."
            else -> "صدات رو شنیدم: $text. این فرمان هنوز به قابلیت‌های من اضافه نشده."
        }
        speak(response)
    }

    fun stopSession() {
        continuous = false
        wakeCommandPending = false
        listening = false
        handler.removeCallbacksAndMessages(null)
        pendingCommandPrefix = null
        runCatching { recognizer?.cancel() }
        status = "گوش‌دادن متوقف شد."
    }

    fun startRecognition() {
        val active = recognizer
        if (active == null) {
            status = "سرویس تشخیص گفتار روی این گوشی در دسترس نیست."
            return
        }
        listening = true
        status = if (offline) "در حال گوش‌دادن آفلاین..." else "در حال گوش‌دادن با سرویس گفتار گوشی..."
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "دارم گوش می‌دم...")
        }
        runCatching { active.startListening(intent) }.onFailure {
            listening = false
            status = "شروع تشخیص گفتار ممکن نشد؛ دوباره امتحان کن."
        }
    }

    fun processResult(raw: String) {
        val spoken = raw.trim()
        if (mode == "بدون لمس" && !wakeCommandPending) {
            val lower = spoken.lowercase(Locale("fa", "IR")).replace("‌", " ")
            val wake = listOf("تایم میت", "تایم‌میت", "تایمیت", "time mate").firstOrNull { lower.contains(it) }
            if (wake == null) {
                status = "منتظر عبارت «تایم‌میت» هستم..."
                handler.postDelayed({ if (continuous) startRecognition() }, 500)
                return
            }
            val command = spoken.substringAfter(wake, "").trim()
            if (command.isBlank()) {
                wakeCommandPending = true
                speak("جانم؟ گوش می‌دم.")
                status = "فرمانت رو بگو..."
                handler.postDelayed({ if (continuous) startRecognition() }, 700)
                return
            }
            answer(command)
            status = "دوباره منتظر «تایم‌میت» هستم..."
        } else {
            wakeCommandPending = false
            answer(spoken)
            status = if (mode == "مکالمه") "می‌تونی ادامه بدی..." else "پاسخ آماده شد."
        }
        if (continuous) handler.postDelayed({ if (continuous) startRecognition() }, 900)
        else listening = false
    }

    DisposableEffect(context) {
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context) { result ->
            if (result == TextToSpeech.SUCCESS) {
                val supported = configurePersianVoice(engine)
                if (supported) {
                    ttsReady = true
                    val queued = pendingSpeech
                    if (!queued.isNullOrBlank()) {
                        engine.speak(queued, TextToSpeech.QUEUE_FLUSH, null, "timemate_reply")
                        pendingSpeech = null
                        status = "پاسخ صوتی آماده است."
                    }
                } else {
                    ttsReady = false
                    status = "صدای فارسی روی گوشی نصب یا پشتیبانی نمی‌شود؛ دادهٔ فارسی را در تنظیمات تبدیل متن به گفتار نصب کن."
                }
            } else {
                ttsReady = false
                status = "راه‌اندازی صدای گوشی ناموفق بود؛ موتور تبدیل متن به گفتار را بررسی کن."
            }
        }
        tts = engine

        val localAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        offline = localAvailable
        val speech = when {
            localAvailable -> SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            SpeechRecognizer.isRecognitionAvailable(context) -> SpeechRecognizer.createSpeechRecognizer(context)
            else -> null
        }
        recognizer = speech
        speech?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false }
            override fun onError(error: Int) {
                listening = false
                // Persian may not be installed for on-device recognition even when the device API exists.
                if (offline && (error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                            error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)) {
                    runCatching { speech?.destroy() }
                    offline = false
                    val fallback = if (SpeechRecognizer.isRecognitionAvailable(context))
                        SpeechRecognizer.createSpeechRecognizer(context) else null
                    recognizer = fallback
                    fallback?.setRecognitionListener(this)
                    status = "بستهٔ آفلاین فارسی در دسترس نیست؛ به سرویس گفتار گوشی تغییر مسیر دادم."
                    if (continuous) handler.postDelayed({ startRecognition() }, 600)
                } else if (continuous) {
                    status = "دوباره تلاش می‌کنم..."
                    handler.postDelayed({ if (continuous) startRecognition() }, 900)
                } else status = "گفتار تشخیص داده نشد؛ دوباره امتحان کن."
            }
            override fun onResults(results: android.os.Bundle?) {
                val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (phrase.isNotBlank()) processResult(phrase)
                else if (continuous) handler.postDelayed({ startRecognition() }, 500)
                else listening = false
            }
            override fun onPartialResults(partialResults: android.os.Bundle?) {}
            override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
        })
        onDispose {
            handler.removeCallbacksAndMessages(null)
            runCatching { speech?.destroy() }
            runCatching { recognizer?.destroy() }
            engine.stop()
            engine.shutdown()
            ttsReady = false
            pendingSpeech = null
            tts = null
            recognizer = null
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            continuous = mode != "لمسی"
            startRecognition()
        } else speak("برای شنیدن فرمانت، اجازهٔ دسترسی به میکروفون لازمه.")
    }

    fun startAssistant() {
        continuous = mode != "لمسی"
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
            startRecognition()
        else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF202126), AssistantBlack, Color(0xFF030304))))
            .padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = .08f))
                .clickable { stopSession(); onBack() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "بازگشت", tint = AssistantCream)
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TimeMate", color = AssistantCream, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("دستیار صوتی", color = Color.White.copy(alpha = .72f), fontSize = 13.sp)
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(42.dp))
        }
        Spacer(Modifier.height(34.dp))
        Box(Modifier.size(224.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(218.dp).border(1.dp, AssistantGold.copy(alpha = .25f), CircleShape)
                .padding(12.dp).border(1.dp, AssistantGold.copy(alpha = .4f), CircleShape))
            Box(Modifier.size(174.dp).shadow(22.dp, CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF66502A), Color(0xFF211B12), Color(0xFF101014))), CircleShape)
                .border(2.dp, AssistantGold, CircleShape)
                .clickable { if (listening && mode == "لمسی") stopSession() else startAssistant() },
                contentAlignment = Alignment.Center) {
                Icon(if (listening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                    contentDescription = "شروع صحبت", tint = AssistantCream, modifier = Modifier.size(66.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(if (listening) "دارم گوش می‌دم..." else "برای صحبت، میکروفون رو لمس کن",
            color = AssistantCream, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(status, color = Color.White.copy(alpha = .62f), fontSize = 12.sp,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 7.dp))
        Spacer(Modifier.height(25.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = .06f)).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("لمسی", "مکالمه", "بدون لمس").forEach { item ->
                val selected = mode == item
                Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                    .background(if (selected) AssistantGold else Color.Transparent)
                    .clickable {
                        if (mode != item) stopSession()
                        mode = item
                        status = when (item) {
                            "لمسی" -> "برای هر فرمان، میکروفون رو لمس کن."
                            "مکالمه" -> "بعد از شروع، برای فرمان‌های بعدی هم گوش می‌دم."
                            else -> "تا وقتی این صفحه بازه، منتظر عبارت «تایم‌میت» می‌مونم."
                        }
                    }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text(item, color = if (selected) AssistantBlack else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181D))
            .border(1.dp, AssistantGold.copy(alpha = .35f), RoundedCornerShape(20.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("گفت‌وگوی ما", color = AssistantGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(if (recognized.isBlank()) "هنوز چیزی نگفتی..." else "تو گفتی: $recognized",
                color = Color.White.copy(alpha = .72f), fontSize = 13.sp)
            Text(reply, color = Color.White, fontSize = 14.sp, lineHeight = 22.sp)
        }
        Spacer(Modifier.height(18.dp))
        Text("می‌تونی از من بپرسی:", color = AssistantCream, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ساعت چنده؟", "کمکم کن", "سلام").forEach { sample ->
                Box(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = .07f))
                    .border(1.dp, Color.White.copy(alpha = .1f), RoundedCornerShape(13.dp))
                    .clickable { answer(sample) }.padding(vertical = 11.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center) {
                    Text(sample, color = Color.White.copy(alpha = .86f), fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text(if (offline) "تشخیص آفلاین فارسی در اولویت • صدای فارسی دستگاه"
            else "تشخیص گفتار از سرویس گوشی • صدای فارسی دستگاه",
            color = Color.White.copy(alpha = .42f), fontSize = 11.sp)
    }
}

private fun configurePersianVoice(engine: TextToSpeech): Boolean {
    val result = engine.setLanguage(Locale("fa", "IR"))
    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) return false
    val voices = engine.voices?.filter { it.locale.language == "fa" }.orEmpty()
    val voice = voices.firstOrNull {
        val name = it.name.lowercase(Locale.ROOT)
        (name.contains("female") || name.contains("woman") || name.contains("fem")) &&
            !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NETWORK_SYNTHESIS)
    } ?: voices.firstOrNull {
        !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NETWORK_SYNTHESIS)
    } ?: voices.firstOrNull()
    if (voice != null) engine.voice = voice
    engine.setSpeechRate(0.94f)
    return true
}


private fun parseVoiceAlarm(raw: String): Triple<Int, Int, String>? {
    val normalized = raw
        .replace('۰', '0').replace('۱', '1').replace('۲', '2').replace('۳', '3')
        .replace('۴', '4').replace('۵', '5').replace('۶', '6').replace('۷', '7')
        .replace('۸', '8').replace('۹', '9')
        .replace('٠', '0').replace('١', '1').replace('٢', '2').replace('٣', '3')
        .replace('٤', '4').replace('٥', '5').replace('٦', '6').replace('٧', '7')
        .replace('٨', '8').replace('٩', '9')
        .lowercase(Locale("fa", "IR"))
    val match = Regex("(?:ساعت\\s*)?(\\d{1,2})(?:[:٫.](\\d{1,2}))?\\s*(شب|صبح|بعد از ظهر|عصر)?")
        .find(normalized) ?: return null
    var hour = match.groupValues[1].toIntOrNull() ?: return null
    val minute = match.groupValues[2].takeIf { it.isNotBlank() }?.toIntOrNull() ?: 0
    val period = match.groupValues[3]
    if (hour !in 0..23 || minute !in 0..59) return null
    if (period == "شب" || period == "عصر" || period == "بعد از ظهر") {
        if (hour in 1..11) hour += 12
    } else if (period == "صبح" && hour == 12) {
        hour = 0
    }
    val label = Regex("برای\\s+(.+)$").find(normalized)?.groupValues?.get(1)
        ?.replace(Regex("[.!؟،]+$"), "")?.trim()
        ?.takeIf { it.isNotBlank() } ?: "بیدارباش صوتی"
    return Triple(hour, minute, label)
}

private fun normalizeAssistantText(value: String): String =
    normalizeAssistantDigits(value.lowercase(Locale("fa", "IR")))
        .replace("ي", "ی").replace("ك", "ک")
        .replace("‌", " ").replace(Regex("[،؛.!؟]+"), " ")
        .replace(Regex("\\s+"), " ").trim()

private fun normalizeAssistantDigits(value: String): String = value
    .replace('۰','0').replace('۱','1').replace('۲','2').replace('۳','3').replace('۴','4')
    .replace('۵','5').replace('۶','6').replace('۷','7').replace('۸','8').replace('۹','9')
    .replace('٠','0').replace('١','1').replace('٢','2').replace('٣','3').replace('٤','4')
    .replace('٥','5').replace('٦','6').replace('٧','7').replace('٨','8').replace('٩','9')

private fun parseVoiceDuration(raw: String): Long? {
    val s = normalizeAssistantText(raw)
    val words = mapOf(
        "یک" to 1L, "یه" to 1L, "دو" to 2L, "سه" to 3L, "چهار" to 4L,
        "پنج" to 5L, "شش" to 6L, "هفت" to 7L, "هشت" to 8L, "نه" to 9L,
        "ده" to 10L, "یازده" to 11L, "دوازده" to 12L, "سیزده" to 13L,
        "چهارده" to 14L, "پانزده" to 15L, "شانزده" to 16L, "هفده" to 17L,
        "هجده" to 18L, "نوزده" to 19L, "بیست" to 20L, "سی" to 30L,
        "چهل" to 40L, "پنجاه" to 50L, "شصت" to 60L
    )
    val unitMs = mapOf("ساعت" to 3_600_000L, "دقیقه" to 60_000L, "ثانیه" to 1_000L)
    var total = 0L
    var found = false
    val pattern = Regex("(\\d+|یک|یه|دو|سه|چهار|پنج|شش|هفت|هشت|نه|ده|یازده|دوازده|سیزده|چهارده|پانزده|شانزده|هفده|هجده|نوزده|بیست|سی|چهل|پنجاه|شصت)\\s*(ساعت|دقیقه|ثانیه)")
    for (match in pattern.findAll(s)) {
        val amount = match.groupValues[1].toLongOrNull() ?: words[match.groupValues[1]] ?: continue
        val unit = unitMs[match.groupValues[2]] ?: continue
        total += amount * unit
        found = true
    }
    return total.takeIf { found && it in 1_000L..86_400_000L }
}

private fun parseVoiceMedicine(raw: String): Triple<String,String,Int>? {
    val s = normalizeAssistantDigits(raw.lowercase(Locale("fa","IR")).replace("‌"," "))
    val intervalMatch = Regex("(?:هر|بعد از)\\s*(\\d+)\\s*(ساعت|دقیقه)").find(s) ?: return null
    val name = Regex("(?:داروی|دارو)\\s+(.+?)(?:،| مقدار| دوز| هر | بعد از )").find(s)?.groupValues?.get(1)?.trim()
        ?: return null
    val dose = Regex("(?:مقدار مصرف|مقدار|دوز)\\s*([^،]+)").find(s)?.groupValues?.get(1)?.trim()
        ?: return null
    val n = intervalMatch.groupValues[1].toIntOrNull() ?: return null
    val minutes = n * if(intervalMatch.groupValues[2]=="ساعت") 60 else 1
    if(name.isBlank() || dose.isBlank() || minutes !in 1..10080) return null
    return Triple(name,dose,minutes)
}

private fun extractWorldCity(raw: String): String? =
    Regex("(?:ساعت جهانی|ساعت شهر)\\s+(.+)$").find(raw.replace("‌"," "))?.groupValues?.get(1)?.trim()
        ?.takeIf { it.isNotBlank() && it.length <= 60 }
