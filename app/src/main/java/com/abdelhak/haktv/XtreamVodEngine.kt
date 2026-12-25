package com.abdelhak.haktv

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class VodItem(
    val id: String,
    val title: String,
    val streamUrl: String,
    val posterUrl: String = "",
    val category: String = "أفلام",
    val year: String = "",
    val rating: String = "",
    val overview: String = "",
    val isSeries: Boolean = false,
    val source: String = "VOD"
)

object XtreamVodEngine {
    const val VOD_REFRESH_INTERVAL_MS = 15 * 60 * 1000L // 15 minutes

    private fun httpGet(url: String, timeoutMs: Int = 10_000): String {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs + 4000
                setRequestProperty("User-Agent", "AbdelhakTV-VOD/10.5")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else ""
        } catch (_: Exception) {
            ""
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    /**
     * Fetches movies & series from a user-provided AUTHORIZED Xtream Codes server.
     */
    suspend fun fetchXtreamLibrary(
        serverUrl: String,
        username: String,
        password: String
    ): List<VodItem> = withContext(Dispatchers.IO) {
        val base = serverUrl.trim().trimEnd('/')
        val u = username.trim()
        val p = password.trim()
        if (base.isBlank() || u.isBlank() || p.isBlank()) return@withContext emptyList()
        if (!base.startsWith("http://") && !base.startsWith("https://")) return@withContext emptyList()

        val uEnc = URLEncoder.encode(u, "UTF-8")
        val pEnc = URLEncoder.encode(p, "UTF-8")
        val result = mutableListOf<VodItem>()

        // 1) VOD Movies
        val moviesRaw = httpGet("$base/player_api.php?username=$uEnc&password=$pEnc&action=get_vod_streams")
        if (moviesRaw.startsWith("[")) {
            runCatching {
                val arr = JSONArray(moviesRaw)
                val max = minOf(arr.length(), 150)
                for (i in 0 until max) {
                    val o = arr.getJSONObject(i)
                    val sid = o.optInt("stream_id", 0)
                    val ext = o.optString("container_extension", "mp4").ifBlank { "mp4" }
                    val name = o.optString("name", "").trim()
                    if (sid <= 0 || name.isBlank()) continue
                    if (SafeFilter.isBlocked(name, o.optString("category_name", ""), "")) continue
                    result.add(
                        VodItem(
                            id = "xm_$sid",
                            title = name,
                            streamUrl = "$base/movie/$u/$p/$sid.$ext",
                            posterUrl = o.optString("stream_icon", ""),
                            category = "أفلام (Xtream)",
                            rating = o.optString("rating", ""),
                            isSeries = false,
                            source = "Xtream"
                        )
                    )
                }
            }
        }

        // 2) Series
        val seriesRaw = httpGet("$base/player_api.php?username=$uEnc&password=$pEnc&action=get_series")
        if (seriesRaw.startsWith("[")) {
            runCatching {
                val arr = JSONArray(seriesRaw)
                val max = minOf(arr.length(), 120)
                for (i in 0 until max) {
                    val o = arr.getJSONObject(i)
                    val sid = o.optInt("series_id", 0)
                    val name = o.optString("name", "").trim()
                    if (sid <= 0 || name.isBlank()) continue
                    if (SafeFilter.isBlocked(name, "", "")) continue
                    result.add(
                        VodItem(
                            id = "xs_$sid",
                            title = name,
                            streamUrl = "", // series catalog entry (episode fetch on demand if needed)
                            posterUrl = o.optString("cover", ""),
                            category = "مسلسلات (Xtream)",
                            year = o.optString("releaseDate", "").take(4),
                            rating = o.optString("rating", ""),
                            overview = o.optString("plot", ""),
                            isSeries = true,
                            source = "Xtream"
                        )
                    )
                }
            }
        }
        result
    }

    /**
     * Parses user-provided M3U VOD playlist for MP4/MKV/HLS movie & series entries.
     */
    suspend fun fetchM3uVod(m3uUrl: String): List<VodItem> = withContext(Dispatchers.IO) {
        val clean = m3uUrl.trim()
        if (!clean.startsWith("http")) return@withContext emptyList()
        val raw = httpGet(clean, timeoutMs = 12_000)
        if (raw.isBlank()) return@withContext emptyList()

        val out = mutableListOf<VodItem>()
        val lines = raw.lineSequence().iterator()
        var pendingTitle = ""
        var pendingGroup = "أفلام (M3U)"
        var pendingLogo = ""
        while (lines.hasNext() && out.size < 200) {
            val ln = lines.next().trim()
            if (ln.startsWith("#EXTINF")) {
                pendingTitle = ln.substringAfterLast(",").trim()
                pendingGroup = Regex("group-title=\"([^\"]+)\"").find(ln)?.groupValues?.get(1)?.ifBlank { "أفلام (M3U)" } ?: "أفلام (M3U)"
                pendingLogo = Regex("tvg-logo=\"([^\"]+)\"").find(ln)?.groupValues?.get(1).orEmpty()
            } else if (ln.startsWith("http") && pendingTitle.isNotBlank()) {
                val lowerUrl = ln.lowercase()
                val looksVod = lowerUrl.contains(".mp4") || lowerUrl.contains(".mkv") || lowerUrl.contains("/movie/") || lowerUrl.contains("/series/") ||
                    pendingGroup.contains("movie", ignoreCase = true) || pendingGroup.contains("film", ignoreCase = true) ||
                    pendingGroup.contains("أفلام") || pendingGroup.contains("افلام") || pendingGroup.contains("مسلسل")
                if (looksVod && !SafeFilter.isBlocked(pendingTitle, pendingGroup, ln)) {
                    val isSer = pendingGroup.contains("series", ignoreCase = true) || pendingGroup.contains("مسلسل")
                    out.add(
                        VodItem(
                            id = "mv_${out.size}_${pendingTitle.hashCode()}",
                            title = pendingTitle,
                            streamUrl = ln,
                            posterUrl = pendingLogo,
                            category = pendingGroup,
                            isSeries = isSer,
                            source = "M3U VOD"
                        )
                    )
                }
                pendingTitle = ""
            }
        }
        out
    }

    /**
     * Fetches trending modern movies & series metadata from TMDB using user's free API key.
     * Note: TMDB provides posters, Arabic descriptions, ratings & official trailer discovery only.
     */
    suspend fun fetchTmdbTrending(apiKey: String): List<VodItem> = withContext(Dispatchers.IO) {
        val k = apiKey.trim()
        if (k.isBlank()) return@withContext emptyList()
        val raw = httpGet("https://api.themoviedb.org/3/trending/all/week?api_key=${URLEncoder.encode(k, "UTF-8")}&language=ar")
        if (raw.isBlank()) return@withContext emptyList()
        runCatching {
            val arr = JSONObject(raw).optJSONArray("results") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until minOf(arr.length(), 40)) {
                    val o = arr.getJSONObject(i)
                    if (o.optBoolean("adult", false)) continue
                    val title = o.optString("title").ifBlank { o.optString("name") }.trim()
                    if (title.isBlank()) continue
                    val mediaType = o.optString("media_type", "movie")
                    val poster = o.optString("poster_path", "").let { if (it.isNotBlank()) "https://image.tmdb.org/t/p/w500$it" else "" }
                    val year = o.optString("release_date").ifBlank { o.optString("first_air_date") }.take(4)
                    val vote = String.format(Locale.US, "%.1f", o.optDouble("vote_average", 0.0))
                    val id = o.optInt("id", i)
                    add(
                        VodItem(
                            id = "tmdb_${mediaType}_$id",
                            title = title,
                            streamUrl = "https://www.themoviedb.org/$mediaType/$id",
                            posterUrl = poster,
                            category = if (mediaType == "tv") "مسلسلات 2025/2026" else "أفلام حديثة",
                            year = year,
                            rating = "⭐ $vote",
                            overview = o.optString("overview", ""),
                            isSeries = mediaType == "tv",
                            source = "TMDB"
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Fetches legal public-domain movies & documentaries directly playable from Internet Archive (archive.org).
     */
    suspend fun fetchPublicDomainArchive(query: String = "documentary OR animation OR classic"): List<VodItem> =
        withContext(Dispatchers.IO) {
            val q = URLEncoder.encode("mediatype:(movies) AND ($query)", "UTF-8")
            val url = "https://archive.org/advancedsearch.php?q=$q&fl[]=identifier&fl[]=title&fl[]=year&rows=24&page=1&output=json"
            val raw = httpGet(url)
            if (raw.isBlank()) return@withContext emptyList()
            runCatching {
                val docs = JSONObject(raw).optJSONObject("response")?.optJSONArray("docs") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until docs.length()) {
                        val o = docs.getJSONObject(i)
                        val ident = o.optString("identifier", "").trim()
                        val title = o.optString("title", "").trim()
                        if (ident.isBlank() || title.isBlank()) continue
                        if (SafeFilter.isBlocked(title, "archive", ident)) continue
                        add(
                            VodItem(
                                id = "arc_$ident",
                                title = title,
                                streamUrl = "https://archive.org/download/$ident/$ident.mp4",
                                posterUrl = "https://archive.org/services/img/$ident",
                                category = "مجاني قانوني",
                                year = o.optString("year", ""),
                                isSeries = false,
                                source = "Archive"
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
}

@Composable
fun VodLibraryDialog(
    onPlayStream: (title: String, url: String) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val bg = Color(0xFF070910)
    val card = Color(0xFF111624)
    val cyan = Color(0xFF00E5FF)
    val gold = Color(0xFFFBBF24)
    val emerald = Color(0xFF10D98D)
    val textMain = Color(0xFFF8F7FA)
    val textAsh = Color(0xFF9C98A8)

    var selectedTab by remember { mutableStateOf(0) } // 0 = My VOD (Xtream/M3U), 1 = TMDB Modern, 2 = Archive Free
    var searchQ by remember { mutableStateOf("") }
    var showConfig by remember { mutableStateOf(false) }

    var xtServer by remember { mutableStateOf(HakTvStore.getXtreamServer(ctx)) }
    var xtUser by remember { mutableStateOf(HakTvStore.getXtreamUser(ctx)) }
    var xtPass by remember { mutableStateOf(HakTvStore.getXtreamPass(ctx)) }
    var m3uVodUrl by remember { mutableStateOf(HakTvStore.getVodM3uUrl(ctx)) }
    var tmdbKey by remember { mutableStateOf(HakTvStore.getTmdbApiKey(ctx)) }
    var lastSyncMs by remember { mutableStateOf(HakTvStore.getLastVodSyncMs(ctx)) }

    var myVodItems by remember { mutableStateOf<List<VodItem>>(emptyList()) }
    var tmdbItems by remember { mutableStateOf<List<VodItem>>(emptyList()) }
    var archiveItems by remember { mutableStateOf<List<VodItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("") }

    fun syncAll(force: Boolean = false) {
        scope.launch {
            loading = true
            statusMsg = "جارٍ تحديث المكتبة..."
            val combined = mutableListOf<VodItem>()
            if (xtServer.isNotBlank() && xtUser.isNotBlank() && xtPass.isNotBlank()) {
                combined.addAll(XtreamVodEngine.fetchXtreamLibrary(xtServer, xtUser, xtPass))
            }
            if (m3uVodUrl.isNotBlank()) {
                combined.addAll(XtreamVodEngine.fetchM3uVod(m3uVodUrl))
            }
            myVodItems = combined
            if (tmdbKey.isNotBlank()) {
                tmdbItems = XtreamVodEngine.fetchTmdbTrending(tmdbKey)
            }
            if (archiveItems.isEmpty() || force) {
                archiveItems = XtreamVodEngine.fetchPublicDomainArchive()
            }
            val now = System.currentTimeMillis()
            lastSyncMs = now
            HakTvStore.setLastVodSyncMs(ctx, now)
            loading = false
            statusMsg = "تم التحديث ✅ (${myVodItems.size} من قائمتك · ${tmdbItems.size} حديث · ${archiveItems.size} مجاني)"
        }
    }

    LaunchedEffect(Unit) { syncAll(false) }

    val fmt = remember { SimpleDateFormat("HH:mm", Locale.US) }
    val activeList = when (selectedTab) {
        0 -> myVodItems
        1 -> tmdbItems
        else -> archiveItems
    }.filter { searchQ.isBlank() || it.title.contains(searchQ, ignoreCase = true) || it.category.contains(searchQ, ignoreCase = true) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(22.dp))
                .background(bg)
                .border(1.dp, cyan.copy(0.4f), RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("🎬 مكتبة الأفلام والمسلسلات (VOD)", color = cyan, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                    val syncTxt = if (lastSyncMs > 0L) "آخر تحديث تلقائي: ${fmt.format(Date(lastSyncMs))} (كل 15د)" else "تحديث تلقائي كل 15 دقيقة"
                    Text(syncTxt, color = textAsh, fontSize = 10.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("⚙️", fontSize = 16.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(card).clickable { showConfig = !showConfig }.padding(6.dp))
                    Text("🔄", fontSize = 16.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(card).clickable { syncAll(true) }.padding(6.dp))
                    Text("✕", color = textMain, fontSize = 16.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(card).clickable { onDismiss() }.padding(horizontal = 8.dp, vertical = 6.dp))
                }
            }

            if (showConfig) {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(card).padding(10.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("إعداد قوائمك الخاصة (Xtream / M3U VOD / TMDB)", color = gold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = xtServer, onValueChange = { xtServer = it }, label = { Text("رابط سيرفر Xtream (http://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = cyan, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = textMain, unfocusedTextColor = textMain))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = xtUser, onValueChange = { xtUser = it }, label = { Text("اسم المستخدم") }, singleLine = true, modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = cyan, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = textMain, unfocusedTextColor = textMain))
                        OutlinedTextField(value = xtPass, onValueChange = { xtPass = it }, label = { Text("كلمة المرور") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = cyan, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = textMain, unfocusedTextColor = textMain))
                    }
                    OutlinedTextField(value = m3uVodUrl, onValueChange = { m3uVodUrl = it }, label = { Text("رابط M3U VOD (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = emerald, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = textMain, unfocusedTextColor = textMain))
                    OutlinedTextField(value = tmdbKey, onValueChange = { tmdbKey = it }, label = { Text("مفتاح TMDB API المجاني (لأحدث الأفلام)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = textMain, unfocusedTextColor = textMain))
                    Button(
                        onClick = {
                            HakTvStore.setXtreamConfig(ctx, xtServer, xtUser, xtPass)
                            HakTvStore.setVodM3uUrl(ctx, m3uVodUrl)
                            HakTvStore.setTmdbApiKey(ctx, tmdbKey)
                            showConfig = false
                            syncAll(true)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = cyan),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حفظ وتحديث المكتبة الآن", color = bg, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp) }
                }
            }

            // Tab pills
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("قائمتي (${myVodItems.size})", "أحدث الأفلام TMDB (${tmdbItems.size})", "مجاني مباشر (${archiveItems.size})").forEachIndexed { idx, lbl ->
                    val sel = selectedTab == idx
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (sel) cyan.copy(0.22f) else card).border(0.9.dp, if (sel) cyan else Color.White.copy(0.14f), RoundedCornerShape(50)).clickable { selectedTab = idx }.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) { Text(lbl, color = if (sel) cyan else textMain, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }

            OutlinedTextField(
                value = searchQ,
                onValueChange = { searchQ = it },
                placeholder = { Text("ابحث عن فيلم أو مسلسل...", color = textAsh, fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = cyan, unfocusedBorderColor = Color.White.copy(0.14f), focusedTextColor = textMain, unfocusedTextColor = textMain)
            )

            if (statusMsg.isNotBlank()) Text(statusMsg, color = if (loading) gold else emerald, fontSize = 10.5.sp)

            if (activeList.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val hint = when (selectedTab) {
                            0 -> "أضف رابط Xtream أو M3U VOD الخاص بك من أيقونة ⚙️ ليتم تحديثه تلقائياً كل 15 دقيقة"
                            1 -> "أضف مفتاح TMDB المجاني من ⚙️ لعرض أحدث أفلام ومسلسلات 2025/2026 والتريلرات الرسمية"
                            else -> if (loading) "جارٍ جلب الأفلام المجانية..." else "اضغط 🔄 لإعادة جلب الأفلام المجانية"
                        }
                        Text(hint, color = textAsh, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 18.dp))
                        if (selectedTab != 2) {
                            OutlinedButton(onClick = { showConfig = true }) { Text("فتح الإعدادات ⚙️", color = cyan, fontSize = 11.5.sp) }
                        }
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(activeList, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(card).border(0.7.dp, Color.White.copy(0.1f), RoundedCornerShape(14.dp)).clickable {
                                if (item.source == "TMDB") {
                                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.streamUrl))) }
                                } else if (item.streamUrl.isNotBlank()) {
                                    onPlayStream(item.title, item.streamUrl)
                                } else {
                                    Toast.makeText(ctx, "مسلسل: أضف رابط الحلقات أو استخدم قائمة M3U VOD المباشرة", Toast.LENGTH_SHORT).show()
                                }
                            }.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.title, color = textMain, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val meta = listOfNotNull(
                                    item.category.ifBlank { null },
                                    item.year.ifBlank { null },
                                    item.rating.ifBlank { null }
                                ).joinToString(" · ")
                                Text(meta, color = gold, fontSize = 10.sp)
                                if (item.overview.isNotBlank()) {
                                    Text(item.overview, color = textAsh, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (item.source == "TMDB") gold.copy(0.2f) else emerald.copy(0.2f)).padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    if (item.source == "TMDB") "تفاصيل ↗" else "تشغيل ▶",
                                    color = if (item.source == "TMDB") gold else emerald,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
