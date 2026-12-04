package com.zuekotv.app.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zuekotv.app.ZuekoApplication
import com.zuekotv.app.data.local.CategoryPrefEntity
import com.zuekotv.app.data.local.EpgProgramEntity
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.SeriesGroupSummary
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.model.AiRecommendation
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.DeviceUiMode
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.PlaybackRequest
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.model.UpdateReleaseInfo
import com.zuekotv.app.data.model.UserAgentPreset
import com.zuekotv.app.data.model.WeatherInfo
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.data.qrserver.QrMagicServer
import com.zuekotv.app.data.weather.WeatherService
import com.zuekotv.app.util.QrCodeGenerator
import com.zuekotv.app.util.WallpaperCacheManager
import com.zuekotv.app.worker.PlaylistSyncWorker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppDestination(val label: String) {
    HOME("Inicio"),
    LIVE_TV("TV en Vivo"),
    MOVIES("Películas"),
    SERIES("Series"),
    SOURCES("Listas"),
    SETTINGS("Ajustes")
}

data class ChannelEpgNowNext(
    val current: EpgProgramEntity?,
    val next: EpgProgramEntity?
) {
    fun progressFraction(nowMs: Long): Float {
        val cur = current ?: return 0f
        val total = (cur.endTimeMs - cur.startTimeMs).coerceAtLeast(1L)
        return ((nowMs - cur.startTimeMs).toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as ZuekoApplication).repository

    // --- Navigation & Splash ---
    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _currentDestination = MutableStateFlow(AppDestination.HOME)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    // --- Global Toast / Status Banner ---
    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    // --- Settings & Counts ---
    val settings: StateFlow<AppSettingsState> = repo.settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsState())

    val sources: StateFlow<List<PlaylistSourceEntity>> = repo.sourcesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveCount = repo.observeCountByType(MediaType.LIVE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val movieCount = repo.observeCountByType(MediaType.MOVIE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val seriesCount = repo.observeCountByType(MediaType.SERIES)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val deadChannelCount = repo.deadChannelCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val favorites: StateFlow<List<MediaItemEntity>> = repo.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val continueWatching: StateFlow<List<WatchProgressEntity>> = repo.continueWatchingFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchProgressMap: StateFlow<Map<String, WatchProgressEntity>> = repo.allWatchProgressFlow
        .map { list -> list.associateBy { it.streamKey } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val categoryPrefs: StateFlow<List<CategoryPrefEntity>> = repo.categoryPrefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Search ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<MediaItemEntity>> = _searchQuery
        .flatMapLatest { q ->
            if (q.trim().length < 2) flowOf(emptyList())
            else repo.observeSearchResults(q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Live TV Filtering + EPG ---
    private val _selectedLiveCategory = MutableStateFlow("")
    val selectedLiveCategory: StateFlow<String> = _selectedLiveCategory.asStateFlow()

    private val _viewingDeadFolder = MutableStateFlow(false)
    val viewingDeadFolder: StateFlow<Boolean> = _viewingDeadFolder.asStateFlow()

    val liveCategories: StateFlow<List<String>> = repo.observeDistinctCategories(MediaType.LIVE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveChannels: StateFlow<List<MediaItemEntity>> = combine(
        _selectedLiveCategory,
        _viewingDeadFolder
    ) { cat, deadOnly -> cat to deadOnly }
        .flatMapLatest { (cat, deadOnly) ->
            repo.observeLiveChannels(if (deadOnly) "" else cat, deadOnly)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val tickerMinuteFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000L)
        }
    }

    val epgMap: StateFlow<Map<String, ChannelEpgNowNext>> = tickerMinuteFlow
        .flatMapLatest { nowMs ->
            repo.observeActiveEpg(nowMs).map { programs ->
                val grouped = programs.groupBy { it.channelId.lowercase() }
                val out = HashMap<String, ChannelEpgNowNext>(grouped.size)
                for ((chKey, list) in grouped) {
                    val cur = list.firstOrNull { it.startTimeMs <= nowMs && it.endTimeMs > nowMs }
                    val nxt = list.firstOrNull { it.startTimeMs > nowMs }
                    out[chKey] = ChannelEpgNowNext(cur, nxt)
                }
                out
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // --- Movies Filtering ---
    private val _selectedMovieCategory = MutableStateFlow("")
    val selectedMovieCategory: StateFlow<String> = _selectedMovieCategory.asStateFlow()

    val movieCategories: StateFlow<List<String>> = repo.observeDistinctCategories(MediaType.MOVIE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movies: StateFlow<List<MediaItemEntity>> = _selectedMovieCategory
        .flatMapLatest { cat -> repo.observeMovies(cat) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Series Filtering & Detail ---
    private val _selectedSeriesCategory = MutableStateFlow("")
    val selectedSeriesCategory: StateFlow<String> = _selectedSeriesCategory.asStateFlow()

    val seriesCategories: StateFlow<List<String>> = repo.observeDistinctCategories(MediaType.SERIES)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesGroups: StateFlow<List<SeriesGroupSummary>> = _selectedSeriesCategory
        .flatMapLatest { cat -> repo.observeSeriesGroups(cat) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeSeriesGroup = MutableStateFlow<SeriesGroupSummary?>(null)
    val activeSeriesGroup: StateFlow<SeriesGroupSummary?> = _activeSeriesGroup.asStateFlow()

    val activeSeriesEpisodes: StateFlow<List<MediaItemEntity>> = _activeSeriesGroup
        .flatMapLatest { grp ->
            if (grp == null) flowOf(emptyList())
            else repo.observeEpisodesForSeries(grp.seriesName)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Movie / Stream Detail Modal ---
    private val _selectedDetailItem = MutableStateFlow<MediaItemEntity?>(null)
    val selectedDetailItem: StateFlow<MediaItemEntity?> = _selectedDetailItem.asStateFlow()

    // --- Active Player & PiP ---
    private val _activePlayback = MutableStateFlow<PlaybackRequest?>(null)
    val activePlayback: StateFlow<PlaybackRequest?> = _activePlayback.asStateFlow()

    private val _isInPipMode = MutableStateFlow(false)
    val isInPipMode: StateFlow<Boolean> = _isInPipMode.asStateFlow()

    // --- Parental Control Gate ---
    private val _isParentalSessionUnlocked = MutableStateFlow(false)
    val isParentalSessionUnlocked: StateFlow<Boolean> = _isParentalSessionUnlocked.asStateFlow()

    private val _pendingPinCallback = MutableStateFlow<(() -> Unit)?>(null)
    val showPinUnlockDialog: StateFlow<Boolean> = _pendingPinCallback
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // --- QR Magic Server State ---
    private var qrServer: QrMagicServer? = null
    private val _qrServerUrl = MutableStateFlow("")
    val qrServerUrl: StateFlow<String> = _qrServerUrl.asStateFlow()

    private val _qrBitmap = MutableStateFlow<Bitmap?>(null)
    val qrBitmap: StateFlow<Bitmap?> = _qrBitmap.asStateFlow()

    private val _qrRecentLogs = MutableStateFlow<List<String>>(emptyList())
    val qrRecentLogs: StateFlow<List<String>> = _qrRecentLogs.asStateFlow()

    // --- Groq AI "¿Qué veo hoy?" ---
    private val _showAiDialog = MutableStateFlow(false)
    val showAiDialog: StateFlow<Boolean> = _showAiDialog.asStateFlow()

    private val _aiRecommendations = MutableStateFlow<List<AiRecommendation>>(emptyList())
    val aiRecommendations: StateFlow<List<AiRecommendation>> = _aiRecommendations.asStateFlow()

    private val _isLoadingAi = MutableStateFlow(false)
    val isLoadingAi: StateFlow<Boolean> = _isLoadingAi.asStateFlow()

    private val _aiError = MutableStateFlow("")
    val aiError: StateFlow<String> = _aiError.asStateFlow()

    // --- GitHub Auto-Updater ---
    private val _availableUpdate = MutableStateFlow<UpdateReleaseInfo?>(null)
    val availableUpdate: StateFlow<UpdateReleaseInfo?> = _availableUpdate.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _apkDownloadProgress = MutableStateFlow<Int?>(null)
    val apkDownloadProgress: StateFlow<Int?> = _apkDownloadProgress.asStateFlow()

    // --- Weather (IP Geolocation + Open-Meteo, 30-min cache, 0 GPS permissions) ---
    private val _weatherInfo = MutableStateFlow<WeatherInfo?>(null)
    val weatherInfo: StateFlow<WeatherInfo?> = _weatherInfo.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { repo.dao.restoreAllHiddenCategories() }
            repo.syncDueSources(onStartup = true)
        }
        viewModelScope.launch {
            val initialSettings = repo.settingsRepo.settingsFlow.first()
            val cached = initialSettings.persistedWeatherInfo
            if (cached != null && WeatherService.isCacheFresh(cached.fetchedAtMs, System.currentTimeMillis())) {
                _weatherInfo.value = cached
            }
            if (initialSettings.autoCheckUpdates) {
                repo.checkGitHubUpdates().onSuccess { rel ->
                    if (rel.isNewer) {
                        _availableUpdate.value = rel
                    }
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                val persisted = runCatching { repo.settingsRepo.settingsFlow.first().persistedWeatherInfo }.getOrNull()
                val latest = repo.weatherService.getWeatherCached(
                    persistedCache = persisted,
                    onSaveCache = { info -> repo.settingsRepo.saveCachedWeather(info) }
                )
                if (latest != null) {
                    _weatherInfo.value = latest
                }
                delay(WeatherService.CACHE_TTL_MS)
            }
        }
    }

    fun dismissSplash() {
        _showSplash.value = false
    }

    fun navigateTo(dest: AppDestination) {
        _activeSeriesGroup.value = null
        _currentDestination.value = dest
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setPipMode(inPip: Boolean) {
        _isInPipMode.value = inPip
    }

    // --- Category Filtering & Parental Lock ---
    fun isCategoryLocked(type: MediaType, category: String): Boolean {
        if (category.isBlank()) return false
        val key = "${type.name}:$category"
        val locked = categoryPrefs.value.firstOrNull { it.categoryKey == key }?.isParentalLocked == true
        return locked && settings.value.hasParentalPin && !_isParentalSessionUnlocked.value
    }

    fun selectLiveCategory(category: String) {
        _viewingDeadFolder.value = false
        if (isCategoryLocked(MediaType.LIVE, category)) {
            requireParentalUnlock { _selectedLiveCategory.value = category }
        } else {
            _selectedLiveCategory.value = category
        }
    }

    fun toggleDeadFolderView(showDead: Boolean) {
        _viewingDeadFolder.value = showDead
    }

    fun selectMovieCategory(category: String) {
        if (isCategoryLocked(MediaType.MOVIE, category)) {
            requireParentalUnlock { _selectedMovieCategory.value = category }
        } else {
            _selectedMovieCategory.value = category
        }
    }

    fun selectSeriesCategory(category: String) {
        if (isCategoryLocked(MediaType.SERIES, category)) {
            requireParentalUnlock { _selectedSeriesCategory.value = category }
        } else {
            _selectedSeriesCategory.value = category
        }
    }

    fun requireParentalUnlock(onUnlocked: () -> Unit) {
        if (!settings.value.hasParentalPin || _isParentalSessionUnlocked.value) {
            onUnlocked()
        } else {
            _pendingPinCallback.value = onUnlocked
        }
    }

    fun submitParentalPin(pin: String): Boolean {
        val valid = repo.settingsRepo.verifyPin(pin, settings.value.parentalPinHash)
        if (valid) {
            _isParentalSessionUnlocked.value = true
            val cb = _pendingPinCallback.value
            _pendingPinCallback.value = null
            cb?.invoke()
        }
        return valid
    }

    fun dismissPinDialog() {
        _pendingPinCallback.value = null
    }

    // --- Playback Orchestration ---
    fun playMediaItem(item: MediaItemEntity, multiviewPartner: MediaItemEntity? = null) {
        val sourceLocked = sources.value.firstOrNull { it.id == item.sourceId }?.isParentalLocked == true
        val catLocked = isCategoryLocked(item.mediaType, item.category)
        if ((sourceLocked || catLocked) && settings.value.hasParentalPin && !_isParentalSessionUnlocked.value) {
            requireParentalUnlock { playMediaItemInternal(item, multiviewPartner) }
        } else {
            playMediaItemInternal(item, multiviewPartner)
        }
    }

    private fun playMediaItemInternal(item: MediaItemEntity, multiviewPartner: MediaItemEntity?) {
        if (item.streamUrl.isBlank()) {
            emitToast("Este elemento no contiene un enlace directo reproducible.")
            return
        }

        viewModelScope.launch {
            val savedPos = watchProgressMap.value[item.streamKey]?.positionMs ?: 0L
            val liveQueue = if (item.mediaType == MediaType.LIVE) {
                val currentFiltered = liveChannels.value
                val baseList = if (currentFiltered.any { it.streamKey == item.streamKey } && currentFiltered.size >= 2) {
                    currentFiltered
                } else {
                    runCatching { repo.observeLiveChannels("", false).first() }.getOrDefault(currentFiltered)
                }
                baseList.take(300).map { ch ->
                    PlaybackRequest(
                        streamKey = ch.streamKey,
                        title = ch.title,
                        subtitle = ch.category,
                        streamUrl = ch.streamUrl,
                        logoUrl = ch.logoUrl,
                        mediaType = MediaType.LIVE,
                        userAgent = ch.userAgent
                    )
                }
            } else emptyList()

            val epQueue = if (item.mediaType == MediaType.SERIES) {
                activeSeriesEpisodes.value.filter { it.streamUrl.isNotBlank() }.map { ep ->
                    PlaybackRequest(
                        streamKey = ep.streamKey,
                        title = ep.title,
                        subtitle = "${ep.seriesName} • T${ep.seasonNumber} E${ep.episodeNumber}",
                        streamUrl = ep.streamUrl,
                        logoUrl = ep.logoUrl,
                        mediaType = MediaType.SERIES,
                        userAgent = ep.userAgent,
                        seriesName = ep.seriesName,
                        seasonNumber = ep.seasonNumber,
                        episodeNumber = ep.episodeNumber
                    )
                }
            } else emptyList()

            val partnerReq = multiviewPartner?.let { p ->
                PlaybackRequest(
                    streamKey = p.streamKey,
                    title = p.title,
                    subtitle = p.category,
                    streamUrl = p.streamUrl,
                    logoUrl = p.logoUrl,
                    mediaType = MediaType.LIVE,
                    userAgent = p.userAgent
                )
            }

            if (item.mediaType == MediaType.LIVE) {
                repo.settingsRepo.recordLiveChannelVisit(item.streamKey)
            }

            _selectedDetailItem.value = null
            _activePlayback.value = PlaybackRequest(
                streamKey = item.streamKey,
                title = item.title,
                subtitle = if (item.mediaType == MediaType.SERIES && item.seasonNumber > 0) {
                    "${item.seriesName} • T${item.seasonNumber} E${item.episodeNumber}"
                } else {
                    item.category
                },
                streamUrl = item.streamUrl,
                logoUrl = item.logoUrl,
                mediaType = item.mediaType,
                userAgent = item.userAgent,
                seriesName = item.seriesName,
                seasonNumber = item.seasonNumber,
                episodeNumber = item.episodeNumber,
                startPositionMs = if (item.mediaType == MediaType.LIVE) 0L else savedPos,
                episodeQueue = epQueue,
                liveChannelQueue = liveQueue,
                initialMultiviewSecond = partnerReq
            )
        }
    }

    fun playFromWatchProgress(wp: WatchProgressEntity) {
        _activePlayback.value = PlaybackRequest(
            streamKey = wp.streamKey,
            title = wp.title,
            subtitle = wp.subtitle,
            streamUrl = wp.streamUrl,
            logoUrl = wp.logoUrl,
            mediaType = wp.mediaType,
            userAgent = wp.userAgent,
            seriesName = wp.seriesName,
            seasonNumber = wp.seasonNumber,
            episodeNumber = wp.episodeNumber,
            startPositionMs = wp.positionMs
        )
    }

    fun switchPlaybackRequest(nextReq: PlaybackRequest) {
        if (nextReq.mediaType == MediaType.LIVE) {
            viewModelScope.launch { repo.settingsRepo.recordLiveChannelVisit(nextReq.streamKey) }
        }
        _activePlayback.value = nextReq
    }

    fun recallPreviousLiveChannel() {
        val prevKey = settings.value.previousLiveStreamKey
        if (prevKey.isBlank()) {
            emitToast("Aún no hay un canal anterior registrado.")
            return
        }
        viewModelScope.launch {
            val prevItem = repo.dao.getItemByKey(prevKey)
            if (prevItem != null) {
                playMediaItem(prevItem)
            } else {
                emitToast("El canal anterior ya no está disponible.")
            }
        }
    }

    fun closePlayer() {
        _activePlayback.value = null
    }

    fun recordPlaybackProgress(req: PlaybackRequest, positionMs: Long, durationMs: Long, completed: Boolean = false) {
        if (req.mediaType == MediaType.LIVE) return
        val isDone = completed || (durationMs > 30_000L && positionMs >= (durationMs * 92L) / 100L)
        viewModelScope.launch {
            repo.saveWatchProgress(
                WatchProgressEntity(
                    streamKey = req.streamKey,
                    title = req.title,
                    subtitle = req.subtitle,
                    seriesName = req.seriesName,
                    seasonNumber = req.seasonNumber,
                    episodeNumber = req.episodeNumber,
                    mediaType = req.mediaType,
                    streamUrl = req.streamUrl,
                    logoUrl = req.logoUrl,
                    userAgent = req.userAgent,
                    positionMs = positionMs,
                    durationMs = durationMs.coerceAtLeast(0L),
                    isCompleted = isDone
                )
            )
        }
    }

    fun toggleEpisodeWatched(ep: MediaItemEntity, watched: Boolean) {
        viewModelScope.launch {
            repo.saveWatchProgress(
                WatchProgressEntity(
                    streamKey = ep.streamKey,
                    title = ep.title,
                    subtitle = "${ep.seriesName} • T${ep.seasonNumber} E${ep.episodeNumber}",
                    seriesName = ep.seriesName,
                    seasonNumber = ep.seasonNumber,
                    episodeNumber = ep.episodeNumber,
                    mediaType = MediaType.SERIES,
                    streamUrl = ep.streamUrl,
                    logoUrl = ep.logoUrl,
                    userAgent = ep.userAgent,
                    positionMs = if (watched) 1000L else 0L,
                    durationMs = 1000L,
                    isCompleted = watched
                )
            )
        }
    }

    fun removeFromContinueWatching(streamKey: String) {
        viewModelScope.launch { repo.removeContinueWatching(streamKey) }
    }

    // --- Item & Series Details ---
    fun openItemDetail(item: MediaItemEntity) {
        _selectedDetailItem.value = item
    }

    fun closeItemDetail() {
        _selectedDetailItem.value = null
    }

    fun openSeriesGroup(group: SeriesGroupSummary) {
        _activeSeriesGroup.value = group
    }

    fun closeSeriesGroup() {
        _activeSeriesGroup.value = null
    }

    // --- Favorites & Dead Signal ("Sin señal") ---
    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch {
            val next = !item.isFavorite
            repo.toggleFavorite(item.streamKey, next)
            emitToast(if (next) "Añadido a Favoritos" else "Quitado de Favoritos")
        }
    }

    fun markChannelDeadSignal(streamKey: String, dead: Boolean) {
        viewModelScope.launch {
            repo.setDeadSignal(streamKey, dead)
            emitToast(if (dead) "Canal movido a carpeta 'Sin señal'" else "Canal restaurado a TV en Vivo")
        }
    }

    // --- M3U / M3U8 Lists Management ---
    fun addM3uUrl(
        name: String,
        url: String,
        epgUrl: String,
        uaPreset: UserAgentPreset,
        customUa: String,
        autoUpdateHours: Int
    ) {
        viewModelScope.launch {
            _isSyncing.value = true
            repo.addM3uUrlSource(name, url, epgUrl, uaPreset, customUa, autoUpdateHours)
                .onSuccess { count -> emitToast("¡Lista M3U cargada ($count canales/contenidos)!") }
                .onFailure { e -> emitToast("Error M3U: ${e.message}") }
            _isSyncing.value = false
        }
    }

    fun addM3uFile(name: String, uri: Uri, uaPreset: UserAgentPreset, customUa: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            repo.addM3uFileFromUri(name, uri, uaPreset, customUa)
                .onSuccess { count -> emitToast("¡Archivo M3U importado ($count elementos)!") }
                .onFailure { e -> emitToast("Error importando archivo: ${e.message}") }
            _isSyncing.value = false
        }
    }

    fun syncSingleSource(source: PlaylistSourceEntity) {
        viewModelScope.launch {
            _isSyncing.value = true
            runCatching { repo.syncSource(source) }
                .onSuccess { count -> emitToast("Actualizado '${source.name}' ($count elementos)") }
                .onFailure { e -> emitToast("Error al actualizar: ${e.message}") }
            _isSyncing.value = false
        }
    }

    fun deleteSource(sourceId: Long) {
        viewModelScope.launch {
            repo.deleteSource(sourceId)
            emitToast("Lista eliminada")
        }
    }

    fun toggleSourceParentalLock(source: PlaylistSourceEntity) {
        viewModelScope.launch {
            repo.updateSourceConfig(source.copy(isParentalLocked = !source.isParentalLocked))
        }
    }

    fun loadOpenDemoContent() {
        viewModelScope.launch {
            _isSyncing.value = true
            repo.installDemoOpenPlaylist()
                .onSuccess { count -> emitToast("¡Catálogo demo M3U cargado ($count elementos)!") }
                .onFailure { e -> emitToast("Error cargando demo: ${e.message}") }
            _isSyncing.value = false
        }
    }

    // --- QR Magic Server (Phone -> TV: M3U & Wallpaper) ---
    fun startQrMagicServer() {
        if (qrServer == null) {
            qrServer = QrMagicServer(
                onAddM3uUrl = { name, url, epg, ua ->
                    val res = repo.addM3uUrlSource(name, url, epg, ua)
                    res.onSuccess { c -> appendQrLog("Lista M3U recibida: $name ($c items)") }
                    res
                },
                onAddM3uContent = { name, content, ua ->
                    val res = repo.addM3uRawContent(name, content, ua)
                    res.onSuccess { c -> appendQrLog("Archivo M3U recibido: $name ($c items)") }
                    res
                },
                onUploadWallpaperBytes = { bytes ->
                    runCatching {
                        val cached = WallpaperCacheManager.importFromBytes(getApplication(), bytes)
                            ?: throw IllegalStateException("Imagen no compatible")
                        repo.settingsRepo.setCustomWallpaper(cached.sharpPath, cached.blurredPath, cached.timestamp)
                        appendQrLog("¡Nuevo fondo personalizado aplicado!")
                        cached.sharpPath
                    }
                }
            )
        }
        val url = qrServer?.start().orEmpty()
        _qrServerUrl.value = url
        if (url.isNotBlank()) {
            viewModelScope.launch {
                _qrBitmap.value = QrCodeGenerator.generateQrBitmap(url, 512)
            }
        }
    }

    fun stopQrMagicServer() {
        qrServer?.stop()
        _qrServerUrl.value = ""
    }

    private fun appendQrLog(msg: String) {
        _qrRecentLogs.value = (listOf(msg) + _qrRecentLogs.value).take(6)
        emitToast(msg)
    }

    // --- Settings, Device Mode, Wallpaper, Backup ---
    fun selectDeviceUiMode(mode: DeviceUiMode, showToastFeedback: Boolean = false) {
        viewModelScope.launch {
            repo.settingsRepo.setDeviceUiMode(mode)
            if (showToastFeedback) {
                emitToast("Modo activado: ${mode.label}")
            }
        }
    }

    fun updateGlassOpacity(value: Float) {
        viewModelScope.launch { repo.settingsRepo.setGlassOpacity(value) }
    }

    fun updateBackgroundDim(value: Float) {
        viewModelScope.launch { repo.settingsRepo.setBackgroundDim(value) }
    }

    fun updateBackgroundBlur(value: Float) {
        viewModelScope.launch { repo.settingsRepo.setBackgroundBlur(value) }
    }

    fun selectPresetWallpaper(preset: PresetWallpaper) {
        viewModelScope.launch { repo.settingsRepo.setPresetWallpaper(preset) }
    }

    fun selectBundledWallpaper(wallpaper: BundledWallpaper) {
        viewModelScope.launch {
            repo.settingsRepo.setBundledWallpaper(wallpaper)
            val blurPath = WallpaperCacheManager.prepareBundledBlur(
                context = getApplication(),
                resId = wallpaper.resId,
                keyName = wallpaper.name
            ).orEmpty()
            if (blurPath.isNotBlank()) {
                repo.settingsRepo.setBundledWallpaper(wallpaper, blurPath)
            }
            emitToast("${wallpaper.label} aplicado")
        }
    }

    fun importWallpaperFromGallery(uri: Uri) {
        viewModelScope.launch {
            val cached = WallpaperCacheManager.importFromUri(getApplication(), uri)
            if (cached != null) {
                repo.settingsRepo.setCustomWallpaper(cached.sharpPath, cached.blurredPath, cached.timestamp)
                emitToast("Fondo personalizado aplicado al instante")
            } else {
                emitToast("No se pudo procesar la imagen seleccionada")
            }
        }
    }

    fun removeCustomWallpaper() {
        viewModelScope.launch {
            WallpaperCacheManager.removeCustomWallpaperFiles(getApplication())
            repo.settingsRepo.clearCustomWallpaper()
            emitToast("Imagen personalizada quitada")
        }
    }

    fun setRealBlurAndroid12(enabled: Boolean) {
        viewModelScope.launch { repo.settingsRepo.setEnableRealBlurAndroid12(enabled) }
    }

    fun updateParentalPin(newPin: String) {
        viewModelScope.launch {
            repo.settingsRepo.setParentalPin(newPin)
            _isParentalSessionUnlocked.value = newPin.isBlank()
            emitToast(if (newPin.isBlank()) "Control Parental desactivado" else "PIN Parental guardado")
        }
    }

    fun updateAutoSyncInterval(hours: Int) {
        viewModelScope.launch {
            repo.settingsRepo.setAutoSyncHours(hours)
            PlaylistSyncWorker.schedule(getApplication(), hours)
            emitToast(if (hours == 0) "Sincronización automática desactivada" else "Sincronización cada ${hours}h activada")
        }
    }

    fun saveGroqSettings(apiKey: String, model: String) {
        viewModelScope.launch {
            repo.settingsRepo.setGroqConfig(apiKey, model)
            emitToast("Configuración de Groq AI guardada en local")
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = repo.backupManager.exportBackupJson()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("No se pudo abrir el archivo destino")
            }
                .onSuccess { emitToast("Respaldo .json exportado con éxito") }
                .onFailure { e -> emitToast("Error exportando respaldo: ${e.message}") }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            _isSyncing.value = true
            runCatching {
                val raw = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                } ?: throw IllegalStateException("No se pudo leer el archivo .json")
                val addedIds = repo.backupManager.importBackupJson(raw).getOrThrow()
                for (id in addedIds) {
                    repo.dao.getSourceById(id)?.let { src ->
                        runCatching { repo.syncSource(src) }
                    }
                }
            }
                .onSuccess { emitToast("¡Copia de seguridad restaurada correctamente!") }
                .onFailure { e -> emitToast("Error importando respaldo: ${e.message}") }
            _isSyncing.value = false
        }
    }

    // --- Groq AI Actions ---
    fun openWhatToWatchDialog(initialMood: String = "Sorpréndeme con lo mejor de mi catálogo") {
        _showAiDialog.value = true
        requestAiRecommendations(initialMood)
    }

    fun closeWhatToWatchDialog() {
        _showAiDialog.value = false
    }

    fun requestAiRecommendations(mood: String) {
        val s = settings.value
        _isLoadingAi.value = true
        _aiError.value = ""
        viewModelScope.launch {
            repo.askWhatToWatch(s.groqApiKey, s.groqModel, mood)
                .onSuccess { recs -> _aiRecommendations.value = recs }
                .onFailure { err -> _aiError.value = err.message ?: "Error consultando Groq AI" }
            _isLoadingAi.value = false
        }
    }

    fun playAiRecommendation(rec: AiRecommendation) {
        viewModelScope.launch {
            val item = repo.dao.getItemByKey(rec.streamKey)
            if (item != null) {
                _showAiDialog.value = false
                if (item.mediaType == MediaType.SERIES && item.streamUrl.isBlank()) {
                    _currentDestination.value = AppDestination.SERIES
                    val grp = seriesGroups.value.firstOrNull {
                        it.seriesName.equals(item.seriesName, ignoreCase = true) ||
                            it.representativeKey == item.streamKey
                    }
                    if (grp != null) openSeriesGroup(grp)
                } else {
                    playMediaItem(item)
                }
            }
        }
    }

    fun generateMissingSynopsisForSelected() {
        val item = _selectedDetailItem.value ?: return
        val s = settings.value
        viewModelScope.launch {
            emitToast("Generando sinopsis en español con Groq AI...")
            repo.generateAndSaveSynopsis(s.groqApiKey, s.groqModel, item)
                .onSuccess { syn ->
                    _selectedDetailItem.value = item.copy(synopsis = syn)
                    emitToast("Sinopsis generada")
                }
                .onFailure { e -> emitToast(e.message ?: "Error generando sinopsis") }
        }
    }

    // --- GitHub Auto-Updater ---
    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { repo.settingsRepo.setAutoCheckUpdates(enabled) }
    }

    fun checkUpdatesManually() {
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            repo.checkGitHubUpdates()
                .onSuccess { info ->
                    if (info.isNewer) {
                        _availableUpdate.value = info
                    } else {
                        emitToast("Ya tienes la última versión (${info.versionClean})")
                    }
                }
                .onFailure { e -> emitToast("Actualizador: ${e.message}") }
            _isCheckingUpdate.value = false
        }
    }

    fun dismissUpdateDialog() {
        _availableUpdate.value = null
    }

    fun downloadAndInstallUpdate(info: UpdateReleaseInfo) {
        if (info.apkDownloadUrl.isBlank()) {
            emitToast("El release no contiene ZUEKO-TV.apk todavía")
            return
        }
        viewModelScope.launch {
            _apkDownloadProgress.value = 0
            repo.appUpdater.downloadApk(info.apkDownloadUrl) { pct ->
                _apkDownloadProgress.value = pct
            }.onSuccess { apkFile ->
                _apkDownloadProgress.value = null
                val launched = repo.appUpdater.launchPackageInstaller(apkFile)
                if (!launched) {
                    emitToast("Autoriza 'Instalar apps desconocidas' y vuelve a pulsar Actualizar")
                }
            }.onFailure { err ->
                _apkDownloadProgress.value = null
                emitToast("Error descargando actualización: ${err.message}")
            }
        }
    }

    fun emitToast(msg: String) {
        _toastEvents.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        qrServer?.stop()
    }
}
