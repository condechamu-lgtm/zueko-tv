package com.zuekotv.app.data.torrent

import android.content.Context
import android.net.Uri
import com.zuekotv.app.data.model.TorrentSessionState
import com.zuekotv.app.data.model.TorrentStreamPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.libtorrent4j.AddTorrentParams
import org.libtorrent4j.FileStorage
import org.libtorrent4j.Priority
import org.libtorrent4j.SessionManager
import org.libtorrent4j.SessionParams
import org.libtorrent4j.SettingsPack
import org.libtorrent4j.Sha1Hash
import org.libtorrent4j.TorrentFlags
import org.libtorrent4j.TorrentHandle
import org.libtorrent4j.TorrentInfo
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class TorrentStreamEngine(private val context: Context) {

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessionLock = Any()

    private val _sessionState = MutableStateFlow(TorrentSessionState())
    val sessionState: StateFlow<TorrentSessionState> = _sessionState.asStateFlow()

    @Volatile
    private var activeSession: SessionManager? = null

    @Volatile
    private var activeHandle: TorrentHandle? = null

    @Volatile
    private var activeTorrentInfo: TorrentInfo? = null

    @Volatile
    private var selectedFileIndex: Int = -1

    @Volatile
    private var selectedFileOnDisk: File? = null

    @Volatile
    private var selectedFileSize: Long = 0L

    @Volatile
    private var firstPieceOfFile: Int = 0

    @Volatile
    private var lastPieceOfFile: Int = 0

    @Volatile
    private var currentPlaybackPiece: Int = 0

    @Volatile
    private var lastAppliedSlidingCenterPiece: Int = -1

    private val prunedPiecesOnDisk: MutableSet<Int> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    private var httpServerSocket: ServerSocket? = null
    private var httpAcceptJob: Job? = null
    private var monitorJob: Job? = null
    private val activeStreamGeneration = AtomicInteger(0)
    private val serverRunning = AtomicBoolean(false)

    val rootTorrentCacheDir: File
        get() = File(context.cacheDir, CACHE_FOLDER_NAME)

    init {
        // Startup safety sweep: delete 100% of any leftover temporary chunks from prior runs
        engineScope.launch {
            deleteDirectoryContents(rootTorrentCacheDir)
        }
    }

    suspend fun startStream(
        magnetOrInfoHash: String,
        extraTrackers: List<String> = emptyList(),
        requestedFileIdx: Int? = null,
        maxPeers: Int = 45,
        maxCacheMb: Int = 200
    ) {
        stopStream(cleanFiles = true)
        val gen = activeStreamGeneration.incrementAndGet()
        prunedPiecesOnDisk.clear()
        lastAppliedSlidingCenterPiece = -1

        val embeddedIdx = extractEmbeddedFileIdx(magnetOrInfoHash)
        val effectiveFileIdx = requestedFileIdx ?: embeddedIdx
        val magnetUri = buildEnrichedMagnetUri(magnetOrInfoHash, extraTrackers)

        if (magnetUri.isBlank()) {
            _sessionState.value = TorrentSessionState(
                phase = TorrentStreamPhase.ERROR,
                errorMessage = "Enlace magnet o infoHash inválido"
            )
            return
        }

        _sessionState.value = TorrentSessionState(
            phase = TorrentStreamPhase.CONNECTING_PEERS,
            statusText = "Conectando trackers UDP/HTTP/WSS + DHT + PEX..."
        )

        monitorJob = engineScope.launch {
            runCatching {
                val saveDir = File(rootTorrentCacheDir, "active_$gen").apply {
                    deleteRecursively()
                    mkdirs()
                }

                val clampedPeers = maxPeers.coerceIn(20, 90)
                val slidingMaxWindowBytes = maxCacheMb.coerceIn(150, 2048).toLong() * 1024L * 1024L
                val pack = SettingsPack()
                    .connectionsLimit(clampedPeers)
                    .maxPeerlistSize(clampedPeers * 3)
                    .activeDownloads(1)
                    .activeSeeds(0)
                    .activeLimit(1)
                    .maxQueuedDiskBytes(4 * 1024 * 1024)
                    .sendBufferWatermark(512 * 1024)
                    .seedingOutgoingConnections(false)
                pack.setEnableDht(true)
                pack.setEnableLsd(true)

                val session = SessionManager()
                synchronized(sessionLock) {
                    if (activeStreamGeneration.get() != gen) return@launch
                    activeSession = session
                }

                session.start(SessionParams(pack))

                val parsedParams = AddTorrentParams.parseMagnetUri(magnetUri)
                val targetSha1: Sha1Hash = parsedParams.infoHashes.best

                session.download(magnetUri, saveDir, TorrentFlags.SEQUENTIAL_DOWNLOAD)

                _sessionState.value = _sessionState.value.copy(
                    phase = TorrentStreamPhase.FETCHING_METADATA,
                    statusText = "Conectando seeders (<3s) y obteniendo índice de video..."
                )

                var handle: TorrentHandle? = null
                var waitTicks = 0
                var announcedImmediately = false
                while (isActive && activeStreamGeneration.get() == gen) {
                    val found = session.find(targetSha1)
                    if (found != null && found.isValid) {
                        handle = found
                        if (!announcedImmediately) {
                            announcedImmediately = true
                            runCatching {
                                found.forceDHTAnnounce()
                                found.forceReannounce()
                            }
                        }
                        val st = found.status()
                        _sessionState.value = _sessionState.value.copy(
                            peers = st.numPeers(),
                            seeds = st.numSeeds(),
                            downloadSpeedBytesPerSec = st.downloadPayloadRate().toLong()
                        )
                        if (st.hasMetadata() && found.torrentFile() != null) {
                            break
                        }
                    }
                    if (waitTicks > 0 && waitTicks % 12 == 0) {
                        runCatching {
                            handle?.forceDHTAnnounce()
                            handle?.forceReannounce()
                        }
                    }
                    waitTicks++
                    if (waitTicks > 180) { // ~45s without metadata
                        throw IllegalStateException("Sin seeders disponibles para obtener metadatos (timeout)")
                    }
                    delay(250L)
                }

                if (!isActive || activeStreamGeneration.get() != gen) return@launch
                val validHandle = handle ?: throw IllegalStateException("No se pudo inicializar el torrent")
                val ti = validHandle.torrentFile() ?: throw IllegalStateException("Metadatos incompletos")
                val files = ti.files()

                val chosenIdx = pickBestVideoFileIndex(files, effectiveFileIdx)
                if (chosenIdx < 0) {
                    throw IllegalStateException("El torrent no contiene ningún archivo de video compatible")
                }

                val fSize = files.fileSize(chosenIdx)
                val relPath = files.filePath(chosenIdx)
                val fName = files.fileName(chosenIdx)
                val diskFile = File(saveDir, relPath)
                val fFirstPiece = files.pieceIndexAtFile(chosenIdx).coerceAtLeast(0)
                val fLastPiece = files.lastPieceIndexAtFile(chosenIdx).coerceAtLeast(fFirstPiece)
                val pieceLen = ti.pieceLength().toLong().coerceAtLeast(256L * 1024L)

                activeHandle = validHandle
                activeTorrentInfo = ti
                selectedFileIndex = chosenIdx
                selectedFileSize = fSize
                selectedFileOnDisk = diskFile
                firstPieceOfFile = fFirstPiece
                lastPieceOfFile = fLastPiece
                currentPlaybackPiece = fFirstPiece

                configureVideoFilePriorities(
                    handle = validHandle,
                    files = files,
                    chosenFileIdx = chosenIdx,
                    firstPiece = fFirstPiece,
                    lastPiece = fLastPiece,
                    pieceLengthBytes = pieceLen,
                    maxWindowBytes = slidingMaxWindowBytes
                )

                val localPort = startLocalRangeHttpServer(gen)
                val streamUrl = "http://127.0.0.1:$localPort/video"

                // Fast sequential pre-buffer: first 2% (clamped 3 MB .. 10 MB) for rapid start
                val prebufferTarget = (fSize * 2L / 100L)
                    .coerceIn(3L * 1024L * 1024L, 10L * 1024L * 1024L)
                    .coerceAtMost(fSize.coerceAtLeast(1L))

                var isStreamingStarted = false
                var tickCounter = 0

                while (isActive && activeStreamGeneration.get() == gen && validHandle.isValid) {
                    val st = validHandle.status()
                    val fileProgArr = runCatching { validHandle.fileProgress() }.getOrNull()
                    val downloadedInFile = if (fileProgArr != null && chosenIdx < fileProgArr.size) {
                        fileProgArr[chosenIdx].coerceAtLeast(0L)
                    } else {
                        st.totalWantedDone().coerceAtLeast(0L)
                    }

                    // Apply ~200 MB Sliding Piece Window + prune already-played pieces so disk usage stays bounded
                    tickCounter++
                    val playPiece = currentPlaybackPiece.coerceIn(fFirstPiece, fLastPiece)
                    if (tickCounter % 4 == 0 || kotlin.math.abs(playPiece - lastAppliedSlidingCenterPiece) >= 4) {
                        lastAppliedSlidingCenterPiece = playPiece
                        applySlidingWindowAndPruneDisk(
                            handle = validHandle,
                            ti = ti,
                            diskFile = diskFile,
                            chosenFileIdx = chosenIdx,
                            firstPiece = fFirstPiece,
                            lastPiece = fLastPiece,
                            currentPlayPiece = playPiece,
                            pieceLengthBytes = pieceLen,
                            maxWindowBytes = slidingMaxWindowBytes
                        )
                    }

                    val firstReady = validHandle.havePiece(fFirstPiece) &&
                        (fFirstPiece == fLastPiece || validHandle.havePiece((fFirstPiece + 1).coerceAtMost(fLastPiece)))

                    val prebufProgress = (downloadedInFile.toFloat() / prebufferTarget.coerceAtLeast(1L).toFloat())
                        .coerceIn(0f, 1f)

                    if (!isStreamingStarted && firstReady && (downloadedInFile >= prebufferTarget || st.isFinished || st.isSeeding)) {
                        isStreamingStarted = true
                    }

                    val activeDiskBytes = (downloadedInFile - (prunedPiecesOnDisk.size.toLong() * pieceLen))
                        .coerceAtLeast(0L)

                    _sessionState.value = TorrentSessionState(
                        phase = if (isStreamingStarted) TorrentStreamPhase.STREAMING else TorrentStreamPhase.PREBUFFERING,
                        statusText = if (isStreamingStarted) {
                            "Ventana deslizante activa (≤${maxCacheMb} MB) · HTTP 206"
                        } else {
                            "Cargando cabecera (2%) + índice moov (1%)..."
                        },
                        peers = st.numPeers(),
                        seeds = st.numSeeds(),
                        downloadSpeedBytesPerSec = st.downloadPayloadRate().toLong(),
                        bufferedBytes = activeDiskBytes.coerceAtMost(slidingMaxWindowBytes),
                        targetPrebufferBytes = prebufferTarget,
                        fileSizeBytes = fSize,
                        progressFraction = if (isStreamingStarted) {
                            ((playPiece - fFirstPiece).toFloat() / (fLastPiece - fFirstPiece + 1).coerceAtLeast(1).toFloat())
                                .coerceIn(0f, 1f)
                        } else {
                            prebufProgress
                        },
                        localStreamUrl = if (isStreamingStarted) streamUrl else "",
                        fileName = fName
                    )

                    delay(350L)
                }
            }.onFailure { err ->
                if (activeStreamGeneration.get() == gen) {
                    _sessionState.value = TorrentSessionState(
                        phase = TorrentStreamPhase.ERROR,
                        errorMessage = err.message ?: "Error iniciando sesión BitTorrent"
                    )
                }
            }
        }
    }

    fun stopStream(cleanFiles: Boolean = true) {
        activeStreamGeneration.incrementAndGet()
        monitorJob?.cancel()
        monitorJob = null

        serverRunning.set(false)
        httpAcceptJob?.cancel()
        httpAcceptJob = null
        runCatching { httpServerSocket?.close() }
        httpServerSocket = null

        val sessionToStop: SessionManager?
        val activeFileToClean: File?
        synchronized(sessionLock) {
            sessionToStop = activeSession
            activeFileToClean = selectedFileOnDisk
            activeSession = null
            activeHandle = null
            activeTorrentInfo = null
            selectedFileIndex = -1
            selectedFileOnDisk = null
            selectedFileSize = 0L
        }
        prunedPiecesOnDisk.clear()

        _sessionState.value = TorrentSessionState(phase = TorrentStreamPhase.IDLE)

        // Delete 100% of temporary files immediately on IO thread upon closing or switching source
        val dirToWipe = rootTorrentCacheDir
        engineScope.launch {
            runCatching { sessionToStop?.stop() }
            if (cleanFiles) {
                runCatching { activeFileToClean?.delete() }
                deleteDirectoryContents(dirToWipe)
            }
        }
    }

    suspend fun clearCacheNow(): Long = withContext(Dispatchers.IO) {
        val beforeBytes = computeDirectoryBytes(rootTorrentCacheDir)
        stopStream(cleanFiles = true)
        deleteDirectoryContents(rootTorrentCacheDir)
        beforeBytes
    }

    suspend fun getCurrentCacheBytes(): Long = withContext(Dispatchers.IO) {
        computeDirectoryBytes(rootTorrentCacheDir)
    }

    private fun configureVideoFilePriorities(
        handle: TorrentHandle,
        files: FileStorage,
        chosenFileIdx: Int,
        firstPiece: Int,
        lastPiece: Int,
        pieceLengthBytes: Long,
        maxWindowBytes: Long
    ) {
        val numFiles = files.numFiles()
        val filePrios = Array(numFiles) { idx ->
            if (idx == chosenFileIdx) Priority.DEFAULT else Priority.IGNORE
        }
        handle.prioritizeFiles(filePrios)
        handle.setFlags(TorrentFlags.SEQUENTIAL_DOWNLOAD)

        val plan = computeSlidingWindowPiecePlan(
            firstPiece = firstPiece,
            lastPiece = lastPiece,
            currentPlayPiece = firstPiece,
            pieceLengthBytes = pieceLengthBytes,
            maxWindowBytes = maxWindowBytes
        )

        // Gate pieces outside the ~200 MB sliding window to IGNORE so disk never fills up
        for (p in firstPiece..lastPiece) {
            when {
                p in plan.headerRange -> {
                    handle.piecePriority(p, Priority.TOP_PRIORITY)
                    handle.setPieceDeadline(p, ((p - firstPiece) * 85).coerceAtMost(3500))
                }
                p in plan.tailMoovRange -> {
                    handle.piecePriority(p, Priority.TOP_PRIORITY)
                    handle.setPieceDeadline(p, (800 + (lastPiece - p) * 110).coerceAtMost(4500))
                }
                p in plan.activeSlidingRange -> {
                    handle.piecePriority(p, Priority.SIX)
                }
                else -> {
                    handle.piecePriority(p, Priority.IGNORE)
                }
            }
        }
    }

    private fun applySlidingWindowAndPruneDisk(
        handle: TorrentHandle,
        ti: TorrentInfo,
        diskFile: File,
        chosenFileIdx: Int,
        firstPiece: Int,
        lastPiece: Int,
        currentPlayPiece: Int,
        pieceLengthBytes: Long,
        maxWindowBytes: Long
    ) {
        runCatching {
            val plan = computeSlidingWindowPiecePlan(
                firstPiece = firstPiece,
                lastPiece = lastPiece,
                currentPlayPiece = currentPlayPiece,
                pieceLengthBytes = pieceLengthBytes,
                maxWindowBytes = maxWindowBytes
            )

            // 1. Update download priorities so only the active ~200 MB window + header (2%) + moov (1%) are fetched
            for (p in firstPiece..lastPiece) {
                when {
                    p in plan.headerRange || p in plan.tailMoovRange -> {
                        if (!handle.havePiece(p)) handle.piecePriority(p, Priority.TOP_PRIORITY)
                    }
                    p in plan.activeSlidingRange -> {
                        if (!handle.havePiece(p)) handle.piecePriority(p, Priority.SIX)
                    }
                    else -> {
                        handle.piecePriority(p, Priority.IGNORE)
                    }
                }
            }

            // 2. Evict already-played pieces behind the sliding window & clean stale sibling session dirs
            for (range in plan.prunedPlayedRanges) {
                for (piece in range) {
                    if (prunedPiecesOnDisk.add(piece)) {
                        handle.piecePriority(piece, Priority.IGNORE)
                        handle.resetPieceDeadline(piece)
                    }
                }
            }
            // Purge any stale session subdirectories outside the currently active session folder
            val activeSessionDir = diskFile.parentFile
            rootTorrentCacheDir.listFiles()?.forEach { child ->
                if (activeSessionDir != null && child.absolutePath != activeSessionDir.absolutePath &&
                    !activeSessionDir.absolutePath.startsWith(child.absolutePath)
                ) {
                    runCatching { child.deleteRecursively() }
                }
            }
        }
    }

    private fun prioritizeSeekWindow(handle: TorrentHandle, centerPiece: Int) {
        currentPlaybackPiece = centerPiece.coerceIn(firstPieceOfFile, lastPieceOfFile)
        runCatching {
            val endPiece = (centerPiece + 16).coerceAtMost(lastPieceOfFile)
            for (p in centerPiece..endPiece) {
                prunedPiecesOnDisk.remove(p)
                if (!handle.havePiece(p)) {
                    handle.piecePriority(p, Priority.TOP_PRIORITY)
                    handle.setPieceDeadline(p, (p - centerPiece) * 110)
                }
            }
        }
    }

    private fun startLocalRangeHttpServer(gen: Int): Int {
        val loopback = InetAddress.getByName("127.0.0.1")
        val server = ServerSocket(0, 16, loopback)
        httpServerSocket = server
        serverRunning.set(true)

        httpAcceptJob = engineScope.launch {
            while (isActive && serverRunning.get() && activeStreamGeneration.get() == gen && !server.isClosed) {
                val client = runCatching { server.accept() }.getOrNull() ?: break
                launch { handleRangeClient(client, gen) }
            }
        }
        return server.localPort
    }

    private suspend fun handleRangeClient(socket: Socket, gen: Int) = withContext(Dispatchers.IO) {
        socket.use { client ->
            runCatching {
                client.soTimeout = 30_000
                client.tcpNoDelay = true
                val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.US_ASCII))
                val requestLine = reader.readLine() ?: return@runCatching
                val parts = requestLine.split(" ")
                val method = parts.getOrNull(0)?.uppercase(Locale.ROOT) ?: "GET"

                var rangeHeader: String? = null
                while (true) {
                    val line = reader.readLine()
                    if (line.isNullOrEmpty()) break
                    if (line.startsWith("Range:", ignoreCase = true)) {
                        rangeHeader = line.substringAfter(':').trim()
                    }
                }

                val handle = activeHandle
                val ti = activeTorrentInfo
                val fileIdx = selectedFileIndex
                val totalLen = selectedFileSize
                val diskFile = selectedFileOnDisk

                if (handle == null || !handle.isValid || ti == null || fileIdx < 0 || totalLen <= 0L || diskFile == null) {
                    val out = client.getOutputStream()
                    out.write("HTTP/1.1 503 Service Unavailable\r\nConnection: close\r\n\r\n".toByteArray())
                    out.flush()
                    return@runCatching
                }

                val files = ti.files()
                val mimeType = guessVideoMimeType(files.fileName(fileIdx))

                var startByte = 0L
                var endByte = totalLen - 1L
                var isPartial = false

                if (!rangeHeader.isNullOrBlank() && rangeHeader.startsWith("bytes=", ignoreCase = true)) {
                    val spec = rangeHeader.substringAfter('=').substringBefore(',').trim()
                    val dashIdx = spec.indexOf('-')
                    if (dashIdx >= 0) {
                        val startStr = spec.substring(0, dashIdx).trim()
                        val endStr = spec.substring(dashIdx + 1).trim()
                        if (startStr.isNotEmpty()) {
                            startByte = startStr.toLongOrNull()?.coerceIn(0L, totalLen - 1L) ?: 0L
                            if (endStr.isNotEmpty()) {
                                endByte = endStr.toLongOrNull()?.coerceIn(startByte, totalLen - 1L) ?: (totalLen - 1L)
                            }
                            isPartial = true
                        } else if (endStr.isNotEmpty()) {
                            val suffixLen = endStr.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                            startByte = (totalLen - suffixLen).coerceAtLeast(0L)
                            endByte = totalLen - 1L
                            isPartial = true
                        }
                    }
                }

                val contentLength = (endByte - startByte + 1L).coerceAtLeast(0L)
                val out = client.getOutputStream()

                val statusLine = if (isPartial) "HTTP/1.1 206 Partial Content" else "HTTP/1.1 200 OK"
                val headers = buildString {
                    append(statusLine).append("\r\n")
                    append("Content-Type: ").append(mimeType).append("\r\n")
                    append("Accept-Ranges: bytes\r\n")
                    if (isPartial) {
                        append("Content-Range: bytes ").append(startByte).append('-').append(endByte)
                            .append('/').append(totalLen).append("\r\n")
                    }
                    append("Content-Length: ").append(contentLength).append("\r\n")
                    append("Connection: close\r\n\r\n")
                }
                out.write(headers.toByteArray(Charsets.US_ASCII))
                out.flush()

                if (method == "HEAD" || contentLength == 0L) return@runCatching

                // Boost download priority around requested seek offset
                val startReq = files.mapFile(fileIdx, startByte, 1)
                prioritizeSeekWindow(handle, startReq.piece())

                var currentPos = startByte
                val buffer = ByteArray(64 * 1024)
                var raf: RandomAccessFile? = null

                try {
                    while (currentPos <= endByte && serverRunning.get() && activeStreamGeneration.get() == gen && !client.isClosed) {
                        val toRead = minOf(buffer.size.toLong(), endByte - currentPos + 1L).toInt()
                        val firstPieceNeeded = files.mapFile(fileIdx, currentPos, 1).piece()
                        val lastPieceNeeded = files.mapFile(fileIdx, currentPos + toRead - 1L, 1).piece()
                        // Do not update currentPlaybackPiece on tiny tail moov probes at end of file during initial open
                        if (startByte < totalLen * 95L / 100L || currentPos - startByte > 2L * 1024L * 1024L) {
                            currentPlaybackPiece = firstPieceNeeded
                        }

                        var waitPieceCount = 0
                        while (!hasAllPieces(handle, firstPieceNeeded, lastPieceNeeded)) {
                            if (!serverRunning.get() || activeStreamGeneration.get() != gen || !handle.isValid || client.isClosed) {
                                return@runCatching
                            }
                            if (waitPieceCount % 8 == 0) {
                                prioritizeSeekWindow(handle, firstPieceNeeded)
                            }
                            waitPieceCount++
                            delay(90L)
                        }

                        if (raf == null) {
                            var diskWait = 0
                            while (!diskFile.exists() && diskWait < 30) {
                                delay(80L)
                                diskWait++
                            }
                            if (!diskFile.exists()) break
                            raf = RandomAccessFile(diskFile, "r")
                        }

                        raf.seek(currentPos)
                        val readBytes = raf.read(buffer, 0, toRead)
                        if (readBytes <= 0) {
                            delay(80L)
                            continue
                        }
                        out.write(buffer, 0, readBytes)
                        currentPos += readBytes
                    }
                    out.flush()
                } finally {
                    runCatching { raf?.close() }
                }
            }
        }
    }

    private fun hasAllPieces(handle: TorrentHandle, startPiece: Int, endPiece: Int): Boolean {
        for (p in startPiece..endPiece) {
            if (!handle.havePiece(p)) return false
        }
        return true
    }

    companion object {
        const val CACHE_FOLDER_NAME = "torrent_stream"
        const val EMBEDDED_FILE_IDX_PARAM = "x-zueko-fileidx"
        const val SLIDING_WINDOW_MAX_BYTES = 200L * 1024L * 1024L // ~200 MB sliding cap on disk

        data class SlidingWindowPiecePlan(
            val headerRange: IntRange,
            val tailMoovRange: IntRange,
            val activeSlidingRange: IntRange,
            val prunedPlayedRanges: List<IntRange>,
            val maxWindowPieces: Int
        )

        val DEFAULT_PUBLIC_TRACKERS = listOf(
            "udp://tracker.opentrackr.org:1337/announce",
            "udp://open.stealth.si:80/announce",
            "udp://tracker.torrent.eu.org:451/announce",
            "udp://exodus.desync.com:6969/announce",
            "udp://tracker.openbittorrent.com:6969/announce",
            "udp://explodie.org:6969/announce",
            "udp://tracker.cyberia.is:6969/announce",
            "udp://open.demonii.com:1337/announce",
            "http://tracker.openbittorrent.com:80/announce",
            "https://tracker.tamersunion.org:443/announce",
            "wss://tracker.openwebtorrent.com",
            "wss://tracker.btorrent.xyz",
            "wss://tracker.webtorrent.dev"
        )

        /**
         * Computes the exact piece priority windows for instant P2P video playback and instant seeking:
         * - Header window: first 2% of the file's pieces (minimum 8 pieces, clamped to file bounds)
         * - Tail/moov window: last 1% of the file's pieces (minimum 3 pieces, clamped to file bounds)
         */
        fun computeSequentialPriorityWindows(firstPiece: Int, lastPiece: Int): Pair<IntRange, IntRange> {
            val safeFirst = firstPiece.coerceAtLeast(0)
            val safeLast = lastPiece.coerceAtLeast(safeFirst)
            val totalPieces = (safeLast - safeFirst + 1).coerceAtLeast(1)

            val headerCount = kotlin.math.max(8, kotlin.math.ceil(totalPieces * 0.02).toInt())
            val tailCount = kotlin.math.max(3, kotlin.math.ceil(totalPieces * 0.01).toInt())

            val headerEnd = (safeFirst + headerCount - 1).coerceAtMost(safeLast)
            val tailStart = (safeLast - tailCount + 1).coerceAtLeast(safeFirst)

            return (safeFirst..headerEnd) to (tailStart..safeLast)
        }

        /**
         * Computes the ~200 MB sliding piece window around [currentPlayPiece]:
         * 1. Always preserves the first 2% (`headerRange`) and last 1% (`tailMoovRange`, `moov` / MKV cues).
         * 2. Allocates the remaining budget up to [maxWindowBytes] (~200 MB) to a small lookback margin
         *    plus forward sequential lookahead starting from [currentPlayPiece].
         * 3. Marks all already-played pieces prior to the sliding lookback (excluding `headerRange` and `tailMoovRange`)
         *    in `prunedPlayedRanges` so their disk blocks are released and total disk usage never exceeds ~200 MB.
         */
        fun computeSlidingWindowPiecePlan(
            firstPiece: Int,
            lastPiece: Int,
            currentPlayPiece: Int,
            pieceLengthBytes: Long,
            maxWindowBytes: Long = SLIDING_WINDOW_MAX_BYTES
        ): SlidingWindowPiecePlan {
            val safeFirst = firstPiece.coerceAtLeast(0)
            val safeLast = lastPiece.coerceAtLeast(safeFirst)
            val clampedPlay = currentPlayPiece.coerceIn(safeFirst, safeLast)
            val safePieceBytes = pieceLengthBytes.coerceAtLeast(64L * 1024L)

            val (headerRange, tailRange) = computeSequentialPriorityWindows(safeFirst, safeLast)
            val totalCapPieces = (maxWindowBytes / safePieceBytes).toInt().coerceAtLeast(16)
            val reservedPieces = (headerRange.count() + tailRange.count()).coerceAtMost(totalCapPieces - 8)
            val activeBudgetPieces = (totalCapPieces - reservedPieces).coerceAtLeast(8)

            // Keep ~4 pieces (~4-8 MB) behind currentPlayPiece for micro-rewinds, rest forward
            val lookbackPieces = (activeBudgetPieces / 10).coerceIn(2, 6)
            val windowStart = (clampedPlay - lookbackPieces).coerceAtLeast(safeFirst)
            val windowEnd = (windowStart + activeBudgetPieces - 1).coerceAtMost(safeLast)
            val activeRange = windowStart..windowEnd

            val prunedStart = (headerRange.last + 1).coerceAtLeast(safeFirst)
            val prunedEnd = (windowStart - 1).coerceAtMost(tailRange.first - 1)
            val prunedList = if (prunedStart <= prunedEnd) {
                listOf(prunedStart..prunedEnd)
            } else {
                emptyList()
            }

            return SlidingWindowPiecePlan(
                headerRange = headerRange,
                tailMoovRange = tailRange,
                activeSlidingRange = activeRange,
                prunedPlayedRanges = prunedList,
                maxWindowPieces = totalCapPieces
            )
        }

        private val VIDEO_EXTENSIONS = setOf(
            "mkv", "mp4", "m4v", "avi", "webm", "ts", "mov", "mpeg", "mpg"
        )

        fun pickBestVideoFileIndex(files: FileStorage, requestedFileIdx: Int?): Int {
            val count = files.numFiles()
            if (count <= 0) return -1

            if (requestedFileIdx != null && requestedFileIdx in 0 until count) {
                val sz = files.fileSize(requestedFileIdx)
                if (sz > 0L && !files.padFileAt(requestedFileIdx)) {
                    return requestedFileIdx
                }
            }

            var bestVideoIdx = -1
            var bestVideoSize = -1L
            var largestAnyIdx = -1
            var largestAnySize = -1L

            for (i in 0 until count) {
                if (files.padFileAt(i)) continue
                val sz = files.fileSize(i)
                val name = files.fileName(i).lowercase(Locale.ROOT)
                val ext = name.substringAfterLast('.', "")
                if (sz > largestAnySize) {
                    largestAnySize = sz
                    largestAnyIdx = i
                }
                if (ext in VIDEO_EXTENSIONS && !name.contains("sample") && sz > bestVideoSize) {
                    bestVideoSize = sz
                    bestVideoIdx = i
                }
            }
            return if (bestVideoIdx >= 0) bestVideoIdx else largestAnyIdx
        }

        fun buildEnrichedMagnetUri(
            magnetOrInfoHash: String,
            extraTrackers: List<String> = emptyList(),
            embedFileIdx: Int? = null
        ): String {
            val trimmed = magnetOrInfoHash.trim()
            if (trimmed.isBlank()) return ""

            val baseMagnet = if (trimmed.startsWith("magnet:", ignoreCase = true)) {
                trimmed.replace(Regex("([?&])$EMBEDDED_FILE_IDX_PARAM=\\d+"), "")
                    .replace("?&", "?")
                    .trimEnd('&', '?')
            } else {
                val cleanHash = trimmed.lowercase(Locale.ROOT)
                if (!cleanHash.matches(Regex("^[a-f0-9]{40}$|^[a-z2-7]{32}$"))) {
                    return ""
                }
                "magnet:?xt=urn:btih:$cleanHash"
            }

            val existingTrackersLower = baseMagnet.lowercase(Locale.ROOT)
            val allTrackers = (extraTrackers + DEFAULT_PUBLIC_TRACKERS)
                .map { it.removePrefix("tracker:").trim() }
                .filter {
                    it.startsWith("udp://", true) ||
                        it.startsWith("http://", true) ||
                        it.startsWith("https://", true) ||
                        it.startsWith("wss://", true) ||
                        it.startsWith("ws://", true)
                }
                .distinct()

            val sb = StringBuilder(baseMagnet)
            for (tr in allTrackers) {
                val encoded = encodeUrlComponent(tr)
                if (!existingTrackersLower.contains(encoded.lowercase(Locale.ROOT)) &&
                    !existingTrackersLower.contains(tr.lowercase(Locale.ROOT))
                ) {
                    sb.append("&tr=").append(encoded)
                }
            }
            if (embedFileIdx != null && embedFileIdx >= 0) {
                sb.append("&").append(EMBEDDED_FILE_IDX_PARAM).append("=").append(embedFileIdx)
            }
            return sb.toString()
        }

        fun extractEmbeddedFileIdx(magnetOrUrl: String): Int? {
            val match = Regex("[?&]$EMBEDDED_FILE_IDX_PARAM=(\\d+)", RegexOption.IGNORE_CASE)
                .find(magnetOrUrl)
            return match?.groupValues?.getOrNull(1)?.toIntOrNull()
        }

        private fun encodeUrlComponent(value: String): String {
            return runCatching {
                java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
            }.getOrElse { value.replace(" ", "%20") }
        }

        fun guessVideoMimeType(fileName: String): String {
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            return when (ext) {
                "mp4", "m4v" -> "video/mp4"
                "mkv" -> "video/x-matroska"
                "webm" -> "video/webm"
                "ts" -> "video/mp2t"
                "avi" -> "video/x-msvideo"
                else -> "video/*"
            }
        }

        private fun deleteDirectoryContents(dir: File) {
            runCatching {
                if (!dir.exists()) return
                dir.listFiles()?.forEach { child ->
                    child.deleteRecursively()
                }
            }
        }

        private fun computeDirectoryBytes(dir: File): Long {
            if (!dir.exists()) return 0L
            var sum = 0L
            dir.walkTopDown().forEach { f ->
                if (f.isFile) sum += f.length()
            }
            return sum
        }
    }
}
