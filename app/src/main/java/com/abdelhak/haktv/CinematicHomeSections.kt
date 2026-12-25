package com.abdelhak.haktv

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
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
import kotlinx.coroutines.delay

@Composable
fun CinematicHomeShowcase(
    channels: List<TvChannel>,
    matches: List<MatchFixture>,
    favs: Set<String>,
    recents: List<String>,
    accentPrimary: Color,
    accentSecondary: Color,
    onPlay: (TvChannel) -> Unit,
    onWatchMatch: (MatchFixture) -> Unit
) {
    if (channels.isEmpty()) return

    val bgCard = Color(0xFF130F1B)
    val emerald = Color(0xFF10D98D)
    val sky = Color(0xFF38BDF8)
    val textMain = Color(0xFFF8F7FA)
    val textAsh = Color(0xFF9C98A8)

    val online = remember(channels) { channels.filter { it.isOnline }.ifEmpty { channels } }
    val heroList = remember(online) {
        online.sortedByDescending { AbdelhakAiEngine.channelQualityScore(it) }.take(5)
    }
    var heroIdx by remember { mutableStateOf(0) }
    LaunchedEffect(heroList.size) {
        if (heroList.size > 1) {
            while (true) {
                delay(5_000L)
                heroIdx = (heroIdx + 1) % heroList.size
            }
        }
    }

    val continueList = remember(channels, recents) {
        recents.mapNotNull { id -> channels.firstOrNull { it.id == id } }.take(10)
    }
    val mostWatched = remember(online) {
        online.sortedByDescending { AbdelhakAiEngine.channelQualityScore(it) }.take(12)
    }
    val arabList = remember(online) {
        online.filter {
            it.country.contains("الجزائر") || it.country.contains("المغرب") ||
                it.country.contains("تونس") || it.country.contains("مصر") ||
                it.country.contains("السعودية") || it.country.contains("قطر") ||
                it.country.contains("الإمارات") || it.country.contains("الأردن") ||
                it.country.contains("العراق")
        }.sortedByDescending { it.country.contains("الجزائر") }.take(14)
    }
    val (_, aiPicks) = remember(online, recents) {
        AbdelhakAiEngine.recommendForNow(online, recents)
    }
    val favList = remember(channels, favs) {
        channels.filter { it.id in favs }.take(12)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Animated Cinematic Hero Banner
        val hero = heroList.getOrNull(heroIdx % heroList.size.coerceAtLeast(1))
        if (hero != null) {
            AnimatedContent(
                targetState = hero,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "hero_banner"
            ) { current ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(accentSecondary.copy(0.28f), bgCard.copy(0.92f), accentPrimary.copy(0.22f))
                            )
                        )
                        .border(1.dp, accentPrimary.copy(0.5f), RoundedCornerShape(18.dp))
                        .focusable()
                        .clickable { onPlay(current) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                        ChannelLogoBadge(current.name, current.logoUrl)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(emerald))
                            Text("مباشر الآن · مختار لك", color = emerald, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                            if (current.pingMs > 0) {
                                Text("${current.pingMs}ms", color = accentPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            AbdelhakAiEngine.cleanChannelName(current.name),
                            color = textMain,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("${current.country} · ${current.group}", color = textAsh, fontSize = 10.sp, maxLines = 1)
                    }
                    Button(
                        onClick = { onPlay(current) },
                        colors = ButtonDefaults.buttonColors(containerColor = accentPrimary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("▶ شاهد", color = Color(0xFF060509), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                    }
                }
            }
        }

        // 2. Continue Watching
        if (continueList.isNotEmpty()) {
            CinemaRow("⏱ متابعة المشاهدة", continueList, favs, accentPrimary, sky, emerald, onPlay)
        }

        // 3. Most Watched & Fastest
        if (mostWatched.isNotEmpty()) {
            CinemaRow("🔥 الأكثر مشاهدة والأسرع", mostWatched, favs, accentPrimary, sky, emerald, onPlay)
        }

        // 4. Algerian & Arab Channels
        if (arabList.isNotEmpty()) {
            CinemaRow("🇩🇿 القنوات الجزائرية والعربية", arabList, favs, accentPrimary, sky, emerald, onPlay)
        }

        // 5. Live Matches
        if (matches.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("⚽ المباريات المباشرة", color = accentPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(matches.take(8), key = { it.id }) { m ->
                        Column(
                            modifier = Modifier
                                .width(190.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bgCard.copy(0.88f))
                                .border(0.8.dp, accentSecondary.copy(0.45f), RoundedCornerShape(14.dp))
                                .focusable()
                                .clickable { onWatchMatch(m) }
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(m.league, color = sky, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("${m.homeTeam} × ${m.awayTeam}", color = textMain, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("⏰ ${m.timeLabel} · ${m.channelHint.ifBlank { "رياضة" }}", color = emerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 6. AI Recommendations
        if (aiPicks.isNotEmpty()) {
            CinemaRow("🤖 اقتراحات الذكاء الاصطناعي", aiPicks, favs, sky, accentPrimary, emerald, onPlay)
        }

        // 7. Favorites
        if (favList.isNotEmpty()) {
            CinemaRow("⭐ المفضّلة", favList, favs, accentPrimary, accentSecondary, emerald, onPlay)
        }
    }
}

@Composable
private fun CinemaRow(
    title: String,
    items: List<TvChannel>,
    favs: Set<String>,
    accent: Color,
    secondary: Color,
    emerald: Color,
    onPlay: (TvChannel) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { "${title}_${it.id}" }) { ch ->
                Column(
                    modifier = Modifier
                        .width(104.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xD9130F1B))
                        .border(0.7.dp, if (ch.id in favs) accent.copy(0.65f) else Color.White.copy(0.12f), RoundedCornerShape(14.dp))
                        .focusable()
                        .clickable { onPlay(ch) }
                        .padding(7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box {
                        ChannelLogoBadge(ch.name, ch.logoUrl)
                        if (ch.id in favs) {
                            Text("★", color = accent, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopEnd))
                        } else if (ch.pingMs in 1..450) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(emerald)
                                    .align(Alignment.BottomEnd)
                            )
                        }
                    }
                    Text(
                        AbdelhakAiEngine.cleanChannelName(ch.name),
                        color = Color(0xFFF8F7FA),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (ch.pingMs > 0) "${ch.pingMs}ms" else ch.group,
                        color = if (ch.pingMs in 1..450) emerald else secondary.copy(0.8f),
                        fontSize = 8.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
