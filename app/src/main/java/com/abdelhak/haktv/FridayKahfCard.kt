package com.abdelhak.haktv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.TimeZone

object FridayKahfHelper {
    // Legal free public direct MP3 recitations of complete Surah Al-Kahf (018)
    val RECITERS = listOf(
        TvChannel(
            id = "kahf_afs",
            name = "سورة الكهف كاملة — مشاري راشد العفاسي",
            url = "https://server8.mp3quran.net/afs/018.mp3",
            group = "يوم الجمعة",
            country = "🕌 قرآن",
            sourceId = "friday_kahf",
            isOnline = true,
            backupUrls = listOf(
                "https://server12.mp3quran.net/maher/018.mp3",
                "https://server11.mp3quran.net/sds/018.mp3",
                "https://server13.mp3quran.net/husr/018.mp3"
            )
        ),
        TvChannel(
            id = "kahf_maher",
            name = "سورة الكهف كاملة — ماهر المعيقلي",
            url = "https://server12.mp3quran.net/maher/018.mp3",
            group = "يوم الجمعة",
            country = "🕌 قرآن",
            sourceId = "friday_kahf",
            isOnline = true,
            backupUrls = listOf("https://server8.mp3quran.net/afs/018.mp3")
        ),
        TvChannel(
            id = "kahf_sds",
            name = "سورة الكهف كاملة — عبد الرحمن السديس",
            url = "https://server11.mp3quran.net/sds/018.mp3",
            group = "يوم الجمعة",
            country = "🕌 قرآن",
            sourceId = "friday_kahf",
            isOnline = true,
            backupUrls = listOf("https://server8.mp3quran.net/afs/018.mp3")
        )
    )

    fun isFridayNow(): Boolean {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Algiers"))
        return cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
    }

    fun countdownToFriday(): String {
        val tz = TimeZone.getTimeZone("Africa/Algiers")
        val now = Calendar.getInstance(tz)
        if (now.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY) return "مفتوح اليوم (جمعة مباركة)"
        val next = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        while (next.get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY || !next.after(now)) {
            next.add(Calendar.DAY_OF_YEAR, 1)
        }
        val diffMs = (next.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
        val totalHours = diffMs / 3_600_000L
        val days = totalHours / 24L
        val hours = totalHours % 24L
        val mins = (diffMs % 3_600_000L) / 60_000L
        return if (days > 0) "يفتح تلقائياً بعد $days يوم و $hours ساعة"
        else "يفتح تلقائياً بعد $hours ساعة و $mins دقيقة"
    }
}

@Composable
fun FridayKahfBannerCard(
    onPlayKahf: (TvChannel) -> Unit
) {
    var isFriday by remember { mutableStateOf(FridayKahfHelper.isFridayNow()) }
    var countdown by remember { mutableStateOf(FridayKahfHelper.countdownToFriday()) }

    LaunchedEffect(Unit) {
        while (true) {
            isFriday = FridayKahfHelper.isFridayNow()
            countdown = FridayKahfHelper.countdownToFriday()
            delay(30_000L)
        }
    }

    val gold = Color(0xFFF5B942)
    val emerald = Color(0xFF10D98D)
    val card = Color(0xFF110E18)
    val textMain = Color(0xFFF8F7FA)
    val textAsh = Color(0xFF9C98A8)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isFriday) Brush.linearGradient(listOf(emerald.copy(0.28f), card, gold.copy(0.18f)))
                else Brush.linearGradient(listOf(card, Color(0xFF0A0810)))
            )
            .border(1.dp, if (isFriday) emerald else Color.White.copy(0.14f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (isFriday) "🕌 يوم الجمعة — سورة الكهف كاملة" else "🔒 يوم الجمعة — سورة الكهف (مغلق)",
                color = if (isFriday) gold else textAsh,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (isFriday) emerald.copy(0.22f) else Color.White.copy(0.08f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(if (isFriday) "مباشر" else "مغلق", color = if (isFriday) emerald else textAsh, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        if (isFriday) {
            Text("جمعة مباركة! استمع لسورة الكهف كاملة داخل التطبيق مباشرة:", color = textMain, fontSize = 11.5.sp)
            FridayKahfHelper.RECITERS.forEach { rec ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF060509).copy(0.8f))
                        .border(0.7.dp, emerald.copy(0.4f), RoundedCornerShape(12.dp))
                        .clickable { onPlayKahf(rec) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(rec.name, color = textMain, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("▶ استماع", color = emerald, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        } else {
            Text(
                "هذا القسم يفتح تلقائياً كل يوم جمعة بتوقيت الجزائر لإذاعة سورة الكهف كاملة، ويُغلق تلقائياً باقي الأيام. $countdown.",
                color = textAsh,
                fontSize = 11.sp
            )
        }
    }
}
