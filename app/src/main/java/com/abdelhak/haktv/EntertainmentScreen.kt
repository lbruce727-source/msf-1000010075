package com.abdelhak.haktv

import android.content.Intent
import android.provider.AlarmClock
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EntertainmentScreen(
    matches: List<MatchFixture>,
    accentPrimary: Color = Color(0xFFF5B942),
    onWatchMatch: (MatchFixture) -> Unit,
    onPlayKahf: (TvChannel) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenCommunityChat: () -> Unit = {},
    onOpenEntertainmentChannels: () -> Unit
) {
    val ctx = LocalContext.current
    val card = Color(0xFF110E18)
    val crimson = Color(0xFFFF2E5B)
    val emerald = Color(0xFF10D98D)
    val skyBlue = Color(0xFF38BDF8)
    val textMain = Color(0xFFF8F7FA)
    val textAsh = Color(0xFF9C98A8)
    var selectedLeague by remember { mutableStateOf("الكل") }
    val leagueChips = listOf("الكل", "الجزائر", "أبطال", "دوريات كبرى")
    val filteredMatches = remember(matches, selectedLeague) {
        when (selectedLeague) {
            "الجزائر" -> matches.filter { it.league.contains("جزائر", true) || it.homeTeam.contains("جزائر", true) || it.awayTeam.contains("جزائر", true) || it.league.contains("محترفة") }
            "أبطال" -> matches.filter { it.league.contains("أبطال") }
            "دوريات كبرى" -> matches.filter { !it.league.contains("محترفة") && !it.league.contains("ودية") }
            else -> matches
        }
    }

    fun setMatchReminder(m: MatchFixture) {
        try {
            val parts = m.timeLabel.trim().split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: 20
            val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
            val totalMins = (h * 60 + min - 15 + 1440) % 1440
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, totalMins / 60)
                putExtra(AlarmClock.EXTRA_MINUTES, totalMins % 60)
                putExtra(AlarmClock.EXTRA_MESSAGE, "مباراة ${m.homeTeam} × ${m.awayTeam} (ABDELHAK TV)")
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            }
            ctx.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(ctx, "⏰ تذكير محفوظ: ${m.homeTeam} × ${m.awayTeam} (${m.timeLabel})", Toast.LENGTH_LONG).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 18.dp)
    ) {
        item(key = "ent_header") {
            Text("🎮 الترفيه · يوم الجمعة · الألعاب · المباريات", color = accentPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }

        // 1. AI Assistant Quick Banner
        item(key = "ai_banner") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(skyBlue.copy(0.24f), card)))
                    .border(1.dp, skyBlue.copy(0.5f), RoundedCornerShape(18.dp))
                    .clickable { onOpenAiAssistant() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Text("🤖", fontSize = 26.sp)
                    Column {
                        Text("روبوت الذكاء الاصطناعي (24/7)", color = skyBlue, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        Text("اسأل عن أي قناة، جودة، تقطيع، أو استفسار داخل التطبيق", color = textAsh, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(skyBlue).padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("محادثة", color = Color(0xFF060509), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
            }
        }

        // 1b. Community Chat (Text + Voice Notes)
        item(key = "chat_banner") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(emerald.copy(0.22f), card)))
                    .border(1.dp, emerald.copy(0.5f), RoundedCornerShape(18.dp))
                    .clickable { onOpenCommunityChat() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Text("💬", fontSize = 26.sp)
                    Column {
                        Text("دردشة المجتمع (نص + صوت)", color = emerald, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        Text("تواصل بالكتابة أو بتسجيل صوتي داخل التطبيق", color = textAsh, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(emerald).padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("دخول", color = Color(0xFF060509), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
            }
        }

        // 2. Friday Auto-Section (Surah Al-Kahf — open only on Fridays, Africa/Algiers!)
        item(key = "friday_kahf") {
            FridayKahfBannerCard(onPlayKahf = onPlayKahf)
        }

        // 3. Offline Mini-Games Hub (Tic-Tac-Toe, Memory Match, Football Quiz)
        item(key = "games_hub") {
            GamesHubSection(accentPrimary = accentPrimary)
        }

        // 4. Today's Matches + 15-min Reminder
        item(key = "matches_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⚽ مباريات اليوم (${matches.size})", color = crimson, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                Text(
                    "قنوات الترفيه ←",
                    color = emerald,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onOpenEntertainmentChannels() }
                )
            }
        }

        item(key = "league_chips") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(leagueChips) { lg ->
                    val sel = selectedLeague == lg
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (sel) crimson else card)
                            .border(0.7.dp, if (sel) crimson else Color.White.copy(0.14f), RoundedCornerShape(99.dp))
                            .clickable { selectedLeague = lg }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(lg, color = if (sel) Color.White else textAsh, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(filteredMatches, key = { it.id }) { m ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(card)
                    .border(0.8.dp, if (m.isLive) crimson.copy(0.6f) else Color.White.copy(0.12f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(m.league, color = accentPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(if (m.isLive) crimson else emerald.copy(0.16f)).padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(if (m.isLive) "● مباشر" else m.timeLabel, color = if (m.isLive) Color.White else emerald, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Text("${m.homeTeam}  ×  ${m.awayTeam}", color = textMain, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onWatchMatch(m) },
                        colors = ButtonDefaults.buttonColors(containerColor = crimson),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) { Text("▶ مشاهدة الآن", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = { setMatchReminder(m) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("🔔 تذكير -15د", color = accentPrimary, fontWeight = FontWeight.Bold, fontSize = 10.5.sp) }
                }
            }
        }
    }
}
