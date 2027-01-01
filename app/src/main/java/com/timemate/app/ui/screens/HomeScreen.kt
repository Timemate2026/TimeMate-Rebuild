package com.timemate.app.ui.screens

import androidx.compose.foundation.Image
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.json.JSONArray
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.timemate.app.R
import com.timemate.app.ui.components.DigitalClock
import com.timemate.app.ui.components.NeoCard
import com.timemate.app.ui.theme.BackgroundLight
import com.timemate.app.ui.theme.PrimaryBlue
import com.timemate.app.ui.theme.TextPrimary

private data class PaletteChoice(val colors: List<Int>, val label: String)

private fun buildHomePalette(): List<PaletteChoice> {
    val solids = listOf(0xFFF7F5F0,0xFFF1E6D2,0xFFE7EEF2,0xFFE6EFE8,0xFFF2E5E5,0xFFECE7F4,0xFFE9E3D8,0xFFDCE3E8,0xFFD8D0C2,0xFFC9D8D0,0xFFD7D2E5,0xFFE8D2B8,0xFFFFE0B2,0xFFFFCCBC,0xFFFFF9C4,0xFFC8E6C9,0xFFB2DFDB,0xFFBBDEFB,0xFFD1C4E9,0xFFF8BBD0).map { it.toInt() }
    val result = solids.map { PaletteChoice(listOf(it), "رنگ ساده") }.toMutableList()
    val base = listOf(0xFFEF9A9A,0xFFF48FB1,0xFFCE93D8,0xFFB39DDB,0xFF9FA8DA,0xFF90CAF9,0xFF81D4FA,0xFF80DEEA,0xFF80CBC4,0xFFA5D6A7,0xFFC5E1A5,0xFFE6EE9C,0xFFFFF59D,0xFFFFE082,0xFFFFCC80,0xFFFFAB91,0xFFBCAAA4,0xFFB0BEC5,0xFF78909C,0xFF8D6E63).map { it.toInt() }
    for (i in 0 until 30) result += PaletteChoice(listOf(base[i % 20],base[(i * 7 + 9) % 20]), "گرادینت دو رنگی")
    for (i in 0 until 30) result += PaletteChoice(listOf(base[i % 20],base[(i * 5 + 3) % 20],base[(i * 9 + 11) % 20]), "گرادینت سه رنگی")
    for (i in 0 until 20) result += PaletteChoice(listOf(base[i % 20],base[(i * 3 + 4) % 20],base[(i * 7 + 8) % 20],base[(i * 11 + 13) % 20]), "گرادینت چهار رنگی")
    return result
}

private fun paletteBrush(choice: PaletteChoice, index: Int): Brush {
    if (choice.colors.size == 1) return Brush.linearGradient(listOf(Color(choice.colors[0]),Color(choice.colors[0])))
    val n = choice.colors.size
    val stops = choice.colors.mapIndexed { i, color ->
        val pos = when (n) {
            2 -> if (index % 2 == 0) 0.19f else 0.73f
            3 -> listOf(0f,if (index % 2 == 0) 0.23f else 0.69f,1f)[i]
            else -> listOf(0f,if (index % 2 == 0) 0.14f else 0.36f,if (index % 3 == 0) 0.82f else 0.61f,1f)[i]
        }
        (if (i == n-1) 1f else pos) to Color(color)
    }.toTypedArray()
    val inf = Float.POSITIVE_INFINITY
    val (start,end) = when(index % 4) {
        0 -> androidx.compose.ui.geometry.Offset(0f,0f) to androidx.compose.ui.geometry.Offset(inf,inf)
        1 -> androidx.compose.ui.geometry.Offset(0f,inf) to androidx.compose.ui.geometry.Offset(inf,0f)
        2 -> androidx.compose.ui.geometry.Offset(inf,0f) to androidx.compose.ui.geometry.Offset(0f,inf)
        else -> androidx.compose.ui.geometry.Offset(0f,inf) to androidx.compose.ui.geometry.Offset(inf,inf)
    }
    return Brush.linearGradient(colorStops=stops,start=start,end=end)
}

data class HomeItem(
    val title: String,
    val iconRes: Int,
    val route: String
)

@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val appearancePrefs = remember(context) { context.getSharedPreferences("timemate_home_appearance", 0) }
    var backgroundColor by remember { mutableIntStateOf(appearancePrefs.getInt("background_color", 0xFFE0E5EC.toInt())) }
    var backgroundImageUri by remember { mutableStateOf(appearancePrefs.getString("background_image", null)?.let(Uri::parse)) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showThemeChoices by remember { mutableStateOf(false) }
    var showPalette by remember { mutableStateOf(false) }
    var pendingColor by remember { mutableIntStateOf(backgroundColor) }
    var backgroundGradientColors by remember { mutableStateOf(appearancePrefs.getString("background_gradient", "")!!.split(",").mapNotNull { it.toIntOrNull() }) }
    var pendingGradientColors by remember { mutableStateOf<List<Int>>(emptyList()) }
    var pendingImage by remember { mutableStateOf<Uri?>(null) }
    var showConfirmation by remember { mutableStateOf(false) }
    var pendingDefault by remember { mutableStateOf(false) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            pendingImage = uri
            pendingDefault = false
            showConfirmation = true
        }
    }
    val backgroundBitmap = remember(backgroundImageUri) {
        backgroundImageUri?.let { uri -> runCatching { context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull() }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val alarmPrefs = remember(context) { context.getSharedPreferences("timemate_alarms", 0) }
    var activeAlarmCount by remember { mutableIntStateOf(0) }
    var activeReminderCount by remember { mutableIntStateOf(0) }
    var activeMedicineCount by remember { mutableIntStateOf(0) }
    val medicinePrefs = remember(context) { context.getSharedPreferences("timemate_medicine_v1", 0) }
    val reminderPrefs = remember(context) { context.getSharedPreferences("timemate_reminders", 0) }
    fun refreshActiveAlarms() {
        val raw = alarmPrefs.getString("items", "[]") ?: "[]"
        activeAlarmCount = runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).count { array.optJSONObject(it)?.optBoolean("enabled", true) == true }
        }.getOrDefault(0)
    }
    fun refreshActiveReminders() {
        val raw = reminderPrefs.getString("items", "[]") ?: "[]"
        activeReminderCount = runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).count { array.optJSONObject(it)?.optBoolean("enabled", true) == true }
        }.getOrDefault(0)
    }
    fun refreshActiveMedicines() {
        val raw = medicinePrefs.getString("items", "[]") ?: "[]"
        activeMedicineCount = runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).count { array.optJSONObject(it)?.optBoolean("enabled", true) == true }
        }.getOrDefault(0)
    }
    DisposableEffect(lifecycleOwner, alarmPrefs, reminderPrefs, medicinePrefs) {
        refreshActiveAlarms()
        refreshActiveReminders()
        refreshActiveMedicines()
        val alarmListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "items") refreshActiveAlarms()
        }
        val reminderListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "items") refreshActiveReminders()
        }
        alarmPrefs.registerOnSharedPreferenceChangeListener(alarmListener)
        reminderPrefs.registerOnSharedPreferenceChangeListener(reminderListener)
        val medicineListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "items") refreshActiveMedicines()
        }
        medicinePrefs.registerOnSharedPreferenceChangeListener(medicineListener)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshActiveAlarms()
                refreshActiveReminders()
                refreshActiveMedicines()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            alarmPrefs.unregisterOnSharedPreferenceChangeListener(alarmListener)
            reminderPrefs.unregisterOnSharedPreferenceChangeListener(reminderListener)
            medicinePrefs.unregisterOnSharedPreferenceChangeListener(medicineListener)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val items = listOf(
        HomeItem("بیدارباش", R.drawable.home_alarm, "alarm"),
        HomeItem("یادآور", R.drawable.home_reminder, "reminder"),
        HomeItem("یادآور دارو", R.drawable.home_medicine, "medicine"),
        HomeItem("کرنومتر", R.drawable.home_stopwatch, "stopwatch"),
        HomeItem("ساعت جهانی", R.drawable.home_worldclock, "worldclock"),
        HomeItem("دستیار صوتی", R.drawable.home_assistant, "assistant")
    )

    val homeBackgroundBrush = if (backgroundGradientColors.isNotEmpty()) Brush.linearGradient(backgroundGradientColors.map { Color(it) }) else Brush.linearGradient(listOf(Color(backgroundColor), Color(backgroundColor)))
    Box(modifier = Modifier.fillMaxSize().background(homeBackgroundBrush)) {
        if (backgroundBitmap != null) Image(bitmap = backgroundBitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)
        ) {
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(13.dp, RoundedCornerShape(17.dp), clip = false)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFFFFDF7), Color(0xFFE7D8B8), Color(0xFFB99A62))
                        ),
                        RoundedCornerShape(17.dp)
                    )
                    .border(1.dp, Color(0xFFB99A62), RoundedCornerShape(17.dp))
                    .padding(4.dp)
                    .graphicsLayer {
                        rotationY = -9f
                        rotationX = 5f
                        cameraDistance = 18f * density
                        shadowElevation = 9.dp.toPx()
                        shape = RoundedCornerShape(13.dp)
                        clip = true
                    }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.timemate_launcher),
                    contentDescription = "TimeMate",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = "TimeMate",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            Box {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "منوی اصلی",
                    tint = Color(0xFF171717),
                    modifier = Modifier.size(34.dp).clickable { menuExpanded = true }
                )
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("تغییر تم برنامه", fontWeight = FontWeight.SemiBold) },
                        onClick = { menuExpanded = false; showThemeChoices = true }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .wrapContentWidth()
                .offset(x = (-38).dp)
        ) {
            DigitalClock()
        }
        Spacer(modifier = Modifier.height(24.dp))

        // Anchor all six cards near the bottom edge of the screen.
        Spacer(modifier = Modifier.weight(1f))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            userScrollEnabled = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(460.dp)
                .padding(bottom = 38.dp)
        ) {
            items(items) { item ->
                val cardInteraction = remember { MutableInteractionSource() }
                val isCardPressed by cardInteraction.collectIsPressedAsState()
                val iconScale by animateFloatAsState(
                    targetValue = if (isCardPressed) 0.93f else 1f,
                    animationSpec = tween(durationMillis = 130),
                    label = "homeIconPressScale"
                )
                HomeMenuCard(
                    modifier = Modifier.fillMaxWidth().height(130.dp),
                    interactionSource = cardInteraction,
                    onClick = { onNavigate(item.route) }
                ) {
                    Box(Modifier.fillMaxSize()) {
                    val badgeCount = when (item.route) {
                        "alarm" -> activeAlarmCount
                        "reminder" -> activeReminderCount
                        "medicine" -> activeMedicineCount
                        else -> 0
                    }
                    if (badgeCount > 0) {
                        val badgeBackground = when (item.route) {
                            "reminder" -> Color(0xFFEDE7FA)
                            "medicine" -> Color(0xFFE2F0EA)
                            else -> Color(0xFFF7F0E2)
                        }
                        val badgeBorder = when (item.route) {
                            "reminder" -> Color(0xFF9A87D1)
                            "medicine" -> Color(0xFF5C9B83)
                            else -> Color(0xFFB89453)
                        }
                        val badgeText = when (item.route) {
                            "reminder" -> Color(0xFF59468F)
                            "medicine" -> Color(0xFF236B55)
                            else -> Color(0xFF765A2D)
                        }
                        Box(
                            modifier = Modifier.align(Alignment.TopEnd)
                                .sizeIn(minWidth = 27.dp, minHeight = 27.dp)
                                .background(badgeBackground, RoundedCornerShape(50))
                                .border(1.dp, badgeBorder, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$badgeCount", color = badgeText, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Raised gold medallion: layered icon treatment without changing card geometry.
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                                .shadow(7.dp, RoundedCornerShape(18.dp), clip = false)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFFFF6D8), Color(0xFFE5BD69), Color(0xFF9B6B24))
                                    ),
                                    RoundedCornerShape(18.dp)
                                )
                                .border(
                                    1.2.dp,
                                    Brush.linearGradient(listOf(Color(0xFFFFFDF3), Color(0xFFB88736), Color(0xFFFFE9A6))),
                                    RoundedCornerShape(18.dp)
                                )
                                .padding(5.dp)
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF3C2B16), Color(0xFF17130E))),
                                    RoundedCornerShape(14.dp)
                                )
                                .border(1.dp, Color(0xFFB98A3E), RoundedCornerShape(14.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = item.iconRes),
                                contentDescription = item.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(35.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = item.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                    }
                }
            }
        }
    }

        Box(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
        ) {
            Text(
                text = "𝑝ɐvɐſ",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
        }

    if (showThemeChoices) {
        AlertDialog(
            onDismissRequest = { showThemeChoices = false },
            title = { Text("تغییر پس‌زمینه صفحه اصلی") },
            text = {
                Column {
                    TextButton(onClick = { showThemeChoices = false; imagePicker.launch(arrayOf("image/*")) }) { Text("انتخاب عکس از گوشی") }
                    TextButton(onClick = { showThemeChoices = false; showPalette = true }) { Text("انتخاب پالت رنگی") }
                    TextButton(onClick = {
                        showThemeChoices = false
                        pendingDefault = true
                        pendingImage = null
                        pendingColor = 0xFFE0E5EC.toInt()
                        showConfirmation = true
                    }) { Text("حالت پیش‌فرض") }
                }
            },
            confirmButton = { TextButton(onClick = { showThemeChoices = false }) { Text("بستن") } }
        )
    }

    if (showPalette) {
        val palette = remember { buildHomePalette() }
        AlertDialog(
            onDismissRequest = { showPalette = false },
            title = { Text("انتخاب از میان ۱۰۰ طرح رنگی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("۲۰ رنگ ساده و ۸۰ گرادینت نامتقارن دو، سه و چهاررنگی", fontSize = 12.sp, color = TextPrimary)
                    LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().height(360.dp)) {
                        items(palette.size) { index ->
                            val choice = palette[index]
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).background(paletteBrush(choice, index), RoundedCornerShape(12.dp)).border(1.dp, Color(0xFF777777), RoundedCornerShape(12.dp)).clickable {
                                pendingGradientColors = if (choice.colors.size > 1) choice.colors else emptyList()
                                pendingColor = choice.colors.first()
                                pendingImage = null
                                pendingDefault = false
                                showPalette = false
                                showConfirmation = true
                            })
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPalette = false }) { Text("انصراف") } }
        )
    }

    if (showConfirmation) {
        AlertDialog(
            onDismissRequest = { showConfirmation = false; pendingImage = null },
            title = { Text("ثبت پس‌زمینه") },
            text = {
                Text(
                    if (pendingDefault) "پس‌زمینه صفحه اصلی به حالت پیش‌فرض برنامه برگردد؟"
                    else if (pendingImage != null) "این عکس به‌عنوان پس‌زمینه صفحه اصلی ثبت شود؟"
                    else "این رنگ به‌عنوان پس‌زمینه صفحه اصلی ثبت شود؟"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pendingDefault) {
                        backgroundColor = 0xFFE0E5EC.toInt()
                        backgroundGradientColors = emptyList()
                        backgroundImageUri = null
                        appearancePrefs.edit().remove("background_image").remove("background_gradient").putInt("background_color", backgroundColor).apply()
                    } else if (pendingImage != null) {
                        backgroundImageUri = pendingImage
                        backgroundGradientColors = emptyList()
                        appearancePrefs.edit().remove("background_gradient").putString("background_image", pendingImage.toString()).apply()
                    } else {
                        backgroundColor = pendingColor
                        backgroundGradientColors = pendingGradientColors
                        backgroundImageUri = null
                        val editor = appearancePrefs.edit().remove("background_image").putInt("background_color", backgroundColor)
                        if (pendingGradientColors.isNotEmpty()) editor.putString("background_gradient", pendingGradientColors.joinToString(",")) else editor.remove("background_gradient")
                        editor.apply()
                    }
                    pendingImage = null
                    showConfirmation = false
                }) { Text("ثبت نهایی") }
            },
            dismissButton = { TextButton(onClick = { showConfirmation = false; pendingImage = null }) { Text("انصراف") } }
        )
    }
    }
}


@Composable
private fun HomeMenuCard(
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val outerShape = RoundedCornerShape(20.dp)
    val innerShape = RoundedCornerShape(15.dp)

    Box(
        modifier = modifier
            .shadow(8.dp, outerShape, clip = false)
            .clip(outerShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFFF4D6), Color(0xFFD8B66F), Color(0xFF8F642A), Color(0xFFF8E4B0))
                )
            )
            .border(
                1.5.dp,
                Brush.linearGradient(listOf(Color(0xFFFFFDF4), Color(0xFF9A6A28), Color(0xFFFFE8A5))),
                outerShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFFFFFEFA), Color(0xFFF5F0E5), Color(0xFFEAE0CC))
                    )
                )
                .border(1.dp, Color(0xFF49371F), innerShape)
                .padding(8.dp),
            content = content
        )
    }
}
