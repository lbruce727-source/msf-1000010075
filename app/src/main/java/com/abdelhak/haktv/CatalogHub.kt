package com.abdelhak.haktv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object CatalogHub {
    val SECTIONS = listOf(
        "الكل",
        "أفلام يوتيوب",
        "مسلسلات عربية",
        "مسلسلات أجنبية",
        "أنمي عائلي",
        "وثائقيات حرة",
        "إذاعات وقرآن"
    )

    // Strictly legal, free, family-safe official YouTube channels / curated searches & open archives
    val ENTRIES = listOf(
        // Official Free YouTube Movies (2000-2026)
        CatalogEntry("yt_mv1", "YouTube Movies — أفلام مجانية رسمية", "أفلام يوتيوب", "رسمي ومجاني", "قسم الأفلام المجانية الرسمية على يوتيوب مع إعلانات (مُحدَّث باستمرار).", "https://www.youtube.com/results?search_query=free+full+movies+official+channel"),
        CatalogEntry("yt_mv2", "أفلام عربية كاملة حديثة (قنوات رسمية)", "أفلام يوتيوب", "عربي HD", "بحث منظّم لأفلام عربية كاملة من القنوات الرسمية المنتجة على يوتيوب.", "https://www.youtube.com/results?search_query=%D9%81%D9%8A%D9%84%D9%85+%D8%B9%D8%B1%D8%A8%D9%8A+%D9%83%D8%A7%D9%85%D9%84+%D8%B1%D8%B3%D9%85%D9%8A"),
        CatalogEntry("yt_mv3", "أفلام جزائرية وثقافية رسمية", "أفلام يوتيوب", "🇩🇿 جزائري", "سينما جزائرية حديثة وكلاسيكية منشورة بشكل قانوني على يوتيوب.", "https://www.youtube.com/results?search_query=%D9%81%D9%8A%D9%84%D9%85+%D8%AC%D8%B2%D8%A7%D8%A6%D8%B1%D9%8A+%D9%83%D8%A7%D9%85%D9%84"),
        CatalogEntry("yt_mv4", "Blender Studio — أفلام قصيرة مفتوحة", "أفلام يوتيوب", "4K مفتوح", "مكتبة أفلام Blender السينمائية العائلية بجودة 4K فائقة ومجانية تماماً.", "https://www.youtube.com/@BlenderFoundation/videos"),
        CatalogEntry("yt_mv5", "أفلام أكشن ومغامرة مجانية مترجمة", "أفلام يوتيوب", "مترجم", "بحث في القنوات الرسمية للأفلام الأجنبية المجانية المترجمة للعربية.", "https://www.youtube.com/results?search_query=full+action+movie+arabic+subtitles+official"),

        // Arabic Series (Official free channels)
        CatalogEntry("ser_ar1", "مسلسلات جزائرية رسمية", "مسلسلات عربية", "🇩🇿 دراما", "أشهر المسلسلات الجزائرية الدرامية والكوميدية المتوفرة رسمياً مجاناً.", "https://www.youtube.com/results?search_query=%D9%85%D8%B3%D9%84%D8%B3%D9%84+%D8%AC%D8%B2%D8%A7%D8%A6%D8%B1%D9%8A+%D8%A7%D9%84%D8%AD%D9%84%D9%82%D8%A9+1+%D8%B1%D8%B3%D9%85%D9%8A"),
        CatalogEntry("ser_ar2", "مسلسلات عربية تاريخية واجتماعية", "مسلسلات عربية", "تاريخي", "أعمال درامية وتاريخية عربية كاملة على القنوات الرسمية على يوتيوب.", "https://www.youtube.com/results?search_query=%D9%85%D8%B3%D9%84%D8%B3%D9%84+%D8%AA%D8%A7%D8%B1%D9%8A%D8%AE%D9%8A+%D8%B9%D8%B1%D8%A8%D9%8A+%D8%A7%D9%84%D8%AD%D9%84%D9%82%D8%A9+1"),
        CatalogEntry("ser_ar3", "مسلسلات عربية رمضانية (رسمي)", "مسلسلات عربية", "HD متجدد", "حلقات المسلسلات العربية المنشورة قانونياً على منصات الإنتاج الرسمية.", "https://www.youtube.com/results?search_query=%D9%85%D8%B3%D9%84%D8%B3%D9%84+%D8%B9%D8%B1%D8%A8%D9%8A+%D8%A7%D9%84%D8%AD%D9%84%D9%82%D8%A9+%D8%A7%D9%84%D8%A7%D9%88%D9%84%D9%89+%D8%B1%D8%B3%D9%85%D9%8A"),

        // Foreign Series (Official free & legal sources)
        CatalogEntry("ser_en1", "مسلسلات أجنبية مترجمة (قنوات رسمية)", "مسلسلات أجنبية", "مترجم", "حلقات مجانية ومُرخّصة من قنوات المسلسلات الرسمية على يوتيوب.", "https://www.youtube.com/results?search_query=official+free+tv+series+full+episodes+english"),
        CatalogEntry("ser_en2", "سلاسل وثائقية ودرامية عالمية (BBC/DW)", "مسلسلات أجنبية", "عالمي HD", "سلاسل وثائقية ودرامية مجانية بجودة عالية من هيئات البث العالمية.", "https://www.youtube.com/@DWDocumentary/videos"),
        CatalogEntry("ser_en3", "مسلسلات كلاسيكية مفتوحة المصدر", "مسلسلات أجنبية", "مفتوح", "أرشيف الإنترنت القانوني للأعمال الدرامية المفتوحة والعائلية.", "https://archive.org/details/moviesandfilms"),

        // Strictly Family-Safe Anime & Animation (official legal sources, zero NSFW!)
        CatalogEntry("an_1", "سبيستون الرسمية (Spacetoon)", "أنمي عائلي", "آمن 100%", "القناة الرسمية لسبيستون — أنمي وكرتون عائلي مدبلج ومناسب لكل الأعمار.", "https://www.youtube.com/@Spacetoon/videos"),
        CatalogEntry("an_2", "Muse Asia — أنمي مرخّص مجاني", "أنمي عائلي", "رسمي HD", "قناة Muse Asia الرسمية لبث الأنمي المرخّص مجاناً وبجودة عالية.", "https://www.youtube.com/@MuseAsia/videos"),
        CatalogEntry("an_3", "Ani-One Asia — حلقات أنمي رسمية", "أنمي عائلي", "مرخّص", "منصة Ani-One الرسمية للحلقات القانونية المجانية على يوتيوب.", "https://www.youtube.com/@AniOneAsia/videos"),
        CatalogEntry("an_4", "كرتون نتورك بالعربية (رسمي)", "أنمي عائلي", "عائلي", "مقاطع وحلقات عائلية مدبلجة للأطفال والعائلة من القناة الرسمية.", "https://www.youtube.com/@CartoonNetworkMENA/videos"),
        CatalogEntry("an_5", "أنمي ومغامرات عائلية مدبلجة", "أنمي عائلي", "مدبلج", "بحث منقّى لأعمال الأنمي الكلاسيكي والرياضي العائلي المدبلج للعربية.", "https://www.youtube.com/results?search_query=%D8%A7%D9%86%D9%85%D9%8A+%D8%B9%D8%A7%D8%A6%D9%84%D9%8A+%D9%85%D8%AF%D8%A8%D9%84%D8%AC+%D8%B3%D8%A8%D9%8A%D8%B3%D8%AA%D9%88%D9%86"),

        // Free Documentaries
        CatalogEntry("doc_1", "الجزيرة الوثائقية — أفلام كاملة", "وثائقيات حرة", "عربي HD", "أروع الأفلام الوثائقية العربية في التاريخ والطبيعة والعلوم.", "https://www.youtube.com/@AljazeeraDocumentary/videos"),
        CatalogEntry("doc_2", "ناشيونال جيوغرافيك أبوظبي", "وثائقيات حرة", "علوم وطبيعة", "برامج استكشاف الفضاء والطبيعة والحياة البرية بالعربية.", "https://www.youtube.com/@NatGeoAbuDhabi/videos"),
        CatalogEntry("doc_3", "NASA Live — الفضاء والأرض مباشر", "وثائقيات حرة", "مباشر 4K", "بث علمي مباشر من محطة الفضاء الدولية وأحدث رحلات ناسا.", "https://www.youtube.com/@NASA/videos")
    )

    // Legal public live Quran & Algerian Radio audio streams
    val RADIO_STATIONS = listOf(
        RadioStation("rad_quran_sa", "إذاعة القرآن الكريم (السعودية)", "🇸🇦 السعودية", "قرآن", "https://stream.radiojar.com/8s5u5tpdtwzuv"),
        RadioStation("rad_quran_eg", "إذاعة القرآن الكريم (مصر)", "🇪🇬 مصر", "قرآن", "https://stream.radiojar.com/8s5u5tpdtwzuv"),
        RadioStation("rad_mishary", "تلاوات الشيخ مشاري العفاسي", "🕌 قرآن", "قرآن", "https://backup.qurango.net/radio/mishary_alafasi"),
        RadioStation("rad_maher", "تلاوات الشيخ ماهر المعيقلي", "🕌 قرآن", "قرآن", "https://backup.qurango.net/radio/maher"),
        RadioStation("rad_sudais", "تلاوات الشيخ عبد الرحمن السديس", "🕌 قرآن", "قرآن", "https://backup.qurango.net/radio/abdulrahman_alsudaes"),
        RadioStation("rad_dz_quran", "إذاعة القرآن الكريم الجزائرية", "🇩🇿 الجزائر", "قرآن", "https://webradio.tda.dz/Coran_64K.mp3"),
        RadioStation("rad_dz_ch1", "الإذاعة الجزائرية — القناة الأولى", "🇩🇿 الجزائر", "إخبارية", "https://webradio.tda.dz/Chaine1_64K.mp3"),
        RadioStation("rad_dz_ch2", "الإذاعة الجزائرية — القناة الثانية", "🇩🇿 الجزائر", "أمازيغية", "https://webradio.tda.dz/Chaine2_64K.mp3"),
        RadioStation("rad_dz_ch3", "الإذاعة الجزائرية — القناة الثالثة", "🇩🇿 الجزائر", "فرنسية", "https://webradio.tda.dz/Chaine3_64K.mp3"),
        RadioStation("rad_dz_jil", "إذاعة جيل إف إم (Jil FM)", "🇩🇿 الجزائر", "شبابية", "https://webradio.tda.dz/Jeunesse_64K.mp3")
    )
}

private fun isLiveSeriesChannel(ch: TvChannel): Boolean {
    val n = ch.name.lowercase()
    return ch.group == "ترفيه" ||
        n.contains("drama") || n.contains("series") || n.contains("دراما") ||
        n.contains("مسلسل") || n.contains("mbc drama") || n.contains("cbc drama") ||
        n.contains("dmc drama") || n.contains("on drama") || n.contains("rotana drama") ||
        n.contains("alnahar drama") || n.contains("zee alwan") || n.contains("مسلسلات")
}

@Composable
fun SeriesAndAnimeScreen(
    accentPrimary: Color,
    accentSecondary: Color,
    kidsMode: Boolean,
    initialSection: String = "الكل",
    channels: List<TvChannel> = emptyList(),
    onPlayChannel: (TvChannel) -> Unit = {},
    onOpenUrl: (String) -> Unit,
    onPlayRadio: (RadioStation) -> Unit,
    onBackHome: () -> Unit
) {
    val bg = Color(0xFF060509)
    val card = Color(0xFF110E18)
    val emerald = Color(0xFF10D98D)
    val sky = Color(0xFF38BDF8)
    val textMain = Color(0xFFF8F7FA)
    val textAsh = Color(0xFF9C98A8)

    var selectedSection by remember(initialSection, kidsMode) {
        mutableStateOf(if (kidsMode) "أنمي عائلي" else initialSection)
    }

    val visibleSections = remember(kidsMode) {
        if (kidsMode) listOf("أنمي عائلي", "وثائقيات حرة", "إذاعات وقرآن") else CatalogHub.SECTIONS
    }

    val filteredEntries = remember(selectedSection, kidsMode) {
        CatalogHub.ENTRIES.filter { e ->
            val kidsOk = !kidsMode || e.section == "أنمي عائلي" || e.section == "وثائقيات حرة"
            val secOk = selectedSection == "الكل" || e.section == selectedSection
            kidsOk && secOk
        }
    }

    val showRadio = selectedSection == "الكل" || selectedSection == "إذاعات وقرآن"
    val liveSeriesChannels = remember(channels, kidsMode) {
        if (kidsMode) emptyList()
        else channels.filter { isLiveSeriesChannel(it) }
            .sortedWith(compareByDescending<TvChannel> { it.isOnline }.thenBy { it.name })
            .take(40)
    }
    val showLiveSeries = !kidsMode && liveSeriesChannels.isNotEmpty() && (selectedSection == "الكل" || selectedSection == "مسلسلات عربية")

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(card)
                    .border(0.7.dp, accentPrimary.copy(0.45f), CircleShape)
                    .clickable { onBackHome() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ArrowBack, "رجوع", tint = accentPrimary, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("🎭 مسلسلات · أنمي · يوتيوب · إذاعات", color = accentPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("مشاهدة مباشرة داخل التطبيق · بدون مغادرة ABDELHAK TV", color = emerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(visibleSections) { sec ->
                val sel = selectedSection == sec
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            if (sel) Brush.horizontalGradient(listOf(accentSecondary, accentPrimary))
                            else Brush.horizontalGradient(listOf(card, card))
                        )
                        .border(0.7.dp, if (sel) Color.Transparent else Color.White.copy(0.14f), RoundedCornerShape(99.dp))
                        .clickable { selectedSection = sec }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(sec, color = if (sel) Color.White else textAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 14.dp)
        ) {
            if (showLiveSeries) {
                item(key = "live_series_header") {
                    Text(
                        "📺 قنوات المسلسلات والدراما المباشرة (داخل المشغّل)",
                        color = accentPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                    )
                }
                items(liveSeriesChannels, key = { "lser_${it.id}" }) { ch ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(card)
                            .border(0.8.dp, if (ch.isOnline) emerald.copy(0.35f) else accentSecondary.copy(0.28f), RoundedCornerShape(14.dp))
                            .clickable { onPlayChannel(ch) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelLogoBadge(ch.name, ch.logoUrl)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.name, color = textMain, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${ch.country} · بث مباشر داخل التطبيق", color = emerald, fontSize = 10.sp, maxLines = 1)
                        }
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(accentSecondary).padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text("▶ شاهد", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp)
                        }
                    }
                }
                item(key = "catalog_divider_header") {
                    Text(
                        "🌐 مكتبات المسلسلات والأفلام المجانية (تفتح داخل التطبيق)",
                        color = sky,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }
            }

            if (selectedSection != "إذاعات وقرآن") {
                items(filteredEntries, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(card)
                            .border(0.8.dp, accentPrimary.copy(0.28f), RoundedCornerShape(16.dp))
                            .clickable { onOpenUrl(item.targetUrl) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(accentSecondary.copy(0.3f), accentPrimary.copy(0.22f)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                when (item.section) {
                                    "أفلام يوتيوب" -> "▶️"
                                    "مسلسلات عربية" -> "📺"
                                    "مسلسلات أجنبية" -> "🎞️"
                                    "أنمي عائلي" -> "⭐"
                                    else -> "🌍"
                                },
                                fontSize = 20.sp
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.title, color = textMain, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(accentPrimary.copy(0.18f)).padding(horizontal = 6.dp, vertical = 1.dp)) {
                                    Text(item.section, color = accentPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(emerald.copy(0.16f)).padding(horizontal = 6.dp, vertical = 1.dp)) {
                                    Text(item.badge, color = emerald, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(item.description, color = textAsh, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Box(
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(accentSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, "فتح", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            if (showRadio) {
                item(key = "radio_header") {
                    Text(
                        "📻 إذاعة القرآن الكريم والإذاعات الجزائرية (بث صوتي مباشر)",
                        color = emerald,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                    )
                }
                items(CatalogHub.RADIO_STATIONS, key = { it.id }) { st ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(card)
                            .border(0.7.dp, emerald.copy(0.32f), RoundedCornerShape(14.dp))
                            .clickable { onPlayRadio(st) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(st.name, color = textMain, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${st.country} · ${st.category} · خفيف للإنترنت الضعيف", color = sky, fontSize = 10.sp)
                        }
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(emerald).padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text("▶ استماع", color = bg, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp)
                        }
                    }
                }
            }
        }
    }
}
