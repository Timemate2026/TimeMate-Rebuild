package com.timemate.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clipToBounds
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
import com.timemate.app.ui.components.WeatherPlace
import com.timemate.app.ui.components.CurrentWeather
import com.timemate.app.ui.components.WeatherWidget
import com.timemate.app.ui.components.WeatherLocationDialog
import com.timemate.app.ui.components.fetchCurrentWeather
import com.timemate.app.ui.components.FiveDayWeather
import com.timemate.app.ui.components.fetchFiveDayWeather
import com.timemate.app.ui.components.WeatherForecastDialog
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
    val icon: Int,
    val route: String
)

@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val appearancePrefs = remember(context) { context.getSharedPreferences("timemate_home_appearance", 0) }
    var backgroundColor by remember { mutableIntStateOf(appearancePrefs.getInt("background_color", 0xFFE0E5EC.toInt())) }
    var backgroundImageUri by remember { mutableStateOf(appearancePrefs.getString("background_image", null)?.let(Uri::parse)) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showVersionDialog by remember { mutableStateOf(false) }
    val weatherPrefs = remember(context) { context.getSharedPreferences("timemate_weather", 0) }
    var weatherDialog by remember { mutableStateOf(false) }
    var weatherForecastDialog by remember { mutableStateOf(false) }
    var fiveDayForecast by remember { mutableStateOf<FiveDayWeather?>(null) }
    var forecastError by remember { mutableStateOf<String?>(null) }
    var weatherRefresh by remember { mutableIntStateOf(0) }
    var weatherLoading by remember { mutableStateOf(false) }
    var currentWeather by remember { mutableStateOf<CurrentWeather?>(null) }
    var weatherPlace by remember {
        mutableStateOf(
            if (weatherPrefs.contains("latitude") && weatherPrefs.contains("longitude")) WeatherPlace(
                weatherPrefs.getString("name", "") ?: "",
                weatherPrefs.getString("region", "") ?: "",
                weatherPrefs.getString("country", "") ?: "",
                weatherPrefs.getString("latitude", "0")!!.toDoubleOrNull() ?: 0.0,
                weatherPrefs.getString("longitude", "0")!!.toDoubleOrNull() ?: 0.0
            ) else null
        )
    }
    LaunchedEffect(weatherPlace, weatherRefresh, weatherForecastDialog) {
        val place = weatherPlace
        if (place != null) {
            weatherLoading = true
            forecastError = null
            try {
                if (weatherForecastDialog) {
                    val result = fetchFiveDayWeather(place)
                    fiveDayForecast = result
                    currentWeather = result.current
                } else {
                    currentWeather = fetchCurrentWeather(place)
                }
            } catch (_: Exception) {
                if (weatherForecastDialog) forecastError = "دریافت پیش‌بینی ممکن نشد؛ اتصال اینترنت را بررسی کن."
            } finally { weatherLoading = false }
        } else {
            currentWeather = null
            fiveDayForecast = null
            forecastError = "ابتدا از منوی آب‌وهوا یک شهر انتخاب کن."
        }
    }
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
    // Decode the weather artwork and trim fully transparent canvas margins.
    // The transparent pixels were creating a visible gap at the right edge even when
    // the Image itself was aligned to the physical edge of the screen.
    val weatherPanelBitmap = remember(context) {
        runCatching {
            val source = BitmapFactory.decodeResource(context.resources, R.drawable.weather_luxury_panel_fixed)
                ?: error("Weather artwork could not be decoded")
            var left = source.width
            var top = source.height
            var right = -1
            var bottom = -1
            for (y in 0 until source.height) {
                for (x in 0 until source.width) {
                    if (android.graphics.Color.alpha(source.getPixel(x, y)) > 8) {
                        if (x < left) left = x
                        if (x > right) right = x
                        if (y < top) top = y
                        if (y > bottom) bottom = y
                    }
                }
            }
            val cropped = if (right >= left && bottom >= top) {
                Bitmap.createBitmap(source, left, top, right - left + 1, bottom - top + 1)
            } else source
            cropped.asImageBitmap()
        }.getOrNull()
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
        HomeItem("بیدارباش", R.drawable.icon_alarm, "alarm"),
        HomeItem("یادآور", R.drawable.icon_reminder, "reminder"),
        HomeItem("یادآور دارو", R.drawable.icon_medicine, "medicine"),
        HomeItem("کرنومتر", R.drawable.icon_stopwatch, "stopwatch"),
        HomeItem("ساعت جهانی", R.drawable.icon_worldclock, "worldclock"),
        HomeItem("دستیار صوتی", R.drawable.icon_voice, "assistant")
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
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier
                        .width(292.dp)
                        .background(Color(0xFFFFFEFC), RoundedCornerShape(20.dp))
                        .border(1.dp, Color(0xFFE6DFD2), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = "تنظیمات برنامه",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF9B8B6D),
                            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, top = 3.dp, bottom = 8.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 62.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .clickable { menuExpanded = false; showThemeChoices = true }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = Color(0xFFB58A32), modifier = Modifier.size(23.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("تم برنامه", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color(0xFF292723))
                            Spacer(Modifier.weight(1f))
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                listOf(backgroundColor, 0xFFF7F5F0.toInt(), 0xFFE7EEF2.toInt()).forEach { swatch ->
                                    Box(
                                        modifier = Modifier
                                            .size(17.dp)
                                            .background(Color(swatch), RoundedCornerShape(50))
                                            .border(1.dp, Color(0xFFB9B2A5), RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                        Box(
                            Modifier.fillMaxWidth().padding(horizontal = 5.dp).height(1.dp)
                                .background(Color(0xFFECE7DE))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 66.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .clickable { menuExpanded = false; weatherDialog = true }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CloudQueue, contentDescription = null, tint = Color(0xFFB58A32), modifier = Modifier.size(23.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                                Text("آب‌وهوا", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color(0xFF292723))
                                Text(
                                    weatherPlace?.let { listOf(it.name, it.country).filter { part -> part.isNotBlank() }.joinToString("، ") } ?: "برای انتخاب شهر لمس کنید",
                                    color = Color(0xFF9A927F),
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = Color(0xFFB7AD9B), modifier = Modifier.size(19.dp))
                        }
                        Box(
                            Modifier.fillMaxWidth().padding(horizontal = 5.dp).height(1.dp)
                                .background(Color(0xFFECE7DE))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .clickable { menuExpanded = false; onNavigate("guide") }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = Color(0xFFB58A32), modifier = Modifier.size(23.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("راهنمای برنامه", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color(0xFF292723))
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = Color(0xFFB7AD9B), modifier = Modifier.size(19.dp))
                        }
                        Box(
                            Modifier.fillMaxWidth().padding(horizontal = 5.dp).height(1.dp)
                                .background(Color(0xFFECE7DE))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .clickable { menuExpanded = false; showVersionDialog = true }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = Color(0xFFB58A32), modifier = Modifier.size(23.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("Version", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color(0xFF292723))
                            Spacer(Modifier.weight(1f))
                            Text(context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0", fontSize = 11.sp, color = Color(0xFF9A927F))
                            Spacer(Modifier.width(5.dp))
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = Color(0xFFB7AD9B), modifier = Modifier.size(19.dp))
                        }
                        Box(
                            Modifier.fillMaxWidth().padding(horizontal = 5.dp).height(1.dp)
                                .background(Color(0xFFECE7DE))
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Box(modifier = Modifier.fillMaxWidth().height(194.dp)) {
            // Extend the artwork beyond the padded content edge to the physical screen edge.
            // A taller canvas expands the visible upper and lower wave contours around the clock.
            weatherPanelBitmap?.let { panelBitmap ->
                Image(
                    bitmap = panelBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = 20.dp)
                        .width(310.dp)
                        .height(410.dp)
                )
            }
            Box(modifier = Modifier.align(Alignment.Center).wrapContentWidth().offset(x = (-58).dp)) {
                DigitalClock()
            }
            WeatherWidget(
                place = weatherPlace,
                weather = currentWeather,
                loading = weatherLoading,
                onRefresh = { weatherRefresh++ },
                onOpenSettings = { weatherForecastDialog = true },
                modifier = Modifier.align(Alignment.CenterEnd).offset(x = (-7).dp)
            )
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
            items(items.size) { index ->
                val item = items[index]
                val activeCount = when (item.route) {
                    "alarm" -> activeAlarmCount
                    "reminder" -> activeReminderCount
                    "medicine" -> activeMedicineCount
                    else -> 0
                }
                HomeMenuCard(
                    modifier = Modifier.fillMaxWidth().height(130.dp),
                    onClick = { onNavigate(item.route) }
                ) {
                    Box(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(vertical = 1.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier.size(93.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .offset(y = 5.dp)
                                    .width(64.dp)
                                    .height(12.dp)
                            ) {
                                val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                                val softShadow = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.22f),
                                        Color.Black.copy(alpha = 0.10f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = size.width / 2f
                                )
                                drawOval(
                                    brush = softShadow,
                                    topLeft = androidx.compose.ui.geometry.Offset.Zero,
                                    size = size
                                )
                            }
                            Image(
                                painter = painterResource(id = item.icon),
                                contentDescription = item.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(93.dp)
                            )
                        }
                        Text(
                            text = item.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary.copy(alpha = 0.68f),
                            textAlign = TextAlign.Center
                        )
                    }
                    }
                    if (activeCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(if (index % 2 == 0) Alignment.TopStart else Alignment.TopEnd)
                                .padding(top = 15.dp, start = if (index % 2 == 0) 15.dp else 0.dp, end = if (index % 2 == 1) 15.dp else 0.dp)
                                .sizeIn(minWidth = 25.dp, minHeight = 25.dp)
                                .background(Color(0xFF171717), RoundedCornerShape(50))
                                .border(1.dp, Color(0xFFD6B66F), RoundedCornerShape(50))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(activeCount.toString(), color = Color(0xFFE7C77E), fontSize = 11.sp, fontWeight = FontWeight.Bold)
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

    if (showVersionDialog) {
        AlertDialog(
            onDismissRequest = { showVersionDialog = false },
            title = { Text("درباره TimeMate", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("TimeMate", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9B793A))
                    Text("Version ${context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("نسخه برنامه به‌صورت خودکار از مشخصات نصب‌شده برنامه خوانده می‌شود و با انتشار نسخه جدید تغییر می‌کند.", fontSize = 13.sp, color = TextPrimary)
                }
            },
            confirmButton = { TextButton(onClick = { showVersionDialog = false }) { Text("بستن") } }
        )
    }

    WeatherForecastDialog(
        visible = weatherForecastDialog,
        place = weatherPlace,
        forecast = fiveDayForecast,
        loading = weatherLoading,
        error = forecastError,
        onRefresh = { weatherRefresh++ },
        onDismiss = { weatherForecastDialog = false }
    )

    WeatherLocationDialog(
        visible = weatherDialog,
        currentPlace = weatherPlace,
        onDismiss = { weatherDialog = false },
        onSelect = { place ->
            weatherPlace = place
            weatherPrefs.edit()
                .putString("name", place.name)
                .putString("region", place.region)
                .putString("country", place.country)
                .putString("latitude", place.latitude.toString())
                .putString("longitude", place.longitude.toString())
                .apply()
            currentWeather = null
            weatherDialog = false
            weatherRefresh++
        }
    )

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
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = 650f, dampingRatio = 0.62f),
        label = "home_menu_press_scale"
    )
    Box(
        modifier = modifier
            .background(Color.Transparent)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        content = content
    )
}
