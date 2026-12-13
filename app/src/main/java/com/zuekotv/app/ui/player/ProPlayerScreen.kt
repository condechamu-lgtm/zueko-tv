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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.horizontalScroll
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
import android.media.audiofx.LoudnessEnhancer
import android.util.TypedValue
import android.view.LayoutInflater
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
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
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ClippingMediaSource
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
import androidx.media3.ui.SubtitleView
import coil.imageLoader
import com.zuekotv.app.R
import com.zuekotv.app.data.model.AspectRatioMode
import com.zuekotv.app.data.model.BufferProfile
import com.zuekotv.app.data.model.ExternalSubtitleTrack
import com.zuekotv.app.data.model.LivePlayerMonitorMetrics
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.PlaybackRequest
import com.zuekotv.app.data.model.PreferredAudioLang
import com.zuekotv.app.data.model.PreferredSubtitleLang
import com.zuekotv.app.data.model.SubtitleBgOption
import com.zuekotv.app.data.model.SubtitleColorOption
import com.zuekotv.app.data.model.SubtitleSizeOption
import com.zuekotv.app.data.model.TorrentSessionState
import com.zuekotv.app.data.model.TorrentStreamPhase
import com.zuekotv.app.data.model.VodDetailedMeta
import com.zuekotv.app.data.model.VodEpisodeInfo
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.SaturnOledScreensaverOverlay
import com.zuekotv.app.ui.components.SaturnOrbitLoader
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalDynamicAccentColor
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.util.StreamPlayerHttp
import com.zuekotv.app.util.SystemStorageAndMonitorHelper
import com.zuekotv.app.data.live.ColombiaTvEngine
import com.zuekotv.app.data.live.LiveGuideTab
import android.net.TrafficStats
import android.os.Process
import com.zuekotv.app.util.LiveNetworkBufferChipState
import com.zuekotv.app.util.PlaybackMemoryPolicy
import com.zuekotv.app.util.ResolvedPlaybackMemory
import com.zuekotv.app.util.SeriesPlaybackAutomationHelper
import com.zuekotv.app.util.SubtitleSyncHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.runtime.rememberCoroutineScope

private data class TrackChoice(
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int
)

/** v1.3.0 memory: (label, language) of the currently selected track of [type], or blanks. */
@OptIn(UnstableApi::class)
private fun selectedTrackIdentity(tracks: Tracks, type: Int): Pair<String, String> = runCatching {
    for (g in tracks.groups) {
        if (g.type != type) continue
        for (i in 0 until g.length) {
            if (g.isTrackSelected(i)) {
                val f = g.getTrackFormat(i)
                return@runCatching f.label.orEmpty() to f.language.orEmpty()
            }
        }
    }
    "" to ""
}.getOrDefault("" to "")

/** v1.3.0 memory: re-selects a remembered track (exact label first, then language). True when settled. */
@OptIn(UnstableApi::class)
private fun applyRememberedTrack(player: ExoPlayer, type: Int, label: String, lang: String): Boolean = runCatching {
    if (label.isBlank() && lang.isBlank()) return@runCatching true
    var best: Pair<Tracks.Group, Int>? = null
    for (g in player.currentTracks.groups) {
        if (g.type != type || !g.isSupported) continue
        for (i in 0 until g.length) {
            if (!g.isTrackSupported(i)) continue
            val f = g.getTrackFormat(i)
            if (label.isNotBlank() && f.label == label && (lang.isBlank() || f.language.orEmpty() == lang)) {
                best = g to i
                break
            }
            if (best == null && lang.isNotBlank() && f.language.orEmpty().equals(lang, ignoreCase = true)) {
                best = g to i
            }
        }
    }
    val (group, idx) = best ?: return@runCatching false
    if (group.isTrackSelected(idx)) return@runCatching true
    player.trackSelectionParameters = player.trackSelectionParameters
        .buildUpon()
        .setTrackTypeDisabled(type, false)
        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, idx))
        .build()
    true
}.getOrDefault(false)

@OptIn(UnstableApi::class)
private fun createSecondaryMultiviewExoPlayer(
    context: Context,
    request: PlaybackRequest,
    bufferProfile: BufferProfile,
    preferredAudioLang: PreferredAudioLang
): ExoPlayer {
    return MainPlayerController.buildNewExoPlayer(context, bufferProfile).apply {
        runCatching {
            MainPlayerController.applyDefaultTrackPreferences(
                player = this,
                preferredAudioLang = preferredAudioLang,
                preferredSubtitleLang = PreferredSubtitleLang.DISABLED,
                clearOverrides = true
            )
            setMediaSource(MainPlayerController.buildSafeIptvMediaSource(context, request, SourceFallbackStage.AUTO))
            playWhenReady = true
            prepare()
        }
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
    torrentState: TorrentSessionState,
    playerController: MainPlayerController? = null,
    bufferProfile: BufferProfile = BufferProfile.TURBO_INSTANT,
    preferredAudioLang: PreferredAudioLang = PreferredAudioLang.LATINO_ES,
    preferredSubtitleLang: PreferredSubtitleLang = PreferredSubtitleLang.SPANISH,
    isGroqReady: Boolean = false,
    voiceBoostEnabled: Boolean,
    onToggleVoiceBoost: (Boolean) -> Unit,
    subtitleSize: SubtitleSizeOption,
    subtitleColor: SubtitleColorOption,
    subtitleBg: SubtitleBgOption,
    onUpdateSubtitleStyle: (SubtitleSizeOption?, SubtitleColorOption?, SubtitleBgOption?) -> Unit,
    isInPipMode: Boolean,
    onClose: () -> Unit,
    onSwitchRequest: (PlaybackRequest) -> Unit,
    onTryNextStreamFromQueue: (() -> Unit)? = null,
    onSelectStreamIndexFromQueue: ((Int) -> Unit)? = null,
    onSelectBestUrlAiInPlayer: (() -> Unit)? = null,
    onAutoRescueStream: (() -> Unit)? = null,
    onTranslateSubtitleToSpanish: (suspend (ExternalSubtitleTrack, Long, (ExternalSubtitleTrack) -> Unit, (Int, Int) -> Unit) -> Result<ExternalSubtitleTrack>)? = null,
    onExplainErrorWithAi: ((String, String) -> Unit)? = null,
    onPlayNextVodEpisode: (VodDetailedMeta, VodEpisodeInfo) -> Unit,
    onRecallLastChannel: () -> Unit,
    onMarkDeadChannel: (String) -> Unit,
    onSaveProgress: (PlaybackRequest, Long, Long, Boolean) -> Unit,
    // --- v1.3.0 / v1.3.1 PRO hooks (all optional) ---
    isMiniView: Boolean = false,
    onToggleMiniView: (Boolean) -> Unit = {},
    onBrowseFromMini: () -> Unit = {},
    guideTabsProvider: (() -> List<LiveGuideTab>)? = null,
    onPlayFromGuide: ((PlaybackRequest, List<PlaybackRequest>) -> Unit)? = null,
    onPrefetchNextEpisode: ((VodDetailedMeta, VodEpisodeInfo) -> Unit)? = null,
    loadPlaybackMemory: (suspend (PlaybackRequest) -> ResolvedPlaybackMemory?)? = null,
    onSavePlaybackMemory: ((PlaybackMemorySnapshot) -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity
    val isTv = LocalIsTvDevice.current
    val config = LocalConfiguration.current
    val isLandscape = config.screenWidthDp >= config.screenHeightDp
    val hasNextStreamInQueue = request.streamQueue.size > 1 && request.activeStreamIndex + 1 < request.streamQueue.size
    val playerScope = rememberCoroutineScope()
    var isProgressiveSubTranslating by remember(request.streamKey) { mutableStateOf(false) }
    var progressiveSubStatusText by remember(request.streamKey) { mutableStateOf("") }

    // Single MainThread ExoPlayer controller (shared from MainViewModel or local fallback; always released on unmount)
    val effectiveController = remember(playerController) {
        playerController ?: MainPlayerController(context.applicationContext)
    }
    DisposableEffect(effectiveController) {
        onDispose {
            effectiveController.release()
        }
    }

    // Immediately free Coil poster bitmaps from RAM upon entering fullscreen player
    LaunchedEffect(isMiniView) {
        if (!isMiniView) {
            runCatching { context.imageLoader.memoryCache?.clear() }
        }
    }

    // Native Sequential Torrent Pre-Buffer Screen before instantiating ExoPlayer
    if (request.isTorrentStream && (torrentState.phase != TorrentStreamPhase.STREAMING || torrentState.localStreamUrl.isBlank())) {
        LaunchedEffect(request.streamKey, request.activeStreamIndex) {
            effectiveController.stopForPrebuffer()
        }
        TorrentPrebufferOverlayScreen(
            request = request,
            state = torrentState,
            hasNextStreamInQueue = hasNextStreamInQueue,
            isGroqReady = isGroqReady,
            onTryNextStream = onTryNextStreamFromQueue,
            onExplainErrorWithAi = onExplainErrorWithAi,
            onCancel = onClose
        )
        return
    }

    var activeExternalSubtitles by remember(request.streamKey, request.activeStreamIndex) {
        mutableStateOf(request.externalSubtitles)
    }

    val effectivePlayRequest = remember(request, torrentState.localStreamUrl, activeExternalSubtitles) {
        val withSubs = request.copy(externalSubtitles = activeExternalSubtitles)
        if (request.isTorrentStream && torrentState.localStreamUrl.isNotBlank()) {
            withSubs.copy(streamUrl = torrentState.localStreamUrl)
        } else {
            withSubs
        }
    }

    var hudVisible by remember(request.streamKey) {
        mutableStateOf(!(isTv && request.mediaType == MediaType.LIVE))
    }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    val rootFocusRequester = remember { FocusRequester() }
    val hudPrimaryFocusRequester = remember { FocusRequester() }
    val nextEpFocusRequester = remember { FocusRequester() }
    val skipIntroFocusRequester = remember { FocusRequester() }

    // Playback, Quality, Audio Boost & Subtitle Sync States
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(request.startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var reconnectAttempt by remember(request.streamKey) { mutableIntStateOf(0) }
    var lastTechnicalReason by remember(request.streamKey) { mutableStateOf("") }
    var fatalStreamError by remember(request.streamKey) { mutableStateOf<String?>(null) }
    var qualityLabel by remember(request.streamKey) { mutableStateOf("") }
    var activeAudioSessionId by remember(request.streamKey) { mutableIntStateOf(C.AUDIO_SESSION_ID_UNSET) }
    var subtitleSyncOffsetMs by remember(request.streamKey) { mutableLongStateOf(0L) }
    var rawPlayerCues by remember(request.streamKey) { mutableStateOf<List<Cue>>(emptyList()) }
    var delayedSubtitleCues by remember(request.streamKey) { mutableStateOf<List<Cue>>(emptyList()) }
    var skipIntroDismissed by remember(request.streamKey) { mutableStateOf(false) }

    // Pro Controls State
    var aspectMode by remember { mutableStateOf(AspectRatioMode.FIT) }
    var playbackSpeed by remember(request.streamKey) { mutableFloatStateOf(1.0f) }
    var showTracksDialog by remember { mutableStateOf(false) }
    var showSourcesDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }
    var sleepStopAtEnd by remember { mutableStateOf(false) }
    var audioOnlySaturnMode by remember(request.streamKey) { mutableStateOf(false) }

    LaunchedEffect(effectiveController, audioOnlySaturnMode) {
        effectiveController.audioOnlyBackgroundKeepAlive = audioOnlySaturnMode
    }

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

    // Discreet Live Network & Buffer Corner Chip + Technical Monitor (0% overhead when closed)
    var showNetworkBufferChip by remember { mutableStateOf(false) }
    var networkBufferChipState by remember { mutableStateOf(LiveNetworkBufferChipState()) }
    var showLiveMonitor by remember { mutableStateOf(false) }
    var pinLiveMonitor by remember { mutableStateOf(false) }
    var liveMonitorMetrics by remember { mutableStateOf(LivePlayerMonitorMetrics()) }

    // >8s Stall Detector & Auto-Rescate Anti-Cortes
    var stalledSeconds by remember(request.streamKey, request.activeStreamIndex) { mutableIntStateOf(0) }
    var hasRenderedVideoOnce by remember(request.streamKey, request.activeStreamIndex) { mutableStateOf(false) }
    var autoRescueTriggered by remember(request.streamKey, request.activeStreamIndex) { mutableStateOf(false) }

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

    // v1.4.0 Anti-Crash: Pure ExoPlayer instance lookup in composition (ZERO prepare/stop side effects mid-composition);
    // MediaSource configuration executes strictly inside LaunchedEffect on Dispatchers.Main.immediate.
    val primaryPlayer = remember(effectiveController, bufferProfile) {
        effectiveController.getOrCreatePlayer(bufferProfile)
    }
    LaunchedEffect(
        primaryPlayer,
        effectivePlayRequest.streamKey,
        effectivePlayRequest.streamUrl,
        effectivePlayRequest.activeStreamIndex,
        effectivePlayRequest.externalSubtitles,
        preferredAudioLang,
        preferredSubtitleLang
    ) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
            effectiveController.configureIfChanged(
                player = primaryPlayer,
                request = effectivePlayRequest,
                preferredAudioLang = preferredAudioLang,
                preferredSubtitleLang = preferredSubtitleLang
            )
        }
    }

    val secondaryPlayer = remember(isMultiview, isMiniView, secondChannelReq?.streamKey, bufferProfile) {
        val sec = secondChannelReq
        if (isMultiview && !isMiniView && sec != null) {
            createSecondaryMultiviewExoPlayer(
                context = context,
                request = sec,
                bufferProfile = bufferProfile,
                preferredAudioLang = preferredAudioLang
            )
        } else null
    }

    // --- v1.4.0 Full playback memory (Room v7, strictly isolated on Dispatchers.IO + runCatching) ---
    val memoryEnabled = request.mediaType != MediaType.LIVE && !request.isMultiSignalLive
    var nextEpPrefetchFired by remember(request.streamKey) { mutableStateOf(false) }
    var memoryReadyToSave by remember(request.streamKey) { mutableStateOf(false) }

    fun persistPlaybackMemory() {
        if (!memoryEnabled || !memoryReadyToSave) return
        val save = onSavePlaybackMemory ?: return
        runCatching {
            if (!effectiveController.isCurrentActivePlayer(primaryPlayer)) return
            val pos = primaryPlayer.currentPosition
            if (pos <= 0L) return
            val tracks = primaryPlayer.currentTracks
            val (audioLabel, audioLang) = selectedTrackIdentity(tracks, C.TRACK_TYPE_AUDIO)
            val (subLabel, subLang) = selectedTrackIdentity(tracks, C.TRACK_TYPE_TEXT)
            save(
                PlaybackMemorySnapshot(
                    request = request,
                    positionMs = pos,
                    durationMs = primaryPlayer.duration.coerceAtLeast(0L),
                    audioTrackLabel = audioLabel,
                    audioLang = audioLang,
                    subtitleLabel = subLabel,
                    subtitleLang = subLang,
                    subtitleOffsetMs = subtitleSyncOffsetMs
                )
            )
        }
    }

    LaunchedEffect(primaryPlayer, request.streamKey, memoryEnabled) {
        if (!memoryEnabled) return@LaunchedEffect
        runCatching {
            val loader = loadPlaybackMemory
            val mem = if (loader != null) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { loader(request) }.getOrNull()
                }
            } else null
            if (mem != null && effectiveController.isCurrentActivePlayer(primaryPlayer)) {
                if (mem.subtitleOffsetMs != 0L && subtitleSyncOffsetMs == 0L) {
                    subtitleSyncOffsetMs = mem.subtitleOffsetMs.coerceIn(-15_000L, 15_000L)
                }
                if (request.startPositionMs <= 0L && mem.resumePositionMs > 0L && primaryPlayer.currentPosition < 5_000L) {
                    runCatching { primaryPlayer.seekTo(mem.resumePositionMs) }
                }
                // Tracks appear progressively (embedded first, external subs later): retry cheaply for ~20 s.
                var audioDone = false
                var subDone = false
                for (attempt in 0 until 40) {
                    if (!effectiveController.isCurrentActivePlayer(primaryPlayer)) break
                    if (!primaryPlayer.currentTracks.isEmpty) {
                        if (!audioDone) audioDone = applyRememberedTrack(primaryPlayer, C.TRACK_TYPE_AUDIO, mem.audioTrackLabel, mem.audioLang)
                        if (!subDone) subDone = applyRememberedTrack(primaryPlayer, C.TRACK_TYPE_TEXT, mem.subtitleLabel, mem.subtitleLang)
                    }
                    if (audioDone && subDone) break
                    delay(500L)
                }
            }
        }.onFailure { err ->
            if (err is kotlinx.coroutines.CancellationException) throw err
        }
        memoryReadyToSave = true
    }

    // Save right after the user changes tracks (dialog closed) or nudges the subtitle sync.
    LaunchedEffect(showTracksDialog, subtitleSyncOffsetMs, memoryReadyToSave) {
        if (!memoryEnabled || showTracksDialog || !memoryReadyToSave) return@LaunchedEffect
        delay(1_500L)
        persistPlaybackMemory()
    }

    val isNetworkChipVisible = !isMiniView && !isInPipMode && showNetworkBufferChip

    LaunchedEffect(isNetworkChipVisible, primaryPlayer, request.isTorrentStream) {
        if (!isNetworkChipVisible) return@LaunchedEffect
        val uid = Process.myUid()
        var prevRxBytes = runCatching { TrafficStats.getUidRxBytes(uid) }.getOrDefault(-1L)
        var prevSampleElapsedMs = android.os.SystemClock.elapsedRealtime()
        while (true) {
            runCatching {
                if (effectiveController.isCurrentActivePlayer(primaryPlayer)) {
                    val nowMs = android.os.SystemClock.elapsedRealtime()
                    val curRxBytes = runCatching { TrafficStats.getUidRxBytes(uid) }.getOrDefault(-1L)
                    val elapsedSec = ((nowMs - prevSampleElapsedMs).coerceAtLeast(250L)) / 1000.0
                    val uidRate = if (prevRxBytes >= 0L && curRxBytes >= prevRxBytes) {
                        ((curRxBytes - prevRxBytes) / elapsedSec).toLong()
                    } else 0L
                    prevRxBytes = curRxBytes
                    prevSampleElapsedMs = nowMs

                    val p2pRate = if (request.isTorrentStream) torrentState.downloadSpeedBytesPerSec else 0L
                    val effectiveRate = maxOf(uidRate, p2pRate)
                    val bufAheadMs = (primaryPlayer.bufferedPosition - primaryPlayer.currentPosition).coerceAtLeast(0L)
                    val vFmt = primaryPlayer.videoFormat
                    val vWidth = vFmt?.width?.takeIf { it > 0 } ?: primaryPlayer.videoSize.width
                    val vHeight = vFmt?.height?.takeIf { it > 0 } ?: primaryPlayer.videoSize.height
                    val bufferingNow = primaryPlayer.playbackState == Player.STATE_BUFFERING

                    networkBufferChipState = LiveNetworkBufferChipState(
                        downloadBytesPerSec = effectiveRate,
                        videoWidth = vWidth,
                        videoHeight = vHeight,
                        bufferAheadMs = bufAheadMs,
                        isBuffering = bufferingNow
                    )
                }
            }
            delay(1_000L)
        }
    }

    val isMonitorCurrentlyVisible = !isMiniView && !isInPipMode && !isTouchLocked && showLiveMonitor && (hudVisible || pinLiveMonitor)

    LaunchedEffect(isMonitorCurrentlyVisible, primaryPlayer) {
        if (!isMonitorCurrentlyVisible) return@LaunchedEffect
        while (true) {
            runCatching {
                if (effectiveController.isCurrentActivePlayer(primaryPlayer)) {
                    val bufAheadMs = (primaryPlayer.bufferedPosition - primaryPlayer.currentPosition).coerceAtLeast(0L)
                    val vFmt = primaryPlayer.videoFormat
                    val aFmt = primaryPlayer.audioFormat
                    val vWidth = vFmt?.width?.takeIf { it > 0 } ?: primaryPlayer.videoSize.width
                    val vHeight = vFmt?.height?.takeIf { it > 0 } ?: primaryPlayer.videoSize.height
                    val vFps = vFmt?.frameRate ?: 0f
                    liveMonitorMetrics = SystemStorageAndMonitorHelper.sampleLivePlayerMetrics(
                        context = context,
                        bufferAheadMs = bufAheadMs,
                        videoWidth = vWidth,
                        videoHeight = vHeight,
                        frameRate = vFps,
                        videoMime = vFmt?.sampleMimeType,
                        audioMime = aFmt?.sampleMimeType,
                        audioChannels = aFmt?.channelCount ?: 0
                    )
                }
            }
            delay(2_000L)
        }
    }

    LaunchedEffect(
        isBuffering,
        hasRenderedVideoOnce,
        reconnectAttempt,
        request.isTorrentStream,
        torrentState.downloadSpeedBytesPerSec,
        fatalStreamError
    ) {
        if (fatalStreamError != null) {
            stalledSeconds = 16
            if (!autoRescueTriggered) {
                if (hasNextStreamInQueue && onTryNextStreamFromQueue != null) {
                    autoRescueTriggered = true
                    if (!request.isMultiSignalLive) gestureOverlayText = "⚡ Auto-Rescate IA: cambiando a siguiente mejor fuente..."
                    if (!request.isMultiSignalLive) gestureOverlayTick++
                    runCatching { onTryNextStreamFromQueue() }
                } else if (request.mediaType == MediaType.LIVE && onAutoRescueStream != null) {
                    autoRescueTriggered = true
                    if (!request.isMultiSignalLive) gestureOverlayText = "⚡ Auto-Rescate IA: conmutando espejo en vivo..."
                    if (!request.isMultiSignalLive) gestureOverlayTick++
                    runCatching { onAutoRescueStream() }
                }
            }
            return@LaunchedEffect
        }
        val stalledNow = isBuffering && (
            hasRenderedVideoOnce ||
                reconnectAttempt >= 1 ||
                (request.isTorrentStream && torrentState.downloadSpeedBytesPerSec < 8_192L)
            )
        if (!stalledNow) {
            stalledSeconds = 0
        } else {
            while (true) {
                delay(1_000L)
                stalledSeconds += 1
                if (stalledSeconds >= 9 && !autoRescueTriggered) {
                    if (hasNextStreamInQueue && onTryNextStreamFromQueue != null) {
                        autoRescueTriggered = true
                        if (!request.isMultiSignalLive) gestureOverlayText = "⚡ Auto-Rescate IA (>8s búfer): cambiando a siguiente fuente..."
                        if (!request.isMultiSignalLive) gestureOverlayTick++
                        runCatching { onTryNextStreamFromQueue() }
                        break
                    } else if (request.mediaType == MediaType.LIVE && onAutoRescueStream != null) {
                        autoRescueTriggered = true
                        if (!request.isMultiSignalLive) gestureOverlayText = "⚡ Auto-Rescate IA (>8s corte): conmutando espejo M3U..."
                        if (!request.isMultiSignalLive) gestureOverlayTick++
                        runCatching { onAutoRescueStream() }
                        break
                    }
                }
            }
        }
    }

    // v1.3.0 Silent multi-signal failover (TV Colombia): if the current "Señal N" has not rendered a first
    // frame within `silentFailoverMs` (5 s), jump to the next backup signal of the SAME channel with no
    // overlay or toast.
    LaunchedEffect(request.streamKey, request.activeStreamIndex, request.isMultiSignalLive) {
        if (!request.isMultiSignalLive || request.silentFailoverMs <= 0L) return@LaunchedEffect
        val startedAt = android.os.SystemClock.elapsedRealtime()
        delay(request.silentFailoverMs)
        val elapsed = android.os.SystemClock.elapsedRealtime() - startedAt
        if (!autoRescueTriggered &&
            ColombiaTvEngine.shouldSilentlyFailover(request, elapsed, hasRenderedVideoOnce)
        ) {
            autoRescueTriggered = true
            runCatching { onTryNextStreamFromQueue?.invoke() }
        }
    }

    // Real Immersive Fullscreen Mode + Keep Screen On + Orientation Restore (restores bars while in Mini-Vista)
    DisposableEffect(activity, view, isMiniView) {
        val win = activity?.window
        win?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val insetsController = if (win != null) WindowCompat.getInsetsController(win, view) else null
        if (!isMiniView) {
            insetsController?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            win?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            if (!isTv) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Re-hide system bars whenever HUD hides in fullscreen
    LaunchedEffect(hudVisible, isTouchLocked, isMiniView) {
        if (!isMiniView && (!hudVisible || isTouchLocked)) {
            activity?.window?.let { win ->
                WindowCompat.getInsetsController(win, view)
                    .hide(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Sync Audio Focus between Multiview Slots (and restore unmuted volume when returning from Mini-Vista to fullscreen)
    LaunchedEffect(primaryPlayer, secondaryPlayer, isMultiview, activeAudioSlot, isMiniView) {
        runCatching {
            if (!effectiveController.isCurrentActivePlayer(primaryPlayer)) return@runCatching
            if (!isMultiview || secondaryPlayer == null) {
                if (!isMiniView) primaryPlayer.volume = 1f
            } else {
                primaryPlayer.volume = if (activeAudioSlot == 0) 1f else 0f
                secondaryPlayer.volume = if (activeAudioSlot == 1) 1f else 0f
            }
        }
    }

    DisposableEffect(secondaryPlayer) {
        onDispose { runCatching { secondaryPlayer?.release() } }
    }

    // Primary Player Listener + Quality Detection + Audio Session + Subtitle Cues + Error Diagnostics
    DisposableEffect(primaryPlayer, request.streamKey, request.activeStreamIndex) {
        runCatching {
            activeAudioSessionId = primaryPlayer.audioSessionId
            isPlaying = primaryPlayer.isPlaying
            isBuffering = primaryPlayer.playbackState == Player.STATE_BUFFERING
        }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                activeAudioSessionId = audioSessionId
            }

            override fun onCues(cueGroup: CueGroup) {
                rawPlayerCues = cueGroup.cues
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                qualityLabel = resolutionLabelFromVideoSize(videoSize)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                runCatching {
                    isBuffering = playbackState == Player.STATE_BUFFERING
                    if (playbackState == Player.STATE_READY) {
                        hasRenderedVideoOnce = true
                        reconnectAttempt = 0
                        lastTechnicalReason = ""
                        fatalStreamError = null
                        durationMs = primaryPlayer.duration.coerceAtLeast(0L)
                        qualityLabel = resolutionLabelFromVideoSize(primaryPlayer.videoSize)
                        if (primaryPlayer.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                            activeAudioSessionId = primaryPlayer.audioSessionId
                        }
                    }
                    if (playbackState == Player.STATE_ENDED) {
                        runCatching { onSaveProgress(request, primaryPlayer.currentPosition, primaryPlayer.duration, true) }
                        if (sleepStopAtEnd) {
                            sleepStopAtEnd = false
                            primaryPlayer.pause()
                            secondaryPlayer?.pause()
                            onClose()
                        } else if (hasAnyNextEpisode && !nextEpCancelled) {
                            showNextEpPrompt = true
                            if (nextEpCountdown == null) {
                                nextEpCountdown = SeriesPlaybackAutomationHelper.NEXT_EPISODE_COUNTDOWN_SEC
                            }
                        }
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                runCatching {
                    val reason = StreamPlayerHttp.describePlaybackError(error)
                    lastTechnicalReason = reason
                    if (reconnectAttempt < 5) {
                        reconnectAttempt += 1
                    } else {
                        fatalStreamError = reason
                    }
                }
            }
        }
        runCatching { primaryPlayer.addListener(listener) }

        onDispose {
            runCatching { primaryPlayer.removeListener(listener) }
            if (effectiveController.isCurrentActivePlayer(primaryPlayer)) {
                runCatching { onSaveProgress(request, primaryPlayer.currentPosition, primaryPlayer.duration, false) }
                runCatching { persistPlaybackMemory() }
            }
        }
    }

    // Native Audio / Voice Boost (+10 dB) via Android LoudnessEnhancer
    DisposableEffect(activeAudioSessionId, voiceBoostEnabled) {
        var enhancer: LoudnessEnhancer? = null
        if (voiceBoostEnabled && activeAudioSessionId != C.AUDIO_SESSION_ID_UNSET && activeAudioSessionId > 0) {
            enhancer = runCatching {
                LoudnessEnhancer(activeAudioSessionId).apply {
                    setTargetGain(1000)
                    enabled = true
                }
            }.getOrNull()
        }
        onDispose {
            runCatching {
                enhancer?.enabled = false
                enhancer?.release()
            }
        }
    }

    // Positive Subtitle Sync Delay (+250ms increments) without interrupting video playback
    LaunchedEffect(rawPlayerCues, subtitleSyncOffsetMs) {
        val posDelay = SubtitleSyncHelper.computePositiveDelayMs(subtitleSyncOffsetMs)
        if (posDelay > 0L) {
            delay(posDelay)
            delayedSubtitleCues = rawPlayerCues
        } else {
            delayedSubtitleCues = emptyList()
        }
    }

    // Negative Subtitle Sync Advance (-250ms increments) for external subtitle tracks via ClippingMediaSource
    var lastAppliedNegClipUs by remember(request.streamKey) { mutableLongStateOf(0L) }
    LaunchedEffect(subtitleSyncOffsetMs, request.streamKey) {
        val desiredClipUs = SubtitleSyncHelper.computeNegativeClipUs(subtitleSyncOffsetMs)
        if (desiredClipUs != lastAppliedNegClipUs && effectivePlayRequest.externalSubtitles.isNotEmpty()) {
            lastAppliedNegClipUs = desiredClipUs
            runCatching {
                if (!effectiveController.isCurrentActivePlayer(primaryPlayer)) return@runCatching
                val pos = primaryPlayer.currentPosition
                val play = primaryPlayer.playWhenReady
                primaryPlayer.setMediaSource(
                    MainPlayerController.buildSafeIptvMediaSource(
                        context = context,
                        request = effectivePlayRequest,
                        stage = SourceFallbackStage.AUTO,
                        subtitleNegativeClipUs = desiredClipUs
                    )
                )
                primaryPlayer.prepare()
                if (pos > 0L) primaryPlayer.seekTo(pos)
                primaryPlayer.playWhenReady = play
            }
        }
    }

    // Smart Multi-Stage Auto-Reconnect (alternating HlsMediaSource <-> ProgressiveMediaSource + VLC UA)
    LaunchedEffect(reconnectAttempt, request.streamKey, request.activeStreamIndex) {
        if (reconnectAttempt in 1..5) {
            delay(reconnectAttempt * 1_400L)
            runCatching {
                if (!effectiveController.isCurrentActivePlayer(primaryPlayer)) return@runCatching
                val resumePos = primaryPlayer.currentPosition
                val stage = when (reconnectAttempt) {
                    1 -> SourceFallbackStage.FORCE_HLS
                    2 -> SourceFallbackStage.FORCE_PROGRESSIVE_TS
                    3 -> SourceFallbackStage.FORCE_DEFAULT_HTTP_CROSS_PROTOCOL
                    4 -> SourceFallbackStage.FORCE_HLS
                    else -> SourceFallbackStage.FORCE_PROGRESSIVE_TS
                }
                val tryVlcUa = reconnectAttempt >= 2
                val negClipUs = SubtitleSyncHelper.computeNegativeClipUs(subtitleSyncOffsetMs)
                primaryPlayer.setMediaSource(
                    MainPlayerController.buildSafeIptvMediaSource(
                        context = context,
                        request = effectivePlayRequest,
                        stage = stage,
                        useVlcFallbackUa = tryVlcUa,
                        subtitleNegativeClipUs = negClipUs
                    )
                )
                primaryPlayer.prepare()
                if (request.mediaType != MediaType.LIVE && resumePos > 0) {
                    primaryPlayer.seekTo(resumePos)
                }
                primaryPlayer.play()
            }
        }
    }

    // Periodic Position Poll + Save + Final 15s Auto Next Episode Countdown Detection
    LaunchedEffect(primaryPlayer, request.streamKey, hasAnyNextEpisode, nextEpCancelled, sleepStopAtEnd) {
        var ticks = 0
        while (true) {
            runCatching {
                if (effectiveController.isCurrentActivePlayer(primaryPlayer)) {
                    currentPosMs = primaryPlayer.currentPosition.coerceAtLeast(0L)
                    durationMs = primaryPlayer.duration.coerceAtLeast(0L)

                    if (SeriesPlaybackAutomationHelper.shouldStartAutoNextCountdown(
                            hasNextEpisode = hasAnyNextEpisode,
                            currentPositionMs = currentPosMs,
                            durationMs = durationMs,
                            cancelled = nextEpCancelled,
                            sleepStopAtEnd = sleepStopAtEnd
                        )
                    ) {
                        showNextEpPrompt = true
                        if (nextEpCountdown == null) {
                            nextEpCountdown = SeriesPlaybackAutomationHelper.NEXT_EPISODE_COUNTDOWN_SEC
                        }
                    }

                    ticks++
                    // v1.3.0: pre-search the next episode (anti-RAM Selector IA on Dispatchers.IO) at 2 min left,
                    // once per episode, isolated in runCatching so video never stutters.
                    if (!nextEpPrefetchFired &&
                        nextVodEp != null && vodMeta != null && onPrefetchNextEpisode != null &&
                        PlaybackMemoryPolicy.shouldPrefetchNext(currentPosMs, durationMs)
                    ) {
                        nextEpPrefetchFired = true
                        runCatching { onPrefetchNextEpisode(vodMeta, nextVodEp) }
                    }
                    if (ticks % 8 == 0 && primaryPlayer.isPlaying) {
                        runCatching { onSaveProgress(request, currentPosMs, durationMs, false) }
                    }
                    if (ticks % 20 == 0 && primaryPlayer.isPlaying) {
                        persistPlaybackMemory()
                    }
                }
            }
            delay(500L)
        }
    }

    // Auto-advance Next Episode Countdown (15s -> 0s)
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
                gestureOverlayText = "Modo Cine Nocturno — Reproducción en pausa"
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

    // TiviMate-Style 4-Second (4_000L) Live Zapping Mini-HUD (Number, Logo, Clean Name, EPG Program & "Canal Anterior")
    var showTiviMateMiniHud by remember { mutableStateOf(false) }
    var tiviMateHudTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(request.streamKey, request.mediaType) {
        if (request.mediaType == MediaType.LIVE) {
            showTiviMateMiniHud = true
            tiviMateHudTick++
        } else {
            showTiviMateMiniHud = false
        }
    }

    LaunchedEffect(showTiviMateMiniHud, tiviMateHudTick) {
        if (showTiviMateMiniHud) {
            delay(4_000L)
            showTiviMateMiniHud = false
        }
    }

    val showFloatingSkipIntro = !showNextEpPrompt &&
        !hudVisible &&
        !showChannelDrawer &&
        !isInPipMode &&
        !isTouchLocked &&
        fatalStreamError == null &&
        SeriesPlaybackAutomationHelper.shouldShowSkipIntro(
            isSeries = request.mediaType == MediaType.SERIES,
            currentPositionMs = currentPosMs,
            durationMs = durationMs,
            dismissed = skipIntroDismissed
        )

    // Keep D-Pad focus deterministic across fullscreen player, Skip Intro, Next Episode card, HUD, and Channel Drawer
    LaunchedEffect(
        request.streamKey,
        hudVisible,
        showChannelDrawer,
        showNextEpPrompt,
        nextEpCancelled,
        showFloatingSkipIntro,
        isMiniView
    ) {
        when {
            isMiniView -> Unit // Mini-Vista: the browsed screen keeps D-Pad focus
            showChannelDrawer -> Unit // Drawer focuses active channel itself
            hudVisible && isTv -> {
                delay(60L)
                runCatching { hudPrimaryFocusRequester.requestFocus() }
            }
            showNextEpPrompt && !nextEpCancelled && !hudVisible && isTv -> {
                delay(60L)
                runCatching { nextEpFocusRequester.requestFocus() }
            }
            showFloatingSkipIntro && isTv -> {
                delay(60L)
                runCatching { skipIntroFocusRequester.requestFocus() }
            }
            else -> {
                delay(40L)
                runCatching { rootFocusRequester.requestFocus() }
            }
        }
    }

    BackHandler(enabled = !isMiniView) {
        when {
            audioOnlySaturnMode -> {
                audioOnlySaturnMode = false
                hudVisible = true
                hudInteractionTick++
            }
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

    val canOpenLiveGuide = request.liveChannelQueue.isNotEmpty() ||
        (request.mediaType == MediaType.LIVE && guideTabsProvider != null)

    fun zapLiveChannel(delta: Int) {
        val queue = request.liveChannelQueue
        if (queue.size < 2) return
        val idx = queue.indexOfFirst { it.streamKey == request.streamKey }
        val nextIdx = com.zuekotv.app.util.M3uDeadChannelCleaner.computeZappedIndex(idx, delta, queue.size)
        if (nextIdx < 0) return
        val target = queue[nextIdx]
        showTiviMateMiniHud = true
        tiviMateHudTick++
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
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        val idx = speeds.indexOfFirst { it == playbackSpeed }
        val next = speeds[(idx + 1) % speeds.size]
        playbackSpeed = next
        primaryPlayer.setPlaybackSpeed(next)
        gestureOverlayText = "Velocidad: ${next}x"
        gestureOverlayTick++
    }

    fun openInExternalPlayer() {
        if (request.isTorrentStream && request.torrentMagnetOrHash.isNotBlank()) {
            runCatching {
                val uri = Uri.parse(request.torrentMagnetOrHash)
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(intent, "Abrir torrent en app externa"))
            }
            return
        }
        val spec = StreamPlayerHttp.parseStreamSpec(effectivePlayRequest.streamUrl, request.userAgent, request.extraHeaders)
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

    // v1.3.0 / v1.3.1 Live guide overlay tabs (computed only while the drawer is open, isolated in runCatching).
    val liveGuideTabs = remember(showChannelDrawer, request.streamKey) {
        if (showChannelDrawer && request.mediaType == MediaType.LIVE) {
            runCatching { guideTabsProvider?.invoke().orEmpty() }.getOrDefault(emptyList())
        } else emptyList()
    }

    // Multiview would keep a 2nd decoder alive: Mini-Vista always collapses to the single primary player & closes dialogs.
    LaunchedEffect(isMiniView) {
        if (isMiniView) {
            if (isMultiview) isMultiview = false
            showChannelDrawer = false
            showTracksDialog = false
            showSourcesDialog = false
            showSleepDialog = false
            showSecondChannelPicker = false
        }
    }

    val miniCardShape = RoundedCornerShape(16.dp)
    val rootContainerModifier = if (isMiniView) {
        Modifier
            .width(if (isTv) 336.dp else 248.dp)
            .clip(miniCardShape)
            .background(Color(0xEE070B16), miniCardShape)
            .border(1.dp, ZuekoCyan.copy(alpha = 0.45f), miniCardShape)
            .padding(8.dp)
    } else {
        Modifier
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
                        } else if (fullscreenIdle && request.mediaType != MediaType.LIVE) {
                            if (isKeyUp) {
                                hudVisible = true
                                hudInteractionTick++
                            }
                            true
                        } else false
                    }
                    Key.DirectionDown -> {
                        if (fullscreenIdle && request.mediaType == MediaType.LIVE && !isMultiview) {
                            if (isKeyUp) zapLiveChannel(+1)
                            true
                        } else if (fullscreenIdle && request.mediaType != MediaType.LIVE) {
                            if (isKeyUp) {
                                hudVisible = true
                                hudInteractionTick++
                            }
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
                                if (canOpenLiveGuide) {
                                    showChannelDrawer = true
                                } else {
                                    hudVisible = true
                                    hudInteractionTick++
                                }
                            }
                            true
                        } else if (fullscreenIdle && request.mediaType != MediaType.LIVE) {
                            if (isKeyUp) {
                                runCatching {
                                    val target = (primaryPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                    primaryPlayer.seekTo(target)
                                    currentPosMs = target
                                    gestureOverlayText = "⏪ -10s  •  ${formatDurationMs(target)}"
                                    gestureOverlayTick++
                                }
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
                                runCatching {
                                    val maxDur = durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
                                    val target = (primaryPlayer.currentPosition + 10_000L).coerceAtMost(maxDur)
                                    primaryPlayer.seekTo(target)
                                    currentPosMs = target
                                    gestureOverlayText = "⏩ +10s  •  ${formatDurationMs(target)}"
                                    gestureOverlayTick++
                                }
                            }
                            true
                        } else false
                    }
                    Key.MediaRewind -> {
                        if (request.mediaType != MediaType.LIVE) {
                            if (isKeyUp) {
                                runCatching {
                                    val target = (primaryPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                    primaryPlayer.seekTo(target)
                                    currentPosMs = target
                                    gestureOverlayText = "⏪ -10s  •  ${formatDurationMs(target)}"
                                    gestureOverlayTick++
                                }
                            }
                            true
                        } else false
                    }
                    Key.MediaFastForward -> {
                        if (request.mediaType != MediaType.LIVE) {
                            if (isKeyUp) {
                                runCatching {
                                    val maxDur = durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
                                    val target = (primaryPlayer.currentPosition + 10_000L).coerceAtMost(maxDur)
                                    primaryPlayer.seekTo(target)
                                    currentPosMs = target
                                    gestureOverlayText = "⏩ +10s  •  ${formatDurationMs(target)}"
                                    gestureOverlayTick++
                                }
                            }
                            true
                        } else false
                    }
                    Key.Guide -> {
                        if (canOpenLiveGuide) {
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
                        val floatingOverlayFocused = isTv && (
                            (showNextEpPrompt && !nextEpCancelled) || showFloatingSkipIntro
                        )
                        if (fullscreenIdle && !floatingOverlayFocused) {
                            if (isKeyUp) {
                                if (request.mediaType == MediaType.LIVE && canOpenLiveGuide && !isMultiview) {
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
                            runCatching {
                                if (primaryPlayer.isPlaying) primaryPlayer.pause() else primaryPlayer.play()
                            }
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
                                runCatching {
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
    }

    val miniFooterReserve = if (request.subtitle.isNotBlank()) 88.dp else 72.dp

    // v1.3.1 Unified Stable Player Container: ONE fixed Box + ONE fixed ExoSurfaceBox (AndroidView is NEVER
    // moved with movableContentOf or unmounted/reparented between fullscreen and Mini-Vista).
    Box(modifier = rootContainerModifier) {
        // --- Video Surface(s) (Fixed slot 0) ---
        Box(
            modifier = if (isMiniView) {
                Modifier
                    .padding(bottom = miniFooterReserve)
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black)
                    .then(if (isTv) Modifier else Modifier.clickable { onToggleMiniView(false) })
            } else {
                Modifier.fillMaxSize()
            }
        ) {
            if (!isMultiview || isMiniView) {
                ExoSurfaceBox(
                    player = primaryPlayer,
                    aspectMode = if (isMiniView) AspectRatioMode.FIT else aspectMode,
                    controller = effectiveController,
                    subtitleSize = subtitleSize,
                    subtitleColor = subtitleColor,
                    subtitleBg = subtitleBg,
                    subtitleSyncOffsetMs = if (isMiniView) 0L else subtitleSyncOffsetMs,
                    delayedCues = if (isMiniView) emptyList() else delayedSubtitleCues,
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
                            controller = effectiveController,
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
                            controller = effectiveController,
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

            if (isMiniView) {
                if (isBuffering) {
                    SaturnOrbitLoader(
                        size = 28.dp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Text(
                    text = "● EN VIVO",
                    color = ZuekoRose,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        // --- Mini-Vista Controls Footer (no second PlayerView!) ---
        if (isMiniView) {
            MiniPlayerControlsFooter(
                player = primaryPlayer,
                title = request.title,
                subtitle = request.subtitle,
                onFullscreen = { onToggleMiniView(false) },
                onClose = onClose,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
            )
        }

        // --- Fullscreen Overlays (only rendered when !isMiniView) ---
        if (!isMiniView) {

        // --- Buffering / Auto-Reconnect Indicator WITH Brief Technical Reason + >15s Stall Quick Jump ---
        if (!isInPipMode && (isBuffering || reconnectAttempt > 0) && fatalStreamError == null) {
            GlassPanel(
                modifier = Modifier.align(Alignment.Center),
                extraOpacityBoost = 0.44f
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SaturnOrbitLoader(size = 28.dp)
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

                    if (stalledSeconds >= 15 && hasNextStreamInQueue && onTryNextStreamFromQueue != null) {
                        GlassButton(
                            text = "Probar siguiente fuente (${request.activeStreamIndex + 2}/${request.streamQueue.size})",
                            icon = ZuekoIcons.FastForward,
                            accent = true,
                            onClick = onTryNextStreamFromQueue
                        )
                    }
                }
            }
        }

        // --- Fatal Stream Error Recovery Card (+ Probar siguiente fuente / Cambiar señal / Reintentar / Explicar con IA) ---
        if (!isInPipMode && fatalStreamError != null) {
            val nextSourceFocusRequester = remember { FocusRequester() }
            val retryFocusRequester = remember { FocusRequester() }
            LaunchedEffect(fatalStreamError, hasNextStreamInQueue) {
                if (isTv) {
                    delay(70L)
                    runCatching {
                        if (hasNextStreamInQueue) nextSourceFocusRequester.requestFocus()
                        else retryFocusRequester.requestFocus()
                    }
                }
            }

            GlassPanel(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .width(460.dp),
                extraOpacityBoost = 0.50f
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
                        if (hasNextStreamInQueue && onTryNextStreamFromQueue != null) {
                            GlassButton(
                                text = "Probar siguiente fuente",
                                icon = ZuekoIcons.FastForward,
                                accent = true,
                                modifier = Modifier.focusRequester(nextSourceFocusRequester),
                                onClick = onTryNextStreamFromQueue
                            )
                        }
                        GlassButton(
                            text = "Reintentar",
                            icon = Icons.Default.Refresh,
                            accent = !hasNextStreamInQueue,
                            modifier = Modifier.focusRequester(retryFocusRequester),
                            onClick = {
                                fatalStreamError = null
                                lastTechnicalReason = ""
                                reconnectAttempt = 1
                            }
                        )
                        if (request.streamQueue.size > 1 && onSelectStreamIndexFromQueue != null) {
                            GlassButton(
                                text = "Cambiar señal (${request.streamQueue.size})",
                                icon = ZuekoIcons.SaturnOrb,
                                onClick = { showSourcesDialog = true }
                            )
                        }
                        if (canOpenLiveGuide) {
                            GlassButton(
                                text = "Canales",
                                icon = ZuekoIcons.ChannelList,
                                onClick = { showChannelDrawer = true }
                            )
                        }
                        if (isGroqReady && onExplainErrorWithAi != null) {
                            GlassButton(
                                text = "Explicar con IA",
                                icon = ZuekoIcons.Sparkles,
                                onClick = {
                                    onExplainErrorWithAi(request.title, fatalStreamError.orEmpty())
                                }
                            )
                        }
                        GlassButton(
                            text = "App externa",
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

        // --- Discreet Optional Corner Chip: Live Network Speed, Real Resolution & Buffer Status ---
        if (isNetworkChipVisible) {
            LiveNetworkBufferCornerChip(
                state = networkBufferChipState,
                isTorrentStream = request.isTorrentStream,
                torrentSeeds = torrentState.seeds,
                showExtendedDetails = showLiveMonitor,
                onToggleExtendedDetails = {
                    showLiveMonitor = !showLiveMonitor
                    pinLiveMonitor = showLiveMonitor
                },
                onCloseChip = {
                    showNetworkBufferChip = false
                    showLiveMonitor = false
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = if (hudVisible) 64.dp else 14.dp, end = 18.dp)
            )
        }

        // --- Isolated Top-Right Live Technical Monitor Card (Optional Extended Stats) ---
        if (isMonitorCurrentlyVisible) {
            LivePlayerTechnicalMonitorCard(
                metrics = liveMonitorMetrics,
                isTorrentStream = request.isTorrentStream,
                torrentState = torrentState,
                isPinned = pinLiveMonitor,
                onTogglePin = {
                    pinLiveMonitor = !pinLiveMonitor
                    hudInteractionTick++
                },
                onCloseMonitor = { showLiveMonitor = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(
                        top = when {
                            hudVisible && isNetworkChipVisible -> 108.dp
                            hudVisible -> 66.dp
                            isNetworkChipVisible -> 56.dp
                            else -> 14.dp
                        },
                        end = 16.dp
                    )
            )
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

        // --- Discrete Floating "⏭ Saltar Intro (+85s)" Button (First 4 Minutes of Series Episodes) ---
        if (showFloatingSkipIntro) {
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 24.dp, bottom = 28.dp),
                shape = RoundedCornerShape(16.dp),
                extraOpacityBoost = 0.46f
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassButton(
                        text = "⏭ Saltar Intro (+85s)",
                        accent = true,
                        modifier = Modifier.focusRequester(skipIntroFocusRequester),
                        onClick = {
                            val target = SeriesPlaybackAutomationHelper.computeSkipIntroTargetMs(
                                currentPositionMs = primaryPlayer.currentPosition,
                                durationMs = durationMs
                            )
                            primaryPlayer.seekTo(target)
                            currentPosMs = target
                            skipIntroDismissed = true
                            gestureOverlayText = "⏭ Intro saltada (+85s)"
                            gestureOverlayTick++
                        }
                    )
                    GlassIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Ocultar Saltar Intro",
                        buttonSize = 34.dp,
                        iconSize = 16.dp,
                        onClick = { skipIntroDismissed = true }
                    )
                }
            }
        }

        // --- Discreet Floating "Siguiente Episodio" Card with 15-Second Auto Countdown & "Cancelar" ---
        if (!isInPipMode && !isTouchLocked && showNextEpPrompt && hasAnyNextEpisode && !nextEpCancelled) {
            val activeCountdown = nextEpCountdown ?: SeriesPlaybackAutomationHelper.NEXT_EPISODE_COUNTDOWN_SEC
            val countdownProgress = (1f - (activeCountdown.coerceIn(0, 15) / 15f)).coerceIn(0.05f, 1f)
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = if (hudVisible) 144.dp else 28.dp)
                    .width(360.dp),
                extraOpacityBoost = 0.52f
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Siguiente episodio ($nextEpShortTag) en ${activeCountdown}s",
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
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { countdownProgress },
                        color = ZuekoCyan,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Siguiente: $nextEpShortTag",
                            accent = true,
                            modifier = Modifier.focusRequester(nextEpFocusRequester),
                            onClick = { triggerPlayNextEpisode() }
                        )
                        GlassButton(
                            text = "Cancelar",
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
                // Top Bar with statusBarsPadding() + displayCutoutPadding()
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

                    if (request.isTorrentStream) {
                        val mbPerSec = torrentState.downloadSpeedBytesPerSec / (1024.0 * 1024.0)
                        GlassPanel(
                            shape = RoundedCornerShape(50),
                            extraOpacityBoost = 0.34f,
                            modifier = Modifier.padding(start = 6.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "🌱 %d • %.1f MB/s", torrentState.seeds, mbPerSec),
                                color = ZuekoEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (voiceBoostEnabled) {
                        GlassPanel(
                            shape = RoundedCornerShape(50),
                            extraOpacityBoost = 0.32f,
                            modifier = Modifier.padding(start = 6.dp)
                        ) {
                            Text(
                                text = "🔊 Voces+",
                                color = ZuekoCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (sleepRemainingSec > 0 || sleepStopAtEnd) {
                        GlassPanel(
                            shape = RoundedCornerShape(50),
                            extraOpacityBoost = 0.30f,
                            modifier = Modifier.padding(start = 6.dp)
                        ) {
                            val sleepLabel = if (sleepRemainingSec > 0) {
                                "⏱ ${sleepRemainingSec / 60}:${"%02d".format(sleepRemainingSec % 60)}"
                            } else {
                                "⏱ Fin episodio"
                            }
                            Text(
                                text = sleepLabel,
                                color = ZuekoAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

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
                                        thumbColor = LocalDynamicAccentColor.current,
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

                            if (onSelectBestUrlAiInPlayer != null && (request.streamQueue.size > 1 || request.mediaType == MediaType.LIVE)) {
                                GlassButton(
                                    text = "⚡ Mejor URL IA",
                                    icon = ZuekoIcons.SaturnOrb,
                                    accent = true,
                                    onClick = {
                                        hudInteractionTick++
                                        gestureOverlayText = "⚡ Analizando la #1 Mejor URL para TV..."
                                        gestureOverlayTick++
                                        onSelectBestUrlAiInPlayer()
                                    }
                                )
                            }

                            if (hasNextStreamInQueue && onTryNextStreamFromQueue != null) {
                                GlassButton(
                                    text = "Sig. fuente",
                                    icon = ZuekoIcons.FastForward,
                                    onClick = {
                                        hudInteractionTick++
                                        onTryNextStreamFromQueue()
                                    }
                                )
                            }

                            if (canOpenLiveGuide) {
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

                            if (request.mediaType == MediaType.LIVE && !isMultiview && !isInPipMode) {
                                GlassButton(
                                    text = "🗗 Mini-Vista",
                                    onClick = {
                                        hudInteractionTick++
                                        hudVisible = false
                                        onBrowseFromMini()
                                    }
                                )
                            }

                            if (request.mediaType != MediaType.LIVE) {
                                GlassButton(
                                    text = "Saltar Intro (+85s)",
                                    icon = ZuekoIcons.FastForward,
                                    onClick = {
                                        hudInteractionTick++
                                        val target = SeriesPlaybackAutomationHelper.computeSkipIntroTargetMs(
                                            currentPositionMs = primaryPlayer.currentPosition,
                                            durationMs = durationMs
                                        )
                                        primaryPlayer.seekTo(target)
                                        currentPosMs = target
                                        skipIntroDismissed = true
                                        gestureOverlayText = "⏭ Intro saltada (+85s)"
                                        gestureOverlayTick++
                                    }
                                )
                            }

                            if (request.mediaType != MediaType.LIVE) {
                                GlassButton(
                                    text = "Velocidad ${playbackSpeed}x",
                                    icon = ZuekoIcons.Speed,
                                    accent = playbackSpeed != 1.0f,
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

                            if (request.mediaType == MediaType.LIVE) {
                                GlassButton(
                                    text = "Canal Anterior",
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

                            // Labeled Multi-Track PRO Controls: Audio | Modo Noche | Subtítulos SRT/VTT | Desfase -250ms/0ms/+250ms | Relación de Aspecto | Fuentes
                            GlassButton(
                                text = "Audio",
                                icon = ZuekoIcons.AudioWave,
                                onClick = {
                                    hudInteractionTick++
                                    showTracksDialog = true
                                }
                            )

                            GlassButton(
                                text = "Modo Noche",
                                icon = ZuekoIcons.NightMoon,
                                accent = voiceBoostEnabled,
                                onClick = {
                                    hudInteractionTick++
                                    val nextState = !voiceBoostEnabled
                                    onToggleVoiceBoost(nextState)
                                    gestureOverlayText = if (nextState) {
                                        "🌙 Modo Noche / Realce de Voces: Activo"
                                    } else {
                                        "🌙 Modo Noche: Desactivado"
                                    }
                                    gestureOverlayTick++
                                }
                            )

                            GlassButton(
                                text = "Subtítulos",
                                icon = ZuekoIcons.Subtitles,
                                accent = subtitleSyncOffsetMs != 0L,
                                onClick = {
                                    hudInteractionTick++
                                    showTracksDialog = true
                                }
                            )

                            if (request.mediaType != MediaType.LIVE) {
                                GlassButton(
                                    text = "Sub -250ms",
                                    icon = ZuekoIcons.Subtitles,
                                    accent = subtitleSyncOffsetMs < 0L,
                                    onClick = {
                                        hudInteractionTick++
                                        subtitleSyncOffsetMs = SubtitleSyncHelper.nudgeMinus250Ms(subtitleSyncOffsetMs)
                                        gestureOverlayText = "Desfase Subtítulos: ${SubtitleSyncHelper.formatOffsetLabel(subtitleSyncOffsetMs)}"
                                        gestureOverlayTick++
                                    }
                                )
                                if (subtitleSyncOffsetMs != 0L) {
                                    GlassButton(
                                        text = "Sub 0ms",
                                        onClick = {
                                            hudInteractionTick++
                                            subtitleSyncOffsetMs = SubtitleSyncHelper.resetOffsetMs()
                                            gestureOverlayText = "Subtítulos sincronizados (0 ms)"
                                            gestureOverlayTick++
                                        }
                                    )
                                }
                                GlassButton(
                                    text = "Sub +250ms",
                                    icon = ZuekoIcons.Subtitles,
                                    accent = subtitleSyncOffsetMs > 0L,
                                    onClick = {
                                        hudInteractionTick++
                                        subtitleSyncOffsetMs = SubtitleSyncHelper.nudgePlus250Ms(subtitleSyncOffsetMs)
                                        gestureOverlayText = "Desfase Subtítulos: ${SubtitleSyncHelper.formatOffsetLabel(subtitleSyncOffsetMs)}"
                                        gestureOverlayTick++
                                    }
                                )
                            }

                            if (request.streamQueue.isNotEmpty()) {
                                GlassButton(
                                    text = "Fuentes (${request.activeStreamIndex + 1}/${request.streamQueue.size})",
                                    icon = ZuekoIcons.SourcesLayers,
                                    accent = showSourcesDialog,
                                    onClick = {
                                        hudInteractionTick++
                                        showSourcesDialog = true
                                    }
                                )
                            }

                            val nextLiveReq = remember(request.streamKey, request.liveChannelQueue) {
                                if (request.mediaType == MediaType.LIVE && request.liveChannelQueue.size > 1) {
                                    val idx = request.liveChannelQueue.indexOfFirst { it.streamKey == request.streamKey }
                                    if (idx >= 0) request.liveChannelQueue[(idx + 1) % request.liveChannelQueue.size] else null
                                } else null
                            }

                            if (hasAnyNextEpisode || nextLiveReq != null) {
                                GlassButton(
                                    text = if (hasAnyNextEpisode) "Siguiente ($nextEpShortTag)" else "Siguiente",
                                    icon = ZuekoIcons.FastForward,
                                    onClick = {
                                        hudInteractionTick++
                                        if (hasAnyNextEpisode) {
                                            triggerPlayNextEpisode()
                                        } else if (nextLiveReq != null) {
                                            onSwitchRequest(nextLiveReq.copy(liveChannelQueue = request.liveChannelQueue))
                                        }
                                    }
                                )
                            }

                            // PRO Aspect Ratio (Ajustar, Zoom sin barras, 16:9, Estirar)
                            GlassButton(
                                text = "Aspecto: ${aspectMode.label}",
                                icon = ZuekoIcons.AspectRatio,
                                accent = aspectMode != AspectRatioMode.FIT,
                                onClick = {
                                    hudInteractionTick++
                                    aspectMode = aspectMode.next()
                                    gestureOverlayText = "Relación de Aspecto: ${aspectMode.label}"
                                    gestureOverlayTick++
                                }
                            )

                            // Temporizador de apagado
                            GlassButton(
                                text = "Temporizador",
                                icon = ZuekoIcons.SleepTimer,
                                accent = sleepRemainingSec > 0 || sleepStopAtEnd,
                                onClick = {
                                    hudInteractionTick++
                                    showSleepDialog = true
                                }
                            )

                            // Modo Solo Audio / Salvapantallas Saturno OLED
                            GlassButton(
                                text = if (isTv) "🪐 Salvapantallas Audio" else "🪐 Solo Audio",
                                icon = ZuekoIcons.SaturnOrb,
                                accent = audioOnlySaturnMode,
                                onClick = {
                                    hudVisible = false
                                    showChannelDrawer = false
                                    audioOnlySaturnMode = true
                                }
                            )

                            // Discreet Live Network & Buffer Corner Chip (Speed, Real Resolution & Buffer Status)
                            GlassButton(
                                text = "Monitor Red",
                                icon = ZuekoIcons.MonitorStats,
                                accent = showNetworkBufferChip,
                                onClick = {
                                    hudInteractionTick++
                                    showNetworkBufferChip = !showNetworkBufferChip
                                    if (!showNetworkBufferChip) showLiveMonitor = false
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
                                text = "App externa",
                                icon = ZuekoIcons.ExternalPlayer,
                                onClick = { openInExternalPlayer() }
                            )
                        }
                    }
                }
            }
        }

        // --- TiviMate-Style 4-Second Bottom Mini-HUD for Exclusive Listas M3U Live Zapping ---
        if (request.mediaType == MediaType.LIVE &&
            showTiviMateMiniHud &&
            !hudVisible &&
            !showChannelDrawer &&
            !isInPipMode &&
            !isTouchLocked &&
            fatalStreamError == null
        ) {
            val resolvedChNum = remember(request.channelNumber, request.streamKey, request.liveChannelQueue) {
                if (request.channelNumber > 0) {
                    request.channelNumber
                } else {
                    (request.liveChannelQueue.indexOfFirst { it.streamKey == request.streamKey } + 1).coerceAtLeast(1)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassPanel(
                    extraOpacityBoost = 0.56f,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(if (isTv) 0.78f else 0.96f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ZuekoViolet.copy(alpha = 0.30f))
                                .border(1.dp, ZuekoSky.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#${"%03d".format(resolvedChNum)}",
                                color = ZuekoSky,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }

                        MediaArtwork(
                            imageUrl = request.logoUrl,
                            title = request.title,
                            maxWidthPx = 120,
                            maxHeightPx = 120,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = request.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (qualityLabel.isNotBlank()) {
                                    Text(
                                        text = qualityLabel,
                                        color = ZuekoEmerald,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                            Text(
                                text = if (request.currentEpgTitle.isNotBlank()) {
                                    "📺 Ahora: ${request.currentEpgTitle}"
                                } else {
                                    "${request.subtitle.ifBlank { "TV en Vivo M3U" }}  •  ↑↓ Zapping instantáneo"
                                },
                                color = if (request.currentEpgTitle.isNotBlank()) ZuekoEmerald else ZuekoTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        GlassButton(
                            text = "Canal Anterior",
                            icon = ZuekoIcons.RecallChannel,
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                            onClick = { onRecallLastChannel() }
                        )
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
                onCloseDrawer = { showChannelDrawer = false },
                guideTabs = liveGuideTabs,
                onSelectFromTab = onPlayFromGuide?.let { play ->
                    { chosen: PlaybackRequest, tabQueue: List<PlaybackRequest> ->
                        showChannelDrawer = false
                        play(chosen, tabQueue)
                    }
                },
                onExploreList = if (request.mediaType == MediaType.LIVE && !isInPipMode && !isMultiview) {
                    {
                        showChannelDrawer = false
                        onBrowseFromMini()
                    }
                } else null
            )
        }

        // --- v1.4.0 PRO Modo Solo Audio / Salvapantallas Saturno OLED ---
        if (!isInPipMode && audioOnlySaturnMode) {
            SaturnOledScreensaverOverlay(
                title = request.title,
                subtitle = request.subtitle,
                isTv = isTv,
                onExitAudioOnly = {
                    audioOnlySaturnMode = false
                    hudVisible = true
                    hudInteractionTick++
                }
            )
        }
        } // end if (!isMiniView) fullscreen overlays
    }

    if (!isMiniView && showTracksDialog) {
        val applyTranslatedTrackToExo: (ExternalSubtitleTrack, Boolean) -> Unit = { newEsTrack, closeMenu ->
            playerScope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
                runCatching {
                    val updatedSubs = listOf(newEsTrack) + activeExternalSubtitles.filterNot { it.url == newEsTrack.url }
                    activeExternalSubtitles = updatedSubs
                    if (!effectiveController.isCurrentActivePlayer(primaryPlayer)) return@runCatching
                    val updatedReq = effectivePlayRequest.copy(externalSubtitles = updatedSubs)
                    val pos = primaryPlayer.currentPosition
                    val keepPlaying = primaryPlayer.playWhenReady
                    val negClipUs = if (subtitleSyncOffsetMs < 0L) (-subtitleSyncOffsetMs) * 1000L else 0L
                    primaryPlayer.trackSelectionParameters = primaryPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setPreferredTextLanguages("es-419", "es", "spa")
                        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                        .build()
                    primaryPlayer.setMediaSource(
                        MainPlayerController.buildSafeIptvMediaSource(
                            context = context,
                            request = updatedReq,
                            stage = SourceFallbackStage.AUTO,
                            subtitleNegativeClipUs = negClipUs
                        )
                    )
                    primaryPlayer.prepare()
                    if (pos > 0L && request.mediaType != MediaType.LIVE) {
                        primaryPlayer.seekTo(pos)
                    }
                    primaryPlayer.playWhenReady = keepPlaying
                    if (closeMenu) {
                        gestureOverlayText = "🌐 Subtítulos en español activos (traduciendo resto en 2° plano...)"
                        gestureOverlayTick++
                        showTracksDialog = false
                    } else {
                        gestureOverlayText = "✓ Traducción completa de subtítulos en español en caché"
                        gestureOverlayTick++
                    }
                }
            }
        }

        TrackSelectorDialog(
            player = primaryPlayer,
            isGroqReady = isGroqReady,
            externalSubtitles = activeExternalSubtitles,
            isTranslatingSub = isProgressiveSubTranslating,
            translateProgressText = progressiveSubStatusText,
            onStartProgressiveTranslation = if (onTranslateSubtitleToSpanish != null) {
                { targetSub ->
                    if (!isProgressiveSubTranslating) {
                        isProgressiveSubTranslating = true
                        val activePos = runCatching { primaryPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(0L)
                        progressiveSubStatusText = "Traduciendo bloque del minuto actual (~25 líneas)..."
                        playerScope.launch {
                            var firstMounted = false
                            val res = runCatching {
                                onTranslateSubtitleToSpanish(
                                    targetSub,
                                    activePos,
                                    { firstReadyTrack ->
                                        firstMounted = true
                                        applyTranslatedTrackToExo(firstReadyTrack, true)
                                    },
                                    { done, total ->
                                        progressiveSubStatusText = "🌐 Traduciendo ($done/$total líneas)..."
                                    }
                                )
                            }.getOrElse { err ->
                                if (err is kotlinx.coroutines.CancellationException) throw err
                                Result.failure(err)
                            }
                            isProgressiveSubTranslating = false
                            res.onSuccess { finalTrack ->
                                progressiveSubStatusText = ""
                                applyTranslatedTrackToExo(finalTrack, !firstMounted)
                            }.onFailure { err ->
                                progressiveSubStatusText = err.message ?: "Error al traducir subtítulos"
                            }
                        }
                    }
                }
            } else null,
            voiceBoostEnabled = voiceBoostEnabled,
            onToggleVoiceBoost = onToggleVoiceBoost,
            subtitleSyncOffsetMs = subtitleSyncOffsetMs,
            onSetSubtitleSyncOffsetMs = { newOffset ->
                subtitleSyncOffsetMs = newOffset.coerceIn(-15_000L, 15_000L)
                gestureOverlayText = String.format(Locale.US, "Subtítulos: %+.1fs", subtitleSyncOffsetMs / 1000f)
                gestureOverlayTick++
            },
            subtitleSize = subtitleSize,
            subtitleColor = subtitleColor,
            subtitleBg = subtitleBg,
            onUpdateSubtitleStyle = onUpdateSubtitleStyle,
            onDismiss = { showTracksDialog = false }
        )
    }

    if (!isMiniView && showSourcesDialog && request.streamQueue.isNotEmpty()) {
        InPlayerStreamSourcesDialog(
            streams = request.streamQueue,
            activeIndex = request.activeStreamIndex,
            onSelectIndex = { idx ->
                showSourcesDialog = false
                if (idx != request.activeStreamIndex) {
                    onSelectStreamIndexFromQueue?.invoke(idx)
                }
            },
            onDismiss = { showSourcesDialog = false }
        )
    }

    if (!isMiniView && showSleepDialog) {
        SleepTimerDialog(
            currentSeconds = sleepRemainingSec,
            stopAtEndActive = sleepStopAtEnd,
            showEndOfEpisodeOption = request.mediaType != MediaType.LIVE,
            onSelectMinutes = { mins ->
                sleepStopAtEnd = false
                sleepRemainingSec = mins * 60
                showSleepDialog = false
                if (mins > 0) {
                    gestureOverlayText = "⏱ Cine Nocturno: $mins min"
                    gestureOverlayTick++
                }
            },
            onSelectStopAtEnd = {
                sleepRemainingSec = 0
                sleepStopAtEnd = true
                showSleepDialog = false
                gestureOverlayText = "⏱ Cine Nocturno: Al terminar este episodio"
                gestureOverlayTick++
            },
            onDismiss = { showSleepDialog = false }
        )
    }

    if (!isMiniView && showSecondChannelPicker) {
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

/**
 * v1.3.1 Mini-Vista Controls Footer: lightweight text + D-Pad buttons rendered below the single fixed
 * [ExoSurfaceBox] inside the unified player container (NEVER mounts a second PlayerView or decoder).
 */
@OptIn(UnstableApi::class)
@Composable
private fun MiniPlayerControlsFooter(
    player: ExoPlayer,
    title: String,
    subtitle: String,
    onFullscreen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var muted by remember(player) { mutableStateOf(runCatching { player.volume == 0f }.getOrDefault(false)) }
    Column(modifier = modifier) {
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = ZuekoTextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassButton(
                text = "⛶ Completa",
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                onClick = onFullscreen
            )
            GlassButton(
                text = if (muted) "🔇" else "🔊",
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                onClick = {
                    muted = !muted
                    runCatching { player.volume = if (muted) 0f else 1f }
                }
            )
            GlassButton(
                text = "✕ Cerrar",
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                onClick = onClose
            )
        }
    }
}

@Composable
private fun VisualZappingSideDrawer(
    channels: List<PlaybackRequest>,
    activeStreamKey: String,
    onSelectChannel: (PlaybackRequest) -> Unit,
    onOpenHudControls: () -> Unit,
    onCloseDrawer: () -> Unit,
    guideTabs: List<LiveGuideTab> = emptyList(),
    onSelectFromTab: ((PlaybackRequest, List<PlaybackRequest>) -> Unit)? = null,
    onExploreList: (() -> Unit)? = null
) {
    // v1.3.0: tabs come from the VM (TV Colombia + other M3U lists); without them the drawer behaves as before.
    val tabs = remember(guideTabs, channels) {
        if (guideTabs.isNotEmpty()) guideTabs else listOf(LiveGuideTab("Canales", channels, isColombia = false))
    }
    var selectedTabIdx by remember(tabs, activeStreamKey) {
        mutableIntStateOf(
            tabs.indexOfFirst { tab -> tab.channels.any { it.streamKey == activeStreamKey } }.coerceAtLeast(0)
        )
    }
    val currentTab = tabs[selectedTabIdx.coerceIn(0, tabs.lastIndex)]
    val tabChannels = currentTab.channels
    val activeIdx = remember(tabChannels, activeStreamKey) {
        tabChannels.indexOfFirst { it.streamKey == activeStreamKey }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (activeIdx - 2).coerceAtLeast(0)
    )
    val activeFocusRequester = remember { FocusRequester() }
    val firstItemFocusRequester = remember { FocusRequester() }
    val hasActiveInTab = tabChannels.any { it.streamKey == activeStreamKey }

    LaunchedEffect(activeIdx, selectedTabIdx) {
        runCatching {
            if (selectedTabIdx != tabs.indexOfFirst { tab -> tab.channels.any { it.streamKey == activeStreamKey } }) {
                listState.scrollToItem(0)
            }
        }
        delay(80L)
        runCatching {
            if (hasActiveInTab) activeFocusRequester.requestFocus() else firstItemFocusRequester.requestFocus()
        }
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
                        text = "${currentTab.label} (${tabChannels.size})",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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

            if (tabs.size > 1 || onExploreList != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (tabs.size > 1) {
                        tabs.forEachIndexed { idx, tab ->
                            GlassFilterChip(
                                label = tab.label,
                                selected = idx == selectedTabIdx,
                                onClick = { selectedTabIdx = idx }
                            )
                        }
                    }
                }
                if (onExploreList != null) {
                    Spacer(Modifier.height(6.dp))
                    GlassButton(
                        text = "🗗 Mini-Vista • Explorar lista",
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = onExploreList
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(tabChannels, key = { idx, it -> "${it.streamKey}_$idx" }) { index, ch ->
                    val isCurrent = ch.streamKey == activeStreamKey
                    val itemMod = when {
                        isCurrent -> Modifier.fillMaxWidth().focusRequester(activeFocusRequester)
                        index == 0 && !hasActiveInTab -> Modifier.fillMaxWidth().focusRequester(firstItemFocusRequester)
                        else -> Modifier.fillMaxWidth()
                    }
                    GlassFocusableCard(
                        onClick = {
                            if (guideTabs.isNotEmpty() && onSelectFromTab != null) {
                                onSelectFromTab(ch, tabChannels)
                            } else {
                                onSelectChannel(ch)
                            }
                        },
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
    controller: MainPlayerController? = null,
    subtitleSize: SubtitleSizeOption = SubtitleSizeOption.NORMAL,
    subtitleColor: SubtitleColorOption = SubtitleColorOption.WHITE,
    subtitleBg: SubtitleBgOption = SubtitleBgOption.DARK,
    subtitleSyncOffsetMs: Long = 0L,
    delayedCues: List<Cue> = emptyList(),
    modifier: Modifier = Modifier
) {
    val fgColor = if (subtitleColor == SubtitleColorOption.YELLOW) {
        android.graphics.Color.YELLOW
    } else {
        android.graphics.Color.WHITE
    }
    val bgColor = when (subtitleBg) {
        SubtitleBgOption.DARK -> android.graphics.Color.argb(215, 0, 0, 0)
        SubtitleBgOption.TRANSLUCENT -> android.graphics.Color.argb(140, 8, 12, 24)
        SubtitleBgOption.TRANSPARENT -> android.graphics.Color.TRANSPARENT
    }
    val winColor = when (subtitleBg) {
        SubtitleBgOption.TRANSLUCENT -> android.graphics.Color.argb(52, 4, 6, 16)
        else -> android.graphics.Color.TRANSPARENT
    }
    val captionStyle = remember(fgColor, bgColor, winColor) {
        CaptionStyleCompat(
            fgColor,
            bgColor,
            winColor,
            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
            android.graphics.Color.BLACK,
            Typeface.DEFAULT_BOLD
        )
    }

    val surfaceModifier = if (aspectMode == AspectRatioMode.SIXTEEN_NINE) {
        Modifier.aspectRatio(16f / 9f)
    } else {
        Modifier.fillMaxSize()
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { ctx ->
                val pv = runCatching {
                    LayoutInflater.from(ctx).inflate(R.layout.zueko_exoplayer_surface, null) as PlayerView
                }.getOrElse {
                    PlayerView(ctx)
                }
                pv.apply {
                    useController = false
                    keepScreenOn = true
                    isFocusable = false
                    isFocusableInTouchMode = false
                    if (controller != null) {
                        controller.bindPlayerView(this, player)
                    } else {
                        this.player = player
                    }
                }
            },
            update = { view ->
                if (controller != null) {
                    controller.bindPlayerView(view, player)
                } else if (view.player !== player) {
                    view.player = player
                }
                view.resizeMode = when (aspectMode) {
                    AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectRatioMode.SIXTEEN_NINE -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
                view.subtitleView?.apply {
                    visibility = if (subtitleSyncOffsetMs > 0L) {
                        android.view.View.GONE
                    } else {
                        android.view.View.VISIBLE
                    }
                    setStyle(captionStyle)
                    setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleSize.sizeSp)
                }
            },
            onRelease = { view ->
                if (controller != null) {
                    controller.unbindPlayerView(view)
                } else {
                    runCatching { view.player = null }
                }
            },
            modifier = surfaceModifier
        )

        if (subtitleSyncOffsetMs > 0L) {
            AndroidView(
                factory = { ctx ->
                    SubtitleView(ctx).apply {
                        isFocusable = false
                        isFocusableInTouchMode = false
                    }
                },
                update = { subView ->
                    subView.setStyle(captionStyle)
                    subView.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleSize.sizeSp)
                    subView.setCues(delayedCues)
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun LiveNetworkBufferCornerChip(
    state: LiveNetworkBufferChipState,
    isTorrentStream: Boolean,
    torrentSeeds: Int,
    showExtendedDetails: Boolean,
    onToggleExtendedDetails: () -> Unit,
    onCloseChip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bufferColor = when {
        state.isBuffering -> ZuekoAmber
        state.bufferAheadMs >= 2_500L -> ZuekoEmerald
        else -> ZuekoSky
    }

    GlassPanel(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        extraOpacityBoost = 0.52f
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = ZuekoIcons.MonitorStats,
                contentDescription = null,
                tint = ZuekoCyan,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = buildString {
                    append("⬇ ")
                    append(state.speedLabel)
                    if (isTorrentStream) {
                        append(" (🌱 ")
                        append(torrentSeeds)
                        append(")")
                    }
                },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
            Text(text = "•", color = ZuekoTextSecondary, fontSize = 11.sp)
            Text(
                text = state.resolutionLabel,
                color = ZuekoSky,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
            Text(text = "•", color = ZuekoTextSecondary, fontSize = 11.sp)
            Text(
                text = "Buffer: ${state.bufferLabel}",
                color = bufferColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (showExtendedDetails) ZuekoViolet.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.12f))
                    .clickable { onToggleExtendedDetails() }
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (showExtendedDetails) "−RAM" else "+RAM",
                    color = Color.White,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onCloseChip() }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "✕",
                    color = ZuekoTextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MultiviewSlot(
    title: String,
    player: ExoPlayer?,
    controller: MainPlayerController? = null,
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
                controller = controller,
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
    isGroqReady: Boolean,
    externalSubtitles: List<ExternalSubtitleTrack>,
    isTranslatingSub: Boolean,
    translateProgressText: String,
    onStartProgressiveTranslation: ((ExternalSubtitleTrack) -> Unit)?,
    voiceBoostEnabled: Boolean,
    onToggleVoiceBoost: (Boolean) -> Unit,
    subtitleSyncOffsetMs: Long,
    onSetSubtitleSyncOffsetMs: (Long) -> Unit,
    subtitleSize: SubtitleSizeOption,
    subtitleColor: SubtitleColorOption,
    subtitleBg: SubtitleBgOption,
    onUpdateSubtitleStyle: (SubtitleSizeOption?, SubtitleColorOption?, SubtitleBgOption?) -> Unit,
    onDismiss: () -> Unit
) {
    val dynAccent = LocalDynamicAccentColor.current
    val tracks: Tracks = player.currentTracks
    val audioChoices = remember(tracks) { extractTrackChoices(tracks, C.TRACK_TYPE_AUDIO) }
    val textChoices = remember(tracks) { extractTrackChoices(tracks, C.TRACK_TYPE_TEXT) }

    val translatableExternalSub = remember(externalSubtitles) {
        val alreadyHasSpanish = externalSubtitles.any { sub ->
            val l = sub.language.lowercase(Locale.ROOT)
            l.startsWith("es") || l.contains("spa") || l.contains("lat") || sub.url.startsWith("file:", ignoreCase = true)
        }
        val nonSpanish = externalSubtitles.firstOrNull { sub ->
            val l = sub.language.lowercase(Locale.ROOT)
            sub.url.startsWith("http", ignoreCase = true) &&
                !l.startsWith("es") &&
                !l.contains("spa") &&
                !l.contains("lat")
        }
        if (alreadyHasSpanish) nonSpanish else nonSpanish
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.60f, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Subtítulos Pro, Sincronizador y Audio", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                Spacer(Modifier.height(12.dp))

                // Live Subtitle Synchronizer (-250ms / 0ms / +250ms)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Sincronizador de subtítulos en vivo",
                        color = dynAccent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = SubtitleSyncHelper.formatOffsetLabel(subtitleSyncOffsetMs),
                        color = if (subtitleSyncOffsetMs == 0L) ZuekoTextSecondary else ZuekoAmber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassButton(
                        text = "-250ms",
                        accent = subtitleSyncOffsetMs < 0L,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                        onClick = {
                            onSetSubtitleSyncOffsetMs(SubtitleSyncHelper.nudgeMinus250Ms(subtitleSyncOffsetMs))
                        }
                    )
                    GlassButton(
                        text = "0ms (Reset)",
                        accent = subtitleSyncOffsetMs == 0L,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                        onClick = {
                            onSetSubtitleSyncOffsetMs(SubtitleSyncHelper.resetOffsetMs())
                        }
                    )
                    GlassButton(
                        text = "+250ms",
                        accent = subtitleSyncOffsetMs > 0L,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                        onClick = {
                            onSetSubtitleSyncOffsetMs(SubtitleSyncHelper.nudgePlus250Ms(subtitleSyncOffsetMs))
                        }
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text("Tamaño y Estilo Pro (Lectura en TV)", color = dynAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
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
                    SubtitleBgOption.entries.forEach { opt ->
                        GlassFilterChip(
                            label = "Fondo ${opt.label}",
                            selected = subtitleBg == opt,
                            onClick = { onUpdateSubtitleStyle(null, null, opt) }
                        )
                    }
                    SubtitleColorOption.entries.forEach { opt ->
                        GlassFilterChip(
                            label = "Texto ${opt.label}",
                            selected = subtitleColor == opt,
                            onClick = { onUpdateSubtitleStyle(null, opt, null) }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Voice / Audio Boost (+10 dB) via LoudnessEnhancer
                GlassFocusableCard(
                    onClick = { onToggleVoiceBoost(!voiceBoostEnabled) },
                    selected = voiceBoostEnabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Modo Noche / Refuerzo de Voces (+10 dB)",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Realza diálogos bajos en películas y series",
                                color = ZuekoTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Switch(checked = voiceBoostEnabled, onCheckedChange = null)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Pistas de Audio (Dual / Multi-idioma)", color = dynAccent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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
                Text("Subtítulos (SRT/VTT y Traducción Progresiva IA)", color = dynAccent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))

                // Progressive Live AI Subtitle Translator (~25 cues/batch, active playback minute FIRST)
                if (translatableExternalSub != null && onStartProgressiveTranslation != null) {
                    GlassButton(
                        text = when {
                            isTranslatingSub -> translateProgressText.ifBlank { "🌐 Traduciendo minuto actual..." }
                            !isGroqReady -> "🌐 Traducir a Español (IA) — Configura Groq en Ajustes"
                            else -> "🌐 Traducir a Español (IA)"
                        },
                        icon = ZuekoIcons.Translate,
                        accent = true,
                        enabled = !isTranslatingSub && isGroqReady,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        onClick = { onStartProgressiveTranslation(translatableExternalSub) }
                    )
                    if (translateProgressText.isNotBlank()) {
                        Text(
                            text = translateProgressText,
                            color = ZuekoAmber,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }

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
                GlassButton(
                    text = "Cerrar",
                    enabled = !isTranslatingSub,
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

/**
 * Isolated Liquid Glass Live Monitor Card (Top-Right Corner):
 * 1. Caché Torrent vs. Espacio del TV (`StatFs` + < 500 MB Amber/Red alert)
 * 2. Memoria RAM del TV en vivo (`ActivityManager.MemoryInfo`)
 * 3. Búfer adelantado y Red P2P (MB/s + seeds/peers)
 * 4. Resolución, FPS y Códecs reales de Video y Audio (`1080p · 24fps · HEVC · EAC3`)
 */
@Composable
private fun LivePlayerTechnicalMonitorCard(
    metrics: LivePlayerMonitorMetrics,
    isTorrentStream: Boolean,
    torrentState: TorrentSessionState,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onCloseMonitor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dynAccent = LocalDynamicAccentColor.current
    val diskUsedFrac = if (metrics.totalDiskBytes > 0L) {
        ((metrics.totalDiskBytes - metrics.freeDiskBytes).toFloat() / metrics.totalDiskBytes.toFloat()).coerceIn(0.02f, 1f)
    } else 0f

    GlassPanel(
        modifier = modifier.width(308.dp),
        shape = RoundedCornerShape(16.dp),
        extraOpacityBoost = 0.56f
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = ZuekoIcons.MonitorStats,
                        contentDescription = null,
                        tint = dynAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Monitor en Vivo",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassFilterChip(
                        label = if (isPinned) "Fijado" else "Fijar",
                        leadingTextBadge = "📌",
                        selected = isPinned,
                        onClick = onTogglePin
                    )
                    GlassIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Cerrar monitor",
                        buttonSize = 26.dp,
                        iconSize = 14.dp,
                        onClick = onCloseMonitor
                    )
                }
            }

            // 1. Caché Torrent vs. Espacio libre del TV (StatFs)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Caché Torrent: ${SystemStorageAndMonitorHelper.formatBytesCompact(metrics.torrentCacheBytes)} • Libre TV: ${SystemStorageAndMonitorHelper.formatBytesCompact(metrics.freeDiskBytes)}",
                    color = if (metrics.isDiskCriticallyLow) ZuekoAmber else Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                LinearProgressIndicator(
                    progress = { diskUsedFrac },
                    color = if (metrics.isDiskCriticallyLow) ZuekoRose else dynAccent,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                )
                if (metrics.isDiskCriticallyLow) {
                    Text(
                        text = "⚠ Espacio libre crítico (< 500 MB) en tu dispositivo",
                        color = ZuekoRose,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 2. Memoria RAM del TV en vivo
            Text(
                text = "RAM: ${SystemStorageAndMonitorHelper.formatBytesCompact(metrics.usedRamBytes)} / ${SystemStorageAndMonitorHelper.formatBytesCompact(metrics.totalRamBytes)}" +
                    if (metrics.isLowRam) " (Memoria justa)" else "",
                color = if (metrics.isLowRam) ZuekoAmber else ZuekoTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )

            // 3. Búfer adelantado y Red P2P
            val p2pText = if (isTorrentStream) {
                " • ⬇ ${SystemStorageAndMonitorHelper.formatSpeedCompact(torrentState.downloadSpeedBytesPerSec)} • 🌱 ${torrentState.seeds}/${torrentState.peers}"
            } else ""
            Text(
                text = "Búfer: +${metrics.bufferAheadSec}s$p2pText",
                color = ZuekoEmerald,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )

            // 4. Video y Audio real (Resolución, FPS y Códecs)
            val codecSummary = listOfNotNull(
                metrics.resolutionAndFps.takeIf { it.isNotBlank() },
                metrics.videoCodec.takeIf { it.isNotBlank() && it != "—" },
                metrics.audioCodec.takeIf { it.isNotBlank() && it != "—" }
            ).joinToString(" · ")

            Text(
                text = codecSummary.ifBlank { "Analizando pista activa…" },
                color = ZuekoSky,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun friendlyTrackLanguageName(rawLang: String?, rawLabel: String?): String {
    val code = rawLang?.trim()?.lowercase().orEmpty()
    val lbl = rawLabel?.trim()?.lowercase().orEmpty()
    return when {
        code in setOf("es-419", "es-mx", "es-ar", "es-co", "es-cl") ||
            lbl.contains("latino") || lbl.contains("latam") -> "Español Latino"
        code == "es-es" || lbl.contains("castellano") || lbl.contains("españa") -> "Español (Castellano)"
        code.startsWith("es") || code == "spa" || lbl.contains("spanish") || lbl.contains("español") -> "Español"
        code.startsWith("en") || code == "eng" || lbl.contains("english") || lbl.contains("inglés") -> "Inglés"
        code.startsWith("pt") || code == "por" -> "Portugués"
        code.startsWith("ja") || code == "jpn" -> "Japonés"
        code.startsWith("ko") || code == "kor" -> "Coreano"
        code.startsWith("fr") || code == "fra" || code == "fre" -> "Francés"
        code.startsWith("it") || code == "ita" -> "Italiano"
        code.startsWith("de") || code == "deu" || code == "ger" -> "Alemán"
        code.isNotBlank() -> code.uppercase()
        else -> ""
    }
}

@OptIn(UnstableApi::class)
private fun extractTrackChoices(tracks: Tracks, trackType: Int): List<TrackChoice> {
    val result = ArrayList<TrackChoice>()
    tracks.groups.forEachIndexed { gIdx, group ->
        if (group.type == trackType) {
            for (tIdx in 0 until group.length) {
                val fmt = group.getTrackFormat(tIdx)
                val friendlyLang = friendlyTrackLanguageName(fmt.language, fmt.label)
                val customLabel = fmt.label?.takeIf {
                    it.isNotBlank() && !it.equals(friendlyLang, ignoreCase = true)
                }
                val channelsTag = if (trackType == C.TRACK_TYPE_AUDIO) {
                    when {
                        fmt.channelCount >= 6 -> "5.1"
                        fmt.channelCount == 2 -> "Estéreo"
                        else -> null
                    }
                } else null
                val codecTag = fmt.sampleMimeType?.substringAfter('/')?.uppercase()
                val label = listOfNotNull(
                    friendlyLang.takeIf { it.isNotBlank() },
                    customLabel,
                    channelsTag,
                    codecTag
                ).distinct().joinToString(" • ").ifBlank { "Pista ${result.size + 1}" }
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
    stopAtEndActive: Boolean,
    showEndOfEpisodeOption: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onSelectStopAtEnd: () -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        0 to "Desactivado (Off)",
        15 to "15 minutos",
        30 to "30 minutos",
        60 to "60 minutos",
        90 to "90 minutos"
    )
    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.58f, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Modo Cine Nocturno (Sleep Timer)", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                if (currentSeconds > 0) {
                    Text(
                        "Restante: ${currentSeconds / 60} min ${currentSeconds % 60} s",
                        color = ZuekoAmber,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                } else if (stopAtEndActive) {
                    Text(
                        "Activo: Se detendrá al terminar este episodio/película",
                        color = ZuekoAmber,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                options.forEach { (mins, label) ->
                    val isSelected = if (mins == 0) (currentSeconds == 0 && !stopAtEndActive) else false
                    GlassFocusableCard(
                        onClick = { onSelectMinutes(mins) },
                        selected = isSelected,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(label, modifier = Modifier.padding(12.dp), color = Color.White, fontSize = 14.sp)
                    }
                }
                if (showEndOfEpisodeOption) {
                    GlassFocusableCard(
                        onClick = onSelectStopAtEnd,
                        selected = stopAtEndActive,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = "Al terminar este episodio ✓".takeIf { stopAtEndActive } ?: "Al terminar este episodio",
                            modifier = Modifier.padding(12.dp),
                            color = ZuekoCyan,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TorrentPrebufferOverlayScreen(
    request: PlaybackRequest,
    state: TorrentSessionState,
    hasNextStreamInQueue: Boolean,
    isGroqReady: Boolean,
    onTryNextStream: (() -> Unit)?,
    onExplainErrorWithAi: ((String, String) -> Unit)?,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val cancelFocusRequester = remember { FocusRequester() }
    val nextSourceFocusRequester = remember { FocusRequester() }
    val accentColor = LocalDynamicAccentColor.current

    var noPeersElapsedSec by remember(request.streamKey, request.activeStreamIndex) { mutableIntStateOf(0) }

    BackHandler { onCancel() }

    LaunchedEffect(state.phase, state.peers, state.downloadSpeedBytesPerSec) {
        if (state.phase == TorrentStreamPhase.ERROR) {
            noPeersElapsedSec = 16
        } else if (state.downloadSpeedBytesPerSec < 4_096L && state.bufferedBytes == 0L) {
            while (true) {
                delay(1_000L)
                noPeersElapsedSec += 1
            }
        } else {
            noPeersElapsedSec = 0
        }
    }

    val showNextSourceQuickBtn = hasNextStreamInQueue && onTryNextStream != null &&
        (state.phase == TorrentStreamPhase.ERROR || noPeersElapsedSec >= 15)

    LaunchedEffect(showNextSourceQuickBtn) {
        delay(80L)
        if (showNextSourceQuickBtn) {
            runCatching { nextSourceFocusRequester.requestFocus() }
        } else {
            runCatching { cancelFocusRequester.requestFocus() }
        }
    }

    val speedMbSec = state.downloadSpeedBytesPerSec / (1024.0 * 1024.0)
    val bufferedMb = state.bufferedBytes / (1024.0 * 1024.0)
    val targetMb = (state.targetPrebufferBytes / (1024.0 * 1024.0)).coerceAtLeast(1.0)
    val pct = (state.progressFraction.coerceIn(0f, 1f) * 100f).roundToInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        GlassPanel(
            modifier = Modifier
                .padding(24.dp)
                .width(490.dp),
            extraOpacityBoost = 0.56f
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.phase != TorrentStreamPhase.ERROR) {
                        SaturnOrbitLoader(
                            size = 30.dp,
                            primaryColor = accentColor
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = request.title,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = state.fileName.ifBlank { request.subtitle }
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                color = ZuekoSky,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (state.phase == TorrentStreamPhase.ERROR) {
                    Text(
                        text = state.errorMessage.ifBlank { "No se pudo iniciar el streaming P2P." },
                        color = ZuekoRose,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                } else {
                    Text(
                        text = state.statusText.ifBlank { "Conectando a pares P2P y preparando búfer secuencial..." },
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { state.progressFraction.coerceIn(0f, 1f) },
                        color = accentColor,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = String.format(Locale.US, "🌱 %d seeds • 🔗 %d peers", state.seeds, state.peers),
                            color = ZuekoEmerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = String.format(Locale.US, "⬇ %.2f MB/s", speedMbSec),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = String.format(Locale.US, "Pre-búfer: %.1f / %.1f MB (%d%%)", bufferedMb, targetMb, pct),
                        color = ZuekoTextSecondary,
                        fontSize = 12.sp
                    )
                    if (noPeersElapsedSec >= 15 && hasNextStreamInQueue) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Esta fuente tarda en conectar pares (${noPeersElapsedSec}s). Puedes saltar a la siguiente con OK.",
                            color = ZuekoAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showNextSourceQuickBtn) {
                        GlassButton(
                            text = "Probar siguiente fuente",
                            icon = ZuekoIcons.FastForward,
                            accent = true,
                            modifier = Modifier.focusRequester(nextSourceFocusRequester),
                            onClick = { onTryNextStream?.invoke() }
                        )
                    }
                    if (state.phase == TorrentStreamPhase.ERROR && isGroqReady && onExplainErrorWithAi != null) {
                        GlassButton(
                            text = "Explicar con IA",
                            icon = ZuekoIcons.Sparkles,
                            onClick = {
                                onExplainErrorWithAi(request.title, state.errorMessage.ifBlank { "Torrent P2P sin pares activos" })
                            }
                        )
                    }
                    GlassButton(
                        text = "Cancelar",
                        icon = Icons.Default.Close,
                        accent = !showNextSourceQuickBtn,
                        modifier = Modifier.focusRequester(cancelFocusRequester),
                        onClick = onCancel
                    )
                    if (request.torrentMagnetOrHash.isNotBlank()) {
                        GlassButton(
                            text = "App externa",
                            icon = ZuekoIcons.ExternalPlayer,
                            onClick = {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(request.torrentMagnetOrHash)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Abrir torrent en app externa"))
                                }
                            }
                        )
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
                        itemsIndexed(channels, key = { idx, ch -> "${ch.streamKey}_$idx" }) { _, ch ->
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

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InPlayerStreamSourcesDialog(
    streams: List<com.zuekotv.app.data.model.VodAddonStream>,
    activeIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.58f, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Cambiar Fuente / Servidor (${streams.size})",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Color.White
                )
                Text(
                    text = "Cambia al instante entre enlaces HTTP directos conservando el minuto actual.",
                    color = ZuekoTextSecondary,
                    fontSize = 12.sp
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 370.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(streams.size, key = { "src_q_$it" }) { idx ->
                        val s = streams[idx]
                        val isActive = idx == activeIndex
                        GlassFocusableCard(
                            onClick = { onSelectIndex(idx) },
                            selected = isActive,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isActive) {
                                        Text(
                                            text = "● ACTIVA",
                                            color = ZuekoEmerald,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Text(
                                        text = s.addonName,
                                        color = ZuekoViolet,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "• ${s.languageBadge} • ${s.qualityBadge}",
                                        color = ZuekoSky,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = s.title,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                GlassButton(
                    text = "Cerrar",
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                )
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
