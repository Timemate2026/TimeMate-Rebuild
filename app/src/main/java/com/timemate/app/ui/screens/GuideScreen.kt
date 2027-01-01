package com.timemate.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class GuideSection(
    val title: String,
    val intro: String,
    val steps: List<String>,
    val tip: String? = null,
    val preview: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(onBack: () -> Unit) {
    val gold = Color(0xFFB58A32)
    val ink = Color(0xFF282722)
    val muted = Color(0xFF77736A)
    val sections = remember {
        listOf(
            GuideSection("بیدارباش", "برای تنظیم زنگ بیدارباش و بیدارشدن به‌موقع استفاده می‌شود.", listOf(
                "از صفحه اصلی وارد «بیدارباش» شوید و دکمه افزودن را لمس کنید.",
                "ساعت و دقیقه دلخواه را انتخاب کنید و در صورت نیاز عنوانی برای زنگ بنویسید.",
                "روزهای تکرار را مشخص کنید؛ اگر روزی انتخاب نشود، زنگ برای نوبت بعدی تنظیم می‌شود.",
                "صدای زنگ و میزان بلندی آن را انتخاب و زنگ را ذخیره کنید.",
                "برای فعال یا غیرفعال‌کردن زنگ از کلید کنار آن استفاده کنید. برای حذف، زنگ را وارد حالت انتخاب/حذف کنید."
            ), "برای پخش مطمئن زنگ، مجوز اعلان، زنگ دقیق و نمایش تمام‌صفحه را در تنظیمات گوشی مجاز کنید."),
            GuideSection("یادآور", "یادآور برای ثبت کارها و قرارهایی است که نباید فراموش شوند.", listOf(
                "از صفحه اصلی «یادآور» را باز کنید و افزودن یادآور را بزنید.",
                "عنوان و در صورت نیاز توضیح کوتاهی وارد کنید.",
                "تاریخ و ساعت هشدار را تعیین و یادآور را ذخیره کنید.",
                "یادآورهای فعال را از فهرست مدیریت کنید؛ می‌توانید آن‌ها را ویرایش، غیرفعال یا حذف کنید."
            ), "برای هشدارهایی که زمان مشخص دارند، ساعت گوشی و مجوز اعلان‌ها را بررسی کنید."),
            GuideSection("یادآور دارو", "این بخش برای یادآوری منظم مصرف دارو در فاصله‌های زمانی مشخص طراحی شده است.", listOf(
                "نام دارو و مقدار یا توضیح دوز را وارد کنید.",
                "زمان شروع و فاصله تکرار را مشخص کنید؛ فاصله می‌تواند بر اساس دقیقه یا ساعت باشد.",
                "در صورت نیاز تعداد نوبت‌ها یا زمان پایان یادآوری را تعیین کنید.",
                "روش پایان‌دادن به برنامه یادآوری را مطابق نیاز انتخاب کنید: توقف دستی، پس از تعداد مشخص نوبت یا در زمان پایان.",
                "پس از ذخیره، وضعیت یادآور دارو را در فهرست بررسی کنید."
            ), "این ابزار فقط یادآور است و جایگزین دستور پزشک یا برنامه درمانی نیست."),
            GuideSection("کرنومتر و تایمر", "برای اندازه‌گیری زمان سپری‌شده یا اجرای شمارش معکوس از این بخش استفاده کنید.", listOf(
                "برای زمان‌سنجی معمولی، کرنومتر را شروع کنید و در پایان توقف یا بازنشانی را بزنید.",
                "برای شمارش معکوس، مدت دلخواه را تنظیم و شروع کنید.",
                "پس از رسیدن شمارش معکوس به صفر، نمایش زمان می‌تواند به شمارش منفی ادامه دهد تا زمان اضافه نیز مشخص باشد.",
                "هشدارهای صوتی و لرزشی را مطابق تنظیمات صفحه زمان‌سنج مدیریت کنید."
            ), "اگر هشدار شنیده نمی‌شود، صدای اعلان و حالت بی‌صدا یا مزاحم نشوید گوشی را بررسی کنید."),
            GuideSection("ساعت و تاریخ", "ساعت صفحه اصلی زمان را همراه با ثانیه نمایش می‌دهد. لمس تاریخ، پنجره تقویم را باز می‌کند.", listOf(
                "برای مشاهده تقویم، روی تاریخ زیر ساعت لمس کنید.",
                "در پنجره تقویم می‌توانید ماه‌ها را مرور کنید و تاریخ موردنظر را ببینید.",
                "برای بازگشت به صفحه اصلی، پنجره تقویم را ببندید."
            ), "نمونه زیر فقط راهنمای محل تعامل است؛ ظاهر پنجره از نسخه نصب‌شده برنامه پیروی می‌کند.", preview = true),
            GuideSection("آب‌وهوا", "وضعیت فعلی و پیش‌بینی پنج روز آینده برای شهری که انتخاب کرده‌اید نمایش داده می‌شود.", listOf(
                "از منوی همبرگری، گزینه «آب‌وهوا» را باز کنید.",
                "نام شهر یا منطقه را فارسی یا انگلیسی وارد کنید؛ پس از واردکردن حداقل سه حرف، نتایج جست‌وجو نمایش داده می‌شوند.",
                "مکان موردنظر را انتخاب و «ثبت شهر» را لمس کنید.",
                "برای دیدن پیش‌بینی، روی بخش آب‌وهوا در صفحه اصلی لمس کنید.",
                "در پنجره پیش‌بینی، وضعیت روزها و دمای کمینه، بیشینه و میانگین را مشاهده کنید.",
                "برای دریافت اطلاعات تازه، دکمه به‌روزرسانی را بزنید."
            ), "برای دریافت پیش‌بینی، اتصال اینترنت لازم است. اگر اطلاعات نمایش داده نشد، اتصال را بررسی و دوباره به‌روزرسانی کنید.", preview = true),
            GuideSection("ساعت جهانی", "زمان شهرهای مختلف را در کنار ساعت محلی خود مقایسه کنید.", listOf(
                "از صفحه اصلی وارد «ساعت جهانی» شوید.",
                "با جست‌وجوی نام شهر، منطقه زمانی موردنظر را پیدا و اضافه کنید.",
                "ساعت شهرهای انتخاب‌شده را در فهرست مشاهده کنید.",
                "برای مدیریت فهرست، از کنترل‌های همان صفحه استفاده کنید."
            )),
            GuideSection("دستیار صوتی", "دستیار صوتی برای اجرای فرمان‌های روزمره با گفتار طراحی شده است.", listOf(
                "وارد بخش «دستیار صوتی» شوید و مجوز میکروفون را در صورت درخواست تأیید کنید.",
                "یکی از روش‌های در دسترس را انتخاب کنید: لمس برای صحبت، مکالمه پیوسته یا فعال‌سازی بدون لمس.",
                "فرمان را واضح و کوتاه بیان کنید؛ برای نمونه، درخواست تنظیم زنگ، شروع کرنومتر یا ایجاد یادآور.",
                "برای حفظ حریم خصوصی، هر زمان لازم بود میکروفون یا حالت شنود را غیرفعال کنید."
            ), "عملکرد تشخیص گفتار ممکن است به اتصال اینترنت و مجوزهای میکروفون وابسته باشد."),
            GuideSection("مجوزها و عیب‌یابی", "اگر هشداری اجرا نمی‌شود یا بخشی درست کار نمی‌کند، این موارد را بررسی کنید.", listOf(
                "اعلان‌های TimeMate در تنظیمات گوشی فعال باشند.",
                "در گوشی‌های پشتیبانی‌کننده، اجازه زمان‌بندی دقیق زنگ‌ها فعال باشد.",
                "برای نمایش صفحه زنگ روی صفحه قفل، مجوز نمایش تمام‌صفحه را بررسی کنید.",
                "حالت ذخیره باتری یا محدودیت فعالیت پس‌زمینه ممکن است اجرای به‌موقع هشدارها را مختل کند.",
                "برای آب‌وهوا و جست‌وجوی شهر، اتصال اینترنت لازم است.",
                "برای دستیار صوتی، مجوز میکروفون و تنظیم صدای گوشی را بررسی کنید."
            ), "نام و محل بعضی تنظیمات ممکن است با توجه به مدل گوشی و نسخه اندروید متفاوت باشد.")
        )
    }
    var expanded by remember { mutableStateOf(setOf(0)) }
    Scaffold(
        containerColor = Color(0xFFF8F7F3),
        topBar = {
            TopAppBar(
                title = { Text("راهنمای TimeMate", fontWeight = FontWeight.Bold, color = ink) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "بازگشت", tint = ink)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFF8F7F3))
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFFFDF8), Color(0xFFF0E8D8))))
                    .border(1.dp, Color(0xFFD8C49B), RoundedCornerShape(18.dp)).padding(16.dp)
            ) {
                Text("راهنمای استفاده", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ink)
                Spacer(Modifier.height(5.dp))
                Text("در این بخش، روش استفاده از امکانات TimeMate و نکات مهم هر قسمت را پیدا می‌کنید. عنوان هر بخش را لمس کنید تا توضیحات باز یا بسته شود.", fontSize = 13.sp, color = muted, lineHeight = 21.sp)
            }
            sections.forEachIndexed { index, section ->
                val isOpen = index in expanded
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE5DFD3), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            expanded = if (isOpen) expanded - index else expanded + index
                        }.padding(horizontal = 14.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFFF5EEDC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text((index + 1).toString(), fontWeight = FontWeight.Bold, color = gold, fontSize = 14.sp)
                        }
                        Spacer(Modifier.width(11.dp))
                        Text(section.title, modifier = Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ink)
                        Icon(if (isOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = if (isOpen) "بستن" else "بازکردن", tint = gold)
                    }
                    AnimatedVisibility(visible = isOpen, enter = expandVertically(), exit = shrinkVertically()) {
                        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                            HorizontalDivider(color = Color(0xFFECE7DE))
                            Spacer(Modifier.height(10.dp))
                            Text(section.intro, fontSize = 13.sp, color = ink, lineHeight = 21.sp)
                            Spacer(Modifier.height(9.dp))
                            section.steps.forEachIndexed { stepIndex, step ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                                    Text("${stepIndex + 1}.", color = gold, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.width(22.dp))
                                    Text(step, color = muted, fontSize = 12.sp, lineHeight = 19.sp, modifier = Modifier.weight(1f))
                                }
                            }
                            if (section.preview) {
                                Spacer(Modifier.height(12.dp))
                                GuidePreviewCard(weather = section.title == "آب‌وهوا")
                            }
                            section.tip?.let {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFFFF8E8)).padding(11.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = gold, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text(it, fontSize = 11.sp, color = Color(0xFF6D5830), lineHeight = 17.sp, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFFFFCF5))
                    .border(1.dp, Color(0xFFD8C49B), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("سپاس و قدردانی", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9B793A))
                Text(
                    "با تشکر از اهالی کافه (Coffee 20) که در امر بهبودی این برنامه همکاری لازم رو داشتن و مشوق من بودن.",
                    fontSize = 13.sp, color = ink, lineHeight = 21.sp
                )
                Text("اسامی اهالی کافه:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = muted)
                Text("جواد • یکتا • نادیا • فرزانه • آرزو • رویا • صادق", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ink, lineHeight = 22.sp)
            }
            Text("TimeMate • راهنمای نسخه نصب‌شده", Modifier.fillMaxWidth().padding(vertical = 12.dp), color = muted, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun GuidePreviewCard(weather: Boolean) {
    val gold = Color(0xFFD8B45F)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (weather) Brush.verticalGradient(listOf(Color(0xFF111111), Color(0xFF252016))) else Brush.verticalGradient(listOf(Color(0xFFFAF8F2), Color(0xFFECE5D8))))
            .border(1.dp, if (weather) Color(0xFF9D7936) else Color(0xFFD3C19A), RoundedCornerShape(16.dp)).padding(12.dp)
    ) {
        Text(if (weather) "نمونه نمایشی • پیش‌بینی آب‌وهوا" else "نمونه نمایشی • تقویم", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (weather) gold else Color(0xFF80642E))
        Spacer(Modifier.height(9.dp))
        if (weather) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("پیش‌بینی ۵ روز آینده", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("دمای نمونه و وضعیت روزها", color = Color(0xFFD6C7A7), fontSize = 10.sp)
                }
                Icon(Icons.Rounded.WbCloudy, contentDescription = null, tint = gold, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.height(8.dp))
            listOf("امروز" to "۱۸° / ۹°", "فردا" to "۲۰° / ۱۱°", "روز سوم" to "۱۷° / ۸°", "روز چهارم" to "۱۵° / ۷°", "روز پنجم" to "۱۹° / ۱۰°").forEach { (day, temp) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(day, color = Color(0xFFFFE6AC), fontSize = 11.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.CloudQueue, contentDescription = null, tint = gold, modifier = Modifier.size(17.dp))
                    Text(temp, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                }
            }
        } else {
            Text("فروردین ۱۴۰۶", color = Color(0xFF453A27), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEach { Text(it, color = Color(0xFF8A7651), fontSize = 10.sp) }
            }
            Spacer(Modifier.height(5.dp))
            (0..4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (0..6).forEach { col ->
                        val day = row * 7 + col + 1
                        Box(Modifier.size(25.dp).clip(RoundedCornerShape(50)).background(if (day == 13) Color(0xFFD8B45F) else Color.Transparent), contentAlignment = Alignment.Center) {
                            Text(if (day <= 31) day.toString() else "", color = if (day == 13) Color.White else Color(0xFF4D4639), fontSize = 10.sp, fontWeight = if (day == 13) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text("تصویر شماتیک آموزشی؛ داده‌ها نمونه هستند.", color = if (weather) Color(0xFFB9AD95) else Color(0xFF7C705B), fontSize = 9.sp)
    }
}
