package com.abdelhak.haktv

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private val BgObsidian = Color(0xFF060509)
private val CardVelvet = Color(0xFF110E18)
private val CardElevated = Color(0xFF181422)
private val Crimson = Color(0xFFFF2E5B)
private val Gold = Color(0xFFF5B942)
private val Emerald = Color(0xFF10D98D)
private val SkyBlue = Color(0xFF38BDF8)
private val TelegramBlue = Color(0xFF2AABEE)
private val TextMain = Color(0xFFF8F7FA)
private val TextAsh = Color(0xFF9C98A8)

private const val TELEGRAM_URL = "https://t.me/kasim335"
private const val PUBLIC_DZ_M3U = "https://iptv-org.github.io/iptv/countries/dz.m3u"
private const val PUBLIC_FREE_TV_M3U = "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8"

private val ARAB_MEGA_PACK = listOf(
    M3uParser.PackSource("🇩🇿 قنوات الجزائر", "https://iptv-org.github.io/iptv/countries/dz.m3u", hintCountry = "🇩🇿 الجزائر"),
    M3uParser.PackSource("🌍 باقة عربية شاملة", "https://iptv-org.github.io/iptv/languages/ara.m3u"),
    M3uParser.PackSource("🇲🇦 قنوات المغرب", "https://iptv-org.github.io/iptv/countries/ma.m3u", hintCountry = "🇲🇦 المغرب"),
    M3uParser.PackSource("🇹🇳 قنوات تونس", "https://iptv-org.github.io/iptv/countries/tn.m3u", hintCountry = "🇹🇳 تونس"),
    M3uParser.PackSource("🇪🇬 قنوات مصر", "https://iptv-org.github.io/iptv/countries/eg.m3u", hintCountry = "🇪🇬 مصر"),
    M3uParser.PackSource("🇸🇦 قنوات السعودية", "https://iptv-org.github.io/iptv/countries/sa.m3u", hintCountry = "🇸🇦 السعودية"),
    M3uParser.PackSource("🇶🇦 قنوات قطر", "https://iptv-org.github.io/iptv/countries/qa.m3u", hintCountry = "🇶🇦 قطر"),
    M3uParser.PackSource("🇦🇪 قنوات الإمارات", "https://iptv-org.github.io/iptv/countries/ae.m3u", hintCountry = "🇦🇪 الإمارات")
)

private val GLOBAL_CATEGORIES_PACK = listOf(
    M3uParser.PackSource("⚽ رياضة", "https://iptv-org.github.io/iptv/categories/sports.m3u", hintCategory = "رياضة"),
    M3uParser.PackSource("🎬 أفلام", "https://iptv-org.github.io/iptv/categories/movies.m3u", hintCategory = "أفلام"),
    M3uParser.PackSource("📺 مسلسلات وترفيه", "https://iptv-org.github.io/iptv/categories/series.m3u", hintCategory = "ترفيه"),
    M3uParser.PackSource("📰 أخبار", "https://iptv-org.github.io/iptv/categories/news.m3u", hintCategory = "أخبار"),
    M3uParser.PackSource("🧸 أطفال", "https://iptv-org.github.io/iptv/categories/kids.m3u", hintCategory = "أطفال"),
    M3uParser.PackSource("🕌 إسلامي", "https://iptv-org.github.io/iptv/categories/religious.m3u", hintCategory = "إسلامي"),
    M3uParser.PackSource("🌍 وثائقي", "https://iptv-org.github.io/iptv/categories/documentary.m3u", hintCategory = "وثائقي"),
    M3uParser.PackSource("🎵 موسيقى", "https://iptv-org.github.io/iptv/categories/music.m3u", hintCategory = "موسيقى")
)

private enum class TvTab(val label: String, val icon: ImageVector) {
    CHANNELS("القنوات", Icons.Rounded.PlayArrow),
    ENTERTAINMENT("الترفيه", Icons.Rounded.Face),
    COUNTRIES("الدول", Icons.Rounded.Place),
    PLAYLISTS("القوائم", Icons.Rounded.List)
}

class MainActivity : ComponentActivity() {
    private val inPipState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AbdelhakTvRoot(inPipMode = inPipState.value)
            }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        try {
            super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
            inPipState.value = isInPictureInPictureMode
        } catch (_: Exception) {}
    }
}

private fun openExternalUrl(ctx: android.content.Context, url: String) {
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) {}
}

@Composable
private fun LuxurySplashScreen(onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (visible) 1f else 0.72f, tween(600), label = "sc")
    val alpha by animateFloatAsState(if (visible) 1f else 0f, tween(600), label = "al")

    LaunchedEffect(Unit) {
        visible = true
        delay(1200)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF170D1F), BgObsidian, Color(0xFF13060B)))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.scale(scale).alpha(alpha)
        ) {
            Image(
                painter = painterResource(id = R.drawable.haktv_logo),
                contentDescription = "Abdelhak TV",
                modifier = Modifier.size(110.dp).clip(RoundedCornerShape(26.dp)).border(2.dp, Gold, RoundedCornerShape(26.dp))
            )
            Text("ABDELHAK TV", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, letterSpacing = 1.5.sp)
            Text("الإصدار الملكي ULTRA v9.4 · عبد الحق بلهاشمي", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LuxuryAccessGateScreen(
    expectedCode: String,
    onUnlocked: () -> Unit
) {
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (visible) 1f else 0.92f, tween(500), label = "gs")
    val alpha by animateFloatAsState(if (visible) 1f else 0f, tween(500), label = "ga")
    val codeLength = expectedCode.length.coerceIn(4, 8)
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { visible = true }

    fun pressDigit(digit: String) {
        if (entered.length >= codeLength) return
        val next = entered + digit
        entered = next
        errorMsg = ""
        if (next.length == codeLength) {
            if (next == expectedCode) {
                scope.launch {
                    delay(120)
                    onUnlocked()
                }
            } else {
                errorMsg = "كود الدخول غير صحيح، حاول مرة أخرى"
                scope.launch {
                    delay(450)
                    entered = ""
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A0E22), BgObsidian, Color(0xFF15060C))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp)
                .scale(scale)
                .alpha(alpha)
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(CardElevated.copy(0.95f), CardVelvet.copy(0.97f))))
                .border(1.4.dp, Brush.linearGradient(listOf(Gold, Crimson.copy(0.7f), Gold.copy(0.55f))), RoundedCornerShape(30.dp))
                .padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.radialGradient(listOf(Gold.copy(0.28f), Color.Transparent)))
                    .border(2.dp, Gold, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.haktv_logo),
                    contentDescription = "ABDELHAK TV",
                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(22.dp))
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "ABDELHAK TV · VIP ACCESS",
                    color = Gold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    letterSpacing = 1.2.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    "بوابة الدخول الملكية المحمية",
                    color = TextMain,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
                Text(
                    "أدخل كود الدخول الخاص بك للمتابعة",
                    color = TextAsh,
                    fontSize = 11.5.sp
                )
            }

            // Glowing Gold Dot Indicators
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until codeLength) {
                    val filled = i < entered.length
                    Box(
                        modifier = Modifier
                            .size(if (filled) 15.dp else 13.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) {
                                    if (errorMsg.isNotBlank()) Crimson else Gold
                                } else Color.White.copy(0.10f)
                            )
                            .border(
                                width = 1.2.dp,
                                color = if (filled) {
                                    if (errorMsg.isNotBlank()) Crimson else Gold
                                } else Gold.copy(0.38f),
                                shape = CircleShape
                            )
                    )
                }
            }

            if (errorMsg.isNotBlank()) {
                Text(
                    errorMsg,
                    color = Crimson,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            } else {
                Spacer(Modifier.height(14.dp))
            }

            // Luxury Numeric Keypad (3x4 grid, forced LTR so 1-2-3 reads naturally)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CLR", "0", "DEL")
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { key ->
                                val isAction = key == "CLR" || key == "DEL"
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isAction) Crimson.copy(0.14f)
                                            else BgObsidian.copy(0.85f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isAction) Crimson.copy(0.4f) else Gold.copy(0.32f),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable {
                                            when (key) {
                                                "CLR" -> { entered = ""; errorMsg = "" }
                                                "DEL" -> {
                                                    if (entered.isNotEmpty()) {
                                                        entered = entered.dropLast(1)
                                                        errorMsg = ""
                                                    }
                                                }
                                                else -> pressDigit(key)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when (key) {
                                            "CLR" -> "مسح"
                                            "DEL" -> "⌫"
                                            else -> key
                                        },
                                        color = if (isAction) Crimson else Gold,
                                        fontSize = if (key == "CLR") 13.sp else 20.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Lock, null, tint = Emerald, modifier = Modifier.size(14.dp))
                Text(
                    "بث عائلي آمن 100% · عبد الحق بلهاشمي",
                    color = Emerald,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AbdelhakTvRoot(inPipMode: Boolean) {
    val ctx = LocalContext.current
    var showSplash by remember { mutableStateOf(true) }
    var isUnlocked by remember { mutableStateOf(false) }
    var entryCode by remember { mutableStateOf(HakTvStore.getEntryCode(ctx)) }

    if (showSplash && !inPipMode) {
        LuxurySplashScreen { showSplash = false }
    } else if (!isUnlocked && !inPipMode) {
        LuxuryAccessGateScreen(
            expectedCode = entryCode,
            onUnlocked = { isUnlocked = true }
        )
    } else {
        MainAppContent(
            inPipMode = inPipMode,
            entryCode = entryCode,
            onEntryCodeChanged = { next ->
                entryCode = next
                HakTvStore.setEntryCode(ctx, next)
            }
        )
    }
}

@Composable
private fun MainAppContent(
    inPipMode: Boolean,
    entryCode: String,
    onEntryCodeChanged: (String) -> Unit
) {
    val ctx = LocalContext.current
    val activity = ctx as? Activity
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(TvTab.CHANNELS) }
    var channels by remember { mutableStateOf<List<TvChannel>>(emptyList()) }
    var movies by remember { mutableStateOf<List<MovieItem>>(emptyList()) }
    var cacheLoaded by remember { mutableStateOf(false) }
    var playlists by remember { mutableStateOf(HakTvStore.getPlaylists(ctx)) }
    var matches by remember { mutableStateOf(HakTvStore.getMatches(ctx)) }
    var favs by remember { mutableStateOf(HakTvStore.getFavorites(ctx)) }
    var movieFavs by remember { mutableStateOf(HakTvStore.getMovieFavs(ctx)) }
    var recents by remember { mutableStateOf(HakTvStore.getRecents(ctx)) }
    var announcement by remember { mutableStateOf(HakTvStore.getAnnouncement(ctx)) }
    var remoteJsonUrl by remember { mutableStateOf(HakTvStore.getRemoteJsonUrl(ctx)) }
    var pendingCloudM3uUrls by remember { mutableStateOf<List<String>>(emptyList()) }
    var ownerPin by remember { mutableStateOf(HakTvStore.getOwnerPin(ctx)) }
    var autoRefresh by remember { mutableStateOf(HakTvStore.isAutoRefresh(ctx)) }
    var refreshMins by remember { mutableStateOf(HakTvStore.getRefreshMinutes(ctx)) }
    var geminiKey by remember { mutableStateOf(HakTvStore.getGeminiKey(ctx)) }
    var aiNote by remember { mutableStateOf(SmartHealthEngine.cleanAiText(HakTvStore.getAiNote(ctx))) }
    var movieAiNote by remember { mutableStateOf(SmartHealthEngine.cleanAiText(HakTvStore.getDailyMovieAiNote(ctx))) }
    var tonightMovieId by remember { mutableStateOf(HakTvStore.getTonightMovieId(ctx)) }
    var hideOffline by remember { mutableStateOf(HakTvStore.isHideOffline(ctx)) }
    var appTheme by remember { mutableStateOf(HakTvStore.getTheme(ctx)) }
    var kidsMode by remember { mutableStateOf(HakTvStore.isKidsMode(ctx)) }
    var dataSaver by remember { mutableStateOf(HakTvStore.isDataSaver(ctx)) }
    var seriesInitialSection by remember { mutableStateOf("الكل") }
    var backupDialogText by remember { mutableStateOf("") }
    var showBackupDialog by remember { mutableStateOf(false) }

    val themeGold = when (appTheme) {
        "emerald" -> Color(0xFF10D98D)
        "blue" -> Color(0xFF38BDF8)
        else -> Gold
    }
    val themeCrimson = when (appTheme) {
        "emerald" -> Color(0xFF059669)
        "blue" -> Color(0xFF2563EB)
        else -> Crimson
    }

    var playingChannel by remember { mutableStateOf<TvChannel?>(null) }
    var inAppWebItem by remember { mutableStateOf<Pair<String, String>?>(null) }
    var selectedCountry by remember { mutableStateOf("الكل") }
    var selectedGroup by remember { mutableStateOf("الكل") }
    var showAllChannelsFlat by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var moviesLoading by remember { mutableStateOf(false) }
    var resolvingMovie by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("") }
    var aiM3uSummary by remember { mutableStateOf("جاهز للبحث التلقائي عن القوائم المجانية كل 15 دقيقة") }
    var showPinDialog by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var showChatDialog by remember { mutableStateOf(false) }
    var selectedWilaya by remember { mutableStateOf(HakTvStore.getWilaya(ctx)) }
    var autoLandscape by remember { mutableStateOf(HakTvStore.isAutoLandscape(ctx)) }
    var broadcastPopupMsg by remember { mutableStateOf("") }
    var cloudConfig by remember { mutableStateOf(AppCloudConfig()) }
    var introSoundEnabled by remember { mutableStateOf(HakTvStore.isIntroSoundEnabled(ctx)) }
    var showSplashIntro by remember { mutableStateOf(true) }
    var adhanEnabled by remember { mutableStateOf(HakTvStore.isAdhanEnabled(ctx)) }
    var fajrQuiet by remember { mutableStateOf(HakTvStore.isFajrQuiet(ctx)) }
    var activeAdhanPrayer by remember { mutableStateOf("") }
    var preAdhanHint by remember { mutableStateOf("") }
    var matchPickerFor by remember { mutableStateOf<MatchFixture?>(null) }
    var ownerUnlockedSession by remember { mutableStateOf(HakTvStore.isOwnerSessionActive(ctx)) }
    var showVodLibrary by remember { mutableStateOf(false) }
    val deviceId = remember { HakTvStore.getDeviceId(ctx) }
    var netQuality by remember { mutableStateOf<NetQualityInfo?>(null) }
    var showOwnerPanel by remember { mutableStateOf(false) }
    var lastBackPressMs by remember { mutableStateOf(0L) }

    fun persistChannelsAsync(list: List<TvChannel>) {
        scope.launch(Dispatchers.IO) { HakTvStore.saveChannels(ctx, list) }
    }

    fun persistMoviesAsync(list: List<MovieItem>) {
        scope.launch(Dispatchers.IO) { HakTvStore.saveMovies(ctx, list) }
    }

    fun refreshMoviesNow(silent: Boolean = false) {
        if (moviesLoading) return
        moviesLoading = true
        if (!silent) statusBanner = "جارٍ تحديث البيانات..."
        scope.launch {
            try {
                val fetched = MovieRepository.fetchDailyCatalog()
                if (fetched.isNotEmpty()) {
                    movies = fetched
                    persistMoviesAsync(fetched)
                    val note = MovieRepository.askGeminiDailyMoviePick(geminiKey, fetched)
                    movieAiNote = note
                    HakTvStore.setDailyMovieAiNote(ctx, note)
                    HakTvStore.setLastMovieSyncDate(ctx, MovieRepository.todayKey())
                    if (!silent) Toast.makeText(ctx, "🎬 تم تحديث ${fetched.size} فيلم (2000–2026)!", Toast.LENGTH_LONG).show()
                } else if (!silent) {
                    Toast.makeText(ctx, "تعذّر التحديث حالياً.", Toast.LENGTH_SHORT).show()
                }
            } finally {
                moviesLoading = false
                if (!silent) statusBanner = ""
            }
        }
    }

    fun runAiM3uDiscovery(silent: Boolean = false) {
        if (!silent) {
            busy = true
            statusBanner = "🤖 الذكاء الاصطناعي يبحث عن روابط M3U/M3U8 المجانية..."
        }
        scope.launch {
            try {
                val res = SmartM3uDiscovery.discoverAndFetchAll(geminiKey)
                if (res.channels.isNotEmpty()) {
                    val newIds = res.playlists.map { it.id }.toSet()
                    val updatedPl = (playlists.filterNot { it.id in newIds } + res.playlists).distinctBy { it.url }
                    val merged = withContext(Dispatchers.Default) {
                        SmartHealthEngine.mergeBackupServers(
                            (channels.filterNot { it.sourceId in newIds } + res.channels).distinctBy { it.url }
                        )
                    }
                    playlists = updatedPl
                    channels = merged
                    HakTvStore.savePlaylists(ctx, updatedPl)
                    persistChannelsAsync(merged)
                    aiM3uSummary = res.summary
                    if (!silent) {
                        val shieldNote = if (res.blockedCount > 0) " · 🛡 حُظرت ${res.blockedCount}" else ""
                        Toast.makeText(ctx, "🤖 ${res.summary}$shieldNote", Toast.LENGTH_LONG).show()
                    }
                } else if (!silent) {
                    aiM3uSummary = "تعذّر الوصول لمصادر M3U حالياً — تحقق من الإنترنت."
                    Toast.makeText(ctx, aiM3uSummary, Toast.LENGTH_SHORT).show()
                }
            } finally {
                if (!silent) {
                    busy = false
                    statusBanner = ""
                }
            }
        }
    }

    fun runFullSmartRefresh(silent: Boolean = false) {
        if (busy) return
        busy = true
        if (!silent) statusBanner = "تحديث ذكي شامل لكل الأقسام..."
        scope.launch {
            try {
                if (remoteJsonUrl.isNotBlank()) {
                    val rj = withContext(Dispatchers.IO) { runCatching { M3uParser.fetchRemoteConfigJson(remoteJsonUrl) } }
                    if (rj.isSuccess) {
                        val (ann, remCh) = rj.getOrThrow()
                        if (ann.isNotBlank()) {
                            announcement = ann
                            HakTvStore.setAnnouncement(ctx, ann)
                        }
                        if (remCh.isNotEmpty()) {
                            val merged = withContext(Dispatchers.Default) {
                                SmartHealthEngine.mergeBackupServers((channels.filterNot { it.sourceId == "remote_json" } + remCh).distinctBy { it.url })
                            }
                            channels = merged
                            persistChannelsAsync(merged)
                        }
                    }
                }
                if (channels.isNotEmpty()) {
                    val sampleSize = channels.size.coerceAtMost(140)
                    val sweep = SmartHealthEngine.checkAndPruneChannels(channels, limit = sampleSize, maxFailsBeforeDelete = 1)
                    channels = sweep.channels
                    persistChannelsAsync(sweep.channels)

                    val noteRes = withContext(Dispatchers.IO) {
                        SmartHealthEngine.askGeminiStatus(geminiKey, sweep.channels.size, sweep.onlineCount, sampleSize)
                    }
                    val baseNote = SmartHealthEngine.cleanAiText(noteRes.getOrElse { "" })
                    val cleanNote = if (sweep.removedCount > 0) "$baseNote · تم حذف ${sweep.removedCount} قناة معطّلة تلقائياً." else baseNote
                    if (cleanNote.isNotBlank()) {
                        aiNote = cleanNote
                        HakTvStore.setAiNote(ctx, cleanNote)
                    }
                    if (!silent) {
                        val delInfo = if (sweep.removedCount > 0) " · حُذفت ${sweep.removedCount} معطّلة" else ""
                        Toast.makeText(ctx, "⚡ اكتمل الفحص: ${sweep.onlineCount}/$sampleSize شغّالة$delInfo", Toast.LENGTH_LONG).show()
                    }
                }
                // AI Auto-Discovery for free public M3U/M3U8 playlists every 15 minutes
                runAiM3uDiscovery(silent = true)
                // Refresh movies catalog as part of the 15-minute cycle
                refreshMoviesNow(silent = true)
            } finally {
                busy = false
                if (!silent) statusBanner = ""
            }
        }
    }

    LaunchedEffect(Unit) {
        val (loadedCh, loadedMv) = withContext(Dispatchers.IO) {
            HakTvStore.getChannels(ctx) to HakTvStore.getMovies(ctx)
        }
        channels = loadedCh
        movies = loadedMv
        cacheLoaded = true
        scope.launch { netQuality = NetworkQualityHelper.measure(ctx) }
        scope.launch {
            val cloudMatches = FirebaseCloudBridge.fetchCloudMatches()
            val espnMatches = RealMatchesService.fetchTodayMatches()
            val mergedMatches = (cloudMatches + espnMatches).distinctBy { it.id }
            if (mergedMatches.isNotEmpty()) {
                matches = mergedMatches
                HakTvStore.saveMatches(ctx, mergedMatches)
            }
        }
        // Live Firebase Cloud Firestore instant owner config sync + device presence
        scope.launch {
            FirebaseCloudBridge.heartbeatDevice(deviceId, HakTvStore.getChatNickname(ctx), "10.7.2-ultra")
            val fbCfg = FirebaseCloudBridge.fetchLiveConfig()
            if (fbCfg != null) {
                cloudConfig = fbCfg
                if (fbCfg.announcement.isNotBlank()) {
                    announcement = fbCfg.announcement
                    HakTvStore.setAnnouncement(ctx, fbCfg.announcement)
                }
                if (fbCfg.popup.isNotBlank() && fbCfg.popup != HakTvStore.getLastSeenPopup(ctx)) {
                    broadcastPopupMsg = fbCfg.popup
                    HakTvStore.setLastSeenPopup(ctx, fbCfg.popup)
                }
                if (fbCfg.remoteJsonUrl.isNotBlank() && fbCfg.remoteJsonUrl != remoteJsonUrl) {
                    remoteJsonUrl = fbCfg.remoteJsonUrl
                    HakTvStore.setRemoteJsonUrl(ctx, fbCfg.remoteJsonUrl)
                }
                val syncSig = "${fbCfg.forceSyncStamp}|${fbCfg.remoteM3uUrls}|${fbCfg.remoteJsonUrl}"
                if ((fbCfg.remoteM3uUrls.isNotBlank() || fbCfg.remoteJsonUrl.isNotBlank()) && syncSig != HakTvStore.getLastCloudSyncSig(ctx)) {
                    HakTvStore.setLastCloudSyncSig(ctx, syncSig)
                    pendingCloudM3uUrls = fbCfg.remoteM3uList()
                    if (fbCfg.remoteJsonUrl.isNotBlank()) runFullSmartRefresh(silent = true)
                }
            }
        }
        // Immediately sync central owner remote config (GitHub Gist) on every launch!
        if (remoteJsonUrl.isNotBlank()) {
            scope.launch(Dispatchers.IO) {
                val rj = runCatching { M3uParser.fetchRemoteConfigJson(remoteJsonUrl) }
                if (rj.isSuccess) {
                    val (ann, remCh) = rj.getOrThrow()
                    val remotePop = M3uParser.fetchRemotePopup(remoteJsonUrl)
                    val lastPop = HakTvStore.getLastSeenPopup(ctx)
                    withContext(Dispatchers.Main) {
                        if (remotePop.isNotBlank() && remotePop != lastPop) {
                            broadcastPopupMsg = remotePop
                            HakTvStore.setLastSeenPopup(ctx, remotePop)
                        }
                        if (ann.isNotBlank()) {
                            announcement = ann
                            HakTvStore.setAnnouncement(ctx, ann)
                        }
                        if (remCh.isNotEmpty()) {
                            val merged = SmartHealthEngine.mergeBackupServers(
                                (channels.filterNot { it.sourceId == "remote_json" } + remCh).distinctBy { it.url }
                            )
                            channels = merged
                            persistChannelsAsync(merged)
                        }
                    }
                }
            }
        }
    }

    // Automatic Adhan alert loop for the user's selected Algerian wilaya
    LaunchedEffect(selectedWilaya, adhanEnabled) {
        if (!adhanEnabled) { preAdhanHint = ""; return@LaunchedEffect }
        val wilaya = PrayerTimesHelper.WILAYAS.firstOrNull { it.arName == selectedWilaya } ?: PrayerTimesHelper.WILAYAS.first()
        val timings = PrayerTimesHelper.fetchForCity(wilaya.enCity)
        val prayers = listOf(
            "الفجر" to timings.fajr,
            "الظهر" to timings.dhuhr,
            "العصر" to timings.asr,
            "المغرب" to timings.maghrib,
            "العشاء" to timings.isha
        )
        while (adhanEnabled) {
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Algiers"))
            val hh = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val mm = cal.get(java.util.Calendar.MINUTE)
            val nowMins = hh * 60 + mm
            val dayTag = "${cal.get(java.util.Calendar.YEAR)}-${cal.get(java.util.Calendar.DAY_OF_YEAR)}"
            var hint = ""
            for ((pName, pTime) in prayers) {
                val parts = pTime.split(":")
                val ph = parts.getOrNull(0)?.toIntOrNull() ?: continue
                val pm = parts.getOrNull(1)?.toIntOrNull() ?: continue
                val pMins = ph * 60 + pm
                val diff = pMins - nowMins
                if (diff in 1..5) {
                    hint = "🕌 تبقّى $diff د لأذان $pName"
                }
                if (diff == 0) {
                    val key = "${dayTag}_$pName"
                    if (HakTvStore.getLastAdhanKey(ctx) != key) {
                        HakTvStore.setLastAdhanKey(ctx, key)
                        activeAdhanPrayer = pName
                    }
                }
            }
            preAdhanHint = hint
            delay(20_000L)
        }
    }

    // Keep device online status & live Firebase config fresh every 4 minutes
    LaunchedEffect(Unit) {
        while (true) {
            delay(4 * 60_000L)
            FirebaseCloudBridge.heartbeatDevice(deviceId, HakTvStore.getChatNickname(ctx), "10.7.2-ultra")
            val fbCfg = FirebaseCloudBridge.fetchLiveConfig()
            if (fbCfg != null) {
                cloudConfig = fbCfg
                if (fbCfg.announcement.isNotBlank()) {
                    announcement = fbCfg.announcement
                    HakTvStore.setAnnouncement(ctx, fbCfg.announcement)
                }
                if (fbCfg.popup.isNotBlank() && fbCfg.popup != HakTvStore.getLastSeenPopup(ctx)) {
                    broadcastPopupMsg = fbCfg.popup
                    HakTvStore.setLastSeenPopup(ctx, fbCfg.popup)
                }
                if (fbCfg.remoteJsonUrl.isNotBlank() && fbCfg.remoteJsonUrl != remoteJsonUrl) {
                    remoteJsonUrl = fbCfg.remoteJsonUrl
                    HakTvStore.setRemoteJsonUrl(ctx, fbCfg.remoteJsonUrl)
                }
                val syncSig = "${fbCfg.forceSyncStamp}|${fbCfg.remoteM3uUrls}|${fbCfg.remoteJsonUrl}"
                if ((fbCfg.remoteM3uUrls.isNotBlank() || fbCfg.remoteJsonUrl.isNotBlank()) && syncSig != HakTvStore.getLastCloudSyncSig(ctx)) {
                    HakTvStore.setLastCloudSyncSig(ctx, syncSig)
                    pendingCloudM3uUrls = fbCfg.remoteM3uList()
                    if (fbCfg.remoteJsonUrl.isNotBlank()) runFullSmartRefresh(silent = true)
                }
            }
        }
    }

    // Automatic full refresh every 15 minutes (default) for everything!
    LaunchedEffect(autoRefresh, refreshMins) {
        while (autoRefresh) {
            delay(refreshMins * 60_000L)
            runFullSmartRefresh(silent = true)
        }
    }

    BackHandler(enabled = playingChannel == null && inAppWebItem == null) {
        when {
            broadcastPopupMsg.isNotBlank() -> broadcastPopupMsg = ""
            showChatDialog -> showChatDialog = false
            showAiDialog -> showAiDialog = false
            showOwnerPanel -> showOwnerPanel = false
            showPinDialog -> showPinDialog = false
            tab == TvTab.CHANNELS && (selectedGroup != "الكل" || selectedCountry != "الكل" || showAllChannelsFlat) -> {
                selectedGroup = "الكل"
                selectedCountry = "الكل"
                showAllChannelsFlat = false
            }
            tab != TvTab.CHANNELS -> tab = TvTab.CHANNELS
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs < 2000L) activity?.finish()
                else {
                    lastBackPressMs = now
                    Toast.makeText(ctx, "اضغط رجوع مرة أخرى للخروج", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun openChannel(ch: TvChannel) {
        if (!SafeFilter.isChannelSafe(ch)) {
            Toast.makeText(ctx, "🛡 تم حظر هذه القناة لحماية العائلة.", Toast.LENGTH_SHORT).show()
            return
        }
        showSplashIntro = false
        HakTvStore.pushRecent(ctx, ch.id)
        recents = HakTvStore.getRecents(ctx)
        FutureCinemaEngine.recordChannelHabit(ctx, ch.id); playingChannel = ch
    }

    fun watchMovie(m: MovieItem) {
        if (resolvingMovie) return
        resolvingMovie = true
        scope.launch {
            val url = MovieRepository.resolvePlayableUrl(m)
            resolvingMovie = false
            if (url.isNullOrBlank()) {
                Toast.makeText(ctx, "تعذّر إيجاد رابط تشغيل مباشر لهذا الفيلم حالياً.", Toast.LENGTH_LONG).show()
            } else {
                playingChannel = TvChannel(
                    id = "mv_${m.id}",
                    name = "${m.title} (${m.year})",
                    url = url,
                    group = m.genre,
                    country = "🎬 فيلم",
                    logoUrl = m.posterUrl,
                    sourceId = "movie",
                    isOnline = true
                )
            }
        }
    }

    fun toggleFav(ch: TvChannel) {
        val next = if (ch.id in favs) favs - ch.id else favs + ch.id
        favs = next
        HakTvStore.saveFavorites(ctx, next)
    }

    fun toggleMovieFav(m: MovieItem) {
        val next = if (m.id in movieFavs) movieFavs - m.id else movieFavs + m.id
        movieFavs = next
        HakTvStore.saveMovieFavs(ctx, next)
    }

    fun importM3u(name: String, url: String, hintCountry: String = "") {
        if (url.isBlank()) return
        busy = true
        statusBanner = "جارٍ جلب «$name»..."
        scope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { M3uParser.fetchPlaylist(name, url, hintCountry = hintCountry) } }
            busy = false
            statusBanner = ""
            if (res.isSuccess) {
                val (pl, newCh, blocked) = res.getOrThrow()
                val updatedPl = playlists.filterNot { it.url == pl.url } + pl
                val merged = withContext(Dispatchers.Default) {
                    SmartHealthEngine.mergeBackupServers((channels.filterNot { c -> c.sourceId == pl.id } + newCh).distinctBy { it.url })
                }
                playlists = updatedPl
                channels = merged
                HakTvStore.savePlaylists(ctx, updatedPl)
                persistChannelsAsync(merged)
                val shieldNote = if (blocked > 0) " (🛡 حُظرت $blocked)" else ""
                Toast.makeText(ctx, "✅ تم دمج ${merged.size} قناة$shieldNote", Toast.LENGTH_LONG).show()
                tab = TvTab.CHANNELS
            } else {
                Toast.makeText(ctx, res.exceptionOrNull()?.message ?: "تعذّر جلب القائمة", Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(pendingCloudM3uUrls) {
        if (pendingCloudM3uUrls.isNotEmpty()) {
            val urls = pendingCloudM3uUrls
            pendingCloudM3uUrls = emptyList()
            urls.forEachIndexed { idx, m3uUrl ->
                importM3u("☁️ قناة سحابية #${idx + 1}", m3uUrl)
            }
        }
    }

    fun importPack(packLabel: String, sources: List<M3uParser.PackSource>) {
        if (busy) return
        busy = true
        statusBanner = "جارٍ تحميل $packLabel بالتوازي..."
        scope.launch {
            val (pls, newCh, blocked) = M3uParser.fetchPackParallel(sources)
            busy = false
            statusBanner = ""
            if (newCh.isEmpty()) {
                Toast.makeText(ctx, "تعذّر تحميل الباقة — تحقق من الإنترنت.", Toast.LENGTH_LONG).show()
                return@launch
            }
            val newIds = pls.map { it.id }.toSet()
            val updatedPl = playlists.filterNot { it.id in newIds } + pls
            val merged = withContext(Dispatchers.Default) {
                SmartHealthEngine.mergeBackupServers((channels.filterNot { it.sourceId in newIds } + newCh).distinctBy { it.url })
            }
            playlists = updatedPl
            channels = merged
            HakTvStore.savePlaylists(ctx, updatedPl)
            persistChannelsAsync(merged)
            val dzCount = merged.count { it.country == "🇩🇿 الجزائر" }
            val shieldNote = if (blocked > 0) " · 🛡 حُظرت $blocked" else ""
            Toast.makeText(ctx, "🚀 تمت إضافة ${newCh.size} قناة (الجزائر: $dzCount)$shieldNote", Toast.LENGTH_LONG).show()
            tab = TvTab.CHANNELS
        }
    }

    val activeCh = playingChannel
    val activeWeb = inAppWebItem
    if (activeWeb != null) {
        InAppWebPlayerOverlay(
            title = activeWeb.first,
            url = activeWeb.second,
            accentPrimary = themeGold,
            onClose = { inAppWebItem = null }
        )
    } else if (activeCh != null) {
        val isMovie = activeCh.sourceId == "movie"
        LivePlayerOverlay(
            channel = activeCh,
            allChannels = if (isMovie) emptyList() else channels,
            isFavorite = activeCh.id in favs,
            inPipMode = inPipMode,
            dataSaver = dataSaver,
            netLevel = netQuality?.level ?: 2,
            startPositionMs = if (isMovie) HakTvStore.getMoviePosMs(ctx, activeCh.id.removePrefix("mv_")) else 0L,
            onSavePosition = if (isMovie) { pos ->
                HakTvStore.saveMoviePosMs(ctx, activeCh.id.removePrefix("mv_"), pos)
            } else null,
            onToggleFavorite = {
                if (isMovie) {
                    val mv = movies.firstOrNull { "mv_${it.id}" == activeCh.id }
                    if (mv != null) toggleMovieFav(mv)
                } else toggleFav(activeCh)
            },
            onSwitchChannel = { openChannel(it) },
            onMarkDead = { deadCh ->
                val updated = channels.map { if (it.id == deadCh.id) it.copy(isOnline = false, failCount = it.failCount + 1) else it }
                channels = updated
                persistChannelsAsync(updated)
            },
            onClose = { playingChannel = null }
        )
    } else {
        Box(modifier = Modifier.fillMaxSize().background(if (appTheme == "amoled") Color.Black else BgObsidian)) {
            if (appTheme != "amoled") {
                Image(
                    painter = painterResource(id = R.drawable.app_bg_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.58f)
                )
            }
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x70060509),
                            Color(0x30060509),
                            Color(0x55060509),
                            Color(0xB8060509)
                        )
                    )
                )
            )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardVelvet.copy(alpha = 0.56f))
                    .border(0.5.dp, Gold.copy(0.28f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.haktv_logo),
                        contentDescription = "Abdelhak TV",
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).border(1.dp, Gold.copy(0.55f), RoundedCornerShape(11.dp))
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("ABDELHAK TV", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, letterSpacing = 0.5.sp)
                            Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Crimson).padding(horizontal = 5.dp, vertical = 1.dp)) {
                                Text("v10.7.2", color = Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Text("🛡 ${channels.size} قناة مباشرة · تحديث كل ${refreshMins}د", color = Emerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (busy || moviesLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Gold, strokeWidth = 2.dp)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(SkyBlue.copy(0.16f))
                                .border(1.dp, SkyBlue.copy(0.55f), CircleShape)
                                .clickable { showAiDialog = true },
                            contentAlignment = Alignment.Center
                        ) { Text("🤖", fontSize = 15.sp) }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Emerald.copy(0.18f))
                                .border(1.dp, Emerald.copy(0.65f), CircleShape)
                                .clickable {
                                    val fastest = channels.filter { it.isOnline }
                                        .sortedWith(compareBy<TvChannel> { if (it.pingMs > 0) it.pingMs else 999_999 }
                                            .thenByDescending { it.country == "🇩🇿 الجزائر" })
                                        .firstOrNull()
                                    if (fastest != null) openChannel(fastest)
                                    else Toast.makeText(ctx, "لا توجد قنوات شغّالة حالياً.", Toast.LENGTH_SHORT).show()
                                },
                            contentAlignment = Alignment.Center
                        ) { Text("⚡", fontSize = 14.sp) }
                        IconButton(onClick = {
                            if (channels.isEmpty()) importPack("باقة الجزائر والعرب", ARAB_MEGA_PACK)
                            else runFullSmartRefresh(silent = false)
                        }) { Icon(Icons.Rounded.Refresh, "تحديث ذكي", tint = Gold) }
                    }
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).border(1.5.dp, Gold, CircleShape).clickable { if (ownerUnlockedSession) showOwnerPanel = true else showPinDialog = true }
                    ) {
                        Image(painter = painterResource(id = R.drawable.owner_avatar), contentDescription = "لوحة المالك", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                }
            }

            // Continuous scrolling luxury marquee banner with Owner photo thumbnail (RTL!)
            if (cloudConfig.announcementEnabled) {
                LuxuryOwnerMarqueeBanner(
                    accentPrimary = themeGold,
                    accentSecondary = themeCrimson,
                    customText = cloudConfig.announcement,
                    colorKey = cloudConfig.announcementColor,
                    onClick = { openExternalUrl(ctx, cloudConfig.supportUrl.ifBlank { TELEGRAM_URL }) }
                )
            }

            if (cloudConfig.featuredBanner.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Crimson.copy(0.24f))
                        .border(0.6.dp, Crimson.copy(0.75f))
                        .clickable {
                            val target = cloudConfig.featuredChannelName.trim()
                            val match = if (target.isNotBlank()) {
                                channels.firstOrNull { it.name.contains(target, ignoreCase = true) }
                            } else null
                            if (match != null) openChannel(match)
                            else if (target.isNotBlank()) Toast.makeText(ctx, "لم يُعثر على القناة: $target", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "🔴 ${cloudConfig.featuredBanner}",
                        color = TextMain,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (cloudConfig.featuredChannelName.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Gold)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("شاهد الآن", color = BgObsidian, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            if (preAdhanHint.isNotBlank()) {
                Box(
                    modifier = Modifier.fillMaxWidth().background(Emerald.copy(0.2f)).padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(preAdhanHint, color = Emerald, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            if (statusBanner.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(SkyBlue.copy(0.14f)).padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = SkyBlue, strokeWidth = 2.dp)
                    Text(statusBanner, color = SkyBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (tab == TvTab.CHANNELS && channels.isNotEmpty()) {
                val (moodTitle, aiPicks) = remember(channels.size, recents) {
                    AbdelhakAiEngine.recommendForNow(channels, recents)
                }
                val lastWatched = remember(channels, recents) {
                    recents.firstOrNull()?.let { rid -> channels.firstOrNull { it.id == rid } }
                }
                androidx.compose.foundation.lazy.LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardVelvet.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (lastWatched != null) {
                        item(key = "resume_last") {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Emerald.copy(0.22f))
                                    .border(0.8.dp, Emerald.copy(0.65f), RoundedCornerShape(99.dp))
                                    .clickable { openChannel(lastWatched) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text("▶ أكمل: ${AbdelhakAiEngine.cleanChannelName(lastWatched.name).take(16)}", color = Emerald, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    item(key = "ai_mood_lbl") {
                        Text(moodTitle, color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    items(aiPicks.size) { idx ->
                        val pk = aiPicks[idx]
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(SkyBlue.copy(0.16f))
                                .border(0.7.dp, SkyBlue.copy(0.55f), RoundedCornerShape(99.dp))
                                .clickable { openChannel(pk) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("👑 ${AbdelhakAiEngine.cleanChannelName(pk.name).take(16)}", color = TextMain, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    item(key = "share_app") {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(Gold.copy(0.18f))
                                .border(0.7.dp, Gold.copy(0.6f), RoundedCornerShape(99.dp))
                                .clickable {
                                    val sendIntent = android.content.Intent().apply {
                                        action = android.content.Intent.ACTION_SEND
                                        putExtra(android.content.Intent.EXTRA_TEXT, "شاهد القنوات المباشرة مجاناً عبر ABDELHAK TV v10.0-ULTRA! للتواصل: https://t.me/kasim335")
                                        type = "text/plain"
                                    }
                                    ctx.startActivity(android.content.Intent.createChooser(sendIntent, "مشاركة ABDELHAK TV"))
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("📤 مشاركة", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    TvTab.CHANNELS -> YacineHomeScreen(
                        cinematicHeader = {
                            if (selectedGroup == "الكل" && selectedCountry == "الكل" && !showAllChannelsFlat && channels.isNotEmpty()) {
                                CinematicHomeShowcase(
                                    channels = if (kidsMode) channels.filter { AbdelhakAiEngine.isSafeForKids(it) } else channels,
                                    matches = matches,
                                    favs = favs,
                                    recents = recents,
                                    accentPrimary = themeGold,
                                    accentSecondary = themeCrimson,
                                    onPlay = { openChannel(it) },
                                    onWatchMatch = { mt ->
                                        val exact = if (mt.channelHint.isNotBlank() && mt.channelHint != "رياضة") {
                                            channels.firstOrNull { it.name.contains(mt.channelHint, ignoreCase = true) && it.isOnline }
                                        } else null
                                        if (exact != null) openChannel(exact)
                                        else matchPickerFor = mt
                                    }
                                )
                            }
                        },
                        channels = if (kidsMode) channels.filter { AbdelhakAiEngine.isSafeForKids(it) } else channels,
                        movies = movies,
                        tonightMovieId = tonightMovieId,
                        cacheLoaded = cacheLoaded,
                        favs = favs,
                        recents = recents,
                        announcement = announcement,
                        aiNote = aiNote,
                        hideOffline = hideOffline,
                        selectedCountry = selectedCountry,
                        selectedGroup = selectedGroup,
                        showAllChannelsFlat = showAllChannelsFlat,
                        onSelectCountry = { selectedCountry = it },
                        onSelectGroup = { selectedGroup = it; showAllChannelsFlat = false },
                        onShowAllFlat = { showAllChannelsFlat = true; selectedGroup = "الكل"; selectedCountry = "الكل" },
                        onClearFilters = { selectedGroup = "الكل"; selectedCountry = "الكل"; showAllChannelsFlat = false },
                        onToggleHideOffline = {
                            hideOffline = !hideOffline
                            HakTvStore.setHideOffline(ctx, hideOffline)
                        },
                        onPlay = { openChannel(it) },
                        onToggleFav = { toggleFav(it) },
                        onOpenTonightMovie = { showAiDialog = true },
                        onOpenMatches = { tab = TvTab.ENTERTAINMENT },
                        onImportArabMega = { importPack("باقة الجزائر والعرب", ARAB_MEGA_PACK) },
                        onImportAlgeria = { importM3u("🇩🇿 قنوات الجزائر", PUBLIC_DZ_M3U, hintCountry = "🇩🇿 الجزائر") },
                        onImportCategories = { importPack("الباقة العالمية بالتصنيفات", GLOBAL_CATEGORIES_PACK) },
                        selectedWilaya = selectedWilaya,
                        netQuality = netQuality,
                        onChangeWilaya = { selectedWilaya = it; HakTvStore.setWilaya(ctx, it) },
                        onGoPlaylists = { tab = TvTab.PLAYLISTS }
                    )
                    TvTab.ENTERTAINMENT -> EntertainmentScreen(
                        matches = matches,
                        accentPrimary = themeGold,
                        onWatchMatch = { m ->
                            val exact = if (m.channelHint.isNotBlank() && m.channelHint != "رياضة") {
                                channels.firstOrNull { it.name.contains(m.channelHint, ignoreCase = true) && it.isOnline }
                            } else null
                            if (exact != null) openChannel(exact)
                            else matchPickerFor = m
                        },
                        onPlayKahf = { openChannel(it) },
                        onOpenAiAssistant = { showAiDialog = true },
                        onOpenCommunityChat = { showChatDialog = true },
                        onOpenEntertainmentChannels = {
                            selectedGroup = "ترفيه"
                            selectedCountry = "الكل"
                            tab = TvTab.CHANNELS
                        }
                    )
                    TvTab.COUNTRIES -> CountriesScreen(
                        channels = channels,
                        onPickCountry = { ctry ->
                            selectedCountry = ctry
                            selectedGroup = "الكل"
                            showAllChannelsFlat = false
                            tab = TvTab.CHANNELS
                        }
                    )
                    TvTab.PLAYLISTS -> PlaylistsScreen(
                        playlists = playlists,
                        busy = busy,
                        aiM3uSummary = aiM3uSummary,
                        refreshMins = refreshMins,
                        onRunAiDiscovery = { runAiM3uDiscovery(silent = false) },
                        onImportArabMega = { importPack("باقة الجزائر والعرب", ARAB_MEGA_PACK) },
                        onImportAlgeria = { importM3u("🇩🇿 قنوات الجزائر", PUBLIC_DZ_M3U, hintCountry = "🇩🇿 الجزائر") },
                        onImportCategories = { importPack("الباقة العالمية بالتصنيفات", GLOBAL_CATEGORIES_PACK) },
                        onImportFreeTv = { importM3u("⭐ Free-TV HD المختارة", PUBLIC_FREE_TV_M3U) },
                        onImportCustomM3u = { name, url -> importM3u(name.ifBlank { "قائمة M3U" }, url) },
                        onAddManualChannel = { name, url, group, country ->
                            if (SafeFilter.isBlocked(name, group, url)) {
                                Toast.makeText(ctx, "🛡 تم رفض هذه القناة — المحتوى غير اللائق محظور.", Toast.LENGTH_LONG).show()
                            } else {
                                val normGrp = M3uParser.normalizeGroup(group, name)
                                val ch = TvChannel(
                                    "m_" + UUID.randomUUID().toString().take(8),
                                    name.trim(), url.trim(), normGrp,
                                    CountryDetector.detect(name, group, country),
                                    sourceId = "manual", isOnline = true
                                )
                                val updated = SmartHealthEngine.mergeBackupServers(listOf(ch) + channels)
                                channels = updated
                                persistChannelsAsync(updated)
                                Toast.makeText(ctx, "✅ تمت إضافة «${ch.name}»", Toast.LENGTH_SHORT).show()
                                tab = TvTab.CHANNELS
                            }
                        },
                        onDeletePlaylist = { pl ->
                            val uPl = playlists.filterNot { it.id == pl.id }
                            val uCh = channels.filterNot { it.sourceId == pl.id }
                            playlists = uPl; channels = uCh
                            HakTvStore.savePlaylists(ctx, uPl); persistChannelsAsync(uCh)
                            Toast.makeText(ctx, "تم حذف القائمة وقنواتها", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardVelvet.copy(alpha = 0.62f))
                    .border(0.5.dp, Color.White.copy(0.14f))
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TvTab.values().forEach { t ->
                    val sel = tab == t
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (sel) Brush.horizontalGradient(listOf(Crimson, Gold))
                                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            )
                            .clickable { tab = t }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(t.icon, t.label, tint = if (sel) Color.White else TextAsh, modifier = Modifier.size(18.dp))
                        Text(t.label, color = if (sel) Color.White else TextAsh, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, maxLines = 1)
                    }
                }
            }
        }
        }
    }

    if (showVodLibrary) {
        VodLibraryDialog(
            onPlayStream = { title, url ->
                showVodLibrary = false
                playingChannel = TvChannel(
                    id = "vod_${url.hashCode()}",
                    name = title,
                    url = url,
                    group = "أفلام ومسلسلات",
                    country = "VOD",
                    isOnline = true
                )
            },
            onDismiss = { showVodLibrary = false }
        )
    }

    if (playingChannel == null && inAppWebItem == null && !showSplashIntro && !showChatDialog && !showOwnerPanel && !showVodLibrary) {
        if (cloudConfig.vodEnabled || ownerUnlockedSession) Box(modifier = Modifier.fillMaxSize().padding(bottom = 146.dp, end = 16.dp), contentAlignment = Alignment.BottomEnd) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFF8B5CF6))))
                    .border(1.5.dp, Color.White.copy(0.45f), CircleShape)
                    .clickable { showVodLibrary = true },
                contentAlignment = Alignment.Center
            ) {
                Text("🎬", fontSize = 20.sp)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(start = 14.dp, bottom = 74.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Emerald, SkyBlue)))
                    .border(1.5.dp, Color.White.copy(0.75f), CircleShape)
                    .clickable { showChatDialog = true },
                contentAlignment = Alignment.Center
            ) {
                Text("💬", fontSize = 22.sp)
            }
        }
    }

    if (showSplashIntro && playingChannel == null && inAppWebItem == null) {
        SplashIntroOverlay(
            soundEnabled = false,
            accentPrimary = themeGold,
            customTagline = cloudConfig.splashTagline,
            onFinish = { showSplashIntro = false }
        )
    }

    if (activeAdhanPrayer.isNotBlank()) {
        AdhanAlertDialog(
            prayerName = activeAdhanPrayer,
            wilayaName = selectedWilaya,
            quietMode = (activeAdhanPrayer == "الفجر" && fajrQuiet),
            accentPrimary = themeGold,
            onDismiss = { activeAdhanPrayer = "" }
        )
    }

    val pickerMatch = matchPickerFor
    if (pickerMatch != null) {
        val sportsList = remember(channels, pickerMatch.id) {
            channels.filter { it.isOnline && (it.group == "رياضة" || it.name.contains("sport", ignoreCase = true) || it.name.contains("bein", ignoreCase = true) || it.name.contains("tv6", ignoreCase = true)) }
                .sortedByDescending { AbdelhakAiEngine.channelQualityScore(it) }
                .take(15)
        }
        Dialog(onDismissRequest = { matchPickerFor = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(CardVelvet)
                    .border(1.dp, themeGold.copy(0.5f), RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("⚽ اختر القناة الناقلة للمباراة", color = themeGold, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                Text("${pickerMatch.homeTeam} × ${pickerMatch.awayTeam}", color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                if (sportsList.isEmpty()) {
                    Text("لا توجد قنوات رياضية شغّالة في قوائمك حالياً — حدّث القنوات من تبويب القوائم.", color = TextAsh, fontSize = 11.5.sp)
                } else {
                    LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(sportsList, key = { it.id }) { sc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BgObsidian.copy(0.8f))
                                    .clickable {
                                        matchPickerFor = null
                                        openChannel(sc)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(AbdelhakAiEngine.cleanChannelName(sc.name), color = TextMain, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(if (sc.pingMs > 0) "${sc.pingMs}ms" else "تشغيل", color = Emerald, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
                OutlinedButton(onClick = { matchPickerFor = null }, modifier = Modifier.fillMaxWidth()) {
                    Text("إغلاق", color = TextAsh)
                }
            }
        }
    }

    if (showPinDialog) {
        OwnerPinDialog(ownerPin, { ownerUnlockedSession = true; HakTvStore.setOwnerSessionActive(ctx, true); showPinDialog = false; showOwnerPanel = true }, { showPinDialog = false })
    }

    if (showAiDialog) {
        AiAssistantDialog(
            geminiKey = geminiKey,
            totalChannels = channels.size,
            accentPrimary = themeGold,
            onDismiss = { showAiDialog = false }
        )
    }

    if (showChatDialog) {
        val myNick = HakTvStore.getChatNickname(ctx)
        val myMuted = cloudConfig.mutedSet().contains(deviceId.lowercase()) || cloudConfig.mutedSet().contains(myNick.trim().lowercase())
        val myMod = cloudConfig.modSet().contains(deviceId.lowercase()) || cloudConfig.modSet().contains(myNick.trim().lowercase())
        CommunityChatDialog(
            accentPrimary = themeGold,
            chatEnabled = cloudConfig.chatEnabled,
            isBanned = FirebaseCloudBridge.isDeviceBanned(cloudConfig, deviceId, myNick),
            isMuted = myMuted,
            isOwner = ownerUnlockedSession,
            isMod = myMod,
            pinnedNotice = cloudConfig.pinnedChatNotice,
            slowModeSeconds = cloudConfig.slowModeSeconds,
            onBanSender = { sender ->
                val cur = cloudConfig.bannedSet().toMutableSet()
                cur.add(sender.trim().lowercase())
                val updated = cloudConfig.copy(bannedDevices = cur.joinToString(","))
                cloudConfig = updated
                scope.launch { FirebaseCloudBridge.pushLiveConfig(updated) }
            },
            onDismiss = { showChatDialog = false }
        )
    }

    if (cloudConfig.maintenanceMode && !ownerUnlockedSession) {
        Dialog(onDismissRequest = {}) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CardVelvet)
                    .border(1.dp, Crimson.copy(0.7f), RoundedCornerShape(22.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("🛠 صيانة مؤقتة", color = Crimson, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text(
                    cloudConfig.maintenanceMsg.ifBlank { "التطبيق تحت الصيانة السريعة لتحسين البث، سنعود بعد قليل." },
                    color = TextMain,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                val latest = FirebaseCloudBridge.fetchLiveConfig()
                                if (latest != null) cloudConfig = latest
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold)
                    ) { Text("إعادة المحاولة", color = BgObsidian, fontWeight = FontWeight.ExtraBold) }
                    OutlinedButton(
                        onClick = { if (ownerUnlockedSession) showOwnerPanel = true else showPinDialog = true },
                        border = BorderStroke(1.dp, Color.White.copy(0.25f))
                    ) { Text("دخول المالك", color = TextAsh, fontSize = 11.5.sp) }
                }
            }
        }
    }

    if (cloudConfig.minVersionCode > 21 && cloudConfig.updateUrl.isNotBlank() && !ownerUnlockedSession) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = CardVelvet,
            title = { Text("🚀 تحديث جديد متوفر!", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp) },
            text = { Text("يرجى تحميل أحدث نسخة من ABDELHAK TV للاستمرار في المشاهدة بأفضل جودة وثبات.", color = TextMain, fontSize = 12.5.sp) },
            confirmButton = {
                Button(
                    onClick = { openExternalUrl(ctx, cloudConfig.updateUrl) },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald)
                ) { Text("تحديث الآن", color = BgObsidian, fontWeight = FontWeight.ExtraBold) }
            }
        )
    }

    if (broadcastPopupMsg.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { broadcastPopupMsg = "" },
            containerColor = CardVelvet,
            title = { Text("📢 إشعار هام من ABDELHAK TV", color = themeGold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) },
            text = { Text(broadcastPopupMsg, color = TextMain, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = { broadcastPopupMsg = "" },
                    colors = ButtonDefaults.buttonColors(containerColor = themeGold)
                ) { Text("حسناً", color = BgObsidian, fontWeight = FontWeight.ExtraBold) }
            }
        )
    }

    var dismissOptionalUpdate by remember { mutableStateOf(false) }
    val currentVerCode = 38
    val hasNewCloudUpdate = (cloudConfig.updateEnabled && cloudConfig.latestVersionCode > currentVerCode) ||
        (cloudConfig.minVersionCode > currentVerCode && cloudConfig.updateUrl.isNotBlank())
    val isMandatoryUpdate = cloudConfig.updateMandatory || cloudConfig.minVersionCode > currentVerCode
    if (hasNewCloudUpdate && (!dismissOptionalUpdate || isMandatoryUpdate) && !showSplashIntro && !showOwnerPanel) {
        AppUpdateDialog(
            cfg = cloudConfig,
            currentVersionCode = currentVerCode,
            onDismiss = { dismissOptionalUpdate = true }
        )
    }

    if (showOwnerPanel) {
        OwnerControlDialog(
            totalChannels = channels.size,
            onlineChannelsCount = channels.count { it.isOnline },
            totalPlaylists = playlists.size,
            announcement = announcement,
            remoteJsonUrl = remoteJsonUrl,
            autoRefresh = autoRefresh,
            refreshMinutes = refreshMins,
            geminiKey = geminiKey,
            currentPin = ownerPin,
            currentEntryCode = entryCode,
            aiNote = aiNote,
            busy = busy || moviesLoading,
            matches = matches,
            onAddMatch = { m ->
                val u = listOf(m) + matches
                matches = u
                HakTvStore.saveMatches(ctx, u)
                scope.launch {
                    val ok = FirebaseCloudBridge.pushCloudMatch(m)
                    Toast.makeText(ctx, if (ok) "✅ تمت إضافة المباراة ونشرها لكل الهواتف!" else "✅ تمت إضافتها محلياً.", Toast.LENGTH_SHORT).show()
                }
            },
            onDeleteMatch = { id ->
                val u = matches.filterNot { it.id == id }
                matches = u
                HakTvStore.saveMatches(ctx, u)
                scope.launch { FirebaseCloudBridge.deleteCloudMatch(id) }
            },
            onSaveAnnouncement = {
                announcement = it
                HakTvStore.setAnnouncement(ctx, it)
                val updated = cloudConfig.copy(announcement = it)
                cloudConfig = updated
                scope.launch {
                    val ok = FirebaseCloudBridge.pushLiveConfig(updated)
                    Toast.makeText(ctx, if (ok) "🔥 تم نشر الإعلان فوراً لكل الهواتف عبر Firebase!" else "تم تحديث الإعلان محلياً (تحقق من Firestore).", Toast.LENGTH_LONG).show()
                }
            },
            cloudConfig = cloudConfig,
            onPushCloudConfig = { updatedCfg ->
                cloudConfig = updatedCfg
                if (updatedCfg.announcement.isNotBlank()) {
                    announcement = updatedCfg.announcement
                    HakTvStore.setAnnouncement(ctx, updatedCfg.announcement)
                }
                scope.launch {
                    val ok = FirebaseCloudBridge.pushLiveConfig(updatedCfg)
                    Toast.makeText(
                        ctx,
                        if (ok) "🔥 تم نشر كل الإعدادات فوراً لكل الهواتف عبر Firebase!" else "تعذّر الاتصال بـ Firebase.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            onSaveRemoteAndSync = { remoteJsonUrl = it; HakTvStore.setRemoteJsonUrl(ctx, it); runFullSmartRefresh(silent = false) },
            onToggleAutoRefresh = { autoRefresh = it; HakTvStore.setAutoRefresh(ctx, it) },
            onSetRefreshMinutes = { refreshMins = it; HakTvStore.setRefreshMinutes(ctx, it) },
            onSaveGeminiKey = { geminiKey = it; HakTvStore.setGeminiKey(ctx, it); Toast.makeText(ctx, "تم حفظ مفتاح الذكاء الاصطناعي", Toast.LENGTH_SHORT).show() },
            onChangePin = { ownerPin = it; HakTvStore.setOwnerPin(ctx, it); Toast.makeText(ctx, "🔐 تم تغيير كلمة السر", Toast.LENGTH_SHORT).show() },
            onChangeEntryCode = { code ->
                val clean = code.filter { it.isDigit() }
                if (clean.length in 4..8) {
                    onEntryCodeChanged(clean)
                    Toast.makeText(ctx, "🔑 تم تحديث كود دخول التطبيق!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(ctx, "أدخل 4 إلى 8 أرقام لكود الدخول", Toast.LENGTH_SHORT).show()
                }
            },
            onRunSmartNow = { runFullSmartRefresh(silent = false) },
            onRefreshMoviesNow = { refreshMoviesNow(silent = false) },
            onRemoveOffline = {
                val kept = channels.filter { it.isOnline }
                val rem = channels.size - kept.size
                channels = kept
                persistChannelsAsync(kept)
                Toast.makeText(ctx, "تم حذف $rem قناة غير متجاوبة", Toast.LENGTH_SHORT).show()
            },
            onClearAll = {
                channels = emptyList(); playlists = emptyList()
                persistChannelsAsync(emptyList()); HakTvStore.savePlaylists(ctx, emptyList())
                Toast.makeText(ctx, "تم مسح كل القنوات والقوائم", Toast.LENGTH_SHORT).show()
            },
            appTheme = appTheme,
            kidsMode = kidsMode,
            dataSaver = dataSaver,
            autoLandscape = autoLandscape,
            onToggleAutoLandscape = { autoLandscape = it; HakTvStore.setAutoLandscape(ctx, it) },
            onSmartClean = {
                try { ctx.cacheDir.deleteRecursively() } catch (_: Exception) {}
                val sorted = channels.sortedWith(compareByDescending<TvChannel> { it.isOnline }.thenBy { if (it.pingMs > 0) it.pingMs else 999_999 })
                channels = sorted; persistChannelsAsync(sorted)
                Toast.makeText(ctx, "🧹 تم تنظيف الملفات المؤقتة وترتيب أسرع القنوات!", Toast.LENGTH_LONG).show()
            },
            onSetTheme = { appTheme = it; HakTvStore.setTheme(ctx, it) },
            onToggleKidsMode = { kidsMode = it; HakTvStore.setKidsMode(ctx, it); Toast.makeText(ctx, if (it) "🧸 تم تفعيل وضع الأطفال الآمن" else "تم إيقاف وضع الأطفال", Toast.LENGTH_SHORT).show() },
            onToggleDataSaver = { dataSaver = it; HakTvStore.setDataSaver(ctx, it) },
            introSoundEnabled = introSoundEnabled,
            onToggleIntroSound = { introSoundEnabled = it; HakTvStore.setIntroSoundEnabled(ctx, it) },
            adhanEnabled = adhanEnabled,
            onToggleAdhan = { adhanEnabled = it; HakTvStore.setAdhanEnabled(ctx, it) },
            fajrQuiet = fajrQuiet,
            onToggleFajrQuiet = { fajrQuiet = it; HakTvStore.setFajrQuiet(ctx, it) },
            onOpenBackup = { backupDialogText = HakTvStore.exportBackupJson(ctx); showBackupDialog = true },
            onLogoutOwner = {
                ownerUnlockedSession = false
                HakTvStore.setOwnerSessionActive(ctx, false)
                showOwnerPanel = false
                Toast.makeText(ctx, "تم تسجيل الخروج من لوحة المالك", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showOwnerPanel = false }
        )

    if (showBackupDialog) {
        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            containerColor = CardVelvet,
            title = { Text("💾 نسخة احتياطية واستعادة (JSON)", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = backupDialogText,
                        onValueChange = { backupDialogText = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 200.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.2f), focusedTextColor = TextMain, unfocusedTextColor = TextMain)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(backupDialogText))
                                Toast.makeText(ctx, "تم نسخ النسخة الاحتياطية!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Gold),
                            modifier = Modifier.weight(1f)
                        ) { Text("نسخ", color = BgObsidian, fontWeight = FontWeight.ExtraBold) }
                        Button(
                            onClick = {
                                val ok = HakTvStore.importBackupJson(ctx, backupDialogText)
                                if (ok) {
                                    favs = HakTvStore.getFavorites(ctx)
                                    movieFavs = HakTvStore.getMovieFavs(ctx)
                                    appTheme = HakTvStore.getTheme(ctx)
                                    dataSaver = HakTvStore.isDataSaver(ctx)
                                    announcement = HakTvStore.getAnnouncement(ctx)
                                    Toast.makeText(ctx, "✅ تمت استعادة الإعدادات والمفضلة بنجاح!", Toast.LENGTH_LONG).show()
                                    showBackupDialog = false
                                } else {
                                    Toast.makeText(ctx, "ملف النسخة الاحتياطية غير صالح.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                            modifier = Modifier.weight(1f)
                        ) { Text("استعادة", color = BgObsidian, fontWeight = FontWeight.ExtraBold) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBackupDialog = false }) { Text("إغلاق", color = Gold, fontWeight = FontWeight.Bold) }
            }
        )
    }
    }
}

private fun isBeinChannel(ch: TvChannel): Boolean {
    val n = ch.name.lowercase()
    return n.contains("bein") || n.contains("beinsport") || n.contains("بين سبورت") || n.contains("بي ان سبورت") || n.contains("بي إن")
}

private fun isArabicChannel(ch: TvChannel): Boolean {
    val arabCountries = setOf(
        "🇩🇿 الجزائر", "🇲🇦 المغرب", "🇹🇳 تونس", "🇪🇬 مصر",
        "🇸🇦 السعودية", "🇶🇦 قطر", "🇦🇪 الإمارات", "🇰🇼 الكويت",
        "🇯🇴 الأردن", "🇮🇶 العراق", "🇸🇾 سوريا", "🇱🇧 لبنان",
        "🇵🇸 فلسطين", "🇱🇾 ليبيا", "🇸🇩 السودان", "🇾🇪 اليمن",
        "🇧🇭 البحرين", "🇴🇲 عُمان", "🇲🇷 موريتانيا"
    )
    return ch.country in arabCountries ||
        ch.name.any { it in '؀'..'ۿ' } ||
        ch.name.contains("arabic", ignoreCase = true) ||
        ch.name.contains("arab", ignoreCase = true)
}

private fun extractChannelNumber(name: String): Int {
    val m = Regex("(\\d{1,3})").find(name)
    return m?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 9999
}

private data class HomeTile(
    val id: String,
    val title: String,
    val icon: String,
    val count: Int,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
private fun YacineHomeScreen(
    channels: List<TvChannel>,
    movies: List<MovieItem>,
    tonightMovieId: String,
    cacheLoaded: Boolean,
    favs: Set<String>,
    recents: List<String>,
    announcement: String,
    aiNote: String,
    hideOffline: Boolean,
    selectedCountry: String,
    selectedGroup: String,
    showAllChannelsFlat: Boolean,
    onSelectCountry: (String) -> Unit,
    onSelectGroup: (String) -> Unit,
    onShowAllFlat: () -> Unit,
    onClearFilters: () -> Unit,
    onToggleHideOffline: () -> Unit,
    onPlay: (TvChannel) -> Unit,
    onToggleFav: (TvChannel) -> Unit,
    onOpenTonightMovie: () -> Unit,
    onOpenMatches: () -> Unit,
    onImportArabMega: () -> Unit,
    onImportAlgeria: () -> Unit,
    onImportCategories: () -> Unit,
    selectedWilaya: String = "النعامة (المشرية)",
    netQuality: NetQualityInfo? = null,
    onChangeWilaya: (String) -> Unit = {},
    onGoPlaylists: () -> Unit,
    cinematicHeader: @Composable () -> Unit = {}
) {
    val homeCtx = LocalContext.current
    var search by remember { mutableStateOf("") }
    var searchHistory by remember { mutableStateOf(HakTvStore.getSearchHistory(homeCtx)) }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
        if (spoken.isNotBlank()) {
            search = spoken
            HakTvStore.pushSearchHistory(homeCtx, spoken)
            searchHistory = HakTvStore.getSearchHistory(homeCtx)
        }
    }
    val dateLabel = remember {
        val tz = java.util.TimeZone.getTimeZone("Africa/Algiers")
        val gFmt = java.text.SimpleDateFormat("HH:mm · dd/MM/yyyy", java.util.Locale.getDefault()).apply { timeZone = tz }
        gFmt.format(java.util.Date())
    }
    var tonightStatus by remember { mutableStateOf(MovieRepository.tonightMovieStatus()) }
    LaunchedEffect(Unit) {
        while (true) {
            tonightStatus = MovieRepository.tonightMovieStatus()
            delay(1000L)
        }
    }
    val (isTonightLive, tonightCountdown) = tonightStatus
    val tonightMovie = remember(movies, tonightMovieId) { MovieRepository.pickTonightMovie(movies, tonightMovieId) }

    val baseChannels = remember(channels, hideOffline) {
        if (hideOffline) channels.filter { it.isOnline } else channels
    }
    val dzCount = remember(baseChannels) { baseChannels.count { it.country == "🇩🇿 الجزائر" } }
    val beinCount = remember(baseChannels) { baseChannels.count { isBeinChannel(it) } }
    val arabicCount = remember(baseChannels) { baseChannels.count { isArabicChannel(it) } }
    val categoryCounts = remember(baseChannels) {
        val m = HashMap<String, Int>()
        baseChannels.forEach { m[it.group] = (m[it.group] ?: 0) + 1 }
        m
    }
    val isBrowseGrid = search.isBlank() && selectedCountry == "الكل" && selectedGroup == "الكل" && !showAllChannelsFlat

    val filteredList = remember(baseChannels, favs, search, selectedCountry, selectedGroup) {
        baseChannels.filter { c ->
            val grpOk = when (selectedGroup) {
                "الكل" -> true
                "المفضلة" -> c.id in favs
                "باقة beIN" -> isBeinChannel(c)
                "القنوات العربية" -> isArabicChannel(c)
                else -> c.group == selectedGroup
            }
            (selectedCountry == "الكل" || c.country == selectedCountry) &&
                grpOk &&
                (search.isBlank() || c.name.contains(search, ignoreCase = true) || c.country.contains(search, ignoreCase = true) || c.group.contains(search, ignoreCase = true))
        }.let { list ->
            if (selectedGroup == "باقة beIN") {
                list.sortedWith(
                    compareBy<TvChannel> { extractChannelNumber(it.name) }
                        .thenByDescending { it.isOnline }
                        .thenBy { it.name.lowercase() }
                )
            } else {
                list.sortedWith(
                    compareByDescending<TvChannel> { it.country == "🇩🇿 الجزائر" }
                        .thenByDescending { it.isOnline }
                )
            }
        }
    }

    val recentChannels = remember(channels, recents) {
        recents.mapNotNull { id -> channels.firstOrNull { it.id == id } }.take(6)
    }
    val fastestChannels = remember(baseChannels) {
        SmartHealthEngine.findFastestChannels(baseChannels, limit = 10)
    }

    val homeTiles = remember(baseChannels, categoryCounts, favs, dzCount, beinCount, arabicCount) {
        listOf(
            HomeTile("dz", "قنوات الجزائر", "🇩🇿", dzCount, Gold) { onSelectCountry("🇩🇿 الجزائر") },
            HomeTile("bein", "باقة beIN", "🏆", beinCount, Color(0xFF9333EA)) { onSelectGroup("باقة beIN") },
            HomeTile("arabic_all", "القنوات العربية", "🌍", arabicCount, Emerald) { onSelectGroup("القنوات العربية") },
            HomeTile("sport", "رياضة عامة", "⚽", categoryCounts["رياضة"] ?: 0, Crimson) { onSelectGroup("رياضة") },
            HomeTile("movies", "قنوات أفلام", "🎬", categoryCounts["أفلام"] ?: 0, SkyBlue) { onSelectGroup("أفلام") },
            HomeTile("ent", "ترفيه ومسلسلات", "📺", categoryCounts["ترفيه"] ?: 0, Emerald) { onSelectGroup("ترفيه") },
            HomeTile("news", "أخبار", "📰", categoryCounts["أخبار"] ?: 0, Color(0xFFF97316)) { onSelectGroup("أخبار") },
            HomeTile("kids", "أطفال", "🧸", categoryCounts["أطفال"] ?: 0, Color(0xFFEC4899)) { onSelectGroup("أطفال") },
            HomeTile("islamic", "إسلامي وقرآن", "🕌", categoryCounts["إسلامي"] ?: 0, Emerald) { onSelectGroup("إسلامي") },
            HomeTile("doc", "وثائقي", "🌍", categoryCounts["وثائقي"] ?: 0, SkyBlue) { onSelectGroup("وثائقي") },
            HomeTile("music", "موسيقى", "🎵", categoryCounts["موسيقى"] ?: 0, Color(0xFFA855F7)) { onSelectGroup("موسيقى") },
            HomeTile("culture", "ثقافة وتعليم", "🎓", categoryCounts["ثقافة"] ?: 0, Gold) { onSelectGroup("ثقافة") },
            HomeTile("favs", "المفضلة", "⭐", favs.size, Gold) { onSelectGroup("المفضلة") },
            HomeTile("all", "كل القنوات", "📡", baseChannels.size, Crimson) { onShowAllFlat() }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (announcement.isNotBlank()) {
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Gold.copy(0.11f)).border(0.6.dp, Gold.copy(0.35f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(announcement, color = Gold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (!cacheLoaded) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Gold)
            }
        } else if (channels.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())
                ) {
                    Text("أهلاً بك في ABDELHAK TV", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    Text("اختر باقة جاهزة للتحميل الفوري (قنوات عامة مجانية ومرتّبة بأسلوب سهل وسريع):", color = TextAsh, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Button(onClick = onImportArabMega, colors = ButtonDefaults.buttonColors(containerColor = Emerald), modifier = Modifier.fillMaxWidth()) {
                        Text("🚀 باقة الجزائر + العربية الشاملة", color = BgObsidian, fontWeight = FontWeight.ExtraBold)
                    }
                    Button(onClick = onImportAlgeria, colors = ButtonDefaults.buttonColors(containerColor = Gold), modifier = Modifier.fillMaxWidth()) {
                        Text("🇩🇿 قنوات الجزائر فقط", color = BgObsidian, fontWeight = FontWeight.ExtraBold)
                    }
                    Button(onClick = onImportCategories, colors = ButtonDefaults.buttonColors(containerColor = Crimson), modifier = Modifier.fillMaxWidth()) {
                        Text("⚽🌍 رياضة · عربية · أخبار · أطفال", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(onClick = onGoPlaylists, border = BorderStroke(1.dp, Gold.copy(0.55f)), modifier = Modifier.fillMaxWidth()) {
                        Text("🤖 البحث الذكي التلقائي عن القوائم", color = Gold, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = search, onValueChange = { search = it },
                    placeholder = { Text("ابحث عن قناة أو دولة...", color = TextAsh, fontSize = 11.5.sp) },
                    singleLine = true, modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.14f), focusedTextColor = TextMain, unfocusedTextColor = TextMain)
                )
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(SkyBlue.copy(0.2f)).border(0.8.dp, SkyBlue.copy(0.6f), RoundedCornerShape(12.dp)).clickable {
                        try {
                            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-DZ")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "انطق اسم القناة...")
                            }
                            voiceLauncher.launch(i)
                        } catch (_: Exception) {
                            Toast.makeText(homeCtx, "البحث الصوتي غير متوفر على هذا الجهاز.", Toast.LENGTH_SHORT).show()
                        }
                    }.padding(horizontal = 11.dp, vertical = 14.dp)
                ) { Text("🎙", fontSize = 14.sp) }
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (hideOffline) Emerald else CardVelvet).border(0.8.dp, if (hideOffline) Emerald else Color.White.copy(0.16f), RoundedCornerShape(12.dp)).clickable { onToggleHideOffline() }.padding(horizontal = 10.dp, vertical = 14.dp)
                ) {
                    Text(if (hideOffline) "🟢 متصل" else "الكل", color = if (hideOffline) BgObsidian else TextAsh, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            if (isBrowseGrid) {
                // YACINE TV-STYLE BOLD CATEGORY CARD GRID
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 10.dp)
                ) {
                    item(key = "cinematic_header") {
                        cinematicHeader()
                    }
                    if (searchHistory.isNotEmpty()) {
                        item(key = "search_hist") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(searchHistory, key = { "sh_$it" }) { q ->
                                    Box(
                                        modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(CardVelvet.copy(alpha = 0.52f)).border(0.6.dp, Gold.copy(0.35f), RoundedCornerShape(99.dp)).clickable { search = q }.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("🕘 $q", color = Gold, fontSize = 9.5.sp, fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }

                    item(key = "clock_net_strip") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("🇩🇿 الجزائر $dateLabel", color = TextMain, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            if (netQuality != null) {
                                val nc = when (netQuality.level) { 2 -> Emerald; 1 -> Gold; else -> Crimson }
                                Text("📶 ${netQuality.label} · ${netQuality.recommendedQuality}", color = nc, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    item(key = "prayer_times_card") {
                        PrayerTimesCard(
                            selectedWilaya = selectedWilaya,
                            accentPrimary = Gold,
                            onChangeWilaya = onChangeWilaya
                        )
                    }

                    if (aiNote.isNotBlank()) {
                        item(key = "ai_note") {
                            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SkyBlue.copy(0.1f)).border(0.6.dp, SkyBlue.copy(0.35f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text("🧠 $aiNote", color = SkyBlue, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    // Featured double row: Matches Today + Tonight's Movie (21:00 Algeria)
                    item(key = "hero_duo") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(listOf(Crimson.copy(0.24f), CardVelvet.copy(alpha = 0.34f))))
                                    .border(1.dp, Crimson.copy(0.55f), RoundedCornerShape(18.dp))
                                    .clickable { onOpenMatches() }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("⚽ مباريات اليوم", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                                Text("الألعاب · يوم الجمعة · المباريات", color = TextAsh, fontSize = 10.sp)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(listOf(Gold.copy(0.22f), CardVelvet.copy(alpha = 0.34f))))
                                    .border(1.dp, if (isTonightLive) Crimson else Gold.copy(0.55f), RoundedCornerShape(18.dp))
                                    .clickable { onOpenTonightMovie() }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("🤖 مساعد ذكي 24/7", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, maxLines = 1)
                                Text(
                                    if (FridayKahfHelper.isFridayNow()) "🕌 سورة الكهف متاحة اليوم" else "اسأل عن القنوات والجودة",
                                    color = Emerald,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (fastestChannels.isNotEmpty()) {
                        item(key = "fastest_strip") {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("⚡ أسرع القنوات الآن", color = Emerald, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(fastestChannels, key = { "fast_${it.id}" }) { ch ->
                                        val pColor = if (ch.pingMs < 400) Emerald else if (ch.pingMs < 900) Gold else Crimson
                                        Row(
                                            modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(CardElevated).border(0.8.dp, pColor.copy(0.55f), RoundedCornerShape(99.dp)).clickable { onPlay(ch) }.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(pColor))
                                            Text(ch.name.take(14), color = TextMain, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text("${ch.pingMs}ms", color = pColor, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (recentChannels.isNotEmpty()) {
                        item(key = "rec_strip") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(recentChannels, key = { "rec_${it.id}" }) { ch ->
                                    Row(
                                        modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(CardVelvet).border(0.7.dp, Emerald.copy(0.45f), RoundedCornerShape(99.dp)).clickable { onPlay(ch) }.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Emerald))
                                        Text(ch.name.take(15), color = TextMain, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // 2-column vibrant category tiles
                    items(homeTiles.chunked(2)) { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { tile ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Brush.verticalGradient(listOf(tile.accent.copy(0.18f), CardVelvet.copy(alpha = 0.30f))))
                                        .border(1.dp, tile.accent.copy(0.55f), RoundedCornerShape(18.dp))
                                        .clickable { tile.onClick() }
                                        .padding(vertical = 16.dp, horizontal = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(tile.icon, fontSize = 28.sp)
                                    Text(tile.title, color = TextMain, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, maxLines = 1)
                                    Box(modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(tile.accent.copy(0.18f)).padding(horizontal = 10.dp, vertical = 2.dp)) {
                                        Text("${tile.count} قناة", color = tile.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // Inside selected category / country / search results
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CardElevated).padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val label = buildString {
                        if (selectedCountry != "الكل") append("$selectedCountry · ")
                        if (selectedGroup != "الكل") append("$selectedGroup · ")
                        if (showAllChannelsFlat) append("كل القنوات · ")
                        append("${filteredList.size} قناة")
                    }
                    Text(label, color = Gold, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "← رجوع للأقسام",
                        color = SkyBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            search = ""
                            onClearFilters()
                        }
                    )
                }

                if (filteredList.isEmpty() && selectedGroup == "باقة beIN") {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardVelvet).border(1.dp, Gold.copy(0.4f), RoundedCornerShape(18.dp)).padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(if (selectedGroup == "باقة beIN") "🏆 باقة beIN المرتبة" else "🇸🇦 باقة الرياضة السعودية المرتبة", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, textAlign = TextAlign.Center)
                            Text(
                                "هذه الباقة تجمع وترتّب تلقائياً بالأرقام كل القنوات المطابقة من قوائم M3U الخاصة بك. لا يتم تضمين بث مشفّر مقرصن داخل التطبيق. أضف قائمتك من تبويب «القوائم» وستظهر هنا مرتبة فوراً.",
                                color = TextAsh,
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = onGoPlaylists, colors = ButtonDefaults.buttonColors(containerColor = Gold)) {
                                Text("إضافة قائمة M3U الآن", color = BgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredList, key = { it.id }) { ch ->
                            ChannelCard(ch, ch.id in favs, { onPlay(ch) }, { onToggleFav(ch) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CountriesScreen(channels: List<TvChannel>, onPickCountry: (String) -> Unit) {
    val grouped = remember(channels) {
        channels.groupBy { it.country }.entries.sortedWith(
            compareByDescending<Map.Entry<String, List<TvChannel>>> { it.key == "🇩🇿 الجزائر" }
                .thenByDescending { it.value.size }
        )
    }
    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("تصفّح القنوات حسب الدولة", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        if (grouped.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("أضف قائمة M3U أو باقة جاهزة لترتيب القنوات حسب الدول.", color = TextAsh, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(grouped, key = { it.key }) { (ctry, list) ->
                    val isDz = ctry == "🇩🇿 الجزائر"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDz) Gold.copy(0.18f) else CardVelvet.copy(alpha = 0.44f))
                            .border(0.9.dp, if (isDz) Gold.copy(0.55f) else Gold.copy(0.22f), RoundedCornerShape(16.dp))
                            .clickable { onPickCountry(ctry) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ctry, color = if (isDz) Gold else TextMain, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        Box(modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(Emerald.copy(0.16f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text("${list.size} قناة", color = Emerald, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelCard(channel: TvChannel, isFavorite: Boolean, onPlay: () -> Unit, onToggleFav: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardVelvet.copy(alpha = 0.56f))
            .border(0.8.dp, if (channel.isOnline) Emerald.copy(0.22f) else Crimson.copy(0.28f), RoundedCornerShape(16.dp))
            .clickable { onPlay() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ChannelLogoBadge(channel.name, channel.logoUrl)
        Column(modifier = Modifier.weight(1f)) {
            Text(channel.name, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (channel.isOnline) Emerald else Crimson))
                val extraSrv = if (channel.backupUrls.isNotEmpty()) " · ${channel.backupUrls.size + 1} سيرفرات" else ""
                val pingTxt = if (channel.pingMs > 0) " · ${channel.pingMs}ms" else ""
                Text("${channel.country} · ${M3uParser.categoryIcon(channel.group)} ${channel.group}$extraSrv$pingTxt", color = if (channel.pingMs in 1..399) Emerald else TextAsh, fontSize = 10.sp, maxLines = 1)
            }
        }
        IconButton(onClick = onToggleFav) { Icon(Icons.Rounded.Star, "مفضلة", tint = if (isFavorite) Gold else Color.White.copy(0.25f)) }
        Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(Crimson), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, "تشغيل", tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun PlaylistsScreen(
    playlists: List<PlaylistSource>,
    busy: Boolean,
    aiM3uSummary: String,
    refreshMins: Int,
    onRunAiDiscovery: () -> Unit,
    onImportArabMega: () -> Unit,
    onImportAlgeria: () -> Unit,
    onImportCategories: () -> Unit,
    onImportFreeTv: () -> Unit,
    onImportCustomM3u: (String, String) -> Unit = { _, _ -> },
    onAddManualChannel: (String, String, String, String) -> Unit,
    onDeletePlaylist: (PlaylistSource) -> Unit
) {
    var chName by remember { mutableStateOf("") }
    var chUrl by remember { mutableStateOf("") }
    var chGroup by remember { mutableStateOf("رياضة") }
    var chCountry by remember { mutableStateOf("🇩🇿 الجزائر") }
    var m3uTitleIn by remember { mutableStateOf("") }
    var m3uUrlIn by remember { mutableStateOf("") }
    val plCtx = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("إدارة الباقات والقوائم", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        Text("باقات عامة قانونية جاهزة للتحميل السريع بالتوازي:", color = TextAsh, fontSize = 11.5.sp)

        Button(onClick = onImportArabMega, enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = Emerald), modifier = Modifier.fillMaxWidth()) {
            Text("🚀 باقة الجزائر + العربية الشاملة (8 مصادر)", color = BgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onImportAlgeria, enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = Gold), modifier = Modifier.weight(1f)) {
                Text("🇩🇿 الجزائر فقط", color = BgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
            }
            Button(onClick = onImportFreeTv, enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = SkyBlue), modifier = Modifier.weight(1f)) {
                Text("⭐ Free-TV HD", color = BgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
            }
        }
        Button(onClick = onImportCategories, enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = Crimson), modifier = Modifier.fillMaxWidth()) {
            Text("⚽🌍 باقة التصنيفات العالمية (رياضة · أخبار · أطفال...)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
        }

        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(listOf(SkyBlue.copy(0.14f), CardVelvet))).border(1.dp, SkyBlue.copy(0.45f), RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🤖 البحث الذكي التلقائي عن روابط M3U / M3U8", color = SkyBlue, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
            Text("يبحث الذكاء الاصطناعي تلقائياً عن الروابط المجانية والقانونية في الإنترنت ويفحصها ويحدّثها كل $refreshMins دقيقة بدون أي إدخال يدوي.", color = TextAsh, fontSize = 11.sp)
            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(BgObsidian.copy(0.75f)).padding(horizontal = 10.dp, vertical = 7.dp)) {
                Text(aiM3uSummary, color = Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
            Button(enabled = !busy, onClick = onRunAiDiscovery, colors = ButtonDefaults.buttonColors(containerColor = SkyBlue), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Refresh, null, tint = BgObsidian); Spacer(Modifier.width(6.dp)); Text("بحث وتحديث بالذكاء الاصطناعي الآن", color = BgObsidian, fontWeight = FontWeight.ExtraBold)
            }
        }
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardVelvet).border(0.9.dp, Gold.copy(0.45f), RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("📥 إضافة قائمة M3U / M3U8 كاملة بالرابط", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            Text("الصق رابط master.m3u من HakBuild Pro أو أي قائمة قانونية لإضافة جميع قنواتها دفعة واحدة.", color = TextAsh, fontSize = 10.5.sp)
            OutlinedTextField(value = m3uTitleIn, onValueChange = { m3uTitleIn = it }, label = { Text("اسم القائمة (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
            OutlinedTextField(value = m3uUrlIn, onValueChange = { m3uUrlIn = it }, label = { Text("https://.../master.m3u") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val cm = plCtx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        val clip = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty().trim()
                        if (clip.startsWith("http")) m3uUrlIn = clip
                        else Toast.makeText(plCtx, "الحافظة لا تحتوي على رابط صالح", Toast.LENGTH_SHORT).show()
                    },
                    border = BorderStroke(1.dp, SkyBlue.copy(0.7f)),
                    modifier = Modifier.weight(0.45f)
                ) { Text("📋 لصق", color = SkyBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                Button(
                    enabled = m3uUrlIn.trim().startsWith("http") && !busy,
                    onClick = {
                        onImportCustomM3u(m3uTitleIn.trim().ifBlank { "قائمة M3U" }, m3uUrlIn.trim())
                        m3uTitleIn = ""; m3uUrlIn = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold),
                    modifier = Modifier.weight(0.55f)
                ) { Text("تحميل القائمة", color = BgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp) }
            }
        }
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardVelvet).border(0.8.dp, Color.White.copy(0.1f), RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("إضافة قناة واحدة (HLS / TS / MP4 / DASH / RTSP)", color = TextMain, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            OutlinedTextField(value = chName, onValueChange = { chName = it }, label = { Text("اسم القناة") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Emerald, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
            OutlinedTextField(value = chUrl, onValueChange = { chUrl = it }, label = { Text("رابط البث") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Emerald, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
            OutlinedTextField(value = chCountry, onValueChange = { chCountry = it }, label = { Text("الدولة") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Emerald, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
            OutlinedTextField(value = chGroup, onValueChange = { chGroup = it }, label = { Text("التصنيف") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Emerald, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
            Button(enabled = chName.isNotBlank() && (chUrl.startsWith("http") || chUrl.startsWith("rtsp")), onClick = { onAddManualChannel(chName, chUrl, chGroup, chCountry); chName = ""; chUrl = "" }, colors = ButtonDefaults.buttonColors(containerColor = Emerald), modifier = Modifier.fillMaxWidth()) {
                Text("حفظ القناة", color = BgObsidian, fontWeight = FontWeight.ExtraBold)
            }
        }
        if (playlists.isNotEmpty()) {
            Text("القوائم المضافة (${playlists.size})", color = Gold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            playlists.forEach { pl ->
                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardVelvet).padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pl.name, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("${pl.channelCount} قناة آمنة", color = Emerald, fontSize = 11.sp)
                    }
                    IconButton(onClick = { onDeletePlaylist(pl) }) { Icon(Icons.Rounded.Delete, "حذف", tint = Crimson) }
                }
            }
        }
    }
}

@Composable
private fun OwnerPinDialog(expectedPin: String, onSuccess: () -> Unit, onDismiss: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CardVelvet).border(1.dp, Gold.copy(0.45f), RoundedCornerShape(22.dp)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Lock, null, tint = Gold, modifier = Modifier.size(34.dp))
            Text("لوحة تحكم المالك", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Text("أدخل كلمة السر الخاصة بالمالك للمتابعة.", color = TextAsh, fontSize = 11.5.sp, textAlign = TextAlign.Center)
            OutlinedTextField(value = input, onValueChange = { input = it; err = "" }, label = { Text("كلمة السر") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.2f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
            if (err.isNotBlank()) Text(err, color = Crimson, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { if (input.trim() == expectedPin) onSuccess() else err = "كلمة السر غير صحيحة!" }, colors = ButtonDefaults.buttonColors(containerColor = Gold), modifier = Modifier.weight(1f)) {
                    Text("دخول", color = BgObsidian, fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(onClick = onDismiss, border = BorderStroke(1.dp, Color.White.copy(0.2f))) { Text("إلغاء", color = TextMain) }
            }
        }
    }
}

@Composable
private fun OwnerControlDialog(
    totalChannels: Int, onlineChannelsCount: Int, totalPlaylists: Int,
    announcement: String, remoteJsonUrl: String, autoRefresh: Boolean, refreshMinutes: Int,
    geminiKey: String, currentPin: String, currentEntryCode: String, aiNote: String, busy: Boolean, matches: List<MatchFixture>,
    onAddMatch: (MatchFixture) -> Unit, onDeleteMatch: (String) -> Unit,
    onSaveAnnouncement: (String) -> Unit, onSaveRemoteAndSync: (String) -> Unit,
    onToggleAutoRefresh: (Boolean) -> Unit, onSetRefreshMinutes: (Int) -> Unit,
    onSaveGeminiKey: (String) -> Unit, onChangePin: (String) -> Unit, onChangeEntryCode: (String) -> Unit,
    onRunSmartNow: () -> Unit, onRefreshMoviesNow: () -> Unit,
    onRemoveOffline: () -> Unit, onClearAll: () -> Unit,
    appTheme: String, kidsMode: Boolean, dataSaver: Boolean,
    onSetTheme: (String) -> Unit, onToggleKidsMode: (Boolean) -> Unit,
    onToggleDataSaver: (Boolean) -> Unit, introSoundEnabled: Boolean, onToggleIntroSound: (Boolean) -> Unit, adhanEnabled: Boolean, onToggleAdhan: (Boolean) -> Unit, fajrQuiet: Boolean, onToggleFajrQuiet: (Boolean) -> Unit, onOpenBackup: () -> Unit,
    autoLandscape: Boolean, onToggleAutoLandscape: (Boolean) -> Unit,
    onSmartClean: () -> Unit,
    cloudConfig: AppCloudConfig,
    onPushCloudConfig: (AppCloudConfig) -> Unit,
    onLogoutOwner: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val myOwnDeviceId = remember { HakTvStore.getDeviceId(ctx) }
    var activeTab by remember { mutableStateOf(0) }
    val dlgScope = rememberCoroutineScope()
    var fbStats by remember { mutableStateOf(OwnerDashboardStats()) }
    var statsLoading by remember { mutableStateOf(false) }

    // Local form state
    var annIn by remember(announcement) { mutableStateOf(announcement) }
    var annEnabledIn by remember(cloudConfig.announcementEnabled) { mutableStateOf(cloudConfig.announcementEnabled) }
    var annColorIn by remember(cloudConfig.announcementColor) { mutableStateOf(cloudConfig.announcementColor.ifBlank { "gold" }) }
    var remIn by remember(remoteJsonUrl) { mutableStateOf(remoteJsonUrl) }
    var aiKeyIn by remember(geminiKey) { mutableStateOf(geminiKey) }
    var pinIn by remember(currentPin) { mutableStateOf(currentPin) }
    var entryIn by remember(currentEntryCode) { mutableStateOf(currentEntryCode) }
    var mHome by remember { mutableStateOf("") }
    var mAway by remember { mutableStateOf("") }
    var mLeague by remember { mutableStateOf("الدوري الجزائري") }
    var mTime by remember { mutableStateOf("20:00") }
    var mCh by remember { mutableStateOf("") }

    var popupIn by remember(cloudConfig.popup) { mutableStateOf(cloudConfig.popup) }
    var featBannerIn by remember(cloudConfig.featuredBanner) { mutableStateOf(cloudConfig.featuredBanner) }
    var featChannelIn by remember(cloudConfig.featuredChannelName) { mutableStateOf(cloudConfig.featuredChannelName) }
    var chatOnIn by remember(cloudConfig.chatEnabled) { mutableStateOf(cloudConfig.chatEnabled) }
    var pinnedChatIn by remember(cloudConfig.pinnedChatNotice) { mutableStateOf(cloudConfig.pinnedChatNotice) }
    var slowModeIn by remember(cloudConfig.slowModeSeconds) { mutableStateOf(cloudConfig.slowModeSeconds) }
    var maintOnIn by remember(cloudConfig.maintenanceMode) { mutableStateOf(cloudConfig.maintenanceMode) }
    var maintMsgIn by remember(cloudConfig.maintenanceMsg) { mutableStateOf(cloudConfig.maintenanceMsg) }
    var bannedIn by remember(cloudConfig.bannedDevices) { mutableStateOf(cloudConfig.bannedDevices) }
    var mutedIn by remember(cloudConfig.mutedDevices) { mutableStateOf(cloudConfig.mutedDevices) }
    var modIn by remember(cloudConfig.modDevices) { mutableStateOf(cloudConfig.modDevices) }
    var blockedChIn by remember(cloudConfig.blockedChannels) { mutableStateOf(cloudConfig.blockedChannels) }

    var vodOnIn by remember(cloudConfig.vodEnabled) { mutableStateOf(cloudConfig.vodEnabled) }
    var gamesOnIn by remember(cloudConfig.gamesEnabled) { mutableStateOf(cloudConfig.gamesEnabled) }
    var aiOnIn by remember(cloudConfig.aiEnabled) { mutableStateOf(cloudConfig.aiEnabled) }
    var matchesOnIn by remember(cloudConfig.matchesEnabled) { mutableStateOf(cloudConfig.matchesEnabled) }
    var adhanGlobalIn by remember(cloudConfig.adhanGlobalEnabled) { mutableStateOf(cloudConfig.adhanGlobalEnabled) }
    var highTrafficIn by remember(cloudConfig.highTrafficSaver) { mutableStateOf(cloudConfig.highTrafficSaver) }
    var supportUrlIn by remember(cloudConfig.supportUrl) { mutableStateOf(cloudConfig.supportUrl.ifBlank { TELEGRAM_URL }) }
    var splashTaglineIn by remember(cloudConfig.splashTagline) { mutableStateOf(cloudConfig.splashTagline) }
    var forceSyncStampIn by remember(cloudConfig.forceSyncStamp) { mutableStateOf(cloudConfig.forceSyncStamp) }

    var minVerIn by remember(cloudConfig.minVersionCode) { mutableStateOf(if (cloudConfig.minVersionCode > 0) cloudConfig.minVersionCode.toString() else "") }
    var latestVerCodeIn by remember(cloudConfig.latestVersionCode) { mutableStateOf(if (cloudConfig.latestVersionCode > 0) cloudConfig.latestVersionCode.toString() else "35") }
    var latestVerNameIn by remember(cloudConfig.latestVersionName) { mutableStateOf(cloudConfig.latestVersionName.ifBlank { "10.7.2-ultra" }) }
    var releaseNotesIn by remember(cloudConfig.releaseNotes) { mutableStateOf(cloudConfig.releaseNotes) }
    var updMandatoryIn by remember(cloudConfig.updateMandatory) { mutableStateOf(cloudConfig.updateMandatory) }
    var updEnabledIn by remember(cloudConfig.updateEnabled) { mutableStateOf(cloudConfig.updateEnabled) }
    var updateUrlIn by remember(cloudConfig.updateUrl) { mutableStateOf(cloudConfig.updateUrl) }
    var announceUpdateInChat by remember { mutableStateOf(true) }
    var ghRepoIn by remember { mutableStateOf(HakTvStore.getOwnerGithubRepo(ctx)) }
    var ghTokenIn by remember { mutableStateOf(HakTvStore.getOwnerGithubToken(ctx)) }
    var ghUserSaved by remember { mutableStateOf(HakTvStore.getOwnerGithubUser(ctx)) }
    var ghConnected by remember { mutableStateOf(HakTvStore.isOwnerGithubConnected(ctx)) }
    var ghAuthLoading by remember { mutableStateOf(false) }
    var iptvRepoIn by remember { mutableStateOf(HakTvStore.getOwnerIptvRepo(ctx)) }
    var iptvStatus by remember { mutableStateOf<AutoIptvCloudStatus?>(null) }
    var iptvBusy by remember { mutableStateOf(false) }
    var aiHintIn by remember { mutableStateOf("") }
    var aiNotesBusy by remember { mutableStateOf(false) }
    var remoteM3uIn by remember(cloudConfig.remoteM3uUrls) { mutableStateOf(cloudConfig.remoteM3uUrls) }
    var cloudJsonIn by remember(cloudConfig.remoteJsonUrl) { mutableStateOf(cloudConfig.remoteJsonUrl.ifBlank { remoteJsonUrl }) }
    var updateHistory by remember { mutableStateOf(HakTvStore.getUpdateHistory(ctx)) }
    var showPreviewUpd by remember { mutableStateOf(false) }
    var pickedApkUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var ghUploadStatus by remember { mutableStateOf("") }
    var ghUploading by remember { mutableStateOf(false) }

    val apkPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            pickedApkUri = uri
            ghUploadStatus = "✅ تم اختيار ملف APK جاهز للرفع"
        }
    }

    fun buildConfig(
        overrideUpdateUrl: String = updateUrlIn.trim(),
        overrideUpdateEnabled: Boolean = updEnabledIn,
        overrideMandatory: Boolean = updMandatoryIn,
        overrideMinVer: Int = minVerIn.toIntOrNull() ?: 0,
        overrideMaint: Boolean = maintOnIn,
        overrideChat: Boolean = chatOnIn,
        overrideForceSync: Long = forceSyncStampIn
    ): AppCloudConfig = AppCloudConfig(
        announcement = annIn.trim(),
        announcementEnabled = annEnabledIn,
        announcementColor = annColorIn,
        popup = popupIn.trim(),
        chatEnabled = overrideChat,
        pinnedChatNotice = pinnedChatIn.trim(),
        slowModeSeconds = slowModeIn,
        maintenanceMode = overrideMaint,
        maintenanceMsg = maintMsgIn.trim(),
        minVersionCode = overrideMinVer,
        latestVersionCode = latestVerCodeIn.toIntOrNull() ?: 0,
        latestVersionName = latestVerNameIn.trim(),
        releaseNotes = releaseNotesIn.trim(),
        updateMandatory = overrideMandatory,
        updateEnabled = overrideUpdateEnabled,
        updateUrl = overrideUpdateUrl,
        featuredBanner = featBannerIn.trim(),
        featuredChannelName = featChannelIn.trim(),
        bannedDevices = bannedIn.trim(),
        mutedDevices = mutedIn.trim(),
        modDevices = modIn.trim(),
        blockedChannels = blockedChIn.trim(),
        vodEnabled = vodOnIn,
        gamesEnabled = gamesOnIn,
        aiEnabled = aiOnIn,
        matchesEnabled = matchesOnIn,
        adhanGlobalEnabled = adhanGlobalIn,
        highTrafficSaver = highTrafficIn,
        supportUrl = supportUrlIn.trim(),
        splashTagline = splashTaglineIn.trim(),
        forceSyncStamp = overrideForceSync,
        remoteM3uUrls = remoteM3uIn.trim(),
        remoteJsonUrl = cloudJsonIn.trim()
    )

    fun reloadStats() {
        statsLoading = true
        dlgScope.launch {
            fbStats = FirebaseCloudBridge.fetchOwnerStats()
            statsLoading = false
        }
    }

    LaunchedEffect(Unit) { reloadStats() }

    val tickerAccent = when (annColorIn) {
        "crimson" -> Crimson
        "emerald" -> Emerald
        "cyan" -> Color(0xFF00E5FF)
        else -> Gold
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.93f)
                .clip(RoundedCornerShape(22.dp))
                .background(BgObsidian)
                .border(1.dp, Gold.copy(0.55f), RoundedCornerShape(22.dp))
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth().background(CardVelvet).padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("👑 لوحة المالك · v10.7.2 ULTRA", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = onLogoutOwner,
                    border = BorderStroke(1.dp, Crimson.copy(0.75f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                ) { Text("🚪 خروج", color = Crimson, fontSize = 9.5.sp, fontWeight = FontWeight.Bold) }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, "إغلاق", tint = TextAsh)
                }
            }

            // 5-Tab Bar
            val tabs = listOf("📊 عام", "👥 الناس", "🚀 تحديث", "📢 إعلان", "⚙️ نظام")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E0B14))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val sel = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Gold else CardVelvet)
                            .border(0.7.dp, if (sel) Gold else Color.White.copy(0.12f), RoundedCornerShape(10.dp))
                            .clickable { activeTab = idx }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (sel) BgObsidian else TextAsh, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }
            }

            // Tab Body
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (activeTab) {
                    // ───────── TAB 0: OVERVIEW ─────────
                    0 -> {
                        Image(
                            painter = painterResource(id = R.drawable.owner_avatar),
                            contentDescription = "Abdelhak",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(66.dp).clip(CircleShape).border(2.dp, Gold, CircleShape)
                        )
                        Text("عبد الحق بلهاشمي · Abdelhak TV", color = TextMain, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniStat("القنوات", "$totalChannels", Emerald, Modifier.weight(1f))
                            MiniStat("الشغّالة", "$onlineChannelsCount", Gold, Modifier.weight(1f))
                            MiniStat("القوائم", "$totalPlaylists", SkyBlue, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            MiniStat("الأجهزة", "${fbStats.totalDevices}", SkyBlue, Modifier.weight(1f))
                            MiniStat("متصل الآن", "${fbStats.onlineDevices}", Emerald, Modifier.weight(1f))
                            MiniStat("الرسائل", "${fbStats.chatCount}", Gold, Modifier.weight(1f))
                            MiniStat("البلاغات", "${fbStats.reportCount}", Crimson, Modifier.weight(1f))
                        }
                        val aiHealth = remember(totalChannels, onlineChannelsCount, fbStats.reportCount, fbStats.reports) {
                            AbdelhakAiEngine.computePlatformHealth(totalChannels, onlineChannelsCount, fbStats.reportCount, fbStats.reports)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SkyBlue.copy(0.12f)).border(0.7.dp, SkyBlue.copy(0.45f), RoundedCornerShape(12.dp)).padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("🤖 صحة المنصة: ${aiHealth.summary}", color = SkyBlue, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            Text(aiHealth.tip, color = TextMain.copy(0.88f), fontSize = 10.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { reloadStats() },
                                colors = ButtonDefaults.buttonColors(containerColor = SkyBlue),
                                modifier = Modifier.weight(1f)
                            ) { Text(if (statsLoading) "جارٍ..." else "🔄 تحديث حي", color = BgObsidian, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold) }
                            Button(
                                onClick = {
                                    val nowStamp = System.currentTimeMillis()
                                    forceSyncStampIn = nowStamp
                                    onPushCloudConfig(buildConfig(overrideForceSync = nowStamp))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                                modifier = Modifier.weight(1f)
                            ) { Text("⚡ مزامنة الكل", color = BgObsidian, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold) }
                        }
                        // Quick Direct Console Login Links (Firebase, GitHub, Gemini AI Studio)
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardVelvet).border(0.8.dp, Gold.copy(0.4f), RoundedCornerShape(12.dp)).padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("🌐 وصول مباشر لحسابات المنصة", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { openExternalUrl(ctx, "https://console.firebase.google.com/project/abdelhak-tv/firestore") },
                                    border = BorderStroke(1.dp, Color(0xFFFF9800).copy(0.8f)),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) { Text("🔥 Firebase", color = Color(0xFFFF9800), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold) }
                                OutlinedButton(
                                    onClick = {
                                        val ghUrl = if (ghUserSaved.isNotBlank()) "https://github.com/$ghUserSaved?tab=repositories" else "https://github.com/login"
                                        openExternalUrl(ctx, ghUrl)
                                    },
                                    border = BorderStroke(1.dp, SkyBlue.copy(0.8f)),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) { Text("🐙 GitHub", color = SkyBlue, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { openExternalUrl(ctx, "https://aistudio.google.com/app/apikey") },
                                    border = BorderStroke(1.dp, Emerald.copy(0.8f)),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) { Text("🤖 مفتاح Gemini", color = Emerald, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold) }
                                OutlinedButton(
                                    onClick = {
                                        val repoClean = iptvRepoIn.trim().trim('/').ifBlank {
                                            if (ghUserSaved.isNotBlank()) "$ghUserSaved/haktv-live-list" else ""
                                        }
                                        val actUrl = if (repoClean.contains("/")) "https://github.com/$repoClean/actions" else "https://github.com/settings/tokens/new?description=ABDELHAK-TV-Owner&scopes=repo,workflow"
                                        openExternalUrl(ctx, actUrl)
                                    },
                                    border = BorderStroke(1.dp, Gold.copy(0.8f)),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) { Text("📺 Auto IPTV", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold) }
                            }
                        }
                        Button(
                            onClick = { openExternalUrl(ctx, supportUrlIn.ifBlank { TELEGRAM_URL }) },
                            colors = ButtonDefaults.buttonColors(containerColor = TelegramBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Send, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("تيليجرام الرسمي: @kasim335", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                        // Emergency lockdown
                        Button(
                            onClick = {
                                maintOnIn = true
                                chatOnIn = false
                                onPushCloudConfig(buildConfig(overrideMaint = true, overrideChat = false))
                                Toast.makeText(ctx, "🚨 تم تفعيل وضع الطوارئ (إيقاف التطبيق والدردشة عن الجميع)", Toast.LENGTH_LONG).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Crimson),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("🚨 إغلاق طارئ (صيانة + إيقاف الدردشة)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold) }
                        if (maintOnIn) {
                            OutlinedButton(
                                onClick = {
                                    maintOnIn = false
                                    chatOnIn = true
                                    onPushCloudConfig(buildConfig(overrideMaint = false, overrideChat = true))
                                    Toast.makeText(ctx, "✅ تم فك وضع الطوارئ وإعادة فتح التطبيق!", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, Emerald),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("✅ فك الطوارئ وإعادة الفتح", color = Emerald, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold) }
                        }
                        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Emerald.copy(0.14f)).border(0.8.dp, Emerald.copy(0.5f), RoundedCornerShape(10.dp)).padding(9.dp)) {
                            Text("🛡 حظر المحتوى غير اللائق مفعّل دائماً لحماية العائلة.", color = Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // ───────── TAB 1: USERS & CHAT MODERATION ─────────
                    1 -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("📱 الأجهزة النشطة (24 ساعة)", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Text(
                                "🧹 تنظيف القديم",
                                color = SkyBlue,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable {
                                    dlgScope.launch {
                                        val del = FirebaseCloudBridge.pruneStaleDevices()
                                        Toast.makeText(ctx, "تم حذف $del جهاز قديم/مكرر", Toast.LENGTH_SHORT).show()
                                        reloadStats()
                                    }
                                }.padding(4.dp)
                            )
                        }
                        val curBannedSet = bannedIn.split(",", ";", "\n").map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
                        val curMutedSet = mutedIn.split(",", ";", "\n").map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
                        val curModSet = modIn.split(",", ";", "\n").map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
                        if (fbStats.recentDevices.isEmpty()) {
                            Text("لا توجد أجهزة مسجّلة في آخر 24 ساعة.", color = TextAsh, fontSize = 11.sp)
                        }
                        fbStats.recentDevices.take(12).forEach { dev ->
                            val isSelfOwner = dev.deviceId.equals(myOwnDeviceId, ignoreCase = true) || dev.nick.contains("المالك")
                            val isOnlineNow = (System.currentTimeMillis() - dev.lastSeenMs) in 0..FirebaseCloudBridge.ONLINE_WINDOW_MS
                            val devKey = dev.deviceId.lowercase()
                            val devBanned = curBannedSet.contains(devKey) || curBannedSet.contains(dev.nick.lowercase())
                            val devMuted = curMutedSet.contains(devKey) || curMutedSet.contains(dev.nick.lowercase())
                            val devMod = curModSet.contains(devKey) || curModSet.contains(dev.nick.lowercase())
                            val minsAgo = ((System.currentTimeMillis() - dev.lastSeenMs) / 60_000L).coerceAtLeast(0L)
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardVelvet).border(0.6.dp, if (isSelfOwner) Gold.copy(0.6f) else Color.White.copy(0.1f), RoundedCornerShape(12.dp)).padding(9.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${if (isOnlineNow) "🟢" else "⚪"} ${dev.nick} ${if (isSelfOwner) "👑" else if (devMod) "🛡️" else ""} · ${dev.model}", color = if (isSelfOwner) Gold else TextMain, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text("v${dev.appVersion} · منذ ${minsAgo}د · ${dev.deviceId.take(10)}", color = TextAsh, fontSize = 9.sp)
                                    }
                                    if (isSelfOwner) {
                                        Text("محمي 👑", color = Gold, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                if (!isSelfOwner) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (devBanned) Emerald.copy(0.2f) else Crimson.copy(0.18f)).clickable {
                                                val s = curBannedSet.toMutableSet()
                                                if (devBanned) { s.remove(devKey); s.remove(dev.nick.lowercase()) } else s.add(devKey)
                                                bannedIn = s.joinToString(",")
                                            }.padding(vertical = 5.dp), contentAlignment = Alignment.Center
                                        ) { Text(if (devBanned) "فك حظر" else "حظر", color = if (devBanned) Emerald else Crimson, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold) }
                                        Box(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (devMuted) Emerald.copy(0.2f) else Gold.copy(0.18f)).clickable {
                                                val s = curMutedSet.toMutableSet()
                                                if (devMuted) { s.remove(devKey); s.remove(dev.nick.lowercase()) } else s.add(devKey)
                                                mutedIn = s.joinToString(",")
                                            }.padding(vertical = 5.dp), contentAlignment = Alignment.Center
                                        ) { Text(if (devMuted) "فك كتم" else "كتم دردشة", color = if (devMuted) Emerald else Gold, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold) }
                                        Box(
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (devMod) SkyBlue.copy(0.32f) else BgObsidian).clickable {
                                                val s = curModSet.toMutableSet()
                                                if (devMod) { s.remove(devKey); s.remove(dev.nick.lowercase()) } else s.add(devKey)
                                                modIn = s.joinToString(",")
                                            }.padding(vertical = 5.dp), contentAlignment = Alignment.Center
                                        ) { Text(if (devMod) "إزالة مشرف" else "ترقية مشرف", color = SkyBlue, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold) }
                                    }
                                }
                            }
                        }

                        // Chat control card
                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardVelvet).padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("💬 إدارة الدردشة والوضع البطيء", color = SkyBlue, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("تفعيل دردشة المجتمع", color = TextMain, fontSize = 11.sp)
                                Switch(checked = chatOnIn, onCheckedChange = { chatOnIn = it })
                            }
                            OutlinedTextField(value = pinnedChatIn, onValueChange = { pinnedChatIn = it }, label = { Text("📌 رسالة مثبّتة أعلى الدردشة") }, singleLine = false, maxLines = 2, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            Text("⏳ الوضع البطيء بين الرسائل:", color = TextAsh, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(0 to "بدون", 5 to "5ث", 10 to "10ث", 30 to "30ث").forEach { (sec, lbl) ->
                                    val sel = slowModeIn == sec
                                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (sel) SkyBlue else BgObsidian).clickable { slowModeIn = sec }.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                        Text(lbl, color = if (sel) BgObsidian else TextAsh, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    dlgScope.launch {
                                        val del = FirebaseCloudBridge.clearAllChatMessages()
                                        Toast.makeText(ctx, "تم مسح $del رسالة من الدردشة", Toast.LENGTH_SHORT).show()
                                        reloadStats()
                                    }
                                },
                                border = BorderStroke(1.dp, Crimson.copy(0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("🗑 مسح جميع رسائل الدردشة", color = Crimson, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                        }

                        if (fbStats.reports.isNotEmpty()) {
                            Text("🚩 بلاغات القنوات المعطّلة:", color = Crimson, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            fbStats.reports.take(8).forEach { rep ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Crimson.copy(0.12f)).padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rep.channelName, color = TextMain, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text("من: ${rep.reporter}", color = TextAsh, fontSize = 9.sp)
                                    }
                                    Text(
                                        "🗑",
                                        fontSize = 13.sp,
                                        modifier = Modifier.clickable {
                                            dlgScope.launch {
                                                FirebaseCloudBridge.deleteChannelReport(rep.id)
                                                reloadStats()
                                            }
                                        }.padding(4.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(value = bannedIn, onValueChange = { bannedIn = it }, label = { Text("المحظورون (مفصولة بفاصلة)") }, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Crimson, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                    }

                    // ───────── TAB 2: UPDATES & GITHUB RELEASES ─────────
                    2 -> {
                        val onLatestCount = fbStats.recentDevices.count { it.appVersion.contains("10.7") }
                        val onOldCount = (fbStats.recentDevices.size - onLatestCount).coerceAtLeast(0)
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF0A1220)).border(0.9.dp, Color(0xFF00E5FF).copy(0.45f), RoundedCornerShape(14.dp)).padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            // Persistent GitHub Account Session Card (v10.7)
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(BgObsidian.copy(0.85f)).border(0.8.dp, if (ghConnected) Emerald.copy(0.6f) else Gold.copy(0.45f), RoundedCornerShape(10.dp)).padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (ghConnected) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("🟢 متصل بحساب GitHub: @$ghUserSaved", color = Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(
                                            "🚪 خروج",
                                            color = Crimson,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.clickable {
                                                HakTvStore.logoutOwnerGithub(ctx)
                                                ghConnected = false
                                                ghTokenIn = ""
                                                ghUserSaved = ""
                                                Toast.makeText(ctx, "تم تسجيل الخروج من GitHub", Toast.LENGTH_SHORT).show()
                                            }.padding(4.dp)
                                        )
                                    }
                                    Text("يُحفظ دخولك مشفّراً على هاتفك فقط حتى تضغط خروج.", color = TextAsh, fontSize = 9.sp)
                                } else {
                                    Text("🔐 تسجيل الدخول الدائم إلى GitHub (مرة واحدة)", color = Gold, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("اضغط الزر بالأسفل لفتح GitHub مباشرة مع الصلاحيات المطلوبة، ثم انسخ التوكن والصقه هنا.", color = TextAsh, fontSize = 9.sp)
                                    OutlinedButton(
                                        onClick = {
                                            openExternalUrl(ctx, "https://github.com/settings/tokens/new?description=ABDELHAK-TV-Owner&scopes=repo,workflow")
                                        },
                                        border = BorderStroke(1.dp, SkyBlue),
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("🌐 فتح GitHub للحصول على مفتاح الربط", color = SkyBlue, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold) }
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        OutlinedTextField(
                                            value = ghTokenIn,
                                            onValueChange = { ghTokenIn = it.trim() },
                                            label = { Text("الصق GitHub Token هنا", fontSize = 9.5.sp) },
                                            singleLine = true,
                                            visualTransformation = PasswordVisualTransformation(),
                                            modifier = Modifier.weight(1f),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Emerald, unfocusedBorderColor = Color.White.copy(0.22f), focusedTextColor = TextMain, unfocusedTextColor = TextMain)
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                val clip = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty().trim()
                                                if (clip.isNotBlank()) ghTokenIn = clip
                                                else Toast.makeText(ctx, "الحافظة فارغة", Toast.LENGTH_SHORT).show()
                                            },
                                            border = BorderStroke(1.dp, Gold.copy(0.75f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) { Text("📋 لصق", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                    }
                                    Button(
                                        enabled = !ghAuthLoading && ghTokenIn.isNotBlank(),
                                        onClick = {
                                            ghAuthLoading = true
                                            dlgScope.launch {
                                                val res = CloudAutoSyncManager.verifyGitHubToken(ghTokenIn)
                                                ghAuthLoading = false
                                                res.onSuccess { login ->
                                                    HakTvStore.setOwnerGithubToken(ctx, ghTokenIn)
                                                    HakTvStore.setOwnerGithubRepo(ctx, ghRepoIn)
                                                    HakTvStore.setOwnerGithubUser(ctx, login)
                                                    HakTvStore.setOwnerGithubConnected(ctx, true)
                                                    ghUserSaved = login
                                                    ghConnected = true
                                                    if (iptvRepoIn.isBlank()) {
                                                        iptvRepoIn = "$login/haktv-live-list"
                                                        HakTvStore.setOwnerIptvRepo(ctx, iptvRepoIn)
                                                    }
                                                    Toast.makeText(ctx, "✅ تم تسجيل الدخول وحفظ الحساب: @$login", Toast.LENGTH_SHORT).show()
                                                }.onFailure { err ->
                                                    Toast.makeText(ctx, err.message ?: "فشل التحقق من الحساب", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Emerald,
                                            disabledContainerColor = Emerald.copy(0.28f),
                                            contentColor = BgObsidian,
                                            disabledContentColor = TextMain.copy(0.75f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text(if (ghAuthLoading) "جارٍ التحقق..." else "🔐 حفظ وتسجيل الدخول الدائم", fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold) }
                                }
                            }
                            OutlinedTextField(value = aiHintIn, onValueChange = { aiHintIn = it }, label = { Text("ملخص التحديث بسطر واحد للذكاء الاصطناعي", fontSize = 9.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF00E5FF), unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    enabled = !aiNotesBusy,
                                    onClick = {
                                        aiNotesBusy = true
                                        dlgScope.launch {
                                            val (notes, ann) = CloudAutoSyncManager.generateReleaseNotes(geminiKey, latestVerNameIn, aiHintIn)
                                            releaseNotesIn = notes
                                            if (annIn.isBlank()) annIn = ann
                                            aiNotesBusy = false
                                            Toast.makeText(ctx, "✨ تم توليد ملاحظات التحديث بالذكاء الاصطناعي!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SkyBlue),
                                    modifier = Modifier.weight(1f)
                                ) { Text(if (aiNotesBusy) "جارٍ..." else "✨ توليد ملاحظات AI", color = BgObsidian, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold) }
                                OutlinedButton(
                                    onClick = { showPreviewUpd = true },
                                    border = BorderStroke(1.dp, Gold.copy(0.7f)),
                                    modifier = Modifier.weight(0.7f)
                                ) { Text("👁 معاينة", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            }

                            Text("🚀 مركز نشر التحديث التلقائي (v10.7)", color = Color(0xFF00E5FF), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Text("الأجهزة على v10.7: $onLatestCount  ·  على نسخ أقدم: $onOldCount", color = Emerald, fontSize = 10.sp)

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(value = latestVerCodeIn, onValueChange = { latestVerCodeIn = it.filter { ch -> ch.isDigit() } }, label = { Text("رقم البناء") }, singleLine = true, modifier = Modifier.weight(0.4f), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF00E5FF), unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                                OutlinedTextField(value = latestVerNameIn, onValueChange = { latestVerNameIn = it }, label = { Text("اسم النسخة") }, singleLine = true, modifier = Modifier.weight(0.6f), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF00E5FF), unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            }
                            OutlinedTextField(value = releaseNotesIn, onValueChange = { releaseNotesIn = it }, label = { Text("ما الجديد في هذا التحديث؟") }, maxLines = 3, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF00E5FF), unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            OutlinedTextField(value = updateUrlIn, onValueChange = { updateUrlIn = it }, label = { Text("رابط APK المباشر") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Emerald, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            OutlinedTextField(value = minVerIn, onValueChange = { minVerIn = it.filter { ch -> ch.isDigit() } }, label = { Text("أقل رقم بناء مسموح") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Emerald, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("تفعيل إشعار التحديث", color = TextMain, fontSize = 11.sp)
                                Switch(checked = updEnabledIn, onCheckedChange = { updEnabledIn = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("تحديث إجباري (بدون لاحقاً)", color = TextMain, fontSize = 11.sp)
                                Switch(checked = updMandatoryIn, onCheckedChange = { updMandatoryIn = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("إعلان تلقائي في الدردشة", color = TextMain, fontSize = 11.sp)
                                Switch(checked = announceUpdateInChat, onCheckedChange = { announceUpdateInChat = it })
                            }

                            OutlinedTextField(value = ghRepoIn, onValueChange = { ghRepoIn = it }, label = { Text("GitHub Repo (owner/repo)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SkyBlue, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            OutlinedTextField(value = ghTokenIn, onValueChange = { ghTokenIn = it }, label = { Text("GitHub Token (يُحفظ في هاتفك فقط)") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SkyBlue, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { apkPicker.launch("application/vnd.android.package-archive") },
                                    border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                                    modifier = Modifier.weight(1f)
                                ) { Text("📁 اختر APK", color = Color(0xFF00E5FF), fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }

                                Button(
                                    enabled = !ghUploading && pickedApkUri != null,
                                    onClick = {
                                        val uri = pickedApkUri ?: return@Button
                                        HakTvStore.setOwnerGithubRepo(ctx, ghRepoIn)
                                        HakTvStore.setOwnerGithubToken(ctx, ghTokenIn)
                                        ghUploading = true
                                        dlgScope.launch {
                                            val res = InAppUpdater.uploadApkToGitHubRelease(
                                                ctx = ctx,
                                                apkUri = uri,
                                                ownerRepo = ghRepoIn,
                                                githubToken = ghTokenIn,
                                                tagName = "v${latestVerNameIn.trim().removePrefix("v")}",
                                                releaseNotes = releaseNotesIn.trim()
                                            ) { st -> ghUploadStatus = st }
                                            ghUploading = false
                                            ghUploadStatus = res.message
                                            if (res.ok && res.downloadUrl.isNotBlank()) {
                                                updateUrlIn = res.downloadUrl
                                                updEnabledIn = true
                                                onPushCloudConfig(
                                                    buildConfig(
                                                        overrideUpdateUrl = res.downloadUrl,
                                                        overrideUpdateEnabled = true,
                                                        overrideMinVer = if (updMandatoryIn) (latestVerCodeIn.toIntOrNull() ?: 0) else (minVerIn.toIntOrNull() ?: 0)
                                                    )
                                                )
                                                if (announceUpdateInChat) {
                                                    val timeNow = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date())
                                                    FirebaseCloudBridge.sendChatMessage(
                                                        sender = "إدارة ABDELHAK TV",
                                                        text = "🚀 يتوفر الآن تحديث جديد v${latestVerNameIn.trim()}! ${releaseNotesIn.trim().ifBlank { "افتح التطبيق للتحميل التلقائي المباشر." }}",
                                                        timeLabel = timeNow,
                                                        senderDeviceId = "owner_official",
                                                        isOwner = true
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                    modifier = Modifier.weight(1.2f)
                                ) { Text(if (ghUploading) "جارٍ الرفع..." else "🚀 رفع ونشر", color = BgObsidian, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold) }
                            }

                            if (ghUploadStatus.isNotBlank()) {
                                Text(ghUploadStatus, color = if (ghUploadStatus.contains("✅")) Emerald else Gold, fontSize = 10.sp)
                            }

                            OutlinedButton(
                                onClick = {
                                    updEnabledIn = false
                                    onPushCloudConfig(buildConfig(overrideUpdateEnabled = false, overrideMandatory = false, overrideMinVer = 0))
                                    ghUploadStatus = "⛔ تم إيقاف/سحب التحديث عن الجميع"
                                },
                                border = BorderStroke(1.dp, Crimson.copy(0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("⛔ إيقاف / سحب التحديث", color = Crimson, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                            if (updateHistory.isNotEmpty()) {
                                Text("🕘 سجل آخر التحديثات المنشورة:", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                updateHistory.forEach { entry ->
                                    Text("• $entry", color = TextAsh, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    // ───────── TAB 3: ANNOUNCEMENTS & MATCHES ─────────
                    3 -> {
                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardVelvet).padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("📢 الشريط المتحرك العلوي", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                Switch(checked = annEnabledIn, onCheckedChange = { annEnabledIn = it })
                            }
                            // Live preview
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BgObsidian)
                                    .border(0.8.dp, tickerAccent.copy(0.65f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    if (annEnabledIn) "معاينة: ★ ${annIn.ifBlank { "أهلاً بكم في منصة ABDELHAK TV المباشرة" }} ★" else "الشريط المتحرك مخفي حالياً",
                                    color = if (annEnabledIn) tickerAccent else TextAsh,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            // Color picker
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("gold" to "ذهبي", "crimson" to "أحمر", "emerald" to "أخضر", "cyan" to "سماوي").forEach { (k, lbl) ->
                                    val c = when (k) { "crimson" -> Crimson; "emerald" -> Emerald; "cyan" -> Color(0xFF00E5FF); else -> Gold }
                                    val sel = annColorIn == k
                                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (sel) c else BgObsidian).border(0.7.dp, c, RoundedCornerShape(8.dp)).clickable { annColorIn = k }.padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
                                        Text(lbl, color = if (sel) BgObsidian else c, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                            OutlinedTextField(value = annIn, onValueChange = { annIn = it }, label = { Text("نص الشريط المتحرك") }, maxLines = 2, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = tickerAccent, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            // Quick templates
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    "🕌 جمعة" to "جمعة مباركة على جميع متابعي ABDELHAK TV · لا تنسَ سورة الكهف",
                                    "⚽ مباراة" to "قمة الليلة مباشر الآن على ABDELHAK TV بجودة عالية وثبات ممتاز!",
                                    "🚀 تحديث" to "تحديث جديد متوفر الآن بمزايا رائعة · يُرجى التحديث للحصول على أفضل أداء"
                                ).forEach { (lbl, tmpl) ->
                                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(BgObsidian).clickable { annIn = tmpl }.padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
                                        Text(lbl, color = SkyBlue, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { annIn = AbdelhakAiEngine.polishAnnouncement(annIn) }, border = BorderStroke(1.dp, SkyBlue.copy(0.7f)), modifier = Modifier.weight(1f)) {
                                    Text("🤖 صياغة ذكية", color = SkyBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(onClick = { onSaveAnnouncement(annIn) }, colors = ButtonDefaults.buttonColors(containerColor = Emerald), modifier = Modifier.weight(1f)) {
                                    Text("نشر النص", color = BgObsidian, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardVelvet).padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("🎯 نافذة منبثقة وشريط المباراة المباشرة", color = Crimson, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                            OutlinedTextField(value = popupIn, onValueChange = { popupIn = it }, label = { Text("نافذة منبثقة عاجلة (Popup)") }, maxLines = 2, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            OutlinedTextField(value = featBannerIn, onValueChange = { featBannerIn = it }, label = { Text("شريط «يُبث الآن / مباراة اليوم»") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Crimson, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            OutlinedTextField(value = featChannelIn, onValueChange = { featChannelIn = it }, label = { Text("اسم القناة المرتبطة بالشريط") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Crimson, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                        }

                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardVelvet).padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("⚽ إدارة جدول المباريات", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            OutlinedTextField(value = mHome, onValueChange = { mHome = it }, label = { Text("الفريق الأول") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            OutlinedTextField(value = mAway, onValueChange = { mAway = it }, label = { Text("الفريق الثاني") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(value = mTime, onValueChange = { mTime = it }, label = { Text("الساعة") }, singleLine = true, modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                                OutlinedTextField(value = mCh, onValueChange = { mCh = it }, label = { Text("القناة") }, singleLine = true, modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            }
                            Button(
                                enabled = mHome.isNotBlank() && mAway.isNotBlank(),
                                onClick = {
                                    onAddMatch(MatchFixture("mx_${System.currentTimeMillis() % 100000}", mHome.trim(), mAway.trim(), mLeague, mTime.trim().ifBlank { "20:00" }, mCh.trim()))
                                    mHome = ""; mAway = ""; mCh = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Gold), modifier = Modifier.fillMaxWidth()
                            ) { Text("إضافة مباراة", color = BgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp) }
                            matches.forEach { m ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${m.homeTeam} × ${m.awayTeam} (${m.timeLabel})", color = TextMain, fontSize = 10.5.sp, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteMatch(m.id) }) { Icon(Icons.Rounded.Delete, "حذف", tint = Crimson, modifier = Modifier.size(17.dp)) }
                                }
                            }
                        }
                    }

                    // ───────── TAB 4: SYSTEM, FLAGS & SECURITY ─────────
                    4 -> {
                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardVelvet).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("🎛 التحكم عن بُعد في أقسام التطبيق", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("🎬 مكتبة الأفلام والمسلسلات (VOD)", color = TextMain, fontSize = 11.sp); Switch(checked = vodOnIn, onCheckedChange = { vodOnIn = it }) }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("🎮 قسم الألعاب", color = TextMain, fontSize = 11.sp); Switch(checked = gamesOnIn, onCheckedChange = { gamesOnIn = it }) }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("🤖 المساعد الذكي (Gemini AI)", color = TextMain, fontSize = 11.sp); Switch(checked = aiOnIn, onCheckedChange = { aiOnIn = it }) }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("⚽ جدول المباريات", color = TextMain, fontSize = 11.sp); Switch(checked = matchesOnIn, onCheckedChange = { matchesOnIn = it }) }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("🕌 الأذان العالمي للجميع", color = TextMain, fontSize = 11.sp); Switch(checked = adhanGlobalIn, onCheckedChange = { adhanGlobalIn = it }) }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("📉 وضع تخفيف الضغط (ضغط عالٍ)", color = TextMain, fontSize = 11.sp); Switch(checked = highTrafficIn, onCheckedChange = { highTrafficIn = it }) }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("🛠 وضع الصيانة عن بُعد", color = TextMain, fontSize = 11.sp); Switch(checked = maintOnIn, onCheckedChange = { maintOnIn = it }) }
                            if (maintOnIn) {
                                OutlinedTextField(value = maintMsgIn, onValueChange = { maintMsgIn = it }, label = { Text("رسالة الصيانة") }, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Crimson, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            }
                            OutlinedTextField(value = blockedChIn, onValueChange = { blockedChIn = it }, label = { Text("قنوات مخفية عالمياً (مفصولة بفاصلة)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Crimson, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            OutlinedTextField(value = splashTaglineIn, onValueChange = { splashTaglineIn = it }, label = { Text("عبارة شاشة البداية (اتركه فارغاً للتلقائي)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            OutlinedTextField(value = supportUrlIn, onValueChange = { supportUrlIn = it }, label = { Text("رابط الدعم الرسمي / تيليجرام") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TelegramBlue, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                        }

                        // Global Cloud Multi-M3U & Auto-IPTV Bridge (reaches ALL viewers via Firebase!)
                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF0A1420)).border(0.9.dp, Emerald.copy(0.55f), RoundedCornerShape(14.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("☁️ نشر القنوات الجديدة لكل المستخدمين (Multi-M3U + JSON)", color = Emerald, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                            Text("أي رابط تضيفه هنا وتنشره عبر Firebase يصل تلقائياً إلى هواتف جميع المشاهدين ويجدّده الذكاء الاصطناعي باستمرار.", color = TextAsh, fontSize = 9.5.sp)
                            OutlinedTextField(value = remoteM3uIn, onValueChange = { remoteM3uIn = it }, label = { Text("روابط M3U / M3U8 (رابط في كل سطر)") }, maxLines = 3, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Emerald, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            OutlinedTextField(value = cloudJsonIn, onValueChange = { cloudJsonIn = it }, label = { Text("رابط channels.json السحابي للجميع") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SkyBlue, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        val clip = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty().trim()
                                        if (clip.contains(".json")) cloudJsonIn = clip
                                        else if (clip.startsWith("http")) remoteM3uIn = if (remoteM3uIn.isBlank()) clip else "$remoteM3uIn\n$clip"
                                        else Toast.makeText(ctx, "الحافظة لا تحتوي على رابط صالح", Toast.LENGTH_SHORT).show()
                                    },
                                    border = BorderStroke(1.dp, SkyBlue.copy(0.7f)),
                                    modifier = Modifier.weight(0.45f)
                                ) { Text("📋 لصق", color = SkyBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                Button(
                                    onClick = {
                                        val stamp = System.currentTimeMillis()
                                        forceSyncStampIn = stamp
                                        onPushCloudConfig(buildConfig(overrideForceSync = stamp))
                                        Toast.makeText(ctx, "🚀 تم نشر القنوات الجديدة لكل المستخدمين عبر Firebase!", Toast.LENGTH_LONG).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                                    modifier = Modifier.weight(0.55f)
                                ) { Text("🚀 نشر للجميع الآن", color = BgObsidian, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold) }
                            }
                            OutlinedTextField(value = iptvRepoIn, onValueChange = { iptvRepoIn = it; HakTvStore.setOwnerIptvRepo(ctx, it) }, label = { Text("مستودع Auto IPTV (owner/repo)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            val ist = iptvStatus
                            if (ist != null) {
                                Text(
                                    if (ist.ok) "🟢 القنوات الشغّالة في GitHub: ${ist.onlineCount}/${ist.totalChecked} (${ist.updatedAt})" else "🟡 ${ist.error}",
                                    color = if (ist.ok) Emerald else Gold,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    enabled = !iptvBusy && iptvRepoIn.contains("/"),
                                    onClick = {
                                        iptvBusy = true
                                        dlgScope.launch {
                                            iptvStatus = CloudAutoSyncManager.fetchIptvStatus(iptvRepoIn)
                                            iptvBusy = false
                                        }
                                    },
                                    border = BorderStroke(1.dp, Emerald.copy(0.6f)),
                                    modifier = Modifier.weight(1f)
                                ) { Text("📡 فحص الحالة", color = Emerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold) }
                                Button(
                                    enabled = !iptvBusy && ghConnected && iptvRepoIn.contains("/"),
                                    onClick = {
                                        iptvBusy = true
                                        dlgScope.launch {
                                            val (_, msg) = CloudAutoSyncManager.triggerIptvWorkflow(ghTokenIn, iptvRepoIn)
                                            iptvBusy = false
                                            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Gold),
                                    modifier = Modifier.weight(1f)
                                ) { Text("🔄 تشغيل الفحص", color = BgObsidian, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold) }
                            }
                            Button(
                                enabled = !iptvBusy,
                                onClick = {
                                    iptvBusy = true
                                    val repoClean = iptvRepoIn.trim().trim('/').ifBlank {
                                        if (ghUserSaved.isNotBlank()) "$ghUserSaved/haktv-live-list" else ""
                                    }
                                    val autoList = buildList {
                                        if (repoClean.contains("/")) {
                                            add("https://raw.githubusercontent.com/$repoClean/main/master.m3u")
                                        }
                                        add("https://iptv-org.github.io/iptv/countries/dz.m3u")
                                        add("https://iptv-org.github.io/iptv/languages/ara.m3u")
                                        add("https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8")
                                    }.distinct()
                                    remoteM3uIn = autoList.joinToString("\n")
                                    if (repoClean.contains("/")) {
                                        cloudJsonIn = "https://raw.githubusercontent.com/$repoClean/main/channels.json"
                                    }
                                    val stamp = System.currentTimeMillis()
                                    forceSyncStampIn = stamp
                                    onPushCloudConfig(buildConfig(overrideForceSync = stamp))
                                    onRunSmartNow()
                                    iptvBusy = false
                                    Toast.makeText(ctx, "🤖 تم جلب أفضل الروابط المجانية ونشرها تلقائياً لكل الهواتف!", Toast.LENGTH_LONG).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SkyBlue),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("🤖 جلب وتحديث تلقائي ذكي ونشر للجميع", color = BgObsidian, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold) }
                            if (onlineChannelsCount < 100 && totalChannels > 0) {
                                Text("⚠️ تنبيه للمالك: عدد القنوات الشغّالة منخفض ($onlineChannelsCount) — يُنصح بتشغيل الفحص الآن.", color = Crimson, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardVelvet).padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("🧠 التحديث الذكي ومفتاح AI", color = SkyBlue, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("تحديث تلقائي كل ${refreshMinutes}د", color = TextMain, fontSize = 11.sp); Switch(checked = autoRefresh, onCheckedChange = onToggleAutoRefresh) }
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(15, 30, 45, 60).forEach { m ->
                                    val sel = refreshMinutes == m
                                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (sel) SkyBlue else BgObsidian).clickable { onSetRefreshMinutes(m) }.padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
                                        Text("${m}د", color = if (sel) BgObsidian else TextAsh, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                    }
                                }
                            }
                            if (aiNote.isNotBlank()) Text(aiNote, color = SkyBlue, fontSize = 10.sp)
                            OutlinedTextField(value = aiKeyIn, onValueChange = { aiKeyIn = it }, label = { Text("مفتاح Gemini AI (اختياري)") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SkyBlue, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(onClick = { onSaveGeminiKey(aiKeyIn) }, colors = ButtonDefaults.buttonColors(containerColor = SkyBlue), modifier = Modifier.weight(1f)) { Text("حفظ المفتاح", color = BgObsidian, fontWeight = FontWeight.Bold, fontSize = 10.5.sp) }
                                Button(enabled = !busy, onClick = onRunSmartNow, colors = ButtonDefaults.buttonColors(containerColor = Emerald), modifier = Modifier.weight(1f)) { Text("تحديث القنوات", color = BgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp) }
                            }
                            OutlinedTextField(value = remIn, onValueChange = { remIn = it }, label = { Text("رابط JSON البعيد (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            Button(onClick = { onSaveRemoteAndSync(remIn) }, colors = ButtonDefaults.buttonColors(containerColor = Gold), modifier = Modifier.fillMaxWidth()) { Text("حفظ ومزامنة JSON", color = BgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp) }
                        }

                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardVelvet).padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("🔐 الأمان (كود الدخول وكلمة سر المالك)", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            OutlinedTextField(value = entryIn, onValueChange = { entryIn = it.filter { ch -> ch.isDigit() }.take(8) }, label = { Text("كود الدخول الجديد (4–8 أرقام)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            Button(enabled = entryIn.length in 4..8, onClick = { onChangeEntryCode(entryIn) }, colors = ButtonDefaults.buttonColors(containerColor = Gold), modifier = Modifier.fillMaxWidth()) { Text("حفظ كود الدخول", color = BgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp) }
                            OutlinedTextField(value = pinIn, onValueChange = { pinIn = it }, label = { Text("كلمة سر المالك الجديدة") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Crimson, unfocusedBorderColor = Color.White.copy(0.15f), focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                            Button(enabled = pinIn.trim().length >= 4, onClick = { onChangePin(pinIn) }, colors = ButtonDefaults.buttonColors(containerColor = Crimson), modifier = Modifier.fillMaxWidth()) { Text("حفظ كلمة سر المالك", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                        }

                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardVelvet).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("🎨 الثيم والأذان والصيانة المحلية", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf("gold" to "ذهبي", "emerald" to "أخضر", "blue" to "أزرق", "amoled" to "AMOLED").forEach { (k, label) ->
                                    val sel = appTheme == k
                                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (sel) Gold else BgObsidian).clickable { onSetTheme(k) }.padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
                                        Text(label, color = if (sel) BgObsidian else TextAsh, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("🧸 وضع الأطفال الآمن", color = TextMain, fontSize = 11.sp); Switch(checked = kidsMode, onCheckedChange = onToggleKidsMode) }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("📶 توفير البيانات (4G/3G)", color = TextMain, fontSize = 11.sp); Switch(checked = dataSaver, onCheckedChange = onToggleDataSaver) }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("🔄 ملء الشاشة التلقائي بالعرض", color = TextMain, fontSize = 11.sp); Switch(checked = autoLandscape, onCheckedChange = onToggleAutoLandscape) }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("🕌 الأذان التلقائي ولافتة الصلاة", color = TextMain, fontSize = 11.sp); Switch(checked = adhanEnabled, onCheckedChange = onToggleAdhan) }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("🌙 وضع الفجر الهادئ", color = TextMain, fontSize = 11.sp); Switch(checked = fajrQuiet, onCheckedChange = onToggleFajrQuiet) }
                            OutlinedButton(onClick = onSmartClean, border = BorderStroke(1.dp, Emerald.copy(0.6f)), modifier = Modifier.fillMaxWidth()) { Text("🧹 إصلاح سريع وتنظيف الكاش", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                            Button(onClick = onOpenBackup, colors = ButtonDefaults.buttonColors(containerColor = SkyBlue), modifier = Modifier.fillMaxWidth()) { Text("💾 نسخة احتياطية JSON", color = BgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp) }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = onRemoveOffline, border = BorderStroke(1.dp, Gold.copy(0.55f)), modifier = Modifier.weight(1f)) { Text("حذف المتوقفة", color = Gold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                                OutlinedButton(onClick = onClearAll, border = BorderStroke(1.dp, Crimson.copy(0.55f)), modifier = Modifier.weight(1f)) { Text("مسح الكل", color = Crimson, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }

            if (showPreviewUpd) {
                AppUpdateDialog(
                    cfg = buildConfig(overrideUpdateEnabled = true),
                    currentVersionCode = 1,
                    onDismiss = { showPreviewUpd = false }
                )
            }
            // Sticky Publish Footer
            Box(modifier = Modifier.fillMaxWidth().background(CardVelvet).padding(horizontal = 12.dp, vertical = 9.dp)) {
                Button(
                    onClick = { onPushCloudConfig(buildConfig()) },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) { Text("🚀 نشر كل الإعدادات فوراً لكل الهواتف", color = BgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier = modifier.clip(RoundedCornerShape(12.dp)).background(CardVelvet).border(0.6.dp, color.copy(0.35f), RoundedCornerShape(12.dp)).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
        Text(label, color = TextAsh, fontSize = 10.sp)
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LuxuryOwnerMarqueeBanner(
    accentPrimary: Color,
    accentSecondary: Color,
    customText: String = "",
    colorKey: String = "gold",
    onClick: () -> Unit
) {
    val bannerAccent = when (colorKey.lowercase()) {
        "crimson", "red" -> Crimson
        "emerald", "green" -> Emerald
        "cyan", "blue" -> Color(0xFF00E5FF)
        else -> accentPrimary
    }
    val marqueeText = if (customText.isNotBlank()) {
        "★ $customText  •  ABDELHAK TV  •  للتواصل الرسمي: @kasim335 ★"
    } else {
        "★ أهلاً بكم في منصة ABDELHAK TV المباشرة  •  تجربة بث سريعة ومستقرّة وعالية الجودة من تصميم السيد عبد الحق بلهاشمي  •  تحديث ذكي مستمر كل 15 دقيقة لأفضل القنوات والباقات العربية والرياضية  •  روبوت ذكاء اصطناعي وألعاب ويوم الجمعة وسورة الكهف  •  نتمنى لكم مشاهدة ممتعة  •  للتواصل الرسمي: @kasim335 ★"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Color(0xFF1A0F20), BgObsidian, Color(0xFF1E0912))))
            .border(0.6.dp, bannerAccent.copy(0.55f))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(accentPrimary, accentSecondary)))
                .padding(1.5.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.owner_banner_avatar),
                contentDescription = "عبد الحق بلهاشمي",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        }
        Text(
            text = marqueeText,
            color = bannerAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .basicMarquee(iterations = Int.MAX_VALUE, velocity = 42.dp)
        )
    }
}


@Composable
private fun SplashIntroOverlay(
    soundEnabled: Boolean,
    accentPrimary: Color,
    customTagline: String = "",
    onFinish: () -> Unit
) {
    val dynamicGreeting = remember(customTagline) {
        if (customTagline.isNotBlank()) {
            customTagline
        } else {
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Algiers"))
            val day = cal.get(java.util.Calendar.DAY_OF_WEEK)
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            when {
                day == java.util.Calendar.FRIDAY -> "🕌 جمعة مباركة · لا تنسَ قراءة سورة الكهف"
                hour in 5..11 -> "☀️ صباح الخير · بث مباشر سريع ومستقر"
                hour in 12..17 -> "🌤️ مشاهدة ممتعة · أقوى القنوات العربية والرياضية"
                else -> "🌙 مساء الخير · سهرة ممتعة على ABDELHAK TV"
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(2_400L)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .clickable { onFinish() },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color(0x99060509), Color(0x44060509), Color(0xCC060509))
                )
            )
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(accentPrimary, Color(0xFFFFE58F), accentPrimary)))
                    .padding(3.5.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.owner_avatar),
                    contentDescription = "عبد الحق بلهاشمي",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            Text(
                "ABDELHAK TV",
                color = accentPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 29.sp,
                letterSpacing = 2.sp
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(accentPrimary.copy(0.18f))
                    .border(0.8.dp, accentPrimary.copy(0.65f), RoundedCornerShape(99.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    "الإصدار الملكي v10.7.2 ULTRA",
                    color = accentPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                dynamicGreeting,
                color = TextMain,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                "تصميم عبد الحق بلهاشمي · @kasim335",
                color = TextAsh,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            LinearProgressIndicator(
                color = accentPrimary,
                trackColor = Color.White.copy(0.14f),
                modifier = Modifier.width(160.dp).padding(top = 6.dp).clip(RoundedCornerShape(99.dp))
            )
            TextButton(onClick = onFinish) {
                Text("تخطّي ⏭", color = accentPrimary.copy(0.9f), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }
        }
    }
}
