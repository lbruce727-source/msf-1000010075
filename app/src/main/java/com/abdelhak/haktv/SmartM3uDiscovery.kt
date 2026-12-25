package com.abdelhak.haktv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SmartM3uDiscovery {
    data class DiscoveryResult(
        val playlists: List<PlaylistSource>,
        val channels: List<TvChannel>,
        val blockedCount: Int,
        val sourceCount: Int,
        val summary: String
    )

    // Curated strictly legal, public, free M3U/M3U8 sources kept fresh every 15 minutes
    private val VERIFIED_PUBLIC_SOURCES = listOf(
        M3uParser.PackSource("🇩🇿 قنوات الجزائر", "https://iptv-org.github.io/iptv/countries/dz.m3u", hintCountry = "🇩🇿 الجزائر"),
        M3uParser.PackSource("🌍 باقة عربية شاملة", "https://iptv-org.github.io/iptv/languages/ara.m3u"),
        M3uParser.PackSource("🇲🇦 قنوات المغرب", "https://iptv-org.github.io/iptv/countries/ma.m3u", hintCountry = "🇲🇦 المغرب"),
        M3uParser.PackSource("🇹🇳 قنوات تونس", "https://iptv-org.github.io/iptv/countries/tn.m3u", hintCountry = "🇹🇳 تونس"),
        M3uParser.PackSource("🇪🇬 قنوات مصر", "https://iptv-org.github.io/iptv/countries/eg.m3u", hintCountry = "🇪🇬 مصر"),
        M3uParser.PackSource("🇸🇦 قنوات السعودية", "https://iptv-org.github.io/iptv/countries/sa.m3u", hintCountry = "🇸🇦 السعودية"),
        M3uParser.PackSource("🇶🇦 قنوات قطر", "https://iptv-org.github.io/iptv/countries/qa.m3u", hintCountry = "🇶🇦 قطر"),
        M3uParser.PackSource("🇦🇪 قنوات الإمارات", "https://iptv-org.github.io/iptv/countries/ae.m3u", hintCountry = "🇦🇪 الإمارات"),
        M3uParser.PackSource("⭐ Free-TV HD المختارة", "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8"),
        M3uParser.PackSource("⚽ رياضة عامة", "https://iptv-org.github.io/iptv/categories/sports.m3u", hintCategory = "رياضة"),
        M3uParser.PackSource("🎬 أفلام مجانية", "https://iptv-org.github.io/iptv/categories/movies.m3u", hintCategory = "أفلام"),
        M3uParser.PackSource("📺 مسلسلات وترفيه", "https://iptv-org.github.io/iptv/categories/series.m3u", hintCategory = "ترفيه"),
        M3uParser.PackSource("📰 أخبار", "https://iptv-org.github.io/iptv/categories/news.m3u", hintCategory = "أخبار"),
        M3uParser.PackSource("🧸 أطفال", "https://iptv-org.github.io/iptv/categories/kids.m3u", hintCategory = "أطفال"),
        M3uParser.PackSource("🕌 إسلامي وقرآن", "https://iptv-org.github.io/iptv/categories/religious.m3u", hintCategory = "إسلامي"),
        M3uParser.PackSource("🌍 وثائقي", "https://iptv-org.github.io/iptv/categories/documentary.m3u", hintCategory = "وثائقي"),
        M3uParser.PackSource("🇯🇴 قنوات الأردن", "https://iptv-org.github.io/iptv/countries/jo.m3u", hintCountry = "🇯🇴 الأردن"),
        M3uParser.PackSource("🇮🇶 قنوات العراق", "https://iptv-org.github.io/iptv/countries/iq.m3u", hintCountry = "🇮🇶 العراق"),
        M3uParser.PackSource("🇰🇼 قنوات الكويت", "https://iptv-org.github.io/iptv/countries/kw.m3u", hintCountry = "🇰🇼 الكويت"),
        M3uParser.PackSource("🇱🇧 قنوات لبنان", "https://iptv-org.github.io/iptv/countries/lb.m3u", hintCountry = "🇱🇧 لبنان"),
        M3uParser.PackSource("🇴🇲 قنوات عُمان", "https://iptv-org.github.io/iptv/countries/om.m3u", hintCountry = "🇴🇲 عُمان"),
        M3uParser.PackSource("🇧🇭 قنوات البحرين", "https://iptv-org.github.io/iptv/countries/bh.m3u", hintCountry = "🇧🇭 البحرين"),
        M3uParser.PackSource("🇱🇾 قنوات ليبيا", "https://iptv-org.github.io/iptv/countries/ly.m3u", hintCountry = "🇱🇾 ليبيا"),
        M3uParser.PackSource("🇸🇩 قنوات السودان", "https://iptv-org.github.io/iptv/countries/sd.m3u", hintCountry = "🇸🇩 السودان"),
        M3uParser.PackSource("🇫🇷 قنوات فرنسا", "https://iptv-org.github.io/iptv/countries/fr.m3u", hintCountry = "🇫🇷 فرنسا"),
        M3uParser.PackSource("🇪🇸 قنوات إسبانيا", "https://iptv-org.github.io/iptv/countries/es.m3u", hintCountry = "🇪🇸 إسبانيا"),
        M3uParser.PackSource("🇹🇷 قنوات تركيا", "https://iptv-org.github.io/iptv/countries/tr.m3u", hintCountry = "🇹🇷 تركيا"),
        M3uParser.PackSource("📺 قنوات عامة", "https://iptv-org.github.io/iptv/categories/general.m3u", hintCategory = "عام"),
        M3uParser.PackSource("🎭 ترفيه ومنوعات", "https://iptv-org.github.io/iptv/categories/entertainment.m3u", hintCategory = "ترفيه"),
        M3uParser.PackSource("🏛 ثقافة", "https://iptv-org.github.io/iptv/categories/culture.m3u", hintCategory = "ثقافة"),
        M3uParser.PackSource("🎓 تعليمية", "https://iptv-org.github.io/iptv/categories/education.m3u", hintCategory = "تعليم"),
        M3uParser.PackSource("🔬 علوم وتقنية", "https://iptv-org.github.io/iptv/categories/science.m3u", hintCategory = "وثائقي"),
        M3uParser.PackSource("🎨 أنمي وكرتون", "https://iptv-org.github.io/iptv/categories/animation.m3u", hintCategory = "أطفال")
    )

    private fun isTrustedFreeHost(url: String): Boolean {
        val u = url.lowercase().trim()
        if (!u.startsWith("https://")) return false
        if (!(u.endsWith(".m3u") || u.endsWith(".m3u8"))) return false
        val trusted = listOf(
            "iptv-org.github.io",
            "raw.githubusercontent.com/free-tv/",
            "raw.githubusercontent.com/iptv-org/",
            "raw.githubusercontent.com/junguler/",
            "raw.githubusercontent.com/samy"
        )
        return trusted.any { u.contains(it) }
    }

    private fun askGeminiForPublicM3uUrls(apiKey: String): List<M3uParser.PackSource> {
        val key = apiKey.trim()
        if (key.isBlank()) return emptyList()
        return try {
            val prompt = "List up to 5 verified, free, legal, public IPTV M3U or M3U8 playlist URLs hosted on iptv-org.github.io or raw.githubusercontent.com/Free-TV/IPTV focused on Arabic, Algerian, Saudi, Sports, Movies, or Kids channels. Output ONLY raw URLs, one per line, with no extra text."
            val payload = JSONObject().put(
                "contents", JSONArray().put(
                    JSONObject().put(
                        "parts", JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            val models = listOf("gemini-2.5-flash-lite", "gemini-2.5-flash")
            for (model in models) {
                val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$key"
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 10000
                    readTimeout = 12000
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("x-goog-api-key", key)
                }
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                conn.disconnect()
                if (code in 200..299) {
                    val txt = JSONObject(raw)
                        .optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        .orEmpty()
                    val urls = Regex("https://[^\\s\"'<>]+\\.m3u8?").findAll(txt)
                        .map { it.value.trimEnd('.', ',', ';', ')') }
                        .filter { isTrustedFreeHost(it) }
                        .distinct()
                        .take(5)
                        .toList()
                    if (urls.isNotEmpty()) {
                        return urls.mapIndexed { idx, u ->
                            val label = u.substringAfterLast('/').substringBefore('.').replaceFirstChar { it.uppercase() }
                            M3uParser.PackSource("🤖 AI · $label #${idx + 1}", u)
                        }
                    }
                }
                if (code == 401 || code == 403) break
            }
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun discoverAndFetchAll(geminiKey: String): DiscoveryResult = withContext(Dispatchers.IO) {
        val aiExtras = askGeminiForPublicM3uUrls(geminiKey)
        val combinedSources = (VERIFIED_PUBLIC_SOURCES + aiExtras)
            .distinctBy { it.url.lowercase().trim() }

        val (pls, chs, blocked) = M3uParser.fetchPackParallel(combinedSources)
        val aiTag = if (aiExtras.isNotEmpty()) " (+${aiExtras.size} عبر Gemini)" else ""
        val summary = "تم تحديث ${pls.size} قائمة مجانية$aiTag · ${chs.size} قناة آمنة"
        DiscoveryResult(
            playlists = pls,
            channels = chs,
            blockedCount = blocked,
            sourceCount = pls.size,
            summary = summary
        )
    }
}
