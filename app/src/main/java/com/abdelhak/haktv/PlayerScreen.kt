package com.abdelhak.haktv

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.TrafficStats
import android.view.WindowManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun detectStreamBadge(url: String): String {
    val l = url.lowercase()
    return when {
        ".m3u8" in l || "hls" in l -> "HLS"
        ".mpd" in l || "dash" in l -> "DASH"
        l.startsWith("rtsp://") -> "RTSP"
        ".ism" in l -> "SS"
        ".ts" in l -> "TS"
        ".mp4" in l -> "MP4"
        ".mkv" in l -> "MKV"
        else -> "LIVE"
    }
}

private data class QualityChoice(
    val id: String,
    val label: String,
    val maxHeight: Int = 0, // 0 = auto
    val maxBitrate: Int = 0,
    val overrideGroup: androidx.media3.common.TrackGroup? = null,
    val overrideTrackIndex: Int = -1
)

private val UNIVERSAL_QUALITY_PRESETS = listOf(
    QualityChoice("auto", "تلقائي (Auto)", maxHeight = 0, maxBitrate = 0),
    QualityChoice("2160", "4K (2160p)", maxHeight = 2160, maxBitrate = 16_000_000),
    QualityChoice("1080", "1080p FHD", maxHeight = 1080, maxBitrate = 6_000_000),
    QualityChoice("720", "720p HD", maxHeight = 720, maxBitrate = 3_000_000),
    QualityChoice("480", "480p SD", maxHeight = 480, maxBitrate = 1_400_000),
    QualityChoice("360", "360p", maxHeight = 360, maxBitrate = 800_000),
    QualityChoice("240", "240p", maxHeight = 240, maxBitrate = 450_000),
    QualityChoice("144", "144p توفير فائق", maxHeight = 144, maxBitrate = 250_000)
)

@Composable
fun LivePlayerOverlay(
    channel: TvChannel,
    allChannels: List<TvChannel>,
    isFavorite: Boolean,
    inPipMode: Boolean,
    onToggleFavorite: () -> Unit,
    dataSaver: Boolean = false,
    netLevel: Int = 2,
    startPositionMs: Long = 0L,
    onSavePosition: ((Long) -> Unit)? = null,
    onSwitchChannel: (TvChannel) -> Unit,
    onMarkDead: ((TvChannel) -> Unit)? = null,
    onClose: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val activity = ctx as? Activity
    val audioManager = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

    val bgObsidian = Color(0xFF060509)
    val cardVelvet = Color(0xFF110E18)
    val gold = Color(0xFFF5B942)
    val crimson = Color(0xFFFF2E5B)
    val emerald = Color(0xFF10D98D)
    val skyBlue = Color(0xFF38BDF8)
    val textMain = Color(0xFFF8F7FA)

    // Prioritize last working Winner Server URL first!
    val serverUrls = remember(channel) {
        val raw = (listOf(channel.url) + channel.backupUrls).distinct()
        val winner = HakTvStore.getWinnerServer(ctx, channel.id)
        if (winner.isNotBlank() && winner in raw) {
            listOf(winner) + raw.filterNot { it == winner }
        } else raw
    }

    var serverIdx by remember(channel.id) { mutableStateOf(0) }
    var uaIdx by remember(channel.id) { mutableStateOf(0) }
    var mimeIdx by remember(channel.id) { mutableStateOf(0) }
    var verifiedAlt by remember(channel.id) { mutableStateOf<TvChannel?>(null) }
    var checkingAlt by remember(channel.id) { mutableStateOf(false) }
    val activeUrl = serverUrls.getOrElse(serverIdx) { channel.url }
    val formatBadge = remember(activeUrl) { detectStreamBadge(activeUrl) }

    var isBuffering by remember { mutableStateOf(true) }
    var hasRenderedFrame by remember(channel.id, activeUrl) { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }
    var qualityLabel by remember(channel.id) { mutableStateOf("") }
    var selectedQualityId by remember(channel.id) {
        val savedQ = HakTvStore.getWinnerQuality(ctx, channel.id)
        mutableStateOf(
            when {
                savedQ.isNotBlank() -> savedQ
                dataSaver -> "480"
                netLevel == 0 -> "360"
                netLevel == 1 -> "720"
                else -> "auto"
            }
        )
    }
    var bufferSeconds by remember(channel.id) { mutableStateOf(0) }
    var speedLabel by remember(channel.id) { mutableStateOf("") }
    var playbackSpeedIdx by remember(channel.id) { mutableStateOf(1) }
    val playbackSpeeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    var showQualityBar by remember { mutableStateOf(false) }
    var dynamicTracks by remember(channel.id) { mutableStateOf<List<QualityChoice>>(emptyList()) }

    var isFullscreen by remember { mutableStateOf(HakTvStore.isAutoLandscape(ctx) && !inPipMode) }
    var isLocked by remember { mutableStateOf(false) }
    var showFsControls by remember { mutableStateOf(true) }
    var fsHudTick by remember { mutableStateOf(0) }
    val lowBattery = remember(channel.id) { AbdelhakAiEngine.isBatteryLow(ctx) }
    val isSportsChannel = remember(channel.id) { channel.group == "رياضة" }

    LaunchedEffect(isFullscreen, fsHudTick, showQualityBar) {
        if (isFullscreen && !showQualityBar) {
            showFsControls = true
            delay(if (isSportsChannel) 2_200L else 3_500L)
            showFsControls = false
        }
    }
    var zoomMode by remember { mutableStateOf(HakTvStore.getPreferredZoom(ctx)) }
    var eyeComfort by remember { mutableStateOf(HakTvStore.isEyeComfort(ctx)) }
    var dataUsedMb by remember(channel.id) { mutableStateOf(0.0) }
    val startRxBytes = remember(channel.id) { TrafficStats.getUidRxBytes(android.os.Process.myUid()).coerceAtLeast(0L) }
    var sleepMinutes by remember { mutableStateOf(0) }
    var audioPresetIdx by remember { mutableStateOf(0) }
    val audioPresets = listOf("عادي", "مباراة", "سينما", "قرآن")

    // Vertical touch gesture HUD (left = brightness, right = volume)
    var gestureHudText by remember { mutableStateOf("") }
    var brightnessLevel by remember {
        val cur = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableStateOf(if (cur in 0.05f..1f) cur else 0.65f)
    }

    BackHandler {
        when {
            showQualityBar -> showQualityBar = false
            isLocked -> isLocked = false
            isFullscreen -> isFullscreen = false
            else -> onClose()
        }
    }

    val httpFactory = remember {
        DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(8_000)
            .setReadTimeoutMs(12_000)
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent(SmartHealthEngine.USER_AGENTS[0])
    }

    LaunchedEffect(activeUrl, uaIdx) {
        val ua = SmartHealthEngine.USER_AGENTS[uaIdx.coerceIn(0, SmartHealthEngine.USER_AGENTS.lastIndex)]
        httpFactory.setUserAgent(ua)
        try {
            val u = java.net.URI(activeUrl)
            val origin = if (u.scheme != null && u.host != null) "${u.scheme}://${u.host}" else ""
            if (origin.isNotBlank()) {
                httpFactory.setDefaultRequestProperties(
                    mapOf(
                        "Referer" to "$origin/",
                        "Origin" to origin,
                        "Accept" to "*/*"
                    )
                )
            }
        } catch (_: Exception) {}
    }

    val exoPlayer = remember {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(4_000, 18_000, 400, 900)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        val renderersFactory = DefaultRenderersFactory(ctx)
            .setEnableDecoderFallback(true)

        ExoPlayer.Builder(ctx, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .setLoadControl(loadControl)
            .build()
    }

    fun applyQualityChoice(choice: QualityChoice) {
        selectedQualityId = choice.id
        HakTvStore.saveWinnerQuality(ctx, channel.id, choice.id)
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
        builder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
        if (choice.overrideGroup != null && choice.overrideTrackIndex >= 0) {
            builder.addOverride(TrackSelectionOverride(choice.overrideGroup, listOf(choice.overrideTrackIndex)))
            builder.clearVideoSizeConstraints()
            builder.setMaxVideoBitrate(Int.MAX_VALUE)
        } else if (choice.maxHeight > 0) {
            val w = (choice.maxHeight * 16) / 9
            builder.setMaxVideoSize(w, choice.maxHeight)
            builder.setMaxVideoBitrate(if (choice.maxBitrate > 0) choice.maxBitrate else Int.MAX_VALUE)
        } else {
            builder.clearVideoSizeConstraints()
            builder.setMaxVideoBitrate(Int.MAX_VALUE)
        }
        exoPlayer.trackSelectionParameters = builder.build()
        Toast.makeText(ctx, "🎛 الجودة: ${choice.label}", Toast.LENGTH_SHORT).show()
    }

    val allQualityChoices = remember(dynamicTracks) {
        if (dynamicTracks.isNotEmpty()) {
            listOf(UNIVERSAL_QUALITY_PRESETS.first()) + dynamicTracks + UNIVERSAL_QUALITY_PRESETS.drop(1)
                .filter { p -> dynamicTracks.none { d -> d.id == "track_${p.maxHeight}" } }
        } else {
            UNIVERSAL_QUALITY_PRESETS
        }
    }

    LaunchedEffect(activeUrl, uaIdx) {
        errorMsg = ""
        isBuffering = true
        hasRenderedFrame = false
        qualityLabel = ""
        dynamicTracks = emptyList()
        httpFactory.setUserAgent(SmartHealthEngine.USER_AGENTS[uaIdx % SmartHealthEngine.USER_AGENTS.size])
        val mediaItem = when (mimeIdx) {
            1 -> MediaItem.Builder().setUri(Uri.parse(activeUrl)).setMimeType(MimeTypes.APPLICATION_M3U8).build()
            2 -> MediaItem.Builder().setUri(Uri.parse(activeUrl)).setMimeType(MimeTypes.VIDEO_MP2T).build()
            else -> MediaItem.fromUri(Uri.parse(activeUrl))
        }
        exoPlayer.setMediaItem(mediaItem)
        if (startPositionMs > 5_000L) exoPlayer.seekTo(startPositionMs)
        exoPlayer.playWhenReady = true
        exoPlayer.prepare()
    }

    // Apply saved dataSaver cap once on start
    LaunchedEffect(Unit) {
        if (dataSaver) {
            applyQualityChoice(UNIVERSAL_QUALITY_PRESETS.first { it.id == "480" })
        }
    }

    // Fast 4.5-second Auto-Failover if server stays stuck buffering with no frame
    LaunchedEffect(activeUrl, serverIdx, hasRenderedFrame) {
        if (!hasRenderedFrame && serverIdx + 1 < serverUrls.size && errorMsg.isBlank()) {
            delay(4_500L)
            if (!hasRenderedFrame && errorMsg.isBlank()) {
                serverIdx++
                Toast.makeText(ctx, "⚡ السيرفر بطيء — انتقال تلقائي لسيرفر ${serverIdx + 1}...", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(channel.id) {
        while (true) {
            delay(2_000L)
            val nowBytes = TrafficStats.getUidRxBytes(android.os.Process.myUid()).coerceAtLeast(0L)
            if (nowBytes >= startRxBytes) {
                dataUsedMb = (nowBytes - startRxBytes) / (1024.0 * 1024.0)
            }
        }
    }

    // Keep screen awake during live broadcasts!
    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Auto-clear gesture HUD
    LaunchedEffect(gestureHudText) {
        if (gestureHudText.isNotBlank()) {
            delay(1_100L)
            gestureHudText = ""
        }
    }

    LaunchedEffect(isFullscreen, inPipMode) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (isFullscreen || inPipMode) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            if (!inPipMode) activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    LaunchedEffect(sleepMinutes) {
        if (sleepMinutes > 0) {
            delay(sleepMinutes * 60_000L)
            Toast.makeText(ctx, "انتهى مؤقّت النوم — تم إيقاف البث.", Toast.LENGTH_LONG).show()
            onClose()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) errorMsg = ""
            }
            override fun onRenderedFirstFrame() {
                hasRenderedFrame = true
                isBuffering = false
                errorMsg = ""
                // Remember winning working server!
                HakTvStore.saveWinnerServer(ctx, channel.id, activeUrl)
            }
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) {
                    qualityLabel = "${videoSize.height}p"
                }
            }
            override fun onTracksChanged(tracks: Tracks) {
                val found = mutableListOf<QualityChoice>()
                tracks.groups.forEach { grp ->
                    if (grp.type == C.TRACK_TYPE_VIDEO && grp.isSupported) {
                        for (i in 0 until grp.length) {
                            if (grp.isTrackSupported(i)) {
                                val fmt = grp.getTrackFormat(i)
                                if (fmt.height > 0) {
                                    val kbps = if (fmt.bitrate > 0) " (${fmt.bitrate / 1000}k)" else ""
                                    found.add(
                                        QualityChoice(
                                            id = "track_${fmt.height}_$i",
                                            label = "${fmt.height}p$kbps",
                                            maxHeight = fmt.height,
                                            overrideGroup = grp.mediaTrackGroup,
                                            overrideTrackIndex = i
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                dynamicTracks = found
                    .distinctBy { it.label }
                    .sortedByDescending { it.maxHeight }
            }
            override fun onPlayerError(error: PlaybackException) {
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                    return
                }
                if (serverIdx + 1 < serverUrls.size) {
                    serverIdx++
                    Toast.makeText(ctx, "⚡ تبديل سريع للسيرفر ${serverIdx + 1} تلقائياً...", Toast.LENGTH_SHORT).show()
                } else if (uaIdx + 1 < SmartHealthEngine.USER_AGENTS.size) {
                    uaIdx++
                    Toast.makeText(ctx, "🔄 تجربة ترويسة اتصال بديلة...", Toast.LENGTH_SHORT).show()
                } else if (mimeIdx < 2) {
                    mimeIdx++
                    val lbl = if (mimeIdx == 1) "HLS" else "TS"
                    Toast.makeText(ctx, "🎛 تجربة قراءة البث بصيغة $lbl...", Toast.LENGTH_SHORT).show()
                } else {
                    AbdelhakAiEngine.markFailedInSession(channel.id)
                    isBuffering = false
                    val httpCode = (error.cause as? HttpDataSource.InvalidResponseCodeException)?.responseCode ?: -1
                    if ((httpCode == 404 || httpCode == 410) && channel.sourceId != "movie") {
                        onMarkDead?.invoke(channel)
                    }
                    errorMsg = when (error.errorCode) {
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "🩺 Stream Doctor: ضعف أو انقطاع من السيرفر — جرّب سيرفراً بديلاً أو خفّض الجودة إلى 480p."
                        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> when (httpCode) {
                            403 -> "🩺 Stream Doctor (403): السيرفر يحظر التشغيل المباشر — جرّب زر «VLC/خارجي»."
                            404, 410 -> "🩺 Stream Doctor ($httpCode): رابط البث منتهي — تم إخفاؤه تلقائياً من قائمتك."
                            451 -> "🩺 Stream Doctor (451): هذه القناة محجوبة جغرافياً في بلدك."
                            in 500..599 -> "🩺 Stream Doctor ($httpCode): عطل مؤقت في سيرفر القناة — أعد المحاولة لاحقاً."
                            else -> "🩺 Stream Doctor (${if (httpCode > 0) httpCode else "HTTP"}): رابط البث متوقف مؤقتاً — جرّب «VLC/خارجي»."
                        }
                        PlaybackException.ERROR_CODE_DECODING_FAILED -> "🩺 Stream Doctor: ترميز الفيديو غير مدعوم — جرّب زر المشغّل الخارجي (VLC)."
                        else -> "🩺 Stream Doctor (${error.errorCodeName}): تعذّر تشغيل هذا الرابط — جرّب البديل المباشر أو «VLC/خارجي»."
                    }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            try {
                if (onSavePosition != null && exoPlayer.currentPosition > 5_000L) {
                    onSavePosition(exoPlayer.currentPosition)
                }
            } catch (_: Exception) {}
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            val window = activity?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val resizeMode = when (zoomMode) {
        1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }
    val zoomLabel = when (zoomMode) {
        1 -> "تكبير"
        2 -> "ملء كامل"
        else -> "ملاءمة"
    }
    val curIdx = allChannels.indexOfFirst { it.id == channel.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgObsidian)
            .then(if (isFullscreen || inPipMode) Modifier else Modifier.statusBarsPadding().navigationBarsPadding())
    ) {
        if (!isFullscreen && !inPipMode && !isLocked) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardVelvet)
                    .border(0.5.dp, gold.copy(0.25f))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(gold.copy(0.14f))
                            .clickable { onClose() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowBack, "رجوع", tint = gold, modifier = Modifier.size(16.dp))
                        Text("رجوع", color = gold, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(channel.name, color = textMain, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("${channel.country} · ${channel.group}", color = emerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(skyBlue.copy(0.2f)).padding(horizontal = 4.dp, vertical = 1.dp)) {
                                Text(if (qualityLabel.isNotBlank()) "$formatBadge · $qualityLabel" else formatBadge, color = skyBlue, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            if (channel.pingMs > 0) {
                                val pingColor = when {
                                    channel.pingMs < 400 -> emerald
                                    channel.pingMs < 900 -> gold
                                    else -> crimson
                                }
                                Text("${channel.pingMs}ms", color = pingColor, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            if (dataUsedMb > 0.05) {
                                Text(String.format("%.1f MB", dataUsedMb), color = gold, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (sleepMinutes > 0) "⏰${sleepMinutes}د" else "⏰",
                        color = if (sleepMinutes > 0) gold else textMain.copy(0.75f),
                        fontSize = if (sleepMinutes > 0) 10.sp else 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sleepMinutes > 0) gold.copy(0.2f) else Color.Transparent)
                            .clickable {
                                sleepMinutes = when (sleepMinutes) {
                                    0 -> 15
                                    15 -> 30
                                    30 -> 60
                                    else -> 0
                                }
                                Toast.makeText(
                                    ctx,
                                    if (sleepMinutes > 0) "⏰ مؤقت النوم: إيقاف تلقائي بعد $sleepMinutes دقيقة" else "تم إلغاء مؤقت النوم",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                    if (channel.sourceId != "movie") {
                        Text(
                            "🚩",
                            fontSize = 15.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    scope.launch {
                                        val ok = FirebaseCloudBridge.submitChannelReport(
                                            channelName = channel.name,
                                            channelUrl = channel.url,
                                            reporter = HakTvStore.getChatNickname(ctx)
                                        )
                                        Toast.makeText(
                                            ctx,
                                            if (ok) "🚩 تم إرسال البلاغ لإدارة ABDELHAK TV، شكراً لك!" else "تعذّر إرسال البلاغ حالياً.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(onClick = { isLocked = true }) { Icon(Icons.Rounded.Lock, "قفل", tint = textMain.copy(0.7f)) }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(Icons.Rounded.Star, "مفضلة", tint = if (isFavorite) gold else Color.White.copy(0.35f))
                    }
                    IconButton(onClick = {
                        errorMsg = ""
                        isBuffering = true
                        exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(activeUrl)))
                        exoPlayer.prepare()
                        exoPlayer.playWhenReady = true
                    }) { Icon(Icons.Rounded.Refresh, "إعادة", tint = gold) }
                }
            }
        }

        // Video surface with clean non-overlapping HUD + MX-style vertical touch gestures
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black)
                .clickable(enabled = isFullscreen && !inPipMode && !isLocked) {
                    showFsControls = !showFsControls
                    if (showFsControls) fsHudTick++
                }
                .pointerInput(isLocked, inPipMode) {
                    if (isLocked || inPipMode) return@pointerInput
                    detectVerticalDragGestures { change, dragAmount ->
                        val w = size.width.coerceAtLeast(1)
                        val isLeftSide = change.position.x < w / 2f
                        val delta = -dragAmount / 450f
                        if (isLeftSide) {
                            val nextB = (brightnessLevel + delta).coerceIn(0.05f, 1f)
                            brightnessLevel = nextB
                            activity?.window?.attributes = activity?.window?.attributes?.apply {
                                screenBrightness = nextB
                            }
                            gestureHudText = "☀️ السطوع ${(nextB * 100).toInt()}%"
                        } else if (audioManager != null) {
                            val maxV = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val curV = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            val step = if (dragAmount < -18f) 1 else if (dragAmount > 18f) -1 else 0
                            if (step != 0) {
                                val nextV = (curV + step).coerceIn(0, maxV)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextV, 0)
                                gestureHudText = "🔊 الصوت ${(nextV * 100) / maxV}%"
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { context ->
                    PlayerView(context).apply {
                        player = exoPlayer
                        useController = !inPipMode && !isLocked && !isBuffering && errorMsg.isBlank()
                        this.resizeMode = resizeMode
                        layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    }
                },
                update = {
                    it.player = exoPlayer
                    it.resizeMode = resizeMode
                    // Hide default center buttons behind our buffering/error HUD!
                    it.useController = !inPipMode && !isLocked && !isBuffering && errorMsg.isBlank()
                },
                modifier = Modifier.fillMaxSize()
            )

            if (eyeComfort) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0x33FF9E3D)))
            }

            if (gestureHudText.isNotBlank() && !inPipMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color(0xCC060509))
                        .border(1.dp, gold.copy(0.6f), RoundedCornerShape(99.dp))
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                ) {
                    Text(gestureHudText, color = gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }

            if (isLocked && !inPipMode) {
                Button(
                    onClick = { isLocked = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xBB110E18)),
                    border = BorderStroke(1.dp, gold),
                    modifier = Modifier.align(Alignment.TopStart).padding(14.dp)
                ) { Text("🔓 فتح القفل", color = gold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
            }

            if (isFullscreen && !inPipMode && !isLocked && (showFsControls || showQualityBar)) {
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "🎛 الجودة",
                        color = skyBlue.copy(alpha = 0.9f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x4D060509))
                            .border(0.6.dp, skyBlue.copy(0.35f), RoundedCornerShape(8.dp))
                            .clickable { fsHudTick++; showQualityBar = !showQualityBar }
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                    Text(
                        "صوت: ${audioPresets[audioPresetIdx]}",
                        color = emerald.copy(alpha = 0.9f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x4D060509))
                            .border(0.6.dp, emerald.copy(0.35f), RoundedCornerShape(8.dp))
                            .clickable { fsHudTick++; audioPresetIdx = (audioPresetIdx + 1) % audioPresets.size }
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                    Text(
                        "${playbackSpeeds[playbackSpeedIdx]}x",
                        color = skyBlue.copy(alpha = 0.9f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x4D060509))
                            .border(0.6.dp, skyBlue.copy(0.35f), RoundedCornerShape(8.dp))
                            .clickable {
                                fsHudTick++
                                playbackSpeedIdx = (playbackSpeedIdx + 1) % playbackSpeeds.size
                                val spd = playbackSpeeds[playbackSpeedIdx]
                                try { exoPlayer.setPlaybackSpeed(spd) } catch (_: Exception) {}
                                Toast.makeText(ctx, "⏩ سرعة التشغيل: ${spd}x", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                    Text(
                        zoomLabel,
                        color = gold.copy(alpha = 0.9f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x4D060509))
                            .border(0.6.dp, gold.copy(0.35f), RoundedCornerShape(8.dp))
                            .clickable { fsHudTick++; zoomMode = (zoomMode + 1) % 3; HakTvStore.setPreferredZoom(ctx, zoomMode) }
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                    Text(
                        "رجوع",
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x66FF2E5B))
                            .clickable { isFullscreen = false }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            if (lowBattery && !inPipMode && !isLocked && showFsControls) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x77060509))
                        .border(0.6.dp, crimson.copy(0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("🔋 البطارية منخفضة — اخفض السطوع", color = gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (isBuffering && errorMsg.isBlank() && !inPipMode) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xD6060509))
                        .border(0.8.dp, gold.copy(0.4f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    CircularProgressIndicator(color = gold, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                    Text("اتصال سريع ($formatBadge)...", color = textMain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    LaunchedEffect(isBuffering) {
                        if (!isBuffering) {
                            bufferSeconds = 0
                            speedLabel = ""
                            return@LaunchedEffect
                        }
                        bufferSeconds = 0
                        var prevRx = TrafficStats.getUidRxBytes(android.os.Process.myUid()).coerceAtLeast(0L)
                        while (isBuffering) {
                            delay(1000L)
                            bufferSeconds++
                            val nowRx = TrafficStats.getUidRxBytes(android.os.Process.myUid()).coerceAtLeast(0L)
                            val deltaKb = ((nowRx - prevRx).coerceAtLeast(0L)) / 1024L
                            prevRx = nowRx
                            speedLabel = when {
                                deltaKb >= 1024L -> String.format("%.1f MB/s", deltaKb / 1024.0)
                                deltaKb > 0L -> "${deltaKb} KB/s"
                                else -> ""
                            }
                        }
                    }
                    val blackFrameAlert = (bufferSeconds >= 6 || dataUsedMb >= 2.5)
                    Text(
                        if (blackFrameAlert) "البيانات تصل لكن الصورة لم تبدأ — جرّب 480p أو VLC"
                        else if (speedLabel.isNotBlank()) "سرعة التحميل: $speedLabel · انتظار أول إطار"
                        else if (channel.pingMs in 1..400) "شبكة جيدة — انتظار استجابة السيرفر"
                        else "جرّب خفض الجودة أو تبديل السيرفر",
                        color = if (blackFrameAlert) gold else skyBlue,
                        fontSize = 9.5.sp
                    )
                    if (blackFrameAlert) {
                        Text(
                            "⚡ خفّض الجودة إلى 480p الآن",
                            color = bgObsidian,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(gold)
                                .clickable {
                                    val q480 = UNIVERSAL_QUALITY_PRESETS.firstOrNull { it.id == "480" }
                                    if (q480 != null) applyQualityChoice(q480)
                                }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    if (serverIdx + 1 < serverUrls.size) {
                        Text(
                            "⚡ تبديل فوري للسيرفر ${serverIdx + 2}",
                            color = emerald,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(emerald.copy(0.16f))
                                .clickable { serverIdx++ }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Floating quality selector bar when open in fullscreen
            if (showQualityBar && isFullscreen && !inPipMode) {
                LazyRow(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color(0xDD060509))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(allQualityChoices, key = { it.id }) { q ->
                        val sel = selectedQualityId == q.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (sel) skyBlue else cardVelvet)
                                .border(0.8.dp, if (sel) skyBlue else Color.White.copy(0.2f), RoundedCornerShape(99.dp))
                                .clickable { applyQualityChoice(q); showQualityBar = false }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(q.label, color = if (sel) bgObsidian else textMain, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            if (errorMsg.isNotBlank() && !inPipMode) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(20.dp).clip(RoundedCornerShape(18.dp)).background(cardVelvet).border(1.dp, crimson.copy(0.55f), RoundedCornerShape(18.dp)).padding(16.dp)
                ) {
                    Text(errorMsg, color = textMain, fontSize = 12.sp)
                    LaunchedEffect(channel.id, errorMsg) {
                        if (errorMsg.isNotBlank() && channel.sourceId != "movie") {
                            checkingAlt = true
                            verifiedAlt = AbdelhakAiEngine.findLiveVerifiedAlternative(channel, allChannels)
                            checkingAlt = false
                        }
                    }
                    val shownAlt = verifiedAlt
                    if (checkingAlt) {
                        Text("🤖 جارٍ فحص أقرب بديل شغّال فعلياً...", color = skyBlue, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    } else if (shownAlt != null) {
                        Button(
                            onClick = { onSwitchChannel(shownAlt) },
                            colors = ButtonDefaults.buttonColors(containerColor = emerald)
                        ) {
                            val pingTxt = if (shownAlt.pingMs > 0) " (${shownAlt.pingMs}ms)" else ""
                            Text("🤖 بديل شغّال الآن: ${shownAlt.name}$pingTxt", color = bgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                errorMsg = ""
                                isBuffering = true
                                serverIdx = 0
                                uaIdx = 0
                                mimeIdx = 0
                                exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(activeUrl)))
                                exoPlayer.prepare()
                                exoPlayer.playWhenReady = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = crimson)
                        ) { Text("إعادة", color = Color.White, fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = {
                                try {
                                    val i = Intent(Intent.ACTION_VIEW, Uri.parse(activeUrl)).apply {
                                        setDataAndType(Uri.parse(activeUrl), "video/*")
                                    }
                                    ctx.startActivity(Intent.createChooser(i, "فتح في مشغّل خارجي"))
                                } catch (_: Exception) {}
                            },
                            border = BorderStroke(1.dp, skyBlue.copy(0.6f))
                        ) { Text("VLC/خارجي", color = skyBlue, fontWeight = FontWeight.Bold) }
                        OutlinedButton(onClick = onClose, border = BorderStroke(1.dp, gold.copy(0.6f))) {
                            Text("رجوع", color = gold, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (!isFullscreen && !inPipMode && !isLocked) {
            Column(
                modifier = Modifier.fillMaxWidth().background(cardVelvet).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Fast multi-server selector row
                if (serverUrls.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(serverUrls) { idx, _ ->
                            val sel = idx == serverIdx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (sel) emerald else bgObsidian)
                                    .border(0.7.dp, if (sel) emerald else Color.White.copy(0.18f), RoundedCornerShape(99.dp))
                                    .clickable { serverIdx = idx }
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text("⚡ سيرفر ${idx + 1}", color = if (sel) bgObsidian else textMain, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                // Inline Manual Quality Selector (ALL qualities freely selectable!)
                if (showQualityBar) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(allQualityChoices, key = { it.id }) { q ->
                            val sel = selectedQualityId == q.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (sel) skyBlue else bgObsidian)
                                    .border(0.8.dp, if (sel) skyBlue else skyBlue.copy(0.32f), RoundedCornerShape(99.dp))
                                    .clickable { applyQualityChoice(q) }
                                    .padding(horizontal = 11.dp, vertical = 5.dp)
                            ) {
                                Text(q.label, color = if (sel) bgObsidian else textMain, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { showQualityBar = !showQualityBar },
                        border = BorderStroke(1.dp, skyBlue.copy(0.65f)),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("🎛 الجودة", color = skyBlue, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp) }
                    OutlinedButton(
                        onClick = { zoomMode = (zoomMode + 1) % 3; HakTvStore.setPreferredZoom(ctx, zoomMode) },
                        border = BorderStroke(1.dp, gold.copy(0.55f)),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("📐 $zoomLabel", color = gold, fontWeight = FontWeight.Bold, fontSize = 10.5.sp) }
                    Button(
                        onClick = { isFullscreen = true },
                        colors = ButtonDefaults.buttonColors(containerColor = emerald),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("⛶ كاملة", color = bgObsidian, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp) }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                                try {
                                    val params = PictureInPictureParams.Builder()
                                        .setAspectRatio(Rational(16, 9))
                                        .build()
                                    activity.enterPictureInPictureMode(params)
                                } catch (_: Exception) {
                                    Toast.makeText(ctx, "وضع النافذة العائمة غير مدعوم على هذا الجهاز", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(ctx, "يتطلب Android 8 أو أحدث", Toast.LENGTH_SHORT).show()
                            }
                        },
                        border = BorderStroke(1.dp, skyBlue.copy(0.6f)),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("▣ عائمة", color = skyBlue, fontWeight = FontWeight.Bold, fontSize = 10.5.sp) }
                    OutlinedButton(
                        onClick = {
                            sleepMinutes = when (sleepMinutes) { 0 -> 15; 15 -> 30; 30 -> 60; else -> 0 }
                            val msg = if (sleepMinutes == 0) "تم إيقاف مؤقّت النوم" else "مؤقّت النوم: $sleepMinutes دقيقة"
                            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                        },
                        border = BorderStroke(1.dp, Color.White.copy(0.2f)),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) { Text(if (sleepMinutes == 0) "⏱" else "${sleepMinutes}د", color = textMain, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { eyeComfort = !eyeComfort; HakTvStore.setEyeComfort(ctx, eyeComfort) },
                        border = BorderStroke(1.dp, if (eyeComfort) gold else Color.White.copy(0.2f)),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) { Text(if (eyeComfort) "🌙" else "☀️", fontSize = 11.sp) }
                }
                if (allChannels.size > 1 && curIdx >= 0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(enabled = curIdx > 0, onClick = { onSwitchChannel(allChannels[curIdx - 1]) }, border = BorderStroke(1.dp, Color.White.copy(0.18f)), modifier = Modifier.weight(1f)) {
                            Text("⏮ السابقة", color = textMain, fontSize = 11.sp)
                        }
                        OutlinedButton(enabled = curIdx + 1 < allChannels.size, onClick = { onSwitchChannel(allChannels[curIdx + 1]) }, border = BorderStroke(1.dp, Color.White.copy(0.18f)), modifier = Modifier.weight(1f)) {
                            Text("التالية ⏭", color = textMain, fontSize = 11.sp)
                        }
                    }
                    // Quick in-player channel zapping strip (same category/country)
                    val quickPeers = remember(channel.id, allChannels) {
                        allChannels.filter { it.id != channel.id && (it.group == channel.group || it.country == channel.country) }
                            .sortedByDescending { it.isOnline }
                            .take(12)
                    }
                    if (quickPeers.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickPeers, key = { "zap_${it.id}" }) { peer ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(bgObsidian)
                                        .border(0.7.dp, gold.copy(0.32f), RoundedCornerShape(99.dp))
                                        .clickable { onSwitchChannel(peer) }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(peer.name.take(14), color = textMain, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
