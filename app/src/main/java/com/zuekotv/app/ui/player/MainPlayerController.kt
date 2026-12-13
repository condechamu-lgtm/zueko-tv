package com.zuekotv.app.ui.player

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.MainThread
import androidx.annotation.OptIn
import androidx.compose.runtime.Immutable
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackSelectionParameters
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
import com.zuekotv.app.data.model.BufferProfile
import com.zuekotv.app.data.model.ExternalSubtitleTrack
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.PlaybackRequest
import com.zuekotv.app.data.model.PreferredAudioLang
import com.zuekotv.app.data.model.PreferredSubtitleLang
import com.zuekotv.app.util.StreamPlayerHttp

internal enum class SourceFallbackStage {
    AUTO,
    FORCE_HLS,
    FORCE_PROGRESSIVE_TS,
    FORCE_DEFAULT_HTTP_CROSS_PROTOCOL
}

/**
 * v1.4.0 PRO — Pure-Kotlin strict single-surface handoff coordinator.
 * Guarantees an [ExoPlayer] instance is NEVER attached to two surfaces simultaneously and is ALWAYS
 * detached from its active surface BEFORE `player.release()` is invoked.
 */
class PlayerViewHandoffCoordinator<V : Any>(
    private val onDetach: (V) -> Unit
) {
    private var activeViewRef: java.lang.ref.WeakReference<V>? = null
    var activeAttachmentCount: Int = 0
        private set
    var handoffOperations: Int = 0
        private set

    fun currentView(): V? = activeViewRef?.get()

    fun bind(newView: V, onAttach: (V) -> Unit) {
        val previous = activeViewRef?.get()
        if (previous != null && previous !== newView) {
            runCatching { onDetach(previous) }
            activeAttachmentCount = 0
            handoffOperations++
        }
        activeViewRef = java.lang.ref.WeakReference(newView)
        runCatching { onAttach(newView) }
        activeAttachmentCount = 1
    }

    fun unbind(view: V) {
        runCatching { onDetach(view) }
        val current = activeViewRef?.get()
        if (current === view || current == null) {
            activeViewRef = null
            activeAttachmentCount = 0
        }
    }

    fun detachAll() {
        val current = activeViewRef?.get()
        activeViewRef = null
        activeAttachmentCount = 0
        if (current != null) {
            runCatching { onDetach(current) }
        }
    }
}

/**
 * v1.3.1 / v1.4.0 — Compact payload for saving Room v7 playback memory (avoids an 8-arg Function8 lambda
 * that R8 could signature-narrow against ComposableLambdaImpl).
 */
@Immutable
data class PlaybackMemorySnapshot(
    val request: PlaybackRequest,
    val positionMs: Long,
    val durationMs: Long,
    val audioTrackLabel: String,
    val audioLang: String,
    val subtitleLabel: String,
    val subtitleLang: String,
    val subtitleOffsetMs: Long
)

/**
 * v1.4.0 PRO — Single-instance MainThread ExoPlayer controller owned by MainViewModel.
 *
 * Guarantees:
 *  1. Strictly ONE primary [ExoPlayer] instance at a time (never two primary hardware decoders during
 *     channel zapping, 5 s silent failover, or fullscreen <-> Mini-Vista transitions).
 *  2. Strictly ONE attached [androidx.media3.ui.PlayerView] via [viewHandoff], always detached before release.
 *  3. Pure [getOrCreatePlayer] without media-loading side effects during Compose composition; stream setup
 *     runs inside `LaunchedEffect` on [Looper.getMainLooper] via [configureIfChanged].
 *  4. Hardened OkHttp + DefaultHttpDataSource (`setAllowCrossProtocolRedirects(true)`) + `#EXTVLCOPT` safety.
 */
@OptIn(UnstableApi::class)
class MainPlayerController(context: Context) {

    private val appContext: Context = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private data class ActiveStreamSignature(
        val streamKey: String,
        val streamUrl: String,
        val activeStreamIndex: Int,
        val externalSubtitles: List<ExternalSubtitleTrack>
    )

    private var primaryExoPlayer: ExoPlayer? = null
    private var activeBufferProfile: BufferProfile? = null
    private var activeSignature: ActiveStreamSignature? = null
    private var activeAudioPref: PreferredAudioLang? = null
    private var activeSubPref: PreferredSubtitleLang? = null

    private val viewHandoff = PlayerViewHandoffCoordinator<androidx.media3.ui.PlayerView> { pv ->
        pv.player = null
    }

    @Volatile
    var audioOnlyBackgroundKeepAlive: Boolean = false

    fun isCurrentActivePlayer(player: ExoPlayer): Boolean = primaryExoPlayer === player

    @MainThread
    fun bindPlayerView(view: androidx.media3.ui.PlayerView, player: ExoPlayer) {
        viewHandoff.bind(view) { target ->
            if (target.player !== player) {
                target.player = player
            }
        }
    }

    @MainThread
    fun unbindPlayerView(view: androidx.media3.ui.PlayerView) {
        viewHandoff.unbind(view)
    }

    /**
     * Pure instance lookup/creation on [Looper.getMainLooper]. Safe to invoke without triggering
     * synchronous `Player.Listener` callbacks mid-composition.
     */
    @MainThread
    fun getOrCreatePlayer(bufferProfile: BufferProfile): ExoPlayer {
        check(Looper.myLooper() == Looper.getMainLooper()) {
            "ExoPlayer must be accessed strictly on Dispatchers.Main"
        }

        val existing = primaryExoPlayer
        if (existing != null && activeBufferProfile != bufferProfile) {
            releaseInternal(existing)
            primaryExoPlayer = null
            activeSignature = null
        }

        return primaryExoPlayer ?: buildNewExoPlayer(
            context = appContext,
            bufferProfile = bufferProfile
        ).also {
            primaryExoPlayer = it
            activeBufferProfile = bufferProfile
            activeSignature = null
        }
    }

    /**
     * Configures the active [MediaSource] and track preferences strictly on [Looper.getMainLooper].
     * Designed to be invoked from `LaunchedEffect` (outside Compose composition).
     */
    @MainThread
    fun configureIfChanged(
        player: ExoPlayer,
        request: PlaybackRequest,
        preferredAudioLang: PreferredAudioLang,
        preferredSubtitleLang: PreferredSubtitleLang
    ) {
        check(Looper.myLooper() == Looper.getMainLooper()) {
            "ExoPlayer must be configured strictly on Dispatchers.Main"
        }
        if (primaryExoPlayer !== player) return

        val nextSig = ActiveStreamSignature(
            streamKey = request.streamKey,
            streamUrl = request.streamUrl,
            activeStreamIndex = request.activeStreamIndex,
            externalSubtitles = request.externalSubtitles
        )

        if (activeSignature != nextSig) {
            activeSignature = nextSig
            activeAudioPref = preferredAudioLang
            activeSubPref = preferredSubtitleLang

            runCatching {
                applyDefaultTrackPreferences(player, preferredAudioLang, preferredSubtitleLang, clearOverrides = true)
            }
            runCatching {
                player.stop()
                player.setMediaSource(
                    buildSafeIptvMediaSource(
                        context = appContext,
                        request = request,
                        stage = SourceFallbackStage.AUTO
                    )
                )
                if (request.startPositionMs > 0L && request.mediaType != MediaType.LIVE) {
                    player.seekTo(request.startPositionMs)
                } else {
                    player.seekToDefaultPosition()
                }
                player.playWhenReady = true
                player.prepare()
            }
        } else if (activeAudioPref != preferredAudioLang || activeSubPref != preferredSubtitleLang) {
            activeAudioPref = preferredAudioLang
            activeSubPref = preferredSubtitleLang
            runCatching {
                applyDefaultTrackPreferences(player, preferredAudioLang, preferredSubtitleLang, clearOverrides = false)
            }
        }
    }

    @MainThread
    fun acquireAndConfigure(
        request: PlaybackRequest,
        bufferProfile: BufferProfile,
        preferredAudioLang: PreferredAudioLang,
        preferredSubtitleLang: PreferredSubtitleLang
    ): ExoPlayer {
        val player = getOrCreatePlayer(bufferProfile)
        configureIfChanged(player, request, preferredAudioLang, preferredSubtitleLang)
        return player
    }

    fun stopForPrebuffer() {
        runOnMainImmediate {
            activeSignature = null
            primaryExoPlayer?.let { p ->
                runCatching {
                    p.stop()
                    p.clearMediaItems()
                }
            }
        }
    }

    fun release() {
        runOnMainImmediate {
            audioOnlyBackgroundKeepAlive = false
            val p = primaryExoPlayer
            primaryExoPlayer = null
            activeBufferProfile = null
            activeSignature = null
            activeAudioPref = null
            activeSubPref = null
            if (p != null) {
                releaseInternal(p)
            } else {
                viewHandoff.detachAll()
            }
        }
    }

    @MainThread
    private fun releaseInternal(player: ExoPlayer) {
        // Always detach surface first so PlayerView never touches a released ExoPlayer
        viewHandoff.detachAll()
        runCatching { player.stop() }
        runCatching { player.clearMediaItems() }
        runCatching { player.release() }
    }

    private inline fun runOnMainImmediate(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post { block() }
        }
    }

    companion object {

        internal fun buildExtractorsFactory(): DefaultExtractorsFactory {
            return DefaultExtractorsFactory()
                .setConstantBitrateSeekingEnabled(true)
                .setTsExtractorMode(TsExtractor.MODE_MULTI_PMT)
                .setTsExtractorFlags(
                    DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
                        DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS
                )
                .setTsExtractorTimestampSearchBytes(3600 * TsExtractor.TS_PACKET_SIZE)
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

        const val FAST_START_MIN_BUFFER_MS = 15_000
        const val FAST_START_MAX_BUFFER_MS = 35_000
        const val FAST_START_BUFFER_FOR_PLAYBACK_MS = 1_500
        const val FAST_START_BUFFER_AFTER_REBUFFER_MS = 3_000

        @MainThread
        internal fun buildNewExoPlayer(
            context: Context,
            bufferProfile: BufferProfile
        ): ExoPlayer {
            val appCtx = context.applicationContext
            val renderersFactory = DefaultRenderersFactory(appCtx)
                .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
                .setEnableDecoderFallback(true)

            val minBuf = if (bufferProfile == BufferProfile.TURBO_INSTANT) FAST_START_MIN_BUFFER_MS else bufferProfile.minBufferMs
            val maxBuf = if (bufferProfile == BufferProfile.TURBO_INSTANT) FAST_START_MAX_BUFFER_MS else bufferProfile.maxBufferMs
            val playBuf = if (bufferProfile == BufferProfile.TURBO_INSTANT) FAST_START_BUFFER_FOR_PLAYBACK_MS else bufferProfile.bufferForPlaybackMs
            val rebuf = if (bufferProfile == BufferProfile.TURBO_INSTANT) FAST_START_BUFFER_AFTER_REBUFFER_MS else bufferProfile.bufferForPlaybackAfterRebufferMs

            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    minBuf,
                    maxBuf,
                    playBuf,
                    rebuf
                )
                .setTargetBufferBytes(bufferProfile.targetBufferBytes)
                .setPrioritizeTimeOverSizeThresholds(false)
                .build()

            val defaultHttpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(StreamPlayerHttp.DEFAULT_IPTV_USER_AGENT)
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(StreamPlayerHttp.DEFAULT_HTTP_TIMEOUT_MS)
                .setReadTimeoutMs(StreamPlayerHttp.DEFAULT_HTTP_TIMEOUT_MS)
            val dataSourceFactory = DefaultDataSource.Factory(appCtx, defaultHttpFactory)

            return ExoPlayer.Builder(appCtx, renderersFactory)
                .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory, buildExtractorsFactory()))
                .setLoadControl(loadControl)
                .setLooper(Looper.getMainLooper())
                .build()
        }

        @MainThread
        internal fun applyDefaultTrackPreferences(
            player: ExoPlayer,
            preferredAudioLang: PreferredAudioLang,
            preferredSubtitleLang: PreferredSubtitleLang,
            clearOverrides: Boolean
        ) {
            val baseParams: TrackSelectionParameters = player.trackSelectionParameters
            val paramsBuilder = baseParams.buildUpon()
            if (clearOverrides) {
                paramsBuilder.clearOverrides()
            }
            if (preferredAudioLang.isoCodes.isNotEmpty()) {
                paramsBuilder.setPreferredAudioLanguages(*preferredAudioLang.isoCodes.toTypedArray())
            }
            if (preferredSubtitleLang == PreferredSubtitleLang.DISABLED) {
                paramsBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            } else {
                paramsBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                if (preferredSubtitleLang.isoCodes.isNotEmpty()) {
                    paramsBuilder.setPreferredTextLanguages(*preferredSubtitleLang.isoCodes.toTypedArray())
                }
            }
            player.trackSelectionParameters = paramsBuilder.build()
            if (clearOverrides) {
                player.setPlaybackSpeed(1.0f)
            }
        }

        /**
         * Builds a hardened [MediaSource] via [DefaultMediaSourceFactory] + [DefaultHttpDataSource.Factory]
         * (`allowCrossProtocolRedirects = true`, `15_000 ms` timeouts, `"VLC/3.0.18 LibVLC/3.0.18"` default UA)
         * supporting HLS (`.m3u8`), MPEG-TS (`.ts` with or without extension), MP4, and MKV + external subtitles.
         */
        internal fun buildSafeIptvMediaSource(
            context: Context,
            request: PlaybackRequest,
            stage: SourceFallbackStage,
            useVlcFallbackUa: Boolean = false,
            subtitleNegativeClipUs: Long = 0L
        ): MediaSource {
            val appCtx = context.applicationContext
            val spec = StreamPlayerHttp.parseStreamSpec(
                rawUrl = request.streamUrl,
                configuredUserAgent = request.userAgent,
                extraHeaders = request.extraHeaders,
                useVlcFallbackUa = useVlcFallbackUa
            )

            val rawCleanUrl = spec.cleanUrl.ifBlank { "http://127.0.0.1:0/empty-stream" }
            val targetUrl = if (
                stage == SourceFallbackStage.FORCE_PROGRESSIVE_TS &&
                rawCleanUrl.contains("/live/") &&
                rawCleanUrl.endsWith(".m3u8", ignoreCase = true)
            ) {
                rawCleanUrl.dropLast(5) + ".ts"
            } else {
                rawCleanUrl
            }

            val safeUa = StreamPlayerHttp.sanitizeUserAgent(spec.userAgent, StreamPlayerHttp.DEFAULT_IPTV_USER_AGENT)
            val safeHeaders = LinkedHashMap<String, String>(spec.headers.size)
            spec.headers.forEach { (k, v) ->
                val ck = StreamPlayerHttp.sanitizeHeaderName(k)
                val cv = StreamPlayerHttp.sanitizeHeaderValue(
                    v,
                    isUrlLike = ck.equals("Referer", ignoreCase = true) || ck.equals("Origin", ignoreCase = true)
                )
                if (ck.isNotEmpty() && cv.isNotEmpty()) {
                    safeHeaders[ck] = cv
                }
            }

            // Primary: DefaultHttpDataSource.Factory(allowCrossProtocolRedirects=true, 15_000ms, VLC/3.0.18)
            // Fallback stage FORCE_DEFAULT_HTTP_CROSS_PROTOCOL tries OkHttpDataSource permissive-SSL if self-signed HTTPS failed
            val dataSourceFactory: androidx.media3.datasource.DataSource.Factory =
                if (stage == SourceFallbackStage.FORCE_DEFAULT_HTTP_CROSS_PROTOCOL) {
                    val okHttp = OkHttpDataSource.Factory(StreamPlayerHttp.streamingOkHttpClient)
                        .setUserAgent(safeUa)
                        .apply {
                            if (safeHeaders.isNotEmpty()) {
                                setDefaultRequestProperties(safeHeaders)
                            }
                        }
                    DefaultDataSource.Factory(appCtx, okHttp)
                } else {
                    val defaultHttp = StreamPlayerHttp.buildNullSafeHttpDataSourceFactory(
                        spec = spec,
                        connectTimeoutMs = StreamPlayerHttp.DEFAULT_HTTP_TIMEOUT_MS,
                        readTimeoutMs = StreamPlayerHttp.DEFAULT_HTTP_TIMEOUT_MS
                    )
                    DefaultDataSource.Factory(appCtx, defaultHttp)
                }

            val extractorsFactory = buildExtractorsFactory()
            val safeUri = runCatching { Uri.parse(targetUrl) }.getOrElse { Uri.parse("http://127.0.0.1:0/invalid-uri") }
            val lowerPath = targetUrl.lowercase().substringBefore('?')
            val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)

            val baseSource: MediaSource = when (stage) {
                SourceFallbackStage.FORCE_HLS -> {
                    val hlsItem = MediaItem.Builder()
                        .setUri(safeUri)
                        .setMimeType(MimeTypes.APPLICATION_M3U8)
                        .build()
                    mediaSourceFactory.createMediaSource(hlsItem)
                }
                SourceFallbackStage.FORCE_PROGRESSIVE_TS -> {
                    ProgressiveMediaSource.Factory(dataSourceFactory, extractorsFactory)
                        .createMediaSource(MediaItem.fromUri(safeUri))
                }
                SourceFallbackStage.AUTO,
                SourceFallbackStage.FORCE_DEFAULT_HTTP_CROSS_PROTOCOL -> {
                    val itemBuilder = MediaItem.Builder().setUri(safeUri)
                    when {
                        lowerPath.endsWith(".m3u8") || lowerPath.contains(".m3u8/") ->
                            itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
                        lowerPath.endsWith(".mpd") ->
                            itemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
                    }
                    // DefaultMediaSourceFactory natively handles HLS (.m3u8), MPEG-TS (.ts with or without extension), MP4, and MKV
                    mediaSourceFactory.createMediaSource(itemBuilder.build())
                }
            }

            val validSubs = request.externalSubtitles.filter { it.url.isNotBlank() }.take(14)
            if (validSubs.isEmpty()) {
                return baseSource
            }

            // Isolated external subtitle loading: any malformed subtitle URL is skipped without failing video playback
            return runCatching {
                val httpSubFactory = DefaultHttpDataSource.Factory()
                    .setUserAgent(StreamPlayerHttp.sanitizeUserAgent(safeUa, "Mozilla/5.0 ZuekoTV/1.4.0"))
                    .setAllowCrossProtocolRedirects(true)
                    .setConnectTimeoutMs(15_000)
                    .setReadTimeoutMs(20_000)
                val subFactory = SingleSampleMediaSource.Factory(
                    DefaultDataSource.Factory(context.applicationContext, httpSubFactory)
                )

                val subSources = validSubs.mapIndexedNotNull { index, sub ->
                    runCatching {
                        val subUri = Uri.parse(sub.url.trim())
                        val builder = MediaItem.SubtitleConfiguration.Builder(subUri)
                            .setMimeType(guessSubtitleMimeType(sub.url))
                            .setSelectionFlags(if (index == 0) C.SELECTION_FLAG_DEFAULT else 0)
                        if (sub.language.isNotBlank()) builder.setLanguage(sub.language.trim())
                        if (sub.label.isNotBlank()) builder.setLabel(sub.label.trim())
                        val rawSubSource: MediaSource = subFactory.createMediaSource(builder.build(), C.TIME_UNSET)
                        if (subtitleNegativeClipUs > 0L) {
                            ClippingMediaSource(rawSubSource, subtitleNegativeClipUs, C.TIME_END_OF_SOURCE)
                        } else {
                            rawSubSource
                        }
                    }.getOrNull()
                }

                if (subSources.isEmpty()) baseSource
                else MergingMediaSource(baseSource, *subSources.toTypedArray())
            }.getOrDefault(baseSource)
        }
    }
}
