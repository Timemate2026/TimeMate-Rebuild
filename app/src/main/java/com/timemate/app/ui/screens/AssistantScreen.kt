package com.timemate.app.ui.screens

import android.content.Intent
import android.speech.RecognizerIntent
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
import androidx.compose.material.icons.rounded.MicOff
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
import android.Manifest
import android.content.pm.PackageManager
import java.util.Locale

private val AssistantGold = Color(0xFFD8B56A)
private val AssistantCream = Color(0xFFFFE6A6)
private val AssistantBlack = Color(0xFF090A0D)

@Composable
fun AssistantScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var selectedMode by remember { mutableStateOf("لمسی") }
    var recognizedText by remember { mutableStateOf("") }
    var replyText by remember { mutableStateOf("سلام! من همراه صوتی TimeMate هستم. چه کاری برات انجام بدم؟") }
    var listening by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("fa", "IR")
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            tts = null
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        listening = false
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                recognizedText = spoken
                replyText = when {
                    spoken.contains("سلام") -> "سلام عزیزم! خوشحالم که صدات رو می‌شنوم."
                    spoken.contains("ساعت") -> "حتماً! برای اعلام ساعت، بخش ساعت TimeMate رو هم می‌تونیم به فرمان صوتی وصل کنیم."
                    spoken.contains("کمک") -> "من اینجام تا در کارهای روزمره TimeMate کمکت کنم."
                    else -> "صدات رو شنیدم: «$spoken». فعلاً دارم قابلیت‌های فرمان صوتی رو مرحله‌به‌مرحله یاد می‌گیرم."
                }
                tts?.speak(replyText, TextToSpeech.QUEUE_FLUSH, null, "timemate_assistant_reply")
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "دارم گوش می‌دم...")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            listening = true
            runCatching { speechLauncher.launch(intent) }.onFailure {
                listening = false
                replyText = "سرویس تشخیص گفتار روی این گوشی در دسترس نیست."
            }
        } else {
            replyText = "برای شنیدن فرمانت، اجازه دسترسی به میکروفون لازمه."
        }
    }

    fun startListening() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "دارم گوش می‌دم...")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            listening = true
            runCatching { speechLauncher.launch(intent) }.onFailure {
                listening = false
                replyText = "سرویس تشخیص گفتار روی این گوشی در دسترس نیست."
            }
        } else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF202126), AssistantBlack, Color(0xFF030304)))
        ).padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = .08f))
                .clickable(onClick = onBack), contentAlignment = Alignment.Center) {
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
                .clickable { startListening() }, contentAlignment = Alignment.Center) {
                Icon(
                    if (listening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                    contentDescription = "شروع صحبت",
                    tint = AssistantCream,
                    modifier = Modifier.size(66.dp)
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            if (listening) "دارم گوش می‌دم..." else "برای صحبت، میکروفون رو لمس کن",
            color = AssistantCream, fontSize = 17.sp, fontWeight = FontWeight.SemiBold
        )
        Text(
            if (listening) "فرمانت رو با صدای واضح بگو" else "من آماده‌ام کمکت کنم",
            color = Color.White.copy(alpha = .62f), fontSize = 13.sp,
            modifier = Modifier.padding(top = 7.dp)
        )

        Spacer(Modifier.height(25.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = .06f)).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("لمسی", "مکالمه", "بدون لمس").forEach { mode ->
                val active = selectedMode == mode
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                        .background(if (active) AssistantGold else Color.Transparent)
                        .clickable { selectedMode = mode }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(mode, color = if (active) AssistantBlack else Color.White,
                        fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF17181D)).border(1.dp, AssistantGold.copy(alpha = .35f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("گفت‌وگوی ما", color = AssistantGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(if (recognizedText.isBlank()) "هنوز چیزی نگفتی..." else "تو گفتی: $recognizedText",
                color = Color.White.copy(alpha = .72f), fontSize = 13.sp)
            Text(replyText, color = Color.White, fontSize = 14.sp, lineHeight = 22.sp)
        }

        Spacer(Modifier.height(18.dp))
        Text("می‌تونی از من بپرسی:", color = AssistantCream, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ساعت چنده؟", "کمکم کن", "سلام").forEach { sample ->
                Box(Modifier.weight(1f).clip(RoundedCornerShape(13.dp))
                    .background(Color.White.copy(alpha = .07f)).border(1.dp, Color.White.copy(alpha = .1f), RoundedCornerShape(13.dp))
                    .clickable { recognizedText = sample; replyText = "برای گفتن این فرمان، می‌تونی میکروفون رو لمس کنی." }
                    .padding(vertical = 11.dp, horizontal = 4.dp), contentAlignment = Alignment.Center) {
                    Text(sample, color = Color.White.copy(alpha = .86f), fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text("صدای فارسی دستگاه • لحن دوستانه", color = Color.White.copy(alpha = .42f), fontSize = 11.sp)
    }
}
