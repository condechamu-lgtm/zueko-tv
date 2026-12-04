package com.zuekotv.app.util

import android.app.ActivityManager
import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.StatFs
import com.zuekotv.app.data.model.LivePlayerMonitorMetrics
import com.zuekotv.app.data.torrent.TorrentStreamEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Lightweight AAC 16kHz mono voice recorder for Groq Whisper dictation (`cacheDir/voice_query.m4a`).
 * Automatically cleans up temporary audio files when stopped or cancelled.
 */
class VoiceDictationController(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null

    fun startRecording(): Result<File> = runCatching {
        stopRecorderQuietly()
        val outFile = File(context.cacheDir, "voice_query.m4a")
        runCatching { if (outFile.exists()) outFile.delete() }

        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioChannels(1)
        mr.setAudioSamplingRate(16_000)
        mr.setAudioEncodingBitRate(64_000)
        mr.setMaxDuration(15_500)
        mr.setOutputFile(outFile.absolutePath)
        mr.prepare()
        mr.start()

        recorder = mr
        activeFile = outFile
        outFile
    }

    fun pollNormalizedAmplitude(): Float {
        val raw = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
        return (raw / 20_000f).coerceIn(0.06f, 1.0f)
    }

    fun stopRecording(): File? {
        stopRecorderQuietly()
        return activeFile?.takeIf { it.exists() && it.length() > 0L }
    }

    fun cancelAndCleanup() {
        stopRecorderQuietly()
        cleanupAudioFile()
    }

    fun cleanupAudioFile() {
        runCatching {
            activeFile?.let { if (it.exists()) it.delete() }
            val fallback = File(context.cacheDir, "voice_query.m4a")
            if (fallback.exists()) fallback.delete()
        }
        activeFile = null
    }

    private fun stopRecorderQuietly() {
        val r = recorder
        recorder = null
        if (r != null) {
            runCatching { r.stop() }
            runCatching { r.reset() }
            runCatching { r.release() }
        }
    }
}

/**
 * Isolated background sampler for the Live Player Monitor (`StatFs`, `ActivityManager.MemoryInfo`,
 * Torrent cache folder size, codecs) and Google TV low-storage Torrent guard.
 */
object SystemStorageAndMonitorHelper {

    const val LOW_STORAGE_THRESHOLD_BYTES: Long = 500L * 1024L * 1024L // 500 MB

    fun getDeviceTotalRamMb(context: Context): Long {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return@runCatching 2048L
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            (info.totalMem / (1024L * 1024L)).coerceAtLeast(512L)
        }.getOrDefault(2048L)
    }

    suspend fun checkAndPrepareStorageForTorrent(
        context: Context,
        torrentEngine: TorrentStreamEngine
    ): Pair<Boolean, Long> = withContext(Dispatchers.IO) {
        var (freeBytes, _) = readStatFs(context.cacheDir)
        if (freeBytes in 1L until LOW_STORAGE_THRESHOLD_BYTES) {
            // Auto-clean stale caches before starting a new torrent session
            torrentEngine.clearCacheNow()
            runCatching {
                File(context.cacheDir, "image_cache").deleteRecursively()
                File(context.cacheDir, "subs_es").listFiles()?.forEach { f ->
                    if (System.currentTimeMillis() - f.lastModified() > 6 * 3600_000L) f.delete()
                }
                File(context.cacheDir, "voice_query.m4a").delete()
            }
            freeBytes = readStatFs(context.cacheDir).first
        }
        val freeMb = (freeBytes / (1024L * 1024L)).coerceAtLeast(0L)
        val isSafe = freeBytes <= 0L || freeBytes >= LOW_STORAGE_THRESHOLD_BYTES
        isSafe to freeMb
    }

    suspend fun sampleLivePlayerMetrics(
        context: Context,
        bufferAheadMs: Long,
        videoWidth: Int,
        videoHeight: Int,
        frameRate: Float,
        videoMime: String?,
        audioMime: String?,
        audioChannels: Int
    ): LivePlayerMonitorMetrics = withContext(Dispatchers.IO) {
        val torrentDir = File(context.cacheDir, "torrent_stream")
        val torrentBytes = computeDirectoryBytes(torrentDir)
        val (freeDisk, totalDisk) = readStatFs(context.cacheDir)

        var usedRam = 0L
        var totalRam = 0L
        var lowRam = false
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val memInfo = ActivityManager.MemoryInfo()
                am.getMemoryInfo(memInfo)
                totalRam = memInfo.totalMem
                usedRam = (memInfo.totalMem - memInfo.availMem).coerceAtLeast(0L)
                lowRam = memInfo.lowMemory
            }
        }

        val resLabel = buildResolutionLabel(videoWidth, videoHeight, frameRate)
        val vCodec = readableVideoCodec(videoMime)
        val aCodec = readableAudioCodec(audioMime, audioChannels)

        LivePlayerMonitorMetrics(
            torrentCacheBytes = torrentBytes,
            freeDiskBytes = freeDisk,
            totalDiskBytes = totalDisk,
            usedRamBytes = usedRam,
            totalRamBytes = totalRam,
            isLowRam = lowRam,
            bufferAheadSec = (bufferAheadMs / 1000L).coerceAtLeast(0L),
            resolutionAndFps = resLabel,
            videoCodec = vCodec,
            audioCodec = aCodec
        )
    }

    private fun readStatFs(dir: File): Pair<Long, Long> {
        return runCatching {
            dir.mkdirs()
            val stat = StatFs(dir.absolutePath)
            stat.availableBytes to stat.totalBytes
        }.getOrDefault(0L to 0L)
    }

    private fun computeDirectoryBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var sum = 0L
        val stack = ArrayDeque<File>()
        stack.add(dir)
        while (stack.isNotEmpty()) {
            val curr = stack.removeLast()
            if (curr.isDirectory) {
                curr.listFiles()?.forEach { stack.add(it) }
            } else {
                sum += curr.length()
            }
        }
        return sum
    }

    private fun buildResolutionLabel(width: Int, height: Int, fps: Float): String {
        if (width <= 0 || height <= 0) return "Detectando…"
        val pLabel = when {
            width >= 3600 || height >= 2000 -> "4K (${width}×$height)"
            height >= 1000 || width >= 1900 -> "1080p"
            height >= 700 || width >= 1200 -> "720p"
            height >= 460 -> "480p"
            else -> "${height}p"
        }
        return if (fps > 1f) {
            "$pLabel · ${fps.roundToInt()}fps"
        } else {
            pLabel
        }
    }

    private fun readableVideoCodec(mime: String?): String {
        val m = mime?.lowercase(Locale.ROOT).orEmpty()
        return when {
            m.isBlank() -> "—"
            m.contains("hevc") || m.contains("hvc") || m.contains("dolby-vision") -> "HEVC"
            m.contains("avc") || m.contains("h264") -> "H.264"
            m.contains("av01") || m.contains("av1") -> "AV1"
            m.contains("vp9") -> "VP9"
            m.contains("mpeg2") -> "MPEG-2"
            else -> m.substringAfter('/').uppercase(Locale.ROOT)
        }
    }

    private fun readableAudioCodec(mime: String?, channels: Int): String {
        val m = mime?.lowercase(Locale.ROOT).orEmpty()
        val base = when {
            m.isBlank() -> "—"
            m.contains("eac3") -> "EAC3"
            m.contains("ac3") -> "AC3"
            m.contains("mp4a") || m.contains("aac") -> "AAC"
            m.contains("opus") -> "Opus"
            m.contains("TrueHD", ignoreCase = true) || m.contains("truehd") -> "TrueHD"
            m.contains("dts") -> "DTS"
            m.contains("flac") -> "FLAC"
            m.contains("mpeg") -> "MP3"
            else -> m.substringAfter('/').uppercase(Locale.ROOT)
        }
        if (base == "—") return base
        val chSuffix = when (channels) {
            8 -> " 7.1"
            6 -> " 5.1"
            2 -> " 2.0"
            1 -> " Mono"
            else -> ""
        }
        return base + chSuffix
    }

    fun formatBytesCompact(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return if (mb >= 1024.0) {
            String.format(Locale.US, "%.1f GB", mb / 1024.0)
        } else {
            String.format(Locale.US, "%.0f MB", mb)
        }
    }

    fun formatSpeedCompact(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "0 KB/s"
        val mbps = bytesPerSec.toDouble() / (1024.0 * 1024.0)
        return if (mbps >= 1.0) {
            String.format(Locale.US, "%.1f MB/s", mbps)
        } else {
            String.format(Locale.US, "%.0f KB/s", bytesPerSec.toDouble() / 1024.0)
        }
    }
}
