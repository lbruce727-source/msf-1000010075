package com.abdelhak.haktv

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.TimeZone

/**
 * AbdelhakAiEngine (v10.0-ULTRA)
 * Fast, zero-dependency, on-device AI intelligence layer for ABDELHAK TV:
 * - Multi-dialect smart search & mood intent (Arabic, Algerian Darija, French, English)
 * - Smart "For You" recommender based on Algeria time-of-day, Friday mood & recent watch history
 * - Channel quality scoring & Top-3 badges per country
 * - One-tap Stream Doctor alternative / mirror finder
 * - Community Chat moderation & context-aware quick replies
 * - Owner Platform Health Score (0-100), error pattern finder, and announcement polisher
 * - Kids Guard extra safety filter & Battery Saver check
 */
object AbdelhakAiEngine {

    private val INTENT_KEYWORDS = mapOf(
        "رياضة" to listOf("كورة", "كرة", "ماتش", "مباراة", "مباريات", "دوري", "foot", "football", "sport", "sports", "bein", "match", "حماس", "goal"),
        "أخبار" to listOf("خبر", "أخبار", "اخبار", "نشرة", "سياسة", "news", "info", "jazeera", "alarabiya", "sky", "france 24", "dw"),
        "إسلامي" to listOf("قرآن", "قران", "اسلام", "إسلام", "ديني", "صلاة", "مكة", "سنة", "coran", "quran", "islam", "makkah", "هادئ", "calm"),
        "أطفال" to listOf("طفل", "أطفال", "اطفال", "كرتون", "انمي", "أنمي", "صغار", "kids", "cartoon", "anime", "enfants", "عائلي"),
        "وثائقي" to listOf("وثائقي", "طبيعة", "علم", "علوم", "تاريخ", "doc", "documentary", "nat geo", "science", "discovery", "هادئ"),
        "ترفيه" to listOf("مسلسل", "أفلام", "افلام", "ترفيه", "كوميديا", "دراما", "عائلي", "movies", "series", "drama", "cinema", "fun")
    )

    private val BLOCKED_CHAT_TERMS = listOf(
        "porn", "xxx", "sex", "nsfw", "xnxx", "xvideos", "casino", "betting",
        "كسم", "شرموط", "قحبة", "نيك", "زب", "عرص", "لعنة"
    )

    private val UNSAFE_KIDS_TERMS = listOf(
        "horror", "رعب", "adult", "18+", "casino", "poker", "bet", "crime", "war", "حرب"
    )

    /** Returns true if a channel matches a natural multi-dialect query */
    fun matchSmartQuery(ch: TvChannel, rawQuery: String): Boolean {
        val q = rawQuery.trim().lowercase()
        if (q.isBlank()) return true
        val nameL = ch.name.lowercase()
        val grpL = ch.group.lowercase()
        val ctryL = ch.country.lowercase()
        if (nameL.contains(q) || grpL.contains(q) || ctryL.contains(q)) return true

        // Multi-dialect country aliases
        val wantsDz = listOf("جزائر", "دزاير", "dz", "alger", "algerie", "algeria").any { q.contains(it) }
        if (wantsDz && ch.country.contains("الجزائر")) return true

        // Intent group matching
        for ((group, aliases) in INTENT_KEYWORDS) {
            if (aliases.any { q.contains(it) } && (grpL.contains(group.lowercase()) || nameL.contains(group.lowercase()))) {
                return true
            }
        }
        return false
    }

    /** Computes a quality score (higher = better) for smart channel ranking */
    fun channelQualityScore(ch: TvChannel): Int {
        var score = 0
        if (ch.isOnline) score += 1000 else score -= 600
        if (ch.pingMs in 1..300) score += 400
        else if (ch.pingMs in 301..700) score += 260
        else if (ch.pingMs in 701..1400) score += 120
        else if (ch.pingMs > 1400) score -= 80
        score -= (ch.failCount * 140)
        if (ch.backupUrls.isNotEmpty()) score += (ch.backupUrls.size * 45).coerceAtMost(180)
        if (ch.country == "🇩🇿 الجزائر") score += 90
        if (ch.group == "رياضة") score += 40
        return score
    }

    /** Returns the Top-3 most stable/fastest channel IDs across a country or whole catalog */
    fun top3ChannelIds(channels: List<TvChannel>): Set<String> =
        channels.filter { it.isOnline }
            .sortedByDescending { channelQualityScore(it) }
            .take(3)
            .map { it.id }
            .toSet()

    /** Smart "For You" recommender based on Algeria hour-of-day, Friday mood, and recent history */
    fun recommendForNow(channels: List<TvChannel>, recentIds: List<String>): Pair<String, List<TvChannel>> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Algiers"))
        val day = cal.get(Calendar.DAY_OF_WEEK)
        val hour = cal.get(Calendar.HOUR_OF_DAY)

        val (moodLabel, preferredGroup) = when {
            day == Calendar.FRIDAY && hour in 7..16 -> "🕌 جمعة مباركة · مقترح الآن" to "إسلامي"
            hour in 5..11 -> "☀️ صباح الخير · أخبار مختارة لك" to "أخبار"
            hour in 12..17 -> "🌤 مقترح لك هذا المساء" to "وثائقي"
            else -> "🔥 سهرة الليلة · أسرع البثوث المباشرة" to "رياضة"
        }

        val online = channels.filter { it.isOnline }
        val pool = online.ifEmpty { channels }
        val picks = mutableListOf<TvChannel>()

        // 1. Include up to 1 recent online channel
        recentIds.firstOrNull { id -> pool.any { it.id == id } }?.let { id ->
            pool.firstOrNull { it.id == id }?.let { picks.add(it) }
        }
        // 2. Include top channels matching current time mood
        pool.filter { it.group == preferredGroup && picks.none { p -> p.id == it.id } }
            .sortedByDescending { channelQualityScore(it) }
            .take(2)
            .forEach { picks.add(it) }
        // 3. Fill remaining up to 3 with overall fastest online channels
        if (picks.size < 3) {
            pool.filter { c -> picks.none { p -> p.id == c.id } }
                .sortedByDescending { channelQualityScore(it) }
                .take(3 - picks.size)
                .forEach { picks.add(it) }
        }
        return moodLabel to picks
    }

    // Session-level blacklist so failing channels aren't re-suggested during the same session
    private val failedInSession = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun markFailedInSession(channelId: String) {
        if (channelId.isNotBlank()) failedInSession.add(channelId)
    }

    fun isFailedInSession(channelId: String): Boolean = failedInSession.contains(channelId)

    private fun rankedAlternatives(failed: TvChannel, allChannels: List<TvChannel>): List<TvChannel> {
        val candidates = allChannels.filter { it.id != failed.id && it.isOnline && !failedInSession.contains(it.id) }
        val keyWord = failed.name.split(" ", "-", "_").firstOrNull { it.length >= 3 }?.lowercase().orEmpty()
        return candidates.sortedByDescending { c ->
            var s = channelQualityScore(c)
            if (c.group == failed.group) s += 500
            if (c.country == failed.country) s += 350
            if (keyWord.isNotBlank() && c.name.lowercase().contains(keyWord)) s += 700
            s
        }
    }

    /** Finds the best instant alternative/mirror when a channel fails in Stream Doctor */
    fun findBestAlternative(failed: TvChannel, allChannels: List<TvChannel>): TvChannel? =
        rankedAlternatives(failed, allChannels).firstOrNull()

    /** Live-verifies top candidates via SmartHealthEngine so the suggested alternative actually plays right now */
    suspend fun findLiveVerifiedAlternative(failed: TvChannel, allChannels: List<TvChannel>): TvChannel? =
        withContext(Dispatchers.IO) {
            val top = rankedAlternatives(failed, allChannels).take(6)
            for (c in top) {
                val ms = SmartHealthEngine.verifyStreamReal(c.url)
                if (ms > 0) return@withContext c.copy(pingMs = ms, isOnline = true)
                failedInSession.add(c.id)
            }
            null
        }

    /** AI channel name cleaner (strips messy playlist tags like [Geo-blocked] / [Not 24/7]) */
    fun cleanChannelName(raw: String): String =
        raw.replace(Regex("\\[(?:geo-blocked|not 24/7|sd|hd|fhd|uhd|4k)\\]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .ifBlank { raw.trim() }

    /** Extra AI Kids Guard check */
    fun isSafeForKids(ch: TvChannel): Boolean {
        val t = "${ch.name} ${ch.group}".lowercase()
        if (UNSAFE_KIDS_TERMS.any { t.contains(it) }) return false
        return ch.group == "أطفال" || ch.group == "إسلامي" || ch.group == "وثائقي" || ch.group == "تعليم" || ch.group == "ثقافة"
    }

    /** AI Community Chat Moderator: returns Pair(allowed, reasonIfBlocked) */
    fun moderateChatMessage(text: String): Pair<Boolean, String> {
        val t = text.trim().lowercase()
        if (t.isBlank()) return false to "اكتب رسالة أولاً."
        if (t.contains("http://") || t.contains("https://") || t.contains("t.me/") || t.contains("bit.ly")) {
            return false to "🛡 حارس الدردشة: يُمنع إرسال الروابط لحماية الأعضاء."
        }
        if (BLOCKED_CHAT_TERMS.any { t.contains(it) }) {
            return false to "🛡 حارس الدردشة: يرجى الالتزام بأسلوب محترم داخل المجتمع."
        }
        return true to ""
    }

    /** Context-aware quick reply chips for Community Chat */
    val quickChatReplies = listOf("القناة شغّالة ✓", "بث ممتاز!", "متى المباراة؟", "شكراً على التطبيق")

    /** Computes a 0-100 Platform Health Score + peak-time tip + top broken channel pattern */
    data class PlatformHealthReport(
        val score: Int,
        val summary: String,
        val tip: String
    )

    fun computePlatformHealth(
        totalChannels: Int,
        onlineChannels: Int,
        reportCount: Int,
        reports: List<ChannelReport>
    ): PlatformHealthReport {
        val ratio = if (totalChannels > 0) (onlineChannels.toFloat() / totalChannels.toFloat()) else 0.7f
        val base = (ratio * 85f).toInt() + 15 - (reportCount * 3).coerceAtMost(25)
        val score = base.coerceIn(10, 100)
        val worstChannel = reports.groupingBy { it.channelName }.eachCount().maxByOrNull { it.value }
        val summary = when {
            score >= 85 -> "ممتاز ($score/100) · البث مستقر جداً"
            score >= 65 -> "جيد ($score/100) · ينصح بتحديث القنوات"
            else -> "يحتاج صيانة ($score/100) · راجع البلاغات"
        }
        val tip = if (worstChannel != null && worstChannel.value >= 1) {
            "أكثر قناة أُبلغ عنها: «${worstChannel.key}» (${worstChannel.value}) — يُفضّل استبدالها. أفضل وقت للإعلان: 20:00–22:00."
        } else {
            "لا توجد أعطال متكررة الآن. أفضل وقت لنشر إعلان جديد: 20:00–22:00 بتوقيت الجزائر."
        }
        return PlatformHealthReport(score, summary, tip)
    }

    /** AI Announcement Polisher for Owner Panel */
    fun polishAnnouncement(rawDraft: String): String {
        val d = rawDraft.trim()
        if (d.isBlank()) {
            return "🔥 أهلاً بكم في ABDELHAK TV v10.0 — بث مباشر سريع ومستقر مع تحديث ذكي مستمر! مشاهدة ممتعة للجميع ⭐"
        }
        return "📢 تنويه هام من ABDELHAK TV: $d — نضمن لكم أفضل جودة وثبات، مشاهدة ممتعة! 🔥"
    }

    /** Checks if device battery is low (<= 15%) for AI Battery Guard */
    fun isBatteryLow(ctx: Context): Boolean {
        return try {
            val intent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) (level * 100 / scale) in 1..15 else false
        } catch (_: Exception) {
            false
        }
    }

    /** Dynamic theme helper: Day = gold, Night (20:00–06:00) = amoled */
    fun suggestedThemeForNow(): String {
        val hour = Calendar.getInstance(TimeZone.getTimeZone("Africa/Algiers")).get(Calendar.HOUR_OF_DAY)
        return if (hour >= 20 || hour < 6) "amoled" else "gold"
    }
}
