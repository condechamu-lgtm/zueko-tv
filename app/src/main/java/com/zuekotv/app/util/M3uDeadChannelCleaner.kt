package com.zuekotv.app.util

import com.zuekotv.app.data.local.MediaItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Background Concurrent Dead-Channel Cleaner for "Listas M3U" (v1.2.3):
 * Probes M3U channels on `Dispatchers.IO` in concurrent bounded batches (`maxConcurrency = 10`)
 * with a strict 3-second timeout (`3_000L`) per channel so the UI never freezes.
 */
object M3uDeadChannelCleaner {

    data class DeadScanReport(
        val totalChecked: Int,
        val aliveCount: Int,
        val deadStreamKeys: List<String>
    )

    suspend fun probeSingleStreamAlive(
        baseHttpClient: OkHttpClient,
        streamUrl: String,
        userAgent: String = "",
        timeoutMs: Long = 3_000L
    ): Boolean = withContext(Dispatchers.IO) {
        val spec = StreamPlayerHttp.parseStreamSpec(streamUrl, userAgent, emptyMap())
        val cleanUrl = spec.cleanUrl.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext false
        }

        val probeClient = baseHttpClient.newBuilder()
            .connectTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        withTimeoutOrNull(timeoutMs + 250L) {
            // 1. Try lightweight HEAD probe first
            val headBuilder = Request.Builder().url(cleanUrl).head()
            spec.headers.forEach { (k, v) -> headBuilder.header(k, v) }
            val headCode = runCatching {
                probeClient.newCall(headBuilder.build()).execute().use { it.code }
            }.getOrDefault(-1)

            if (headCode in 200..399) return@withTimeoutOrNull true
            if (headCode == 404 || headCode == 410) return@withTimeoutOrNull false

            // 2. Fallback to tiny Range GET (some HLS/MPEG-TS panels return 403/405 on HEAD)
            val getBuilder = Request.Builder()
                .url(cleanUrl)
                .header("Range", "bytes=0-511")
                .get()
            spec.headers.forEach { (k, v) -> getBuilder.header(k, v) }
            runCatching {
                probeClient.newCall(getBuilder.build()).execute().use { resp ->
                    resp.code in 200..399 || resp.code == 401
                }
            }.getOrDefault(false)
        } ?: false
    }

    suspend fun scanDeadChannelsInBatches(
        client: OkHttpClient,
        channels: List<MediaItemEntity>,
        maxConcurrency: Int = 10,
        timeoutMs: Long = 3_000L,
        onBatchProgress: ((checked: Int, total: Int, deadSoFar: Int) -> Unit)? = null
    ): DeadScanReport = withContext(Dispatchers.IO) {
        if (channels.isEmpty()) {
            return@withContext DeadScanReport(0, 0, emptyList())
        }
        val semaphore = Semaphore(maxConcurrency.coerceIn(1, 24))
        val counter = AtomicInteger(0)
        val deadCounter = AtomicInteger(0)
        val total = channels.size

        val results = coroutineScope {
            channels.map { ch ->
                async {
                    semaphore.withPermit {
                        val alive = probeSingleStreamAlive(
                            baseHttpClient = client,
                            streamUrl = ch.streamUrl,
                            userAgent = ch.userAgent,
                            timeoutMs = timeoutMs
                        )
                        val deadNow = if (!alive) deadCounter.incrementAndGet() else deadCounter.get()
                        val done = counter.incrementAndGet()
                        onBatchProgress?.invoke(done, total, deadNow)
                        ch.streamKey to alive
                    }
                }
            }.awaitAll()
        }

        val deadKeys = results.filter { !it.second }.map { it.first }
        DeadScanReport(
            totalChecked = total,
            aliveCount = total - deadKeys.size,
            deadStreamKeys = deadKeys
        )
    }

    /**
     * TiviMate-style circular channel zapping helper (+1 next / -1 previous).
     */
    fun computeZappedIndex(currentIndex: Int, delta: Int, queueSize: Int): Int {
        if (queueSize <= 0) return -1
        if (currentIndex < 0) return 0
        return ((currentIndex + delta) % queueSize + queueSize) % queueSize
    }
}
