package com.zuekotv.app.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.zuekotv.app.ZuekoApplication
import com.zuekotv.app.data.model.AspectRatioMode
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.PlaybackRequest
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private data class TrackChoice(
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int
)

@OptIn(UnstableApi::class)
private fun createConfiguredExoPlayer(
    context: Context,
    request: PlaybackRequest
): ExoPlayer {
    val app = context.applicationContext as ZuekoApplication
    val headers = HashMap<String, String>(request.extraHeaders)
    if (!headers.keys.any { it.equals("User-Agent", ignoreCase = true) }) {
        headers["User-Agent"] = request.userAgent
    }

    val dataSourceFactory = OkHttpDataSource.Factory(app.repository.httpClient)
        .setDefaultRequestProperties(headers)

    val renderersFactory = DefaultRenderersFactory(context)
        .setEnableDecoderFallback(true)

    val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(12_000, 45_000, 1_500, 3_000)
        .build()

    return ExoPlayer.Builder(context, renderersFactory)
        .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
        .setLoadControl(loadControl)
        .build()
        .apply {
            setMediaItem(MediaItem.fromUri(request.streamUrl))
            if (request.startPositionMs > 0L && request.mediaType != MediaType.LIVE) {
                seekTo(request.startPositionMs)
            }
            playWhenReady = true
            prepare()
        }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
fun ProPlayerScreen(
    request: PlaybackRequest,
    isInPipMode: Boolean,
    onClose: () -> Unit,
    onSwitchRequest: (PlaybackRequest) -> Unit,
    onRecallLastChannel: () -> Unit,
    onMarkDeadChannel: (String) -> Unit,
    onSaveProgress: (PlaybackRequest, Long, Long, Boolean) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val isTv = LocalIsTvDevice.current
    val config = LocalConfiguration.current
    val isLandscape = config.screenWidthDp >= config.screenHeightDp

    var hudVisible by remember { mutableStateOf(true) }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    val rootFocusRequester = remember { FocusRequester() }

    // Playback & Error Reconnect States
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(request.startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var reconnectAttempt by remember { mutableIntStateOf(0) }
    var fatalStreamError by remember { mutableStateOf<String?>(null) }

    // Pro Controls State
    var aspectMode by remember { mutableStateOf(AspectRatioMode.FIT) }
    var showTracksDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }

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
    var activeAudioSlot by remember { mutableIntStateOf(0) } // 0 = primary, 1 = secondary
    var showSecondChannelPicker by remember { mutableStateOf(false) }

    // Gesture Feedback Overlay (Mobile Brightness / Volume / Double-Tap Seek)
    var gestureOverlayText by remember { mutableStateOf<String?>(null) }
    var gestureOverlayTick by remember { mutableIntStateOf(0) }

    // Netflix-style Next Episode Countdown
    val nextEpisodeReq = remember(request) {
        if (request.mediaType == MediaType.SERIES && request.episodeQueue.isNotEmpty()) {
            val idx = request.episodeQueue.indexOfFirst { it.streamKey == request.streamKey }
            if (idx >= 0 && idx + 1 < request.episodeQueue.size) request.episodeQueue[idx + 1] else null
        } else null
    }
    var nextEpCountdown by remember(request.streamKey) { mutableStateOf<Int?>(null) }
    var nextEpCancelled by remember(request.streamKey) { mutableStateOf(false) }

    // Primary ExoPlayer
    val primaryPlayer = remember(request.streamKey, request.streamUrl) {
        createConfiguredExoPlayer(context, request)
    }

    // Secondary ExoPlayer (only created when Multiview is active)
    val secondaryPlayer = remember(isMultiview, secondChannelReq?.streamKey) {
        val sec = secondChannelReq
        if (isMultiview && sec != null) {
            createConfiguredExoPlayer(context, sec)
        } else null
    }

    // Keep Screen On
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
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

    // Release secondary player cleanly when toggled off or swapped
    DisposableEffect(secondaryPlayer) {
        onDispose {
            secondaryPlayer?.release()
        }
    }

    // Primary Player Listener + Auto-Reconnect + Progress Persistence
    DisposableEffect(primaryPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    reconnectAttempt = 0
                    fatalStreamError = null
                    durationMs = primaryPlayer.duration.coerceAtLeast(0L)
                }
                if (playbackState == Player.STATE_ENDED) {
                    onSaveProgress(request, primaryPlayer.currentPosition, primaryPlayer.duration, true)
                    if (nextEpisodeReq != null && !nextEpCancelled && nextEpCountdown == null) {
                        nextEpCountdown = 5
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (reconnectAttempt < 5) {
                    reconnectAttempt += 1
                } else {
                    fatalStreamError = error.localizedMessage ?: "Señal caída o formato no soportado"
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

    // Auto-Reconnect Coroutine on Stream Drop
    LaunchedEffect(reconnectAttempt) {
        if (reconnectAttempt in 1..5) {
            delay(reconnectAttempt * 1_600L)
            val resumePos = primaryPlayer.currentPosition
            primaryPlayer.prepare()
            if (request.mediaType != MediaType.LIVE && resumePos > 0) {
                primaryPlayer.seekTo(resumePos)
            }
            primaryPlayer.play()
        }
    }

    // Periodic Position Poll + Periodic Progress Save + Next Episode Detection
    LaunchedEffect(primaryPlayer, nextEpisodeReq, nextEpCancelled) {
        var ticks = 0
        while (true) {
            currentPosMs = primaryPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = primaryPlayer.duration.coerceAtLeast(0L)

            if (nextEpisodeReq != null &&
                !nextEpCancelled &&
                nextEpCountdown == null &&
                durationMs > 60_000L &&
                durationMs - currentPosMs in 1L..14_000L
            ) {
                nextEpCountdown = 5
            }

            ticks++
            if (ticks % 8 == 0 && primaryPlayer.isPlaying) {
                onSaveProgress(request, currentPosMs, durationMs, false)
            }
            delay(500L)
        }
    }

    // Countdown for Netflix-style Next Episode
    LaunchedEffect(nextEpCountdown) {
        val currentCount = nextEpCountdown ?: return@LaunchedEffect
        if (currentCount <= 0) {
            nextEpisodeReq?.let { onSwitchRequest(it) }
        } else {
            delay(1_000L)
            if (nextEpCountdown != null && !nextEpCancelled) {
                nextEpCountdown = currentCount - 1
            }
        }
    }

    // Sleep Timer Countdown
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

    // Auto-hide HUD after 4.5 seconds of inactivity
    LaunchedEffect(hudVisible, hudInteractionTick, isPlaying) {
        if (hudVisible && isPlaying && fatalStreamError == null) {
            delay(4_500L)
            hudVisible = false
        }
    }

    // Auto-hide gesture badge
    LaunchedEffect(gestureOverlayTick) {
        if (gestureOverlayText != null) {
            delay(1_200L)
            gestureOverlayText = null
        }
    }

    LaunchedEffect(Unit) {
        runCatching { rootFocusRequester.requestFocus() }
    }

    BackHandler {
        if (hudVisible && isTv) {
            hudVisible = false
        } else {
            onClose()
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

    fun openInExternalPlayer() {
        runCatching {
            val uri = Uri.parse(request.streamUrl)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/*")
                putExtra("title", request.title)
                putExtra("headers", arrayOf("User-Agent", request.userAgent))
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

    // Mobile Brightness & Volume State Helpers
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
            .onKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyUp) return@onKeyEvent false
                when (ev.key) {
                    Key.DirectionUp -> {
                        if (!hudVisible && request.mediaType == MediaType.LIVE && !isMultiview) {
                            zapLiveChannel(-1)
                            true
                        } else false
                    }
                    Key.DirectionDown -> {
                        if (!hudVisible && request.mediaType == MediaType.LIVE && !isMultiview) {
                            zapLiveChannel(+1)
                            true
                        } else false
                    }
                    Key.DirectionLeft -> {
                        if (isMultiview) {
                            activeAudioSlot = 0
                            gestureOverlayText = "Audio: Pantalla 1 (${request.title})"
                            gestureOverlayTick++
                            true
                        } else if (!hudVisible && request.mediaType != MediaType.LIVE) {
                            primaryPlayer.seekTo((primaryPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                            gestureOverlayText = "⏪ -10s"
                            gestureOverlayTick++
                            true
                        } else false
                    }
                    Key.DirectionRight -> {
                        if (isMultiview) {
                            activeAudioSlot = 1
                            gestureOverlayText = "Audio: Pantalla 2 (${secondChannelReq?.title ?: ""})"
                            gestureOverlayTick++
                            true
                        } else if (!hudVisible && request.mediaType != MediaType.LIVE) {
                            primaryPlayer.seekTo(primaryPlayer.currentPosition + 10_000L)
                            gestureOverlayText = "⏩ +10s"
                            gestureOverlayTick++
                            true
                        } else false
                    }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (!hudVisible) {
                            hudVisible = true
                            hudInteractionTick++
                            true
                        } else false
                    }
                    Key.MediaPlayPause, Key.Spacebar -> {
                        if (primaryPlayer.isPlaying) primaryPlayer.pause() else primaryPlayer.play()
                        true
                    }
                    Key.MediaPrevious, Key.Captions -> {
                        if (request.mediaType == MediaType.LIVE) {
                            onRecallLastChannel()
                            true
                        } else false
                    }
                    else -> false
                }
            }
            .focusable()
            .pointerInput(isTv, isMultiview, request.mediaType) {
                if (!isTv && !isMultiview) {
                    detectTapGestures(
                        onTap = {
                            hudVisible = !hudVisible
                            hudInteractionTick++
                        },
                        onDoubleTap = { offset ->
                            if (request.mediaType != MediaType.LIVE) {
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
            .pointerInput(isTv, isMultiview) {
                if (!isTv && !isMultiview) {
                    var dragStartX = 0f
                    detectVerticalDragGestures(
                        onDragStart = { start -> dragStartX = start.x },
                        onVerticalDrag = { _, dragAmount ->
                            val delta = -dragAmount / size.height.coerceAtLeast(1).toFloat()
                            if (dragStartX < size.width * 0.5f) {
                                // Left half -> Brightness
                                brightnessFloat = (brightnessFloat + delta).coerceIn(0.05f, 1f)
                                activity?.window?.let { win ->
                                    val lp = win.attributes
                                    lp.screenBrightness = brightnessFloat
                                    win.attributes = lp
                                }
                                gestureOverlayText = "☀ Brillo: ${(brightnessFloat * 100).roundToInt()}%"
                                gestureOverlayTick++
                            } else {
                                // Right half -> Audio Volume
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
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Multiview Split Screen (Side-by-Side on TV/Landscape, Top/Bottom on Portrait Mobile)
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
                            activeAudioSlot = 0
                            hudVisible = true
                            hudInteractionTick++
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MultiviewSlot(
                        title = secondChannelReq?.title ?: "Seleccionar Canal 2",
                        player = secondaryPlayer,
                        isActiveAudio = activeAudioSlot == 1,
                        onSelectAudio = {
                            if (secondChannelReq == null) {
                                showSecondChannelPicker = true
                            } else {
                                activeAudioSlot = 1
                                hudVisible = true
                                hudInteractionTick++
                            }
                        },
                        onChangeChannel = { showSecondChannelPicker = true },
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
                            activeAudioSlot = 0
                            hudVisible = true
                            hudInteractionTick++
                        },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                    MultiviewSlot(
                        title = secondChannelReq?.title ?: "Seleccionar Canal 2",
                        player = secondaryPlayer,
                        isActiveAudio = activeAudioSlot == 1,
                        onSelectAudio = {
                            if (secondChannelReq == null) {
                                showSecondChannelPicker = true
                            } else {
                                activeAudioSlot = 1
                                hudVisible = true
                                hudInteractionTick++
                            }
                        },
                        onChangeChannel = { showSecondChannelPicker = true },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }

        // --- Buffering / Auto-Reconnect Indicator ---
        if (!isInPipMode && (isBuffering || reconnectAttempt > 0) && fatalStreamError == null) {
            GlassPanel(
                modifier = Modifier.align(Alignment.Center),
                extraOpacityBoost = 0.35f
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = ZuekoCyan,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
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
                extraOpacityBoost = 0.45f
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
                        text = fatalStreamError.orEmpty(),
                        color = ZuekoTextSecondary,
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
                    .padding(top = 74.dp),
                shape = RoundedCornerShape(50),
                extraOpacityBoost = 0.40f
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

        // --- Netflix-style "Siguiente episodio en 5s" Floating Card ---
        if (!isInPipMode && nextEpCountdown != null && nextEpisodeReq != null && !nextEpCancelled) {
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = if (hudVisible) 136.dp else 28.dp)
                    .width(340.dp),
                extraOpacityBoost = 0.45f
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Siguiente episodio en ${nextEpCountdown}s",
                        color = ZuekoCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = nextEpisodeReq.title,
                        color = Color.White,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Reproducir ahora",
                            accent = true,
                            onClick = { onSwitchRequest(nextEpisodeReq) }
                        )
                        GlassButton(
                            text = "Cancelar",
                            onClick = {
                                nextEpCancelled = true
                                nextEpCountdown = null
                            }
                        )
                    }
                }
            }
        }

        // --- Liquid Glass Player HUD (Hidden automatically in PiP mode) ---
        if (!isInPipMode && hudVisible) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.80f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassButton(
                        text = "Atrás",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onClose,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = request.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (request.subtitle.isNotBlank()) {
                            Text(
                                text = request.subtitle,
                                color = ZuekoSky,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }

                    if (sleepRemainingSec > 0) {
                        GlassPanel(
                            shape = RoundedCornerShape(50),
                            extraOpacityBoost = 0.25f,
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            Text(
                                text = "⏱ ${sleepRemainingSec / 60}:${"%02d".format(sleepRemainingSec % 60)}",
                                color = ZuekoAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (request.mediaType == MediaType.LIVE) {
                        GlassPanel(shape = RoundedCornerShape(50), extraOpacityBoost = 0.30f) {
                            Text(
                                text = "● EN VIVO",
                                color = ZuekoEmerald,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Bottom Pro Controls Bar
                GlassPanel(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp),
                    extraOpacityBoost = 0.32f
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Seek bar for Movies & Series
                        if (request.mediaType != MediaType.LIVE && durationMs > 0L) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = formatDurationMs(currentPosMs),
                                    color = Color.White,
                                    fontSize = 12.sp
                                )
                                Slider(
                                    value = currentPosMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                                    onValueChange = { newPos ->
                                        hudInteractionTick++
                                        currentPosMs = newPos.toLong()
                                        primaryPlayer.seekTo(currentPosMs)
                                    },
                                    valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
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
                                    text = formatDurationMs(durationMs),
                                    color = ZuekoTextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Action Buttons Row
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassButton(
                                text = if (isPlaying) "Pausar" else "Reproducir",
                                icon = if (isPlaying) ZuekoIcons.Pause else Icons.Default.PlayArrow,
                                accent = true,
                                onClick = {
                                    hudInteractionTick++
                                    if (primaryPlayer.isPlaying) primaryPlayer.pause() else primaryPlayer.play()
                                }
                            )

                            // +85s Skip Intro for Series / Movies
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
                            }

                            // Next Episode manual button if available
                            if (nextEpisodeReq != null) {
                                GlassButton(
                                    text = "Sig. Episodio",
                                    icon = ZuekoIcons.Series,
                                    onClick = { onSwitchRequest(nextEpisodeReq) }
                                )
                            }

                            // TV Live Zapping & Last Channel Recall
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
                                    text = if (isMultiview) "Salir Multivista" else "Multivista (2 TV)",
                                    icon = ZuekoIcons.Multiview,
                                    accent = isMultiview,
                                    onClick = {
                                        hudInteractionTick++
                                        if (!isMultiview) {
                                            isMultiview = true
                                            if (secondChannelReq == null) {
                                                showSecondChannelPicker = true
                                            }
                                        } else {
                                            isMultiview = false
                                        }
                                    }
                                )
                                if (isMultiview) {
                                    GlassButton(
                                        text = "Cambiar Canal 2",
                                        onClick = { showSecondChannelPicker = true }
                                    )
                                }
                            }

                            // Audio & Subtitles Selector
                            GlassButton(
                                text = "Audio / Sub",
                                icon = ZuekoIcons.Subtitles,
                                onClick = {
                                    hudInteractionTick++
                                    showTracksDialog = true
                                }
                            )

                            // Aspect Ratio Switcher
                            GlassButton(
                                text = " Formato: ${aspectMode.label}",
                                icon = ZuekoIcons.AspectRatio,
                                onClick = {
                                    hudInteractionTick++
                                    aspectMode = aspectMode.next()
                                    gestureOverlayText = "Relación de aspecto: ${aspectMode.label}"
                                    gestureOverlayTick++
                                }
                            )

                            // Sleep Timer
                            GlassButton(
                                text = "Sleep Timer",
                                icon = ZuekoIcons.SleepTimer,
                                onClick = {
                                    hudInteractionTick++
                                    showSleepDialog = true
                                }
                            )

                            // Picture-in-Picture (Mobile / Tablet)
                            if (!isTv && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                GlassButton(
                                    text = "PiP",
                                    icon = ZuekoIcons.Pip,
                                    onClick = { enterPipIfSupported() }
                                )
                            }

                            // External Player fallback (VLC / MX Player)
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
    }

    // --- Audio & Subtitles Track Selector Dialog ---
    if (showTracksDialog) {
        TrackSelectorDialog(
            player = primaryPlayer,
            onDismiss = { showTracksDialog = false }
        )
    }

    // --- Sleep Timer Dialog ---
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

    // --- Second Channel Picker for Multiview ---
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

@OptIn(UnstableApi::class)
@Composable
private fun ExoSurfaceBox(
    player: ExoPlayer,
    aspectMode: AspectRatioMode,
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
                PlayerView(ctx).apply {
                    useController = false
                    keepScreenOn = true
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

@OptIn(UnstableApi::class)
@Composable
private fun TrackSelectorDialog(
    player: ExoPlayer,
    onDismiss: () -> Unit
) {
    val tracks: Tracks = player.currentTracks
    val audioChoices = remember(tracks) { extractTrackChoices(tracks, C.TRACK_TYPE_AUDIO) }
    val textChoices = remember(tracks) { extractTrackChoices(tracks, C.TRACK_TYPE_TEXT) }

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.55f, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Pistas de Audio y Subtítulos", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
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
                Text("Subtítulos", color = ZuekoCyan, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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
