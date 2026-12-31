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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
    val tint = Color(0xFFB58A32)
    val image = when (code) {
        0 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode
        1, 2 -> if (isDay) Icons.Rounded.WbCloudy else Icons.Rounded.NightsStay
        3, 45, 48 -> Icons.Rounded.Cloud
        in 51..67, in 80..82 -> Icons.Rounded.Grain
        in 71..77, in 85..86 -> Icons.Rounded.AcUnit
        in 95..99 -> Icons.Rounded.Thunderstorm
        else -> Icons.Rounded.CloudQueue
    }
    Icon(imageVector = image, contentDescription = weatherDescription(code, isDay), tint = tint, modifier = modifier)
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
        modifier = modifier.width(104.dp).clickable(onClick = onOpenSettings).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (loading && weather == null) {
            CircularProgressIndicator(modifier = Modifier.size(31.dp), color = Color(0xFFB58A32), strokeWidth = 2.dp)
        } else if (weather != null) {
            WeatherGlyph(weather.code, weather.isDay, Modifier.size(39.dp))
            Text("${weather.temperature}°", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color(0xFF252525))
            Text(weatherDescription(weather.code, weather.isDay), fontSize = 10.sp, color = Color(0xFF77736B), textAlign = TextAlign.Center, maxLines = 1)
        } else {
            Icon(Icons.Rounded.CloudQueue, null, tint = Color(0xFFB58A32), modifier = Modifier.size(35.dp))
            Text("آب‌وهوا", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF38342D))
        }
        Text(place?.name ?: "انتخاب شهر", fontSize = 11.sp, color = Color(0xFF89857D), maxLines = 1)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (loading && weather != null) CircularProgressIndicator(modifier = Modifier.size(11.dp), color = Color(0xFFB58A32), strokeWidth = 1.5.dp)
            else Icon(Icons.Rounded.Refresh, null, tint = Color(0xFFB58A32), modifier = Modifier.size(13.dp).clickable(onClick = onRefresh))
            Text("به‌روزرسانی", fontSize = 9.sp, color = Color(0xFF9A927F), modifier = Modifier.clickable(onClick = onRefresh).padding(start = 2.dp))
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
