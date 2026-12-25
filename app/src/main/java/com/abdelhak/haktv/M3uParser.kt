package com.abdelhak.haktv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

object M3uParser {
    val CATEGORY_ORDER = listOf(
        "رياضة", "أفلام", "ترفيه", "أخبار", "أطفال", "إسلامي", "وثائقي", "موسيقى", "ثقافة", "عام"
    )

    fun categoryIcon(cat: String): String = when (cat) {
        "رياضة" -> "⚽"
        "أفلام" -> "🎬"
        "ترفيه" -> "📺"
        "أخبار" -> "📰"
        "أطفال" -> "🧸"
        "إسلامي" -> "🕌"
        "وثائقي" -> "🌍"
        "موسيقى" -> "🎵"
        "ثقافة" -> "🎓"
        else -> "📡"
    }

    private fun fetchText(rawUrl: String): String {
        val conn = (URL(rawUrl.trim()).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 10000
            readTimeout = 20000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AbdelhakTV/4.0")
            setRequestProperty("Accept-Encoding", "identity")
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            conn.disconnect()
            throw RuntimeException("تعذّر تحميل الرابط (HTTP $code)")
        }
        val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        conn.disconnect()
        return text
    }

    private fun extractAttr(line: String, key: String): String {
        val keyIdx = line.indexOf("$key=", ignoreCase = true)
        if (keyIdx < 0) return ""
        val start = keyIdx + key.length + 1
        if (start >= line.length) return ""
        val first = line[start]
        return if (first == '"' || first == '\'') {
            val end = line.indexOf(first, start + 1)
            if (end > start) line.substring(start + 1, end).trim() else ""
        } else {
            val endSp = line.indexOfAny(charArrayOf(' ', ','), start)
            if (endSp > start) line.substring(start, endSp).trim() else line.substring(start).trim()
        }
    }

    private fun isSupportedStreamUrl(line: String): Boolean {
        val l = line.lowercase()
        return l.startsWith("http://") || l.startsWith("https://") || l.startsWith("rtsp://")
    }

    fun parseM3uText(raw: String, sourceId: String, hintCountry: String = "", hintCategory: String = ""): Pair<List<TvChannel>, Int> {
        val result = ArrayList<TvChannel>(512)
        val seenUrls = HashSet<String>(512)
        var blockedCount = 0

        var pendingName = ""
        var pendingRawGroup = ""
        var pendingLogo = ""
        var pendingCountry = ""

        BufferedReader(raw.reader()).use { reader ->
            while (true) {
                val rawLine = reader.readLine() ?: break
                val line = rawLine.trim()
                if (line.isEmpty()) continue
                when {
                    line.startsWith("#EXTINF", ignoreCase = true) -> {
                        pendingLogo = extractAttr(line, "tvg-logo")
                        pendingRawGroup = extractAttr(line, "group-title")
                        pendingCountry = extractAttr(line, "tvg-country")
                        pendingName = line.substringAfterLast(",", "").trim().ifBlank { "قناة مباشرة" }
                    }
                    line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                        val grp = line.substringAfter(":", "").trim()
                        if (grp.isNotBlank()) pendingRawGroup = grp
                    }
                    !line.startsWith("#") && isSupportedStreamUrl(line) -> {
                        if (seenUrls.add(line)) {
                            val nm = pendingName.ifBlank { "قناة ${result.size + 1}" }
                            val group = normalizeGroup(pendingRawGroup, nm, hintCategory)
                            if (SafeFilter.isBlocked(nm, group, line)) {
                                blockedCount++
                            } else {
                                val country = CountryDetector.detect(
                                    name = nm,
                                    group = pendingRawGroup,
                                    explicitCountry = pendingCountry.ifBlank { hintCountry }
                                )
                                val id = "${sourceId}_${line.hashCode()}"
                                result.add(
                                    TvChannel(
                                        id = id,
                                        name = nm,
                                        url = line,
                                        group = group,
                                        country = country,
                                        logoUrl = pendingLogo,
                                        sourceId = sourceId,
                                        isOnline = true
                                    )
                                )
                            }
                        }
                        pendingName = ""
                        pendingRawGroup = ""
                        pendingLogo = ""
                        pendingCountry = ""
                    }
                }
            }
        }
        return result to blockedCount
    }

    fun normalizeGroup(rawGroup: String, channelName: String = "", hintCategory: String = ""): String {
        val hay = "$rawGroup $channelName".lowercase()
        val res = when {
            "sport" in hay || "bein" in hay || "alkass" in hay || "al kass" in hay ||
                "ssc" in hay || "heddaf" in hay || "hedaf" in hay || "arryadia" in hay ||
                "arriyadia" in hay || "espn" in hay || "eurosport" in hay || "dazn" in hay ||
                "football" in hay || "soccer" in hay || "رياض" in hay || "مبار" in hay || "كأس" in hay -> "رياضة"

            "movie" in hay || "cinema" in hay || "film" in hay || "box office" in hay ||
                "hbo" in hay || "starz" in hay || "rotana cinema" in hay || "aflam" in hay ||
                "أفلام" in hay || "افلام" in hay || "سينما" in hay || "فيلم" in hay -> "أفلام"

            "kid" in hay || "child" in hay || "cartoon" in hay || "toons" in hay ||
                "spacetoon" in hay || "nickelodeon" in hay || "disney" in hay || "mbc3" in hay ||
                "mbc 3" in hay || "baraem" in hay || "jeem" in hay || "anime" in hay ||
                "animation" in hay || "toyoor" in hay || "karameesh" in hay ||
                "أطفال" in hay || "اطفال" in hay || "كرتون" in hay || "براعم" in hay || "سبيستون" in hay -> "أطفال"

            "relig" in hay || "islamic" in hay || "quran" in hay || "koran" in hay ||
                "makkah" in hay || "mecca" in hay || "sunnah" in hay || "iqraa" in hay ||
                "almajd" in hay || "resalah" in hay || "assadissa" in hay || "zitouna" in hay ||
                "إسلام" in hay || "اسلام" in hay || "قرآن" in hay || "قران" in hay ||
                "سنة" in hay || "مكة" in hay || "دين" in hay || "دينية" in hay -> "إسلامي"

            "news" in hay || "jazeera" in hay || "arabiya" in hay || "al24" in hay ||
                "al 24" in hay || "sky news" in hay || "bbc" in hay || "cnn" in hay ||
                "france24" in hay || "france 24" in hay || "cnbc" in hay || "echorouk news" in hay ||
                "ennahar" in hay || "hadath" in hay || "ekhbariya" in hay || "bloomberg" in hay ||
                "euronews" in hay || "press" in hay || "weather" in hay || "business" in hay ||
                "أخبار" in hay || "اخبار" in hay || "إخبار" in hay || "الجزيرة" in hay -> "أخبار"

            "doc" in hay || "nat geo" in hay || "national geo" in hay || "discovery" in hay ||
                "history" in hay || "science" in hay || "nature" in hay || "animal" in hay ||
                "travel" in hay || "وثائق" in hay || "تاريخ" in hay || "علوم" in hay -> "وثائقي"

            "music" in hay || "mtv" in hay || "melody" in hay || "mazzika" in hay ||
                "rotana music" in hay || "aghani" in hay || "fm" in hay || "radio" in hay ||
                "موسيقى" in hay || "أغاني" in hay || "اغاني" in hay || "راديو" in hay -> "موسيقى"

            "series" in hay || "drama" in hay || "entertainment" in hay || "comedy" in hay ||
                "lifestyle" in hay || "cooking" in hay || "samira" in hay || "mbc1" in hay ||
                "mbc2" in hay || "mbc4" in hay || "mbc max" in hay || "dmc" in hay || "cbc" in hay ||
                "مسلسلات" in hay || "دراما" in hay || "ترفيه" in hay || "منوعات" in hay ||
                "طبخ" in hay || "سميرة" in hay || "كوميديا" in hay -> "ترفيه"

            "educat" in hay || "cultur" in hay || "classic" in hay || "legislative" in hay ||
                "تعليم" in hay || "ثقاف" in hay || "معرف" in hay || "برلمان" in hay -> "ثقافة"

            else -> ""
        }
        return res.ifBlank { hintCategory.ifBlank { "عام" } }
    }

    fun fetchPlaylist(
        name: String,
        url: String,
        existingId: String = "",
        hintCountry: String = "",
        hintCategory: String = ""
    ): Triple<PlaylistSource, List<TvChannel>, Int> {
        val sid = existingId.ifBlank { "pl_" + UUID.randomUUID().toString().take(8) }
        val text = fetchText(url)
        val (channels, blocked) = parseM3uText(text, sid, hintCountry, hintCategory)
        if (channels.isEmpty()) {
            throw RuntimeException("لم يُعثر على قنوات آمنة وصالحة داخل هذه القائمة.")
        }
        val pl = PlaylistSource(
            id = sid,
            name = name.trim().ifBlank { "قائمة IPTV" },
            url = url.trim(),
            channelCount = channels.size
        )
        return Triple(pl, channels, blocked)
    }

    data class PackSource(
        val name: String,
        val url: String,
        val hintCountry: String = "",
        val hintCategory: String = ""
    )

    /** Fast parallel download & parse of multiple public legal playlists */
    suspend fun fetchPackParallel(sources: List<PackSource>): Triple<List<PlaylistSource>, List<TvChannel>, Int> =
        withContext(Dispatchers.IO) {
            val jobs = sources.map { src ->
                async {
                    runCatching {
                        fetchPlaylist(
                            name = src.name,
                            url = src.url,
                            existingId = "pack_${src.url.hashCode()}",
                            hintCountry = src.hintCountry,
                            hintCategory = src.hintCategory
                        )
                    }.getOrNull()
                }
            }
            val results = jobs.awaitAll().filterNotNull()
            val pls = results.map { it.first }
            val chs = results.flatMap { it.second }.distinctBy { it.url }
            val blocked = results.sumOf { it.third }
            Triple(pls, chs, blocked)
        }

    fun fetchRemoteConfigJson(url: String): Pair<String, List<TvChannel>> {
        val raw = fetchText(url).trim()
        val announcement: String
        val arr: JSONArray
        if (raw.startsWith("[")) {
            announcement = ""
            arr = JSONArray(raw)
        } else {
            val obj = JSONObject(raw)
            announcement = obj.optString("announcement", "")
            arr = obj.optJSONArray("channels") ?: JSONArray()
        }
        val list = buildList {
            for (i in 0 until arr.length()) {
                val c = arr.getJSONObject(i)
                val chUrl = c.optString("url").trim()
                val nm = c.optString("name", "قناة ${i + 1}")
                val grp = normalizeGroup(c.optString("group", "عام"), nm)
                val ctry = c.optString("country", "")
                if (isSupportedStreamUrl(chUrl) && !SafeFilter.isBlocked(nm, grp, chUrl)) {
                    add(
                        TvChannel(
                            id = "remote_${chUrl.hashCode()}",
                            name = nm,
                            url = chUrl,
                            group = grp,
                            country = CountryDetector.detect(nm, grp, ctry),
                            logoUrl = c.optString("logo", ""),
                            sourceId = "remote_json",
                            isOnline = true
                        )
                    )
                }
            }
        }
        return announcement to list
    }

    fun fetchRemotePopup(url: String): String {
        return try {
            val raw = fetchText(url).trim()
            if (raw.startsWith("{")) JSONObject(raw).optString("popup", "").trim() else ""
        } catch (_: Exception) { "" }
    }
}
