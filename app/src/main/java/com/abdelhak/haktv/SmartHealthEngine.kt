package com.abdelhak.haktv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SmartHealthEngine {
    val USER_AGENTS = listOf(
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
        "VLC/3.0.20 LibVLC/3.0.20",
        "AbdelhakTV/8.3 (Android; ExoPlayer)"
    )

    /** Strips markdown bold/italic symbols (*, #, `) so banners look clean */
    fun cleanAiText(raw: String): String {
        return raw
            .replace(Regex("[*#`]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Real stream verification: measures latency (pingMs) and verifies that .m3u8
     * endpoints actually return #EXTM3U content (not an empty 200 OK dead link).
     */
    fun verifyStreamReal(rawUrl: String): Int {
        val isM3u8 = rawUrl.lowercase().contains(".m3u8") || rawUrl.lowercase().contains("hls")
        for (ua in USER_AGENTS.take(2)) {
            val start = System.currentTimeMillis()
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = if (isM3u8) "GET" else "HEAD"
                    instanceFollowRedirects = true
                    connectTimeout = 3500
                    readTimeout = 4000
                    setRequestProperty("User-Agent", ua)
                    if (isM3u8) setRequestProperty("Range", "bytes=0-511")
                }
                val code = conn.responseCode
                if (code !in 200..399 && code != 405 && code != 206) continue
                if (isM3u8 && code in 200..299) {
                    val buf = ByteArray(512)
                    val read = conn.inputStream.use { it.read(buf) }
                    if (read <= 0) continue
                    val snippet = String(buf, 0, read, Charsets.UTF_8)
                    if (!snippet.contains("#EXTM3U") && !snippet.contains("#EXT-X-")) continue
                }
                val ms = (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
                return ms
            } catch (_: Exception) {
                // try next User-Agent
            } finally {
                try { conn?.disconnect() } catch (_: Exception) {}
            }
        }
        return -1
    }

    data class HealthSweepResult(
        val channels: List<TvChannel>,
        val onlineCount: Int,
        val removedCount: Int
    )

    /**
     * Checks channels with real .m3u8 verification, promotes fastest working backup
     * server to primary URL, measures pingMs, and auto-prunes dead channels!
     */
    suspend fun checkAndPruneChannels(
        channels: List<TvChannel>,
        limit: Int = 140,
        maxFailsBeforeDelete: Int = 1
    ): HealthSweepResult = withContext(Dispatchers.IO) {
        if (channels.isEmpty()) return@withContext HealthSweepResult(channels, 0, 0)
        val head = channels.take(limit)
        val tail = channels.drop(limit)
        val checkedHead = mutableListOf<TvChannel>()
        var removedCount = 0

        head.chunked(20).forEach { wave ->
            val res = wave.map { ch ->
                async {
                    val candidates = (listOf(ch.url) + ch.backupUrls).distinct()
                    var bestUrl = ""
                    var bestPing = Int.MAX_VALUE
                    for (cand in candidates) {
                        val ms = verifyStreamReal(cand)
                        if (ms in 1 until bestPing) {
                            bestPing = ms
                            bestUrl = cand
                            if (ms < 500) break // fast winner found!
                        }
                    }
                    if (bestUrl.isNotBlank()) {
                        val rest = candidates.filterNot { it == bestUrl }
                        ch.copy(
                            url = bestUrl,
                            backupUrls = rest,
                            isOnline = true,
                            pingMs = bestPing,
                            failCount = 0
                        )
                    } else {
                        val nextFails = ch.failCount + 1
                        if (nextFails >= maxFailsBeforeDelete) {
                            null // auto-delete dead channel!
                        } else {
                            ch.copy(isOnline = false, pingMs = -1, failCount = nextFails)
                        }
                    }
                }
            }.awaitAll()
            res.forEach { item ->
                if (item == null) removedCount++ else checkedHead.add(item)
            }
        }

        val onlineCount = checkedHead.count { it.isOnline }
        val sortedHead = checkedHead.sortedWith(
            compareByDescending<TvChannel> { it.isOnline }
                .thenBy { if (it.pingMs > 0) it.pingMs else 999_999 }
        )
        HealthSweepResult(
            channels = sortedHead + tail,
            onlineCount = onlineCount,
            removedCount = removedCount
        )
    }

    /** Backwards-compatible wrapper */
    suspend fun checkChannelsHealth(channels: List<TvChannel>, limit: Int = 120): Pair<List<TvChannel>, Int> {
        val r = checkAndPruneChannels(channels, limit = limit, maxFailsBeforeDelete = 1)
        return r.channels to r.onlineCount
    }

    fun findFastestChannels(channels: List<TvChannel>, limit: Int = 10): List<TvChannel> {
        return channels
            .filter { it.isOnline && it.pingMs > 0 }
            .sortedBy { it.pingMs }
            .take(limit)
    }

    /** Groups channels that share the same normalized name into backupUrls (multi-server!) */
    fun mergeBackupServers(list: List<TvChannel>): List<TvChannel> {
        val grouped = linkedMapOf<String, MutableList<TvChannel>>()
        list.forEach { ch ->
            val key = ch.name.lowercase()
                .replace(Regex("\\([^)]*\\)"), "")
                .replace(Regex("[^a-z0-9\u0600-\u06FF]+"), "")
                .trim()
                .ifBlank { ch.url }
            grouped.getOrPut(key) { mutableListOf() }.add(ch)
        }
        return grouped.values.map { items ->
            val primary = items.sortedWith(
                compareByDescending<TvChannel> { it.isOnline }
                    .thenBy { if (it.pingMs > 0) it.pingMs else 999_999 }
            ).first()
            val backups = (items.map { it.url } + items.flatMap { it.backupUrls })
                .filter { it.isNotBlank() && it != primary.url }
                .distinct()
                .take(5)
            primary.copy(backupUrls = backups)
        }
    }

    fun askGeminiStatus(apiKey: String, total: Int, onlineSample: Int, checkedSample: Int): Result<String> {
        return try {
            val key = apiKey.trim()
            if (key.isBlank()) {
                return Result.success(
                    "فحص ذكي حقيقي: $onlineSample من أصل $checkedSample قناة شغّالة (من إجمالي $total قناة) مرتّبة بالأسرع استجابة."
                )
            }
            val prompt = "أنت مساعد ذكي لتطبيق تلفاز مباشر اسمُه Abdelhak TV. لديك $total قناة، تم فحص $checkedSample قناة فكان منها $onlineSample شغّالة. اكتب جملة عربية قصيرة وواضحة بدون أي رموز نجوم أو تنسيق ماركداون حول جودة السيرفرات."
            val payload = JSONObject().put(
                "contents", JSONArray().put(
                    JSONObject().put(
                        "parts", JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            val models = listOf("gemini-3.5-flash-lite", "gemini-2.5-flash-lite", "gemini-2.5-flash")
            var lastCode = 0
            for (model in models) {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$key"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 12000
                    readTimeout = 15000
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("x-goog-api-key", key)
                }
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                lastCode = code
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
                    if (txt.isNotBlank()) return Result.success(cleanAiText(txt))
                }
                if (code == 401 || code == 403) break
            }
            Result.success("فحص محلي: $onlineSample/$checkedSample قناة متجاوبة الآن (تعذّر الوصول لـ Gemini: HTTP $lastCode).")
        } catch (_: Exception) {
            Result.success("فحص محلي: $onlineSample/$checkedSample قناة متجاوبة الآن.")
        }
    }
}
