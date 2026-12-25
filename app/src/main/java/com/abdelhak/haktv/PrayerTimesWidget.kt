package com.abdelhak.haktv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import java.util.TimeZone

data class AlgerianWilaya(val arName: String, val enCity: String)

data class PrayerTimings(
    val fajr: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String
)

object PrayerTimesHelper {
    val WILAYAS = listOf(
        AlgerianWilaya("النعامة (المشرية)", "Mecheria"),
        AlgerianWilaya("أدرار", "Adrar"),
        AlgerianWilaya("الجزائر العاصمة", "Algiers"),
        AlgerianWilaya("وهران", "Oran"),
        AlgerianWilaya("قسنطينة", "Constantine"),
        AlgerianWilaya("عنابة", "Annaba"),
        AlgerianWilaya("سطيف", "Setif"),
        AlgerianWilaya("تلمسان", "Tlemcen"),
        AlgerianWilaya("بجاية", "Bejaia"),
        AlgerianWilaya("ورقلة", "Ouargla"),
        AlgerianWilaya("غرداية", "Ghardaia"),
        AlgerianWilaya("باتنة", "Batna"),
        AlgerianWilaya("بسكرة", "Biskra"),
        AlgerianWilaya("تيزي وزو", "Tizi Ouzou"),
        AlgerianWilaya("البليدة", "Blida"),
        AlgerianWilaya("الشلف", "Chlef"),
        AlgerianWilaya("سيدي بلعباس", "Sidi Bel Abbes"),
        AlgerianWilaya("بشار", "Bechar"),
        AlgerianWilaya("تمنراست", "Tamanrasset"),
        AlgerianWilaya("تبسة", "Tebessa")
    )

    val OFFLINE_FALLBACK = PrayerTimings("06:22", "12:55", "15:35", "17:58", "19:22")

    suspend fun fetchForCity(enCity: String): PrayerTimings = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(enCity, "UTF-8")
            val url = "https://api.aladhan.com/v1/timingsByCity?city=$encoded&country=Algeria&method=19"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "AbdelhakTV/9.3")
            }
            val code = conn.responseCode
            val raw = if (code in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() } else ""
            conn.disconnect()
            if (raw.isBlank()) return@withContext OFFLINE_FALLBACK
            val t = JSONObject(raw).getJSONObject("data").getJSONObject("timings")
            fun clean(k: String) = t.optString(k, "").substringBefore(" ").trim()
            PrayerTimings(
                fajr = clean("Fajr").ifBlank { OFFLINE_FALLBACK.fajr },
                dhuhr = clean("Dhuhr").ifBlank { OFFLINE_FALLBACK.dhuhr },
                asr = clean("Asr").ifBlank { OFFLINE_FALLBACK.asr },
                maghrib = clean("Maghrib").ifBlank { OFFLINE_FALLBACK.maghrib },
                isha = clean("Isha").ifBlank { OFFLINE_FALLBACK.isha }
            )
        } catch (_: Exception) {
            OFFLINE_FALLBACK
        }
    }

    fun nextPrayerLabel(p: PrayerTimings): Pair<String, String> {
        val tz = TimeZone.getTimeZone("Africa/Algiers")
        val now = Calendar.getInstance(tz)
        val nowMins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val list = listOf(
            "الفجر" to p.fajr,
            "الظهر" to p.dhuhr,
            "العصر" to p.asr,
            "المغرب" to p.maghrib,
            "العشاء" to p.isha
        )
        for ((name, time) in list) {
            val parts = time.split(":")
            val m = (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
            if (m > nowMins) {
                val diff = m - nowMins
                val h = diff / 60
                val rm = diff % 60
                return name to if (h > 0) "بعد ${h}س و ${rm}د" else "بعد ${rm}د"
            }
        }
        return "الفجر" to "غداً ${p.fajr}"
    }
}

@Composable
fun PrayerTimesCard(
    selectedWilaya: String,
    accentPrimary: Color,
    onChangeWilaya: (String) -> Unit
) {
    val card = Color(0xFF110E18)
    val emerald = Color(0xFF10D98D)
    val textMain = Color(0xFFF8F7FA)
    val textAsh = Color(0xFF9C98A8)

    val wilayaObj = remember(selectedWilaya) {
        PrayerTimesHelper.WILAYAS.firstOrNull { it.arName == selectedWilaya } ?: PrayerTimesHelper.WILAYAS.first()
    }
    var timings by remember(wilayaObj.enCity) { mutableStateOf(PrayerTimesHelper.OFFLINE_FALLBACK) }
    var nextInfo by remember { mutableStateOf(PrayerTimesHelper.nextPrayerLabel(PrayerTimesHelper.OFFLINE_FALLBACK)) }
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(wilayaObj.enCity) {
        timings = PrayerTimesHelper.fetchForCity(wilayaObj.enCity)
        nextInfo = PrayerTimesHelper.nextPrayerLabel(timings)
    }
    LaunchedEffect(timings) {
        while (true) {
            nextInfo = PrayerTimesHelper.nextPrayerLabel(timings)
            delay(30_000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(listOf(emerald.copy(0.18f), card.copy(alpha = 0.44f))))
            .border(0.8.dp, emerald.copy(0.45f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "🕌 ${wilayaObj.arName} ▼",
                color = accentPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showPicker = true }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
            Text(
                "الصلاة القادمة: ${nextInfo.first} (${nextInfo.second})",
                color = emerald,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(
                "الفجر" to timings.fajr,
                "الظهر" to timings.dhuhr,
                "العصر" to timings.asr,
                "المغرب" to timings.maghrib,
                "العشاء" to timings.isha
            ).forEach { (label, time) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, color = textAsh, fontSize = 9.sp)
                    Text(time, color = textMain, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showPicker) {
        Dialog(onDismissRequest = { showPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(card)
                    .border(1.dp, accentPrimary.copy(0.5f), RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("اختر ولايتك لحساب مواقيت الصلاة", color = accentPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PrayerTimesHelper.WILAYAS, key = { it.enCity }) { w ->
                        val sel = w.arName == wilayaObj.arName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) emerald.copy(0.22f) else Color(0xFF060509))
                                .border(0.7.dp, if (sel) emerald else Color.White.copy(0.12f), RoundedCornerShape(10.dp))
                                .clickable { onChangeWilaya(w.arName); showPicker = false }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(w.arName, color = if (sel) emerald else textMain, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            if (sel) Text("✓", color = emerald, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                TextButton(onClick = { showPicker = false }, modifier = Modifier.align(Alignment.End)) {
                    Text("إغلاق", color = accentPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
