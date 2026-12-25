package com.abdelhak.haktv

import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AppCloudConfig(
    val announcement: String = "",
    val popup: String = "",
    val chatEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val maintenanceMsg: String = "التطبيق تحت الصيانة السريعة لتحسين البث، سنعود بعد قليل.",
    val minVersionCode: Int = 0,
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val releaseNotes: String = "",
    val updateMandatory: Boolean = false,
    val updateEnabled: Boolean = false,
    val updateUrl: String = "",
    val featuredBanner: String = "",
    val featuredChannelName: String = "",
    val bannedDevices: String = "",
    // v10.6.0 Pro Owner Remote Control Fields
    val announcementEnabled: Boolean = true,
    val announcementColor: String = "gold",
    val pinnedChatNotice: String = "",
    val slowModeSeconds: Int = 0,
    val mutedDevices: String = "",
    val modDevices: String = "",
    val blockedChannels: String = "",
    val vodEnabled: Boolean = true,
    val gamesEnabled: Boolean = true,
    val aiEnabled: Boolean = true,
    val matchesEnabled: Boolean = true,
    val adhanGlobalEnabled: Boolean = true,
    val highTrafficSaver: Boolean = false,
    val supportUrl: String = "https://t.me/kasim335",
    val splashTagline: String = "",
    val forceSyncStamp: Long = 0L,
    val remoteM3uUrls: String = "",
    val remoteJsonUrl: String = ""
) {
    fun remoteM3uList(): List<String> =
        remoteM3uUrls.split("\n", ",", ";").map { it.trim() }.filter { it.startsWith("http") }.distinct()
    private fun splitCsv(raw: String): Set<String> = raw
        .split(",", ";", "\n")
        .map { it.trim().lowercase() }
        .filter { it.isNotBlank() }
        .toSet()

    fun bannedSet(): Set<String> = splitCsv(bannedDevices)
    fun mutedSet(): Set<String> = splitCsv(mutedDevices)
    fun modSet(): Set<String> = splitCsv(modDevices)
    fun blockedChannelSet(): Set<String> = splitCsv(blockedChannels)
}

data class ActiveDeviceInfo(
    val deviceId: String,
    val nick: String,
    val model: String,
    val appVersion: String,
    val lastSeenMs: Long
)

data class ChannelReport(
    val id: String,
    val channelName: String,
    val channelUrl: String,
    val reporter: String,
    val createdAt: Long
)

data class OwnerDashboardStats(
    val totalDevices: Int = 0,
    val onlineDevices: Int = 0,
    val chatCount: Int = 0,
    val reportCount: Int = 0,
    val recentDevices: List<ActiveDeviceInfo> = emptyList(),
    val reports: List<ChannelReport> = emptyList()
)

object FirebaseCloudBridge {
    private const val PROJECT_ID = "abdelhak-tv"
    private const val BASE_URL = "https://firestore.googleapis.com/v1/projects/$PROJECT_ID/databases/(default)/documents"
    const val ONLINE_WINDOW_MS = 5 * 60 * 1000L // 5 minutes

    private fun httpJson(url: String, method: String = "GET", body: String? = null): Pair<Int, String> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 7000
                readTimeout = 9000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("User-Agent", "AbdelhakTV/9.5")
                if (body != null) {
                    doOutput = true
                    outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                }
            }
            val code = conn.responseCode
            val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            code to raw
        } catch (_: Exception) {
            -1 to ""
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    private fun fsString(v: String) = JSONObject().put("stringValue", v)
    private fun fsInt(v: Long) = JSONObject().put("integerValue", v.toString())
    private fun fsBool(v: Boolean) = JSONObject().put("booleanValue", v)

    private fun optStr(fields: JSONObject, key: String, fallback: String = ""): String =
        fields.optJSONObject(key)?.optString("stringValue")?.ifBlank { fallback } ?: fallback

    private fun optLong(fields: JSONObject, key: String, fallback: Long = 0L): Long =
        fields.optJSONObject(key)?.optString("integerValue")?.toLongOrNull() ?: fallback

    private fun optBool(fields: JSONObject, key: String, fallback: Boolean): Boolean =
        if (fields.optJSONObject(key)?.has("booleanValue") == true) {
            fields.optJSONObject(key)?.optBoolean("booleanValue", fallback) ?: fallback
        } else fallback

    fun isDeviceBanned(cfg: AppCloudConfig, deviceId: String, nick: String): Boolean {
        val banned = cfg.bannedSet()
        if (banned.isEmpty()) return false
        return banned.contains(deviceId.trim().lowercase()) ||
            (nick.isNotBlank() && banned.contains(nick.trim().lowercase()))
    }

    /** Fetch live global config pushed by Owner Panel */
    suspend fun fetchLiveConfig(): AppCloudConfig? = withContext(Dispatchers.IO) {
        val (code, raw) = httpJson("$BASE_URL/app_config/main")
        if (code !in 200..299 || raw.isBlank()) return@withContext null
        try {
            val fields = JSONObject(raw).optJSONObject("fields") ?: return@withContext null
            AppCloudConfig(
                announcement = optStr(fields, "announcement"),
                popup = optStr(fields, "popup"),
                chatEnabled = optBool(fields, "chatEnabled", true),
                maintenanceMode = optBool(fields, "maintenanceMode", false),
                maintenanceMsg = optStr(fields, "maintenanceMsg", "التطبيق تحت الصيانة السريعة لتحسين البث، سنعود بعد قليل."),
                minVersionCode = optLong(fields, "minVersionCode", 0L).toInt(),
                latestVersionCode = optLong(fields, "latestVersionCode", 0L).toInt(),
                latestVersionName = optStr(fields, "latestVersionName"),
                releaseNotes = optStr(fields, "releaseNotes"),
                updateMandatory = optBool(fields, "updateMandatory", false),
                updateEnabled = optBool(fields, "updateEnabled", false),
                updateUrl = optStr(fields, "updateUrl"),
                featuredBanner = optStr(fields, "featuredBanner"),
                featuredChannelName = optStr(fields, "featuredChannelName"),
                bannedDevices = optStr(fields, "bannedDevices"),
                announcementEnabled = optBool(fields, "announcementEnabled", true),
                announcementColor = optStr(fields, "announcementColor", "gold"),
                pinnedChatNotice = optStr(fields, "pinnedChatNotice"),
                slowModeSeconds = optLong(fields, "slowModeSeconds", 0L).toInt(),
                mutedDevices = optStr(fields, "mutedDevices"),
                modDevices = optStr(fields, "modDevices"),
                blockedChannels = optStr(fields, "blockedChannels"),
                vodEnabled = optBool(fields, "vodEnabled", true),
                gamesEnabled = optBool(fields, "gamesEnabled", true),
                aiEnabled = optBool(fields, "aiEnabled", true),
                matchesEnabled = optBool(fields, "matchesEnabled", true),
                adhanGlobalEnabled = optBool(fields, "adhanGlobalEnabled", true),
                highTrafficSaver = optBool(fields, "highTrafficSaver", false),
                supportUrl = optStr(fields, "supportUrl", "https://t.me/kasim335"),
                splashTagline = optStr(fields, "splashTagline"),
                forceSyncStamp = optLong(fields, "forceSyncStamp", 0L),
                remoteM3uUrls = optStr(fields, "remoteM3uUrls"),
                remoteJsonUrl = optStr(fields, "remoteJsonUrl")
            )
        } catch (_: Exception) {
            null
        }
    }

    /** Owner pushes full live config to ALL phones instantly */
    suspend fun pushLiveConfig(cfg: AppCloudConfig): Boolean = withContext(Dispatchers.IO) {
        val fields = JSONObject()
            .put("announcement", fsString(cfg.announcement.trim()))
            .put("popup", fsString(cfg.popup.trim()))
            .put("chatEnabled", fsBool(cfg.chatEnabled))
            .put("maintenanceMode", fsBool(cfg.maintenanceMode))
            .put("maintenanceMsg", fsString(cfg.maintenanceMsg.trim()))
            .put("minVersionCode", fsInt(cfg.minVersionCode.toLong()))
            .put("latestVersionCode", fsInt(cfg.latestVersionCode.toLong()))
            .put("latestVersionName", fsString(cfg.latestVersionName.trim()))
            .put("releaseNotes", fsString(cfg.releaseNotes.trim()))
            .put("updateMandatory", fsBool(cfg.updateMandatory))
            .put("updateEnabled", fsBool(cfg.updateEnabled))
            .put("updateUrl", fsString(cfg.updateUrl.trim()))
            .put("featuredBanner", fsString(cfg.featuredBanner.trim()))
            .put("featuredChannelName", fsString(cfg.featuredChannelName.trim()))
            .put("bannedDevices", fsString(cfg.bannedDevices.trim()))
            .put("announcementEnabled", fsBool(cfg.announcementEnabled))
            .put("announcementColor", fsString(cfg.announcementColor.trim().ifBlank { "gold" }))
            .put("pinnedChatNotice", fsString(cfg.pinnedChatNotice.trim()))
            .put("slowModeSeconds", fsInt(cfg.slowModeSeconds.toLong()))
            .put("mutedDevices", fsString(cfg.mutedDevices.trim()))
            .put("modDevices", fsString(cfg.modDevices.trim()))
            .put("blockedChannels", fsString(cfg.blockedChannels.trim()))
            .put("vodEnabled", fsBool(cfg.vodEnabled))
            .put("gamesEnabled", fsBool(cfg.gamesEnabled))
            .put("aiEnabled", fsBool(cfg.aiEnabled))
            .put("matchesEnabled", fsBool(cfg.matchesEnabled))
            .put("adhanGlobalEnabled", fsBool(cfg.adhanGlobalEnabled))
            .put("highTrafficSaver", fsBool(cfg.highTrafficSaver))
            .put("supportUrl", fsString(cfg.supportUrl.trim().ifBlank { "https://t.me/kasim335" }))
            .put("splashTagline", fsString(cfg.splashTagline.trim()))
            .put("forceSyncStamp", fsInt(cfg.forceSyncStamp))
            .put("remoteM3uUrls", fsString(cfg.remoteM3uUrls))
            .put("remoteJsonUrl", fsString(cfg.remoteJsonUrl))
            .put("updatedAt", fsInt(System.currentTimeMillis()))
        val body = JSONObject().put("fields", fields).toString()
        val (code, _) = httpJson("$BASE_URL/app_config/main", method = "PATCH", body = body)
        code in 200..299
    }

    /** Presence heartbeat so Owner Panel counts total & online users accurately */
    suspend fun heartbeatDevice(deviceId: String, nick: String, appVersion: String): Boolean =
        withContext(Dispatchers.IO) {
            val model = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(36)
            val fields = JSONObject()
                .put("nick", fsString(nick.ifBlank { "مشاهد" }.take(28)))
                .put("model", fsString(model.ifBlank { "Android" }))
                .put("appVersion", fsString(appVersion.take(20)))
                .put("lastSeenMs", fsInt(System.currentTimeMillis()))
            val body = JSONObject().put("fields", fields).toString()
            val (code, _) = httpJson("$BASE_URL/app_users/$deviceId", method = "PATCH", body = body)
            code in 200..299
        }

    /** Submit a broken channel report from PlayerScreen straight to Owner Panel */
    suspend fun submitChannelReport(channelName: String, channelUrl: String, reporter: String): Boolean =
        withContext(Dispatchers.IO) {
            val ts = System.currentTimeMillis()
            val fields = JSONObject()
                .put("channelName", fsString(channelName.take(80)))
                .put("channelUrl", fsString(channelUrl.take(300)))
                .put("reporter", fsString(reporter.ifBlank { "مشاهد" }.take(28)))
                .put("createdAt", fsInt(ts))
            val body = JSONObject().put("fields", fields).toString()
            val (code, _) = httpJson("$BASE_URL/channel_reports?documentId=rep_$ts", method = "POST", body = body)
            code in 200..299
        }

    suspend fun pruneStaleDevices(maxAgeMs: Long = 24 * 60 * 60 * 1000L): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val (uCode, uRaw) = httpJson("$BASE_URL/app_users?pageSize=200")
        if (uCode !in 200..299 || uRaw.isBlank()) return@withContext 0
        var deleted = 0
        runCatching {
            val docs = JSONObject(uRaw).optJSONArray("documents") ?: JSONArray()
            for (i in 0 until docs.length()) {
                val doc = docs.getJSONObject(i)
                val id = doc.optString("name").substringAfterLast("/")
                val f = doc.optJSONObject("fields") ?: continue
                val lastSeen = optLong(f, "lastSeenMs", 0L)
                if (id.isNotBlank() && (now - lastSeen) > maxAgeMs) {
                    val (dCode, _) = httpJson("$BASE_URL/app_users/$id", method = "DELETE")
                    if (dCode in 200..299) deleted++
                }
            }
        }
        deleted
    }

    suspend fun deleteChannelReport(docId: String): Boolean = withContext(Dispatchers.IO) {
        val (code, _) = httpJson("$BASE_URL/channel_reports/$docId", method = "DELETE")
        code in 200..299
    }

    /** Owner dashboard live stats: users, online count, chat count, broken channel reports */
    suspend fun fetchOwnerStats(): OwnerDashboardStats = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val devices = mutableListOf<ActiveDeviceInfo>()
        val (uCode, uRaw) = httpJson("$BASE_URL/app_users?pageSize=200")
        if (uCode in 200..299 && uRaw.isNotBlank()) {
            runCatching {
                val docs = JSONObject(uRaw).optJSONArray("documents") ?: JSONArray()
                for (i in 0 until docs.length()) {
                    val doc = docs.getJSONObject(i)
                    val id = doc.optString("name").substringAfterLast("/")
                    val f = doc.optJSONObject("fields") ?: continue
                    devices.add(
                        ActiveDeviceInfo(
                            deviceId = id,
                            nick = optStr(f, "nick", "مشاهد"),
                            model = optStr(f, "model", "Android"),
                            appVersion = optStr(f, "appVersion", "?"),
                            lastSeenMs = optLong(f, "lastSeenMs", 0L)
                        )
                    )
                }
            }
        }
        val dayMs = 24 * 60 * 60 * 1000L
        val sortedDevices = devices
            .filter { (now - it.lastSeenMs) in 0..dayMs }
            .sortedByDescending { it.lastSeenMs }
        val online = sortedDevices.count { (now - it.lastSeenMs) in 0..ONLINE_WINDOW_MS }

        var chatCount = 0
        val (cCode, cRaw) = httpJson("$BASE_URL/community_chat?pageSize=100")
        if (cCode in 200..299 && cRaw.isNotBlank()) {
            runCatching {
                chatCount = (JSONObject(cRaw).optJSONArray("documents") ?: JSONArray()).length()
            }
        }

        val reports = mutableListOf<ChannelReport>()
        val (rCode, rRaw) = httpJson("$BASE_URL/channel_reports?pageSize=60")
        if (rCode in 200..299 && rRaw.isNotBlank()) {
            runCatching {
                val docs = JSONObject(rRaw).optJSONArray("documents") ?: JSONArray()
                for (i in 0 until docs.length()) {
                    val doc = docs.getJSONObject(i)
                    val id = doc.optString("name").substringAfterLast("/")
                    val f = doc.optJSONObject("fields") ?: continue
                    reports.add(
                        ChannelReport(
                            id = id,
                            channelName = optStr(f, "channelName", "قناة"),
                            channelUrl = optStr(f, "channelUrl"),
                            reporter = optStr(f, "reporter", "مشاهد"),
                            createdAt = optLong(f, "createdAt", 0L)
                        )
                    )
                }
            }
        }

        OwnerDashboardStats(
            totalDevices = sortedDevices.size,
            onlineDevices = online,
            chatCount = chatCount,
            reportCount = reports.size,
            recentDevices = sortedDevices.take(25),
            reports = reports.sortedByDescending { it.createdAt }.take(25)
        )
    }

    suspend fun deleteChatMessage(docId: String): Boolean = withContext(Dispatchers.IO) {
        val (code, _) = httpJson("$BASE_URL/community_chat/$docId", method = "DELETE")
        code in 200..299
    }

    suspend fun updateChatMessageText(docId: String, newText: String): Boolean = withContext(Dispatchers.IO) {
        val fields = JSONObject().put("text", fsString(newText.take(600)))
        val body = JSONObject().put("fields", fields).toString()
        val (code, _) = httpJson("$BASE_URL/community_chat/$docId?updateMask.fieldPaths=text", method = "PATCH", body = body)
        code in 200..299
    }

    suspend fun fetchCloudMatches(): List<MatchFixture> = withContext(Dispatchers.IO) {
        val (code, raw) = httpJson("$BASE_URL/app_matches?pageSize=40")
        if (code !in 200..299 || raw.isBlank()) return@withContext emptyList()
        val out = mutableListOf<MatchFixture>()
        runCatching {
            val docs = JSONObject(raw).optJSONArray("documents") ?: JSONArray()
            for (i in 0 until docs.length()) {
                val doc = docs.getJSONObject(i)
                val id = doc.optString("name").substringAfterLast("/")
                val f = doc.optJSONObject("fields") ?: continue
                out.add(
                    MatchFixture(
                        id = id,
                        homeTeam = optStr(f, "homeTeam"),
                        awayTeam = optStr(f, "awayTeam"),
                        league = optStr(f, "league", "مباراة"),
                        timeLabel = optStr(f, "timeLabel", "اليوم"),
                        channelHint = optStr(f, "channelHint", "رياضة"),
                        isLive = optBool(f, "isLive", false)
                    )
                )
            }
        }
        out
    }

    suspend fun pushCloudMatch(m: MatchFixture): Boolean = withContext(Dispatchers.IO) {
        val fields = JSONObject()
            .put("homeTeam", fsString(m.homeTeam.take(40)))
            .put("awayTeam", fsString(m.awayTeam.take(40)))
            .put("league", fsString(m.league.take(40)))
            .put("timeLabel", fsString(m.timeLabel.take(30)))
            .put("channelHint", fsString(m.channelHint.take(30)))
            .put("isLive", fsBool(m.isLive))
        val body = JSONObject().put("fields", fields).toString()
        val (code, _) = httpJson("$BASE_URL/app_matches/${m.id}", method = "PATCH", body = body)
        code in 200..299
    }

    suspend fun deleteCloudMatch(matchId: String): Boolean = withContext(Dispatchers.IO) {
        val (code, _) = httpJson("$BASE_URL/app_matches/$matchId", method = "DELETE")
        code in 200..299
    }

    suspend fun clearAllChatMessages(): Int = withContext(Dispatchers.IO) {
        val (code, raw) = httpJson("$BASE_URL/community_chat?pageSize=100")
        if (code !in 200..299 || raw.isBlank()) return@withContext 0
        var deleted = 0
        runCatching {
            val docs = JSONObject(raw).optJSONArray("documents") ?: JSONArray()
            for (i in 0 until docs.length()) {
                val id = docs.getJSONObject(i).optString("name").substringAfterLast("/")
                if (id.isNotBlank()) {
                    val (dCode, _) = httpJson("$BASE_URL/community_chat/$id", method = "DELETE")
                    if (dCode in 200..299) deleted++
                }
            }
        }
        deleted
    }

    /** Send a live text message (or short voice note Base64 up to ~350KB) to Firestore community chat */
    suspend fun sendChatMessage(
        sender: String,
        text: String,
        timeLabel: String,
        audioFile: File? = null,
        senderDeviceId: String = "",
        isOwner: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        val audioB64 = try {
            if (audioFile != null && audioFile.exists() && audioFile.length() in 300..350_000) {
                Base64.encodeToString(audioFile.readBytes(), Base64.NO_WRAP)
            } else ""
        } catch (_: Exception) { "" }

        val ts = System.currentTimeMillis()
        val fields = JSONObject()
            .put("sender", fsString(sender.ifBlank { "مشاهد" }.take(28)))
            .put("text", fsString(text.take(600)))
            .put("timeLabel", fsString(timeLabel))
            .put("audioB64", fsString(audioB64))
            .put("senderDeviceId", fsString(senderDeviceId.take(40)))
            .put("isOwner", fsBool(isOwner))
            .put("createdAt", fsInt(ts))
        val body = JSONObject().put("fields", fields).toString()
        val (code, _) = httpJson("$BASE_URL/community_chat?documentId=msg_$ts", method = "POST", body = body)
        code in 200..299
    }

    /** Fetch latest live chat messages from Firestore and cache any voice notes locally for playback */
    suspend fun fetchChatMessages(voiceDir: File, myNick: String, myDeviceId: String = ""): Pair<Boolean, List<CommunityChatMessage>> =
        withContext(Dispatchers.IO) {
            val (code, raw) = httpJson("$BASE_URL/community_chat?pageSize=40")
            if (code !in 200..299 || raw.isBlank()) return@withContext false to emptyList()
            try {
                voiceDir.mkdirs()
                val docs = JSONObject(raw).optJSONArray("documents") ?: JSONArray()
                val list = mutableListOf<Pair<Long, CommunityChatMessage>>()
                for (i in 0 until docs.length()) {
                    val doc = docs.getJSONObject(i)
                    val docName = doc.optString("name").substringAfterLast("/")
                    val fields = doc.optJSONObject("fields") ?: continue
                    val sender = optStr(fields, "sender", "مشاهد")
                    val text = optStr(fields, "text")
                    val timeLabel = optStr(fields, "timeLabel")
                    val audioB64 = optStr(fields, "audioB64")
                    val senderDevId = optStr(fields, "senderDeviceId", "")
                    val msgIsOwner = optBool(fields, "isOwner", false)
                    val createdAt = optLong(fields, "createdAt", 0L)

                    var localAudioPath = ""
                    if (audioB64.isNotBlank()) {
                        val f = File(voiceDir, "cloud_$docName.m4a")
                        if (!f.exists()) {
                            try {
                                f.writeBytes(Base64.decode(audioB64, Base64.NO_WRAP))
                            } catch (_: Exception) {}
                        }
                        if (f.exists()) localAudioPath = f.absolutePath
                    }
                    list.add(
                        createdAt to CommunityChatMessage(
                            id = docName,
                            sender = sender,
                            text = text,
                            timeLabel = timeLabel,
                            audioPath = localAudioPath,
                            isMine = if (senderDevId.isNotBlank() && myDeviceId.isNotBlank()) senderDevId == myDeviceId else sender == myNick,
                            senderDeviceId = senderDevId,
                            isOwner = msgIsOwner
                        )
                    )
                }
                true to list.sortedBy { it.first }.map { it.second }
            } catch (_: Exception) {
                false to emptyList()
            }
        }
}
