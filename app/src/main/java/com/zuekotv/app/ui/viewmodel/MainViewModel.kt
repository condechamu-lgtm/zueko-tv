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
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.local.VodWatchlistEntity
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.model.AiRecommendation
import com.zuekotv.app.data.model.BufferProfile
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.DeviceUiMode
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.PlaybackRequest
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.model.SubtitleBgOption
import com.zuekotv.app.data.model.SubtitleColorOption
import com.zuekotv.app.data.model.SubtitleSizeOption
import com.zuekotv.app.data.model.UpdateReleaseInfo
import com.zuekotv.app.data.model.UserAgentPreset
import com.zuekotv.app.data.model.VodAddonStream
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow
import com.zuekotv.app.data.model.VodDetailedMeta
import com.zuekotv.app.data.model.VodEpisodeInfo
import com.zuekotv.app.data.model.VodSectionFilter
import com.zuekotv.app.data.model.WeatherInfo
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.data.qrserver.QrMagicServer
import com.zuekotv.app.data.stremio.VodCatalogAddonEngine
import com.zuekotv.app.data.weather.WeatherService
import com.zuekotv.app.util.QrCodeGenerator
import com.zuekotv.app.util.WallpaperCacheManager
import com.zuekotv.app.worker.PlaylistSyncWorker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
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

    // --- Settings, Sources, Add-ons & Watchlist ---
    val settings: StateFlow<AppSettingsState> = repo.settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsState())

    val sources: StateFlow<List<PlaylistSourceEntity>> = repo.sourcesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vodAddons: StateFlow<List<VodAddonEntity>> = repo.vodAddonsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vodWatchlist: StateFlow<List<VodWatchlistEntity>> = repo.vodWatchlistFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movieWatchlist: StateFlow<List<VodWatchlistEntity>> = vodWatchlist
        .map { list -> list.filter { it.mediaType == MediaType.MOVIE } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesWatchlist: StateFlow<List<VodWatchlistEntity>> = vodWatchlist
        .map { list -> list.filter { it.mediaType == MediaType.SERIES } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isInstallingAddon = MutableStateFlow(false)
    val isInstallingAddon: StateFlow<Boolean> = _isInstallingAddon.asStateFlow()

    private val _focusAddonsInSettingsTick = MutableStateFlow(0)
    val focusAddonsInSettingsTick: StateFlow<Int> = _focusAddonsInSettingsTick.asStateFlow()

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

    // --- Global Search (M3U + Debounced VOD Catalog) ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<MediaItemEntity>> = _searchQuery
        .flatMapLatest { q ->
            if (q.trim().length < 2) flowOf(emptyList())
            else repo.observeSearchResults(q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val homeVodSearchResults: StateFlow<List<VodCatalogCardItem>> = _searchQuery
        .debounce(320L)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { q ->
            if (q.length < 2) {
                flowOf(emptyList())
            } else {
                flow {
                    val tmdb = settings.value.tmdbApiKey
                    val combined = coroutineScope {
                        val moviesDef = async { repo.vodEngine.searchCatalog(MediaType.MOVIE, q, tmdb) }
                        val seriesDef = async { repo.vodEngine.searchCatalog(MediaType.SERIES, q, tmdb) }
                        (moviesDef.await().take(12) + seriesDef.await().take(12))
                    }
                    emit(combined)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Dynamic VOD Catalogs (Movies & Series: 6h Cache + Current Year + Catalog Add-ons) ---
    private val _movieSectionFilter = MutableStateFlow(VodSectionFilter.CATALOG)
    val movieSectionFilter: StateFlow<VodSectionFilter> = _movieSectionFilter.asStateFlow()

    private val _seriesSectionFilter = MutableStateFlow(VodSectionFilter.CATALOG)
    val seriesSectionFilter: StateFlow<VodSectionFilter> = _seriesSectionFilter.asStateFlow()

    private val _movieCatalogRows = MutableStateFlow<List<VodCatalogRow>>(emptyList())
    val movieCatalogRows: StateFlow<List<VodCatalogRow>> = _movieCatalogRows.asStateFlow()

    private val _seriesCatalogRows = MutableStateFlow<List<VodCatalogRow>>(emptyList())
    val seriesCatalogRows: StateFlow<List<VodCatalogRow>> = _seriesCatalogRows.asStateFlow()

    private val _isLoadingMovieCatalog = MutableStateFlow(false)
    val isLoadingMovieCatalog: StateFlow<Boolean> = _isLoadingMovieCatalog.asStateFlow()

    private val _isLoadingSeriesCatalog = MutableStateFlow(false)
    val isLoadingSeriesCatalog: StateFlow<Boolean> = _isLoadingSeriesCatalog.asStateFlow()

    private val _movieCatalogSearch = MutableStateFlow("")
    val movieCatalogSearch: StateFlow<String> = _movieCatalogSearch.asStateFlow()

    val movieCatalogSearchResults: StateFlow<List<VodCatalogCardItem>> = _movieCatalogSearch
        .debounce(320L)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { q ->
            if (q.length < 2) flowOf(emptyList())
            else flow { emit(repo.vodEngine.searchCatalog(MediaType.MOVIE, q, settings.value.tmdbApiKey)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _seriesCatalogSearch = MutableStateFlow("")
    val seriesCatalogSearch: StateFlow<String> = _seriesCatalogSearch.asStateFlow()

    val seriesCatalogSearchResults: StateFlow<List<VodCatalogCardItem>> = _seriesCatalogSearch
        .debounce(320L)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { q ->
            if (q.length < 2) flowOf(emptyList())
            else flow { emit(repo.vodEngine.searchCatalog(MediaType.SERIES, q, settings.value.tmdbApiKey)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- VOD Detail Screen Modal State ---
    private val _activeVodDetail = MutableStateFlow<VodDetailedMeta?>(null)
    val activeVodDetail: StateFlow<VodDetailedMeta?> = _activeVodDetail.asStateFlow()

    private val _isLoadingVodMeta = MutableStateFlow(false)
    val isLoadingVodMeta: StateFlow<Boolean> = _isLoadingVodMeta.asStateFlow()

    private val _selectedVodEpisode = MutableStateFlow<VodEpisodeInfo?>(null)
    val selectedVodEpisode: StateFlow<VodEpisodeInfo?> = _selectedVodEpisode.asStateFlow()

    private val _activeVodStreams = MutableStateFlow<List<VodAddonStream>>(emptyList())
    val activeVodStreams: StateFlow<List<VodAddonStream>> = _activeVodStreams.asStateFlow()

    private val _isLoadingVodStreams = MutableStateFlow(false)
    val isLoadingVodStreams: StateFlow<Boolean> = _isLoadingVodStreams.asStateFlow()

    private var vodMetaJob: Job? = null
    private var vodStreamsJob: Job? = null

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

    // --- M3U Movies Filtering ---
    private val _selectedMovieCategory = MutableStateFlow("")
    val selectedMovieCategory: StateFlow<String> = _selectedMovieCategory.asStateFlow()

    val movieCategories: StateFlow<List<String>> = repo.observeDistinctCategories(MediaType.MOVIE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movies: StateFlow<List<MediaItemEntity>> = _selectedMovieCategory
        .flatMapLatest { cat -> repo.observeMovies(cat) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- M3U Series Filtering & Detail ---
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

    // --- M3U Movie / Stream Detail Modal ---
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
        // Auto-load & auto-refresh VOD Catalogs whenever TMDB key or enabled catalog add-ons change
        viewModelScope.launch {
            combine(
                repo.settingsRepo.settingsFlow.map { it.tmdbApiKey }.distinctUntilChanged(),
                repo.vodAddonsFlow.map { list ->
                    list.filter { it.isEnabled && it.supportsCatalog }
                        .joinToString("|") { "${it.id}:${it.manifestUrl}" }
                }.distinctUntilChanged()
            ) { tmdbKey, _ -> tmdbKey }
                .collect {
                    loadVodCatalogInternal(MediaType.MOVIE, forceRefresh = false)
                    loadVodCatalogInternal(MediaType.SERIES, forceRefresh = false)
                }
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
        if (dest == AppDestination.LIVE_TV && settings.value.cineOnlyMode) {
            _currentDestination.value = AppDestination.HOME
        } else {
            _currentDestination.value = dest
        }
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setPipMode(inPip: Boolean) {
        _isInPipMode.value = inPip
    }

    // --- VOD Catalog Section Filters, Search & Refresh ---
    fun selectMovieSectionFilter(filter: VodSectionFilter) {
        _movieSectionFilter.value = filter
    }

    fun selectSeriesSectionFilter(filter: VodSectionFilter) {
        _seriesSectionFilter.value = filter
    }

    fun setMovieCatalogSearch(q: String) {
        _movieCatalogSearch.value = q
    }

    fun setSeriesCatalogSearch(q: String) {
        _seriesCatalogSearch.value = q
    }

    fun refreshCatalog(mediaType: MediaType, force: Boolean = true) {
        viewModelScope.launch {
            loadVodCatalogInternal(mediaType, forceRefresh = force)
            if (force) {
                emitToast("Cartelera de ${mediaType.label} actualizada")
            }
        }
    }

    private suspend fun loadVodCatalogInternal(mediaType: MediaType, forceRefresh: Boolean) {
        if (mediaType == MediaType.MOVIE) {
            _isLoadingMovieCatalog.value = true
        } else {
            _isLoadingSeriesCatalog.value = true
        }
        val tmdbKey = runCatching { repo.settingsRepo.settingsFlow.first().tmdbApiKey }.getOrDefault("")
        val addons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())
        val rows = runCatching {
            repo.vodEngine.loadCatalogRows(
                mediaType = mediaType,
                tmdbApiKey = tmdbKey,
                enabledAddons = addons,
                forceRefresh = forceRefresh
            )
        }.getOrDefault(emptyList())

        if (mediaType == MediaType.MOVIE) {
            _movieCatalogRows.value = rows
            _isLoadingMovieCatalog.value = false
        } else {
            _seriesCatalogRows.value = rows
            _isLoadingSeriesCatalog.value = false
        }
    }

    // --- VOD Detail Screen Modal, Episode Selection, Add-on Streams & Watchlist ---
    fun openVodCatalogItem(
        card: VodCatalogCardItem,
        preferredSeasonEpisode: Pair<Int, Int>? = null
    ) {
        vodMetaJob?.cancel()
        vodStreamsJob?.cancel()
        _isLoadingVodMeta.value = true
        _activeVodDetail.value = null
        _selectedVodEpisode.value = null
        _activeVodStreams.value = emptyList()
        _isLoadingVodStreams.value = false

        vodMetaJob = viewModelScope.launch {
            val tmdbKey = settings.value.tmdbApiKey
            repo.vodEngine.fetchDetailedMeta(card, tmdbKey)
                .onSuccess { meta ->
                    _activeVodDetail.value = meta
                    _isLoadingVodMeta.value = false

                    if (meta.mediaType == MediaType.SERIES && meta.episodes.isNotEmpty()) {
                        val wpMap = watchProgressMap.value
                        val chosenEp = when {
                            preferredSeasonEpisode != null -> {
                                meta.episodes.firstOrNull {
                                    it.season == preferredSeasonEpisode.first &&
                                        it.episode == preferredSeasonEpisode.second
                                } ?: meta.episodes.first()
                            }
                            else -> {
                                val inProgressEpId = wpMap.values
                                    .filter {
                                        it.imdbId == meta.imdbId &&
                                            !it.isCompleted &&
                                            (it.positionMs > 5_000L || it.isNextUp)
                                    }
                                    .maxByOrNull { it.updatedAt }
                                    ?.streamKey

                                meta.episodes.firstOrNull { it.episodeId == inProgressEpId }
                                    ?: meta.episodes.firstOrNull { wpMap[it.episodeId]?.isCompleted != true }
                                    ?: meta.episodes.first()
                            }
                        }
                        _selectedVodEpisode.value = chosenEp
                        loadVodStreamsForTarget(MediaType.SERIES, chosenEp.episodeId)
                    } else {
                        loadVodStreamsForTarget(MediaType.MOVIE, meta.imdbId)
                    }
                }
                .onFailure { err ->
                    _isLoadingVodMeta.value = false
                    _activeVodDetail.value = null
                    emitToast("No se pudo abrir la ficha: ${err.message}")
                }
        }
    }

    fun selectVodEpisode(ep: VodEpisodeInfo) {
        _selectedVodEpisode.value = ep
        loadVodStreamsForTarget(MediaType.SERIES, ep.episodeId)
    }

    fun refreshActiveVodStreams() {
        val meta = _activeVodDetail.value ?: return
        val targetId = if (meta.mediaType == MediaType.SERIES) {
            _selectedVodEpisode.value?.episodeId ?: return
        } else {
            meta.imdbId
        }
        loadVodStreamsForTarget(meta.mediaType, targetId)
    }

    private fun loadVodStreamsForTarget(mediaType: MediaType, targetId: String) {
        vodStreamsJob?.cancel()
        _activeVodStreams.value = emptyList()
        if (!targetId.startsWith("tt")) {
            _isLoadingVodStreams.value = false
            return
        }
        vodStreamsJob = viewModelScope.launch {
            val enabledAddons = repo.dao.getEnabledVodAddons()
            if (enabledAddons.none { it.supportsStream }) {
                _isLoadingVodStreams.value = false
                return@launch
            }
            _isLoadingVodStreams.value = true
            val streams = runCatching {
                repo.vodEngine.fetchStreamsForTarget(enabledAddons, mediaType, targetId)
            }.getOrDefault(emptyList())
            _activeVodStreams.value = streams
            _isLoadingVodStreams.value = false
        }
    }

    fun closeVodDetail() {
        vodMetaJob?.cancel()
        vodStreamsJob?.cancel()
        _isLoadingVodMeta.value = false
        _isLoadingVodStreams.value = false
        _activeVodDetail.value = null
        _selectedVodEpisode.value = null
        _activeVodStreams.value = emptyList()
    }

    fun navigateToVodAddonSettings() {
        closeVodDetail()
        _currentDestination.value = AppDestination.SETTINGS
        _focusAddonsInSettingsTick.value += 1
    }

    fun toggleActiveVodWatchlist() {
        val meta = _activeVodDetail.value ?: return
        viewModelScope.launch {
            val added = repo.toggleVodWatchlist(
                VodWatchlistEntity(
                    imdbId = meta.imdbId,
                    mediaType = meta.mediaType,
                    title = meta.title,
                    posterUrl = meta.posterUrl,
                    backdropUrl = meta.backdropUrl,
                    year = meta.year,
                    rating = meta.rating,
                    genre = meta.genres,
                    synopsis = meta.synopsis
                )
            )
            emitToast(if (added) "Guardado en Mi Lista" else "Quitado de Mi Lista")
        }
    }

    fun toggleVodEpisodeWatched(ep: VodEpisodeInfo, watched: Boolean) {
        val meta = _activeVodDetail.value ?: return
        viewModelScope.launch {
            val existing = repo.dao.getWatchProgress(ep.episodeId)
            repo.saveWatchProgress(
                WatchProgressEntity(
                    streamKey = ep.episodeId,
                    title = "${meta.title} • S${ep.season}E${ep.episode}",
                    subtitle = ep.title.ifBlank { "Temporada ${ep.season} • Episodio ${ep.episode}" },
                    seriesName = meta.title,
                    seasonNumber = ep.season,
                    episodeNumber = ep.episode,
                    mediaType = MediaType.SERIES,
                    streamUrl = existing?.streamUrl.orEmpty(),
                    logoUrl = meta.posterUrl,
                    backdropUrl = ep.thumbnailUrl.ifBlank { meta.backdropUrl },
                    imdbId = meta.imdbId,
                    addonName = existing?.addonName.orEmpty(),
                    headersJson = existing?.headersJson.orEmpty(),
                    positionMs = if (watched) 1_000L else 0L,
                    durationMs = if (watched) 1_000L else 0L,
                    isCompleted = watched,
                    isNextUp = false
                )
            )
        }
    }

    fun playVodStream(stream: VodAddonStream, forceFromStart: Boolean = false) {
        val meta = _activeVodDetail.value ?: return
        val ep = _selectedVodEpisode.value
        if (stream.directUrl.isBlank()) {
            emitToast("Esta fuente requiere una app externa compatible")
            return
        }

        viewModelScope.launch {
            val streamKey = if (meta.mediaType == MediaType.SERIES && ep != null) {
                ep.episodeId
            } else {
                meta.imdbId
            }
            val savedEntry = watchProgressMap.value[streamKey]
            val startPos = if (forceFromStart || savedEntry == null || savedEntry.isCompleted) {
                0L
            } else {
                savedEntry.positionMs
            }

            val nextEp = if (meta.mediaType == MediaType.SERIES && ep != null) {
                findNextVodEpisode(meta.episodes, ep)
            } else null

            val enabledAddons = repo.dao.getEnabledVodAddons()
            val extSubs = withTimeoutOrNull(4_200L) {
                repo.vodEngine.fetchSubtitlesForTarget(
                    enabledAddons = enabledAddons,
                    mediaType = meta.mediaType,
                    targetId = streamKey,
                    videoHash = stream.videoHash
                )
            }.orEmpty()

            val uaFromHeaders = stream.requestHeaders.entries
                .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                ?.value
                ?.takeIf { it.isNotBlank() }
                ?: UserAgentPreset.DEFAULT.agentString

            val req = PlaybackRequest(
                streamKey = streamKey,
                imdbId = meta.imdbId,
                title = if (ep != null) "${meta.title} • S${ep.season}E${ep.episode}" else meta.title,
                subtitle = if (ep != null) {
                    ep.title.ifBlank { "Temporada ${ep.season} • Episodio ${ep.episode}" }
                } else {
                    listOfNotNull(
                        meta.year.takeIf { it.isNotBlank() },
                        meta.genres.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                },
                streamUrl = stream.directUrl,
                logoUrl = meta.posterUrl,
                backdropUrl = ep?.thumbnailUrl?.ifBlank { meta.backdropUrl } ?: meta.backdropUrl,
                mediaType = meta.mediaType,
                addonName = stream.addonName,
                userAgent = uaFromHeaders,
                extraHeaders = stream.requestHeaders,
                externalSubtitles = extSubs,
                seriesName = if (meta.mediaType == MediaType.SERIES) meta.title else "",
                seasonNumber = ep?.season ?: 0,
                episodeNumber = ep?.episode ?: 0,
                nextVodEpisode = nextEp,
                vodSeriesMeta = if (meta.mediaType == MediaType.SERIES) meta else null,
                startPositionMs = startPos
            )
            closeVodDetail()
            _activePlayback.value = req
        }
    }

    fun resumeCurrentVodDetail(forceFromStart: Boolean) {
        val meta = _activeVodDetail.value ?: return
        val ep = _selectedVodEpisode.value
        val targetKey = if (meta.mediaType == MediaType.SERIES && ep != null) ep.episodeId else meta.imdbId
        val saved = watchProgressMap.value[targetKey]

        val preferredAddon = saved?.addonName.orEmpty()
        val directStreams = _activeVodStreams.value.filter { !it.requiresExternalApp && it.directUrl.isNotBlank() }
        val chosenStream = directStreams.firstOrNull { it.addonName == preferredAddon }
            ?: directStreams.firstOrNull()

        if (chosenStream != null) {
            playVodStream(chosenStream, forceFromStart = forceFromStart)
            return
        }

        if (saved != null && saved.streamUrl.isNotBlank()) {
            viewModelScope.launch {
                val nextEp = if (meta.mediaType == MediaType.SERIES && ep != null) {
                    findNextVodEpisode(meta.episodes, ep)
                } else null
                val enabledAddons = repo.dao.getEnabledVodAddons()
                val extSubs = withTimeoutOrNull(3_800L) {
                    repo.vodEngine.fetchSubtitlesForTarget(enabledAddons, meta.mediaType, targetKey)
                }.orEmpty()
                val headers = VodCatalogAddonEngine.jsonStringToHeaders(saved.headersJson)
                val req = PlaybackRequest(
                    streamKey = targetKey,
                    imdbId = meta.imdbId,
                    title = saved.title.ifBlank { meta.title },
                    subtitle = saved.subtitle,
                    streamUrl = saved.streamUrl,
                    logoUrl = meta.posterUrl,
                    backdropUrl = ep?.thumbnailUrl?.ifBlank { meta.backdropUrl } ?: meta.backdropUrl,
                    mediaType = meta.mediaType,
                    addonName = saved.addonName,
                    userAgent = saved.userAgent,
                    extraHeaders = headers,
                    externalSubtitles = extSubs,
                    seriesName = if (meta.mediaType == MediaType.SERIES) meta.title else "",
                    seasonNumber = ep?.season ?: 0,
                    episodeNumber = ep?.episode ?: 0,
                    nextVodEpisode = nextEp,
                    vodSeriesMeta = if (meta.mediaType == MediaType.SERIES) meta else null,
                    startPositionMs = if (forceFromStart) 0L else saved.positionMs
                )
                closeVodDetail()
                _activePlayback.value = req
            }
            return
        }

        if (_isLoadingVodStreams.value) {
            emitToast("Consultando fuentes disponibles, intenta en un segundo...")
        } else {
            emitToast("Selecciona una fuente abajo o instala un Add-on VOD en Ajustes")
        }
    }

    fun playNextVodEpisodeFromPlayer(meta: VodDetailedMeta, nextEp: VodEpisodeInfo) {
        val preferredAddon = _activePlayback.value?.addonName.orEmpty()
        emitToast("Cargando S${nextEp.season}E${nextEp.episode}...")
        viewModelScope.launch {
            val enabledAddons = repo.dao.getEnabledVodAddons()
            val streams = runCatching {
                repo.vodEngine.fetchStreamsForTarget(enabledAddons, MediaType.SERIES, nextEp.episodeId)
            }.getOrDefault(emptyList())

            val directStreams = streams.filter { !it.requiresExternalApp && it.directUrl.isNotBlank() }
            val chosen = directStreams.firstOrNull { it.addonName == preferredAddon }
                ?: directStreams.firstOrNull()

            if (chosen != null) {
                val extSubs = withTimeoutOrNull(3_800L) {
                    repo.vodEngine.fetchSubtitlesForTarget(
                        enabledAddons = enabledAddons,
                        mediaType = MediaType.SERIES,
                        targetId = nextEp.episodeId,
                        videoHash = chosen.videoHash
                    )
                }.orEmpty()
                val followingEp = findNextVodEpisode(meta.episodes, nextEp)
                val uaFromHeaders = chosen.requestHeaders.entries
                    .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                    ?.value
                    ?.takeIf { it.isNotBlank() }
                    ?: UserAgentPreset.DEFAULT.agentString

                _activePlayback.value = PlaybackRequest(
                    streamKey = nextEp.episodeId,
                    imdbId = meta.imdbId,
                    title = "${meta.title} • S${nextEp.season}E${nextEp.episode}",
                    subtitle = nextEp.title.ifBlank { "Temporada ${nextEp.season} • Episodio ${nextEp.episode}" },
                    streamUrl = chosen.directUrl,
                    logoUrl = meta.posterUrl,
                    backdropUrl = nextEp.thumbnailUrl.ifBlank { meta.backdropUrl },
                    mediaType = MediaType.SERIES,
                    addonName = chosen.addonName,
                    userAgent = uaFromHeaders,
                    extraHeaders = chosen.requestHeaders,
                    externalSubtitles = extSubs,
                    seriesName = meta.title,
                    seasonNumber = nextEp.season,
                    episodeNumber = nextEp.episode,
                    nextVodEpisode = followingEp,
                    vodSeriesMeta = meta,
                    startPositionMs = 0L
                )
            } else {
                _activePlayback.value = null
                _activeVodDetail.value = meta
                _selectedVodEpisode.value = nextEp
                _activeVodStreams.value = streams
                emitToast("Elige una fuente para S${nextEp.season}E${nextEp.episode}")
            }
        }
    }

    private fun findNextVodEpisode(allEpisodes: List<VodEpisodeInfo>, current: VodEpisodeInfo): VodEpisodeInfo? {
        val idx = allEpisodes.indexOfFirst {
            it.episodeId == current.episodeId || (it.season == current.season && it.episode == current.episode)
        }
        return if (idx >= 0 && idx + 1 < allEpisodes.size) allEpisodes[idx + 1] else null
    }

    // --- VOD Add-ons Management & TMDB Key ---
    fun installVodAddon(rawManifestUrl: String) {
        viewModelScope.launch {
            _isInstallingAddon.value = true
            repo.installVodAddon(rawManifestUrl)
                .onSuccess { addon ->
                    emitToast("Extensión VOD instalada: ${addon.name}")
                    if (addon.supportsCatalog) {
                        loadVodCatalogInternal(MediaType.MOVIE, forceRefresh = true)
                        loadVodCatalogInternal(MediaType.SERIES, forceRefresh = true)
                    }
                }
                .onFailure { err ->
                    emitToast("Error en manifest.json: ${err.message}")
                }
            _isInstallingAddon.value = false
        }
    }

    fun toggleVodAddon(addonRowId: Long, enabled: Boolean) {
        viewModelScope.launch {
            repo.setVodAddonEnabled(addonRowId, enabled)
            emitToast(if (enabled) "Add-on activado" else "Add-on desactivado")
        }
    }

    fun deleteVodAddon(addonRowId: Long) {
        viewModelScope.launch {
            repo.removeVodAddon(addonRowId)
            emitToast("Add-on eliminado")
        }
    }

    fun saveTmdbApiKey(apiKey: String) {
        viewModelScope.launch {
            repo.settingsRepo.setTmdbApiKey(apiKey)
            emitToast(
                if (apiKey.trim().isBlank()) "Catálogo configurado con Cinemeta"
                else "TMDB API Key guardada (Español Latino es-MX activo)"
            )
            loadVodCatalogInternal(MediaType.MOVIE, forceRefresh = true)
            loadVodCatalogInternal(MediaType.SERIES, forceRefresh = true)
        }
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

    // --- Playback Orchestration (M3U + Resume + Next-Up) ---
    fun playMediaItem(
        item: MediaItemEntity,
        multiviewPartner: MediaItemEntity? = null,
        forceFromStart: Boolean = false
    ) {
        val sourceLocked = sources.value.firstOrNull { it.id == item.sourceId }?.isParentalLocked == true
        val catLocked = isCategoryLocked(item.mediaType, item.category)
        if ((sourceLocked || catLocked) && settings.value.hasParentalPin && !_isParentalSessionUnlocked.value) {
            requireParentalUnlock { playMediaItemInternal(item, multiviewPartner, forceFromStart) }
        } else {
            playMediaItemInternal(item, multiviewPartner, forceFromStart)
        }
    }

    private fun playMediaItemInternal(
        item: MediaItemEntity,
        multiviewPartner: MediaItemEntity?,
        forceFromStart: Boolean
    ) {
        if (item.streamUrl.isBlank()) {
            emitToast("Este elemento no contiene un enlace directo reproducible.")
            return
        }

        viewModelScope.launch {
            val savedEntry = watchProgressMap.value[item.streamKey]
            val savedPos = if (forceFromStart || savedEntry == null || savedEntry.isCompleted) {
                0L
            } else {
                savedEntry.positionMs
            }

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
                val baseEpisodes = activeSeriesEpisodes.value.ifEmpty {
                    if (item.seriesName.isNotBlank()) {
                        runCatching { repo.observeEpisodesForSeries(item.seriesName).first() }.getOrDefault(emptyList())
                    } else emptyList()
                }
                baseEpisodes.filter { it.streamUrl.isNotBlank() }.map { ep ->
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
                backdropUrl = item.backdropUrl,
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
        viewModelScope.launch {
            val restoredHeaders = VodCatalogAddonEngine.jsonStringToHeaders(wp.headersJson)

            // Case 1: Next-up VOD episode without a cached direct URL yet -> auto-resolve from enabled add-ons
            if (wp.streamUrl.isBlank() && wp.imdbId.startsWith("tt")) {
                emitToast("Abriendo ${wp.seriesName.ifBlank { wp.title }}...")
                val card = VodCatalogCardItem(
                    id = wp.imdbId,
                    imdbId = wp.imdbId,
                    mediaType = wp.mediaType,
                    title = wp.seriesName.ifBlank { wp.title },
                    posterUrl = wp.logoUrl,
                    backdropUrl = wp.backdropUrl
                )
                val meta = repo.vodEngine.fetchDetailedMeta(card, settings.value.tmdbApiKey).getOrNull()
                val addons = repo.dao.getEnabledVodAddons()
                val streams = repo.vodEngine.fetchStreamsForTarget(addons, wp.mediaType, wp.streamKey)
                val direct = streams.filter { !it.requiresExternalApp && it.directUrl.isNotBlank() }
                val chosen = direct.firstOrNull { it.addonName == wp.addonName } ?: direct.firstOrNull()

                if (chosen != null) {
                    val curEp = meta?.episodes?.firstOrNull {
                        it.episodeId == wp.streamKey || (it.season == wp.seasonNumber && it.episode == wp.episodeNumber)
                    }
                    val nextEp = if (meta != null && curEp != null) findNextVodEpisode(meta.episodes, curEp) else null
                    val extSubs = withTimeoutOrNull(3_800L) {
                        repo.vodEngine.fetchSubtitlesForTarget(addons, wp.mediaType, wp.streamKey, chosen.videoHash)
                    }.orEmpty()
                    val ua = chosen.requestHeaders.entries
                        .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                        ?.value
                        ?.takeIf { it.isNotBlank() }
                        ?: UserAgentPreset.DEFAULT.agentString

                    _activePlayback.value = PlaybackRequest(
                        streamKey = wp.streamKey,
                        imdbId = wp.imdbId,
                        title = wp.title,
                        subtitle = wp.subtitle,
                        streamUrl = chosen.directUrl,
                        logoUrl = wp.logoUrl,
                        backdropUrl = wp.backdropUrl,
                        mediaType = wp.mediaType,
                        addonName = chosen.addonName,
                        userAgent = ua,
                        extraHeaders = chosen.requestHeaders,
                        externalSubtitles = extSubs,
                        seriesName = wp.seriesName,
                        seasonNumber = wp.seasonNumber,
                        episodeNumber = wp.episodeNumber,
                        nextVodEpisode = nextEp,
                        vodSeriesMeta = meta,
                        startPositionMs = wp.positionMs
                    )
                } else {
                    openVodCatalogItem(
                        card = card,
                        preferredSeasonEpisode = if (wp.seasonNumber > 0) wp.seasonNumber to wp.episodeNumber else null
                    )
                }
                return@launch
            }

            // Case 2: VOD Movie/Episode with saved direct URL -> restore headers, external subtitles & next episode
            if (wp.imdbId.startsWith("tt") && wp.streamUrl.isNotBlank()) {
                val addons = repo.dao.getEnabledVodAddons()
                val extSubs = withTimeoutOrNull(3_500L) {
                    repo.vodEngine.fetchSubtitlesForTarget(addons, wp.mediaType, wp.streamKey)
                }.orEmpty()

                var seriesMeta: VodDetailedMeta? = null
                var nextEp: VodEpisodeInfo? = null
                if (wp.mediaType == MediaType.SERIES) {
                    seriesMeta = withTimeoutOrNull(4_000L) {
                        repo.vodEngine.fetchDetailedMeta(
                            VodCatalogCardItem(
                                id = wp.imdbId,
                                imdbId = wp.imdbId,
                                mediaType = MediaType.SERIES,
                                title = wp.seriesName.ifBlank { wp.title },
                                posterUrl = wp.logoUrl,
                                backdropUrl = wp.backdropUrl
                            ),
                            settings.value.tmdbApiKey
                        ).getOrNull()
                    }
                    if (seriesMeta != null) {
                        val cur = seriesMeta.episodes.firstOrNull {
                            it.episodeId == wp.streamKey ||
                                (it.season == wp.seasonNumber && it.episode == wp.episodeNumber)
                        }
                        if (cur != null) {
                            nextEp = findNextVodEpisode(seriesMeta.episodes, cur)
                        }
                    }
                }

                _activePlayback.value = PlaybackRequest(
                    streamKey = wp.streamKey,
                    imdbId = wp.imdbId,
                    title = wp.title,
                    subtitle = wp.subtitle,
                    streamUrl = wp.streamUrl,
                    logoUrl = wp.logoUrl,
                    backdropUrl = wp.backdropUrl,
                    mediaType = wp.mediaType,
                    addonName = wp.addonName,
                    userAgent = wp.userAgent,
                    extraHeaders = restoredHeaders,
                    externalSubtitles = extSubs,
                    seriesName = wp.seriesName,
                    seasonNumber = wp.seasonNumber,
                    episodeNumber = wp.episodeNumber,
                    nextVodEpisode = nextEp,
                    vodSeriesMeta = seriesMeta,
                    startPositionMs = wp.positionMs
                )
                return@launch
            }

            // Case 3: M3U VOD Movie or Episode
            val epQueue = if (wp.mediaType == MediaType.SERIES && wp.seriesName.isNotBlank()) {
                runCatching { repo.observeEpisodesForSeries(wp.seriesName).first() }
                    .getOrDefault(emptyList())
                    .filter { it.streamUrl.isNotBlank() }
                    .map { ep ->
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

            _activePlayback.value = PlaybackRequest(
                streamKey = wp.streamKey,
                title = wp.title,
                subtitle = wp.subtitle,
                streamUrl = wp.streamUrl,
                logoUrl = wp.logoUrl,
                backdropUrl = wp.backdropUrl,
                mediaType = wp.mediaType,
                userAgent = wp.userAgent,
                extraHeaders = restoredHeaders,
                seriesName = wp.seriesName,
                seasonNumber = wp.seasonNumber,
                episodeNumber = wp.episodeNumber,
                episodeQueue = epQueue,
                startPositionMs = wp.positionMs
            )
        }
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

    fun recordPlaybackProgress(
        req: PlaybackRequest,
        positionMs: Long,
        durationMs: Long,
        completed: Boolean = false
    ) {
        if (req.mediaType == MediaType.LIVE) return
        val isDone = shouldMarkAsCompleted(positionMs, durationMs, completed)
        val headersJson = VodCatalogAddonEngine.headersToJsonString(req.extraHeaders)

        viewModelScope.launch {
            if (req.mediaType == MediaType.SERIES) {
                if (req.imdbId.isNotBlank()) {
                    repo.dao.clearOtherActiveEpisodesForImdb(req.imdbId, req.streamKey)
                } else if (req.seriesName.isNotBlank()) {
                    repo.dao.clearOtherActiveEpisodesForSeriesName(req.seriesName, req.streamKey)
                }
            }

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
                    backdropUrl = req.backdropUrl,
                    imdbId = req.imdbId,
                    addonName = req.addonName,
                    headersJson = headersJson,
                    userAgent = req.userAgent,
                    positionMs = positionMs,
                    durationMs = durationMs.coerceAtLeast(0L),
                    isCompleted = isDone,
                    isNextUp = false
                )
            )

            // At >= 90% of a series episode, auto-enqueue the next episode into "Seguir viendo"
            if (isDone && req.mediaType == MediaType.SERIES) {
                val nextVod = req.nextVodEpisode
                if (nextVod != null && req.imdbId.isNotBlank()) {
                    val existingNext = repo.dao.getWatchProgress(nextVod.episodeId)
                    if (existingNext?.isCompleted != true) {
                        val sTitle = req.seriesName.ifBlank { req.vodSeriesMeta?.title.orEmpty() }
                        repo.saveWatchProgress(
                            WatchProgressEntity(
                                streamKey = nextVod.episodeId,
                                title = "$sTitle • S${nextVod.season}E${nextVod.episode}",
                                subtitle = nextVod.title.ifBlank {
                                    "Temporada ${nextVod.season} • Episodio ${nextVod.episode}"
                                },
                                seriesName = sTitle,
                                seasonNumber = nextVod.season,
                                episodeNumber = nextVod.episode,
                                mediaType = MediaType.SERIES,
                                streamUrl = existingNext?.streamUrl.orEmpty(),
                                logoUrl = req.logoUrl,
                                backdropUrl = nextVod.thumbnailUrl.ifBlank { req.backdropUrl },
                                imdbId = req.imdbId,
                                addonName = req.addonName,
                                headersJson = existingNext?.headersJson.orEmpty(),
                                userAgent = req.userAgent,
                                positionMs = existingNext?.positionMs ?: 0L,
                                durationMs = existingNext?.durationMs ?: 0L,
                                isCompleted = false,
                                isNextUp = (existingNext?.positionMs ?: 0L) <= 5_000L
                            )
                        )
                    }
                } else if (req.episodeQueue.isNotEmpty()) {
                    val idx = req.episodeQueue.indexOfFirst { it.streamKey == req.streamKey }
                    if (idx >= 0 && idx + 1 < req.episodeQueue.size) {
                        val nextM3u = req.episodeQueue[idx + 1]
                        val existingNext = repo.dao.getWatchProgress(nextM3u.streamKey)
                        if (existingNext?.isCompleted != true) {
                            repo.saveWatchProgress(
                                WatchProgressEntity(
                                    streamKey = nextM3u.streamKey,
                                    title = nextM3u.title,
                                    subtitle = nextM3u.subtitle,
                                    seriesName = nextM3u.seriesName,
                                    seasonNumber = nextM3u.seasonNumber,
                                    episodeNumber = nextM3u.episodeNumber,
                                    mediaType = MediaType.SERIES,
                                    streamUrl = nextM3u.streamUrl,
                                    logoUrl = nextM3u.logoUrl.ifBlank { req.logoUrl },
                                    userAgent = nextM3u.userAgent,
                                    positionMs = existingNext?.positionMs ?: 0L,
                                    durationMs = existingNext?.durationMs ?: 0L,
                                    isCompleted = false,
                                    isNextUp = (existingNext?.positionMs ?: 0L) <= 5_000L
                                )
                            )
                        }
                    }
                }
            }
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
                    isCompleted = watched,
                    isNextUp = false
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
            _selectedDetailItem.value = _selectedDetailItem.value?.let { cur ->
                if (cur.streamKey == item.streamKey) cur.copy(isFavorite = next) else cur
            }
            emitToast(if (next) "Añadido a Mi Lista / Favoritos" else "Quitado de Mi Lista / Favoritos")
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

    // --- QR Magic Server (Phone -> TV: M3U, VOD Add-on & Wallpaper) ---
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
                onAddVodAddonUrl = { manifestUrl ->
                    repo.installVodAddon(manifestUrl).map { addon ->
                        appendQrLog("Add-on VOD instalado: ${addon.name}")
                        if (addon.supportsCatalog) {
                            viewModelScope.launch {
                                loadVodCatalogInternal(MediaType.MOVIE, forceRefresh = true)
                                loadVodCatalogInternal(MediaType.SERIES, forceRefresh = true)
                            }
                        }
                        addon.name
                    }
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

    // --- Settings, Device Mode, Solo Cine, Buffer, Subtitle Style, Wallpaper, Backup ---
    fun selectDeviceUiMode(mode: DeviceUiMode, showToastFeedback: Boolean = false) {
        viewModelScope.launch {
            repo.settingsRepo.setDeviceUiMode(mode)
            if (showToastFeedback) {
                emitToast("Modo activado: ${mode.label}")
            }
        }
    }

    fun setCineOnlyMode(enabled: Boolean) {
        viewModelScope.launch {
            repo.settingsRepo.setCineOnlyMode(enabled)
            if (enabled && _currentDestination.value == AppDestination.LIVE_TV) {
                _currentDestination.value = AppDestination.HOME
            }
            emitToast(if (enabled) "Modo Solo Cine y Series activado" else "TV en Vivo visible nuevamente")
        }
    }

    fun setBufferProfile(profile: BufferProfile) {
        viewModelScope.launch {
            repo.settingsRepo.setBufferProfile(profile)
            emitToast("Búfer: ${profile.label}")
        }
    }

    fun updateSubtitleStyle(
        size: SubtitleSizeOption? = null,
        color: SubtitleColorOption? = null,
        bg: SubtitleBgOption? = null
    ) {
        viewModelScope.launch {
            repo.settingsRepo.setSubtitleStyle(size = size, color = color, bg = bg)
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
                    _seriesSectionFilter.value = VodSectionFilter.MY_M3U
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

    companion object {
        fun shouldMarkAsCompleted(positionMs: Long, durationMs: Long, explicitCompleted: Boolean = false): Boolean {
            return explicitCompleted || (durationMs > 30_000L && positionMs >= (durationMs * 90L) / 100L)
        }
    }
}
