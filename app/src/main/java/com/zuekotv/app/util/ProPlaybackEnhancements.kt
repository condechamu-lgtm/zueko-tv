package com.zuekotv.app.util

import java.util.Locale

/**
 * v1.4.1 PRO — Pure-Kotlin, 60-FPS-friendly playback helpers for:
 *  1. Live Subtitle Synchronizer (`-250ms` / `+250ms` / `0ms` reset, clamped to `[-15_000ms, +15_000ms]`)
 *  2. Series Skip Intro (`+85s` during first 4 minutes = `240_000ms`) & 15-second Auto Next Episode countdown
 *  3. Live Network & Buffer Corner Chip formatting (download speed, real stream resolution, buffer health)
 */
object SubtitleSyncHelper {
    const val STEP_MS: Long = 250L
    const val MIN_OFFSET_MS: Long = -15_000L
    const val MAX_OFFSET_MS: Long = 15_000L

    fun clampOffsetMs(offsetMs: Long): Long = offsetMs.coerceIn(MIN_OFFSET_MS, MAX_OFFSET_MS)

    fun nudgeOffsetMs(currentMs: Long, deltaMs: Long): Long =
        clampOffsetMs(currentMs + deltaMs)

    fun nudgeMinus250Ms(currentMs: Long): Long = nudgeOffsetMs(currentMs, -STEP_MS)

    fun nudgePlus250Ms(currentMs: Long): Long = nudgeOffsetMs(currentMs, +STEP_MS)

    fun resetOffsetMs(): Long = 0L

    fun computeNegativeClipUs(offsetMs: Long): Long {
        val clamped = clampOffsetMs(offsetMs)
        return if (clamped < 0L) (-clamped) * 1_000L else 0L
    }

    fun computePositiveDelayMs(offsetMs: Long): Long {
        val clamped = clampOffsetMs(offsetMs)
        return if (clamped > 0L) clamped else 0L
    }

    fun formatOffsetLabel(offsetMs: Long): String {
        val clamped = clampOffsetMs(offsetMs)
        return String.format(Locale.US, "%+d ms (%+.2fs)", clamped, clamped / 1000f)
    }
}

object SeriesPlaybackAutomationHelper {
    const val SKIP_INTRO_WINDOW_MS: Long = 240_000L // First 4 minutes
    const val SKIP_INTRO_JUMP_MS: Long = 85_000L    // +85 seconds
    const val NEXT_EPISODE_COUNTDOWN_SEC: Int = 15  // 15-second countdown
    const val NEXT_EPISODE_TRIGGER_REMAINING_MS: Long = 15_000L

    fun shouldShowSkipIntro(
        isSeries: Boolean,
        currentPositionMs: Long,
        durationMs: Long,
        dismissed: Boolean
    ): Boolean {
        if (!isSeries || dismissed) return false
        val inFirstFourMinutes = currentPositionMs in 1_000L..SKIP_INTRO_WINDOW_MS
        val longEnough = durationMs <= 0L || durationMs > (SKIP_INTRO_WINDOW_MS + 30_000L)
        return inFirstFourMinutes && longEnough
    }

    fun computeSkipIntroTargetMs(currentPositionMs: Long, durationMs: Long): Long {
        val base = currentPositionMs.coerceAtLeast(0L) + SKIP_INTRO_JUMP_MS
        return if (durationMs > 0L) base.coerceAtMost(durationMs) else base
    }

    fun shouldStartAutoNextCountdown(
        hasNextEpisode: Boolean,
        currentPositionMs: Long,
        durationMs: Long,
        cancelled: Boolean,
        sleepStopAtEnd: Boolean
    ): Boolean {
        if (!hasNextEpisode || cancelled || sleepStopAtEnd) return false
        if (durationMs < 60_000L) return false
        val remaining = durationMs - currentPositionMs.coerceAtLeast(0L)
        return remaining in 1L..NEXT_EPISODE_TRIGGER_REMAINING_MS
    }
}

data class LiveNetworkBufferChipState(
    val downloadBytesPerSec: Long = 0L,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val bufferAheadMs: Long = 0L,
    val isBuffering: Boolean = false
) {
    val speedLabel: String
        get() = ProNetworkMonitorFormatter.formatDownloadRate(downloadBytesPerSec)

    val resolutionLabel: String
        get() = ProNetworkMonitorFormatter.formatRealResolution(videoWidth, videoHeight)

    val bufferLabel: String
        get() = ProNetworkMonitorFormatter.formatBufferStatus(bufferAheadMs, isBuffering)
}

object ProNetworkMonitorFormatter {
    fun formatDownloadRate(bytesPerSec: Long): String {
        val safe = bytesPerSec.coerceAtLeast(0L)
        return when {
            safe >= 1024L * 1024L -> String.format(Locale.US, "%.2f MB/s", safe / (1024.0 * 1024.0))
            safe >= 1024L -> String.format(Locale.US, "%d KB/s", safe / 1024L)
            else -> String.format(Locale.US, "%d B/s", safe)
        }
    }

    fun formatRealResolution(width: Int, height: Int): String {
        if (width <= 0 || height <= 0) return "Detectando…"
        val tier = when {
            height >= 2000 || width >= 3600 -> "4K"
            height >= 1000 || width >= 1800 -> "1080p"
            height >= 700 || width >= 1200 -> "720p"
            else -> "SD"
        }
        return "${width}×${height} ($tier)"
    }

    fun formatBufferStatus(bufferAheadMs: Long, isBuffering: Boolean): String {
        val sec = bufferAheadMs.coerceAtLeast(0L) / 1000.0
        return when {
            isBuffering -> String.format(Locale.US, "Cargando (%.1fs)", sec)
            bufferAheadMs >= 8_000L -> String.format(Locale.US, "Óptimo (+%.1fs)", sec)
            bufferAheadMs >= 2_500L -> String.format(Locale.US, "Estable (+%.1fs)", sec)
            else -> String.format(Locale.US, "Bajo (+%.1fs)", sec)
        }
    }
}
