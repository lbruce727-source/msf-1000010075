package com.abdelhak.haktv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object MovieRepository {
    val GENRE_ORDER = listOf(
        "عائلي ورسوم", "خيال علمي", "مغامرات", "وثائقي", "دراما", "أكشن"
    )

    fun genreIcon(genre: String): String = when (genre) {
        "عائلي ورسوم" -> "🧸"
        "خيال علمي" -> "🚀"
        "مغامرات" -> "🧭"
        "وثائقي" -> "🌍"
        "دراما" -> "🎭"
        "أكشن" -> "💥"
        else -> "🎬"
    }

    // 100% VERIFIED FAMILY-SAFE LEGAL OPEN-SOURCE FILMS (2006–2023)
    // Blender Foundation Open Movies (Creative Commons) — zero adult content!
    private val CURATED_SAFE_FILMS = listOf(
        MovieItem(
            id = "BigBuckBunny_124",
            title = "Big Buck Bunny",
            genre = "عائلي ورسوم",
            year = "2008",
            description = "فيلم رسوم متحركة عائلي ممتع بجودة عالية عن أرنب لطيف يواجه ثلاثة قوارض مشاغبة في الغابة.",
            posterUrl = "https://archive.org/services/img/BigBuckBunny_124",
            source = "archive",
            downloads = 950000
        ),
        MovieItem(
            id = "Sintel",
            title = "Sintel",
            genre = "مغامرات",
            year = "2010",
            description = "رحلة مغامرة وفانتازيا مذهلة لفتاة شجاعة تبحث عن تنينها الصغير عبر عوالم خلابة.",
            posterUrl = "https://archive.org/services/img/Sintel",
            source = "archive",
            downloads = 880000
        ),
        MovieItem(
            id = "TearsOfSteel",
            title = "Tears of Steel",
            genre = "خيال علمي",
            year = "2012",
            description = "فيلم خيال علمي وأكشن مؤثر بصرياً تدور أحداثه في أمستردام المستقبلية حول محاولة إنقاذ العالم.",
            posterUrl = "https://archive.org/services/img/TearsOfSteel",
            source = "archive",
            downloads = 760000
        ),
        MovieItem(
            id = "ElephantsDream",
            title = "Elephants Dream",
            genre = "خيال علمي",
            year = "2006",
            description = "أول فيلم مفتوح المصدر من إنتاج Blender يدور حول شخصيتين داخل عالم ميكانيكي غامض.",
            posterUrl = "https://archive.org/services/img/ElephantsDream",
            source = "archive",
            downloads = 700000
        ),
        MovieItem(
            id = "CosmosLaundromat",
            title = "Cosmos Laundromat",
            genre = "دراما",
            year = "2015",
            description = "قصة خيالية ودرامية قصيرة حائزة على جوائز من استوديو Blender حول بداية جديدة غير متوقعة.",
            posterUrl = "https://archive.org/services/img/CosmosLaundromat",
            source = "archive",
            downloads = 620000
        ),
        MovieItem(
            id = "CaminandesLlamaDrama",
            title = "Caminandes: Llama Drama",
            genre = "عائلي ورسوم",
            year = "2013",
            description = "مغامرة كوميدية قصيرة مناسبة لكل أفراد العائلة مع حيوان اللاما في جبال باتاغونيا.",
            posterUrl = "https://archive.org/services/img/CaminandesLlamaDrama",
            source = "archive",
            downloads = 540000
        ),
        MovieItem(
            id = "CaminandesGranDillama",
            title = "Caminandes: Gran Dillama",
            genre = "عائلي ورسوم",
            year = "2013",
            description = "الجزء الثاني من سلسلة اللاما الكوميدية العائلية المليئة بالمواقف الطريفة.",
            posterUrl = "https://archive.org/services/img/CaminandesGranDillama",
            source = "archive",
            downloads = 510000
        ),
        MovieItem(
            id = "SpringBlenderOpenMovie",
            title = "Spring",
            genre = "مغامرات",
            year = "2019",
            description = "فيلم رسوم متحركة شاعري ومغامرة بصرية مبهرة عن فتاة راعية وكلبها في مواجهة قوى الطبيعة.",
            posterUrl = "https://archive.org/services/img/SpringBlenderOpenMovie",
            source = "archive",
            downloads = 590000
        ),
        MovieItem(
            id = "HeroBlenderOpenMovie",
            title = "HERO",
            genre = "أكشن",
            year = "2018",
            description = "قصة أكشن ومغامرة حماسية من إنتاج Blender Studio برسوم ثنائية وثلاثية الأبعاد.",
            posterUrl = "https://archive.org/services/img/HeroBlenderOpenMovie",
            source = "archive",
            downloads = 480000
        ),
        MovieItem(
            id = "CoffeeRunBlender",
            title = "Coffee Run",
            genre = "دراما",
            year = "2020",
            description = "فيلم قصير فني ودرامي يأخذ البطلة في رحلة عبر الزمن والذكريات مع كل رشفة قهوة.",
            posterUrl = "https://archive.org/services/img/CoffeeRunBlender",
            source = "archive",
            downloads = 460000
        )
    )

    private const val SAFE_EXCLUDE =
        "NOT subject:(adult OR nsfw OR erotic OR xxx OR porn OR hentai OR ecchi OR anime OR manga OR sexy OR mature OR fetish OR nudity OR bikini OR lingerie OR sensual OR sex OR gore OR horror OR slasher OR bdsm OR lesbian OR gay OR ova)"

    private data class SafeQuery(val genre: String, val query: String, val rows: Int = 18)

    // Strictly vetted educational / science / nature / NASA / Blender collections — NO unmoderated opensource_movies or animationandcartoons!
    private val SAFE_QUERIES = listOf(
        SafeQuery(
            "وثائقي",
            "mediatype:movies AND year:[2000 TO 2026] AND collection:(nasa OR smithsonian) $SAFE_EXCLUDE",
            20
        ),
        SafeQuery(
            "خيال علمي",
            "mediatype:movies AND year:[2000 TO 2026] AND collection:(nasa) AND subject:(space OR mars OR telescope OR science) $SAFE_EXCLUDE",
            16
        ),
        SafeQuery(
            "عائلي ورسوم",
            "mediatype:movies AND year:[2000 TO 2026] AND creator:(\"Blender Foundation\") $SAFE_EXCLUDE",
            16
        )
    )

    fun algiersTimeZone(): TimeZone = TimeZone.getTimeZone("Africa/Algiers")

    fun todayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = algiersTimeZone()
        return sdf.format(Date())
    }

    fun tonightMovieStatus(): Pair<Boolean, String> {
        val cal = Calendar.getInstance(algiersTimeZone())
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        val sec = cal.get(Calendar.SECOND)
        val nowSeconds = hour * 3600 + min * 60 + sec
        val startSeconds = 21 * 3600
        val endSeconds = 23 * 3600 + 30 * 60

        return if (nowSeconds in startSeconds..endSeconds) {
            true to "🔴 يُعرض الآن (21:00 بتوقيت الجزائر)"
        } else {
            val diff = if (nowSeconds < startSeconds) {
                startSeconds - nowSeconds
            } else {
                (24 * 3600 - nowSeconds) + startSeconds
            }
            val h = diff / 3600
            val m = (diff % 3600) / 60
            val s = diff % 60
            false to String.format(Locale.US, "متبقّي للعرض: %02d:%02d:%02d", h, m, s)
        }
    }

    fun pickTonightMovie(movies: List<MovieItem>, preferredId: String = ""): MovieItem? {
        val safeList = movies.filter { SafeFilter.isMovieSafe(it) }.ifEmpty { CURATED_SAFE_FILMS }
        if (preferredId.isNotBlank()) {
            safeList.firstOrNull { it.id == preferredId }?.let { return it }
        }
        val day = Calendar.getInstance(algiersTimeZone()).get(Calendar.DAY_OF_YEAR)
        return safeList[day % safeList.size]
    }

    private fun httpGet(urlStr: String, timeoutMs: Int = 12000): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AbdelhakTV/7.0")
            setRequestProperty("Accept", "application/json")
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            conn.disconnect()
            throw RuntimeException("HTTP $code")
        }
        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        conn.disconnect()
        return body
    }

    private fun extractModernYear(rawYear: String, title: String): Int? {
        val yRx = Regex("(20[0-2]\\d)")
        yRx.find(rawYear)?.value?.toIntOrNull()?.takeIf { it in 2000..2026 }?.let { return it }
        yRx.find(title)?.value?.toIntOrNull()?.takeIf { it in 2000..2026 }?.let { return it }
        return null
    }

    private fun cleanDesc(raw: String): String {
        return raw.replace(Regex("<[^>]*>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(360)
    }

    private fun fetchSafeQuery(gq: SafeQuery): List<MovieItem> {
        return try {
            val encQ = URLEncoder.encode(gq.query, "UTF-8")
            val url = "https://archive.org/advancedsearch.php?q=$encQ" +
                "&fl[]=identifier&fl[]=title&fl[]=year&fl[]=description&fl[]=downloads" +
                "&sort[]=year+desc&sort[]=downloads+desc&rows=${gq.rows}&page=1&output=json"
            val raw = httpGet(url)
            val docs = JSONObject(raw).optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
            buildList(docs.length()) {
                for (i in 0 until docs.length()) {
                    val d = docs.optJSONObject(i) ?: continue
                    val id = d.optString("identifier").trim()
                    val title = d.optString("title").trim()
                    if (id.isBlank() || title.isBlank()) continue
                    val modernYear = extractModernYear(d.optString("year", ""), title) ?: continue
                    val descObj = d.opt("description")
                    val descStr = when (descObj) {
                        is JSONArray -> descObj.optString(0, "")
                        is String -> descObj
                        else -> ""
                    }
                    val item = MovieItem(
                        id = id,
                        title = title,
                        genre = gq.genre,
                        year = modernYear.toString(),
                        description = cleanDesc(descStr),
                        posterUrl = "https://archive.org/services/img/$id",
                        streamUrl = "",
                        source = "archive",
                        downloads = d.optInt("downloads", 0)
                    )
                    if (SafeFilter.isMovieSafe(item)) add(item)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Returns strictly family-safe, verified 2000–2026 films (curated Blender + NASA/Smithsonian) */
    suspend fun fetchDailyCatalog(): List<MovieItem> = withContext(Dispatchers.IO) {
        val fetched = SAFE_QUERIES.map { q -> async { fetchSafeQuery(q) } }.awaitAll().flatten()
        (CURATED_SAFE_FILMS + fetched)
            .filter { SafeFilter.isMovieSafe(it) }
            .distinctBy { it.id }
            .sortedWith(compareByDescending<MovieItem> { it.year.toIntOrNull() ?: 0 }.thenByDescending { it.downloads })
    }

    fun getCuratedSafeFallback(): List<MovieItem> = CURATED_SAFE_FILMS

    suspend fun resolvePlayableUrl(movie: MovieItem): String? = withContext(Dispatchers.IO) {
        if (!SafeFilter.isMovieSafe(movie)) return@withContext null
        if (movie.streamUrl.startsWith("http://") || movie.streamUrl.startsWith("https://")) {
            return@withContext movie.streamUrl
        }
        try {
            val raw = httpGet("https://archive.org/metadata/${movie.id}", timeoutMs = 15000)
            val files = JSONObject(raw).optJSONArray("files") ?: return@withContext null
            val candidates = mutableListOf<Pair<Int, String>>()
            for (i in 0 until files.length()) {
                val f = files.optJSONObject(i) ?: continue
                val name = f.optString("name", "")
                val format = f.optString("format", "").lowercase()
                val lower = name.lowercase()
                if (!lower.endsWith(".mp4")) continue
                if ("sample" in lower || "trailer" in lower) continue
                if (SafeFilter.isBlocked(name, "", "")) continue
                val score = when {
                    "720" in format || "720" in lower -> 100
                    "h.264" in format && "hd" in format -> 95
                    "h.264" in format -> 90
                    lower.endsWith(".ia.mp4") -> 85
                    "mpeg4" in format && "512kb" !in lower -> 80
                    "512kb" in lower -> 60
                    else -> 50
                }
                val encoded = name.split("/").joinToString("/") { part ->
                    URLEncoder.encode(part, "UTF-8").replace("+", "%20")
                }
                candidates.add(score to "https://archive.org/download/${movie.id}/$encoded")
            }
            candidates.maxByOrNull { it.first }?.second
        } catch (_: Exception) {
            null
        }
    }

    suspend fun askGeminiDailyMoviePick(apiKey: String, movies: List<MovieItem>): String =
        withContext(Dispatchers.IO) {
            val safe = movies.filter { SafeFilter.isMovieSafe(it) }.ifEmpty { CURATED_SAFE_FILMS }
            val pick = pickTonightMovie(safe) ?: return@withContext "مكتبة أفلام آمنة ومناسبة لكل أفراد العائلة."
            val key = apiKey.trim()
            if (key.isBlank()) {
                return@withContext "فيلم السهرة (${pick.year} · ${pick.genre}): «${pick.title}» — 21:00 بتوقيت الجزائر."
            }
            try {
                val prompt = "أنت محرر عائلي لتطبيق Abdelhak TV. رشّح فيلم السهرة «${pick.title}» (${pick.year} - ${pick.genre}) في جملة واحدة قصيرة ومشّوقة بالعربية بدون نجوم أو رموز ماركداون."
                val payload = JSONObject().put(
                    "contents", JSONArray().put(
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    )
                )
                val models = listOf("gemini-3.5-flash-lite", "gemini-2.5-flash-lite", "gemini-2.5-flash")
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
                        if (txt.isNotBlank()) return@withContext SmartHealthEngine.cleanAiText(txt)
                    }
                    if (code == 401 || code == 403) break
                }
            } catch (_: Exception) {}
            "فيلم السهرة (${pick.year} · ${pick.genre}): «${pick.title}» — 21:00 بتوقيت الجزائر."
        }
}
