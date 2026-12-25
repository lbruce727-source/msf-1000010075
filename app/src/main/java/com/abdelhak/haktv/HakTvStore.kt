package com.abdelhak.haktv

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object HakTvStore {
    private const val PREFS = "abdelhak_tv_v3_prefs"
    private const val CACHE_FILE = "channels_cache_v4.json"
    private const val MOVIES_CACHE_FILE = "movies_cache_v7_safe.json"
    private const val KEY_CHANNELS_LEGACY = "channels_v3"
    private const val KEY_PLAYLISTS = "playlists_v3"
    private const val KEY_MATCHES = "matches_v3"
    private const val KEY_FAVS = "favorites_v3"
    private const val KEY_MOVIE_FAVS = "movie_favs_v7"
    private const val KEY_RECENTS = "recents_v3"
    private const val KEY_ANNOUNCEMENT = "announcement_v9"
    private const val KEY_REMOTE_JSON = "remote_json_v3"
    private const val KEY_OWNER_PIN = "owner_pin_v4"
    private const val KEY_DEVICE_ID = "device_id_v95"
    private const val KEY_ENTRY_CODE = "entry_code_v8"
    private const val KEY_THEME = "app_theme_v8"
    private const val KEY_KIDS_MODE = "kids_mode_v8"
    private const val KEY_DATA_SAVER = "data_saver_v8"
    private const val KEY_MOVIE_POSITIONS = "movie_positions_v8"
    private const val KEY_SEARCH_HISTORY = "search_history_v8"
    private const val KEY_AUTO_REFRESH = "auto_refresh_v3"
    private const val KEY_REFRESH_MINUTES = "refresh_minutes_v6"
    private const val KEY_GEMINI_KEY = "gemini_key_v3"
    private const val KEY_AI_NOTE = "ai_note_v3"
    private const val KEY_MOVIE_AI_NOTE = "movie_ai_note_v7"
    private const val KEY_MOVIE_SYNC_DATE = "movie_sync_date_v7"
    private const val KEY_TONIGHT_MOVIE_ID = "tonight_movie_id_v7"
    private const val KEY_HIDE_OFFLINE = "hide_offline_v3"
    private const val KEY_WINNER_SERVERS = "winner_servers_v83"
    private const val KEY_WINNER_QUALITY = "winner_quality_v1011"
    private const val KEY_WILAYA = "selected_wilaya_v93"
    private const val KEY_LAST_POPUP = "last_seen_popup_v93"
    private const val KEY_AUTO_LANDSCAPE = "auto_landscape_v93"
    private const val KEY_ZOOM_MODE = "preferred_zoom_v93"
    private const val KEY_EYE_COMFORT = "eye_comfort_v93"
    private const val KEY_INTRO_SOUND = "intro_sound_enabled_v97"
    private const val KEY_CHAT_NICK = "chat_nick_v93"
    private const val KEY_CHAT_MSGS = "chat_msgs_v93"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun cacheFile(ctx: Context) = File(ctx.filesDir, CACHE_FILE)
    private fun moviesCacheFile(ctx: Context) = File(ctx.filesDir, MOVIES_CACHE_FILE)

    /** Purges old unmoderated v5/v6 movie caches so no unsafe entries ever survive an upgrade */
    fun purgeLegacyMovieCaches(ctx: Context) {
        listOf("movies_cache_v5.json", "movies_cache_v6.json", "movies_cache_v5.json.tmp", "movies_cache_v6.json.tmp").forEach { name ->
            try {
                val f = File(ctx.filesDir, name)
                if (f.exists()) f.delete()
            } catch (_: Exception) {}
        }
    }

    private fun parseChannelsJson(raw: String): List<TvChannel> {
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val bArr = o.optJSONArray("backupUrls")
                    val backups = if (bArr != null && bArr.length() > 0) {
                        buildList(bArr.length()) {
                            for (k in 0 until bArr.length()) {
                                val u = bArr.optString(k)
                                if (u.isNotBlank()) add(u)
                            }
                        }
                    } else emptyList()
                    val ch = TvChannel(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        url = o.optString("url"),
                        group = o.optString("group", "عام"),
                        country = o.optString("country", "🌍 دول أخرى"),
                        logoUrl = o.optString("logoUrl", ""),
                        sourceId = o.optString("sourceId", "manual"),
                        isOnline = o.optBoolean("isOnline", true),
                        backupUrls = backups,
                        pingMs = o.optInt("pingMs", -1),
                        failCount = o.optInt("failCount", 0)
                    )
                    if (SafeFilter.isChannelSafe(ch)) add(ch)
                }
            }
        } catch (_: Exception) { emptyList() }
    }

    fun getChannels(ctx: Context): List<TvChannel> {
        val f = cacheFile(ctx)
        if (f.exists() && f.length() > 2) {
            return try {
                parseChannelsJson(f.bufferedReader(Charsets.UTF_8).use { it.readText() })
            } catch (_: Exception) { emptyList() }
        }
        val legacy = sp(ctx).getString(KEY_CHANNELS_LEGACY, null) ?: return emptyList()
        val migrated = parseChannelsJson(legacy)
        if (migrated.isNotEmpty()) saveChannels(ctx, migrated)
        return migrated
    }

    fun saveChannels(ctx: Context, list: List<TvChannel>) {
        val arr = JSONArray()
        list.asSequence()
            .filter { SafeFilter.isChannelSafe(it) }
            .sortedWith(
                compareByDescending<TvChannel> { it.isOnline }
                    .thenByDescending { it.country == "🇩🇿 الجزائر" }
                    .thenByDescending { it.group == "رياضة" }
                    .thenByDescending { it.country.contains("السعودية") || it.country.contains("مصر") || it.country.contains("المغرب") || it.country.contains("تونس") || it.country.contains("قطر") || it.country.contains("الإمارات") }
                    .thenBy { if (it.pingMs > 0) it.pingMs else 999_999 }
            )
            .take(8000)
            .forEach { c ->
                val bArr = JSONArray()
                c.backupUrls.forEach { bArr.put(it) }
                arr.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("name", c.name)
                        .put("url", c.url)
                        .put("group", c.group)
                        .put("country", c.country)
                        .put("logoUrl", c.logoUrl)
                        .put("sourceId", c.sourceId)
                        .put("isOnline", c.isOnline)
                        .put("backupUrls", bArr)
                        .put("pingMs", c.pingMs)
                        .put("failCount", c.failCount)
                )
            }
        try {
            val tmp = File(ctx.filesDir, "$CACHE_FILE.tmp")
            tmp.bufferedWriter(Charsets.UTF_8).use { it.write(arr.toString()) }
            tmp.renameTo(cacheFile(ctx))
        } catch (_: Exception) {
            try { cacheFile(ctx).writeText(arr.toString(), Charsets.UTF_8) } catch (_: Exception) {}
        }
    }

    fun getMovies(ctx: Context): List<MovieItem> {
        purgeLegacyMovieCaches(ctx)
        val f = moviesCacheFile(ctx)
        if (!f.exists() || f.length() <= 2) return MovieRepository.getCuratedSafeFallback()
        return try {
            val arr = JSONArray(f.bufferedReader(Charsets.UTF_8).use { it.readText() })
            val loaded = buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val y = o.optString("year", "").toIntOrNull()
                    if (y == null || y !in 2000..2026) continue
                    val m = MovieItem(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        genre = o.optString("genre", "وثائقي"),
                        year = y.toString(),
                        description = o.optString("description", ""),
                        posterUrl = o.optString("posterUrl", ""),
                        streamUrl = o.optString("streamUrl", ""),
                        source = o.optString("source", "archive"),
                        downloads = o.optInt("downloads", 0)
                    )
                    if (SafeFilter.isMovieSafe(m)) add(m)
                }
            }
            loaded.ifEmpty { MovieRepository.getCuratedSafeFallback() }
        } catch (_: Exception) { MovieRepository.getCuratedSafeFallback() }
    }

    fun saveMovies(ctx: Context, list: List<MovieItem>) {
        val arr = JSONArray()
        list.filter { (it.year.toIntOrNull() ?: 0) in 2000..2026 && SafeFilter.isMovieSafe(it) }.take(800).forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("title", m.title)
                    .put("genre", m.genre)
                    .put("year", m.year)
                    .put("description", m.description)
                    .put("posterUrl", m.posterUrl)
                    .put("streamUrl", m.streamUrl)
                    .put("source", m.source)
                    .put("downloads", m.downloads)
            )
        }
        try {
            val tmp = File(ctx.filesDir, "$MOVIES_CACHE_FILE.tmp")
            tmp.bufferedWriter(Charsets.UTF_8).use { it.write(arr.toString()) }
            tmp.renameTo(moviesCacheFile(ctx))
        } catch (_: Exception) {
            try { moviesCacheFile(ctx).writeText(arr.toString(), Charsets.UTF_8) } catch (_: Exception) {}
        }
    }

    fun getMovieFavs(ctx: Context): Set<String> = sp(ctx).getStringSet(KEY_MOVIE_FAVS, emptySet())?.toSet() ?: emptySet()
    fun saveMovieFavs(ctx: Context, favs: Set<String>) { sp(ctx).edit().putStringSet(KEY_MOVIE_FAVS, favs).apply() }

    fun getDailyMovieAiNote(ctx: Context): String = sp(ctx).getString(KEY_MOVIE_AI_NOTE, "") ?: ""
    fun setDailyMovieAiNote(ctx: Context, note: String) { sp(ctx).edit().putString(KEY_MOVIE_AI_NOTE, note.trim()).apply() }

    fun getLastMovieSyncDate(ctx: Context): String = sp(ctx).getString(KEY_MOVIE_SYNC_DATE, "") ?: ""
    fun setLastMovieSyncDate(ctx: Context, date: String) { sp(ctx).edit().putString(KEY_MOVIE_SYNC_DATE, date.trim()).apply() }

    fun getTonightMovieId(ctx: Context): String = sp(ctx).getString(KEY_TONIGHT_MOVIE_ID, "") ?: ""
    fun setTonightMovieId(ctx: Context, id: String) { sp(ctx).edit().putString(KEY_TONIGHT_MOVIE_ID, id.trim()).apply() }

    fun getPlaylists(ctx: Context): List<PlaylistSource> {
        val raw = sp(ctx).getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(PlaylistSource(o.optString("id"), o.optString("name"), o.optString("url"), o.optInt("channelCount", 0)))
                }
            }
        } catch (_: Exception) { emptyList() }
    }

    fun savePlaylists(ctx: Context, list: List<PlaylistSource>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().put("id", p.id).put("name", p.name).put("url", p.url).put("channelCount", p.channelCount))
        }
        sp(ctx).edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    fun getMatches(ctx: Context): List<MatchFixture> {
        val raw = sp(ctx).getString(KEY_MATCHES, null)
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        MatchFixture(
                            id = o.optString("id", "m_$i"),
                            homeTeam = o.optString("homeTeam"),
                            awayTeam = o.optString("awayTeam"),
                            league = o.optString("league", "كرة قدم"),
                            timeLabel = o.optString("timeLabel", "20:00"),
                            channelHint = o.optString("channelHint", ""),
                            isLive = o.optBoolean("isLive", false)
                        )
                    )
                }
            }
        } catch (_: Exception) { emptyList() }
    }

    fun saveMatches(ctx: Context, list: List<MatchFixture>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("homeTeam", m.homeTeam)
                    .put("awayTeam", m.awayTeam)
                    .put("league", m.league)
                    .put("timeLabel", m.timeLabel)
                    .put("channelHint", m.channelHint)
                    .put("isLive", m.isLive)
            )
        }
        sp(ctx).edit().putString(KEY_MATCHES, arr.toString()).apply()
    }

    fun getFavorites(ctx: Context): Set<String> = sp(ctx).getStringSet(KEY_FAVS, emptySet())?.toSet() ?: emptySet()
    fun saveFavorites(ctx: Context, favs: Set<String>) { sp(ctx).edit().putStringSet(KEY_FAVS, favs).apply() }

    fun getRecents(ctx: Context): List<String> {
        val raw = sp(ctx).getString(KEY_RECENTS, "") ?: ""
        return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }

    fun pushRecent(ctx: Context, channelId: String) {
        val updated = (listOf(channelId) + getRecents(ctx).filterNot { it == channelId }).take(10)
        sp(ctx).edit().putString(KEY_RECENTS, updated.joinToString(",")).apply()
    }

    fun getAnnouncement(ctx: Context): String =
        sp(ctx).getString(KEY_ANNOUNCEMENT, "أهلاً بك في ABDELHAK TV v9.0 · بث مباشر سريع وتحديث ذكي كل 15 دقيقة.") ?: ""
    fun setAnnouncement(ctx: Context, value: String) { sp(ctx).edit().putString(KEY_ANNOUNCEMENT, value.trim()).apply() }

    const val DEFAULT_REMOTE_JSON_URL = "https://gist.githubusercontent.com/lbruce727-source/542689cce2a65c872004cb4d74a98665/raw"
    fun getRemoteJsonUrl(ctx: Context): String = sp(ctx).getString(KEY_REMOTE_JSON, DEFAULT_REMOTE_JSON_URL)?.ifBlank { DEFAULT_REMOTE_JSON_URL } ?: DEFAULT_REMOTE_JSON_URL
    fun setRemoteJsonUrl(ctx: Context, value: String) { sp(ctx).edit().putString(KEY_REMOTE_JSON, value.trim()).apply() }

    fun getOwnerPin(ctx: Context): String = sp(ctx).getString(KEY_OWNER_PIN, "pazoka45") ?: "pazoka45"
    fun setOwnerPin(ctx: Context, pin: String) { sp(ctx).edit().putString(KEY_OWNER_PIN, pin.trim()).apply() }

    fun getDeviceId(ctx: Context): String {
        val androidId = try {
            android.provider.Settings.Secure.getString(ctx.contentResolver, android.provider.Settings.Secure.ANDROID_ID)
        } catch (_: Exception) { "" }.orEmpty()
        if (androidId.isNotBlank() && androidId != "9774d56d682e549c") {
            val digest = try {
                java.security.MessageDigest.getInstance("SHA-256")
                    .digest(androidId.toByteArray(Charsets.UTF_8))
                    .joinToString("") { "%02x".format(it) }
                    .take(12)
            } catch (_: Exception) { androidId.take(12) }
            return "dev_$digest"
        }
        val existing = sp(ctx).getString(KEY_DEVICE_ID, "") ?: ""
        if (existing.isNotBlank()) return existing
        val created = "dev_" + java.util.UUID.randomUUID().toString().replace("-", "").take(12)
        sp(ctx).edit().putString(KEY_DEVICE_ID, created).apply()
        return created
    }

    fun isAdhanEnabled(ctx: Context): Boolean = sp(ctx).getBoolean("adhan_enabled_v103", true)
    fun setAdhanEnabled(ctx: Context, enabled: Boolean) { sp(ctx).edit().putBoolean("adhan_enabled_v103", enabled).apply() }

    fun isFajrQuiet(ctx: Context): Boolean = sp(ctx).getBoolean("fajr_quiet_v103", false)
    fun setFajrQuiet(ctx: Context, quiet: Boolean) { sp(ctx).edit().putBoolean("fajr_quiet_v103", quiet).apply() }

    fun getLastAdhanKey(ctx: Context): String = sp(ctx).getString("last_adhan_key_v103", "") ?: ""
    fun setLastAdhanKey(ctx: Context, key: String) { sp(ctx).edit().putString("last_adhan_key_v103", key).apply() }

    // App Entry VIP Access Code (never displayed in UI)
    fun getEntryCode(ctx: Context): String = sp(ctx).getString(KEY_ENTRY_CODE, "961994") ?: "961994"
    fun setEntryCode(ctx: Context, code: String) { sp(ctx).edit().putString(KEY_ENTRY_CODE, code.trim()).apply() }

    fun isAutoRefresh(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_AUTO_REFRESH, true)
    fun setAutoRefresh(ctx: Context, enabled: Boolean) { sp(ctx).edit().putBoolean(KEY_AUTO_REFRESH, enabled).apply() }

    fun getRefreshMinutes(ctx: Context): Int = sp(ctx).getInt(KEY_REFRESH_MINUTES, 15).coerceIn(15, 60)
    fun setRefreshMinutes(ctx: Context, mins: Int) { sp(ctx).edit().putInt(KEY_REFRESH_MINUTES, mins.coerceIn(15, 60)).apply() }

    fun getGeminiKey(ctx: Context): String = sp(ctx).getString(KEY_GEMINI_KEY, "") ?: ""
    fun setGeminiKey(ctx: Context, key: String) { sp(ctx).edit().putString(KEY_GEMINI_KEY, key.trim()).apply() }

    fun getAiNote(ctx: Context): String = sp(ctx).getString(KEY_AI_NOTE, "") ?: ""
    fun setAiNote(ctx: Context, note: String) { sp(ctx).edit().putString(KEY_AI_NOTE, note.trim()).apply() }

    fun isHideOffline(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_HIDE_OFFLINE, true)
    fun setHideOffline(ctx: Context, hide: Boolean) { sp(ctx).edit().putBoolean(KEY_HIDE_OFFLINE, hide).apply() }

    // v8.0 Pro Settings: Theme, Kids Mode, Data Saver, Resume Watching, Search History, Backup/Restore
    fun getTheme(ctx: Context): String = sp(ctx).getString(KEY_THEME, "gold") ?: "gold"
    fun setTheme(ctx: Context, theme: String) { sp(ctx).edit().putString(KEY_THEME, theme).apply() }

    fun isKidsMode(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_KIDS_MODE, false)
    fun setKidsMode(ctx: Context, enabled: Boolean) { sp(ctx).edit().putBoolean(KEY_KIDS_MODE, enabled).apply() }

    fun isDataSaver(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_DATA_SAVER, false)
    fun setDataSaver(ctx: Context, enabled: Boolean) { sp(ctx).edit().putBoolean(KEY_DATA_SAVER, enabled).apply() }

    fun getMoviePosMs(ctx: Context, movieId: String): Long {
        return try {
            val raw = sp(ctx).getString(KEY_MOVIE_POSITIONS, "{}") ?: "{}"
            JSONObject(raw).optLong(movieId, 0L)
        } catch (_: Exception) { 0L }
    }

    fun saveMoviePosMs(ctx: Context, movieId: String, posMs: Long) {
        try {
            val raw = sp(ctx).getString(KEY_MOVIE_POSITIONS, "{}") ?: "{}"
            val obj = JSONObject(raw)
            if (posMs > 5_000L) obj.put(movieId, posMs) else obj.remove(movieId)
            sp(ctx).edit().putString(KEY_MOVIE_POSITIONS, obj.toString()).apply()
        } catch (_: Exception) {}
    }

    fun getResumeMovieIds(ctx: Context): Set<String> {
        return try {
            val raw = sp(ctx).getString(KEY_MOVIE_POSITIONS, "{}") ?: "{}"
            val obj = JSONObject(raw)
            buildSet { obj.keys().forEach { add(it) } }
        } catch (_: Exception) { emptySet() }
    }

    fun getSearchHistory(ctx: Context): List<String> {
        val raw = sp(ctx).getString(KEY_SEARCH_HISTORY, "") ?: ""
        return raw.split("||").map { it.trim() }.filter { it.isNotBlank() }.take(5)
    }

    fun pushSearchHistory(ctx: Context, q: String) {
        val clean = q.trim()
        if (clean.length < 2) return
        val next = (listOf(clean) + getSearchHistory(ctx).filterNot { it.equals(clean, ignoreCase = true) }).take(5)
        sp(ctx).edit().putString(KEY_SEARCH_HISTORY, next.joinToString("||")).apply()
    }

    // Winner Server Memory (remembers the last working server URL per channel)
    fun getWinnerServer(ctx: Context, channelId: String): String {
        return try {
            val raw = sp(ctx).getString(KEY_WINNER_SERVERS, "{}") ?: "{}"
            JSONObject(raw).optString(channelId, "")
        } catch (_: Exception) { "" }
    }

    fun getWinnerQuality(ctx: Context, channelId: String): String {
        return try {
            val raw = sp(ctx).getString(KEY_WINNER_QUALITY, "{}") ?: "{}"
            JSONObject(raw).optString(channelId, "")
        } catch (_: Exception) { "" }
    }

    fun saveWinnerQuality(ctx: Context, channelId: String, qualityId: String) {
        if (channelId.isBlank() || qualityId.isBlank()) return
        try {
            val raw = sp(ctx).getString(KEY_WINNER_QUALITY, "{}") ?: "{}"
            val obj = JSONObject(raw)
            obj.put(channelId, qualityId)
            sp(ctx).edit().putString(KEY_WINNER_QUALITY, obj.toString()).apply()
        } catch (_: Exception) {}
    }

    fun saveWinnerServer(ctx: Context, channelId: String, url: String) {
        if (channelId.isBlank() || url.isBlank()) return
        try {
            val raw = sp(ctx).getString(KEY_WINNER_SERVERS, "{}") ?: "{}"
            val obj = JSONObject(raw)
            obj.put(channelId, url)
            sp(ctx).edit().putString(KEY_WINNER_SERVERS, obj.toString()).apply()
        } catch (_: Exception) {}
    }

    // v9.3 settings: Wilaya, Broadcast Popup, Auto-Landscape, Preferred Zoom, Eye Comfort, Chat
    fun getWilaya(ctx: Context): String = sp(ctx).getString(KEY_WILAYA, "النعامة (المشرية)") ?: "النعامة (المشرية)"
    fun setWilaya(ctx: Context, w: String) { sp(ctx).edit().putString(KEY_WILAYA, w).apply() }

    fun getLastSeenPopup(ctx: Context): String = sp(ctx).getString(KEY_LAST_POPUP, "") ?: ""
    fun setLastSeenPopup(ctx: Context, msg: String) { sp(ctx).edit().putString(KEY_LAST_POPUP, msg.trim()).apply() }

    fun isAutoLandscape(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_AUTO_LANDSCAPE, false)
    fun setAutoLandscape(ctx: Context, enabled: Boolean) { sp(ctx).edit().putBoolean(KEY_AUTO_LANDSCAPE, enabled).apply() }

    fun getPreferredZoom(ctx: Context): Int = sp(ctx).getInt(KEY_ZOOM_MODE, 0).coerceIn(0, 2)
    fun setPreferredZoom(ctx: Context, mode: Int) { sp(ctx).edit().putInt(KEY_ZOOM_MODE, mode.coerceIn(0, 2)).apply() }

    fun isEyeComfort(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_EYE_COMFORT, false)
    fun setEyeComfort(ctx: Context, enabled: Boolean) { sp(ctx).edit().putBoolean(KEY_EYE_COMFORT, enabled).apply() }

    fun isIntroSoundEnabled(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_INTRO_SOUND, true)
    fun setIntroSoundEnabled(ctx: Context, enabled: Boolean) { sp(ctx).edit().putBoolean(KEY_INTRO_SOUND, enabled).apply() }

    fun defaultUniqueNickname(ctx: Context): String {
        val id = getDeviceId(ctx).removePrefix("dev_").takeLast(4).uppercase()
        return if (id.isNotBlank()) "مشاهد #$id" else "مشاهد جديد"
    }
    fun hasCustomChatNickname(ctx: Context): Boolean = sp(ctx).getBoolean("chat_nick_custom_v104", false)
    fun getChatNickname(ctx: Context): String {
        val saved = sp(ctx).getString(KEY_CHAT_NICK, "")?.trim().orEmpty()
        return if (saved.isBlank() || saved == "مشاهد ABDELHAK") defaultUniqueNickname(ctx) else saved
    }
    fun setChatNickname(ctx: Context, nick: String) {
        val clean = nick.trim().take(24)
        if (clean.isNotBlank()) {
            sp(ctx).edit()
                .putString(KEY_CHAT_NICK, clean)
                .putBoolean("chat_nick_custom_v104", true)
                .apply()
        }
    }

    // Owner-only local GitHub release settings (NEVER hardcoded inside APK)
    fun getOwnerGithubRepo(ctx: Context): String = sp(ctx).getString("owner_gh_repo_v104", "") ?: ""
    fun setOwnerGithubRepo(ctx: Context, repo: String) { sp(ctx).edit().putString("owner_gh_repo_v104", repo.trim()).apply() }
    fun getOwnerGithubToken(ctx: Context): String = sp(ctx).getString("owner_gh_tok_v104", "") ?: ""
    fun setOwnerGithubToken(ctx: Context, tok: String) { sp(ctx).edit().putString("owner_gh_tok_v104", tok.trim()).apply() }
    fun getOwnerGithubUser(ctx: Context): String = sp(ctx).getString("owner_gh_user_v107", "") ?: ""
    fun setOwnerGithubUser(ctx: Context, user: String) { sp(ctx).edit().putString("owner_gh_user_v107", user.trim()).apply() }
    fun isOwnerGithubConnected(ctx: Context): Boolean = sp(ctx).getBoolean("owner_gh_connected_v107", false) && getOwnerGithubToken(ctx).isNotBlank()
    fun setOwnerGithubConnected(ctx: Context, connected: Boolean) { sp(ctx).edit().putBoolean("owner_gh_connected_v107", connected).apply() }
    fun logoutOwnerGithub(ctx: Context) {
        sp(ctx).edit()
            .remove("owner_gh_tok_v104")
            .remove("owner_gh_user_v107")
            .putBoolean("owner_gh_connected_v107", false)
            .apply()
    }
    fun getOwnerIptvRepo(ctx: Context): String = sp(ctx).getString("owner_iptv_repo_v107", "").orEmpty().ifBlank { getOwnerGithubRepo(ctx) }
    fun setOwnerIptvRepo(ctx: Context, repo: String) { sp(ctx).edit().putString("owner_iptv_repo_v107", repo.trim()).apply() }
    fun getLastCloudSyncSig(ctx: Context): String = sp(ctx).getString("last_cloud_sync_sig_v107", "") ?: ""
    fun setLastCloudSyncSig(ctx: Context, sig: String) { sp(ctx).edit().putString("last_cloud_sync_sig_v107", sig).apply() }
    fun getUpdateHistory(ctx: Context): List<String> =
        (sp(ctx).getString("owner_upd_hist_v107", "") ?: "").split("||").map { it.trim() }.filter { it.isNotBlank() }
    fun pushUpdateHistory(ctx: Context, entry: String) {
        val clean = entry.trim().replace("||", " ")
        if (clean.isBlank()) return
        val updated = (listOf(clean) + getUpdateHistory(ctx).filterNot { it == clean }).take(5)
        sp(ctx).edit().putString("owner_upd_hist_v107", updated.joinToString("||")).apply()
    }

    // Futuristic Cinema & Data Budget preferences
    fun getDataBudgetMb(ctx: Context): Int = sp(ctx).getInt("data_budget_mb_v104", 0)
    fun setDataBudgetMb(ctx: Context, mb: Int) { sp(ctx).edit().putInt("data_budget_mb_v104", mb.coerceAtLeast(0)).apply() }
    fun isNightWhisper(ctx: Context): Boolean = sp(ctx).getBoolean("night_whisper_v104", false)
    fun setNightWhisper(ctx: Context, enabled: Boolean) { sp(ctx).edit().putBoolean("night_whisper_v104", enabled).apply() }
    fun isAmbilightEnabled(ctx: Context): Boolean = sp(ctx).getBoolean("ambilight_v104", true)
    fun setAmbilightEnabled(ctx: Context, enabled: Boolean) { sp(ctx).edit().putBoolean("ambilight_v104", enabled).apply() }

    // Persistent Owner Panel session (stays logged in until explicit logout)
    fun isOwnerSessionActive(ctx: Context): Boolean = sp(ctx).getBoolean("owner_session_active_v105", false)
    fun setOwnerSessionActive(ctx: Context, active: Boolean) { sp(ctx).edit().putBoolean("owner_session_active_v105", active).apply() }

    // Authorized user VOD library configs (stored locally only)
    fun getXtreamServer(ctx: Context): String = sp(ctx).getString("xtream_server_v105", "") ?: ""
    fun getXtreamUser(ctx: Context): String = sp(ctx).getString("xtream_user_v105", "") ?: ""
    fun getXtreamPass(ctx: Context): String = sp(ctx).getString("xtream_pass_v105", "") ?: ""
    fun setXtreamConfig(ctx: Context, server: String, user: String, pass: String) {
        sp(ctx).edit()
            .putString("xtream_server_v105", server.trim())
            .putString("xtream_user_v105", user.trim())
            .putString("xtream_pass_v105", pass.trim())
            .apply()
    }
    fun getVodM3uUrl(ctx: Context): String = sp(ctx).getString("vod_m3u_url_v105", "") ?: ""
    fun setVodM3uUrl(ctx: Context, url: String) { sp(ctx).edit().putString("vod_m3u_url_v105", url.trim()).apply() }
    fun getTmdbApiKey(ctx: Context): String = sp(ctx).getString("tmdb_api_key_v105", "") ?: ""
    fun setTmdbApiKey(ctx: Context, key: String) { sp(ctx).edit().putString("tmdb_api_key_v105", key.trim()).apply() }
    fun getLastVodSyncMs(ctx: Context): Long = sp(ctx).getLong("vod_last_sync_v105", 0L)
    fun setLastVodSyncMs(ctx: Context, ms: Long) { sp(ctx).edit().putLong("vod_last_sync_v105", ms).apply() }

    fun getLocalChatMessages(ctx: Context): List<CommunityChatMessage> {
        val raw = sp(ctx).getString(KEY_CHAT_MSGS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CommunityChatMessage(
                            id = o.optString("id"),
                            sender = o.optString("sender", "مشاهد"),
                            text = o.optString("text"),
                            timeLabel = o.optString("timeLabel", ""),
                            audioPath = o.optString("audioPath", ""),
                            isMine = o.optBoolean("isMine", true),
                            senderDeviceId = o.optString("senderDeviceId", ""),
                            isOwner = o.optBoolean("isOwner", false)
                        )
                    )
                }
            }
        } catch (_: Exception) { emptyList() }
    }

    fun saveLocalChatMessages(ctx: Context, list: List<CommunityChatMessage>) {
        val arr = JSONArray()
        list.takeLast(80).forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("sender", m.sender)
                    .put("text", m.text)
                    .put("timeLabel", m.timeLabel)
                    .put("audioPath", m.audioPath)
                    .put("isMine", m.isMine)
                    .put("senderDeviceId", m.senderDeviceId)
                    .put("isOwner", m.isOwner)
            )
        }
        sp(ctx).edit().putString(KEY_CHAT_MSGS, arr.toString()).apply()
    }

    fun exportBackupJson(ctx: Context): String {
        val obj = JSONObject()
            .put("version", "8.0")
            .put("theme", getTheme(ctx))
            .put("dataSaver", isDataSaver(ctx))
            .put("refreshMinutes", getRefreshMinutes(ctx))
            .put("favorites", JSONArray(getFavorites(ctx).toList()))
            .put("movieFavs", JSONArray(getMovieFavs(ctx).toList()))
            .put("announcement", getAnnouncement(ctx))
            .put("remoteJsonUrl", getRemoteJsonUrl(ctx))
        return obj.toString()
    }

    fun importBackupJson(ctx: Context, raw: String): Boolean {
        return try {
            val obj = JSONObject(raw)
            obj.optString("theme").takeIf { it.isNotBlank() }?.let { setTheme(ctx, it) }
            if (obj.has("dataSaver")) setDataSaver(ctx, obj.optBoolean("dataSaver", false))
            if (obj.has("refreshMinutes")) setRefreshMinutes(ctx, obj.optInt("refreshMinutes", 15))
            obj.optJSONArray("favorites")?.let { arr ->
                val s = buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }
                saveFavorites(ctx, s)
            }
            obj.optJSONArray("movieFavs")?.let { arr ->
                val s = buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }
                saveMovieFavs(ctx, s)
            }
            obj.optString("announcement").takeIf { it.isNotBlank() }?.let { setAnnouncement(ctx, it) }
            obj.optString("remoteJsonUrl").takeIf { it.isNotBlank() }?.let { setRemoteJsonUrl(ctx, it) }
            true
        } catch (_: Exception) { false }
    }
}
