package com.zuekotv.app.util

import android.content.Context
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.zuekotv.app.data.ai.GroqAiService
import com.zuekotv.app.data.torrent.TorrentStreamEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class SmartCacheUsageSnapshot(
    val coilImageCacheBytes: Long = 0L,
    val torrentTempBufferBytes: Long = 0L,
    val otherTempCacheBytes: Long = 0L
) {
    val totalReclaimableBytes: Long
        get() = (coilImageCacheBytes.coerceAtLeast(0L) +
            torrentTempBufferBytes.coerceAtLeast(0L) +
            otherTempCacheBytes.coerceAtLeast(0L))

    val coilImageCacheMbText: String
        get() = SmartCacheCleaner.formatMegabytes(coilImageCacheBytes)

    val torrentBufferMbText: String
        get() = SmartCacheCleaner.formatMegabytes(torrentTempBufferBytes)

    val totalReclaimableMbText: String
        get() = SmartCacheCleaner.formatMegabytes(totalReclaimableBytes)
}

/**
 * v1.4.1 PRO — Smart Cache Cleaner (`Ajustes → Doctor Zueko AI` & `Centro Zueko AI`).
 * Accurately measures Coil image cache (`zueko_image_cache` + memoryCache) and temporary torrent buffers
 * (`torrent_stream`), and wipes ONLY temporary cache directories while keeping profiles, favorites,
 * Stremio addons, custom wallpaper photos (`filesDir/custom_backgrounds`), and M3U lists 100% untouched.
 */
object SmartCacheCleaner {

    fun formatMegabytes(bytes: Long): String {
        val mb = bytes.coerceAtLeast(0L).toDouble() / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    @OptIn(ExperimentalCoilApi::class)
    suspend fun measureUsage(
        context: Context,
        reportedTorrentBytes: Long = 0L
    ): SmartCacheUsageSnapshot = withContext(Dispatchers.IO) {
        val cacheDir = context.cacheDir

        val coilDiskDirBytes = computeDirBytes(File(cacheDir, "zueko_image_cache")) +
            computeDirBytes(File(cacheDir, "image_cache"))
        val coilApiDiskBytes = runCatching { context.imageLoader.diskCache?.size ?: 0L }.getOrDefault(0L)
        val coilDiskBytes = maxOf(coilDiskDirBytes, coilApiDiskBytes)

        val torrentDirBytes = computeDirBytes(File(cacheDir, "torrent_stream"))
        val torrentBytes = maxOf(reportedTorrentBytes.coerceAtLeast(0L), torrentDirBytes)

        val subsTempBytes = computeDirBytes(File(cacheDir, "subs_es"))
        val voiceTempBytes = File(cacheDir, "voice_query.m4a").takeIf { it.exists() }?.length() ?: 0L

        SmartCacheUsageSnapshot(
            coilImageCacheBytes = coilDiskBytes,
            torrentTempBufferBytes = torrentBytes,
            otherTempCacheBytes = subsTempBytes + voiceTempBytes
        )
    }

    @OptIn(ExperimentalCoilApi::class)
    suspend fun cleanTemporaryCachesOnly(
        context: Context,
        torrentEngine: TorrentStreamEngine,
        isPlaybackActive: Boolean
    ): Long = withContext(Dispatchers.IO) {
        val before = measureUsage(context, torrentEngine.getCurrentCacheBytes())

        // 1. Clear Coil Memory & Disk Image Caches
        runCatching { context.imageLoader.memoryCache?.clear() }
        runCatching { context.imageLoader.diskCache?.clear() }
        runCatching { File(context.cacheDir, "zueko_image_cache").deleteRecursively() }
        runCatching { File(context.cacheDir, "image_cache").deleteRecursively() }

        // 2. Clear Temporary Torrent Stream Buffers (only when not actively streaming a video)
        if (!isPlaybackActive) {
            runCatching { torrentEngine.clearCacheNow() }
        }

        // 3. Clear Temporary Translated SRTs & Voice Query Audio in cacheDir (NEVER touches filesDir, Room, or DataStore)
        runCatching { GroqAiService.clearTranslatedSubtitlesCache(context.cacheDir) }
        runCatching { File(context.cacheDir, "voice_query.m4a").delete() }

        val after = measureUsage(context, torrentEngine.getCurrentCacheBytes())
        (before.totalReclaimableBytes - after.totalReclaimableBytes).coerceAtLeast(0L)
    }

    fun computeDirBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var sum = 0L
        runCatching {
            dir.walkTopDown().forEach { f ->
                if (f.isFile) sum += f.length()
            }
        }
        return sum
    }
}
