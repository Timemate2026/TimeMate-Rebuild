package com.timemate.app.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

private data class WorldCity(
    val city: String,
    val country: String,
    val zone: String,
    val flag: String,
    val aliases: List<String> = emptyList()
)

private fun normalizeWorldSearch(value: String): String =
    value.trim().lowercase(Locale.ROOT)
        .replace('ي', 'ی').replace('ك', 'ک')
        .replace("‌", " ")
        .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
        .replace(Regex("\\s+"), " ")

private val persianCityAliases = mapOf(
    "Europe/London" to listOf("لندن", "لاندن"),
    "Europe/Paris" to listOf("پاریس"), "Europe/Berlin" to listOf("برلین"),
    "Europe/Rome" to listOf("رم"), "Europe/Madrid" to listOf("مادرید"),
    "Europe/Lisbon" to listOf("لیسبون"), "Europe/Amsterdam" to listOf("آمستردام", "امستردام"),
    "Europe/Brussels" to listOf("بروکسل"), "Europe/Vienna" to listOf("وین"),
    "Europe/Zurich" to listOf("زوریخ"), "Europe/Stockholm" to listOf("استکهلم"),
    "Europe/Oslo" to listOf("اسلو"), "Europe/Copenhagen" to listOf("کپنهاگ"),
    "Europe/Helsinki" to listOf("هلسینکی"), "Europe/Athens" to listOf("آتن"),
    "Europe/Istanbul" to listOf("استانبول"), "Europe/Moscow" to listOf("مسکو"),
    "Europe/Kyiv" to listOf("کی‌یف", "کیف"), "Europe/Warsaw" to listOf("ورشو"),
    "Europe/Prague" to listOf("پراگ"), "Europe/Budapest" to listOf("بوداپست"),
    "Europe/Bucharest" to listOf("بخارست"), "Europe/Dublin" to listOf("دوبلین"),
    "Asia/Tehran" to listOf("تهران"), "Asia/Dubai" to listOf("دبی"),
    "Asia/Riyadh" to listOf("ریاض"), "Asia/Baghdad" to listOf("بغداد"),
    "Asia/Kuwait" to listOf("کویت"), "Asia/Qatar" to listOf("دوحه", "قطر"),
    "Asia/Muscat" to listOf("مسقط", "عمان"), "Asia/Jerusalem" to listOf("اورشلیم", "بیت المقدس"),
    "Asia/Beirut" to listOf("بیروت"), "Asia/Damascus" to listOf("دمشق"),
    "Asia/Kabul" to listOf("کابل"), "Asia/Karachi" to listOf("کراچی"),
    "Asia/Lahore" to listOf("لاهور"), "Asia/Kolkata" to listOf("کلکته", "دهلی", "دهلی نو", "بمبئی", "مومبای"),
    "Asia/Dhaka" to listOf("داکا"), "Asia/Bangkok" to listOf("بانکوک"),
    "Asia/Singapore" to listOf("سنگاپور"), "Asia/Kuala_Lumpur" to listOf("کوالالامپور"),
    "Asia/Jakarta" to listOf("جاکارتا"), "Asia/Manila" to listOf("مانیل"),
    "Asia/Shanghai" to listOf("شانگهای", "پکن"), "Asia/Hong_Kong" to listOf("هنگ کنگ"),
    "Asia/Taipei" to listOf("تایپه"), "Asia/Tokyo" to listOf("توکیو"),
    "Asia/Seoul" to listOf("سئول"), "Asia/Tashkent" to listOf("تاشکند"),
    "Asia/Almaty" to listOf("آلماتی"), "Asia/Yerevan" to listOf("ایروان"),
    "Asia/Baku" to listOf("باکو"), "Asia/Tbilisi" to listOf("تفلیس"),
    "Africa/Cairo" to listOf("قاهره"), "Africa/Casablanca" to listOf("کازابلانکا"),
    "Africa/Tunis" to listOf("تونس"), "Africa/Algiers" to listOf("الجزیره"),
    "Africa/Johannesburg" to listOf("ژوهانسبورگ"), "Africa/Nairobi" to listOf("نایروبی"),
    "Africa/Lagos" to listOf("لاگوس"), "America/New_York" to listOf("نیویورک", "نیویورک سیتی"),
    "America/Los_Angeles" to listOf("لس آنجلس", "لس‌آنجلس"), "America/Chicago" to listOf("شیکاگو"),
    "America/Denver" to listOf("دنور"), "America/Toronto" to listOf("تورنتو"),
    "America/Vancouver" to listOf("ونکوور"), "America/Montreal" to listOf("مونترال"),
    "America/Mexico_City" to listOf("مکزیکوسیتی"), "America/Bogota" to listOf("بوگوتا"),
    "America/Lima" to listOf("لیما"), "America/Santiago" to listOf("سانتیاگو"),
    "America/Argentina/Buenos_Aires" to listOf("بوئنوس آیرس", "بوینس آیرس"),
    "America/Sao_Paulo" to listOf("سائوپائولو"), "Australia/Sydney" to listOf("سیدنی"),
    "Australia/Melbourne" to listOf("ملبورن"), "Australia/Brisbane" to listOf("بریزبن"),
    "Australia/Perth" to listOf("پرت"), "Pacific/Auckland" to listOf("اوکلند")
)

private fun worldCityFromZone(id: String): WorldCity {
    val region = try { android.icu.util.TimeZone.getRegion(id).uppercase(Locale.ROOT) } catch (_: Exception) { "" }
    val city = try {
        android.icu.text.TimeZoneNames.getInstance(Locale("fa")).getExemplarLocationName(id)
            ?.takeIf { it.isNotBlank() } ?: id.substringAfterLast("/").replace("_", " ")
    } catch (_: Exception) { id.substringAfterLast("/").replace("_", " ") }
    val country = if (region.length == 2) Locale("", region).getDisplayCountry(Locale("fa")) else ""
    val flag = if (region.length == 2 && region != "001") {
        val cps = region.map { 0x1F1E6 + it.code - 'A'.code }
        String(Character.toChars(cps[0])) + String(Character.toChars(cps[1]))
    } else "🌐"
    val englishCity = id.substringAfterLast("/").replace("_", " ")
    val englishCountry = if (region.length == 2) Locale("", region).getDisplayCountry(Locale.ENGLISH) else ""
    return WorldCity(city, country, id, flag, persianCityAliases[id].orEmpty() + listOf(englishCity, englishCountry))
}


private val worldCities: List<WorldCity> by lazy {
    java.util.TimeZone.getAvailableIDs()
        .filter { it.contains("/") && !it.startsWith("Etc/") && !it.startsWith("SystemV/") }
        .distinct().sorted().map(::worldCityFromZone)
}
@Composable
fun WorldClockScreen(onBack: () -> Unit, initialQuery: String = "") {
    var query by remember { mutableStateOf(initialQuery) }
    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val selected = remember { mutableStateListOf<WorldCity>() }
    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) {
            val target = normalizeWorldSearch(initialQuery)
            val city = worldCities.firstOrNull { candidate ->
                (listOf(candidate.city, candidate.country, candidate.zone.replace("_", " ")) + candidate.aliases)
                    .any { normalizeWorldSearch(it) == target }
            }
            if (city != null && selected.none { it.zone == city.zone }) {
                selected.add(city)
                query = ""
            }
        }
    }
    val transition = rememberInfiniteTransition(label = "worldClockEmoji")
    val rotation by transition.animateFloat(-7f, 7f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "globeTilt")
    LaunchedEffect(Unit) { while (true) { nowTick = System.currentTimeMillis(); delay(1000) } }

    val normalized = normalizeWorldSearch(query)
    val matches = if (normalized.isBlank()) emptyList() else worldCities.filter { city ->
        val searchable = (listOf(city.city, city.country, city.zone.replace("_", " ")) + city.aliases)
            .map(::normalizeWorldSearch)
        searchable.any { it.contains(normalized) || normalized.contains(it) && it.length > 2 }
    }.take(100)
    val phoneTime = remember(nowTick) { java.text.SimpleDateFormat("HH:mm:ss", Locale.US).apply { timeZone = java.util.TimeZone.getDefault() }.format(java.util.Date(nowTick)) }
    val phoneDate = remember(nowTick) { java.text.SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).apply { timeZone = java.util.TimeZone.getDefault() }.format(java.util.Date(nowTick)) }

    Column(
        Modifier.fillMaxSize().background(Color(0xFFF8F8FC)).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(76.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("🌍", fontSize = 31.sp, modifier = Modifier.rotate(rotation))
            Spacer(Modifier.width(12.dp))
            Text("TimeMate", color = Color(0xFF202331), fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "بازگشت", tint = Color(0xFF202331)) }
        }
        Spacer(Modifier.height(22.dp))
        Box(
            Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(26.dp))
                .border(1.8.dp, Color(0xFFB99A62), RoundedCornerShape(26.dp)).padding(18.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("ساعت دستگاه شما", color = Color(0xFF777787), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(phoneTime, color = Color(0xFF202331), fontSize = 38.sp, fontWeight = FontWeight.Black)
                Text(phoneDate, color = Color(0xFF8A8790), fontSize = 12.sp)
                Text(java.util.TimeZone.getDefault().id, color = Color(0xFFB18A4D), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("جست‌وجوی شهر یا کشور", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start, color = Color(0xFF202331), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("مثلاً تهران، London، Japan...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF19A58B)) },
            trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "پاک کردن") } },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color(0xFF19A58B),
                unfocusedIndicatorColor = Color(0xFFD8D8E0),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            )
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (normalized.isNotBlank()) {
                item {
                    Text("نتایج جست‌وجو", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start, color = Color(0xFF202331), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                if (matches.isEmpty()) {
                    item { Text("موردی پیدا نشد؛ نام شهر یا کشور را فارسی یا انگلیسی امتحان کن.", color = Color(0xFF858595), modifier = Modifier.padding(vertical = 10.dp)) }
                } else {
                    items(matches, key = { "search_${it.zone}" }) { city ->
                        val alreadyAdded = selected.any { it.city == city.city && it.zone == city.zone }
                        Row(
                            Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp))
                                .border(1.dp, Color(0xFFD8E8E3), RoundedCornerShape(16.dp))
                                .clickable {
                                    if (!alreadyAdded) selected.add(city)
                                    query = ""
                                }.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(city.flag, fontSize = 27.sp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(city.city, color = Color(0xFF202331), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(city.country, color = Color(0xFF858595), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text("ساعت‌های انتخاب‌شده", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start, color = Color(0xFF202331), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            if (selected.isEmpty()) {
                item { Text("برای افزودن ساعت، شهر موردنظرت را جست‌وجو و انتخاب کن.", color = Color(0xFF858595), fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp)) }
            } else {
                items(selected, key = { "selected_${it.zone}" }) { city ->
                    val cityTime = remember(nowTick, city.zone) {
                        val zone = java.util.TimeZone.getTimeZone(city.zone)
                        val instant = java.util.Date(nowTick)
                        val time = java.text.SimpleDateFormat("HH:mm:ss", Locale.US).apply { timeZone = zone }.format(instant)
                        val date = java.text.SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).apply { timeZone = zone }.format(instant)
                        time to date
                    }
                    Row(
                        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(20.dp))
                            .border(1.4.dp, Color(0xFFB99A62), RoundedCornerShape(20.dp)).padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(city.flag, fontSize = 30.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(city.city, color = Color(0xFF202331), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(city.country, color = Color(0xFF858595), fontSize = 12.sp)
                            Text(city.zone, color = Color(0xFFB18A4D), fontSize = 10.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(cityTime.first, color = Color(0xFF19A58B), fontSize = 24.sp, fontWeight = FontWeight.Black)
                            Text(cityTime.second, color = Color(0xFF858595), fontSize = 10.sp)
                        }
                        IconButton(onClick = { selected.remove(city) }) { Icon(Icons.Rounded.Close, contentDescription = "حذف شهر", tint = Color(0xFF9B6262)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
