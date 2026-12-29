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
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class WorldCity(val city: String, val country: String, val zone: String, val aliases: List<String>)

private val worldCities = listOf(
    WorldCity("تهران", "ایران", "Asia/Tehran", listOf("tehran","iran","تهران","ایران")),
    WorldCity("دبی", "امارات", "Asia/Dubai", listOf("dubai","uae","دبی","دوبی","امارات")),
    WorldCity("استانبول", "ترکیه", "Europe/Istanbul", listOf("istanbul","turkey","ترکیه","استانبول")),
    WorldCity("لندن", "بریتانیا", "Europe/London", listOf("london","uk","england","لندن","انگلستان","بریتانیا")),
    WorldCity("دوبلین", "ایرلند", "Europe/Dublin", listOf("dublin","ireland","دوبلین","ایرلند")),
    WorldCity("پاریس", "فرانسه", "Europe/Paris", listOf("paris","france","پاریس","فرانسه")),
    WorldCity("برلین", "آلمان", "Europe/Berlin", listOf("berlin","germany","برلین","آلمان")),
    WorldCity("نیویورک", "آمریکا", "America/New_York", listOf("new york","usa","america","نیویورک","آمریکا")),
    WorldCity("لس‌آنجلس", "آمریکا", "America/Los_Angeles", listOf("los angeles","la","لس آنجلس","لس‌آنجلس")),
    WorldCity("تورنتو", "کانادا", "America/Toronto", listOf("toronto","canada","تورنتو","کانادا")),
    WorldCity("توکیو", "ژاپن", "Asia/Tokyo", listOf("tokyo","japan","توکیو","ژاپن")),
    WorldCity("سئول", "کره جنوبی", "Asia/Seoul", listOf("seoul","south korea","سئول","کره جنوبی")),
    WorldCity("سیدنی", "استرالیا", "Australia/Sydney", listOf("sydney","australia","سیدنی","استرالیا")),
    WorldCity("مسکو", "روسیه", "Europe/Moscow", listOf("moscow","russia","مسکو","روسیه")),
    WorldCity("ریاض", "عربستان", "Asia/Riyadh", listOf("riyadh","saudi","ریاض","عربستان"))
)

@Composable
fun WorldClockScreen(onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selected by remember { mutableStateListOf<WorldCity>() }
    val transition = rememberInfiniteTransition(label = "worldClockEmoji")
    val rotation by transition.animateFloat(-7f, 7f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "globeTilt")
    LaunchedEffect(Unit) { while (true) { nowTick = System.currentTimeMillis(); delay(1000) } }

    val normalized = query.trim().lowercase(Locale.ROOT)
    val matches = if (normalized.isBlank()) emptyList() else worldCities.filter { city ->
        city.aliases.any { it.lowercase(Locale.ROOT).contains(normalized) } ||
            city.city.contains(query.trim(), ignoreCase = true) || city.country.contains(query.trim(), ignoreCase = true)
    }
    val phoneTime = remember(nowTick) { ZonedDateTime.now() }
    val timeFormat = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)
    val dateFormat = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.US)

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
                Text(phoneTime.format(timeFormat), color = Color(0xFF202331), fontSize = 38.sp, fontWeight = FontWeight.Black)
                Text(phoneTime.format(dateFormat), color = Color(0xFF8A8790), fontSize = 12.sp)
                Text(ZoneId.systemDefault().id, color = Color(0xFFB18A4D), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
        if (normalized.isNotBlank()) {
            LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(matches, key = { it.zone }) { city ->
                    val alreadyAdded = selected.any { it.zone == city.zone }
                    Row(
                        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp))
                            .border(1.dp, Color(0xFFD8E8E3), RoundedCornerShape(16.dp))
                            .clickable { if (!alreadyAdded) selected.add(city) }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = Color(0xFF19A58B))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(city.city, color = Color(0xFF202331), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(city.country, color = Color(0xFF858595), fontSize = 12.sp)
                        }
                        Text(if (alreadyAdded) "افزوده شد" else "افزودن", color = Color(0xFF19A58B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (matches.isEmpty()) item { Text("شهری با این نام در فهرست فعلی پیدا نشد.", color = Color(0xFF858595), modifier = Modifier.padding(12.dp)) }
            }
        } else {
            Text("شهرهای انتخاب‌شده", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start, color = Color(0xFF202331), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(selected, key = { it.zone }) { city ->
                    val cityTime = ZonedDateTime.now(ZoneId.of(city.zone))
                    Row(
                        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp))
                            .border(1.3.dp, Color(0xFF19A58B), RoundedCornerShape(18.dp)).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(city.city, color = Color(0xFF202331), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(city.country, color = Color(0xFF858595), fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(cityTime.format(timeFormat), color = Color(0xFF19A58B), fontSize = 25.sp, fontWeight = FontWeight.Black)
                            Text(cityTime.format(dateFormat), color = Color(0xFF858595), fontSize = 10.sp)
                        }
                        IconButton(onClick = { selected.remove(city) }) { Icon(Icons.Rounded.Close, contentDescription = "حذف شهر", tint = Color(0xFF9B6262)) }
                    }
                }
                if (selected.isEmpty()) item { Text("برای دیدن ساعت یک شهر، نام آن را جست‌وجو و انتخاب کن.", color = Color(0xFF858595), fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp)) }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
