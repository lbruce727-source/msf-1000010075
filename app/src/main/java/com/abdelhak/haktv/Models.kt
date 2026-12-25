package com.abdelhak.haktv

data class TvChannel(
    val id: String,
    val name: String,
    val url: String,
    val group: String = "عام",
    val country: String = "🌍 دول أخرى",
    val logoUrl: String = "",
    val sourceId: String = "manual",
    val isOnline: Boolean = true,
    val backupUrls: List<String> = emptyList(),
    val pingMs: Int = -1,
    val failCount: Int = 0
)

data class PlaylistSource(
    val id: String,
    val name: String,
    val url: String,
    val channelCount: Int = 0
)

data class MatchFixture(
    val id: String,
    val homeTeam: String,
    val awayTeam: String,
    val league: String,
    val timeLabel: String,
    val channelHint: String,
    val isLive: Boolean = false
)

data class MovieItem(
    val id: String,
    val title: String,
    val genre: String,
    val year: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val streamUrl: String = "",
    val source: String = "archive",
    val downloads: Int = 0
)

data class CatalogEntry(
    val id: String,
    val title: String,
    val section: String, // "أفلام يوتيوب", "مسلسلات عربية", "مسلسلات أجنبية", "أنمي عائلي", "وثائقيات حرة"
    val badge: String,
    val description: String,
    val targetUrl: String,
    val isDirectStream: Boolean = false
)

data class RadioStation(
    val id: String,
    val name: String,
    val country: String,
    val category: String,
    val streamUrl: String
)
