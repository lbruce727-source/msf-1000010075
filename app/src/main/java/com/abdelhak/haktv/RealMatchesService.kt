package com.abdelhak.haktv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Fetches REAL today's soccer fixtures & live scores from the public, keyless ESPN Scoreboard API.
 * Converts all kickoff times cleanly to Algeria timezone (Africa/Algiers).
 */
object RealMatchesService {
    private val LEAGUES = listOf(
        "uefa.champions" to "دوري أبطال أوروبا",
        "eng.1" to "الدوري الإنجليزي",
        "esp.1" to "الدوري الإسباني",
        "ita.1" to "الدوري الإيطالي",
        "fra.1" to "الدوري الفرنسي",
        "ger.1" to "الدوري الألماني"
    )

    private fun parseKickoffAlgiers(isoDate: String): String {
        return try {
            val patterns = listOf("yyyy-MM-dd'T'HH:mm'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")
            var parsed: java.util.Date? = null
            for (pat in patterns) {
                try {
                    val sdf = SimpleDateFormat(pat, Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                    parsed = sdf.parse(isoDate)
                    if (parsed != null) break
                } catch (_: Exception) {}
            }
            if (parsed == null) return ""
            val out = SimpleDateFormat("HH:mm", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Africa/Algiers")
            }
            out.format(parsed)
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun fetchTodayMatches(): List<MatchFixture> = withContext(Dispatchers.IO) {
        val result = mutableListOf<MatchFixture>()
        for ((code, leagueAr) in LEAGUES) {
            var conn: HttpURLConnection? = null
            try {
                val url = "https://site.api.espn.com/apis/site/v2/sports/soccer/$code/scoreboard"
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 6000
                    setRequestProperty("User-Agent", "AbdelhakTV/10.2")
                }
                if (conn.responseCode !in 200..299) continue
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val events = JSONObject(raw).optJSONArray("events") ?: continue
                for (i in 0 until events.length().coerceAtMost(8)) {
                    val ev = events.getJSONObject(i)
                    val id = "espn_${code}_${ev.optString("id", i.toString())}"
                    val dateIso = ev.optString("date")
                    val comp = ev.optJSONArray("competitions")?.optJSONObject(0) ?: continue
                    val comps = comp.optJSONArray("competitors") ?: continue
                    if (comps.length() < 2) continue

                    val c0 = comps.getJSONObject(0)
                    val c1 = comps.getJSONObject(1)
                    val homeObj = if (c0.optString("homeAway") == "home") c0 else c1
                    val awayObj = if (c0.optString("homeAway") == "home") c1 else c0

                    val homeName = homeObj.optJSONObject("team")?.optString("shortDisplayName")
                        ?.ifBlank { homeObj.optJSONObject("team")?.optString("displayName") } ?: continue
                    val awayName = awayObj.optJSONObject("team")?.optString("shortDisplayName")
                        ?.ifBlank { awayObj.optJSONObject("team")?.optString("displayName") } ?: continue

                    val statusType = ev.optJSONObject("status")?.optJSONObject("type")
                    val state = statusType?.optString("state").orEmpty() // pre, in, post
                    val detail = statusType?.optString("shortDetail").orEmpty()
                    val hScore = homeObj.optString("score")
                    val aScore = awayObj.optString("score")

                    val isLive = state == "in"
                    val timeLabel = when (state) {
                        "in" -> "🔴 $hScore-$aScore ($detail)"
                        "post" -> "انتهت $hScore-$aScore"
                        else -> parseKickoffAlgiers(dateIso).ifBlank { detail.ifBlank { "اليوم" } }
                    }

                    result.add(
                        MatchFixture(
                            id = id,
                            homeTeam = homeName,
                            awayTeam = awayName,
                            league = leagueAr,
                            timeLabel = timeLabel,
                            channelHint = "رياضة",
                            isLive = isLive
                        )
                    )
                }
            } catch (_: Exception) {
                // Skip unreachable league gracefully
            } finally {
                try { conn?.disconnect() } catch (_: Exception) {}
            }
        }
        result.sortedWith(compareByDescending<MatchFixture> { it.isLive }.thenBy { it.timeLabel })
    }
}
