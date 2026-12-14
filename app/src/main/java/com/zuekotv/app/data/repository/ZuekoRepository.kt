package com.zuekotv.app.data.repository

import android.content.Context
import android.net.Uri
import com.zuekotv.app.data.ai.GroqAiService
import com.zuekotv.app.data.backup.BackupManager
import com.zuekotv.app.data.local.AiChannelCleanCacheEntity
import com.zuekotv.app.data.local.AiSynopsisCacheEntity
import com.zuekotv.app.data.local.CategoryPrefEntity
import com.zuekotv.app.data.local.EpgProgramEntity
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.SeriesGroupSummary
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.local.VodWatchlistEntity
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.local.ZuekoDatabase
import com.zuekotv.app.data.model.AddonDiagnosticResult
import com.zuekotv.app.data.model.AiRecommendation
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.SourceType
import com.zuekotv.app.data.model.UpdateReleaseInfo
import com.zuekotv.app.data.model.UserAgentPreset
import com.zuekotv.app.data.parser.M3uStreamingParser
import com.zuekotv.app.data.parser.XmlTvParser
import com.zuekotv.app.data.prefs.AppSettingsRepository
import com.zuekotv.app.data.stremio.VodCatalogAddonEngine
import com.zuekotv.app.data.torrent.TorrentStreamEngine
import com.zuekotv.app.data.updater.AppUpdater
import com.zuekotv.app.data.weather.WeatherService
import com.zuekotv.app.util.SmartFolderClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.util.concurrent.TimeUnit

class ZuekoRepository(private val context: Context) {

    // Singleton OkHttpClient with HTTP/2 + 40 MB Disk Cache + Connection Pooling
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cache(Cache(File(context.cacheDir, "zueko_http_cache_40mb"), 40L * 1024L * 1024L))
        .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(28, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val db = ZuekoDatabase.getInstance(context)
    val dao = db.dao()

    val settingsRepo = AppSettingsRepository(context)
    val vodEngine = VodCatalogAddonEngine(context, httpClient)
    val torrentEngine = TorrentStreamEngine(context)
    val groqAiService = GroqAiService(httpClient)
    val appUpdater = AppUpdater(context, httpClient)
    val weatherService = WeatherService(httpClient)
    val backupManager = BackupManager(dao, settingsRepo)
    val multiBlockIptvRepo = com.zuekotv.app.data.live.ZuekoMultiBlockIptvRepository(context, httpClient)

    // --- Reactive Flows ---
    val sourcesFlow: Flow<List<PlaylistSourceEntity>> = dao.observeSources()
    val playlistContentCountsFlow = dao.observePlaylistContentCounts()
    val activeMediaItemsFlow: Flow<List<MediaItemEntity>> = dao.observeAllActiveMediaItems()
    val vodAddonsFlow: Flow<List<VodAddonEntity>> = dao.observeVodAddons()
    val vodWatchlistFlow: Flow<List<VodWatchlistEntity>> = dao.observeVodWatchlist()
    val favoritesFlow: Flow<List<MediaItemEntity>> = dao.observeFavorites()
    val continueWatchingFlow: Flow<List<WatchProgressEntity>> = dao.observeContinueWatching()
    val allWatchProgressFlow: Flow<List<WatchProgressEntity>> = dao.observeAllWatchProgress()
    val categoryPrefsFlow: Flow<List<CategoryPrefEntity>> = dao.observeCategoryPrefs()
    val deadChannelCountFlow: Flow<Int> = dao.observeDeadChannelCount()
    val tasteEventsFlow = dao.observeTasteEvents()
    val weeklyPlanFlow = dao.observeWeeklyPlan()

    fun observeCountByType(type: MediaType): Flow<Int> = dao.observeCountByType(type)

    fun observeLiveChannels(category: String, showDeadOnly: Boolean): Flow<List<MediaItemEntity>> =
        dao.observeLiveChannels(category, showDeadOnly)

    fun observeLiveChannelsForPlaylist(playlistId: Long): Flow<List<MediaItemEntity>> =
        dao.observeLiveChannelsForPlaylist(playlistId)

    fun observeMovies(category: String): Flow<List<MediaItemEntity>> =
        dao.observeMovies(category)

    fun observeSeriesGroups(category: String): Flow<List<SeriesGroupSummary>> =
        dao.observeSeriesGroups(category)

    fun observeEpisodesForSeries(seriesName: String): Flow<List<MediaItemEntity>> =
        dao.observeEpisodesForSeries(seriesName)

    fun observeEpisodesForSeriesInPlaylist(playlistId: Long, seriesName: String): Flow<List<MediaItemEntity>> =
        dao.observeEpisodesForSeriesInPlaylist(playlistId, seriesName)

    fun observeDistinctCategories(mediaType: MediaType): Flow<List<String>> =
        dao.observeDistinctCategories(mediaType)

    fun observeSearchResults(query: String): Flow<List<MediaItemEntity>> =
        dao.observeSearchResults(query)

    fun observeActiveEpg(nowMs: Long): Flow<List<EpgProgramEntity>> =
        dao.observeActiveEpgWindow(nowMs, nowMs + 6 * 3600_000L)

    // --- Add & Sync M3U / M3U8 Sources ---
    suspend fun addM3uUrlSource(
        name: String,
        url: String,
        epgUrl: String = "",
        uaPreset: UserAgentPreset = UserAgentPreset.DEFAULT,
        customUa: String = "",
        autoUpdateHours: Int = 12,
        isParentalLocked: Boolean = false
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val existingNames = dao.getAllSources().map { it.name }
            val distinctName = com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine.resolveDistinctCustomPlaylistName(
                requestedName = name,
                urlOrPath = url,
                existingNames = existingNames
            )
            val source = PlaylistSourceEntity(
                name = distinctName,
                type = SourceType.M3U_URL,
                url = url.trim(),
                epgUrl = epgUrl.trim(),
                userAgentPreset = uaPreset,
                customUserAgent = customUa.trim(),
                autoUpdateHours = autoUpdateHours,
                isParentalLocked = isParentalLocked
            )
            val id = dao.insertSource(source)
            val saved = source.copy(id = id)
            syncSource(saved)
        }
    }

    suspend fun addM3uFileFromUri(
        name: String,
        uri: Uri,
        uaPreset: UserAgentPreset = UserAgentPreset.DEFAULT,
        customUa: String = ""
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: throw IllegalStateException("No se pudo leer el archivo M3U seleccionado")
            addM3uRawContent(name, content, uaPreset, customUa).getOrThrow()
        }
    }

    suspend fun addM3uRawContent(
        name: String,
        rawContent: String,
        uaPreset: UserAgentPreset = UserAgentPreset.DEFAULT,
        customUa: String = ""
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "playlists").apply { mkdirs() }
            val localFile = File(dir, "local_${System.currentTimeMillis()}.m3u8")
            localFile.writeText(rawContent, Charsets.UTF_8)

            val existingNames = dao.getAllSources().map { it.name }
            val distinctName = com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine.resolveDistinctCustomPlaylistName(
                requestedName = name,
                urlOrPath = localFile.name,
                existingNames = existingNames
            )
            val source = PlaylistSourceEntity(
                name = distinctName,
                type = SourceType.M3U_FILE,
                url = localFile.absolutePath,
                userAgentPreset = uaPreset,
                customUserAgent = customUa.trim(),
                autoUpdateHours = 0
            )
            val id = dao.insertSource(source)
            syncSource(source.copy(id = id))
        }
    }

    suspend fun syncSource(source: PlaylistSourceEntity): Int = withContext(Dispatchers.IO) {
        val favKeys = dao.getFavoriteStreamKeys().toHashSet()
        val deadKeys = dao.getDeadSignalStreamKeys().toHashSet()
        val cachedAiCleanMap = runCatching {
            dao.getAllAiChannelCleanCache().associateBy { it.rawSignature }
        }.getOrDefault(emptyMap())

        dao.deleteItemsForSource(source.id)
        var insertedCount = 0
        var epgUrlToSync = source.epgUrl

        suspend fun insertEnrichedBatch(batch: List<MediaItemEntity>) {
            if (cachedAiCleanMap.isEmpty()) {
                dao.insertMediaBatch(batch)
            } else {
                val enriched = batch.map { item ->
                    val sig = "${item.title}|${item.category}"
                    val hit = cachedAiCleanMap[sig]
                    if (hit != null) {
                        item.copy(
                            cleanTitle = hit.cleanName.ifBlank { item.cleanTitle },
                            genre = "FOLDER:${hit.smartFolderCode}"
                        )
                    } else item
                }
                dao.insertMediaBatch(enriched)
            }
        }

        when (source.type) {
            SourceType.M3U_URL -> {
                val req = Request.Builder()
                    .url(source.url)
                    .header("User-Agent", source.resolvedUserAgent())
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Servidor respondió HTTP ${resp.code} al descargar M3U")
                    }
                    val stream = resp.body?.byteStream()
                        ?: throw IllegalStateException("Lista M3U vacía")
                    val summary = M3uStreamingParser.parseStreamInBatches(
                        inputStream = stream,
                        sourceId = source.id,
                        defaultUserAgent = source.resolvedUserAgent(),
                        existingFavorites = favKeys,
                        existingDeadKeys = deadKeys
                    ) { batch ->
                        insertEnrichedBatch(batch)
                    }
                    insertedCount = summary.totalInserted
                    if (epgUrlToSync.isBlank() && summary.discoveredEpgUrl.isNotBlank()) {
                        epgUrlToSync = summary.discoveredEpgUrl
                        dao.updateSource(source.copy(epgUrl = epgUrlToSync))
                    }
                }
            }

            SourceType.M3U_FILE -> {
                val file = File(source.url)
                if (!file.exists()) {
                    throw IllegalStateException("El archivo M3U local ya no existe")
                }
                file.inputStream().use { stream ->
                    val summary = M3uStreamingParser.parseStreamInBatches(
                        inputStream = stream,
                        sourceId = source.id,
                        defaultUserAgent = source.resolvedUserAgent(),
                        existingFavorites = favKeys,
                        existingDeadKeys = deadKeys
                    ) { batch ->
                        insertEnrichedBatch(batch)
                    }
                    insertedCount = summary.totalInserted
                    if (epgUrlToSync.isBlank() && summary.discoveredEpgUrl.isNotBlank()) {
                        epgUrlToSync = summary.discoveredEpgUrl
                    }
                }
            }
        }

        val now = System.currentTimeMillis()
        dao.updateSourceSyncStats(source.id, insertedCount, now)

        if (epgUrlToSync.isNotBlank()) {
            runCatching { syncEpgForSource(source.id, epgUrlToSync, source.resolvedUserAgent()) }
        }

        insertedCount
    }

    suspend fun syncEpgForSource(sourceId: Long, epgUrl: String, userAgent: String) =
        withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url(epgUrl)
                .header("User-Agent", userAgent)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val stream = resp.body?.byteStream() ?: return@use
                dao.deleteEpgForSource(sourceId)
                dao.pruneExpiredEpg(System.currentTimeMillis() - 2 * 3600_000L)
                XmlTvParser.parseXmlTvStream(
                    rawStream = stream,
                    sourceId = sourceId
                ) { batch ->
                    dao.insertEpgBatch(batch)
                }
            }
        }

    suspend fun syncDueSources(onStartup: Boolean) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val sources = dao.getAllSources().filter { it.isEnabled }
        for (src in sources) {
            val shouldSync = when {
                src.autoUpdateHours == 1 && onStartup -> true
                src.autoUpdateHours >= 12 -> {
                    (now - src.lastSyncTimestamp) >= src.autoUpdateHours * 3600_000L
                }
                else -> false
            }
            if (shouldSync) {
                runCatching { syncSource(src) }
            }
        }
    }

    suspend fun setSourceEnabled(sourceId: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        dao.setSourceEnabled(sourceId, enabled)
    }

    suspend fun enableOnlySource(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.enableOnlyPlaylistSource(playlistId)
    }

    suspend fun renameSource(sourceId: Long, newName: String) = withContext(Dispatchers.IO) {
        val clean = newName.trim()
        if (clean.isNotBlank()) {
            val otherNames = dao.getAllSources().filter { it.id != sourceId }.map { it.name }
            val distinct = com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine.resolveDistinctCustomPlaylistName(
                requestedName = clean,
                urlOrPath = "",
                existingNames = otherNames
            )
            dao.renamePlaylistSource(sourceId, distinct)
        }
    }

    suspend fun deleteSource(sourceId: Long) = withContext(Dispatchers.IO) {
        val src = dao.getSourceById(sourceId)
        if (src?.type == SourceType.M3U_FILE) {
            runCatching { File(src.url).delete() }
        }
        dao.removeSourceCompletely(sourceId)
    }

    suspend fun updateSourceConfig(updated: PlaylistSourceEntity) = withContext(Dispatchers.IO) {
        dao.updateSource(updated)
    }

    // --- ZuekoTasteEngine ("ADN Cinéfilo") & Weekly Plan ("Mi Plan de la Semana") ---

    suspend fun recordTasteViewingSignal(
        itemKey: String,
        title: String,
        mediaType: MediaType,
        genresCsv: String,
        releaseYear: Int,
        durationMinutes: Int,
        languageTag: String,
        completionRatio: Float
    ) = withContext(Dispatchers.IO) {
        if (itemKey.isBlank()) return@withContext
        val existing = dao.getTasteEventByKey(itemKey)
        val cal = java.util.Calendar.getInstance()
        val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val mergedRatio = if (existing != null) {
            kotlin.math.max(existing.completionRatio, completionRatio.coerceIn(0f, 1f))
        } else {
            completionRatio.coerceIn(0f, 1f)
        }
        val entity = com.zuekotv.app.data.local.TasteHistoryEventEntity(
            itemKey = itemKey,
            title = title.ifBlank { existing?.title.orEmpty() },
            mediaType = mediaType,
            genresCsv = genresCsv.ifBlank { existing?.genresCsv.orEmpty() },
            releaseYear = if (releaseYear > 0) releaseYear else (existing?.releaseYear ?: 0),
            durationMinutes = if (durationMinutes > 0) durationMinutes else (existing?.durationMinutes ?: 0),
            languageTag = languageTag.ifBlank { existing?.languageTag.orEmpty() },
            completionRatio = mergedRatio,
            hourOfDay = hour,
            quickFeedback = existing?.quickFeedback.orEmpty(),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertTasteEvent(entity)
    }

    suspend fun setQuickTasteFeedback(
        itemKey: String,
        title: String,
        mediaType: MediaType,
        genresCsv: String,
        releaseYear: Int,
        feedbackCode: String
    ) = withContext(Dispatchers.IO) {
        if (itemKey.isBlank()) return@withContext
        val existing = dao.getTasteEventByKey(itemKey)
        if (existing != null) {
            dao.updateQuickFeedback(itemKey, feedbackCode)
        } else {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            dao.upsertTasteEvent(
                com.zuekotv.app.data.local.TasteHistoryEventEntity(
                    itemKey = itemKey,
                    title = title,
                    mediaType = mediaType,
                    genresCsv = genresCsv,
                    releaseYear = releaseYear,
                    completionRatio = if (feedbackCode == "LOVED") 1.0f else 0.05f,
                    hourOfDay = hour,
                    quickFeedback = feedbackCode,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun clearAllTasteHistory() = withContext(Dispatchers.IO) {
        dao.clearAllTasteEvents()
    }

    suspend fun addOrUpdateWeeklyPlanItem(
        card: com.zuekotv.app.data.model.VodCatalogCardItem,
        priority: com.zuekotv.app.data.model.WeeklyPriorityTier = com.zuekotv.app.data.model.WeeklyPriorityTier.THIS_WEEK,
        knownEpisodeCount: Int = 0
    ) = withContext(Dispatchers.IO) {
        val key = card.effectiveId
        if (key.isBlank()) return@withContext
        val existing = dao.getWeeklyPlanItem(key)
        dao.upsertWeeklyPlanItem(
            com.zuekotv.app.data.local.WeeklyPlanItemEntity(
                itemKey = key,
                imdbId = card.imdbId.ifBlank { card.id },
                rawType = card.rawCatalogType,
                sourceAddonId = card.sourceAddonId,
                mediaType = card.mediaType,
                title = card.title,
                posterUrl = card.posterUrl,
                backdropUrl = card.backdropUrl.ifBlank { card.posterUrl },
                year = card.year,
                rating = card.rating,
                genres = card.genre,
                priorityTier = priority.name,
                knownEpisodeCount = if (knownEpisodeCount > 0) knownEpisodeCount else (existing?.knownEpisodeCount ?: 0),
                hasNewEpisodeBadge = existing?.hasNewEpisodeBadge ?: false,
                addedAt = existing?.addedAt ?: System.currentTimeMillis()
            )
        )
    }

    suspend fun setWeeklyPlanPriority(
        itemKey: String,
        priority: com.zuekotv.app.data.model.WeeklyPriorityTier
    ) = withContext(Dispatchers.IO) {
        dao.updateWeeklyPriority(itemKey, priority.name)
    }

    suspend fun removeWeeklyPlanItem(itemKey: String) = withContext(Dispatchers.IO) {
        dao.deleteWeeklyPlanItem(itemKey)
    }

    suspend fun refreshWeeklySeriesNewEpisodeBadges(tmdbApiKey: String) = withContext(Dispatchers.IO) {
        val seriesItems = dao.getAllWeeklyPlanItems().filter { it.mediaType == MediaType.SERIES }
        if (seriesItems.isEmpty()) return@withContext
        val addons = dao.getEnabledVodAddons()
        for (item in seriesItems.take(8)) {
            runCatching {
                val card = com.zuekotv.app.data.model.VodCatalogCardItem(
                    id = item.imdbId.ifBlank { item.itemKey },
                    imdbId = item.imdbId,
                    rawCatalogType = item.rawType,
                    mediaType = MediaType.SERIES,
                    title = item.title,
                    posterUrl = item.posterUrl,
                    backdropUrl = item.backdropUrl,
                    year = item.year,
                    rating = item.rating,
                    genre = item.genres,
                    sourceAddonId = item.sourceAddonId
                )
                val meta = vodEngine.fetchDetailedMeta(card, tmdbApiKey, addons).getOrNull() ?: return@runCatching
                val currentEpCount = meta.episodes.size
                if (currentEpCount > 0) {
                    val hasNew = item.knownEpisodeCount in 1 until currentEpCount
                    dao.updateWeeklyNewEpisodeBadge(
                        itemKey = item.itemKey,
                        episodeCount = currentEpCount,
                        hasBadge = hasNew || item.hasNewEpisodeBadge
                    )
                }
            }
        }
    }

    /**
     * Cleans dirty IPTV channel names and classifies them into Futuristic Smart Folders,
     * using Groq AI (cached locally in SQLite `ai_channel_clean_cache`) or instant local heuristics if no key is set.
     */
    suspend fun autoCleanAndOrganizeM3uWithAi(apiKey: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val sampleChannels = dao.getLiveChannelsForAiClean(limit = 200)
            if (sampleChannels.isEmpty()) return@runCatching 0

            val existingCache = dao.getAllAiChannelCleanCache().associateBy { it.rawSignature }
            var updatedCount = 0

            // Apply existing cache + deterministic cleaner immediately
            val uncached = ArrayList<MediaItemEntity>()
            for (ch in sampleChannels) {
                val sig = "${ch.title}|${ch.category}"
                val cached = existingCache[sig]
                if (cached != null) {
                    dao.updateCleanedChannelMeta(ch.streamKey, cached.cleanName, "FOLDER:${cached.smartFolderCode}")
                    updatedCount++
                } else {
                    uncached.add(ch)
                }
            }

            if (uncached.isEmpty()) return@runCatching updatedCount

            if (apiKey.trim().isNotBlank()) {
                val batches = uncached.take(120).chunked(30)
                for (batch in batches) {
                    val aiRes = groqAiService.cleanAndClassifyIptvBatch(apiKey, batch).getOrNull()
                    if (!aiRes.isNullOrEmpty()) {
                        val toCache = ArrayList<AiChannelCleanCacheEntity>(aiRes.size)
                        for (item in batch) {
                            val cleanedPair = aiRes[item.streamKey]
                            val cleanTitle = cleanedPair?.first?.takeIf { it.isNotBlank() }
                                ?: SmartFolderClassifier.cleanIptvChannelName(item.title)
                            val folderKind = cleanedPair?.second
                                ?: SmartFolderClassifier.classifySmartFolder(cleanTitle, item.category, item.mediaType)
                            dao.updateCleanedChannelMeta(item.streamKey, cleanTitle, "FOLDER:${folderKind.name}")
                            toCache.add(
                                AiChannelCleanCacheEntity(
                                    rawSignature = "${item.title}|${item.category}",
                                    cleanName = cleanTitle,
                                    smartFolderCode = folderKind.name
                                )
                            )
                            updatedCount++
                        }
                        if (toCache.isNotEmpty()) {
                            dao.upsertAiChannelCleanBatch(toCache)
                        }
                    } else {
                        for (item in batch) {
                            val cleanTitle = SmartFolderClassifier.cleanIptvChannelName(item.title)
                            val folderKind = SmartFolderClassifier.classifySmartFolder(cleanTitle, item.category, item.mediaType)
                            dao.updateCleanedChannelMeta(item.streamKey, cleanTitle, "FOLDER:${folderKind.name}")
                            updatedCount++
                        }
                    }
                }
            } else {
                for (item in uncached) {
                    val cleanTitle = SmartFolderClassifier.cleanIptvChannelName(item.title)
                    val folderKind = SmartFolderClassifier.classifySmartFolder(cleanTitle, item.category, item.mediaType)
                    dao.updateCleanedChannelMeta(item.streamKey, cleanTitle, "FOLDER:${folderKind.name}")
                    updatedCount++
                }
            }
            updatedCount
        }
    }

    // --- Favorites, Dead Signal ("Sin señal") & Watch Progress ---
    suspend fun toggleFavorite(streamKey: String, favorite: Boolean) {
        dao.setFavorite(streamKey, favorite)
    }

    suspend fun setDeadSignal(streamKey: String, isDead: Boolean) {
        dao.setDeadSignal(streamKey, isDead)
    }

    suspend fun saveWatchProgress(progress: WatchProgressEntity) {
        dao.upsertWatchProgress(progress)
    }

    suspend fun removeContinueWatching(streamKey: String) {
        dao.deleteWatchProgress(streamKey)
    }

    suspend fun saveCategoryPref(pref: CategoryPrefEntity) {
        dao.upsertCategoryPref(pref)
    }

    // --- VOD Add-ons (Install, Configure/Update, Sort Order, Instant Ping, Diagnostics) & Watchlist ---
    suspend fun installVodAddon(rawManifestUrl: String, replaceAddonId: Long? = null): Result<VodAddonEntity> =
        withContext(Dispatchers.IO) {
            vodEngine.validateAndBuildAddon(rawManifestUrl).mapCatching { validated ->
                val allExisting = dao.getAllVodAddons()
                val targetToReplace = when {
                    replaceAddonId != null && replaceAddonId > 0L ->
                        allExisting.firstOrNull { it.id == replaceAddonId }
                            ?: allExisting.firstOrNull { it.manifestUrl.equals(validated.manifestUrl, ignoreCase = true) }
                    else ->
                        allExisting.firstOrNull { it.manifestUrl.equals(validated.manifestUrl, ignoreCase = true) }
                }

                if (targetToReplace != null) {
                    val conflicting = allExisting.firstOrNull {
                        it.id != targetToReplace.id && it.manifestUrl.equals(validated.manifestUrl, ignoreCase = true)
                    }
                    if (conflicting != null) {
                        dao.deleteVodAddon(conflicting.id)
                    }
                }

                val nextSortOrder = (allExisting.maxOfOrNull { it.sortOrder } ?: -1) + 1
                val toSave = if (targetToReplace != null) {
                    validated.copy(
                        id = targetToReplace.id,
                        sortOrder = targetToReplace.sortOrder,
                        installedAt = targetToReplace.installedAt,
                        isEnabled = true
                    )
                } else {
                    validated.copy(sortOrder = nextSortOrder)
                }

                val id = dao.upsertVodAddon(toSave)
                vodEngine.clearCatalogCache()
                toSave.copy(id = id)
            }
        }

    suspend fun moveVodAddonOrder(addonRowId: Long, moveUp: Boolean) = withContext(Dispatchers.IO) {
        val currentList = dao.getAllVodAddons().toMutableList()
        val idx = currentList.indexOfFirst { it.id == addonRowId }
        if (idx < 0) return@withContext
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in currentList.indices) return@withContext

        val tmp = currentList[idx]
        currentList[idx] = currentList[swapIdx]
        currentList[swapIdx] = tmp

        currentList.forEachIndexed { index, entity ->
            dao.updateVodAddonSortOrder(entity.id, index)
        }
        vodEngine.clearCatalogCache()
    }

    suspend fun setVodAddonEnabled(addonRowId: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        dao.setVodAddonEnabled(addonRowId, enabled)
        vodEngine.clearCatalogCache()
    }

    suspend fun removeVodAddon(addonRowId: Long) = withContext(Dispatchers.IO) {
        dao.deleteVodAddon(addonRowId)
        vodEngine.clearCatalogCache()
    }

    suspend fun testAndRefreshVodAddon(addon: VodAddonEntity): AddonDiagnosticResult = withContext(Dispatchers.IO) {
        val (refreshed, diag) = vodEngine.testAndReloadAddon(addon)
        if (refreshed != null) {
            dao.upsertVodAddon(refreshed)
        }
        vodEngine.clearCatalogCache()
        diag
    }

    suspend fun toggleVodWatchlist(item: VodWatchlistEntity): Boolean = withContext(Dispatchers.IO) {
        val exists = dao.isInVodWatchlist(item.imdbId)
        if (exists) {
            dao.removeFromVodWatchlist(item.imdbId)
            false
        } else {
            dao.upsertVodWatchlist(item)
            true
        }
    }

    // --- Cached Automatic English -> Spanish Synopsis Translation ---
    suspend fun getOrTranslateSynopsisEs(
        itemId: String,
        title: String,
        rawSynopsis: String,
        apiKey: String,
        autoTranslateEnabled: Boolean
    ): Pair<String, Boolean> = withContext(Dispatchers.IO) {
        if (itemId.isBlank() || rawSynopsis.isBlank()) return@withContext rawSynopsis to false
        val cached = dao.getCachedAiSynopsis(itemId)
        if (!cached.isNullOrBlank()) {
            return@withContext cached to true
        }
        if (!autoTranslateEnabled || apiKey.trim().isBlank()) {
            return@withContext rawSynopsis to false
        }
        if (!GroqAiService.looksLikeEnglishSynopsis(rawSynopsis)) {
            return@withContext rawSynopsis to false
        }
        val translated = groqAiService.translateSynopsisToSpanish(apiKey, rawSynopsis, title).getOrNull()
        if (!translated.isNullOrBlank()) {
            dao.upsertCachedAiSynopsis(AiSynopsisCacheEntity(itemId = itemId, synopsisEs = translated))
            translated to true
        } else {
            rawSynopsis to false
        }
    }

    // --- Groq AI & Updater ---
    suspend fun askWhatToWatch(apiKey: String, model: String, mood: String): Result<List<AiRecommendation>> {
        val sample = dao.sampleCatalogForAi(85)
        return groqAiService.recommendWhatToWatch(apiKey, model, mood, sample)
    }

    suspend fun generateAndSaveSynopsis(
        apiKey: String,
        model: String,
        item: MediaItemEntity
    ): Result<String> {
        val res = groqAiService.generateSpanishSynopsis(
            apiKey = apiKey,
            model = model,
            title = item.seriesName.ifBlank { item.cleanTitle.ifBlank { item.title } },
            mediaType = item.mediaType,
            year = item.year,
            genre = item.genre.ifBlank { item.category }
        )
        res.onSuccess { synopsis ->
            if (synopsis.isNotBlank()) {
                dao.updateSynopsis(item.streamKey, synopsis)
            }
        }
        return res
    }

    suspend fun checkGitHubUpdates(): Result<UpdateReleaseInfo> = appUpdater.checkLatestRelease()

    // --- Optional Open Demo Playlist Helper ---
    suspend fun installDemoOpenPlaylist(): Result<Int> {
        val demoM3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="nasa.tv" group-title="Ciencia y Espacio",NASA TV Public HD
            https://ntv1.akamaized.net/hls/live/2014075/NASA-NTV1-HLS/master.m3u8
            #EXTINF:-1 tvg-id="dw.es" group-title="Noticias Internacionales",DW Español HD
            https://dwamdstream104.akamaized.net/hls/live/2015530/dwstream104/index.m3u8
            #EXTINF:-1 tvg-id="redbull.tv" group-title="Deportes Extremos",Red Bull TV HD
            https://rbmn-live.akamaized.net/hls/live/590964/BoRB-AT/master.m3u8
            #EXTINF:-1 group-title="Películas Abiertas",Big Buck Bunny (2008) [1080p]
            https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4
            #EXTINF:-1 group-title="Películas Abiertas",Sintel (2010) [1080p]
            https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4
            #EXTINF:-1 group-title="Películas Abiertas",Tears of Steel (2012) [1080p]
            https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4
            #EXTINF:-1 group-title="Series Open Source",Cosmos Abierto S01 E01 - El Despegue
            https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4
            #EXTINF:-1 group-title="Series Open Source",Cosmos Abierto S01 E02 - Más Allá
            https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4
        """.trimIndent()
        val stream = ByteArrayInputStream(demoM3u.toByteArray(Charsets.UTF_8))
        return withContext(Dispatchers.IO) {
            runCatching {
                val source = PlaylistSourceEntity(
                    name = "Canales y VOD Abiertos (Demo M3U)",
                    type = SourceType.M3U_FILE,
                    url = ""
                )
                val dir = File(context.filesDir, "playlists").apply { mkdirs() }
                val file = File(dir, "open_demo.m3u8")
                file.writeText(demoM3u, Charsets.UTF_8)
                val saved = source.copy(url = file.absolutePath)
                val id = dao.insertSource(saved)
                val summary = M3uStreamingParser.parseStreamInBatches(
                    inputStream = stream,
                    sourceId = id,
                    defaultUserAgent = UserAgentPreset.DEFAULT.agentString,
                    existingFavorites = emptySet(),
                    existingDeadKeys = emptySet()
                ) { batch -> dao.insertMediaBatch(batch) }
                dao.updateSourceSyncStats(id, summary.totalInserted, System.currentTimeMillis())
                summary.totalInserted
            }
        }
    }
}
