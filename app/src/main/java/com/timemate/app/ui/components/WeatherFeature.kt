package com.timemate.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

data class WeatherPlace(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
) {
    val displayName: String get() = listOf(name, region, country).filter { it.isNotBlank() }.distinct().joinToString("، ")
}

data class CurrentWeather(val temperature: Int, val code: Int, val isDay: Boolean)

data class WeatherForecastDay(
    val date: String,
    val weekday: String,
    val code: Int,
    val max: Int,
    val min: Int,
    val mean: Int
)

data class FiveDayWeather(
    val current: CurrentWeather,
    val days: List<WeatherForecastDay>
)

suspend fun fetchFiveDayWeather(place: WeatherPlace): FiveDayWeather = withContext(Dispatchers.IO) {
    val json = getJson("https://api.open-meteo.com/v1/forecast?latitude=${place.latitude}&longitude=${place.longitude}&current=temperature_2m,weather_code,is_day&daily=weather_code,temperature_2m_max,temperature_2m_min,temperature_2m_mean&forecast_days=5&timezone=auto")
    val currentJson = json.getJSONObject("current")
    val current = CurrentWeather(
        currentJson.getDouble("temperature_2m").toInt(),
        currentJson.getInt("weather_code"),
        currentJson.getInt("is_day") == 1
    )
    val daily = json.getJSONObject("daily")
    val dates = daily.getJSONArray("time")
    val codes = daily.getJSONArray("weather_code")
    val highs = daily.getJSONArray("temperature_2m_max")
    val lows = daily.getJSONArray("temperature_2m_min")
    val means = daily.getJSONArray("temperature_2m_mean")
    val weekdays = mapOf(
        Calendar.SATURDAY to "شنبه", Calendar.SUNDAY to "یکشنبه",
        Calendar.MONDAY to "دوشنبه", Calendar.TUESDAY to "سه‌شنبه",
        Calendar.WEDNESDAY to "چهارشنبه", Calendar.THURSDAY to "پنجشنبه",
        Calendar.FRIDAY to "جمعه"
    )
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val days = (0 until minOf(5, dates.length())).map { i ->
        val date = dates.getString(i)
        val calendar = Calendar.getInstance().apply { time = parser.parse(date)!! }
        WeatherForecastDay(date, weekdays[calendar.get(Calendar.DAY_OF_WEEK)] ?: "", codes.getInt(i),
            highs.getDouble(i).toInt(), lows.getDouble(i).toInt(), means.getDouble(i).toInt())
    }
    FiveDayWeather(current, days)
}

private fun getJson(url: String): JSONObject {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10000
        readTimeout = 10000
        requestMethod = "GET"
        setRequestProperty("User-Agent", "TimeMate Android")
    }
    return try {
        JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
    } finally {
        connection.disconnect()
    }
}

suspend fun searchWeatherPlaces(query: String): List<WeatherPlace> = withContext(Dispatchers.IO) {
    val encoded = URLEncoder.encode(query.trim(), "UTF-8")
    val json = getJson("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=30&language=fa&format=json")
    val results = json.optJSONArray("results") ?: return@withContext emptyList()
    (0 until results.length()).mapNotNull { i ->
        val item = results.optJSONObject(i) ?: return@mapNotNull null
        val name = item.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
        WeatherPlace(
            name = name,
            region = item.optString("admin1").takeUnless { it == "null" } ?: "",
            country = item.optString("country").takeUnless { it == "null" } ?: "",
            latitude = item.optDouble("latitude"),
            longitude = item.optDouble("longitude")
        )
    }
}

suspend fun fetchCurrentWeather(place: WeatherPlace): CurrentWeather = withContext(Dispatchers.IO) {
    val json = getJson("https://api.open-meteo.com/v1/forecast?latitude=${place.latitude}&longitude=${place.longitude}&current=temperature_2m,weather_code,is_day&timezone=auto")
    val current = json.getJSONObject("current")
    CurrentWeather(
        temperature = current.getDouble("temperature_2m").toInt(),
        code = current.getInt("weather_code"),
        isDay = current.getInt("is_day") == 1
    )
}

fun weatherDescription(code: Int, isDay: Boolean): String = when (code) {
    0 -> if (isDay) "صاف و آفتابی" else "صاف"
    1 -> if (isDay) "عمدتاً صاف" else "شب صاف"
    2 -> if (isDay) "نیمه‌ابری" else "شب نیمه‌ابری"
    3 -> "ابری"
    45, 48 -> "مه‌آلود"
    in 51..57 -> "نم‌نم باران"
    in 61..67 -> "بارانی"
    in 71..77 -> "برفی"
    in 80..82 -> "رگبار باران"
    in 85..86 -> "رگبار برف"
    in 95..99 -> "رعدوبرق"
    else -> "وضعیت نامشخص"
}

@Composable
fun WeatherGlyph(code: Int, isDay: Boolean, modifier: Modifier = Modifier) {
    val motion = rememberInfiniteTransition(label = "weather-motion")
    val phase by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1500, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "weather-phase"
    )
    val sunAngle by motion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(18000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "sun-rotation"
    )
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val sx = size.width / 100f
        val sy = size.height / 86f
        fun p(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(x * sx, y * sy)
        val cloud = androidx.compose.ui.graphics.Path().apply {
            moveTo(22f*sx, 59f*sy)
            cubicTo(12f*sx,59f*sy, 9f*sx,50f*sy, 14f*sx,43f*sy)
            cubicTo(18f*sx,35f*sy, 27f*sx,32f*sy, 35f*sx,36f*sy)
            cubicTo(38f*sx,20f*sy, 57f*sx,17f*sy, 66f*sx,34f*sy)
            cubicTo(78f*sx,30f*sy, 89f*sx,39f*sy, 86f*sx,50f*sy)
            cubicTo(85f*sx,56f*sy, 79f*sx,60f*sy, 72f*sx,60f*sy)
            close()
        }
        val sunny = code == 0 || code == 1 || code == 2
        val rainy = code in 51..67 || code in 80..82 || code in 95..99
        val snowy = code in 71..77 || code in 85..86
        val storm = code in 95..99
        val fog = code == 45 || code == 48

        if (sunny && isDay) {
            val center = p(35f, 30f)
            val radius = 14f * sx
            for (i in 0 until 8) {
                val a = Math.toRadians((i * 45f + sunAngle).toDouble())
                val inner = 19f * sx
                val outer = 25f * sx
                val x1 = center.x + kotlin.math.cos(a).toFloat() * inner
                val y1 = center.y + kotlin.math.sin(a).toFloat() * inner
                val x2 = center.x + kotlin.math.cos(a).toFloat() * outer
                val y2 = center.y + kotlin.math.sin(a).toFloat() * outer
                drawLine(Color(0xFFFFB938), p( x1/sx, y1/sy), p(x2/sx, y2/sy), strokeWidth = 3.2f*sx, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
            drawCircle(brush = androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0xFFFFF2A8), Color(0xFFFFB52E)), center, radius), radius = radius, center = center)
        } else if (!isDay && (code == 0 || code == 1 || code == 2)) {
            drawCircle(Color(0xFFFFD66B), 15f*sx, p(36f,29f))
            drawCircle(Color(0xFFF9F7F0), 13f*sx, p(43f,24f))
            listOf(p(75f,22f),p(87f,35f),p(62f,14f)).forEachIndexed { i, pt ->
                drawCircle(Color(0xFFFFD77A), (1.5f + (i%2))*sx, pt)
            }
        }

        if (rainy || snowy || fog || code == 3 || (code in 1..2)) {
            if (rainy) {
                val dropXs = listOf(27f, 48f, 69f, 82f)
                dropXs.forEachIndexed { i, x ->
                    val y = 62f + ((phase * 17f + i * 7f) % 18f)
                    if (storm && i == 2) {
                        val bolt = androidx.compose.ui.graphics.Path().apply {
                            moveTo(58f*sx,61f*sy); lineTo(50f*sx,73f*sy); lineTo(57f*sx,73f*sy); lineTo(53f*sx,84f*sy)
                        }
                        drawPath(bolt, Color(0xFFFFC43D), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f*sx, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    } else {
                        drawLine(Color(0xFF62BCEB), p(x, y), p(x-4f, y+8f), strokeWidth = 3f*sx, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
            } else if (snowy) {
                listOf(27f, 46f, 67f, 82f).forEachIndexed { i, x ->
                    val y = 65f + ((phase * 13f + i * 6f) % 17f)
                    drawCircle(Color(0xFF8BCDF1), (2.5f + (i%2))*sx, p(x,y))
                    drawCircle(Color.White.copy(alpha=.85f), 1.1f*sx, p(x-0.8f,y-0.8f))
                }
            } else if (fog) {
                for (i in 0..2) {
                    val y = 66f + i*7f
                    drawLine(Color(0xFF9EB8C5).copy(alpha=.85f), p(25f,y), p(76f,y), strokeWidth=2.8f*sx, cap=androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
        }

        drawPath(
            cloud,
            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(Color(0xFFFFFFFF), Color(0xFFDCEAF4), Color(0xFFAAC9DC)),
                start = p(35f,22f), end = p(65f,63f)
            )
        )
        drawPath(cloud, color = Color(0xFF8FAFC2).copy(alpha=.65f), style = androidx.compose.ui.graphics.drawscope.Stroke(width=1.2f*sx))
        if (code == 3) {
            drawCircle(Color(0xFF9BB8CA).copy(alpha=.6f), 2f*sx, p(29f,44f))
        }
    }
}

@Composable
fun WeatherWidget(
    place: WeatherPlace?,
    weather: CurrentWeather?,
    loading: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(132.dp)
            .height(194.dp)
            .clickable(onClick = onOpenSettings)
            .padding(top = 12.dp, bottom = 8.dp, start = 3.dp, end = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (loading && weather == null) {
                CircularProgressIndicator(modifier = Modifier.size(34.dp), color = Color(0xFFB58A32), strokeWidth = 2.dp)
            } else if (weather != null) {
                WeatherGlyph(weather.code, weather.isDay, Modifier.size(96.dp).offset(x = 10.dp, y = (-17).dp))
            } else {
                Icon(Icons.Rounded.CloudQueue, null, tint = Color(0xFFB58A32), modifier = Modifier.size(38.dp))
            }
        }

        if (weather != null) {
            Text(
                "${weather.temperature}°",
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF252525),
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().offset(y = (-10).dp).padding(top = 0.dp, bottom = 3.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    weather?.let { weatherDescription(it.code, it.isDay) } ?: if (loading) "در حال دریافت..." else "وضعیت هوا",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF77736B),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    place?.name ?: "انتخاب شهر",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF76613C),
                    maxLines = 1
                )
            }
            if (loading && weather != null) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(start = 4.dp).size(13.dp),
                    color = Color(0xFFB58A32),
                    strokeWidth = 1.5.dp
                )
            } else {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = "به‌روزرسانی آب‌وهوا",
                    tint = Color(0xFFB58A32),
                    modifier = Modifier.padding(start = 4.dp).size(17.dp).clickable(onClick = onRefresh)
                )
            }
        }
    }
}

@Composable
fun WeatherLocationDialog(
    visible: Boolean,
    currentPlace: WeatherPlace?,
    onDismiss: () -> Unit,
    onSelect: (WeatherPlace) -> Unit
) {
    if (!visible) return
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<WeatherPlace>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<WeatherPlace?>(null) }

    // جست‌وجوی خودکار پس از وارد شدن حداقل سه حرف؛ با تغییر متن، درخواست قبلی لغو می‌شود.
    LaunchedEffect(query, visible) {
        val term = query.trim()
        if (term.length < 3) {
            results = emptyList()
            searching = false
            error = null
            selected = null
        } else {
            kotlinx.coroutines.delay(450)
            searching = true
            error = null
            selected = null
            try {
                val found = searchWeatherPlaces(term)
                if (query.trim() == term) {
                    results = found
                    if (found.isEmpty()) error = "مکانی با این نام پیدا نشد."
                }
            } catch (_: Exception) {
                if (query.trim() == term) {
                    results = emptyList()
                    error = "جست‌وجو انجام نشد؛ اتصال اینترنت را بررسی کن."
                }
            } finally {
                if (query.trim() == term) searching = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب شهر برای آب‌وهوا", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("نام شهر، روستا یا منطقه را فارسی یا انگلیسی بنویس؛ از سه حرف به بعد نتایج نمایش داده می‌شوند.", fontSize = 12.sp, color = Color(0xFF777777))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("نام شهر یا مکان") },
                    trailingIcon = {
                        if (searching) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = "جست‌وجوی خودکار")
                        }
                    }
                )
                if (query.trim().length < 3) {
                    Text("برای شروع جست‌وجو حداقل ۳ حرف وارد کن.", fontSize = 11.sp, color = Color.Gray)
                }
                if (searching) LinearProgressIndicator(Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 230.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(results, key = { "${it.name}-${it.latitude}-${it.longitude}" }) { place ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { selected = place }
                                .background(
                                    if (selected == place) Color(0xFFF4EBD9) else Color.Transparent,
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LocationOn, null, tint = Color(0xFFB58A32))
                            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                Text(place.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(
                                    listOf(place.region, place.country).filter { it.isNotBlank() }.distinct().joinToString("، "),
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            if (selected == place) Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFFB58A32))
                        }
                    }
                }
                if (currentPlace != null) Text("مکان فعلی: ${currentPlace.displayName}", fontSize = 10.sp, color = Color.Gray)
                selected?.let { Text("انتخاب‌شده: ${it.displayName}", fontSize = 11.sp, color = Color(0xFF9A762D)) }
            }
        },
        confirmButton = {
            TextButton(onClick = { selected?.let(onSelect) }, enabled = selected != null) { Text("ثبت شهر") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}


@Composable
fun WeatherForecastDialog(
    visible: Boolean,
    place: WeatherPlace?,
    forecast: FiveDayWeather?,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val gold = Color(0xFFD8B45F)
    val mutedGold = Color(0xFF9D7936)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                .heightIn(max = 760.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF090909), Color(0xFF171511), Color(0xFF050505))))
                .border(1.5.dp, Brush.verticalGradient(listOf(Color(0xFFFFE39A), mutedGold, Color(0xFF5C421B))), RoundedCornerShape(26.dp))
                .padding(horizontal = 14.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("TIMEMATE WEATHER", color = gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("پیش‌بینی آب‌وهوا", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(place?.displayName ?: "شهر انتخاب نشده", color = gold, fontSize = 12.sp)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = gold, modifier = Modifier.size(27.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF111111)).border(1.dp, mutedGold, RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("دمای فعلی", color = gold, fontSize = 12.sp)
                    Text(forecast?.current?.let { "${it.temperature}°" } ?: "--", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Text(forecast?.current?.let { weatherDescription(it.code, it.isDay) } ?: "وضعیت امروز", color = Color(0xFFE0D6C1), fontSize = 11.sp)
                }
                if (forecast != null) WeatherGlyph(forecast.current.code, forecast.current.isDay, Modifier.size(86.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("بیشینه / کمینه", color = gold, fontSize = 11.sp)
                    val today = forecast?.days?.firstOrNull()
                    Text(today?.let { "${it.min}° / ${it.max}°" } ?: "-- / --", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(13.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(mutedGold))
                Text("  پیش‌بینی ۵ روز آینده  ", color = gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.weight(1f).height(1.dp).background(mutedGold))
            }
            Spacer(Modifier.height(9.dp))
            if (loading && forecast == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = gold)
                }
            } else if (error != null && forecast == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(error, color = Color.White, textAlign = TextAlign.Center)
                }
            } else {
                Column(Modifier.weight(1f, fill = false).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    forecast?.days?.forEachIndexed { index, day ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                                .background(if (index == 0) Color(0xFF292216) else Color(0xFF111111))
                                .border(1.dp, if (index == 0) gold else Color(0xFF66502A), RoundedCornerShape(15.dp))
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(day.weekday, color = Color(0xFFFFE4A1), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(57.dp), textAlign = TextAlign.Center)
                            WeatherGlyph(day.code, true, Modifier.size(43.dp).weight(1f))
                            Column(Modifier.weight(1.45f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("بیشینه / کمینه", color = gold, fontSize = 9.sp)
                                Text("${day.min}° / ${day.max}°", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(.75f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("میانگین", color = gold, fontSize = 9.sp)
                                Text("${day.mean}°", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth().height(47.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF211A0D), contentColor = Color(0xFFFFD978)),
                shape = RoundedCornerShape(24.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, gold)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (loading) "در حال به‌روزرسانی..." else "به‌روزرسانی وضعیت هوا", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(5.dp))
            Text(if (loading) "در حال دریافت اطلاعات..." else "اطلاعات پیش‌بینی از سرویس هواشناسی دریافت می‌شود", color = Color(0xFFB8AA8D), fontSize = 9.sp)
        }
    }
}

