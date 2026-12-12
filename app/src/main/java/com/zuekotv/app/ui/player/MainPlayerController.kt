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
    FORCE_PROGRESSIVE_TS
}

/**
 * v1.3.1 — Compact payload for saving Room v7 playback memory (avoids an 8-arg Function8 lambda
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
 * v1.3.1 — Single-instance MainThread ExoPlayer controller owned by MainViewModel.
 *
 * Guarantees:
 *  1. Strictly ONE primary [ExoPlayer] instance at a time (never two primary hardware decoders during
 *     channel zapping, 5 s TV Colombia silent failover, or fullscreen <-> Mini-Vista transitions).
 *  2. Every creation, MediaSource swap, stop, and release runs on [Looper.getMainLooper].
 *  3. Hardened OkHttp + DefaultHttpDataSource header/redirect handling (null/blank/accent-safe).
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

    fun isCurrentActivePlayer(player: ExoPlayer): Boolean = primaryExoPlayer === player

    @MainThread
    fun acquireAndConfigure(
        request: PlaybackRequest,
        bufferProfile: BufferProfile,
        preferredAudioLang: PreferredAudioLang,
        preferredSubtitleLang: PreferredSubtitleLang
    ): ExoPlayer {
        check(Looper.myLooper() == Looper.getMainLooper()) {
            "ExoPlayer must be accessed strictly on Dispatchers.Main"
        }

        val existing = primaryExoPlayer
        if (existing != null && activeBufferProfile != bufferProfile) {
            releaseInternal(existing)
            primaryExoPlayer = null
            activeSignature = null
        }

        val player = primaryExoPlayer ?: buildNewExoPlayer(
            context = appContext,
            bufferProfile = bufferProfile
        ).also {
            primaryExoPlayer = it
            activeBufferProfile = bufferProfile
            activeSignature = null
        }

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
            val p = primaryExoPlayer
            primaryExoPlayer = null
            activeBufferProfile = null
            activeSignature = null
            activeAudioPref = null
            activeSubPref = null
            if (p != null) {
                releaseInternal(p)
            }
        }
    }

    @MainThread
    private fun releaseInternal(player: ExoPlayer) {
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

        @MainThread
        internal fun buildNewExoPlayer(
            context: Context,
            bufferProfile: BufferProfile
        ): ExoPlayer {
            val appCtx = context.applicationContext
            val renderersFactory = DefaultRenderersFactory(appCtx)
                .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
                .setEnableDecoderFallback(true)

            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    bufferProfile.minBufferMs,
                    bufferProfile.maxBufferMs,
                    bufferProfile.bufferForPlaybackMs,
                    bufferProfile.bufferForPlaybackAfterRebufferMs
                )
                .setTargetBufferBytes(bufferProfile.targetBufferBytes)
                .setPrioritizeTimeOverSizeThresholds(false)
                .build()

            val safeDefaultUa = StreamPlayerHttp.sanitizeUserAgent(StreamPlayerHttp.DEFAULT_IPTV_USER_AGENT)
            val dataSourceFactory = OkHttpDataSource.Factory(StreamPlayerHttp.streamingOkHttpClient)
                .setUserAgent(safeDefaultUa)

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
         * Builds a hardened [MediaSource] for HLS / TS / MP4 / MKV + external subtitles.
         * Never throws on null/empty/malformed headers or broken external subtitle URLs.
         */
        internal fun buildSafeIptvMediaSource(
            context: Context,
            request: PlaybackRequest,
            stage: SourceFallbackStage,
            useVlcFallbackUa: Boolean = false,
            subtitleNegativeClipUs: Long = 0L
        ): MediaSource {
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

            val safeUa = StreamPlayerHttp.sanitizeUserAgent(spec.userAgent)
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

            val dataSourceFactory = OkHttpDataSource.Factory(StreamPlayerHttp.streamingOkHttpClient)
                .setUserAgent(safeUa)
                .apply {
                    if (safeHeaders.isNotEmpty()) {
                        setDefaultRequestProperties(safeHeaders)
                    }
                }

            val extractorsFactory = buildExtractorsFactory()
            val safeUri = runCatching { Uri.parse(targetUrl) }.getOrElse { Uri.parse("http://127.0.0.1:0/invalid-uri") }
            val mediaItem = MediaItem.fromUri(safeUri)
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

            val validSubs = request.externalSubtitles.filter { it.url.isNotBlank() }.take(14)
            if (validSubs.isEmpty()) {
                return baseSource
            }

            // Isolated external subtitle loading: any malformed subtitle URL is skipped without failing video playback
            return runCatching {
                val httpSubFactory = DefaultHttpDataSource.Factory()
                    .setUserAgent(StreamPlayerHttp.sanitizeUserAgent(safeUa, "Mozilla/5.0 ZuekoTV/1.3.1"))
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
