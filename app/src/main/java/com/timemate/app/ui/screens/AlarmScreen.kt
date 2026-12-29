package com.timemate.app.ui.screens

import android.media.MediaPlayer
import android.net.Uri
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.timemate.app.data.Alarm
import com.timemate.app.alarm.AlarmScheduler
import com.timemate.app.ui.theme.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private val Gold = Color(0xFFB89453)
private val Ink = Color(0xFF202127)
private val Muted = Color(0xFF85858D)
private val Line = Color(0xFF25252A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var alarms by remember { mutableStateOf(emptyList<Alarm>()) }
    var editorOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Alarm?>(null) }
    var draftTone by remember { mutableStateOf("default") }
    var draftToneTitle by remember { mutableStateOf("صدای پیش‌فرض") }
    var musicPickerOpen by remember { mutableStateOf(false) }
    var managingMusic by remember { mutableStateOf(false) }
    var selectedForDelete by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun persist(list: List<Alarm>) {
        val array = JSONArray()
        list.forEach { a ->
            array.put(JSONObject().apply {
                put("id", a.id); put("hour", a.hour); put("minute", a.minute)
                put("days", JSONArray().apply { a.days.forEach { put(it) } })
                put("enabled", a.isEnabled); put("label", a.label)
                put("tone", a.tone); put("toneTitle", a.toneTitle)
                put("volume", a.volume); put("fade", a.fadeIn); put("vibrate", a.vibrate); put("snooze", a.snoozeMinutes)
            })
        }
        val prefs = context.getSharedPreferences("timemate_alarms", 0)
        val old = runCatching { JSONArray(prefs.getString("items", "[]") ?: "[]") }.getOrNull()
        if (old != null) for (i in 0 until old.length()) {
            val oldId = old.optJSONObject(i)?.optLong("id") ?: continue
            if (list.none { it.id == oldId }) AlarmScheduler.cancel(context, oldId)
        }
        prefs.edit().putString("items", array.toString()).apply()
        list.forEach { a ->
            if (a.isEnabled) AlarmScheduler.schedule(context, a.id, a.hour, a.minute, a.days, a.label,
                a.tone, a.toneTitle, a.volume, a.fadeIn, a.vibrate, a.snoozeMinutes)
            else AlarmScheduler.cancel(context, a.id)
        }
    }

    LaunchedEffect(Unit) {
        val raw = context.getSharedPreferences("timemate_alarms", 0).getString("items", null)
        if (!raw.isNullOrBlank()) runCatching {
            val arr = JSONArray(raw)
            val loaded = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val d = o.optJSONArray("days") ?: JSONArray()
                Alarm(
                    id = o.optLong("id", System.currentTimeMillis() + i),
                    hour = o.optInt("hour", 7), minute = o.optInt("minute", 0),
                    days = List(7) { d.optBoolean(it, false) }, isEnabled = o.optBoolean("enabled", true),
                    label = o.optString("label", "هشدار"), tone = o.optString("tone", "default"),
                    toneTitle = o.optString("toneTitle", "صدای پیش‌فرض"),
                    volume = o.optInt("volume", 80), fadeIn = o.optBoolean("fade", true),
                    vibrate = o.optBoolean("vibrate", true), snoozeMinutes = o.optInt("snooze", 5)
                )
            }
            alarms = loaded
            loaded.filter { it.isEnabled }.forEach { a ->
                AlarmScheduler.schedule(context, a.id, a.hour, a.minute, a.days, a.label,
                    a.tone, a.toneTitle, a.volume, a.fadeIn, a.vibrate, a.snoozeMinutes)
            }
        }
    }

    BackHandler(editorOpen || musicPickerOpen || managingMusic) {
        when {
            musicPickerOpen -> musicPickerOpen = false
            managingMusic -> { managingMusic = false; selectedForDelete = emptySet() }
            editorOpen -> { editorOpen = false; editing = null }
        }
    }

    Scaffold(
        containerColor = BackgroundLight,
        floatingActionButton = {
            androidx.compose.material3.FloatingActionButton(
                onClick = { editing = null; draftTone = "default"; draftToneTitle = "صدای پیش‌فرض"; editorOpen = true },
                shape = CircleShape, containerColor = Ink, contentColor = Color.White,
                modifier = Modifier.size(68.dp)
            ) { Icon(Icons.Rounded.Add, contentDescription = "افزودن آلارم", modifier = Modifier.size(34.dp)) }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().background(BackgroundLight).padding(padding)
                .padding(horizontal = 22.dp)
        ) {
            Spacer(Modifier.height(34.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val transition = rememberInfiniteTransition(label = "alarmBell")
                val tilt by transition.animateFloat(
                    initialValue = -9f, targetValue = 9f,
                    animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "bellTilt"
                )
                Text("⏰", fontSize = 31.sp, modifier = Modifier.rotate(tilt))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("بیدارباش", fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                    Text("زمان بیدار شدنت را هوشمندانه تنظیم کن", fontSize = 12.sp, color = Muted)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "بازگشت", tint = Ink) }
            }
            Spacer(Modifier.height(26.dp))
            if (alarms.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(bottom = 74.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(112.dp).border(1.5.dp, Gold, CircleShape)
                                .background(Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text("🔔", fontSize = 48.sp) }
                        Spacer(Modifier.height(22.dp))
                        Text("هیچ آلارمی ثبت نشده", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(8.dp))
                        Text("برای ساخت اولین هشدار، دکمه + را لمس کن", fontSize = 13.sp, color = Muted)
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("آلارم‌های من", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.weight(1f))
                    Text("${alarms.size} مورد", color = Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(Modifier.height(14.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(13.dp),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    items(alarms, key = { it.id }) { alarm ->
                        AlarmLuxuryCard(
                            alarm = alarm,
                            onToggle = {
                                alarms = alarms.map { if (it.id == alarm.id) it.copy(isEnabled = !it.isEnabled) else it }
                                persist(alarms)
                            },
                            onEdit = { editing = alarm; draftTone = alarm.tone; draftToneTitle = alarm.toneTitle; editorOpen = true },
                            onDelete = {
                                alarms = alarms.filterNot { it.id == alarm.id }; persist(alarms)
                            }
                        )
                    }
                }
            }
        }
    }

    if (editorOpen) {
        AlarmEditor(
            initial = editing,
            onCancel = { editorOpen = false; editing = null },
            selectedTone = draftTone,
            selectedToneTitle = draftToneTitle,
            onChooseTone = { musicPickerOpen = true },
            onSave = { item ->
                alarms = if (alarms.any { it.id == item.id }) alarms.map { if (it.id == item.id) item else it } else alarms + item
                persist(alarms)
                editorOpen = false; editing = null
            }
        )
    }

    if (musicPickerOpen) {
        MusicPicker(
            currentTone = draftTone,
            currentTitle = draftToneTitle,
            onClose = { musicPickerOpen = false },
            onSelect = { tone, title ->
                draftTone = tone; draftToneTitle = title
                musicPickerOpen = false
            }
        )
    }
}

@Composable
private fun AlarmLuxuryCard(alarm: Alarm, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(22.dp))
            .border(1.5.dp, Line, RoundedCornerShape(22.dp)).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(alarm.label, fontSize = 14.sp, color = Muted, fontWeight = FontWeight.SemiBold)
            }
            Switch(checked = alarm.isEnabled, onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Gold))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEachIndexed { index, day ->
                val active = alarm.days[index]
                Box(Modifier.weight(1f).height(32.dp)
                    .background(if (active) Gold.copy(alpha = .15f) else Color(0xFFF4F4F5), RoundedCornerShape(10.dp))
                    .border(1.dp, if (active) Gold else Color(0xFFE7E7E9), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center) {
                    Text(day, fontWeight = FontWeight.Bold, color = if (active) Gold else Muted, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("♫ ${alarm.toneTitle}", color = Muted, fontSize = 11.sp, modifier = Modifier.weight(1f), maxLines = 1)
            TextButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, null, tint = Gold, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(4.dp)); Text("ویرایش", color = Gold) }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, "حذف", tint = Muted) }
        }
    }
}

@Composable
private fun AlarmEditor(initial: Alarm?, selectedTone: String, selectedToneTitle: String, onCancel: () -> Unit, onChooseTone: () -> Unit, onSave: (Alarm) -> Unit) {
    var label by remember(initial?.id) { mutableStateOf(initial?.label ?: "هشدار") }
    var labelFocusedOnce by remember(initial?.id) { mutableStateOf(false) }
    var hour by remember(initial?.id) { mutableIntStateOf(initial?.hour ?: 7) }
    var minute by remember(initial?.id) { mutableIntStateOf(initial?.minute ?: 0) }
    var days by remember(initial?.id) { mutableStateOf(initial?.days ?: List(7) { false }) }
    var volume by remember(initial?.id) { mutableFloatStateOf((initial?.volume ?: 80).toFloat()) }
    var fade by remember(initial?.id) { mutableStateOf(initial?.fadeIn ?: true) }
    var vibrate by remember(initial?.id) { mutableStateOf(initial?.vibrate ?: true) }
    var snoozeMinutes by remember(initial?.id) { mutableIntStateOf(initial?.snoozeMinutes ?: 5) }
        Dialog(onDismissRequest = onCancel) {
        Surface(Modifier.fillMaxWidth().heightIn(max = 690.dp), shape = RoundedCornerShape(26.dp), color = Color(0xFFFCFCFD), border = BorderStroke(1.dp, Gold)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (initial == null) "تنظیم آلارم جدید" else "ویرایش آلارم", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink, modifier = Modifier.weight(1f))
                    IconButton(onClick = onCancel) { Icon(Icons.Rounded.Close, "بستن", tint = Muted) }
                }
                Spacer(Modifier.height(12.dp))
                Text("نام هشدار", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = label, onValueChange = { label = it }, singleLine = true, placeholder = { Text("هشدار") }, modifier = Modifier.fillMaxWidth().onFocusChanged { state -> if (initial == null && state.isFocused && !labelFocusedOnce) { label = ""; labelFocusedOnce = true } }, shape = RoundedCornerShape(14.dp))
                Spacer(Modifier.height(18.dp))
                Text("زمان بیدارباش", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    ScrollNumberPicker(hour, 0..23, { hour = it }, "ساعت")
                    Text(":", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = Gold, modifier = Modifier.padding(horizontal = 14.dp))
                    ScrollNumberPicker(minute, 0..59, { minute = it }, "دقیقه")
                }
                Spacer(Modifier.height(18.dp))
                Text("تکرار در روزهای هفته", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(9.dp))
                val names = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    names.forEachIndexed { i, name ->
                        val chosen = days[i]
                        Column(Modifier.weight(1f).clickable { days = days.toMutableList().also { it[i] = !it[i] } },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().height(39.dp)
                                .background(if (chosen) Ink else Color.White, RoundedCornerShape(10.dp))
                                .border(1.dp, if (chosen) Gold else Color(0xFFD8D8DB), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center) {
                                Text(name.take(1), fontWeight = FontWeight.Bold, color = if (chosen) Gold else Muted)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text("برای تکرار، یک یا چند روز را انتخاب کن؛ بدون انتخاب روز، فقط یک‌بار زنگ می‌زند.", color = Muted, fontSize = 10.sp)
                Spacer(Modifier.height(18.dp))
                Text("آهنگ هشدار", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(7.dp))
                Row(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(14.dp)).border(1.dp, Color(0xFFE1E1E3), RoundedCornerShape(14.dp)).clickable { onChooseTone() }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MusicNote, null, tint = Gold)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(selectedToneTitle, color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("پیش‌فرض، آهنگ‌های برنامه یا حافظه گوشی", color = Muted, fontSize = 10.sp)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = Muted)
                }
                Spacer(Modifier.height(17.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("بلندی صدا", fontWeight = FontWeight.Bold, color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text("${volume.toInt()}٪", fontWeight = FontWeight.ExtraBold, color = Gold, fontSize = 16.sp)
                }
                Slider(value = volume, onValueChange = { volume = it }, valueRange = 0f..100f, colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("افزایش تدریجی صدا", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("رسیدن به حجم انتخابی طی ۱ دقیقه", color = Muted, fontSize = 10.sp)
                    }
                    Switch(checked = fade, onCheckedChange = { fade = it }, colors = SwitchDefaults.colors(checkedTrackColor = Gold))
                }
                Spacer(Modifier.height(14.dp))
                Text("مدت تعویق (Snooze)", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("اگر آلارم را به تعویق بیندازی، دوباره پس از این مدت زنگ می‌زند.", color = Muted, fontSize = 10.sp)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(3, 5, 10, 15).forEach { mins ->
                        Box(Modifier.weight(1f).background(if (snoozeMinutes == mins) Ink else Color.White, RoundedCornerShape(11.dp))
                            .border(1.dp, if (snoozeMinutes == mins) Gold else Color(0xFFD8D8DB), RoundedCornerShape(11.dp))
                            .clickable { snoozeMinutes = mins }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text("$mins دقیقه", color = if (snoozeMinutes == mins) Color.White else Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Divider(color = Color(0xFFEAEAEA))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("لرزش گوشی", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("همراه با صدای آلارم", color = Muted, fontSize = 10.sp)
                    }
                    Switch(checked = vibrate, onCheckedChange = { vibrate = it }, colors = SwitchDefaults.colors(checkedTrackColor = Gold))
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Ink)) { Text("انصراف", color = Ink) }
                    Button(onClick = {
                        onSave(Alarm(id = initial?.id ?: System.currentTimeMillis(), hour = hour, minute = minute, days = days, isEnabled = true, label = label.ifBlank { "هشدار" }, tone = selectedTone, toneTitle = selectedToneTitle, volume = volume.toInt(), fadeIn = fade, vibrate = vibrate, snoozeMinutes = snoozeMinutes))
                    }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp), colors = ButtonDefaults.buttonColors(containerColor = Ink)) { Text("ثبت آلارم", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun ScrollNumberPicker(value: Int, range: IntRange, onChange: (Int) -> Unit, title: String) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = value)
    LaunchedEffect(value) { if (state.firstVisibleItemIndex != value) state.animateScrollToItem(value) }
    LaunchedEffect(state.firstVisibleItemIndex) { onChange(state.firstVisibleItemIndex.coerceIn(range)) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Box(Modifier.width(72.dp).height(2.dp).background(Gold, RoundedCornerShape(2.dp)))
        LazyColumn(state = state, modifier = Modifier.width(78.dp).height(132.dp), horizontalAlignment = Alignment.CenterHorizontally, contentPadding = PaddingValues(vertical = 38.dp)) {
            items(range.count()) { index ->
                val number = range.first + index
                Text(String.format(Locale.US, "%02d", number), modifier = Modifier.height(56.dp).wrapContentHeight(Alignment.CenterVertically).clickable { onChange(number) },
                    fontSize = if (number == value) 31.sp else 20.sp,
                    fontWeight = if (number == value) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (number == value) Ink else Color(0xFFB8B8BD))
            }
        }
        Box(Modifier.width(72.dp).height(2.dp).background(Gold, RoundedCornerShape(2.dp)))
    }
}

@Composable
private fun MusicPicker(currentTone: String, currentTitle: String, onClose: () -> Unit, onSelect: (String, String) -> Unit) {
    val context = LocalContext.current
    var category by remember { mutableIntStateOf(0) }
    var previewing by remember { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf(false) }
    var chosenTone by remember { mutableStateOf(currentTone) }
    var chosenTitle by remember { mutableStateOf(currentTitle) }
    var manage by remember { mutableStateOf(false) }
    var selectedDelete by remember { mutableStateOf(setOf<String>()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    val prefs = remember { context.getSharedPreferences("timemate_music", 0) }
    val customNames = remember { mutableStateListOf<String>().apply { addAll(prefs.getStringSet("custom_names", emptySet()) ?: emptySet()) } }
    val customUris = remember { mutableStateMapOf<String, String>().apply {
        (prefs.getStringSet("custom_pairs", emptySet()) ?: emptySet()).forEach { pair -> val p = pair.split("|", limit = 2); if (p.size == 2) put(p[0], p[1]) }
    } }
    val phonePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val name = "آهنگ گوشی ${customNames.size + 1}"
            customNames.add(name); customUris[name] = uri.toString()
            prefs.edit().putStringSet("custom_names", customNames.toSet())
                .putStringSet("custom_pairs", customUris.map { "${it.key}|${it.value}" }.toSet()).apply()
            category = 2; chosenTone = uri.toString(); chosenTitle = name
        }
    }
    fun stopPreview() {
        runCatching { player?.stop(); player?.release() }
        player = null; playing = false; previewing = null
    }
    BackHandler { if (playing) stopPreview() else if (manage) { manage = false; selectedDelete = emptySet() } else onClose() }
    DisposableEffect(Unit) { onDispose { stopPreview() } }

    Dialog(onDismissRequest = { stopPreview(); onClose() }) {
        Surface(Modifier.fillMaxWidth().heightIn(min = 260.dp, max = 620.dp), shape = RoundedCornerShape(25.dp), color = Color(0xFFFCFCFD), border = BorderStroke(1.dp, Gold)) {
            Column(Modifier.fillMaxWidth().heightIn(min = 260.dp, max = 620.dp).padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (manage) "مدیریت آهنگ‌ها" else "انتخاب آهنگ هشدار", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink, modifier = Modifier.weight(1f))
                    if (!manage) TextButton(onClick = { manage = true; stopPreview() }) { Text("مدیریت", color = Gold, fontSize = 12.sp) }
                    IconButton(onClick = { stopPreview(); onClose() }) { Icon(Icons.Rounded.Close, null, tint = Muted) }
                }
                if (!manage) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("پیش‌فرض", "آهنگ‌های برنامه", "گوشی").forEachIndexed { i, title ->
                            Box(Modifier.weight(1f).background(if (category == i) Ink else Color(0xFFF0F0F1), RoundedCornerShape(10.dp)).clickable { category = i }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(title, color = if (category == i) Color.White else Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    when (category) {
                        0 -> MusicRow("صدای پیش‌فرض", "default", chosenTone, onPreview = { key ->
                            stopPreview()
                            val p = MediaPlayer.create(context, android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI)
                            player = p; previewing = key; playing = p != null
                            p?.setOnCompletionListener { stopPreview() }; p?.start()
                        }, onChoose = { chosenTone = "default"; chosenTitle = "صدای پیش‌فرض" })
                        1 -> {
                            val files = remember { context.assets.list("alarm_sounds")?.filter { it.endsWith(".mp3", true) || it.endsWith(".wav", true) || it.endsWith(".ogg", true) || it.endsWith(".m4a", true) } ?: emptyList() }
                            if (files.isEmpty()) Text("فعلاً آهنگی در بسته برنامه پیدا نشد.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                            files.forEach { file ->
                                MusicRow(file.substringBeforeLast('.'), "asset:$file", chosenTone, onPreview = { key ->
                                    stopPreview()
                                    runCatching {
                                        val afd = context.assets.openFd("alarm_sounds/$file")
                                        val p = MediaPlayer()
                                        p.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length); afd.close()
                                        p.prepare(); player = p; previewing = key; playing = true
                                        p.setOnCompletionListener { stopPreview() }; p.start()
                                    }
                                }, onChoose = { chosenTone = "asset:$file"; chosenTitle = file.substringBeforeLast('.') })
                            }
                        }
                        else -> {
                            Button(onClick = { phonePicker.launch(arrayOf("audio/*")) }, colors = ButtonDefaults.buttonColors(containerColor = Ink), modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.FolderOpen, null); Spacer(Modifier.width(7.dp)); Text("انتخاب آهنگ از گوشی") }
                            customNames.forEach { name ->
                                val uri = customUris[name] ?: ""
                                MusicRow(name, uri, chosenTone, onPreview = { key ->
                                    stopPreview()
                                    runCatching {
                                        val p = MediaPlayer.create(context, Uri.parse(uri))
                                        player = p; previewing = key; playing = p != null
                                        p?.setOnCompletionListener { stopPreview() }; p?.start()
                                    }
                                }, onChoose = { chosenTone = uri; chosenTitle = name })
                            }
                        }
                    }
                    }
                    Button(onClick = { stopPreview(); onSelect(chosenTone, chosenTitle) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Ink), shape = RoundedCornerShape(13.dp)) { Text("تأیید آهنگ", color = Color.White, fontWeight = FontWeight.Bold) }
                } else {
                    Text("آهنگ‌های اضافه‌شده از گوشی را برای حذف انتخاب کن.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 10.dp))
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    customNames.forEach { name ->
                        Row(Modifier.fillMaxWidth().clickable { selectedDelete = if (name in selectedDelete) selectedDelete - name else selectedDelete + name }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = name in selectedDelete, onCheckedChange = { selectedDelete = if (it) selectedDelete + name else selectedDelete - name })
                            Text(name, color = Ink, modifier = Modifier.weight(1f), fontSize = 13.sp)
                        }
                    }
                    }
                    Button(onClick = { showDeleteConfirm = true }, enabled = selectedDelete.isNotEmpty(), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9D3434))) { Text("حذف موارد انتخاب‌شده") }
                    if (showDeleteConfirm) AlertDialog(
                        onDismissRequest = { showDeleteConfirm = false },
                        title = { Text("حذف آهنگ‌ها؟") },
                        text = { Text("فقط از فهرست TimeMate حذف می‌شوند؛ فایل اصلی گوشی پاک نمی‌شود.") },
                        confirmButton = { TextButton(onClick = {
                            customNames.removeAll(selectedDelete)
                            selectedDelete.forEach { customUris.remove(it) }
                            prefs.edit().putStringSet("custom_names", customNames.toSet()).putStringSet("custom_pairs", customUris.map { "${it.key}|${it.value}" }.toSet()).apply()
                            selectedDelete = emptySet(); showDeleteConfirm = false; manage = false
                        }) { Text("حذف", color = Color(0xFF9D3434)) } },
                        dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("انصراف") } }
                    )
                }
            }
        }
    }
}

@Composable
private fun MusicRow(title: String, key: String, selected: String, onPreview: (String) -> Unit, onChoose: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).background(Color.White, RoundedCornerShape(12.dp)).border(1.dp, if (selected == key) Gold else Color(0xFFE7E7E9), RoundedCornerShape(12.dp)).padding(horizontal = 9.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onPreview(key) }) { Icon(Icons.Rounded.PlayArrow, "پخش آزمایشی", tint = Gold) }
        Text(title, color = Ink, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1)
        if (selected == key) Icon(Icons.Rounded.CheckCircle, "انتخاب‌شده", tint = Gold)
        else TextButton(onClick = onChoose) { Text("انتخاب", color = Ink, fontSize = 11.sp) }
    }
}
