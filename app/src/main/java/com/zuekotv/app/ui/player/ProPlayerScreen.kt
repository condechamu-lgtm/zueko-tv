package com.zuekotv.app.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.graphics.Typeface
import android.util.TypedValue
import android.view.LayoutInflater
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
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
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.source.SingleSampleMediaSource
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import androidx.media3.extractor.ts.TsExtractor
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import coil.imageLoader
import com.zuekotv.app.R
import com.zuekotv.app.data.model.AspectRatioMode
import com.zuekotv.app.data.model.BufferProfile
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.PlaybackRequest
import com.zuekotv.app.data.model.SubtitleBgOption
import com.zuekotv.app.data.model.SubtitleColorOption
import com.zuekotv.app.data.model.SubtitleSizeOption
import com.zuekotv.app.data.model.VodDetailedMeta
import com.zuekotv.app.data.model.VodEpisodeInfo
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.util.StreamPlayerHttp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private data class TrackChoice(
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int
)

private enum class SourceFallbackStage {
    AUTO,
    FORCE_HLS,
    FORCE_PROGRESSIVE_TS
}

@OptIn(UnstableApi::class)
private fun buildExtractorsFactory(): DefaultExtractorsFactory {
    return DefaultExtractorsFactory()
        .setConstantBitrateSeekingEnabled(true)
        .setTsExtractorFlags(
            DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
                DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS
        )
        .setTsExtractorTimestampSearchBytes(1500 * TsExtractor.TS_PACKET_SIZE)
}

private fun guessSubtitleMimeType(url: String): String {
    val clean = url.lowercase().substringBefore('?')
    return when {
        clean.endsWith(".vtt") -> MimeTypes.TEXT_VTT
        clean.endsWith(".ass") || clean.endsWith(".ssa") -> MimeTypes.TEXT_SSA
        clean.endsWith(".ttml") || clean.endsWith(".dfxp") -> MimeTypes.APPLICATION_TTML
        else -> MimeTypes.APPLICATION_SUBRIP
    }
}

@OptIn(UnstableApi::class)
private fun buildIptvMediaSource(
    request: PlaybackRequest,
    stage: SourceFallbackStage,
    useVlcFallbackUa: Boolean = false
): MediaSource {
    val spec = StreamPlayerHttp.parseStreamSpec(
        rawUrl = request.streamUrl,
        configuredUserAgent = request.userAgent,
        extraHeaders = request.extraHeaders,
        useVlcFallbackUa = useVlcFallbackUa
    )

    val targetUrl = if (
        stage == SourceFallbackStage.FORCE_PROGRESSIVE_TS &&
        spec.cleanUrl.contains("/live/") &&
        spec.cleanUrl.endsWith(".m3u8", ignoreCase = true)
    ) {
        spec.cleanUrl.dropLast(5) + ".ts"
    } else {
        spec.cleanUrl
    }

    val dataSourceFactory = OkHttpDataSource.Factory(StreamPlayerHttp.streamingOkHttpClient)
        .setUserAgent(spec.userAgent)
        .setDefaultRequestProperties(spec.headers)

    val extractorsFactory = buildExtractorsFactory()
    val mediaItem = MediaItem.fromUri(targetUrl)
    val lowerPath = targetUrl.lowercase().substringBefore('?')

    val baseSource: MediaSource = when (stage) {
        SourceFallbackStage.FORCE_HLS -> {
            HlsMediaSource.Factory(dataSourceFactory)
                .setAllowChunklessPreparation(true)
                .createMediaSource(mediaItem)
        }
        SourceFallbackStage.FORCE_PROGRESSIVE_TS -> {
            ProgressiveMediaSource.Factory(dataSourceFactory, extractorsFactory)
                .createMediaSource(mediaItem)
        }
        SourceFallbackStage.AUTO -> {
            if (lowerPath.endsWith(".m3u8") || lowerPath.contains(".m3u8/")) {
                HlsMediaSource.Factory(dataSourceFactory)
                    .setAllowChunklessPreparation(true)
                    .createMediaSource(mediaItem)
            } else if (lowerPath.endsWith(".ts") && !lowerPath.startsWith("rtsp://")) {
                ProgressiveMediaSource.Factory(dataSourceFactory, extractorsFactory)
                    .createMediaSource(mediaItem)
            } else {
                DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)
                    .createMediaSource(mediaItem)
            }
        }
    }

    if (request.externalSubtitles.isEmpty()) {
        return baseSource
    }

    val subFactory = SingleSampleMediaSource.Factory(
        DefaultHttpDataSource.Factory().setUserAgent("ZuekoTV/1.0.4").setAllowCrossProtocolRedirects(true)
    )

    val subSources = request.externalSubtitles.take(12).mapIndexed { index, sub ->
        val subCfg = MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
            .setMimeType(guessSubtitleMimeType(sub.url))
            .setLanguage(sub.language)
            .setLabel(sub.label)
            .setSelectionFlags(if (index == 0) C.SELECTION_FLAG_DEFAULT else 0)
            .build()
        subFactory.createMediaSource(subCfg, C.TIME_UNSET)
    }

    return MergingMediaSource(baseSource, *subSources.toTypedArray())
}

@OptIn(UnstableApi::class)
private fun createConfiguredExoPlayer(
    context: Context,
    request: PlaybackRequest,
    bufferProfile: BufferProfile
): ExoPlayer {
    val renderersFactory = DefaultRenderersFactory(context)
        .setEnableDecoderFallback(true)

    val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            bufferProfile.minBufferMs,
            bufferProfile.maxBufferMs,
            bufferProfile.bufferForPlaybackMs,
            bufferProfile.bufferForPlaybackAfterRebufferMs
        )
        .build()

    val dataSourceFactory = OkHttpDataSource.Factory(StreamPlayerHttp.streamingOkHttpClient)
        .setUserAgent(StreamPlayerHttp.DEFAULT_IPTV_USER_AGENT)

    return ExoPlayer.Builder(context, renderersFactory)
        .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory, buildExtractorsFactory()))
        .setLoadControl(loadControl)
        .build()
        .apply {
            setMediaSource(buildIptvMediaSource(request, SourceFallbackStage.AUTO))
            if (request.startPositionMs > 0L && request.mediaType != MediaType.LIVE) {
                seekTo(request.startPositionMs)
            }
            playWhenReady = true
            prepare()
        }
}

private fun resolutionLabelFromVideoSize(videoSize: VideoSize): String {
    val h = videoSize.height
    val w = videoSize.width
    return when {
        h <= 0 || w <= 0 -> ""
        h >= 2000 || w >= 3600 -> "4K"
        h >= 1000 || w >= 1800 -> "1080p"
        h >= 700 || w >= 1200 -> "720p"
        else -> "SD"
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
fun ProPlayerScreen(
    request: PlaybackRequest,
    bufferProfile: BufferProfile,
    subtitleSize: SubtitleSizeOption,
    subtitleColor: SubtitleColorOption,
    subtitleBg: SubtitleBgOption,
    onUpdateSubtitleStyle: (SubtitleSizeOption?, SubtitleColorOption?, SubtitleBgOption?) -> Unit,
    isInPipMode: Boolean,
    onClose: () -> Unit,
    onSwitchRequest: (PlaybackRequest) -> Unit,
    onPlayNextVodEpisode: (VodDetailedMeta, VodEpisodeInfo) -> Unit,
    onRecallLastChannel: () -> Unit,
    onMarkDeadChannel: (String) -> Unit,
    onSaveProgress: (PlaybackRequest, Long, Long, Boolean) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity
    val isTv = LocalIsTvDevice.current
    val config = LocalConfiguration.current
    val isLandscape = config.screenWidthDp >= config.screenHeightDp

    // Immediately free Coil poster bitmaps from RAM upon entering fullscreen player
    LaunchedEffect(Unit) {
        runCatching { context.imageLoader.memoryCache?.clear() }
    }

    var hudVisible by remember(request.streamKey) {
        mutableStateOf(!(isTv && request.mediaType == MediaType.LIVE))
    }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    val rootFocusRequester = remember { FocusRequester() }
    val hudPrimaryFocusRequester = remember { FocusRequester() }
    val nextEpFocusRequester = remember { FocusRequester() }

    // Playback, Quality & Diagnostic Reconnect States
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(request.startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var reconnectAttempt by remember(request.streamKey) { mutableIntStateOf(0) }
    var lastTechnicalReason by remember(request.streamKey) { mutableStateOf("") }
    var fatalStreamError by remember(request.streamKey) { mutableStateOf<String?>(null) }
    var qualityLabel by remember(request.streamKey) { mutableStateOf("") }

    // Pro Controls State
    var aspectMode by remember { mutableStateOf(AspectRatioMode.FIT) }
    var playbackSpeed by remember(request.streamKey) { mutableFloatStateOf(1.0f) }
    var showTracksDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }

    // Visual Zapping Side Drawer ("Canales")
    var showChannelDrawer by remember { mutableStateOf(false) }

    // Mobile Touch Lock & Rotation
    var isTouchLocked by remember { mutableStateOf(false) }
    var showUnlockPadlockHint by remember { mutableStateOf(false) }
    var unlockHintTick by remember { mutableIntStateOf(0) }

    // Multiview (2 Simultaneous Live Channels)
    var isMultiview by remember(request.streamKey) {
        mutableStateOf(request.initialMultiviewSecond != null)
    }
    var secondChannelReq by remember(request.streamKey) {
        mutableStateOf(
            request.initialMultiviewSecond ?: request.liveChannelQueue.firstOrNull {
                it.streamKey != request.streamKey
            }
        )
    }
    var activeAudioSlot by remember { mutableIntStateOf(0) }
    var showSecondChannelPicker by remember { mutableStateOf(false) }

    // Gesture Feedback Overlay
    var gestureOverlayText by remember { mutableStateOf<String?>(null) }
    var gestureOverlayTick by remember { mutableIntStateOf(0) }

    // Next Episode support for BOTH M3U Series (episodeQueue) and VOD Add-on Series (nextVodEpisode)
    val nextEpisodeReq = remember(request) {
        if (request.mediaType == MediaType.SERIES && request.episodeQueue.isNotEmpty()) {
            val idx = request.episodeQueue.indexOfFirst { it.streamKey == request.streamKey }
            if (idx >= 0 && idx + 1 < request.episodeQueue.size) request.episodeQueue[idx + 1] else null
        } else null
    }
    val nextVodEp = request.nextVodEpisode
    val vodMeta = request.vodSeriesMeta
    val hasAnyNextEpisode = nextEpisodeReq != null || (nextVodEp != null && vodMeta != null)
    val nextEpShortTag = when {
        nextVodEp != null -> "S${nextVodEp.season}E${nextVodEp.episode}"
        nextEpisodeReq != null && nextEpisodeReq.seasonNumber > 0 ->
            "S${nextEpisodeReq.seasonNumber}E${nextEpisodeReq.episodeNumber}"
        else -> "Episodio"
    }
    val nextEpTitleText = when {
        nextVodEp != null -> nextVodEp.title
        nextEpisodeReq != null -> nextEpisodeReq.title
        else -> ""
    }

    var showNextEpPrompt by remember(request.streamKey) { mutableStateOf(false) }
    var nextEpCountdown by remember(request.streamKey) { mutableStateOf<Int?>(null) }
    var nextEpCancelled by remember(request.streamKey) { mutableStateOf(false) }

    fun triggerPlayNextEpisode() {
        when {
            nextVodEp != null && vodMeta != null -> onPlayNextVodEpisode(vodMeta, nextVodEp)
            nextEpisodeReq != null -> onSwitchRequest(nextEpisodeReq)
        }
    }

    // Primary & Secondary ExoPlayers
    val primaryPlayer = remember(request.streamKey, request.streamUrl, bufferProfile) {
        createConfiguredExoPlayer(context, request, bufferProfile)
    }
    val secondaryPlayer = remember(isMultiview, secondChannelReq?.streamKey, bufferProfile) {
        val sec = secondChannelReq
        if (isMultiview && sec != null) createConfiguredExoPlayer(context, sec, bufferProfile) else null
    }

    // Real Immersive Fullscreen Mode + Keep Screen On + Orientation Restore
    DisposableEffect(activity, view) {
        val win = activity?.window
        win?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val insetsController = if (win != null) WindowCompat.getInsetsController(win, view) else null
        insetsController?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            win?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            if (!isTv) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Re-hide system bars whenever HUD hides
    LaunchedEffect(hudVisible, isTouchLocked) {
        if (!hudVisible || isTouchLocked) {
            activity?.window?.let { win ->
                WindowCompat.getInsetsController(win, view)
                    .hide(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Sync Audio Focus between Multiview Slots
    LaunchedEffect(primaryPlayer, secondaryPlayer, isMultiview, activeAudioSlot) {
        if (!isMultiview || secondaryPlayer == null) {
            primaryPlayer.volume = 1f
        } else {
            primaryPlayer.volume = if (activeAudioSlot == 0) 1f else 0f
            secondaryPlayer.volume = if (activeAudioSlot == 1) 1f else 0f
        }
    }

    DisposableEffect(secondaryPlayer) {
        onDispose { secondaryPlayer?.release() }
    }

    // Primary Player Listener + Quality Detection + Technical Error Diagnostics
    DisposableEffect(primaryPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                qualityLabel = resolutionLabelFromVideoSize(videoSize)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    reconnectAttempt = 0
                    lastTechnicalReason = ""
                    fatalStreamError = null
                    durationMs = primaryPlayer.duration.coerceAtLeast(0L)
                    qualityLabel = resolutionLabelFromVideoSize(primaryPlayer.videoSize)
                }
                if (playbackState == Player.STATE_ENDED) {
                    onSaveProgress(request, primaryPlayer.currentPosition, primaryPlayer.duration, true)
                    if (hasAnyNextEpisode && !nextEpCancelled) {
                        showNextEpPrompt = true
                        if (nextEpCountdown == null) nextEpCountdown = 5
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val reason = StreamPlayerHttp.describePlaybackError(error)
                lastTechnicalReason = reason
                if (reconnectAttempt < 5) {
                    reconnectAttempt += 1
                } else {
                    fatalStreamError = reason
                }
            }
        }
        primaryPlayer.addListener(listener)

        onDispose {
            onSaveProgress(request, primaryPlayer.currentPosition, primaryPlayer.duration, false)
            primaryPlayer.removeListener(listener)
            primaryPlayer.release()
        }
    }

    // Smart Multi-Stage Auto-Reconnect (alternating HlsMediaSource <-> ProgressiveMediaSource + VLC UA)
    LaunchedEffect(reconnectAttempt) {
        if (reconnectAttempt in 1..5) {
            delay(reconnectAttempt * 1_400L)
            val resumePos = primaryPlayer.currentPosition
            val stage = when (reconnectAttempt) {
                1 -> SourceFallbackStage.FORCE_HLS
                2 -> SourceFallbackStage.FORCE_PROGRESSIVE_TS
                3 -> SourceFallbackStage.AUTO
                4 -> SourceFallbackStage.FORCE_HLS
                else -> SourceFallbackStage.FORCE_PROGRESSIVE_TS
            }
            val tryVlcUa = reconnectAttempt >= 2
            primaryPlayer.setMediaSource(buildIptvMediaSource(request, stage, useVlcFallbackUa = tryVlcUa))
            primaryPlayer.prepare()
            if (request.mediaType != MediaType.LIVE && resumePos > 0) {
                primaryPlayer.seekTo(resumePos)
            }
            primaryPlayer.play()
        }
    }

    // Periodic Position Poll + Save + Final 30s "Siguiente: SxEy" Prompt Detection
    LaunchedEffect(primaryPlayer, hasAnyNextEpisode, nextEpCancelled) {
        var ticks = 0
        while (true) {
            currentPosMs = primaryPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = primaryPlayer.duration.coerceAtLeast(0L)

            if (hasAnyNextEpisode &&
                !nextEpCancelled &&
                durationMs > 45_000L &&
                durationMs - currentPosMs in 1L..30_000L
            ) {
                showNextEpPrompt = true
                if (durationMs - currentPosMs <= 8_000L && nextEpCountdown == null) {
                    nextEpCountdown = 5
                }
            }

            ticks++
            if (ticks % 8 == 0 && primaryPlayer.isPlaying) {
                onSaveProgress(request, currentPosMs, durationMs, false)
            }
            delay(500L)
        }
    }

    // Auto-advance Next Episode Countdown in final seconds / ended
    LaunchedEffect(nextEpCountdown) {
        val currentCount = nextEpCountdown ?: return@LaunchedEffect
        if (currentCount <= 0) {
            triggerPlayNextEpisode()
        } else {
            delay(1_000L)
            if (nextEpCountdown != null && !nextEpCancelled) {
                nextEpCountdown = currentCount - 1
            }
        }
    }

    // Sleep Timer
    LaunchedEffect(sleepRemainingSec) {
        if (sleepRemainingSec > 0) {
            delay(1_000L)
            val next = sleepRemainingSec - 1
            sleepRemainingSec = next
            if (next == 0) {
                primaryPlayer.pause()
                secondaryPlayer?.pause()
                gestureOverlayText = "Temporizador finalizado — Reproducción en pausa"
                gestureOverlayTick++
            }
        }
    }

    // Auto-hide HUD after 4.5s
    LaunchedEffect(hudVisible, hudInteractionTick, isPlaying, showChannelDrawer) {
        if (hudVisible && isPlaying && fatalStreamError == null && !showChannelDrawer) {
            delay(4_500L)
            hudVisible = false
        }
    }

    // Auto-hide Unlock Padlock hint after 3s
    LaunchedEffect(unlockHintTick) {
        if (showUnlockPadlockHint) {
            delay(3_000L)
            showUnlockPadlockHint = false
        }
    }

    // Auto-hide Gesture Overlay
    LaunchedEffect(gestureOverlayTick) {
        if (gestureOverlayText != null) {
            delay(2_200L)
            gestureOverlayText = null
        }
    }

    // Show quick zapping hint pill when switching/opening Live TV on Google TV
    LaunchedEffect(request.streamKey) {
        if (isTv && request.mediaType == MediaType.LIVE) {
            gestureOverlayText = "▶ ${request.title}  •  ↑↓ Cambiar canal  •  ◀ / OK Canales"
            gestureOverlayTick++
        }
    }

    // Keep D-Pad focus deterministic across fullscreen player, Next Episode card, HUD, and Channel Drawer
    LaunchedEffect(request.streamKey, hudVisible, showChannelDrawer, showNextEpPrompt, nextEpCancelled) {
        when {
            showChannelDrawer -> Unit // Drawer focuses active channel itself
            hudVisible && isTv -> {
                delay(60L)
                runCatching { hudPrimaryFocusRequester.requestFocus() }
            }
            showNextEpPrompt && !nextEpCancelled && !hudVisible && isTv -> {
                delay(60L)
                runCatching { nextEpFocusRequester.requestFocus() }
            }
            else -> {
                delay(40L)
                runCatching { rootFocusRequester.requestFocus() }
            }
        }
    }

    BackHandler {
        when {
            isTouchLocked -> {
                showUnlockPadlockHint = true
                unlockHintTick++
            }
            showChannelDrawer -> {
                showChannelDrawer = false
            }
            hudVisible && isTv -> {
                hudVisible = false
            }
            else -> onClose()
        }
    }

    fun zapLiveChannel(delta: Int) {
        val queue = request.liveChannelQueue
        if (queue.size < 2) return
        val idx = queue.indexOfFirst { it.streamKey == request.streamKey }
        val nextIdx = if (idx < 0) 0 else (idx + delta + queue.size) % queue.size
        val target = queue[nextIdx]
        gestureOverlayText = "Canal: ${target.title}"
        gestureOverlayTick++
        onSwitchRequest(target.copy(liveChannelQueue = queue))
    }

    fun toggleScreenRotation() {
        val act = activity ?: return
        act.requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    fun cyclePlaybackSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val idx = speeds.indexOfFirst { it == playbackSpeed }
        val next = speeds[(idx + 1) % speeds.size]
        playbackSpeed = next
        primaryPlayer.setPlaybackSpeed(next)
        gestureOverlayText = "Velocidad: ${next}x"
        gestureOverlayTick++
    }

    fun openInExternalPlayer() {
        val spec = StreamPlayerHttp.parseStreamSpec(request.streamUrl, request.userAgent, request.extraHeaders)
        runCatching {
            val uri = Uri.parse(spec.cleanUrl)
            val flatHeaders = spec.headers.flatMap { listOf(it.key, it.value) }.toTypedArray()
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/*")
                putExtra("title", request.title)
                putExtra("headers", flatHeaders)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Abrir en reproductor externo"))
        }
    }

    fun enterPipIfSupported() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { activity.enterPictureInPictureMode(params) }
        }
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var brightnessFloat by remember {
        val winAttr = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (winAttr in 0.05f..1f) winAttr else 0.65f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .onPreviewKeyEvent { ev ->
                if (isTouchLocked) return@onPreviewKeyEvent true
                val isKeyUp = ev.type == KeyEventType.KeyUp
                val fullscreenIdle = !hudVisible && !showChannelDrawer && fatalStreamError == null

                when (ev.key) {
                    Key.ChannelUp, Key.PageUp -> {
                        if (request.mediaType == MediaType.LIVE && !isMultiview) {
                            if (isKeyUp) zapLiveChannel(-1)
                            true
                        } else false
                    }
                    Key.ChannelDown, Key.PageDown -> {
                        if (request.mediaType == MediaType.LIVE && !isMultiview) {
                            if (isKeyUp) zapLiveChannel(+1)
                            true
                        } else false
                    }
                    Key.DirectionUp -> {
                        if (fullscreenIdle && request.mediaType == MediaType.LIVE && !isMultiview) {
                            if (isKeyUp) zapLiveChannel(-1)
                            true
                        } else false
                    }
                    Key.DirectionDown -> {
                        if (fullscreenIdle && request.mediaType == MediaType.LIVE && !isMultiview) {
                            if (isKeyUp) zapLiveChannel(+1)
                            true
                        } else false
                    }
                    Key.DirectionLeft -> {
                        if (isMultiview && fullscreenIdle) {
                            if (isKeyUp) {
                                activeAudioSlot = 0
                                gestureOverlayText = "Audio: Pantalla 1 (${request.title})"
                                gestureOverlayTick++
                            }
                            true
                        } else if (fullscreenIdle && request.mediaType == MediaType.LIVE) {
                            if (isKeyUp) {
                                if (request.liveChannelQueue.isNotEmpty()) {
                                    showChannelDrawer = true
                                } else {
                                    hudVisible = true
                                    hudInteractionTick++
                                }
                            }
                            true
                        } else if (fullscreenIdle && request.mediaType != MediaType.LIVE) {
                            if (isKeyUp) {
                                val target = (primaryPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                primaryPlayer.seekTo(target)
                                currentPosMs = target
                                gestureOverlayText = "⏪ -10s  •  ${formatDurationMs(target)}"
                                gestureOverlayTick++
                            }
                            true
                        } else false
                    }
                    Key.DirectionRight -> {
                        if (isMultiview && fullscreenIdle) {
                            if (isKeyUp) {
                                activeAudioSlot = 1
                                gestureOverlayText = "Audio: Pantalla 2 (${secondChannelReq?.title ?: ""})"
                                gestureOverlayTick++
                            }
                            true
                        } else if (fullscreenIdle && request.mediaType == MediaType.LIVE) {
                            if (isKeyUp) {
                                hudVisible = true
                                hudInteractionTick++
                            }
                            true
                        } else if (fullscreenIdle && request.mediaType != MediaType.LIVE) {
                            if (isKeyUp) {
                                val maxDur = durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
                                val target = (primaryPlayer.currentPosition + 10_000L).coerceAtMost(maxDur)
                                primaryPlayer.seekTo(target)
                                currentPosMs = target
                                gestureOverlayText = "⏩ +10s  •  ${formatDurationMs(target)}"
                                gestureOverlayTick++
                            }
                            true
                        } else false
                    }
                    Key.MediaRewind -> {
                        if (request.mediaType != MediaType.LIVE) {
                            if (isKeyUp) {
                                val target = (primaryPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                primaryPlayer.seekTo(target)
                                currentPosMs = target
                                gestureOverlayText = "⏪ -10s  •  ${formatDurationMs(target)}"
                                gestureOverlayTick++
                            }
                            true
                        } else false
                    }
                    Key.MediaFastForward -> {
                        if (request.mediaType != MediaType.LIVE) {
                            if (isKeyUp) {
                                val maxDur = durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
                                val target = (primaryPlayer.currentPosition + 10_000L).coerceAtMost(maxDur)
                                primaryPlayer.seekTo(target)
                                currentPosMs = target
                                gestureOverlayText = "⏩ +10s  •  ${formatDurationMs(target)}"
                                gestureOverlayTick++
                            }
                            true
                        } else false
                    }
                    Key.Guide -> {
                        if (request.liveChannelQueue.isNotEmpty()) {
                            if (isKeyUp) showChannelDrawer = !showChannelDrawer
                            true
                        } else false
                    }
                    Key.Menu, Key.Info -> {
                        if (isKeyUp) {
                            showChannelDrawer = false
                            hudVisible = !hudVisible
                            hudInteractionTick++
                        }
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (fullscreenIdle && !(showNextEpPrompt && !nextEpCancelled && isTv)) {
                            if (isKeyUp) {
                                if (request.mediaType == MediaType.LIVE && request.liveChannelQueue.isNotEmpty() && !isMultiview) {
                                    showChannelDrawer = true
                                } else {
                                    hudVisible = true
                                    hudInteractionTick++
                                }
                            }
                            true
                        } else false
                    }
                    Key.MediaPlayPause, Key.Spacebar -> {
                        if (isKeyUp) {
                            if (primaryPlayer.isPlaying) primaryPlayer.pause() else primaryPlayer.play()
                        }
                        true
                    }
                    Key.MediaPrevious, Key.Captions -> {
                        if (request.mediaType == MediaType.LIVE) {
                            if (isKeyUp) onRecallLastChannel()
                            true
                        } else false
                    }
                    else -> false
                }
            }
            .focusable()
            .pointerInput(isTv, isMultiview, isTouchLocked, showChannelDrawer, request.mediaType) {
                if (!isTv && !isMultiview) {
                    detectTapGestures(
                        onTap = {
                            if (isTouchLocked) {
                                showUnlockPadlockHint = !showUnlockPadlockHint
                                unlockHintTick++
                            } else if (showChannelDrawer) {
                                showChannelDrawer = false
                            } else {
                                hudVisible = !hudVisible
                                hudInteractionTick++
                            }
                        },
                        onDoubleTap = { offset ->
                            if (!isTouchLocked && request.mediaType != MediaType.LIVE) {
                                if (offset.x < size.width * 0.4f) {
                                    primaryPlayer.seekTo((primaryPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                    gestureOverlayText = "⏪ -10 segundos"
                                } else if (offset.x > size.width * 0.6f) {
                                    primaryPlayer.seekTo(primaryPlayer.currentPosition + 10_000L)
                                    gestureOverlayText = "⏩ +10 segundos"
                                }
                                gestureOverlayTick++
                            }
                        }
                    )
                }
            }
            .pointerInput(isTv, isMultiview, isTouchLocked) {
                if (!isTv && !isMultiview && !isTouchLocked) {
                    var dragStartX = 0f
                    detectVerticalDragGestures(
                        onDragStart = { start -> dragStartX = start.x },
                        onVerticalDrag = { _, dragAmount ->
                            val delta = -dragAmount / size.height.coerceAtLeast(1).toFloat()
                            if (dragStartX < size.width * 0.5f) {
                                brightnessFloat = (brightnessFloat + delta).coerceIn(0.05f, 1f)
                                activity?.window?.let { win ->
                                    val lp = win.attributes
                                    lp.screenBrightness = brightnessFloat
                                    win.attributes = lp
                                }
                                gestureOverlayText = "☀ Brillo: ${(brightnessFloat * 100).roundToInt()}%"
                                gestureOverlayTick++
                            } else {
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val step = if (delta > 0.02f) 1 else if (delta < -0.02f) -1 else 0
                                if (step != 0) {
                                    val newVol = (curVol + step).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVol, 0)
                                    val pct = ((newVol * 100f) / maxVol).roundToInt()
                                    gestureOverlayText = "🔊 Volumen: $pct%"
                                    gestureOverlayTick++
                                }
                            }
                        }
                    )
                }
            }
    ) {
        // --- Video Surface(s) ---
        if (!isMultiview) {
            ExoSurfaceBox(
                player = primaryPlayer,
                aspectMode = aspectMode,
                subtitleSize = subtitleSize,
                subtitleColor = subtitleColor,
                subtitleBg = subtitleBg,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MultiviewSlot(
                        title = request.title,
                        player = primaryPlayer,
                        isActiveAudio = activeAudioSlot == 0,
                        onSelectAudio = {
                            if (!isTouchLocked) {
                                activeAudioSlot = 0
                                hudVisible = true
                                hudInteractionTick++
                            }
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MultiviewSlot(
                        title = secondChannelReq?.title ?: "Seleccionar Canal 2",
                        player = secondaryPlayer,
                        isActiveAudio = activeAudioSlot == 1,
                        onSelectAudio = {
                            if (!isTouchLocked) {
                                if (secondChannelReq == null) showSecondChannelPicker = true
                                else {
                                    activeAudioSlot = 1
                                    hudVisible = true
                                    hudInteractionTick++
                                }
                            }
                        },
                        onChangeChannel = { if (!isTouchLocked) showSecondChannelPicker = true },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MultiviewSlot(
                        title = request.title,
                        player = primaryPlayer,
                        isActiveAudio = activeAudioSlot == 0,
                        onSelectAudio = {
                            if (!isTouchLocked) {
                                activeAudioSlot = 0
                                hudVisible = true
                                hudInteractionTick++
                            }
                        },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                    MultiviewSlot(
                        title = secondChannelReq?.title ?: "Seleccionar Canal 2",
                        player = secondaryPlayer,
                        isActiveAudio = activeAudioSlot == 1,
                        onSelectAudio = {
                            if (!isTouchLocked) {
                                if (secondChannelReq == null) showSecondChannelPicker = true
                                else {
                                    activeAudioSlot = 1
                                    hudVisible = true
                                    hudInteractionTick++
                                }
                            }
                        },
                        onChangeChannel = { if (!isTouchLocked) showSecondChannelPicker = true },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }

        // --- Buffering / Auto-Reconnect Indicator WITH Brief Technical Reason ---
        if (!isInPipMode && (isBuffering || reconnectAttempt > 0) && fatalStreamError == null) {
            GlassPanel(
                modifier = Modifier.align(Alignment.Center),
                extraOpacityBoost = 0.42f
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = ZuekoCyan,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = if (reconnectAttempt > 0) {
                                "Reconectando señal ($reconnectAttempt/5)..."
                            } else {
                                "Cargando stream..."
                            },
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        if (reconnectAttempt > 0 && lastTechnicalReason.isNotBlank()) {
                            Text(
                                text = "Motivo: $lastTechnicalReason",
                                color = ZuekoAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // --- Fatal Stream Error Recovery Card ---
        if (!isInPipMode && fatalStreamError != null) {
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .width(440.dp),
                extraOpacityBoost = 0.48f
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = "Señal interrumpida",
                        color = ZuekoRose,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Diagnóstico: ${fatalStreamError.orEmpty()}",
                        color = ZuekoAmber,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassButton(
                            text = "Reintentar",
                            icon = Icons.Default.Refresh,
                            accent = true,
                            onClick = {
                                fatalStreamError = null
                                lastTechnicalReason = ""
                                reconnectAttempt = 1
                            }
                        )
                        GlassButton(
                            text = "Reproductor externo",
                            icon = ZuekoIcons.ExternalPlayer,
                            onClick = { openInExternalPlayer() }
                        )
                        if (request.mediaType == MediaType.LIVE) {
                            GlassButton(
                                text = "Mover a 'Sin señal'",
                                icon = ZuekoIcons.SignalOff,
                                onClick = {
                                    onMarkDeadChannel(request.streamKey)
                                    onClose()
                                }
                            )
                        }
                        GlassButton(
                            text = "Salir",
                            icon = Icons.Default.Close,
                            onClick = onClose
                        )
                    }
                }
            }
        }

        // --- Gesture / Zapping / Audio Status Pill ---
        if (!isInPipMode && gestureOverlayText != null) {
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp),
                shape = RoundedCornerShape(50),
                extraOpacityBoost = 0.42f
            ) {
                Text(
                    text = gestureOverlayText.orEmpty(),
                    color = ZuekoCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }

        // --- Touch Lock Floating Unlock Padlock Pill (Mobile) ---
        if (!isInPipMode && isTouchLocked && showUnlockPadlockHint) {
            GlassFocusableCard(
                onClick = {
                    isTouchLocked = false
                    showUnlockPadlockHint = false
                    hudVisible = true
                    hudInteractionTick++
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = ZuekoIcons.ScreenLock,
                        contentDescription = "Desbloquear pantalla",
                        tint = ZuekoAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Pantalla bloqueada • Toca para desbloquear",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // --- Floating "Siguiente: SxEy" Liquid Glass Card (Final 30s or Ended) ---
        if (!isInPipMode && !isTouchLocked && showNextEpPrompt && hasAnyNextEpisode && !nextEpCancelled) {
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = if (hudVisible) 144.dp else 28.dp)
                    .width(356.dp),
                extraOpacityBoost = 0.48f
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (nextEpCountdown != null) {
                            "Siguiente: $nextEpShortTag en ${nextEpCountdown}s"
                        } else {
                            "Siguiente: $nextEpShortTag"
                        },
                        color = ZuekoCyan,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    if (nextEpTitleText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = nextEpTitleText,
                            color = Color.White,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Siguiente: $nextEpShortTag",
                            accent = true,
                            modifier = Modifier.focusRequester(nextEpFocusRequester),
                            onClick = { triggerPlayNextEpisode() }
                        )
                        GlassButton(
                            text = "Ocultar",
                            onClick = {
                                nextEpCancelled = true
                                showNextEpPrompt = false
                                nextEpCountdown = null
                            }
                        )
                    }
                }
            }
        }

        // --- Liquid Glass Player HUD (Hidden when locked or in PiP) ---
        if (!isInPipMode && !isTouchLocked && hudVisible) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Bar with statusBarsPadding() + displayCutoutPadding() so Back & Title NEVER overlap clock/battery
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.84f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassButton(
                        text = "Atrás",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onClose,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = request.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (request.subtitle.isNotBlank()) {
                            Text(
                                text = request.subtitle,
                                color = ZuekoSky,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Sleep Timer Pill
                    if (sleepRemainingSec > 0) {
                        GlassPanel(
                            shape = RoundedCornerShape(50),
                            extraOpacityBoost = 0.30f,
                            modifier = Modifier.padding(start = 6.dp)
                        ) {
                            Text(
                                text = "⏱ ${sleepRemainingSec / 60}:${"%02d".format(sleepRemainingSec % 60)}",
                                color = ZuekoAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Real Stream Resolution Quality Pill (4K / 1080p / 720p / SD)
                    if (qualityLabel.isNotBlank()) {
                        GlassPanel(
                            shape = RoundedCornerShape(50),
                            extraOpacityBoost = 0.35f,
                            modifier = Modifier.padding(start = 6.dp)
                        ) {
                            Text(
                                text = qualityLabel,
                                color = ZuekoCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Discrete Live Badge
                    if (request.mediaType == MediaType.LIVE) {
                        GlassPanel(
                            shape = RoundedCornerShape(50),
                            extraOpacityBoost = 0.35f,
                            modifier = Modifier.padding(start = 6.dp)
                        ) {
                            Text(
                                text = "● EN VIVO",
                                color = ZuekoEmerald,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Bottom Pro Controls Bar
                GlassPanel(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    extraOpacityBoost = 0.35f
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // VOD / Series Progress Slider with Current / Total Time
                        if (request.mediaType != MediaType.LIVE) {
                            val safeDur = durationMs.coerceAtLeast(1L)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = formatDurationMs(currentPosMs),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Slider(
                                    value = currentPosMs.toFloat().coerceIn(0f, safeDur.toFloat()),
                                    onValueChange = { newPos ->
                                        hudInteractionTick++
                                        if (durationMs > 0L) {
                                            currentPosMs = newPos.toLong()
                                            primaryPlayer.seekTo(currentPosMs)
                                        }
                                    },
                                    valueRange = 0f..safeDur.toFloat(),
                                    enabled = durationMs > 0L,
                                    colors = SliderDefaults.colors(
                                        thumbColor = ZuekoCyan,
                                        activeTrackColor = ZuekoSky,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 10.dp)
                                )
                                Text(
                                    text = if (durationMs > 0L) formatDurationMs(durationMs) else "--:--",
                                    color = ZuekoTextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Action Controls
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassButton(
                                text = if (isPlaying) "Pausar" else "Reproducir",
                                icon = if (isPlaying) ZuekoIcons.Pause else Icons.Default.PlayArrow,
                                accent = true,
                                modifier = Modifier.focusRequester(hudPrimaryFocusRequester),
                                onClick = {
                                    hudInteractionTick++
                                    if (primaryPlayer.isPlaying) primaryPlayer.pause() else primaryPlayer.play()
                                }
                            )

                            // Visual Zapping Side Drawer ("Canales")
                            if (request.liveChannelQueue.isNotEmpty()) {
                                GlassButton(
                                    text = "Canales",
                                    icon = ZuekoIcons.ChannelList,
                                    accent = showChannelDrawer,
                                    onClick = {
                                        hudInteractionTick++
                                        hudVisible = false
                                        showChannelDrawer = true
                                    }
                                )
                            }

                            // VOD / Series Controls: +85s Intro + Playback Speed (0.75x..1.5x)
                            if (request.mediaType != MediaType.LIVE) {
                                GlassButton(
                                    text = "+85s Intro",
                                    icon = ZuekoIcons.FastForward,
                                    onClick = {
                                        hudInteractionTick++
                                        val target = (primaryPlayer.currentPosition + 85_000L)
                                            .coerceAtMost(durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE)
                                        primaryPlayer.seekTo(target)
                                        gestureOverlayText = "⏭ Intro saltada (+85s)"
                                        gestureOverlayTick++
                                    }
                                )
                                GlassButton(
                                    text = "${playbackSpeed}x",
                                    icon = ZuekoIcons.Speed,
                                    onClick = {
                                        hudInteractionTick++
                                        cyclePlaybackSpeed()
                                    }
                                )
                            }

                            if (hasAnyNextEpisode) {
                                GlassButton(
                                    text = "Siguiente: $nextEpShortTag",
                                    icon = ZuekoIcons.Series,
                                    onClick = { triggerPlayNextEpisode() }
                                )
                            }

                            // TV Live Zapping & Multiview
                            if (request.mediaType == MediaType.LIVE) {
                                GlassButton(
                                    text = "Último canal",
                                    icon = ZuekoIcons.RecallChannel,
                                    onClick = {
                                        hudInteractionTick++
                                        onRecallLastChannel()
                                    }
                                )
                                GlassButton(
                                    text = if (isMultiview) "Salir Multivista" else "Multivista",
                                    icon = ZuekoIcons.Multiview,
                                    accent = isMultiview,
                                    onClick = {
                                        hudInteractionTick++
                                        if (!isMultiview) {
                                            isMultiview = true
                                            if (secondChannelReq == null) showSecondChannelPicker = true
                                        } else {
                                            isMultiview = false
                                        }
                                    }
                                )
                                if (isMultiview) {
                                    GlassButton(
                                        text = "Canal 2",
                                        onClick = { showSecondChannelPicker = true }
                                    )
                                }
                            }

                            // Mobile Touch Lock & Quick Screen Rotate
                            if (!isTv) {
                                GlassButton(
                                    text = "Bloquear",
                                    icon = ZuekoIcons.ScreenLock,
                                    onClick = {
                                        isTouchLocked = true
                                        hudVisible = false
                                        showChannelDrawer = false
                                        showUnlockPadlockHint = true
                                        unlockHintTick++
                                    }
                                )
                                GlassButton(
                                    text = "Girar",
                                    icon = ZuekoIcons.ScreenRotate,
                                    onClick = {
                                        hudInteractionTick++
                                        toggleScreenRotation()
                                    }
                                )
                            }

                            // Audio & Subtitles
                            GlassButton(
                                text = "Audio / Sub",
                                icon = ZuekoIcons.Subtitles,
                                onClick = {
                                    hudInteractionTick++
                                    showTracksDialog = true
                                }
                            )

                            // Aspect Ratio
                            GlassButton(
                                text = aspectMode.label,
                                icon = ZuekoIcons.AspectRatio,
                                onClick = {
                                    hudInteractionTick++
                                    aspectMode = aspectMode.next()
                                    gestureOverlayText = "Formato: ${aspectMode.label}"
                                    gestureOverlayTick++
                                }
                            )

                            // Sleep Timer
                            GlassButton(
                                text = "Sleep",
                                icon = ZuekoIcons.SleepTimer,
                                onClick = {
                                    hudInteractionTick++
                                    showSleepDialog = true
                                }
                            )

                            // PiP (Mobile)
                            if (!isTv && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                GlassButton(
                                    text = "PiP",
                                    icon = ZuekoIcons.Pip,
                                    onClick = { enterPipIfSupported() }
                                )
                            }

                            // External Player
                            GlassButton(
                                text = "Externo",
                                icon = ZuekoIcons.ExternalPlayer,
                                onClick = { openInExternalPlayer() }
                            )
                        }
                    }
                }
            }
        }

        // --- Visual Zapping Liquid Glass Side Panel ("Canales" — Opens with Left / OK on TV) ---
        AnimatedVisibility(
            visible = !isInPipMode && !isTouchLocked && showChannelDrawer,
            enter = slideInHorizontally(initialOffsetX = { -it }),
            exit = slideOutHorizontally(targetOffsetX = { -it }),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            VisualZappingSideDrawer(
                channels = request.liveChannelQueue,
                activeStreamKey = request.streamKey,
                onSelectChannel = { chosen ->
                    showChannelDrawer = false
                    onSwitchRequest(chosen.copy(liveChannelQueue = request.liveChannelQueue))
                },
                onOpenHudControls = {
                    showChannelDrawer = false
                    hudVisible = true
                    hudInteractionTick++
                },
                onCloseDrawer = { showChannelDrawer = false }
            )
        }
    }

    if (showTracksDialog) {
        TrackSelectorDialog(
            player = primaryPlayer,
            subtitleSize = subtitleSize,
            subtitleColor = subtitleColor,
            subtitleBg = subtitleBg,
            onUpdateSubtitleStyle = onUpdateSubtitleStyle,
            onDismiss = { showTracksDialog = false }
        )
    }

    if (showSleepDialog) {
        SleepTimerDialog(
            currentSeconds = sleepRemainingSec,
            onSelectMinutes = { mins ->
                sleepRemainingSec = mins * 60
                showSleepDialog = false
            },
            onDismiss = { showSleepDialog = false }
        )
    }

    if (showSecondChannelPicker) {
        SecondChannelPickerDialog(
            channels = request.liveChannelQueue,
            onSelect = { chosen ->
                secondChannelReq = chosen
                isMultiview = true
                showSecondChannelPicker = false
            },
            onDismiss = { showSecondChannelPicker = false }
        )
    }
}

@Composable
private fun VisualZappingSideDrawer(
    channels: List<PlaybackRequest>,
    activeStreamKey: String,
    onSelectChannel: (PlaybackRequest) -> Unit,
    onOpenHudControls: () -> Unit,
    onCloseDrawer: () -> Unit
) {
    val activeIdx = remember(channels, activeStreamKey) {
        channels.indexOfFirst { it.streamKey == activeStreamKey }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (activeIdx - 2).coerceAtLeast(0)
    )
    val activeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(activeIdx) {
        delay(80L)
        runCatching { activeFocusRequester.requestFocus() }
    }

    GlassPanel(
        modifier = Modifier
            .fillMaxHeight()
            .width(340.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(10.dp)
            .onKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionRight) {
                    onCloseDrawer()
                    true
                } else {
                    false
                }
            },
        shape = RoundedCornerShape(22.dp),
        extraOpacityBoost = 0.58f
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Canales (${channels.size})",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "↑↓ Elegir • OK Ver • ▶ Cerrar",
                        color = ZuekoCyan,
                        fontSize = 11.sp
                    )
                }
                GlassButton(
                    text = "Controles",
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    onClick = onOpenHudControls
                )
                Spacer(Modifier.width(6.dp))
                GlassIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Cerrar",
                    onClick = onCloseDrawer,
                    buttonSize = 32.dp,
                    iconSize = 16.dp
                )
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(channels, key = { it.streamKey }) { ch ->
                    val isCurrent = ch.streamKey == activeStreamKey
                    val itemMod = if (isCurrent) {
                        Modifier.fillMaxWidth().focusRequester(activeFocusRequester)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                    GlassFocusableCard(
                        onClick = { onSelectChannel(ch) },
                        selected = isCurrent,
                        focusScale = 1.02f,
                        shape = RoundedCornerShape(12.dp),
                        modifier = itemMod
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MediaArtwork(
                                imageUrl = ch.logoUrl,
                                title = ch.title,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ch.title,
                                    color = if (isCurrent) ZuekoCyan else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ch.subtitle.isNotBlank()) {
                                    Text(
                                        text = if (isCurrent) "● Reproduciendo • ${ch.subtitle}" else ch.subtitle,
                                        color = if (isCurrent) ZuekoEmerald else ZuekoTextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ExoSurfaceBox(
    player: ExoPlayer,
    aspectMode: AspectRatioMode,
    subtitleSize: SubtitleSizeOption = SubtitleSizeOption.NORMAL,
    subtitleColor: SubtitleColorOption = SubtitleColorOption.WHITE,
    subtitleBg: SubtitleBgOption = SubtitleBgOption.DARK,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val frameModifier = when (aspectMode) {
            AspectRatioMode.RATIO_16_9 -> Modifier.aspectRatio(16f / 9f)
            AspectRatioMode.RATIO_4_3 -> Modifier.aspectRatio(4f / 3f)
            else -> Modifier.fillMaxSize()
        }

        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.zueko_exoplayer_surface, null) as PlayerView).apply {
                    useController = false
                    keepScreenOn = true
                    isFocusable = false
                    isFocusableInTouchMode = false
                    this.player = player
                }
            },
            update = { view ->
                view.player = player
                view.resizeMode = when (aspectMode) {
                    AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectRatioMode.RATIO_16_9, AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
                view.subtitleView?.apply {
                    val fgColor = if (subtitleColor == SubtitleColorOption.YELLOW) {
                        android.graphics.Color.YELLOW
                    } else {
                        android.graphics.Color.WHITE
                    }
                    val bgColor = if (subtitleBg == SubtitleBgOption.DARK) {
                        android.graphics.Color.argb(185, 0, 0, 0)
                    } else {
                        android.graphics.Color.TRANSPARENT
                    }
                    setStyle(
                        CaptionStyleCompat(
                            fgColor,
                            bgColor,
                            android.graphics.Color.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                            android.graphics.Color.BLACK,
                            Typeface.DEFAULT_BOLD
                        )
                    )
                    setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleSize.sizeSp)
                }
            },
            modifier = frameModifier
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MultiviewSlot(
    title: String,
    player: ExoPlayer?,
    isActiveAudio: Boolean,
    onSelectAudio: () -> Unit,
    onChangeChannel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val borderColor = if (isActiveAudio) ZuekoCyan else Color.White.copy(alpha = 0.22f)

    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF090D1A))
            .border(width = if (isActiveAudio) 2.5.dp else 1.dp, color = borderColor, shape = shape)
            .clickable { onSelectAudio() },
        contentAlignment = Alignment.Center
    ) {
        if (player != null) {
            ExoSurfaceBox(
                player = player,
                aspectMode = AspectRatioMode.FIT,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = "Toca para elegir el 2° canal en vivo",
                color = ZuekoTextSecondary,
                fontSize = 14.sp
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isActiveAudio) "🔊 $title" else "🔇 $title",
                color = if (isActiveAudio) ZuekoCyan else Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (onChangeChannel != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ZuekoViolet.copy(alpha = 0.80f))
                    .clickable { onChangeChannel() }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("Cambiar", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
private fun TrackSelectorDialog(
    player: ExoPlayer,
    subtitleSize: SubtitleSizeOption,
    subtitleColor: SubtitleColorOption,
    subtitleBg: SubtitleBgOption,
    onUpdateSubtitleStyle: (SubtitleSizeOption?, SubtitleColorOption?, SubtitleBgOption?) -> Unit,
    onDismiss: () -> Unit
) {
    val tracks: Tracks = player.currentTracks
    val audioChoices = remember(tracks) { extractTrackChoices(tracks, C.TRACK_TYPE_AUDIO) }
    val textChoices = remember(tracks) { extractTrackChoices(tracks, C.TRACK_TYPE_TEXT) }

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.60f, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Pistas de Audio y Subtítulos", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                Spacer(Modifier.height(12.dp))

                // Quick Subtitle Style Customization (Size, Color, Background)
                Text("Estilo de subtítulos", color = ZuekoCyan, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubtitleSizeOption.entries.forEach { opt ->
                        GlassFilterChip(
                            label = opt.label,
                            selected = subtitleSize == opt,
                            onClick = { onUpdateSubtitleStyle(opt, null, null) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubtitleColorOption.entries.forEach { opt ->
                        GlassFilterChip(
                            label = "Texto ${opt.label}",
                            selected = subtitleColor == opt,
                            onClick = { onUpdateSubtitleStyle(null, opt, null) }
                        )
                    }
                    SubtitleBgOption.entries.forEach { opt ->
                        GlassFilterChip(
                            label = "Fondo ${opt.label}",
                            selected = subtitleBg == opt,
                            onClick = { onUpdateSubtitleStyle(null, null, opt) }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Audio", color = ZuekoCyan, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                if (audioChoices.isEmpty()) {
                    Text("Pista predeterminada única", color = ZuekoTextSecondary, fontSize = 13.sp)
                } else {
                    audioChoices.forEach { choice ->
                        GlassFocusableCard(
                            onClick = {
                                val group = tracks.groups[choice.groupIndex].mediaTrackGroup
                                player.trackSelectionParameters = player.trackSelectionParameters
                                    .buildUpon()
                                    .setOverrideForType(TrackSelectionOverride(group, choice.trackIndex))
                                    .build()
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        ) {
                            Text(choice.label, modifier = Modifier.padding(12.dp), color = Color.White, fontSize = 13.sp)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Subtítulos (Internos y de Add-ons VOD)", color = ZuekoCyan, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                GlassFocusableCard(
                    onClick = {
                        player.trackSelectionParameters = player.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .build()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) {
                    Text("Desactivar subtítulos", modifier = Modifier.padding(12.dp), color = ZuekoTextSecondary, fontSize = 13.sp)
                }
                textChoices.forEach { choice ->
                    GlassFocusableCard(
                        onClick = {
                            val group = tracks.groups[choice.groupIndex].mediaTrackGroup
                            player.trackSelectionParameters = player.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                .setOverrideForType(TrackSelectionOverride(group, choice.trackIndex))
                                .build()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        Text(choice.label, modifier = Modifier.padding(12.dp), color = Color.White, fontSize = 13.sp)
                    }
                }

                Spacer(Modifier.height(14.dp))
                GlassButton(text = "Cerrar", onClick = onDismiss, modifier = Modifier.align(Alignment.End))
            }
        }
    }
}

@OptIn(UnstableApi::class)
private fun extractTrackChoices(tracks: Tracks, trackType: Int): List<TrackChoice> {
    val result = ArrayList<TrackChoice>()
    tracks.groups.forEachIndexed { gIdx, group ->
        if (group.type == trackType) {
            for (tIdx in 0 until group.length) {
                val fmt = group.getTrackFormat(tIdx)
                val lang = fmt.language?.uppercase().orEmpty()
                val label = listOfNotNull(
                    fmt.label,
                    lang.takeIf { it.isNotBlank() },
                    fmt.sampleMimeType?.substringAfter('/')
                ).joinToString(" • ").ifBlank { "Pista ${result.size + 1}" }
                val activeMark = if (group.isTrackSelected(tIdx)) " ✓" else ""
                result.add(TrackChoice("$label$activeMark", gIdx, tIdx))
            }
        }
    }
    return result
}

@Composable
private fun SleepTimerDialog(
    currentSeconds: Int,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(0 to "Desactivado", 15 to "15 minutos", 30 to "30 minutos", 45 to "45 minutos", 60 to "60 minutos", 90 to "90 minutos")
    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.55f, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Temporizador de Apagado (Sleep Timer)", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                if (currentSeconds > 0) {
                    Text(
                        "Restante: ${currentSeconds / 60} min ${currentSeconds % 60} s",
                        color = ZuekoAmber,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                options.forEach { (mins, label) ->
                    GlassFocusableCard(
                        onClick = { onSelectMinutes(mins) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(label, modifier = Modifier.padding(12.dp), color = Color.White, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondChannelPickerDialog(
    channels: List<PlaybackRequest>,
    onSelect: (PlaybackRequest) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.58f, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Elegir 2° Canal para Multivista", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                Spacer(Modifier.height(10.dp))
                if (channels.isEmpty()) {
                    Text("No hay otros canales en la lista actual.", color = ZuekoTextSecondary)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(channels, key = { it.streamKey }) { ch ->
                            GlassFocusableCard(
                                onClick = { onSelect(ch) },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(ch.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    if (ch.subtitle.isNotBlank()) {
                                        Text(ch.subtitle, color = ZuekoTextSecondary, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                GlassButton(text = "Cerrar", onClick = onDismiss, modifier = Modifier.align(Alignment.End))
            }
        }
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0) {
        "%d:%02d:%02d".format(hrs, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
}
