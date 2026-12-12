package com.zuekotv.app.util

import com.zuekotv.app.data.local.PlaybackMemoryEntity
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.PlaybackRequest

/** Resolved memory to apply when a content starts (position only from the exact content, tracks may come from the series). */
data class ResolvedPlaybackMemory(
    val resumePositionMs: Long,
    val audioTrackLabel: String,
    val audioLang: String,
    val subtitleLabel: String,
    val subtitleLang: String,
    val subtitleOffsetMs: Long
) {
    val hasTrackPreferences: Boolean
        get() = audioTrackLabel.isNotBlank() || audioLang.isNotBlank() ||
            subtitleLabel.isNotBlank() || subtitleLang.isNotBlank() || subtitleOffsetMs != 0L
}

/**
 * v1.3.0 — Pure policy for the full playback memory (Room `playback_memory`) and the
 * "next episode" smart pre-search (prefetch at 2 min remaining, instant start in the last 30 s).
 */
object PlaybackMemoryPolicy {

    const val PREFETCH_WINDOW_MS = 120_000L
    const val INSTANT_NEXT_WINDOW_MS = 30_000L
    const val MIN_DURATION_FOR_PREFETCH_MS = 5L * 60_000L
    private const val MIN_RESUME_MS = 10_000L
    private const val END_GUARD_MS = 60_000L

    /** Content key = the stream key (episode / movie / channel). */
    fun contentKeyOf(request: PlaybackRequest): String = request.streamKey

    /** Series key groups every episode of the same show so audio/subtitle choices carry over to the next one. */
    fun seriesKeyOf(request: PlaybackRequest): String = when {
        request.mediaType != MediaType.SERIES -> ""
        request.vodSeriesMeta != null -> "vod:" + request.vodSeriesMeta.imdbId.ifBlank { request.imdbId }
        request.imdbId.isNotBlank() -> "vod:" + request.imdbId.substringBefore(':')
        request.seriesName.isNotBlank() -> "m3u:" + request.seriesName.trim().lowercase()
        else -> ""
    }

    fun resolve(contentRecord: PlaybackMemoryEntity?, seriesRecord: PlaybackMemoryEntity?): ResolvedPlaybackMemory? {
        if (contentRecord == null && seriesRecord == null) return null
        val resume = contentRecord?.let { rec ->
            val nearEnd = rec.durationMs > 0L && rec.positionMs >= rec.durationMs - END_GUARD_MS
            if (rec.positionMs >= MIN_RESUME_MS && !nearEnd) rec.positionMs else 0L
        } ?: 0L
        val tracksFrom = contentRecord?.takeIf {
            it.audioTrackLabel.isNotBlank() || it.subtitleLabel.isNotBlank() ||
                it.audioLang.isNotBlank() || it.subtitleLang.isNotBlank() || it.subtitleOffsetMs != 0L
        } ?: seriesRecord
        return ResolvedPlaybackMemory(
            resumePositionMs = resume,
            audioTrackLabel = tracksFrom?.audioTrackLabel.orEmpty(),
            audioLang = tracksFrom?.audioLang.orEmpty(),
            subtitleLabel = tracksFrom?.subtitleLabel.orEmpty(),
            subtitleLang = tracksFrom?.subtitleLang.orEmpty(),
            subtitleOffsetMs = tracksFrom?.subtitleOffsetMs ?: 0L
        )
    }

    fun shouldPrefetchNext(positionMs: Long, durationMs: Long): Boolean {
        if (durationMs < MIN_DURATION_FOR_PREFETCH_MS || positionMs <= 0L) return false
        val remaining = durationMs - positionMs
        return remaining in 0L..PREFETCH_WINDOW_MS
    }

    fun isInstantNextWindow(positionMs: Long, durationMs: Long): Boolean {
        if (durationMs <= 0L || positionMs <= 0L) return false
        val remaining = durationMs - positionMs
        return remaining in 0L..INSTANT_NEXT_WINDOW_MS
    }

    fun buildRecord(
        request: PlaybackRequest,
        positionMs: Long,
        durationMs: Long,
        audioTrackLabel: String,
        audioLang: String,
        subtitleLabel: String,
        subtitleLang: String,
        subtitleOffsetMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): PlaybackMemoryEntity = PlaybackMemoryEntity(
        contentKey = contentKeyOf(request),
        seriesKey = seriesKeyOf(request),
        positionMs = positionMs.coerceAtLeast(0L),
        durationMs = durationMs.coerceAtLeast(0L),
        audioTrackLabel = audioTrackLabel,
        audioLang = audioLang,
        subtitleLabel = subtitleLabel,
        subtitleLang = subtitleLang,
        subtitleOffsetMs = subtitleOffsetMs,
        updatedAt = nowMs
    )
}
