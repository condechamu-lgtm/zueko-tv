package com.zuekotv.app.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zuekotv.app.ZuekoApplication
import com.zuekotv.app.data.ai.GroqAiService
import android.view.KeyEvent
import com.zuekotv.app.data.live.ColombiaChannel
import com.zuekotv.app.data.live.ColombiaFolder
import com.zuekotv.app.data.live.ColombiaSnapshot
import com.zuekotv.app.data.live.ColombiaTvEngine
import com.zuekotv.app.data.live.ColombiaTvRepository
import com.zuekotv.app.data.live.LiveGuideTab
import com.zuekotv.app.data.local.CategoryPrefEntity
import com.zuekotv.app.data.local.UserProfileStateEntity
import com.zuekotv.app.util.KidsModeFilter
import com.zuekotv.app.util.PlaybackMemoryPolicy
import com.zuekotv.app.util.ResolvedPlaybackMemory
import com.zuekotv.app.data.local.EpgProgramEntity
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.PlaylistSourceContentCounts
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.SeriesGroupSummary
import com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine
import com.zuekotv.app.data.local.TasteHistoryEventEntity
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.local.VodWatchlistEntity
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.local.WeeklyPlanItemEntity
import com.zuekotv.app.data.model.AddonCatalogSpec
import com.zuekotv.app.data.model.AddonDiagnosticResult
import com.zuekotv.app.data.model.AddonQuickPingState
import com.zuekotv.app.data.model.AiSemanticTitleSuggestion
import com.zuekotv.app.data.model.AiWhatIsItAboutInfo
import com.zuekotv.app.data.model.AtmosphereWallpaperItem
import com.zuekotv.app.data.model.BufferProfile
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.ChannelViewMode
import com.zuekotv.app.data.model.CineProSubTab
import com.zuekotv.app.data.model.DeviceUiMode
import com.zuekotv.app.data.model.ExploreSubTab
import com.zuekotv.app.data.model.ExternalSubtitleTrack
import com.zuekotv.app.data.model.GroqMoodChip
import com.zuekotv.app.data.model.HeroShowcaseItem
import com.zuekotv.app.data.model.HomeCatalogRowState
import com.zuekotv.app.data.model.HomeCatalogSlot
import com.zuekotv.app.data.model.LowStorageTorrentPrompt
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.OrbitalRouletteMode
import com.zuekotv.app.data.model.PlaybackRequest
import com.zuekotv.app.data.model.PreferredAudioLang
import com.zuekotv.app.data.model.PreferredSubtitleLang
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.model.RandomWallpaperInterval
import com.zuekotv.app.data.model.RemakeSpotlightItem
import com.zuekotv.app.data.model.RouletteFilterMode
import com.zuekotv.app.data.model.RoulettePick
import com.zuekotv.app.data.model.SettingsHubSubTab
import com.zuekotv.app.data.model.SmartFolderKind
import com.zuekotv.app.data.model.SmartFolderSummary
import com.zuekotv.app.data.model.SubtitleBgOption
import com.zuekotv.app.data.model.SubtitleColorOption
import com.zuekotv.app.data.model.SubtitleSizeOption
import com.zuekotv.app.data.model.TorrentSessionState
import com.zuekotv.app.data.model.UpcomingReleaseItem
import com.zuekotv.app.data.model.UpdateReleaseInfo
import com.zuekotv.app.data.model.UserAgentPreset
import com.zuekotv.app.data.model.UserTasteSnapshot
import com.zuekotv.app.data.model.VodAddonStream
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow
import com.zuekotv.app.data.model.VodDetailedMeta
import com.zuekotv.app.data.model.VodEpisodeInfo
import com.zuekotv.app.data.model.VodSectionFilter
import com.zuekotv.app.data.model.WeatherInfo
import com.zuekotv.app.data.model.WeeklyPriorityTier
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.data.qrserver.QrMagicServer
import com.zuekotv.app.data.stremio.CineCatalogCurator
import com.zuekotv.app.data.stremio.VodCatalogAddonEngine
import com.zuekotv.app.data.torrent.TorrentStreamEngine
import com.zuekotv.app.data.weather.WeatherService
import com.zuekotv.app.util.BackgroundAtmosphereEngine
import com.zuekotv.app.util.BestUrlSelectorEngine
import com.zuekotv.app.util.QrCodeGenerator
import com.zuekotv.app.util.SmartFolderClassifier
import com.zuekotv.app.util.SystemStorageAndMonitorHelper
import com.zuekotv.app.util.VoiceDictationController
import com.zuekotv.app.util.WallpaperCacheManager
import com.zuekotv.app.util.ZuekoTasteEngine
import com.zuekotv.app.worker.PlaylistSyncWorker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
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
import coil.imageLoader
import com.zuekotv.app.data.model.DoctorActionFix
import com.zuekotv.app.data.model.DoctorActionKind
import com.zuekotv.app.data.model.DoctorZuekoReport
import com.zuekotv.app.data.model.M3uExclusiveSubFilter
import com.zuekotv.app.data.model.TodayForYouMood
import com.zuekotv.app.data.model.TodayForYouPick
import com.zuekotv.app.util.DoctorZuekoEngine
import com.zuekotv.app.util.M3uDeadChannelCleaner
import com.zuekotv.app.util.StremioM3uSeparationGuard
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AppDestination(val label: String) {
    HOME("Inicio"),
    LIVE_TV("Listas M3U"),
    MOVIES("Películas PRO"),
    CINE_PRO("Cine PRO"),
    PROFILE_AI("Mi Perfil IA"),
    SETTINGS("Fuentes & Ajustes"),
    EXPLORE("Explorar"),
    SERIES("Series"),
    SOURCES("Listas M3U");

    companion object {
        val PRIMARY_DOCK_TABS = listOf(HOME, LIVE_TV, MOVIES, CINE_PRO, PROFILE_AI, SETTINGS)
    }
}

enum class VoiceTargetScreen {
    HOME,
    MOVIES,
    SERIES,
    ZUEKO_AI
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
    private val voiceRecorder = VoiceDictationController(application)

    // --- Navigation, Scroll, M3U Folder & D-Pad Focus Memory (Android TV Back Persistence) ---
    val focusMemoryStore = com.zuekotv.app.ui.navigation.NavigationFocusMemoryStore()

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

    // --- Settings, Sources, Add-ons, Diagnostics, Torrent & Watchlist ---
    val settings: StateFlow<AppSettingsState> = repo.settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsState())

    val sources: StateFlow<List<PlaylistSourceEntity>> = repo.sourcesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistCountsMap: StateFlow<Map<Long, PlaylistSourceContentCounts>> = repo.playlistContentCountsFlow
        .map { list -> list.associateBy { it.playlistId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _selectedM3uPlaylistScopeId = MutableStateFlow(M3uPlaylistIsolationEngine.ALL_ACTIVE_PLAYLISTS_SCOPE)
    val selectedM3uPlaylistScopeId: StateFlow<Long> = _selectedM3uPlaylistScopeId.asStateFlow()

    val effectiveM3uPlaylistScopeId: StateFlow<Long> = combine(
        sources,
        _selectedM3uPlaylistScopeId
    ) { srcs, req ->
        M3uPlaylistIsolationEngine.resolveEffectivePlaylistScope(srcs, req)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        M3uPlaylistIsolationEngine.ALL_ACTIVE_PLAYLISTS_SCOPE
    )

    private val visibleM3uPlaylistIdsFlow = combine(
        sources,
        _selectedM3uPlaylistScopeId
    ) { srcs, req ->
        M3uPlaylistIsolationEngine.resolveVisiblePlaylistIds(srcs, req)
    }.distinctUntilChanged()

    val vodAddons: StateFlow<List<VodAddonEntity>> = repo.vodAddonsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val enabledCatalogAddons: StateFlow<List<VodAddonEntity>> = vodAddons
        .map { list ->
            list.filter { it.isEnabled && it.supportsCatalog }
                .sortedWith(compareBy<VodAddonEntity> { it.sortOrder }.thenBy { it.installedAt })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _homeAddonRows = MutableStateFlow<List<VodCatalogRow>>(emptyList())
    val homeAddonRows: StateFlow<List<VodCatalogRow>> = _homeAddonRows.asStateFlow()

    // --- v1.2.4 Inicio: ALL catalogs of ALL active add-ons, lazily loaded per viewport ---
    private val _homeCatalogSlots = MutableStateFlow<List<HomeCatalogSlot>>(emptyList())
    val homeCatalogSlots: StateFlow<List<HomeCatalogSlot>> = _homeCatalogSlots.asStateFlow()

    private val _homeCatalogRowStates = MutableStateFlow<Map<String, HomeCatalogRowState>>(emptyMap())
    val homeCatalogRowStates: StateFlow<Map<String, HomeCatalogRowState>> = _homeCatalogRowStates.asStateFlow()

    private var homeSlotAddonsById: Map<Long, VodAddonEntity> = emptyMap()
    private val homeRowJobs = HashMap<String, Job>()
    private val homeComposedRowKeys = LinkedHashSet<String>()

    private val _addonDiagnostics = MutableStateFlow<Map<Long, AddonDiagnosticResult>>(emptyMap())
    val addonDiagnostics: StateFlow<Map<Long, AddonDiagnosticResult>> = _addonDiagnostics.asStateFlow()

    private val _testingAddonId = MutableStateFlow<Long?>(null)
    val testingAddonId: StateFlow<Long?> = _testingAddonId.asStateFlow()

    val torrentSessionState: StateFlow<TorrentSessionState> = repo.torrentEngine.sessionState

    private val _torrentCacheBytes = MutableStateFlow(0L)
    val torrentCacheBytes: StateFlow<Long> = _torrentCacheBytes.asStateFlow()

    private val _lowStorageTorrentPrompt = MutableStateFlow<LowStorageTorrentPrompt?>(null)
    val lowStorageTorrentPrompt: StateFlow<LowStorageTorrentPrompt?> = _lowStorageTorrentPrompt.asStateFlow()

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

    // --- Dedicated Add-on Hub Modal State ---
    private val _activeHubAddon = MutableStateFlow<VodAddonEntity?>(null)
    val activeHubAddon: StateFlow<VodAddonEntity?> = _activeHubAddon.asStateFlow()

    private val _hubCatalogSpecs = MutableStateFlow<List<AddonCatalogSpec>>(emptyList())
    val hubCatalogSpecs: StateFlow<List<AddonCatalogSpec>> = _hubCatalogSpecs.asStateFlow()

    private val _selectedHubSpec = MutableStateFlow<AddonCatalogSpec?>(null)
    val selectedHubSpec: StateFlow<AddonCatalogSpec?> = _selectedHubSpec.asStateFlow()

    private val _selectedHubFilterOption = MutableStateFlow("")
    val selectedHubFilterOption: StateFlow<String> = _selectedHubFilterOption.asStateFlow()

    private val _hubItems = MutableStateFlow<List<VodCatalogCardItem>>(emptyList())
    val hubItems: StateFlow<List<VodCatalogCardItem>> = _hubItems.asStateFlow()

    private val _isLoadingHub = MutableStateFlow(false)
    val isLoadingHub: StateFlow<Boolean> = _isLoadingHub.asStateFlow()

    private val _isLoadingMoreHub = MutableStateFlow(false)
    val isLoadingMoreHub: StateFlow<Boolean> = _isLoadingMoreHub.asStateFlow()

    private val _canLoadMoreHub = MutableStateFlow(false)
    val canLoadMoreHub: StateFlow<Boolean> = _canLoadMoreHub.asStateFlow()

    private var hubFetchJob: Job? = null
    private var hubFetchGeneration = 0
    private var hubRawSkip = 0

    // --- Add-on `/configure` Dialog State ---
    private val _configuringAddon = MutableStateFlow<VodAddonEntity?>(null)
    val configuringAddon: StateFlow<VodAddonEntity?> = _configuringAddon.asStateFlow()

    private val _configureAddonUrl = MutableStateFlow("")
    val configureAddonUrl: StateFlow<String> = _configureAddonUrl.asStateFlow()

    private val _configureBridgeUrl = MutableStateFlow("")
    val configureBridgeUrl: StateFlow<String> = _configureBridgeUrl.asStateFlow()

    private val _configureQrBitmap = MutableStateFlow<Bitmap?>(null)
    val configureQrBitmap: StateFlow<Bitmap?> = _configureQrBitmap.asStateFlow()

    val liveCount = repo.observeCountByType(MediaType.LIVE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val movieCount = repo.observeCountByType(MediaType.MOVIE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val seriesCount = repo.observeCountByType(MediaType.SERIES)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val deadChannelCount: StateFlow<Int> = combine(
        repo.observeLiveChannels("", true),
        visibleM3uPlaylistIdsFlow
    ) { deadItems, visibleIds ->
        deadItems.count { it.sourceId in visibleIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val favorites: StateFlow<List<MediaItemEntity>> = combine(
        repo.favoritesFlow,
        visibleM3uPlaylistIdsFlow
    ) { items, visibleIds ->
        items.filter { it.sourceId in visibleIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val continueWatching: StateFlow<List<WatchProgressEntity>> = repo.continueWatchingFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchProgressMap: StateFlow<Map<String, WatchProgressEntity>> = repo.allWatchProgressFlow
        .map { list -> list.associateBy { it.streamKey } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val categoryPrefs: StateFlow<List<CategoryPrefEntity>> = repo.categoryPrefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Unified Global Search + Semantic AI Search + Voice Dictation ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _aiSemanticSearchResults = MutableStateFlow<List<VodCatalogCardItem>>(emptyList())
    val aiSemanticSearchResults: StateFlow<List<VodCatalogCardItem>> = _aiSemanticSearchResults.asStateFlow()

    private val _isAiSearching = MutableStateFlow(false)
    val isAiSearching: StateFlow<Boolean> = _isAiSearching.asStateFlow()

    private var semanticSearchJob: Job? = null

    private val _isRecordingVoice = MutableStateFlow(false)
    val isRecordingVoice: StateFlow<Boolean> = _isRecordingVoice.asStateFlow()

    private val _isTranscribingVoice = MutableStateFlow(false)
    val isTranscribingVoice: StateFlow<Boolean> = _isTranscribingVoice.asStateFlow()

    private val _voiceAmplitude = MutableStateFlow(0.1f)
    val voiceAmplitude: StateFlow<Float> = _voiceAmplitude.asStateFlow()

    private val _voiceElapsedSec = MutableStateFlow(0)
    val voiceElapsedSec: StateFlow<Int> = _voiceElapsedSec.asStateFlow()

    private var activeVoiceTarget: VoiceTargetScreen = VoiceTargetScreen.HOME
    private var voiceTimerJob: Job? = null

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
                    val s = settings.value
                    val addons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())
                    val combined = coroutineScope {
                        val moviesDef = async {
                            repo.vodEngine.searchCatalog(
                                mediaType = MediaType.MOVIE,
                                query = q,
                                tmdbApiKey = s.tmdbApiKey,
                                enabledAddons = addons,
                                hideBaseCatalog = s.hideBaseCatalog
                            )
                        }
                        val seriesDef = async {
                            repo.vodEngine.searchCatalog(
                                mediaType = MediaType.SERIES,
                                query = q,
                                tmdbApiKey = s.tmdbApiKey,
                                enabledAddons = addons,
                                hideBaseCatalog = s.hideBaseCatalog
                            )
                        }
                        VodCatalogAddonEngine.deduplicateCatalogCards(
                            moviesDef.await().take(16) + seriesDef.await().take(16)
                        )
                    }
                    emit(combined)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Dynamic VOD Catalogs (Add-on Rows FIRST + 6h Cache + Current Year) ---
    private val _movieSectionFilter = MutableStateFlow(VodSectionFilter.ALL)
    val movieSectionFilter: StateFlow<VodSectionFilter> = _movieSectionFilter.asStateFlow()

    private val _seriesSectionFilter = MutableStateFlow(VodSectionFilter.ALL)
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
            if (q.length < 2) {
                flowOf(emptyList())
            } else {
                flow {
                    val s = settings.value
                    val addons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())
                    emit(
                        repo.vodEngine.searchCatalog(
                            mediaType = MediaType.MOVIE,
                            query = q,
                            tmdbApiKey = s.tmdbApiKey,
                            enabledAddons = addons,
                            hideBaseCatalog = s.hideBaseCatalog
                        )
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _seriesCatalogSearch = MutableStateFlow("")
    val seriesCatalogSearch: StateFlow<String> = _seriesCatalogSearch.asStateFlow()

    val seriesCatalogSearchResults: StateFlow<List<VodCatalogCardItem>> = _seriesCatalogSearch
        .debounce(320L)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { q ->
            if (q.length < 2) {
                flowOf(emptyList())
            } else {
                flow {
                    val s = settings.value
                    val addons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())
                    emit(
                        repo.vodEngine.searchCatalog(
                            mediaType = MediaType.SERIES,
                            query = q,
                            tmdbApiKey = s.tmdbApiKey,
                            enabledAddons = addons,
                            hideBaseCatalog = s.hideBaseCatalog
                        )
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- VOD Detail Screen Modal + Stream Assistant + "¿De qué trata? (IA)" State ---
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

    private val _isAskingStreamAssistant = MutableStateFlow(false)
    val isAskingStreamAssistant: StateFlow<Boolean> = _isAskingStreamAssistant.asStateFlow()

    private val _aiStreamExplanation = MutableStateFlow("")
    val aiStreamExplanation: StateFlow<String> = _aiStreamExplanation.asStateFlow()

    private val _showWhatIsItAboutDialog = MutableStateFlow(false)
    val showWhatIsItAboutDialog: StateFlow<Boolean> = _showWhatIsItAboutDialog.asStateFlow()

    private val _whatIsItAboutInfo = MutableStateFlow<AiWhatIsItAboutInfo?>(null)
    val whatIsItAboutInfo: StateFlow<AiWhatIsItAboutInfo?> = _whatIsItAboutInfo.asStateFlow()

    private val _isLoadingWhatIsItAbout = MutableStateFlow(false)
    val isLoadingWhatIsItAbout: StateFlow<Boolean> = _isLoadingWhatIsItAbout.asStateFlow()

    private val _whatIsItAboutError = MutableStateFlow("")
    val whatIsItAboutError: StateFlow<String> = _whatIsItAboutError.asStateFlow()

    private var vodMetaJob: Job? = null
    private var vodStreamsJob: Job? = null

    // --- AI Error Explainer & Groq Connection Latency Test State ---
    private val _aiErrorExplanationTitle = MutableStateFlow<String?>(null)
    val aiErrorExplanationTitle: StateFlow<String?> = _aiErrorExplanationTitle.asStateFlow()

    private val _aiErrorExplanationText = MutableStateFlow("")
    val aiErrorExplanationText: StateFlow<String> = _aiErrorExplanationText.asStateFlow()

    private val _isLoadingAiErrorExplanation = MutableStateFlow(false)
    val isLoadingAiErrorExplanation: StateFlow<Boolean> = _isLoadingAiErrorExplanation.asStateFlow()

    private val _isTestingGroq = MutableStateFlow(false)
    val isTestingGroq: StateFlow<Boolean> = _isTestingGroq.asStateFlow()

    private val _groqConnectionStatus = MutableStateFlow("")
    val groqConnectionStatus: StateFlow<String> = _groqConnectionStatus.asStateFlow()

    // --- Exclusive "Listas M3U" Sub-Filters, Dead Channel Cleaner & Live EPG ---
    private val _m3uExclusiveSubFilter = MutableStateFlow(M3uExclusiveSubFilter.LIVE_TV)
    val m3uExclusiveSubFilter: StateFlow<M3uExclusiveSubFilter> = _m3uExclusiveSubFilter.asStateFlow()

    private val _isCheckingDeadChannels = MutableStateFlow(false)
    val isCheckingDeadChannels: StateFlow<Boolean> = _isCheckingDeadChannels.asStateFlow()

    private val _deadCheckProgressText = MutableStateFlow("")
    val deadCheckProgressText: StateFlow<String> = _deadCheckProgressText.asStateFlow()

    fun selectM3uExclusiveSubFilter(filter: M3uExclusiveSubFilter) {
        if (filter == M3uExclusiveSubFilter.TV_COLOMBIA) ensureColombiaLoaded()
        _selectedLiveCategory.value = ""
        _selectedMovieCategory.value = ""
        _selectedSeriesCategory.value = ""
        _m3uExclusiveSubFilter.value = filter
        if (filter != M3uExclusiveSubFilter.SERIES_M3U) {
            _activeSeriesGroup.value = null
        }
    }

    fun verifyAndHideDeadChannels() {
        if (_isCheckingDeadChannels.value) return
        val targetList = liveChannels.value
        if (targetList.isEmpty()) {
            emitToast("No hay canales en vivo activos para verificar")
            return
        }
        _isCheckingDeadChannels.value = true
        _deadCheckProgressText.value = "🧹 Verificando 0 / ${targetList.size} canales..."
        viewModelScope.launch {
            val summary = M3uDeadChannelCleaner.scanDeadChannelsInBatches(
                client = repo.httpClient,
                channels = targetList,
                maxConcurrency = 10,
                timeoutMs = 3_000L,
                onBatchProgress = { checked, total, deadSoFar ->
                    _deadCheckProgressText.value = "🧹 Verificados $checked / $total • Ocultos caídos: $deadSoFar"
                }
            )
            for (deadKey in summary.deadStreamKeys) {
                runCatching { repo.setDeadSignal(deadKey, true) }
            }
            _isCheckingDeadChannels.value = false
            _deadCheckProgressText.value = "✓ ${summary.aliveCount} canales activos • ${summary.deadStreamKeys.size} caídos ocultos"
            emitToast("🧹 Limpieza M3U lista: ${summary.deadStreamKeys.size} canales caídos ocultos (${summary.aliveCount} activos)")
        }
    }

    private val _selectedLiveCategory = MutableStateFlow("")
    val selectedLiveCategory: StateFlow<String> = _selectedLiveCategory.asStateFlow()

    private val _viewingDeadFolder = MutableStateFlow(false)
    val viewingDeadFolder: StateFlow<Boolean> = _viewingDeadFolder.asStateFlow()

    val liveChannels: StateFlow<List<MediaItemEntity>> = combine(
        combine(
            _selectedLiveCategory,
            _viewingDeadFolder
        ) { cat, deadOnly -> cat to deadOnly }
            .flatMapLatest { (cat, deadOnly) ->
                repo.observeLiveChannels(if (deadOnly) "" else cat, deadOnly)
            },
        visibleM3uPlaylistIdsFlow
    ) { items, visibleIds ->
        items.filter { it.sourceId in visibleIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveCategories: StateFlow<List<String>> = liveChannels
        .map { list -> list.asSequence().map { it.category }.filter { it.isNotBlank() }.distinct().sorted().toList() }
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

    // --- M3U Movies & Series Filtering (Strictly Isolated by playlistId) ---
    private val _selectedMovieCategory = MutableStateFlow("")
    val selectedMovieCategory: StateFlow<String> = _selectedMovieCategory.asStateFlow()

    val movies: StateFlow<List<MediaItemEntity>> = combine(
        _selectedMovieCategory.flatMapLatest { cat -> repo.observeMovies(cat) },
        visibleM3uPlaylistIdsFlow
    ) { items, visibleIds ->
        items.filter { it.sourceId in visibleIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movieCategories: StateFlow<List<String>> = movies
        .map { list -> list.asSequence().map { it.category }.filter { it.isNotBlank() }.distinct().sorted().toList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedSeriesCategory = MutableStateFlow("")
    val selectedSeriesCategory: StateFlow<String> = _selectedSeriesCategory.asStateFlow()

    val seriesGroups: StateFlow<List<SeriesGroupSummary>> = combine(
        _selectedSeriesCategory.flatMapLatest { cat -> repo.observeSeriesGroups(cat) },
        visibleM3uPlaylistIdsFlow
    ) { groups, visibleIds ->
        groups.filter { it.sourceId in visibleIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesCategories: StateFlow<List<String>> = seriesGroups
        .map { list -> list.asSequence().map { it.category }.filter { it.isNotBlank() }.distinct().sorted().toList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeSeriesGroup = MutableStateFlow<SeriesGroupSummary?>(null)
    val activeSeriesGroup: StateFlow<SeriesGroupSummary?> = _activeSeriesGroup.asStateFlow()

    val activeSeriesEpisodes: StateFlow<List<MediaItemEntity>> = combine(
        _activeSeriesGroup,
        visibleM3uPlaylistIdsFlow
    ) { grp, visibleIds ->
        if (grp != null && grp.sourceId !in visibleIds) {
            _activeSeriesGroup.value = null
            null
        } else {
            grp
        }
    }.flatMapLatest { grp ->
        if (grp == null) flowOf(emptyList())
        else repo.observeEpisodesForSeriesInPlaylist(grp.sourceId, grp.seriesName)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    // --- Single MainThread ExoPlayer Controller (v1.3.1 zero-crash unified player host) ---
    val playerController = com.zuekotv.app.ui.player.MainPlayerController(application)

    private suspend fun safeFetchSubtitles(
        timeoutMs: Long,
        mediaType: MediaType,
        targetId: String,
        videoHash: String = "",
        rawCatalogType: String = "",
        sourceAddonId: Long = 0L
    ): List<ExternalSubtitleTrack> = runCatching {
        val enabledAddons = repo.dao.getEnabledVodAddons()
        withTimeoutOrNull(timeoutMs) {
            repo.vodEngine.fetchSubtitlesForTarget(
                enabledAddons = enabledAddons,
                mediaType = mediaType,
                targetId = targetId,
                videoHash = videoHash,
                rawCatalogType = rawCatalogType,
                sourceAddonId = sourceAddonId
            )
        }.orEmpty()
    }.getOrElse { err ->
        if (err is kotlinx.coroutines.CancellationException) throw err
        emptyList()
    }

    // --- QR Magic Server State ---
    private var qrServer: QrMagicServer? = null
    private val _qrServerUrl = MutableStateFlow("")
    val qrServerUrl: StateFlow<String> = _qrServerUrl.asStateFlow()

    private val _qrBitmap = MutableStateFlow<Bitmap?>(null)
    val qrBitmap: StateFlow<Bitmap?> = _qrBitmap.asStateFlow()

    private val _qrRecentLogs = MutableStateFlow<List<String>>(emptyList())
    val qrRecentLogs: StateFlow<List<String>> = _qrRecentLogs.asStateFlow()

    // --- Smart "¿Qué veo hoy?" Groq Mood Roulette + Local Fallback ---
    private val _showAiDialog = MutableStateFlow(false)
    val showAiDialog: StateFlow<Boolean> = _showAiDialog.asStateFlow()

    private val _rouletteFilter = MutableStateFlow(RouletteFilterMode.ALL)
    val rouletteFilter: StateFlow<RouletteFilterMode> = _rouletteFilter.asStateFlow()

    private val _selectedMoodChip = MutableStateFlow(GroqMoodChip.SURPRISE)
    val selectedMoodChip: StateFlow<GroqMoodChip> = _selectedMoodChip.asStateFlow()

    private val _currentRoulettePick = MutableStateFlow<RoulettePick?>(null)
    val currentRoulettePick: StateFlow<RoulettePick?> = _currentRoulettePick.asStateFlow()

    private val _isLoadingAi = MutableStateFlow(false)
    val isLoadingAi: StateFlow<Boolean> = _isLoadingAi.asStateFlow()

    private val _aiError = MutableStateFlow("")
    val aiError: StateFlow<String> = _aiError.asStateFlow()

    private val rouletteExcludedTitles = LinkedHashSet<String>()

    // --- GitHub Auto-Updater ---
    private val _availableUpdate = MutableStateFlow<UpdateReleaseInfo?>(null)
    val availableUpdate: StateFlow<UpdateReleaseInfo?> = _availableUpdate.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _apkDownloadProgress = MutableStateFlow<Int?>(null)
    val apkDownloadProgress: StateFlow<Int?> = _apkDownloadProgress.asStateFlow()

    // --- Weather ---
    private val _weatherInfo = MutableStateFlow<WeatherInfo?>(null)
    val weatherInfo: StateFlow<WeatherInfo?> = _weatherInfo.asStateFlow()

    // --- v1.1.0 Cyber-Orbital Smart Folders, Explore Hub, Hero Banner, "Para ti hoy", Addon Ping & Zueko AI ---
    val allActiveMediaItems: StateFlow<List<MediaItemEntity>> = combine(
        repo.activeMediaItemsFlow,
        visibleM3uPlaylistIdsFlow
    ) { items, visibleIds ->
        items.filter { it.sourceId in visibleIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentStreamKeys: StateFlow<Set<String>> = combine(
        repo.allWatchProgressFlow,
        settings.map { it.lastLiveStreamKey to it.previousLiveStreamKey }.distinctUntilChanged()
    ) { progressList, (lastLive, prevLive) ->
        buildSet {
            if (lastLive.isNotBlank()) add(lastLive)
            if (prevLive.isNotBlank()) add(prevLive)
            progressList.take(35).forEach { add(it.streamKey) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _selectedLiveSmartFolder = MutableStateFlow<SmartFolderKind?>(null)
    val selectedLiveSmartFolder: StateFlow<SmartFolderKind?> = _selectedLiveSmartFolder.asStateFlow()

    private val _exploreSubTab = MutableStateFlow(ExploreSubTab.FOLDERS_3D)
    val exploreSubTab: StateFlow<ExploreSubTab> = _exploreSubTab.asStateFlow()

    private val _openedExploreFolder = MutableStateFlow<SmartFolderKind?>(null)
    val openedExploreFolder: StateFlow<SmartFolderKind?> = _openedExploreFolder.asStateFlow()

    val liveSmartFolderSummaries: StateFlow<List<SmartFolderSummary>> = combine(
        allActiveMediaItems,
        recentStreamKeys,
        deadChannelCount
    ) { items, recents, deadCnt ->
        val liveOnly = items.filter { it.mediaType == MediaType.LIVE }
        val health = if (liveOnly.size + deadCnt > 0) {
            (liveOnly.size.toFloat() / (liveOnly.size + deadCnt).toFloat()).coerceIn(0.65f, 1.0f)
        } else 1.0f
        SmartFolderKind.entries.map { kind ->
            val cnt = liveOnly.count { SmartFolderClassifier.matchesSmartFolder(it, kind, recents) }
            SmartFolderSummary(
                kind = kind,
                totalCount = cnt,
                activeHealthFraction = if (cnt > 0) health else 0.15f,
                statusText = if (cnt > 0) "Señal activa" else "Lista"
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val globalSmartFolderSummaries: StateFlow<List<SmartFolderSummary>> = combine(
        allActiveMediaItems,
        recentStreamKeys,
        _movieCatalogRows,
        _seriesCatalogRows,
        vodWatchlist
    ) { m3uItems, recents, mRows, sRows, wl ->
        val vodCardsCount = (mRows.sumOf { it.items.size } + sRows.sumOf { it.items.size }).coerceAtMost(120)
        SmartFolderKind.entries.map { kind ->
            val m3uMatches = m3uItems.count { SmartFolderClassifier.matchesSmartFolder(it, kind, recents) }
            val vodBonus = when (kind) {
                SmartFolderKind.FAVORITES -> wl.size
                SmartFolderKind.MOVIES_SERIES -> vodCardsCount
                SmartFolderKind.ALL_LISTS -> vodCardsCount
                else -> 0
            }
            val total = m3uMatches + vodBonus
            SmartFolderSummary(
                kind = kind,
                totalCount = total,
                activeHealthFraction = if (total > 0) 1.0f else 0.18f,
                statusText = if (total > 0) "En línea" else "Disponible"
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val heroShowcaseItems: StateFlow<List<HeroShowcaseItem>> = combine(
        continueWatching,
        _homeAddonRows,
        _movieCatalogRows,
        _seriesCatalogRows
    ) { cw, addonRows, movieRows, seriesRows ->
        val out = ArrayList<HeroShowcaseItem>(6)
        val seenKeys = HashSet<String>()

        // 1. Top "Continuar viendo" item (Stremio VOD only so Inicio Hero stays 100% pure Stremio)
        cw.firstOrNull { it.imdbId.isNotBlank() && it.mediaType != MediaType.LIVE }?.let { wp ->
            val key = "hero_cw_${wp.streamKey}"
            if (seenKeys.add(key)) {
                out.add(
                    HeroShowcaseItem(
                        key = key,
                        title = wp.seriesName.ifBlank { wp.title },
                        synopsis = wp.subtitle.ifBlank { "Continúa exactamente donde lo dejaste en un clic." },
                        backdropUrl = wp.backdropUrl.ifBlank { wp.logoUrl },
                        posterUrl = wp.logoUrl,
                        mediaType = wp.mediaType,
                        qualityBadge = "1080p",
                        languageBadge = "LATINO",
                        extraBadge = "CONTINUAR VIENDO",
                        vodCard = VodCatalogCardItem(
                            id = wp.imdbId,
                            imdbId = wp.imdbId.takeIf { it.startsWith("tt") }.orEmpty(),
                            rawCatalogType = wp.rawType,
                            mediaType = wp.mediaType,
                            title = wp.seriesName.ifBlank { wp.title },
                            posterUrl = wp.logoUrl,
                            backdropUrl = wp.backdropUrl,
                            sourceAddonId = wp.sourceAddonId
                        ),
                        m3uStreamKey = ""
                    )
                )
            }
        }

        // 2. Top Addon & Catalog Featured Movies / Series (100% Pure Stremio)
        val featuredCards = StremioM3uSeparationGuard.enforcePureStremioCards(
            addonRows.flatMap { it.items.take(2) } +
                movieRows.flatMap { it.items.take(3) } +
                seriesRows.flatMap { it.items.take(2) }
        ).filter { it.backdropUrl.isNotBlank() || it.posterUrl.isNotBlank() }

        for (card in featuredCards) {
            if (out.size >= 5) break
            val k = "hero_vod_${card.primaryMetaId}"
            if (seenKeys.add(k)) {
                out.add(
                    HeroShowcaseItem(
                        key = k,
                        title = card.title,
                        synopsis = card.synopsis.ifBlank {
                            listOfNotNull(
                                card.genre.takeIf { it.isNotBlank() },
                                card.year.takeIf { it.isNotBlank() }?.let { "Estreno $it" },
                                card.sourceAddonName.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                        },
                        backdropUrl = card.backdropUrl.ifBlank { card.posterUrl },
                        posterUrl = card.posterUrl,
                        mediaType = card.mediaType,
                        qualityBadge = "4K / 1080p",
                        languageBadge = "LATINO",
                        extraBadge = card.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }.orEmpty(),
                        vodCard = card
                    )
                )
            }
        }

        StremioM3uSeparationGuard.enforcePureStremioHeroItems(out)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val forYouTodayRow: StateFlow<List<VodCatalogCardItem>> = combine(
        continueWatching,
        _homeAddonRows,
        _movieCatalogRows,
        _seriesCatalogRows
    ) { cw, addonRows, movieRows, seriesRows ->
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val prefersSeries = cw.firstOrNull()?.mediaType == MediaType.SERIES
        val timeTag = when {
            hour in 5..11 -> "Ideal para tu mañana"
            hour in 12..18 -> "Destacado para esta tarde"
            else -> "Recomendado para esta noche"
        }
        val watchedIds = cw.mapNotNull { it.imdbId.takeIf { id -> id.isNotBlank() } }.toHashSet()
        val rawPool = if (prefersSeries) {
            addonRows.flatMap { it.items } + seriesRows.flatMap { it.items } + movieRows.flatMap { it.items }
        } else {
            addonRows.flatMap { it.items } + movieRows.flatMap { it.items } + seriesRows.flatMap { it.items }
        }
        val orderedPool = StremioM3uSeparationGuard.enforcePureStremioCards(rawPool)

        val picked = ArrayList<VodCatalogCardItem>(24)
        val seen = HashSet<String>()
        for (item in orderedPool) {
            if (picked.size >= 24) break
            val id = item.primaryMetaId
            if (id.isNotBlank() && !watchedIds.contains(id) && seen.add(id)) {
                picked.add(
                    item.copy(
                        aiReason = if (cw.isNotEmpty()) "✨ Porque viste ${cw.first().seriesName.ifBlank { cw.first().title }.take(22)}" else "✨ $timeTag"
                    )
                )
            }
        }
        picked
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _addonQuickPing = MutableStateFlow(AddonQuickPingState())
    val addonQuickPing: StateFlow<AddonQuickPingState> = _addonQuickPing.asStateFlow()
    private var addonPingJob: Job? = null

    private val _isCleaningM3uWithAi = MutableStateFlow(false)
    val isCleaningM3uWithAi: StateFlow<Boolean> = _isCleaningM3uWithAi.asStateFlow()

    // --- Floating Orbital "Zueko AI" Transverse Assistant State ---
    private val _showZuekoAiModal = MutableStateFlow(false)
    val showZuekoAiModal: StateFlow<Boolean> = _showZuekoAiModal.asStateFlow()

    private val _zuekoAiQuery = MutableStateFlow("")
    val zuekoAiQuery: StateFlow<String> = _zuekoAiQuery.asStateFlow()

    private val _isLoadingZuekoAi = MutableStateFlow(false)
    val isLoadingZuekoAi: StateFlow<Boolean> = _isLoadingZuekoAi.asStateFlow()

    private val _zuekoAiAnswer = MutableStateFlow("")
    val zuekoAiAnswer: StateFlow<String> = _zuekoAiAnswer.asStateFlow()

    private val _zuekoAiMatchedM3u = MutableStateFlow<List<MediaItemEntity>>(emptyList())
    val zuekoAiMatchedM3u: StateFlow<List<MediaItemEntity>> = _zuekoAiMatchedM3u.asStateFlow()

    private val _zuekoAiMatchedVod = MutableStateFlow<List<VodCatalogCardItem>>(emptyList())
    val zuekoAiMatchedVod: StateFlow<List<VodCatalogCardItem>> = _zuekoAiMatchedVod.asStateFlow()

    private var zuekoAiJob: Job? = null

    // --- v1.2.0 PRO Subsystems: Cine PRO, Fuentes & Ajustes Hub, BackgroundAtmosphereEngine, ZuekoTasteEngine & Orbital Roulette ---
    private val _cineProSubTab = MutableStateFlow(CineProSubTab.SEMANA_ZUEKO)
    val cineProSubTab: StateFlow<CineProSubTab> = _cineProSubTab.asStateFlow()

    private val _settingsHubSubTab = MutableStateFlow(SettingsHubSubTab.STREMIO_ADDONS)
    val settingsHubSubTab: StateFlow<SettingsHubSubTab> = _settingsHubSubTab.asStateFlow()

    private val _showAddM3uQuickDialog = MutableStateFlow(false)
    val showAddM3uQuickDialog: StateFlow<Boolean> = _showAddM3uQuickDialog.asStateFlow()

    private val _customGalleryPaths = MutableStateFlow<List<String>>(emptyList())
    val customGalleryPaths: StateFlow<List<String>> = _customGalleryPaths.asStateFlow()

    val atmosphereCatalog: StateFlow<List<AtmosphereWallpaperItem>> = combine(
        _customGalleryPaths,
        settings.map { it.excludedWallpaperKeys }.distinctUntilChanged()
    ) { customPaths, excluded ->
        BackgroundAtmosphereEngine.buildCatalog(customPaths, excluded)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BackgroundAtmosphereEngine.buildCatalog(emptyList(), emptySet())
    )

    private val atmosphereDeck = BackgroundAtmosphereEngine.NonRepeatingShuffleDeck<AtmosphereWallpaperItem>(
        initialPool = BackgroundAtmosphereEngine.buildActiveRotationPool(emptyList(), emptySet()),
        keySelector = { it.key }
    )

    val tasteEvents: StateFlow<List<TasteHistoryEventEntity>> = repo.tasteEventsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasteSnapshot: StateFlow<UserTasteSnapshot> = combine(
        tasteEvents,
        settings.map { it.activeProfileMood }.distinctUntilChanged()
    ) { events, mood ->
        ZuekoTasteEngine.buildTasteSnapshot(events, mood)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserTasteSnapshot())

    val weeklyPlanItems: StateFlow<List<WeeklyPlanItemEntity>> = repo.weeklyPlanFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val semanaZuekoRows: StateFlow<List<VodCatalogRow>> = combine(
        _movieCatalogRows,
        _seriesCatalogRows,
        _homeAddonRows,
        tasteSnapshot
    ) { mRows, sRows, addonRows, dna ->
        val moviePool = StremioM3uSeparationGuard.enforcePureStremioCards(
            (addonRows.flatMap { it.items }.filter { it.mediaType == MediaType.MOVIE } +
                mRows.flatMap { it.items }).distinctBy { it.effectiveId }
        )
        val seriesPool = StremioM3uSeparationGuard.enforcePureStremioCards(
            (addonRows.flatMap { it.items }.filter { it.mediaType == MediaType.SERIES } +
                sRows.flatMap { it.items }).distinctBy { it.effectiveId }
        )
        StremioM3uSeparationGuard.enforcePureStremioRows(
            CineCatalogCurator.buildSemanaZuekoRows(moviePool, seriesPool, dna)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topYearMovies: StateFlow<List<VodCatalogCardItem>> = combine(
        _movieCatalogRows,
        _homeAddonRows
    ) { mRows, addonRows ->
        val pool = StremioM3uSeparationGuard.enforcePureStremioCards(
            mRows.flatMap { it.items } + addonRows.flatMap { it.items }.filter { it.mediaType == MediaType.MOVIE }
        )
        StremioM3uSeparationGuard.enforcePureStremioCards(CineCatalogCurator.buildTopMoviesOfYear(pool))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topMonthMovies: StateFlow<List<VodCatalogCardItem>> = combine(
        _movieCatalogRows,
        _homeAddonRows
    ) { mRows, addonRows ->
        val pool = StremioM3uSeparationGuard.enforcePureStremioCards(
            mRows.flatMap { it.items } + addonRows.flatMap { it.items }.filter { it.mediaType == MediaType.MOVIE }
        )
        StremioM3uSeparationGuard.enforcePureStremioCards(CineCatalogCurator.buildTopMoviesOfMonth(pool))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _bestRemakes = MutableStateFlow<List<RemakeSpotlightItem>>(emptyList())
    val bestRemakes: StateFlow<List<RemakeSpotlightItem>> = _bestRemakes.asStateFlow()

    private val _upcomingReleases = MutableStateFlow<List<UpcomingReleaseItem>>(emptyList())
    val upcomingReleases: StateFlow<List<UpcomingReleaseItem>> = _upcomingReleases.asStateFlow()

    private var moviesFullCatalogLoaded = false
    private var seriesFullCatalogLoaded = false
    private var upcomingReleasesLoaded = false
    private var remakesLoaded = false
    private var weeklyBadgesLoaded = false
    private var m3uSourcesSyncedOnce = false

    private val _showOrbitalRouletteDialog = MutableStateFlow(false)
    val showOrbitalRouletteDialog: StateFlow<Boolean> = _showOrbitalRouletteDialog.asStateFlow()

    private val _orbitalRouletteMode = MutableStateFlow(OrbitalRouletteMode.ANY)
    val orbitalRouletteMode: StateFlow<OrbitalRouletteMode> = _orbitalRouletteMode.asStateFlow()

    private val _orbitalRoulettePick = MutableStateFlow<RoulettePick?>(null)
    val orbitalRoulettePick: StateFlow<RoulettePick?> = _orbitalRoulettePick.asStateFlow()

    private val _isLoadingOrbitalRoulette = MutableStateFlow(false)
    val isLoadingOrbitalRoulette: StateFlow<Boolean> = _isLoadingOrbitalRoulette.asStateFlow()

    private val orbitalPickedKeys = LinkedHashSet<String>()
    private var orbitalRouletteJob: Job? = null

    private var startupRandomRotated = false

    init {
        viewModelScope.launch {
            _customGalleryPaths.value = runCatching {
                WallpaperCacheManager.listCustomBackgroundsGallery(getApplication()).map { it.absolutePath }
            }.getOrDefault(emptyList())
            _torrentCacheBytes.value = repo.torrentEngine.getCurrentCacheBytes()
            runCatching { repo.dao.restoreAllHiddenCategories() }
            // Turbo TV Lazy Tab Loading: Do NOT sync M3U playlists on Inicio startup; sync lazily when entering Listas M3U.
        }
        // Turbo TV Lazy Tab Startup: Load ONLY Inicio-visible content (instant local disk/Room cache first, 0 background queries for Rankings/Remakes/Series/Weekly)
        viewModelScope.launch {
            combine(
                repo.settingsRepo.settingsFlow
                    .map { "${it.tmdbApiKey}|${it.hideBaseCatalog}" }
                    .distinctUntilChanged(),
                repo.vodAddonsFlow.map { list ->
                    list.filter { it.isEnabled && it.supportsCatalog }
                        .sortedWith(compareBy<VodAddonEntity> { it.sortOrder }.thenBy { it.installedAt })
                        .joinToString("|") { "${it.id}:${it.sortOrder}:${it.manifestUrl}:${it.catalogSpecsJson.hashCode()}" }
                }.distinctUntilChanged()
            ) { cfgKey, addonsKey -> "$cfgKey#$addonsKey" }
                .collectLatest {
                    val curSettings = runCatching { repo.settingsRepo.settingsFlow.first() }.getOrDefault(settings.value)
                    val activeAddons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())

                    // 1. Instant slot list for EVERY catalog of EVERY active add-on + local cache hydrate (0 network requests)
                    val homeSlots = rebuildHomeCatalogSlots(activeAddons)

                    val cachedMovies = repo.vodEngine.readCachedCatalogRowsInstant(
                        mediaType = MediaType.MOVIE,
                        tmdbApiKey = curSettings.tmdbApiKey,
                        enabledAddons = activeAddons,
                        hideBaseCatalog = curSettings.hideBaseCatalog
                    )
                    if (cachedMovies.isNotEmpty() && _movieCatalogRows.value.isEmpty()) {
                        _movieCatalogRows.value = cachedMovies
                    }

                    val cachedSeries = repo.vodEngine.readCachedCatalogRowsInstant(
                        mediaType = MediaType.SERIES,
                        tmdbApiKey = curSettings.tmdbApiKey,
                        enabledAddons = activeAddons,
                        hideBaseCatalog = curSettings.hideBaseCatalog
                    )
                    if (cachedSeries.isNotEmpty() && _seriesCatalogRows.value.isEmpty()) {
                        _seriesCatalogRows.value = cachedSeries
                    }

                    // 2. NO bulk catalog download here: each Inicio row requests its own page lazily when it
                    //    approaches the viewport (requestHomeCatalogRow). Single trending fallback only without add-ons.
                    if (_movieCatalogRows.value.isEmpty() && homeSlots.isEmpty() && _homeAddonRows.value.isEmpty()) {
                        val startupRow = runCatching {
                            repo.vodEngine.loadHomeStartupBaseRow(curSettings.tmdbApiKey, curSettings.hideBaseCatalog)
                        }.getOrDefault(emptyList())
                        if (startupRow.isNotEmpty()) {
                            _movieCatalogRows.value = startupRow
                        }
                    }

                    // If user is already inside another tab when settings/addons change, load only that active tab
                    ensureActiveTabDataLoaded(_currentDestination.value, _cineProSubTab.value)
                }
        }
        // Global BackgroundAtmosphereEngine (Off by default on TV, 1-Min Default on Mobile, Pauses while Video Player is active)
        viewModelScope.launch {
            combine(
                repo.settingsRepo.settingsFlow
                    .map {
                        listOf(
                            it.isLoaded,
                            it.randomWallpaperEnabled,
                            it.randomWallpaperInterval,
                            it.excludedWallpaperKeys
                        )
                    }
                    .distinctUntilChanged(),
                _customGalleryPaths,
                _activePlayback.map { it != null }.distinctUntilChanged()
            ) { cfg, customPaths, isPlayerOpen ->
                val loaded = cfg[0] as Boolean
                val randEnabled = cfg[1] as Boolean
                val interval = cfg[2] as RandomWallpaperInterval
                @Suppress("UNCHECKED_CAST")
                val excluded = cfg[3] as Set<String>
                val pool = BackgroundAtmosphereEngine.buildActiveRotationPool(customPaths, excluded)
                atmosphereDeck.updatePool(pool)
                Triple(loaded && randEnabled, interval, isPlayerOpen)
            }.collectLatest { (activeRandom, interval, isPlayerOpen) ->
                if (!activeRandom) {
                    startupRandomRotated = false
                    return@collectLatest
                }
                if (isPlayerOpen) return@collectLatest
                if (!startupRandomRotated) {
                    startupRandomRotated = true
                    rotateRandomWallpaperInternal(showToast = false)
                }
                if (interval.minutes > 0) {
                    val totalMs = interval.minutes * 60_000L
                    val preloadWaitMs = (totalMs - BackgroundAtmosphereEngine.PRELOAD_LEAD_TIME_MS).coerceAtLeast(1_000L)
                    val remainingWaitMs = (totalMs - preloadWaitMs).coerceAtLeast(500L)
                    while (true) {
                        delay(preloadWaitMs)
                        runCatching {
                            BackgroundAtmosphereEngine.preloadWallpaper(getApplication(), atmosphereDeck.peekNext())
                        }
                        delay(remainingWaitMs)
                        rotateRandomWallpaperInternal(showToast = false)
                    }
                }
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

    fun ensureMoviesFullCatalogLoaded() {
        if (moviesFullCatalogLoaded) return
        moviesFullCatalogLoaded = true
        viewModelScope.launch {
            loadVodCatalogInternal(MediaType.MOVIE, forceRefresh = false)
        }
    }

    fun ensureSeriesFullCatalogLoaded() {
        if (seriesFullCatalogLoaded) return
        seriesFullCatalogLoaded = true
        viewModelScope.launch {
            loadVodCatalogInternal(MediaType.SERIES, forceRefresh = false)
        }
    }

    fun ensureRemakesLoaded() {
        if (remakesLoaded && _bestRemakes.value.isNotEmpty()) return
        remakesLoaded = true
        _bestRemakes.value = CineCatalogCurator.getBestRemakesCatalog()
    }

    fun ensureUpcomingReleasesLoaded() {
        if (upcomingReleasesLoaded && _upcomingReleases.value.isNotEmpty()) return
        upcomingReleasesLoaded = true
        viewModelScope.launch {
            val tmdbKey = settings.value.tmdbApiKey
            _upcomingReleases.value = runCatching {
                CineCatalogCurator.fetchUpcomingReleases(repo.httpClient, tmdbKey)
            }.getOrDefault(_upcomingReleases.value)
        }
    }

    fun ensureWeeklyBadgesLoaded() {
        if (weeklyBadgesLoaded) return
        weeklyBadgesLoaded = true
        viewModelScope.launch {
            runCatching { repo.refreshWeeklySeriesNewEpisodeBadges(settings.value.tmdbApiKey) }
        }
    }

    fun ensureMoviesGridFilterLoaded(chip: com.zuekotv.app.data.model.MoviesGridFilterChip) {
        ensureMoviesFullCatalogLoaded()
        when (chip) {
            com.zuekotv.app.data.model.MoviesGridFilterChip.REMAKES -> ensureRemakesLoaded()
            com.zuekotv.app.data.model.MoviesGridFilterChip.UPCOMING -> ensureUpcomingReleasesLoaded()
            else -> Unit
        }
    }

    fun ensureM3uSourcesSynced() {
        if (m3uSourcesSyncedOnce) return
        m3uSourcesSyncedOnce = true
        viewModelScope.launch {
            repo.syncDueSources(onStartup = true)
        }
    }

    private fun ensureActiveTabDataLoaded(dest: AppDestination, subTab: CineProSubTab) {
        when (dest) {
            AppDestination.HOME -> Unit

            AppDestination.LIVE_TV,
            AppDestination.SOURCES -> {
                ensureM3uSourcesSynced()
            }

            AppDestination.SETTINGS -> {
                if (_settingsHubSubTab.value == SettingsHubSubTab.M3U_LISTS) {
                    ensureM3uSourcesSynced()
                }
            }

            AppDestination.MOVIES -> {
                ensureMoviesFullCatalogLoaded()
            }

            AppDestination.SERIES -> {
                ensureSeriesFullCatalogLoaded()
            }

            AppDestination.PROFILE_AI -> {
                ensureWeeklyBadgesLoaded()
            }

            AppDestination.CINE_PRO,
            AppDestination.EXPLORE -> {
                when (subTab) {
                    CineProSubTab.SEMANA_ZUEKO -> {
                        ensureMoviesFullCatalogLoaded()
                        ensureSeriesFullCatalogLoaded()
                        ensureWeeklyBadgesLoaded()
                    }
                    CineProSubTab.TOP_RANKINGS,
                    CineProSubTab.INTERACTIVE_RANKING,
                    CineProSubTab.MOVIES_CATALOG -> {
                        ensureMoviesFullCatalogLoaded()
                    }
                    CineProSubTab.BEST_REMAKES -> {
                        ensureRemakesLoaded()
                        ensureMoviesFullCatalogLoaded()
                    }
                    CineProSubTab.RELEASES_UPCOMING -> {
                        ensureUpcomingReleasesLoaded()
                        ensureMoviesFullCatalogLoaded()
                    }
                    CineProSubTab.SERIES_CATALOG -> {
                        ensureSeriesFullCatalogLoaded()
                    }
                    CineProSubTab.FOLDERS_3D -> Unit
                }
            }
        }
    }

    fun navigateTo(dest: AppDestination) {
        _activeSeriesGroup.value = null
        val targetDest = when (dest) {
            AppDestination.LIVE_TV -> {
                if (settings.value.cineOnlyMode) AppDestination.HOME else AppDestination.LIVE_TV
            }
            AppDestination.MOVIES -> AppDestination.MOVIES
            AppDestination.SERIES -> {
                _cineProSubTab.value = CineProSubTab.SERIES_CATALOG
                AppDestination.CINE_PRO
            }
            AppDestination.SOURCES -> {
                _settingsHubSubTab.value = SettingsHubSubTab.M3U_LISTS
                AppDestination.SETTINGS
            }
            AppDestination.EXPLORE -> AppDestination.CINE_PRO
            else -> dest
        }
        if (targetDest == AppDestination.SETTINGS && blockedByKidsMode("Ajustes")) return
        if (targetDest == AppDestination.LIVE_TV && _m3uExclusiveSubFilter.value == M3uExclusiveSubFilter.TV_COLOMBIA) {
            ensureColombiaLoaded()
        }
        _currentDestination.value = targetDest
        ensureActiveTabDataLoaded(targetDest, _cineProSubTab.value)
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
        if (q.trim().length < 2) {
            _aiSemanticSearchResults.value = emptyList()
        }
    }

    fun setPipMode(inPip: Boolean) {
        _isInPipMode.value = inPip
    }

    // --- Voice Dictation (Groq Whisper + Fallback) & Semantic AI Search ---

    fun startWhisperVoiceRecording(targetScreen: VoiceTargetScreen = VoiceTargetScreen.HOME): Boolean {
        activeVoiceTarget = targetScreen
        val started = voiceRecorder.startRecording()
        if (started.isFailure) {
            emitToast("No se pudo acceder al micrófono: ${started.exceptionOrNull()?.message ?: "error"}")
            return false
        }
        _isRecordingVoice.value = true
        _isTranscribingVoice.value = false
        _voiceElapsedSec.value = 0
        _voiceAmplitude.value = 0.12f

        voiceTimerJob?.cancel()
        voiceTimerJob = viewModelScope.launch {
            var ticks = 0
            while (_isRecordingVoice.value && ticks < 150) {
                _voiceAmplitude.value = voiceRecorder.pollNormalizedAmplitude()
                ticks++
                if (ticks % 10 == 0) {
                    _voiceElapsedSec.value = ticks / 10
                }
                delay(100L)
            }
            if (_isRecordingVoice.value) {
                stopWhisperAndTranscribe()
            }
        }
        return true
    }

    fun stopWhisperAndTranscribe() {
        if (!_isRecordingVoice.value) return
        voiceTimerJob?.cancel()
        _isRecordingVoice.value = false
        val audioFile = voiceRecorder.stopRecording()
        if (audioFile == null) {
            voiceRecorder.cleanupAudioFile()
            emitToast("Grabación muy corta, intenta de nuevo")
            return
        }

        _isTranscribingVoice.value = true
        viewModelScope.launch {
            val s = settings.value
            val res = repo.groqAiService.transcribeAudioWhisper(s.groqApiKey, audioFile)
            voiceRecorder.cleanupAudioFile()
            _isTranscribingVoice.value = false

            res.onSuccess { spoken ->
                applyDictatedQuery(spoken, activeVoiceTarget)
            }.onFailure { err ->
                emitToast(err.message ?: "Error al transcribir audio con Whisper")
            }
        }
    }

    fun cancelWhisperRecording() {
        voiceTimerJob?.cancel()
        _isRecordingVoice.value = false
        _isTranscribingVoice.value = false
        voiceRecorder.cancelAndCleanup()
    }

    fun applyDictatedQuery(rawSpoken: String, targetScreen: VoiceTargetScreen = activeVoiceTarget) {
        val clean = rawSpoken.trim().trimEnd('.', '?', '!', '¡', '¿')
        if (clean.isBlank()) return
        when (targetScreen) {
            VoiceTargetScreen.HOME -> {
                _currentDestination.value = AppDestination.HOME
                _searchQuery.value = clean
                if (settings.value.isSmartSearchReady && GroqAiService.isDescriptiveVoiceOrSearchQuery(clean)) {
                    runSemanticAiSearch(clean)
                }
            }
            VoiceTargetScreen.MOVIES -> {
                _exploreSubTab.value = ExploreSubTab.MOVIES
                _currentDestination.value = AppDestination.EXPLORE
                _movieCatalogSearch.value = clean
            }
            VoiceTargetScreen.SERIES -> {
                _exploreSubTab.value = ExploreSubTab.SERIES
                _currentDestination.value = AppDestination.EXPLORE
                _seriesCatalogSearch.value = clean
            }
            VoiceTargetScreen.ZUEKO_AI -> {
                _showZuekoAiModal.value = true
                _zuekoAiQuery.value = clean
                askZuekoAiOrbital(clean)
            }
        }
    }

    fun runSemanticAiSearch(queryOverride: String? = null) {
        val s = settings.value
        val q = (queryOverride ?: _searchQuery.value).trim()
        if (q.length < 3) return
        if (!s.isSmartSearchReady) {
            emitToast("Activa tu API Key de Groq en Ajustes para usar Búsqueda Inteligente")
            return
        }
        semanticSearchJob?.cancel()
        _isAiSearching.value = true
        semanticSearchJob = viewModelScope.launch {
            repo.groqAiService.semanticSearchTitles(s.groqApiKey, s.groqModel, q)
                .onSuccess { suggestions ->
                    val addons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())
                    val resolvedCards = coroutineScope {
                        suggestions.map { sug ->
                            async {
                                resolveSemanticSuggestionToCard(sug, s.tmdbApiKey, addons, s.hideBaseCatalog)
                            }
                        }.awaitAll().filterNotNull()
                    }
                    _aiSemanticSearchResults.value = VodCatalogAddonEngine.deduplicateCatalogCards(resolvedCards)
                    if (resolvedCards.isEmpty()) {
                        emitToast("No se hallaron pósters exactos en el catálogo para esa búsqueda")
                    }
                }
                .onFailure { err ->
                    emitToast(err.message ?: "Error en Búsqueda Inteligente")
                }
            _isAiSearching.value = false
        }
    }

    private suspend fun resolveSemanticSuggestionToCard(
        sug: AiSemanticTitleSuggestion,
        tmdbKey: String,
        addons: List<VodAddonEntity>,
        hideBaseCatalog: Boolean
    ): VodCatalogCardItem? {
        val queries = listOfNotNull(
            sug.originalTitle.takeIf { it.isNotBlank() },
            sug.title.takeIf { it.isNotBlank() && !it.equals(sug.originalTitle, true) }
        )
        for (q in queries) {
            val hits = repo.vodEngine.searchCatalog(
                mediaType = sug.mediaType,
                query = q,
                tmdbApiKey = tmdbKey,
                enabledAddons = addons,
                hideBaseCatalog = hideBaseCatalog
            )
            val best = hits.firstOrNull {
                sug.year.isBlank() || it.year.startsWith(sug.year.take(4))
            } ?: hits.firstOrNull()
            if (best != null) {
                return best.copy(aiReason = sug.reason)
            }
        }
        return null
    }

    // --- Dedicated Add-on Hub Screen Actions ---

    fun openAddonHub(addon: VodAddonEntity) {
        openAddonHubAtCatalog(addon, rawType = "", catalogId = "")
    }

    /**
     * "Ver todo" from an Inicio row: opens the add-on hub directly on that exact catalog (falls back to the first one).
     */
    fun openAddonHubAtCatalog(addon: VodAddonEntity, rawType: String, catalogId: String) {
        val specs = VodCatalogAddonEngine.parseCatalogSpecs(addon.catalogSpecsJson)
            .filter { it.isBrowseable }
        _activeHubAddon.value = addon
        _hubCatalogSpecs.value = specs
        val initialSpec = specs.firstOrNull { it.rawType == rawType && it.id == catalogId } ?: specs.firstOrNull()
        _selectedHubSpec.value = initialSpec
        val initialOpt = initialSpec?.defaultExtraVal.orEmpty()
        _selectedHubFilterOption.value = initialOpt
        _hubItems.value = emptyList()
        _canLoadMoreHub.value = false
        hubRawSkip = 0
        if (initialSpec != null) {
            fetchHubPageInternal(addon, initialSpec, initialOpt, skip = 0, append = false)
        }
    }

    fun openHomeCatalogSeeAll(slotKey: String) {
        val slot = _homeCatalogSlots.value.firstOrNull { it.key == slotKey } ?: return
        val addon = homeSlotAddonsById[slot.addonId]
            ?: enabledCatalogAddons.value.firstOrNull { it.id == slot.addonId }
            ?: return
        openAddonHubAtCatalog(addon, slot.spec.rawType, slot.spec.id)
    }

    fun selectHubSpec(spec: AddonCatalogSpec) {
        val addon = _activeHubAddon.value ?: return
        _selectedHubSpec.value = spec
        val initialOpt = spec.defaultExtraVal
        _selectedHubFilterOption.value = initialOpt
        _hubItems.value = emptyList()
        _canLoadMoreHub.value = false
        hubRawSkip = 0
        fetchHubPageInternal(addon, spec, initialOpt, skip = 0, append = false)
    }

    fun selectHubFilterOption(option: String) {
        val addon = _activeHubAddon.value ?: return
        val spec = _selectedHubSpec.value ?: return
        _selectedHubFilterOption.value = option
        _hubItems.value = emptyList()
        _canLoadMoreHub.value = false
        hubRawSkip = 0
        fetchHubPageInternal(addon, spec, option, skip = 0, append = false)
    }

    fun loadMoreHubItems() {
        val addon = _activeHubAddon.value ?: return
        val spec = _selectedHubSpec.value ?: return
        if (_isLoadingHub.value || _isLoadingMoreHub.value || !_canLoadMoreHub.value) return
        // Stremio `skip` = number of RAW items already served by the add-on (not the de-duplicated UI count)
        val nextSkip = hubRawSkip.coerceAtLeast(_hubItems.value.size)
        fetchHubPageInternal(addon, spec, _selectedHubFilterOption.value, skip = nextSkip, append = true)
    }

    private fun fetchHubPageInternal(
        addon: VodAddonEntity,
        spec: AddonCatalogSpec,
        filterOption: String,
        skip: Int,
        append: Boolean
    ) {
        hubFetchJob?.cancel()
        // Always reset both flags first so a cancelled append can never leave pagination stuck forever
        _isLoadingMoreHub.value = append
        _isLoadingHub.value = !append
        val generation = ++hubFetchGeneration

        hubFetchJob = viewModelScope.launch {
            val result = runCatching {
                repo.vodEngine.fetchAddonCatalogPage(addon, spec, filterOption, skip)
            }
            if (generation != hubFetchGeneration) return@launch // superseded by a newer catalog/filter/page
            val page = result.getOrDefault(emptyList())

            if (append) {
                val existingIds = _hubItems.value.map { it.primaryMetaId }.toHashSet()
                val fresh = page.filter { existingIds.add(it.primaryMetaId) }
                _hubItems.value = _hubItems.value + fresh
                hubRawSkip = skip + page.size
                _canLoadMoreHub.value = VodCatalogAddonEngine.shouldContinueStremioPaging(page.size, fresh.size)
                _isLoadingMoreHub.value = false
            } else {
                val unique = page.distinctBy { it.primaryMetaId }
                _hubItems.value = unique
                hubRawSkip = page.size
                _canLoadMoreHub.value = VodCatalogAddonEngine.shouldContinueStremioPaging(page.size, unique.size)
                _isLoadingHub.value = false
            }
        }
    }

    fun closeAddonHub() {
        hubFetchJob?.cancel()
        hubFetchGeneration++
        _activeHubAddon.value = null
        _hubCatalogSpecs.value = emptyList()
        _selectedHubSpec.value = null
        _hubItems.value = emptyList()
        _isLoadingHub.value = false
        _isLoadingMoreHub.value = false
        _canLoadMoreHub.value = false
        hubRawSkip = 0
    }

    // --- v1.2.4 Lazy Inicio Catalog Rows (viewport-driven, semaphore-limited in the engine) ---

    /**
     * Rebuilds the full Inicio slot list from Room-cached manifests (0 network) and hydrates any cached items.
     * Returns the new slot list.
     */
    private suspend fun rebuildHomeCatalogSlots(activeAddons: List<VodAddonEntity>): List<HomeCatalogSlot> {
        val catalogAddons = activeAddons.filter { it.isEnabled && it.supportsCatalog }
        val slots = VodCatalogAddonEngine.buildHomeCatalogSlots(catalogAddons)
        val addonsById = catalogAddons.associateBy { it.id }
        homeSlotAddonsById = addonsById

        val validKeys = slots.map { it.key }.toHashSet()
        homeRowJobs.keys.filter { it !in validKeys }.forEach { homeRowJobs.remove(it)?.cancel() }

        val hydrated = runCatching { repo.vodEngine.readHomeCatalogRowsInstant(slots, addonsById) }
            .getOrDefault(emptyMap())
        val previous = _homeCatalogRowStates.value
        val merged = HashMap<String, HomeCatalogRowState>(slots.size)
        for (slot in slots) {
            val prev = previous[slot.key]
            val cached = hydrated[slot.key]
            when {
                prev != null && prev.items.isNotEmpty() && (cached == null || prev.fetchedAtMs >= cached.first) ->
                    merged[slot.key] = prev.copy(isLoading = homeRowJobs[slot.key]?.isActive == true)
                cached != null -> merged[slot.key] = HomeCatalogRowState(
                    items = StremioM3uSeparationGuard.enforcePureStremioCards(cached.second.items),
                    isLoading = false,
                    fetchedAtMs = cached.first
                )
            }
        }
        _homeCatalogSlots.value = slots
        _homeCatalogRowStates.value = merged
        publishLoadedHomeAddonRows()
        return slots
    }

    /** Called by each Inicio row's `LaunchedEffect` when it enters (or approaches) the viewport. */
    fun requestHomeCatalogRow(slotKey: String) {
        homeComposedRowKeys.add(slotKey)
        val slots = _homeCatalogSlots.value
        val idx = slots.indexOfFirst { it.key == slotKey }
        if (idx < 0) return
        loadHomeSlotIfNeeded(slots[idx])
        // Bounded look-ahead: preload at most HOME_ROW_PREFETCH_AHEAD rows below the requested one
        for (ahead in 1..VodCatalogAddonEngine.HOME_ROW_PREFETCH_AHEAD) {
            slots.getOrNull(idx + ahead)?.let { loadHomeSlotIfNeeded(it) }
        }
    }

    /** Called when an Inicio row leaves composition (scrolled far away). */
    fun releaseHomeCatalogRow(slotKey: String) {
        homeComposedRowKeys.remove(slotKey)
    }

    private fun loadHomeSlotIfNeeded(slot: HomeCatalogSlot, force: Boolean = false) {
        if (homeRowJobs[slot.key]?.isActive == true) return
        val current = _homeCatalogRowStates.value[slot.key]
        if (!force && current != null && current.items.isNotEmpty()) return
        val now = System.currentTimeMillis()
        if (!force && current != null && current.fetchedAtMs > 0L &&
            now - current.fetchedAtMs in 0L..VodCatalogAddonEngine.HOME_ROW_CACHE_TTL_MS
        ) return
        if (!force && current != null && current.failed && current.items.isEmpty() &&
            now - current.fetchedAtMs in 0L..VodCatalogAddonEngine.HOME_ROW_FAILED_RETRY_MS
        ) return
        val addon = homeSlotAddonsById[slot.addonId] ?: return

        updateHomeRowState(slot.key) { (it ?: HomeCatalogRowState()).copy(isLoading = true) }
        homeRowJobs[slot.key] = viewModelScope.launch {
            val result = runCatching { repo.vodEngine.fetchHomeCatalogRow(addon, slot, forceRefresh = force) }.getOrNull()
            val row = result?.row
            if (_homeCatalogSlots.value.none { it.key == slot.key }) return@launch // slot removed meanwhile
            updateHomeRowState(slot.key) { prev ->
                val items = row?.items?.let { StremioM3uSeparationGuard.enforcePureStremioCards(it) }.orEmpty()
                if (items.isNotEmpty()) {
                    HomeCatalogRowState(items = items, isLoading = false, fetchedAtMs = result?.fetchedAtMs ?: System.currentTimeMillis())
                } else {
                    HomeCatalogRowState(
                        items = prev?.items.orEmpty(),
                        isLoading = false,
                        fetchedAtMs = if (prev?.items.isNullOrEmpty()) System.currentTimeMillis() else (prev?.fetchedAtMs ?: 0L),
                        failed = prev?.items.isNullOrEmpty()
                    )
                }
            }
            publishLoadedHomeAddonRows()
        }
    }

    private inline fun updateHomeRowState(key: String, transform: (HomeCatalogRowState?) -> HomeCatalogRowState) {
        val cur = _homeCatalogRowStates.value
        _homeCatalogRowStates.value = HashMap(cur).apply { put(key, transform(cur[key])) }
    }

    /** Keeps `homeAddonRows` (Hero, Para ti hoy, Semana Zueko, Rankings) fed with the rows loaded so far, in slot order. */
    private fun publishLoadedHomeAddonRows() {
        val states = _homeCatalogRowStates.value
        _homeAddonRows.value = _homeCatalogSlots.value.mapNotNull { slot ->
            val items = states[slot.key]?.items.orEmpty()
            if (items.isEmpty()) null else VodCatalogRow(
                rowId = slot.key,
                title = slot.title,
                items = items,
                isAddonRow = true,
                addonId = slot.addonId,
                addonName = slot.addonName
            )
        }
    }

    // --- Add-on `/configure` & Ordering ---

    fun openAddonConfigure(addon: VodAddonEntity) {
        val cfgUrl = VodCatalogAddonEngine.buildConfigureUrl(addon.baseUrl.ifBlank { addon.manifestUrl })
        if (cfgUrl.isBlank()) {
            emitToast("No se pudo construir la URL de configuración para ${addon.name}")
            return
        }
        ensureQrMagicServerInstance()
        val bridgeUrl = qrServer?.buildAddonConfigureBridgeUrl(addon.id, addon.name, cfgUrl).orEmpty().ifBlank { cfgUrl }
        _configuringAddon.value = addon
        _configureAddonUrl.value = cfgUrl
        _configureBridgeUrl.value = bridgeUrl
        _configureQrBitmap.value = null
        viewModelScope.launch {
            _configureQrBitmap.value = QrCodeGenerator.generateQrBitmap(bridgeUrl, 512)
        }
    }

    fun closeAddonConfigure() {
        _configuringAddon.value = null
        _configureAddonUrl.value = ""
        _configureBridgeUrl.value = ""
        _configureQrBitmap.value = null
    }

    fun applyConfiguredAddonManifest(addonId: Long, newManifestUrl: String) {
        closeAddonConfigure()
        viewModelScope.launch {
            _isInstallingAddon.value = true
            repo.installVodAddon(newManifestUrl, replaceAddonId = addonId)
                .onSuccess { updated ->
                    emitToast("¡Add-on actualizado: ${updated.name}!")
                    refreshAllAddonAndCatalogRows()
                    if (_activeHubAddon.value?.id == updated.id) {
                        openAddonHub(updated)
                    }
                }
                .onFailure { err ->
                    emitToast("Error actualizando configuración: ${err.message}")
                }
            _isInstallingAddon.value = false
        }
    }

    fun moveVodAddonOrder(addonRowId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            repo.moveVodAddonOrder(addonRowId, moveUp)
            refreshAllAddonAndCatalogRows()
        }
    }

    private suspend fun refreshAllAddonAndCatalogRows() {
        moviesFullCatalogLoaded = false
        seriesFullCatalogLoaded = false
        val activeAddons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())
        // v1.2.4: rebuild ALL Inicio slots instantly, mark them stale and refresh ONLY the rows currently on screen
        repo.vodEngine.clearHomeCatalogRowMemoryCache()
        homeRowJobs.values.forEach { it.cancel() }
        homeRowJobs.clear()
        val slots = rebuildHomeCatalogSlots(activeAddons)
        _homeCatalogRowStates.value = _homeCatalogRowStates.value.mapValues { (_, st) ->
            st.copy(fetchedAtMs = 0L, isLoading = false, failed = false)
        }
        slots.filter { it.key in homeComposedRowKeys }.forEach { loadHomeSlotIfNeeded(it, force = true) }
        ensureActiveTabDataLoaded(_currentDestination.value, _cineProSubTab.value)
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
        val curSettings = runCatching { repo.settingsRepo.settingsFlow.first() }.getOrDefault(AppSettingsState())
        val addons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())
        val rows = runCatching {
            repo.vodEngine.loadCatalogRows(
                mediaType = mediaType,
                tmdbApiKey = curSettings.tmdbApiKey,
                enabledAddons = addons,
                hideBaseCatalog = curSettings.hideBaseCatalog,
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

    // --- VOD Detail Screen Modal, Universal IDs, Auto Synopsis Translation & Stream Assistant ---

    fun openVodCatalogItem(
        card: VodCatalogCardItem,
        preferredSeasonEpisode: Pair<Int, Int>? = null,
        forceAutoPlayBestAi: Boolean = false
    ) {
        vodMetaJob?.cancel()
        vodStreamsJob?.cancel()
        val s = settings.value
        val autoPlayTarget = forceAutoPlayBestAi || s.autoPlayBestUrlAi
        val cachedMeta = repo.vodEngine.getCachedDetailedMeta(card, s.tmdbApiKey)
        val initialMeta = cachedMeta ?: repo.vodEngine.buildInstantSeedMeta(card)

        // 0 ms Immediate Render: populate _activeVodDetail immediately from LRU cache or card seed
        _activeVodDetail.value = initialMeta
        _isLoadingVodMeta.value = (cachedMeta == null)
        _selectedVodEpisode.value = null
        _activeVodStreams.value = emptyList()
        _aiStreamExplanation.value = ""
        _isLoadingVodStreams.value = false

        fun chooseInitialSeriesEpisode(meta: VodDetailedMeta): VodEpisodeInfo? {
            if (meta.episodes.isEmpty()) return null
            val wpMap = watchProgressMap.value
            return when {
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
        }

        // If full metadata is already in the 10-min LRU cache, start stream lookup (or cached stream hit) in 0 ms
        if (cachedMeta != null) {
            if (cachedMeta.mediaType == MediaType.SERIES && cachedMeta.episodes.isNotEmpty()) {
                val chosenEp = chooseInitialSeriesEpisode(cachedMeta)
                _selectedVodEpisode.value = chosenEp
                if (chosenEp != null) {
                    loadVodStreamsForTarget(
                        mediaType = MediaType.SERIES,
                        targetId = chosenEp.episodeId,
                        rawCatalogType = cachedMeta.rawCatalogType,
                        sourceAddonId = cachedMeta.sourceAddonId,
                        allowAutoPlayAi = autoPlayTarget
                    )
                }
            } else {
                loadVodStreamsForTarget(
                    mediaType = cachedMeta.mediaType,
                    targetId = cachedMeta.imdbId,
                    rawCatalogType = cachedMeta.rawCatalogType,
                    sourceAddonId = cachedMeta.sourceAddonId,
                    allowAutoPlayAi = autoPlayTarget
                )
            }
            return
        }

        // For movies with a known universal stream ID (e.g., tt...), launch parallel addon stream queries at 0 ms!
        val fastInitialMovieStreamTargetId = if (card.mediaType != MediaType.SERIES) {
            card.imdbId.takeIf { it.startsWith("tt") }
                ?: card.primaryMetaId.takeIf { it.isNotBlank() && !it.startsWith("tmdb:") }
                ?: ""
        } else {
            ""
        }
        if (fastInitialMovieStreamTargetId.isNotBlank()) {
            loadVodStreamsForTarget(
                mediaType = card.mediaType,
                targetId = fastInitialMovieStreamTargetId,
                rawCatalogType = card.rawCatalogType,
                sourceAddonId = card.sourceAddonId,
                allowAutoPlayAi = autoPlayTarget
            )
        }

        vodMetaJob = viewModelScope.launch {
            val enabledAddons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())
            repo.vodEngine.fetchDetailedMeta(card, s.tmdbApiKey, enabledAddons)
                .onSuccess { meta ->
                    _activeVodDetail.value = meta
                    _isLoadingVodMeta.value = false

                    // Auto-translate English synopsis in background and cache locally by item ID
                    if (meta.synopsis.isNotBlank()) {
                        launch {
                            val (esSyn, wasTranslated) = repo.getOrTranslateSynopsisEs(
                                itemId = meta.imdbId,
                                title = meta.title,
                                rawSynopsis = meta.synopsis,
                                apiKey = s.groqApiKey,
                                autoTranslateEnabled = s.isSynopsisTranslateReady
                            )
                            if (wasTranslated && _activeVodDetail.value?.imdbId == meta.imdbId) {
                                _activeVodDetail.value = _activeVodDetail.value?.copy(
                                    synopsis = esSyn,
                                    isSynopsisAiTranslated = true
                                )
                            }
                        }
                    }

                    if (meta.mediaType == MediaType.SERIES && meta.episodes.isNotEmpty()) {
                        val chosenEp = chooseInitialSeriesEpisode(meta)
                        _selectedVodEpisode.value = chosenEp
                        if (chosenEp != null) {
                            loadVodStreamsForTarget(
                                mediaType = MediaType.SERIES,
                                targetId = chosenEp.episodeId,
                                rawCatalogType = meta.rawCatalogType,
                                sourceAddonId = meta.sourceAddonId,
                                allowAutoPlayAi = autoPlayTarget
                            )
                        }
                    } else if (fastInitialMovieStreamTargetId.isBlank() || meta.imdbId != fastInitialMovieStreamTargetId) {
                        loadVodStreamsForTarget(
                            mediaType = meta.mediaType,
                            targetId = meta.imdbId,
                            rawCatalogType = meta.rawCatalogType,
                            sourceAddonId = meta.sourceAddonId,
                            allowAutoPlayAi = autoPlayTarget
                        )
                    }
                }
                .onFailure {
                    // Keep the instant seed metadata on screen so navigation and already-running streams still work!
                    _isLoadingVodMeta.value = false
                }
        }
    }

    fun selectVodEpisode(ep: VodEpisodeInfo) {
        val meta = _activeVodDetail.value
        _selectedVodEpisode.value = ep
        _aiStreamExplanation.value = ""
        loadVodStreamsForTarget(
            mediaType = MediaType.SERIES,
            targetId = ep.episodeId,
            rawCatalogType = meta?.rawCatalogType.orEmpty(),
            sourceAddonId = meta?.sourceAddonId ?: 0L,
            allowAutoPlayAi = settings.value.autoPlayBestUrlAi
        )
    }

    fun refreshActiveVodStreams() {
        val meta = _activeVodDetail.value ?: return
        val targetId = if (meta.mediaType == MediaType.SERIES && meta.episodes.isNotEmpty()) {
            _selectedVodEpisode.value?.episodeId ?: return
        } else {
            meta.imdbId
        }
        _aiStreamExplanation.value = ""
        loadVodStreamsForTarget(
            mediaType = meta.mediaType,
            targetId = targetId,
            rawCatalogType = meta.rawCatalogType,
            sourceAddonId = meta.sourceAddonId,
            allowAutoPlayAi = false,
            forceRefresh = true
        )
    }

    private fun loadVodStreamsForTarget(
        mediaType: MediaType,
        targetId: String,
        rawCatalogType: String = "",
        sourceAddonId: Long = 0L,
        allowAutoPlayAi: Boolean = false,
        forceRefresh: Boolean = false
    ) {
        vodStreamsJob?.cancel()
        if (targetId.isBlank()) {
            _activeVodStreams.value = emptyList()
            _isLoadingVodStreams.value = false
            return
        }
        vodStreamsJob = viewModelScope.launch {
            val enabledAddons = repo.dao.getEnabledVodAddons()
            if (enabledAddons.none { it.supportsStream }) {
                _activeVodStreams.value = emptyList()
                _isLoadingVodStreams.value = false
                return@launch
            }
            val directOnly = settings.value.directHttpOnlyAddons
            if (!forceRefresh) {
                val cachedStreams = repo.vodEngine.getCachedStreams(mediaType, targetId, directOnly, enabledAddons)
                if (!cachedStreams.isNullOrEmpty()) {
                    _activeVodStreams.value = cachedStreams
                    _isLoadingVodStreams.value = false
                    if (allowAutoPlayAi && _activeVodDetail.value != null && _activePlayback.value == null) {
                        val hasPlayable = cachedStreams.any {
                            !it.requiresExternalApp && !it.isYouTube && (it.directUrl.isNotBlank() || it.isTorrent)
                        }
                        if (hasPlayable) {
                            emitToast("⚡ Auto-Play 1-Clic IA: reproduciendo #1 Mejor URL anti-RAM (cambia en Fuentes)")
                            selectAndPlayBestVodUrlForTv(playImmediately = true)
                        }
                    }
                    return@launch
                }
            }
            _activeVodStreams.value = emptyList()
            _isLoadingVodStreams.value = true
            runCatching {
                repo.vodEngine.observeStreamsForTargetFlow(
                    enabledAddons = enabledAddons,
                    mediaType = mediaType,
                    targetId = targetId,
                    rawCatalogType = rawCatalogType,
                    sourceAddonId = sourceAddonId,
                    directHttpOnly = directOnly,
                    forceRefresh = forceRefresh
                ).collect { progressiveSnapshot ->
                    _activeVodStreams.value = progressiveSnapshot
                }
            }
            _isLoadingVodStreams.value = false
            if (allowAutoPlayAi && _activeVodDetail.value != null && _activePlayback.value == null) {
                val hasPlayable = _activeVodStreams.value.any {
                    !it.requiresExternalApp && !it.isYouTube && (it.directUrl.isNotBlank() || it.isTorrent)
                }
                if (hasPlayable) {
                    emitToast("⚡ Auto-Play 1-Clic IA: reproduciendo #1 Mejor URL anti-RAM (cambia en Fuentes)")
                    selectAndPlayBestVodUrlForTv(playImmediately = true)
                }
            }
        }
    }

    fun askAiBestStreamForCurrent() {
        val s = settings.value
        val currentStreams = _activeVodStreams.value
        if (!s.isStreamAssistantReady || currentStreams.isEmpty()) return
        _isAskingStreamAssistant.value = true
        viewModelScope.launch {
            val ramMb = SystemStorageAndMonitorHelper.getDeviceTotalRamMb(getApplication())
            val isTv = s.deviceUiMode == DeviceUiMode.TV
            repo.groqAiService.pickBestStreamForDevice(
                apiKey = s.groqApiKey,
                model = s.groqModel,
                streams = currentStreams,
                deviceRamMb = ramMb,
                isTvDevice = isTv,
                bufferProfileLabel = s.bufferProfile.shortLabel
            ).onSuccess { advice ->
                val chosenIdx = advice.recommendedIndex.coerceIn(0, currentStreams.lastIndex)
                val chosenStream = currentStreams[chosenIdx].copy(isAiRecommended = true)
                val reordered = buildList {
                    add(chosenStream)
                    currentStreams.forEachIndexed { i, item ->
                        if (i != chosenIdx) add(item.copy(isAiRecommended = false))
                    }
                }
                _activeVodStreams.value = reordered
                _aiStreamExplanation.value = advice.explanation
            }.onFailure { err ->
                emitToast(err.message ?: "Error al analizar fuentes con IA")
            }
            _isAskingStreamAssistant.value = false
        }
    }

    fun openWhatIsItAboutForActive() {
        val meta = _activeVodDetail.value ?: return
        val s = settings.value
        _showWhatIsItAboutDialog.value = true
        _whatIsItAboutError.value = ""
        if (!s.isGroqReady) {
            val localTags = meta.genres.split(',', '•', '/')
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .take(4)
                .ifEmpty { listOf(meta.mediaType.label, meta.year.ifBlank { "Destacado" }) }
            val cleanPremise = meta.synopsis.takeIf { it.isNotBlank() }
                ?: "Título destacado de ${meta.mediaType.label} (${meta.year.ifBlank { "Catálogo" }}). Activa tu API Key gratuita de Groq en Ajustes para resúmenes generativos personalizados."
            _isLoadingWhatIsItAbout.value = false
            _whatIsItAboutInfo.value = AiWhatIsItAboutInfo(
                title = meta.title,
                premise = cleanPremise,
                toneTags = localTags,
                similarTitles = emptyList()
            )
            return
        }
        _isLoadingWhatIsItAbout.value = true
        _whatIsItAboutInfo.value = null
        viewModelScope.launch {
            repo.groqAiService.explainWhatIsItAbout(
                apiKey = s.groqApiKey,
                model = s.groqModel,
                title = meta.title,
                year = meta.year,
                mediaType = meta.mediaType,
                genres = meta.genres,
                synopsis = meta.synopsis
            ).onSuccess { info ->
                _whatIsItAboutInfo.value = info
            }.onFailure { err ->
                _whatIsItAboutError.value = err.message ?: "No se pudo consultar a Groq AI"
            }
            _isLoadingWhatIsItAbout.value = false
        }
    }

    fun closeWhatIsItAboutDialog() {
        _showWhatIsItAboutDialog.value = false
    }

    fun openSimilarSuggestionFromAi(sug: AiSemanticTitleSuggestion) {
        _showWhatIsItAboutDialog.value = false
        viewModelScope.launch {
            val s = settings.value
            val addons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())
            val card = resolveSemanticSuggestionToCard(sug, s.tmdbApiKey, addons, s.hideBaseCatalog)
            if (card != null) {
                openVodCatalogItem(card)
            } else {
                emitToast("Buscando \"${sug.title}\" en el catálogo...")
                closeVodDetail()
                _currentDestination.value = AppDestination.HOME
                _searchQuery.value = sug.title
            }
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
        _aiStreamExplanation.value = ""
    }

    fun navigateToVodAddonSettings() {
        if (blockedByKidsMode("Ajustes")) return
        closeVodDetail()
        closeAddonHub()
        _settingsHubSubTab.value = SettingsHubSubTab.STREMIO_ADDONS
        _currentDestination.value = AppDestination.SETTINGS
        _focusAddonsInSettingsTick.value += 1
    }

    fun toggleActiveVodWatchlist() {
        val meta = _activeVodDetail.value ?: return
        viewModelScope.launch {
            val added = repo.toggleVodWatchlist(
                VodWatchlistEntity(
                    imdbId = meta.imdbId,
                    rawType = meta.rawCatalogType,
                    sourceAddonId = meta.sourceAddonId,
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
                    rawType = meta.rawCatalogType,
                    sourceAddonId = meta.sourceAddonId,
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

    private fun chooseBestPlayableStream(
        streams: List<VodAddonStream>,
        preferredAddon: String
    ): VodAddonStream? {
        val playable = streams.filter {
            !it.requiresExternalApp && !it.isYouTube && (it.directUrl.isNotBlank() || it.isTorrent)
        }
        if (playable.isEmpty()) return null
        if (preferredAddon.isNotBlank()) {
            playable.firstOrNull { it.addonName == preferredAddon && (it.sizeGb ?: 0.0) <= 15.0 }
                ?.let { return it }
        }
        return playable.first()
    }

    fun dismissLowStoragePrompt() {
        _lowStorageTorrentPrompt.value = null
    }

    fun confirmLowStorageProceedTorrent() {
        val prompt = _lowStorageTorrentPrompt.value ?: return
        _lowStorageTorrentPrompt.value = null
        playVodStream(prompt.pendingStream, forceFromStart = prompt.forceFromStart, bypassLowStorageCheck = true)
    }

    fun switchLowStorageToDirectAlternative() {
        val prompt = _lowStorageTorrentPrompt.value ?: return
        val alt = prompt.directAlternative ?: return
        _lowStorageTorrentPrompt.value = null
        playVodStream(alt, forceFromStart = prompt.forceFromStart, bypassLowStorageCheck = true)
    }

    fun playVodStream(
        stream: VodAddonStream,
        forceFromStart: Boolean = false,
        bypassLowStorageCheck: Boolean = false
    ) {
        val meta = _activeVodDetail.value ?: return
        val ep = _selectedVodEpisode.value
        val canPlayTorrent = stream.isTorrent &&
            (stream.infoHash.isNotBlank() || stream.externalOrMagnetUri.startsWith("magnet:", ignoreCase = true))
        val canPlayDirect = stream.directUrl.isNotBlank()

        if (!canPlayDirect && !canPlayTorrent) {
            emitToast("Esta fuente se abre en reproductor externo")
            return
        }

        viewModelScope.launch {
            // Storage Guard (< 500 MB free check + automatic cache cleanup) before starting P2P Torrent
            if (canPlayTorrent && !bypassLowStorageCheck) {
                val (isSafe, freeMb) = SystemStorageAndMonitorHelper.checkAndPrepareStorageForTorrent(
                    context = getApplication(),
                    torrentEngine = repo.torrentEngine
                )
                if (!isSafe) {
                    val directAlt = _activeVodStreams.value.firstOrNull {
                        !it.isTorrent && !it.requiresExternalApp && !it.isYouTube && it.directUrl.isNotBlank()
                    }
                    _lowStorageTorrentPrompt.value = LowStorageTorrentPrompt(
                        freeDiskMb = freeMb,
                        pendingStream = stream,
                        forceFromStart = forceFromStart,
                        directAlternative = directAlt
                    )
                    return@launch
                }
            }

            val playableQueue = _activeVodStreams.value.filter {
                !it.requiresExternalApp && !it.isYouTube && (it.directUrl.isNotBlank() || it.isTorrent)
            }
            val queueIdx = playableQueue.indexOfFirst {
                it.addonName == stream.addonName &&
                    it.directUrl == stream.directUrl &&
                    it.externalOrMagnetUri == stream.externalOrMagnetUri &&
                    it.fileIdx == stream.fileIdx
            }.coerceAtLeast(0)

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

            val extSubs = safeFetchSubtitles(
                timeoutMs = 4_200L,
                mediaType = meta.mediaType,
                targetId = streamKey,
                videoHash = stream.videoHash,
                rawCatalogType = meta.rawCatalogType,
                sourceAddonId = meta.sourceAddonId
            )

            val uaFromHeaders = stream.requestHeaders.entries
                .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                ?.value
                ?.takeIf { it.isNotBlank() }
                ?: UserAgentPreset.DEFAULT.agentString

            val rawTorrentInput = stream.externalOrMagnetUri.ifBlank { stream.infoHash }
            val enrichedMagnet = if (canPlayTorrent) {
                TorrentStreamEngine.buildEnrichedMagnetUri(
                    magnetOrInfoHash = rawTorrentInput,
                    extraTrackers = stream.trackerSources,
                    embedFileIdx = stream.fileIdx
                )
            } else ""

            if (canPlayTorrent) {
                repo.torrentEngine.startStream(
                    magnetOrInfoHash = rawTorrentInput,
                    extraTrackers = stream.trackerSources,
                    requestedFileIdx = stream.fileIdx,
                    maxPeers = settings.value.torrentMaxPeers,
                    maxCacheMb = settings.value.torrentMaxCacheMb
                )
            } else {
                repo.torrentEngine.stopStream(cleanFiles = true)
            }

            val req = PlaybackRequest(
                streamKey = streamKey,
                imdbId = meta.imdbId,
                rawCatalogType = meta.rawCatalogType,
                sourceAddonId = meta.sourceAddonId,
                title = if (ep != null) "${meta.title} • S${ep.season}E${ep.episode}" else meta.title,
                subtitle = if (ep != null) {
                    ep.title.ifBlank { "Temporada ${ep.season} • Episodio ${ep.episode}" }
                } else {
                    listOfNotNull(
                        meta.year.takeIf { it.isNotBlank() },
                        meta.genres.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                },
                streamUrl = if (canPlayTorrent) enrichedMagnet else stream.directUrl,
                isTorrentStream = canPlayTorrent,
                torrentMagnetOrHash = enrichedMagnet,
                torrentFileIdx = stream.fileIdx,
                torrentTrackers = stream.trackerSources,
                streamQueue = playableQueue,
                activeStreamIndex = queueIdx,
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
            closeAddonHub()
            _activePlayback.value = req
        }
    }

    /**
     * Quick jump to "Probar siguiente fuente" directly from ProPlayerScreen when a stream fails or stalls >8s.
     */
    fun tryNextStreamInActivePlayer() {
        val curReq = _activePlayback.value ?: return
        // v1.4.0: Multi-signal channels record failed/stalled URLs in the 6h Smart Signal Doctor cache and fail over silently.
        if (curReq.isMultiSignalLive) {
            recordMultiBlockDeadUrl(curReq.streamUrl)
            val nextSignal = ColombiaTvEngine.switchToNextSignal(curReq)
            if (nextSignal == null) {
                emitToast("Ninguna señal de ${curReq.title} responde ahora. Prueba otro canal o \"Actualizar señales\".")
            } else {
                _activePlayback.value = nextSignal
            }
            return
        }
        val nextIdx = curReq.activeStreamIndex + 1
        if (nextIdx !in curReq.streamQueue.indices) {
            emitToast("No hay más fuentes alternativas en la cola")
            return
        }
        val nextStream = curReq.streamQueue[nextIdx]
        emitToast("Probando fuente ${nextIdx + 1}/${curReq.streamQueue.size}: ${nextStream.addonName} (${nextStream.qualityBadge})")

        viewModelScope.launch {
            val isTor = nextStream.isTorrent &&
                (nextStream.infoHash.isNotBlank() || nextStream.externalOrMagnetUri.startsWith("magnet:", true))
            val rawTor = nextStream.externalOrMagnetUri.ifBlank { nextStream.infoHash }
            val enrichedMagnet = if (isTor) {
                TorrentStreamEngine.buildEnrichedMagnetUri(rawTor, nextStream.trackerSources, embedFileIdx = nextStream.fileIdx)
            } else ""

            if (isTor) {
                repo.torrentEngine.startStream(
                    magnetOrInfoHash = rawTor,
                    extraTrackers = nextStream.trackerSources,
                    requestedFileIdx = nextStream.fileIdx,
                    maxPeers = settings.value.torrentMaxPeers,
                    maxCacheMb = settings.value.torrentMaxCacheMb
                )
            } else {
                repo.torrentEngine.stopStream(cleanFiles = true)
            }

            val uaFromHeaders = nextStream.requestHeaders.entries
                .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                ?.value
                ?.takeIf { it.isNotBlank() }
                ?: UserAgentPreset.DEFAULT.agentString

            val resumePos = watchProgressMap.value[curReq.streamKey]?.positionMs ?: curReq.startPositionMs
            _activePlayback.value = curReq.copy(
                streamUrl = if (isTor) enrichedMagnet else nextStream.directUrl,
                isTorrentStream = isTor,
                torrentMagnetOrHash = enrichedMagnet,
                torrentFileIdx = nextStream.fileIdx,
                torrentTrackers = nextStream.trackerSources,
                activeStreamIndex = nextIdx,
                addonName = nextStream.addonName,
                userAgent = uaFromHeaders,
                extraHeaders = nextStream.requestHeaders,
                startPositionMs = resumePos
            )
        }
    }

    suspend fun translateSubtitleTrackToSpanish(
        track: ExternalSubtitleTrack,
        currentPositionMs: Long = 0L,
        onFirstWindowReady: (ExternalSubtitleTrack) -> Unit = {},
        onProgress: (Int, Int) -> Unit
    ): Result<ExternalSubtitleTrack> {
        val s = settings.value
        val subsCacheDir = File(getApplication<Application>().cacheDir, "subs_es")
        return repo.groqAiService.translateSubtitleProgressivelyToSpanish(
            apiKey = s.groqApiKey,
            subtitleUrl = track.url,
            cacheSubDir = subsCacheDir,
            currentPositionMs = currentPositionMs,
            onFirstWindowReady = { firstFile ->
                onFirstWindowReady(
                    ExternalSubtitleTrack(
                        id = "ai_es_${firstFile.nameWithoutExtension}",
                        url = Uri.fromFile(firstFile).toString(),
                        language = "es-419",
                        label = "Español Latino (IA 🌐)"
                    )
                )
            },
            onBatchProgress = onProgress
        ).map { translatedFile ->
            ExternalSubtitleTrack(
                id = "ai_es_${translatedFile.nameWithoutExtension}",
                url = Uri.fromFile(translatedFile).toString(),
                language = "es-419",
                label = "Español Latino (IA 🌐)"
            )
        }
    }

    fun explainErrorWithAi(contextTitle: String, rawTechnicalError: String) {
        val s = settings.value
        if (!s.isGroqReady) return
        _aiErrorExplanationTitle.value = "Diagnóstico IA — $contextTitle"
        _aiErrorExplanationText.value = ""
        _isLoadingAiErrorExplanation.value = true
        viewModelScope.launch {
            repo.groqAiService.explainTechnicalError(
                apiKey = s.groqApiKey,
                model = s.groqModel,
                contextTitle = contextTitle,
                rawTechnicalError = rawTechnicalError
            ).onSuccess { text ->
                _aiErrorExplanationText.value = text
            }.onFailure { err ->
                _aiErrorExplanationText.value = err.message ?: "No se pudo consultar la explicación en Groq."
            }
            _isLoadingAiErrorExplanation.value = false
        }
    }

    fun dismissAiErrorExplanation() {
        _aiErrorExplanationTitle.value = null
        _aiErrorExplanationText.value = ""
        _isLoadingAiErrorExplanation.value = false
    }

    fun resumeCurrentVodDetail(forceFromStart: Boolean) {
        val meta = _activeVodDetail.value ?: return
        val ep = _selectedVodEpisode.value
        val targetKey = if (meta.mediaType == MediaType.SERIES && ep != null) ep.episodeId else meta.imdbId
        val saved = watchProgressMap.value[targetKey]

        val preferredAddon = saved?.addonName.orEmpty()
        val chosenStream = chooseBestPlayableStream(_activeVodStreams.value, preferredAddon)

        if (chosenStream != null) {
            playVodStream(chosenStream, forceFromStart = forceFromStart)
            return
        }

        if (saved != null && saved.streamUrl.isNotBlank()) {
            viewModelScope.launch {
                val nextEp = if (meta.mediaType == MediaType.SERIES && ep != null) {
                    findNextVodEpisode(meta.episodes, ep)
                } else null
                val extSubs = safeFetchSubtitles(
                    timeoutMs = 3_800L,
                    mediaType = meta.mediaType,
                    targetId = targetKey,
                    rawCatalogType = meta.rawCatalogType,
                    sourceAddonId = meta.sourceAddonId
                )
                val headers = VodCatalogAddonEngine.jsonStringToHeaders(saved.headersJson)
                val isMagnet = saved.streamUrl.startsWith("magnet:", ignoreCase = true)
                val embeddedIdx = if (isMagnet) TorrentStreamEngine.extractEmbeddedFileIdx(saved.streamUrl) else null
                if (isMagnet) {
                    repo.torrentEngine.startStream(
                        magnetOrInfoHash = saved.streamUrl,
                        requestedFileIdx = embeddedIdx,
                        maxPeers = settings.value.torrentMaxPeers
                    )
                } else {
                    repo.torrentEngine.stopStream(cleanFiles = true)
                }

                val req = PlaybackRequest(
                    streamKey = targetKey,
                    imdbId = meta.imdbId,
                    rawCatalogType = meta.rawCatalogType,
                    sourceAddonId = meta.sourceAddonId,
                    title = saved.title.ifBlank { meta.title },
                    subtitle = saved.subtitle,
                    streamUrl = saved.streamUrl,
                    isTorrentStream = isMagnet,
                    torrentMagnetOrHash = if (isMagnet) saved.streamUrl else "",
                    torrentFileIdx = embeddedIdx,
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

    // ------------------------------------------------------------------------------------------
    // v1.3.0 — Smart next-episode pre-search: at 2 min remaining the Selector IA (anti-RAM) evaluates the
    // next episode's streams on Dispatchers.IO, so "Siguiente Episodio" starts almost instantly.
    // The torrent engine is NEVER started while prefetching (zero impact on the current video / RAM).
    // ------------------------------------------------------------------------------------------
    private data class PrefetchedNextEpisode(
        val episodeId: String,
        val streams: List<VodAddonStream>,
        val chosen: VodAddonStream,
        val extSubs: List<ExternalSubtitleTrack>,
        val atMs: Long
    )

    private val nextEpisodePrefetch = java.util.concurrent.ConcurrentHashMap<String, PrefetchedNextEpisode>()
    private var nextEpisodePrefetchJob: Job? = null
    private val _prefetchedNextEpisodeId = MutableStateFlow("")
    val prefetchedNextEpisodeId: StateFlow<String> = _prefetchedNextEpisodeId.asStateFlow()

    fun prefetchNextVodEpisode(meta: VodDetailedMeta, nextEp: VodEpisodeInfo) {
        val now = System.currentTimeMillis()
        val cached = nextEpisodePrefetch[nextEp.episodeId]
        if (cached != null && now - cached.atMs < NEXT_EPISODE_PREFETCH_TTL_MS) return
        if (nextEpisodePrefetchJob?.isActive == true) return
        nextEpisodePrefetchJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val enabledAddons = repo.dao.getEnabledVodAddons()
                val streams = withTimeoutOrNull(12_000L) {
                    repo.vodEngine.fetchStreamsForTarget(
                        enabledAddons = enabledAddons,
                        mediaType = MediaType.SERIES,
                        targetId = nextEp.episodeId,
                        rawCatalogType = meta.rawCatalogType,
                        sourceAddonId = meta.sourceAddonId
                    )
                }.orEmpty()
                val playable = streams.filter {
                    !it.requiresExternalApp && !it.isYouTube && (it.directUrl.isNotBlank() || it.isTorrent)
                }
                if (playable.isEmpty()) return@launch
                val appCtx = getApplication<Application>()
                val isTv = settings.value.deviceUiMode == DeviceUiMode.TV || ZuekoApplication.isTvOrLowRamDevice(appCtx)
                val health = BestUrlSelectorEngine.readDeviceHealthTelemetry(appCtx)
                val safe = playable.filter { !BestUrlSelectorEngine.isTorrentOversizedForTv(it, health) }.ifEmpty { playable }
                val selection = BestUrlSelectorEngine.analyzeVodStreamsLiveForTv(safe, isTv, repo.httpClient, health)
                val chosen = safe.getOrNull(selection?.bestIndex ?: 0) ?: safe.first()
                val extSubs = withTimeoutOrNull(3_800L) {
                    repo.vodEngine.fetchSubtitlesForTarget(
                        enabledAddons = enabledAddons,
                        mediaType = MediaType.SERIES,
                        targetId = nextEp.episodeId,
                        videoHash = chosen.videoHash,
                        rawCatalogType = meta.rawCatalogType,
                        sourceAddonId = meta.sourceAddonId
                    )
                }.orEmpty()
                nextEpisodePrefetch.clear()
                nextEpisodePrefetch[nextEp.episodeId] = PrefetchedNextEpisode(
                    episodeId = nextEp.episodeId,
                    streams = streams,
                    chosen = chosen,
                    extSubs = extSubs,
                    atMs = System.currentTimeMillis()
                )
                _prefetchedNextEpisodeId.value = nextEp.episodeId
            }
        }
    }

    private fun takePrefetchedNextEpisode(episodeId: String): PrefetchedNextEpisode? {
        val hit = nextEpisodePrefetch.remove(episodeId) ?: return null
        if (_prefetchedNextEpisodeId.value == episodeId) _prefetchedNextEpisodeId.value = ""
        return hit.takeIf { System.currentTimeMillis() - it.atMs < NEXT_EPISODE_PREFETCH_TTL_MS }
    }

    fun playNextVodEpisodeFromPlayer(meta: VodDetailedMeta, nextEp: VodEpisodeInfo) {
        val preferredAddon = _activePlayback.value?.addonName.orEmpty()
        val prefetched = takePrefetchedNextEpisode(nextEp.episodeId)
        if (prefetched == null) emitToast("Cargando S${nextEp.season}E${nextEp.episode}...")
        viewModelScope.launch {
            val enabledAddons = repo.dao.getEnabledVodAddons()
            val streams = prefetched?.streams ?: runCatching {
                repo.vodEngine.fetchStreamsForTarget(
                    enabledAddons = enabledAddons,
                    mediaType = MediaType.SERIES,
                    targetId = nextEp.episodeId,
                    rawCatalogType = meta.rawCatalogType,
                    sourceAddonId = meta.sourceAddonId
                )
            }.getOrDefault(emptyList())

            val playableQueue = streams.filter {
                !it.requiresExternalApp && !it.isYouTube && (it.directUrl.isNotBlank() || it.isTorrent)
            }
            val chosen = prefetched?.chosen?.takeIf { it in playableQueue }
                ?: chooseBestPlayableStream(playableQueue, preferredAddon)

            if (chosen != null) {
                val queueIdx = playableQueue.indexOf(chosen).coerceAtLeast(0)
                val extSubs = prefetched?.extSubs ?: safeFetchSubtitles(
                    timeoutMs = 3_800L,
                    mediaType = MediaType.SERIES,
                    targetId = nextEp.episodeId,
                    videoHash = chosen.videoHash,
                    rawCatalogType = meta.rawCatalogType,
                    sourceAddonId = meta.sourceAddonId
                )
                val followingEp = findNextVodEpisode(meta.episodes, nextEp)
                val uaFromHeaders = chosen.requestHeaders.entries
                    .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                    ?.value
                    ?.takeIf { it.isNotBlank() }
                    ?: UserAgentPreset.DEFAULT.agentString

                val isTor = chosen.isTorrent
                val rawTor = chosen.externalOrMagnetUri.ifBlank { chosen.infoHash }
                val enrichedMagnet = if (isTor) {
                    TorrentStreamEngine.buildEnrichedMagnetUri(rawTor, chosen.trackerSources, embedFileIdx = chosen.fileIdx)
                } else ""

                if (isTor) {
                    repo.torrentEngine.startStream(
                        magnetOrInfoHash = rawTor,
                        extraTrackers = chosen.trackerSources,
                        requestedFileIdx = chosen.fileIdx,
                        maxPeers = settings.value.torrentMaxPeers
                    )
                } else {
                    repo.torrentEngine.stopStream(cleanFiles = true)
                }

                _activePlayback.value = PlaybackRequest(
                    streamKey = nextEp.episodeId,
                    imdbId = meta.imdbId,
                    rawCatalogType = meta.rawCatalogType,
                    sourceAddonId = meta.sourceAddonId,
                    title = "${meta.title} • S${nextEp.season}E${nextEp.episode}",
                    subtitle = nextEp.title.ifBlank { "Temporada ${nextEp.season} • Episodio ${nextEp.episode}" },
                    streamUrl = if (isTor) enrichedMagnet else chosen.directUrl,
                    isTorrentStream = isTor,
                    torrentMagnetOrHash = enrichedMagnet,
                    torrentFileIdx = chosen.fileIdx,
                    torrentTrackers = chosen.trackerSources,
                    streamQueue = playableQueue,
                    activeStreamIndex = queueIdx,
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
                repo.torrentEngine.stopStream(cleanFiles = true)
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

    // --- VOD Add-ons Management, Diagnostics & TMDB Key ---
    fun installVodAddon(rawManifestUrl: String) {
        viewModelScope.launch {
            _isInstallingAddon.value = true
            repo.installVodAddon(rawManifestUrl)
                .onSuccess { addon ->
                    emitToast("Extensión VOD instalada: ${addon.name}")
                    refreshAllAddonAndCatalogRows()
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
            emitToast(if (enabled) "Add-on activado — actualizando Inicio y cartelera" else "Add-on ocultado de Inicio y cartelera")
            refreshAllAddonAndCatalogRows()
        }
    }

    fun deleteVodAddon(addonRowId: Long) {
        if (blockedByKidsMode("eliminar complementos")) return
        viewModelScope.launch {
            repo.removeVodAddon(addonRowId)
            _addonDiagnostics.value = _addonDiagnostics.value - addonRowId
            emitToast("Add-on eliminado")
            refreshAllAddonAndCatalogRows()
        }
    }

    fun testVodAddon(addon: VodAddonEntity) {
        viewModelScope.launch {
            _testingAddonId.value = addon.id
            val diag = runCatching { repo.testAndRefreshVodAddon(addon) }
                .getOrElse { err ->
                    AddonDiagnosticResult(
                        addonId = addon.id,
                        isOk = false,
                        summary = "Error al probar: ${err.message ?: "fallo de red"}",
                        rawError = err.message.orEmpty()
                    )
                }
            _addonDiagnostics.value = _addonDiagnostics.value + (addon.id to diag)
            _testingAddonId.value = null
            refreshAllAddonAndCatalogRows()
            emitToast(diag.summary)
        }
    }

    fun setHideBaseCatalog(hide: Boolean) {
        viewModelScope.launch {
            repo.settingsRepo.setHideBaseCatalog(hide)
            repo.vodEngine.clearCatalogCache()
            emitToast(
                if (hide) "Catálogo base oculto (mostrando solo Add-ons)"
                else "Catálogo base (Cinemeta / TMDB) visible"
            )
            loadVodCatalogInternal(MediaType.MOVIE, forceRefresh = true)
            loadVodCatalogInternal(MediaType.SERIES, forceRefresh = true)
        }
    }

    fun saveTmdbApiKey(apiKey: String) {
        viewModelScope.launch {
            repo.settingsRepo.setTmdbApiKey(apiKey)
            repo.vodEngine.clearCatalogCache()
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

    // --- Playback Orchestration (M3U + Universal VOD + Native Torrent + Resume + Next-Up) ---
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
            repo.torrentEngine.stopStream(cleanFiles = true)
            val savedEntry = watchProgressMap.value[item.streamKey]
            val savedPos = if (forceFromStart || savedEntry == null || savedEntry.isCompleted) {
                0L
            } else {
                savedEntry.positionMs
            }

            val epgSnapshot = epgMap.value
            fun resolveCurrentEpgTitle(ch: MediaItemEntity): String = runCatching {
                val key = ch.epgChannelId.ifBlank { ch.cleanTitle }.lowercase()
                (epgSnapshot[key] ?: epgSnapshot[ch.title.lowercase()])?.current?.title.orEmpty()
            }.getOrDefault("")

            val liveQueue = if (item.mediaType == MediaType.LIVE) {
                val currentSamePlaylist = liveChannels.value.filter { it.sourceId == item.sourceId }
                val baseList = if (currentSamePlaylist.any { it.streamKey == item.streamKey } && currentSamePlaylist.size >= 2) {
                    currentSamePlaylist
                } else {
                    runCatching { repo.observeLiveChannelsForPlaylist(item.sourceId).first() }
                        .getOrDefault(currentSamePlaylist)
                }
                KidsModeFilter.filterMediaItems(baseList, isKidsProfile.value).distinctBy { it.streamKey }.take(300).mapIndexed { idx, ch ->
                    PlaybackRequest(
                        streamKey = ch.streamKey,
                        title = ch.cleanTitle.ifBlank { ch.title },
                        subtitle = ch.category,
                        streamUrl = ch.streamUrl,
                        logoUrl = ch.logoUrl,
                        mediaType = MediaType.LIVE,
                        userAgent = ch.userAgent,
                        channelNumber = idx + 1,
                        currentEpgTitle = resolveCurrentEpgTitle(ch)
                    )
                }
            } else emptyList()

            val activeChNum = if (item.mediaType == MediaType.LIVE) {
                (liveQueue.indexOfFirst { it.streamKey == item.streamKey } + 1).coerceAtLeast(1)
            } else 0
            val activeEpgTitle = if (item.mediaType == MediaType.LIVE) resolveCurrentEpgTitle(item) else ""

            val epQueue = if (item.mediaType == MediaType.SERIES) {
                val baseEpisodes = activeSeriesEpisodes.value
                    .filter { it.sourceId == item.sourceId }
                    .ifEmpty {
                        if (item.seriesName.isNotBlank()) {
                            runCatching {
                                repo.observeEpisodesForSeriesInPlaylist(item.sourceId, item.seriesName).first()
                            }.getOrDefault(emptyList())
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
                    title = p.cleanTitle.ifBlank { p.title },
                    subtitle = p.category,
                    streamUrl = p.streamUrl,
                    logoUrl = p.logoUrl,
                    mediaType = MediaType.LIVE,
                    userAgent = p.userAgent,
                    currentEpgTitle = resolveCurrentEpgTitle(p)
                )
            }

            if (item.mediaType == MediaType.LIVE) {
                repo.settingsRepo.recordLiveChannelVisit(item.streamKey)
            }

            _selectedDetailItem.value = null
            _activePlayback.value = PlaybackRequest(
                streamKey = item.streamKey,
                title = if (item.mediaType == MediaType.LIVE) item.cleanTitle.ifBlank { item.title } else item.title,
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
                channelNumber = activeChNum,
                currentEpgTitle = activeEpgTitle,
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
            val addons = repo.dao.getEnabledVodAddons()

            // Case 1: Next-up VOD episode without a cached direct/magnet URL yet (supports tt, kitsu:, mal:, etc.)
            if (wp.streamUrl.isBlank() && wp.imdbId.isNotBlank()) {
                emitToast("Abriendo ${wp.seriesName.ifBlank { wp.title }}...")
                val card = VodCatalogCardItem(
                    id = wp.imdbId,
                    imdbId = wp.imdbId.takeIf { it.startsWith("tt") }.orEmpty(),
                    rawCatalogType = wp.rawType,
                    mediaType = wp.mediaType,
                    title = wp.seriesName.ifBlank { wp.title },
                    posterUrl = wp.logoUrl,
                    backdropUrl = wp.backdropUrl,
                    sourceAddonId = wp.sourceAddonId
                )
                val meta = repo.vodEngine.fetchDetailedMeta(card, settings.value.tmdbApiKey, addons).getOrNull()
                val streams = repo.vodEngine.fetchStreamsForTarget(
                    enabledAddons = addons,
                    mediaType = wp.mediaType,
                    targetId = wp.streamKey,
                    rawCatalogType = wp.rawType,
                    sourceAddonId = wp.sourceAddonId
                )
                val playableQueue = streams.filter {
                    !it.requiresExternalApp && !it.isYouTube && (it.directUrl.isNotBlank() || it.isTorrent)
                }
                val chosen = chooseBestPlayableStream(playableQueue, wp.addonName)

                if (chosen != null) {
                    val queueIdx = playableQueue.indexOf(chosen).coerceAtLeast(0)
                    val curEp = meta?.episodes?.firstOrNull {
                        it.episodeId == wp.streamKey || (it.season == wp.seasonNumber && it.episode == wp.episodeNumber)
                    }
                    val nextEp = if (meta != null && curEp != null) findNextVodEpisode(meta.episodes, curEp) else null
                    val extSubs = safeFetchSubtitles(
                        timeoutMs = 3_800L,
                        mediaType = wp.mediaType,
                        targetId = wp.streamKey,
                        videoHash = chosen.videoHash,
                        rawCatalogType = wp.rawType,
                        sourceAddonId = wp.sourceAddonId
                    )
                    val ua = chosen.requestHeaders.entries
                        .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                        ?.value
                        ?.takeIf { it.isNotBlank() }
                        ?: UserAgentPreset.DEFAULT.agentString

                    val isTor = chosen.isTorrent
                    val rawTor = chosen.externalOrMagnetUri.ifBlank { chosen.infoHash }
                    val enrichedMagnet = if (isTor) {
                        TorrentStreamEngine.buildEnrichedMagnetUri(rawTor, chosen.trackerSources, embedFileIdx = chosen.fileIdx)
                    } else ""

                    if (isTor) {
                        repo.torrentEngine.startStream(
                            magnetOrInfoHash = rawTor,
                            extraTrackers = chosen.trackerSources,
                            requestedFileIdx = chosen.fileIdx,
                            maxPeers = settings.value.torrentMaxPeers
                        )
                    } else {
                        repo.torrentEngine.stopStream(cleanFiles = true)
                    }

                    _activePlayback.value = PlaybackRequest(
                        streamKey = wp.streamKey,
                        imdbId = wp.imdbId,
                        rawCatalogType = wp.rawType,
                        sourceAddonId = wp.sourceAddonId,
                        title = wp.title,
                        subtitle = wp.subtitle,
                        streamUrl = if (isTor) enrichedMagnet else chosen.directUrl,
                        isTorrentStream = isTor,
                        torrentMagnetOrHash = enrichedMagnet,
                        torrentFileIdx = chosen.fileIdx,
                        torrentTrackers = chosen.trackerSources,
                        streamQueue = playableQueue,
                        activeStreamIndex = queueIdx,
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

            // Case 2: Universal VOD Movie/Episode with saved direct URL or enriched Magnet
            if (wp.imdbId.isNotBlank() && wp.streamUrl.isNotBlank()) {
                val extSubs = safeFetchSubtitles(
                    timeoutMs = 3_500L,
                    mediaType = wp.mediaType,
                    targetId = wp.streamKey,
                    rawCatalogType = wp.rawType,
                    sourceAddonId = wp.sourceAddonId
                )

                var seriesMeta: VodDetailedMeta? = null
                var nextEp: VodEpisodeInfo? = null
                if (wp.mediaType == MediaType.SERIES) {
                    seriesMeta = withTimeoutOrNull(4_000L) {
                        repo.vodEngine.fetchDetailedMeta(
                            VodCatalogCardItem(
                                id = wp.imdbId,
                                imdbId = wp.imdbId.takeIf { it.startsWith("tt") }.orEmpty(),
                                rawCatalogType = wp.rawType,
                                mediaType = MediaType.SERIES,
                                title = wp.seriesName.ifBlank { wp.title },
                                posterUrl = wp.logoUrl,
                                backdropUrl = wp.backdropUrl,
                                sourceAddonId = wp.sourceAddonId
                            ),
                            settings.value.tmdbApiKey,
                            addons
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

                val isMagnet = wp.streamUrl.startsWith("magnet:", ignoreCase = true)
                val embeddedIdx = if (isMagnet) TorrentStreamEngine.extractEmbeddedFileIdx(wp.streamUrl) else null
                if (isMagnet) {
                    repo.torrentEngine.startStream(
                        magnetOrInfoHash = wp.streamUrl,
                        requestedFileIdx = embeddedIdx,
                        maxPeers = settings.value.torrentMaxPeers
                    )
                } else {
                    repo.torrentEngine.stopStream(cleanFiles = true)
                }

                _activePlayback.value = PlaybackRequest(
                    streamKey = wp.streamKey,
                    imdbId = wp.imdbId,
                    rawCatalogType = wp.rawType,
                    sourceAddonId = wp.sourceAddonId,
                    title = wp.title,
                    subtitle = wp.subtitle,
                    streamUrl = wp.streamUrl,
                    isTorrentStream = isMagnet,
                    torrentMagnetOrHash = if (isMagnet) wp.streamUrl else "",
                    torrentFileIdx = embeddedIdx,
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
            repo.torrentEngine.stopStream(cleanFiles = true)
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
        if (!nextReq.isTorrentStream) {
            viewModelScope.launch { repo.torrentEngine.stopStream(cleanFiles = true) }
        }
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
        if (com.zuekotv.app.data.live.ZuekoMultiBlockIptvEngine.isBuiltInMultiBlockKey(prevKey)) {
            val snap = _multiBlockSnapshot.value
            val allMulti = snap.colombiaChannels + snap.latamChannels + snap.premiumChannels
            val mbCh = allMulti.firstOrNull { it.key == prevKey }
            if (mbCh != null) {
                val pool = when (mbCh.block) {
                    com.zuekotv.app.data.live.IptvLiveBlock.COLOMBIA -> snap.colombiaChannels
                    com.zuekotv.app.data.live.IptvLiveBlock.LATAM -> snap.latamChannels
                    com.zuekotv.app.data.live.IptvLiveBlock.PREMIUM_CUSTOM -> snap.premiumChannels
                }
                playMultiBlockChannel(mbCh, signalIndex = 0, rowPool = pool)
                return
            }
        }
        if (ColombiaTvEngine.isColombiaStreamKey(prevKey)) {
            val ch = _colombiaChannels.value.firstOrNull { it.key == prevKey }
            if (ch != null) playColombiaChannel(ch) else emitToast("El canal anterior ya no está disponible.")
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
        _isMiniPlayer.value = false
        playerController.release()
        viewModelScope.launch {
            repo.torrentEngine.stopStream(cleanFiles = true)
            GroqAiService.clearTranslatedSubtitlesCache(getApplication<Application>().cacheDir)
            _torrentCacheBytes.value = repo.torrentEngine.getCurrentCacheBytes()
        }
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
        val persistedUrl = if (req.isTorrentStream && req.torrentMagnetOrHash.isNotBlank()) {
            req.torrentMagnetOrHash
        } else {
            req.streamUrl
        }

        viewModelScope.launch {
            if (durationMs > 30_000L && positionMs > 3_000L) {
                val ratio = if (isDone) 1.0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0.01f, 1.0f)
                val tasteKey = req.imdbId.ifBlank { req.streamKey }
                val tasteTitle = req.seriesName.ifBlank { req.title }
                val genres = req.vodSeriesMeta?.genres.orEmpty().ifBlank { req.subtitle }
                val yearInt = req.vodSeriesMeta?.year?.take(4)?.toIntOrNull() ?: 0
                val durMin = (durationMs / 60_000L).toInt()
                runCatching {
                    repo.recordTasteViewingSignal(
                        itemKey = tasteKey,
                        title = tasteTitle,
                        mediaType = req.mediaType,
                        genresCsv = genres,
                        releaseYear = yearInt,
                        durationMinutes = durMin,
                        languageTag = settings.value.preferredAudioLang.label,
                        completionRatio = ratio
                    )
                }
            }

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
                    streamUrl = persistedUrl,
                    logoUrl = req.logoUrl,
                    backdropUrl = req.backdropUrl,
                    imdbId = req.imdbId,
                    rawType = req.rawCatalogType,
                    sourceAddonId = req.sourceAddonId,
                    addonName = req.addonName,
                    headersJson = headersJson,
                    userAgent = req.userAgent,
                    positionMs = positionMs,
                    durationMs = durationMs.coerceAtLeast(0L),
                    isCompleted = isDone,
                    isNextUp = false
                )
            )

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
                                rawType = req.rawCatalogType,
                                sourceAddonId = req.sourceAddonId,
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

    // --- Favorites & Dead Signal ---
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
                .onSuccess { count ->
                    val newestId = runCatching { repo.dao.getAllSources().maxByOrNull { it.id }?.id }.getOrNull()
                    if (newestId != null) {
                        _selectedM3uPlaylistScopeId.value = newestId
                    }
                    if (_currentDestination.value == AppDestination.LIVE_TV &&
                        _m3uExclusiveSubFilter.value == M3uExclusiveSubFilter.TV_COLOMBIA
                    ) {
                        _m3uExclusiveSubFilter.value = M3uExclusiveSubFilter.LIVE_TV
                    }
                    emitToast("¡Lista M3U cargada ($count canales/contenidos)!")
                }
                .onFailure { e -> emitToast("Error M3U: ${e.message}") }
            _isSyncing.value = false
        }
    }

    fun addM3uFile(name: String, uri: Uri, uaPreset: UserAgentPreset, customUa: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            repo.addM3uFileFromUri(name, uri, uaPreset, customUa)
                .onSuccess { count ->
                    val newestId = runCatching { repo.dao.getAllSources().maxByOrNull { it.id }?.id }.getOrNull()
                    if (newestId != null) {
                        _selectedM3uPlaylistScopeId.value = newestId
                    }
                    if (_currentDestination.value == AppDestination.LIVE_TV &&
                        _m3uExclusiveSubFilter.value == M3uExclusiveSubFilter.TV_COLOMBIA
                    ) {
                        _m3uExclusiveSubFilter.value = M3uExclusiveSubFilter.LIVE_TV
                    }
                    emitToast("¡Archivo M3U importado ($count elementos)!")
                }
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
        if (blockedByKidsMode("eliminar listas")) return
        viewModelScope.launch {
            if (_selectedM3uPlaylistScopeId.value == sourceId) {
                _selectedM3uPlaylistScopeId.value = M3uPlaylistIsolationEngine.ALL_ACTIVE_PLAYLISTS_SCOPE
            }
            if (_activeSeriesGroup.value?.sourceId == sourceId) {
                _activeSeriesGroup.value = null
            }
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

    // --- QR Magic Server (Phone -> TV: M3U, Add-on, Configure Bridge, Groq Key, Dynamic Photos, Remote Search & Backup) ---
    private fun ensureQrMagicServerInstance() {
        if (qrServer == null) {
            qrServer = QrMagicServer(
                onAddM3uUrl = { name, url, epg, ua ->
                    val res = repo.addM3uUrlSource(name, url, epg, ua)
                    res.onSuccess { c ->
                        val newestId = runCatching { repo.dao.getAllSources().maxByOrNull { it.id }?.id }.getOrNull()
                        if (newestId != null) _selectedM3uPlaylistScopeId.value = newestId
                        appendQrLog("Lista M3U recibida: $name ($c items)")
                    }
                    res
                },
                onAddM3uContent = { name, content, ua ->
                    val res = repo.addM3uRawContent(name, content, ua)
                    res.onSuccess { c ->
                        val newestId = runCatching { repo.dao.getAllSources().maxByOrNull { it.id }?.id }.getOrNull()
                        if (newestId != null) _selectedM3uPlaylistScopeId.value = newestId
                        appendQrLog("Archivo M3U recibido: $name ($c items)")
                    }
                    res
                },
                onAddOrUpdateVodAddonUrl = { manifestUrl, replaceId ->
                    repo.installVodAddon(manifestUrl, replaceAddonId = replaceId).map { addon ->
                        val verb = if (replaceId != null) "actualizado" else "instalado"
                        appendQrLog("Add-on VOD $verb: ${addon.name}")
                        viewModelScope.launch {
                            closeAddonConfigure()
                            refreshAllAddonAndCatalogRows()
                            if (_activeHubAddon.value?.id == addon.id) {
                                openAddonHub(addon)
                            }
                        }
                        addon.name
                    }
                },
                onSetGroqApiKey = { apiKey ->
                    runCatching {
                        repo.settingsRepo.setGroqConfig(apiKey, settings.value.groqModel)
                        appendQrLog("¡API Key de Groq guardada desde tu celular!")
                        "¡API Key de Groq activada en ZUEKO TV!"
                    }
                },
                onUploadWallpaperBytes = { bytes ->
                    runCatching {
                        val cached = WallpaperCacheManager.importToCustomBackgroundsGallery(getApplication(), bytes)
                            ?: throw IllegalStateException("Imagen no compatible")
                        _customGalleryPaths.value = WallpaperCacheManager.listCustomBackgroundsGallery(getApplication())
                            .map { it.absolutePath }
                        repo.settingsRepo.setCustomWallpaper(
                            rawPath = cached.sharpPath,
                            blurredPath = cached.blurredPath,
                            timestamp = cached.timestamp,
                            keepRandomMode = false
                        )
                        if (!settings.value.useGlobalFixedWallpaper) {
                            val activeStyle = com.zuekotv.app.ui.components.resolveActiveWallpaperVisualStyle(
                                destination = _currentDestination.value,
                                homeStyleMode = settings.value.homeVisualStyleMode
                            )
                            repo.settingsRepo.saveStyleWallpaperBinding(
                                style = activeStyle,
                                binding = com.zuekotv.app.data.model.StyleWallpaperBinding(
                                    sourceKind = com.zuekotv.app.data.model.StyleWallpaperSourceKind.CUSTOM_IMAGE,
                                    customImagePath = cached.sharpPath
                                )
                            )
                        }
                        appendQrLog("¡Foto 4K recibida y aplicada al fondo del TV!")
                        cached.sharpPath
                    }
                },
                onExportBackupJson = { includeKey ->
                    runCatching {
                        val json = repo.backupManager.exportBackupJson(
                            includeGroqApiKey = includeKey,
                            extraMultiBlockFavorites = _multiBlockSnapshot.value.favoriteKeys
                        )
                        appendQrLog("Respaldo zueko-backup.json descargado en tu celular")
                        json
                    }
                },
                onImportBackupJson = { rawJson ->
                    repo.backupManager.importBackupJson(rawJson).map { addedIds ->
                        viewModelScope.launch {
                            val parsed = runCatching {
                                com.zuekotv.app.data.backup.BackupManager.parsePortableSnapshotJson(rawJson)
                            }.getOrNull()
                            if (parsed != null && parsed.multiBlockFavoriteKeys.isNotEmpty()) {
                                _multiBlockSnapshot.value = repo.multiBlockIptvRepo.mergeFavoriteKeys(
                                    current = _multiBlockSnapshot.value,
                                    restoredKeys = parsed.multiBlockFavoriteKeys
                                )
                            }
                            for (id in addedIds) {
                                repo.dao.getSourceById(id)?.let { src ->
                                    runCatching { repo.syncSource(src) }
                                }
                            }
                            repo.vodEngine.clearCatalogCache()
                            refreshAllAddonAndCatalogRows()
                            if (parsed?.settings?.externalPremiumM3uUrls?.isNotEmpty() == true) {
                                refreshMultiBlockIptvInternal(silent = true)
                            }
                        }
                        appendQrLog("¡Respaldo zueko-backup.json restaurado con éxito!")
                        "Respaldo zueko-backup.json restaurado"
                    }
                },
                onUploadGalleryBackgroundBytes = { bytes ->
                    runCatching {
                        val cached = WallpaperCacheManager.importToCustomBackgroundsGallery(getApplication(), bytes)
                            ?: throw IllegalStateException("Imagen no compatible")
                        _customGalleryPaths.value = WallpaperCacheManager.listCustomBackgroundsGallery(getApplication())
                            .map { it.absolutePath }
                        repo.settingsRepo.setCustomWallpaper(
                            rawPath = cached.sharpPath,
                            blurredPath = cached.blurredPath,
                            timestamp = cached.timestamp,
                            keepRandomMode = true
                        )
                        appendQrLog("🖼️ Foto añadida a la rotación dinámica del TV")
                        cached.sharpPath
                    }
                },
                onSendRemoteSearch = { query ->
                    runCatching {
                        val cleanQ = query.trim()
                        viewModelScope.launch {
                            _currentDestination.value = AppDestination.HOME
                            _searchQuery.value = cleanQ
                        }
                        appendQrLog("🔍 Búsqueda recibida desde celular: $cleanQ")
                        "Búsqueda abierta en el TV"
                    }
                },
                onRemoteCommand = { cmd, arg -> handleRemoteCommand(cmd, arg) },
                onReadLastCrash = {
                    val txt = com.zuekotv.app.util.CrashDiagnosticsLogger.readLastCrash(getApplication<Application>().filesDir)
                    _lastCrashReport.value = txt
                    txt
                },
                onClearLastCrash = {
                    runCatching {
                        com.zuekotv.app.util.CrashDiagnosticsLogger.clearLastCrash(getApplication<Application>().filesDir)
                        _lastCrashReport.value = ""
                        appendQrLog("🩺 Registro last_crash.txt limpiado desde Puente QR")
                        "Registro last_crash.txt limpiado"
                    }
                },
                onAddExternalPremiumM3uUrl = { url ->
                    runCatching {
                        repo.settingsRepo.addExternalPremiumM3uUrl(url)
                        viewModelScope.launch { refreshMultiBlockIptvInternal(silent = false) }
                        appendQrLog("⭐ URL remota vinculada a TV Premium: $url")
                        "¡URL vinculada a ⭐ TV Premium / Personalizada!"
                    }
                }
            )
        }
    }

    fun startQrMagicServer() {
        ensureQrMagicServerInstance()
        val url = qrServer?.start().orEmpty()
        _qrServerUrl.value = url
        if (url.isNotBlank()) {
            viewModelScope.launch {
                _qrBitmap.value = QrCodeGenerator.generateQrBitmap(url, 512)
            }
        }
    }

    fun stopQrMagicServer() {
        // v1.3.0: keep the tiny LAN server alive while the phone is being used as "📱 Control Remoto Zueko".
        if (isRemoteSessionActive()) return
        qrServer?.stop()
        _qrServerUrl.value = ""
    }

    private fun appendQrLog(msg: String) {
        _qrRecentLogs.value = (listOf(msg) + _qrRecentLogs.value).take(6)
        emitToast(msg)
    }

    // --- Settings, Preferred Languages, Groq AI, Wallpaper & Backup ---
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

    fun setPreferredAudioLang(lang: PreferredAudioLang) {
        viewModelScope.launch {
            repo.settingsRepo.setPreferredAudioLang(lang)
            emitToast("Audio preferido: ${lang.label}")
        }
    }

    fun setPreferredSubtitleLang(lang: PreferredSubtitleLang) {
        viewModelScope.launch {
            repo.settingsRepo.setPreferredSubtitleLang(lang)
            emitToast("Subtítulos preferidos: ${lang.label}")
        }
    }

    fun setTorrentMaxPeers(maxPeers: Int) {
        viewModelScope.launch {
            repo.settingsRepo.setTorrentMaxPeers(maxPeers)
            emitToast("Límite P2P: $maxPeers conexiones")
        }
    }

    fun setTorrentMaxCacheMb(maxCacheMb: Int) {
        viewModelScope.launch {
            repo.settingsRepo.setTorrentMaxCacheMb(maxCacheMb)
            emitToast("Límite de caché Torrent: $maxCacheMb MB")
        }
    }

    fun refreshTorrentCacheSize() {
        viewModelScope.launch {
            _torrentCacheBytes.value = repo.torrentEngine.getCurrentCacheBytes()
        }
    }

    fun clearTorrentCacheNow() {
        viewModelScope.launch {
            val freed = repo.torrentEngine.clearCacheNow()
            _torrentCacheBytes.value = 0L
            val mb = freed / (1024.0 * 1024.0)
            emitToast(String.format(Locale.US, "Caché de torrents limpiada (%.1f MB liberados)", mb))
        }
    }

    fun setVoiceBoostEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.settingsRepo.setVoiceBoostEnabled(enabled)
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

    fun setRandomWallpaperEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.settingsRepo.setRandomWallpaperEnabled(enabled)
            if (enabled) {
                startupRandomRotated = true
                rotateRandomWallpaperInternal(showToast = false)
                emitToast("Fondo dinámico aleatorio activado (${settings.value.randomWallpaperInterval.label})")
            } else {
                emitToast("Fondo fijo activado")
            }
        }
    }

    fun setRandomWallpaperInterval(interval: RandomWallpaperInterval) {
        viewModelScope.launch {
            repo.settingsRepo.setRandomWallpaperInterval(interval)
            emitToast("Rotación de fondo: ${interval.label}")
        }
    }

    fun rotateRandomWallpaperNow() {
        viewModelScope.launch {
            rotateRandomWallpaperInternal(showToast = true)
        }
    }

    private suspend fun applyAtmosphereWallpaperItem(
        item: AtmosphereWallpaperItem,
        keepRandomMode: Boolean,
        showToast: Boolean
    ) {
        if (item.isCustomPhoto) {
            val sharpFile = File(item.customFilePath)
            if (sharpFile.exists()) {
                val blurFile = File(getApplication<Application>().filesDir, "${sharpFile.nameWithoutExtension}_blur.jpg")
                repo.settingsRepo.setCustomWallpaper(
                    rawPath = sharpFile.absolutePath,
                    blurredPath = if (blurFile.exists()) blurFile.absolutePath else "",
                    timestamp = sharpFile.lastModified().coerceAtLeast(1L),
                    keepRandomMode = keepRandomMode
                )
                if (showToast) emitToast("Fondo: ${item.label}")
                return
            }
        }
        val bw = item.bundled ?: BundledWallpaper.PACK_01
        val blurPath = WallpaperCacheManager.prepareBundledBlur(
            context = getApplication(),
            resId = bw.resId,
            keyName = bw.name
        ).orEmpty()
        repo.settingsRepo.setBundledWallpaper(bw, blurPath, keepRandomMode = keepRandomMode)
        if (showToast) emitToast("Fondo: ${bw.label}")
    }

    private suspend fun rotateRandomWallpaperInternal(showToast: Boolean) {
        val cur = runCatching { repo.settingsRepo.settingsFlow.first() }.getOrDefault(settings.value)
        val pool = BackgroundAtmosphereEngine.buildActiveRotationPool(_customGalleryPaths.value, cur.excludedWallpaperKeys)
        atmosphereDeck.updatePool(pool)
        val activeKey = when (cur.presetWallpaper) {
            PresetWallpaper.BUNDLED_IMAGE -> BackgroundAtmosphereEngine.bundledKey(cur.bundledWallpaper)
            PresetWallpaper.CUSTOM_IMAGE -> BackgroundAtmosphereEngine.customKey(cur.customWallpaperPath)
            else -> ""
        }
        var picked = atmosphereDeck.next() ?: return
        if (pool.size >= 2 && picked.key == activeKey) {
            picked = atmosphereDeck.next() ?: picked
        }
        applyAtmosphereWallpaperItem(picked, keepRandomMode = cur.randomWallpaperEnabled, showToast = showToast)
    }

    fun setDynamicAccentEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.settingsRepo.setDynamicAccentEnabled(enabled)
            emitToast(
                if (enabled) "Color ambiental Liquid Glass activado"
                else "Color ambiental desactivado (Cian clásico)"
            )
        }
    }

    fun selectPresetWallpaper(preset: PresetWallpaper) {
        viewModelScope.launch {
            val wasRandom = settings.value.randomWallpaperEnabled
            repo.settingsRepo.setPresetWallpaper(preset, keepRandomMode = false)
            if (wasRandom) emitToast("Fondo aleatorio desactivado — fondo fijado")
        }
    }

    fun selectBundledWallpaper(wallpaper: BundledWallpaper) {
        viewModelScope.launch {
            val wasRandom = settings.value.randomWallpaperEnabled
            repo.settingsRepo.setBundledWallpaper(wallpaper, keepRandomMode = false)
            val blurPath = WallpaperCacheManager.prepareBundledBlur(
                context = getApplication(),
                resId = wallpaper.resId,
                keyName = wallpaper.name
            ).orEmpty()
            if (blurPath.isNotBlank()) {
                repo.settingsRepo.setBundledWallpaper(wallpaper, blurPath, keepRandomMode = false)
            }
            emitToast(
                if (wasRandom) "Fondo aleatorio desactivado — ${wallpaper.label} fijado"
                else "${wallpaper.label} aplicado"
            )
        }
    }

    fun importWallpaperFromGallery(uri: Uri) {
        viewModelScope.launch {
            val wasRandom = settings.value.randomWallpaperEnabled
            val cached = WallpaperCacheManager.importFromUri(getApplication(), uri)
            if (cached != null) {
                repo.settingsRepo.setCustomWallpaper(
                    rawPath = cached.sharpPath,
                    blurredPath = cached.blurredPath,
                    timestamp = cached.timestamp,
                    keepRandomMode = false
                )
                emitToast(
                    if (wasRandom) "Fondo aleatorio desactivado — imagen personalizada fijada"
                    else "Fondo personalizado aplicado al instante"
                )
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

    fun setGroqEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.settingsRepo.setGroqEnabled(enabled)
            emitToast(if (enabled) "IA Groq activada" else "IA Groq desactivada")
        }
    }

    fun saveGroqSettings(apiKey: String, model: String) {
        viewModelScope.launch {
            repo.settingsRepo.setGroqConfig(apiKey, model)
            _groqConnectionStatus.value = ""
            emitToast("Configuración de Groq AI guardada")
        }
    }

    fun testGroqConnection(apiKey: String, model: String) {
        _isTestingGroq.value = true
        _groqConnectionStatus.value = ""
        viewModelScope.launch {
            repo.settingsRepo.setGroqConfig(apiKey, model)
            repo.groqAiService.testConnection(apiKey, model)
                .onSuccess { ms ->
                    val activeMdl = repo.groqAiService.lastResolvedChatModel
                    val msg = "✓ Conexión exitosa con Groq ($activeMdl) en ${ms} ms"
                    _groqConnectionStatus.value = msg
                    emitToast(msg)
                }
                .onFailure { err ->
                    val msg = "⚠ ${err.message ?: "Error al conectar con Groq"}"
                    _groqConnectionStatus.value = msg
                    emitToast(msg)
                }
            _isTestingGroq.value = false
        }
    }

    fun updateGroqFeatureFlags(
        voiceWhisper: Boolean? = null,
        autoTranslateSynopsis: Boolean? = null,
        smartSearch: Boolean? = null,
        streamAssistant: Boolean? = null
    ) {
        viewModelScope.launch {
            repo.settingsRepo.setGroqFeatureFlags(
                voiceWhisper = voiceWhisper,
                autoTranslateSynopsis = autoTranslateSynopsis,
                smartSearch = smartSearch,
                streamAssistant = streamAssistant
            )
        }
    }

    fun exportBackupToUri(uri: Uri, includeGroqKey: Boolean = false) {
        viewModelScope.launch {
            runCatching {
                val json = repo.backupManager.exportBackupJson(
                    includeGroqApiKey = includeGroqKey,
                    extraMultiBlockFavorites = _multiBlockSnapshot.value.favoriteKeys
                )
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("No se pudo abrir el archivo destino")
            }
                .onSuccess { emitToast("Respaldo zueko-backup.json exportado con éxito") }
                .onFailure { e -> emitToast("Error exportando respaldo: ${e.message}") }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            _isSyncing.value = true
            runCatching {
                val raw = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                } ?: throw IllegalStateException("No se pudo leer zueko-backup.json")
                val parsed = runCatching {
                    com.zuekotv.app.data.backup.BackupManager.parsePortableSnapshotJson(raw)
                }.getOrNull()
                val addedIds = repo.backupManager.importBackupJson(raw).getOrThrow()
                if (parsed != null && parsed.multiBlockFavoriteKeys.isNotEmpty()) {
                    _multiBlockSnapshot.value = repo.multiBlockIptvRepo.mergeFavoriteKeys(
                        current = _multiBlockSnapshot.value,
                        restoredKeys = parsed.multiBlockFavoriteKeys
                    )
                }
                for (id in addedIds) {
                    repo.dao.getSourceById(id)?.let { src ->
                        runCatching { repo.syncSource(src) }
                    }
                }
                repo.vodEngine.clearCatalogCache()
                refreshAllAddonAndCatalogRows()
                if (parsed?.settings?.externalPremiumM3uUrls?.isNotEmpty() == true) {
                    refreshMultiBlockIptvInternal(silent = true)
                }
            }
                .onSuccess { emitToast("¡Respaldo zueko-backup.json restaurado correctamente!") }
                .onFailure { e -> emitToast("Error importando respaldo: ${e.message}") }
            _isSyncing.value = false
        }
    }

    // --- Smart "¿Qué veo hoy?" Groq Mood Roulette + Local 7.0+ Fallback ---
    fun openWhatToWatchDialog() {
        _showAiDialog.value = true
        _aiError.value = ""
        if (settings.value.isGroqReady) {
            requestGroqMoodRoulette(_selectedMoodChip.value)
        } else {
            spinRouletteInternal(_rouletteFilter.value)
        }
    }

    fun closeWhatToWatchDialog() {
        _showAiDialog.value = false
    }

    fun selectRouletteFilter(mode: RouletteFilterMode) {
        _rouletteFilter.value = mode
        spinRouletteInternal(mode)
    }

    fun selectMoodChipAndRecommend(mood: GroqMoodChip) {
        _selectedMoodChip.value = mood
        requestGroqMoodRoulette(mood)
    }

    fun requestAnotherGroqMoodSuggestion() {
        requestGroqMoodRoulette(_selectedMoodChip.value)
    }

    private fun requestGroqMoodRoulette(mood: GroqMoodChip) {
        val s = settings.value
        if (!s.isGroqReady) {
            spinRouletteInternal(_rouletteFilter.value)
            return
        }
        _isLoadingAi.value = true
        _aiError.value = ""

        viewModelScope.launch {
            // Lightweight max-15 taste summary from Continue Watching, Watched & Mi Lista
            val tasteTitles = buildList {
                continueWatching.value.take(5).forEach { add(it.seriesName.ifBlank { it.title }) }
                vodWatchlist.value.take(6).forEach { add(it.title) }
                watchProgressMap.value.values.filter { it.isCompleted }.take(4).forEach { add(it.seriesName.ifBlank { it.title }) }
            }.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(15)

            repo.groqAiService.recommendMoodRoulette(
                apiKey = s.groqApiKey,
                model = s.groqModel,
                mood = mood,
                userTasteTitles = tasteTitles,
                excludedTitles = rouletteExcludedTitles
            ).onSuccess { sug ->
                rouletteExcludedTitles.add(sug.title)
                if (sug.originalTitle.isNotBlank()) rouletteExcludedTitles.add(sug.originalTitle)

                val addons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())
                val matchedCard = resolveSemanticSuggestionToCard(sug, s.tmdbApiKey, addons, s.hideBaseCatalog)
                if (matchedCard != null) {
                    _currentRoulettePick.value = RoulettePick(
                        key = "ai_${matchedCard.primaryMetaId}",
                        title = matchedCard.title,
                        mediaType = matchedCard.mediaType,
                        posterUrl = matchedCard.posterUrl,
                        backdropUrl = matchedCard.backdropUrl,
                        year = matchedCard.year.ifBlank { sug.year },
                        rating = matchedCard.rating,
                        genre = matchedCard.genre,
                        synopsis = matchedCard.synopsis,
                        aiReason = sug.reason,
                        sourceLabel = "Groq AI • ${mood.label}",
                        vodCard = matchedCard
                    )
                } else {
                    // Fallback card searchable on click
                    val fallbackCard = VodCatalogCardItem(
                        id = sug.originalTitle.ifBlank { sug.title },
                        mediaType = sug.mediaType,
                        title = sug.title,
                        posterUrl = "",
                        year = sug.year,
                        aiReason = sug.reason
                    )
                    _currentRoulettePick.value = RoulettePick(
                        key = "ai_${sug.title}",
                        title = sug.title,
                        mediaType = sug.mediaType,
                        posterUrl = "",
                        year = sug.year,
                        aiReason = sug.reason,
                        sourceLabel = "Groq AI • ${mood.label}",
                        vodCard = fallbackCard
                    )
                }
            }.onFailure { err ->
                _aiError.value = err.message ?: "Error consultando IA — mostrando sugerencia local"
                if (_currentRoulettePick.value == null) {
                    spinRouletteInternal(_rouletteFilter.value)
                }
            }
            _isLoadingAi.value = false
        }
    }

    fun spinRouletteAgain() {
        spinRouletteInternal(_rouletteFilter.value)
    }

    private fun parseNumericRating(raw: String): Double {
        return raw.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
    }

    private fun spinRouletteInternal(mode: RouletteFilterMode) {
        val candidates = LinkedHashMap<String, RoulettePick>()

        fun addVodCardCandidate(card: VodCatalogCardItem, sourceLabel: String, requireHighRating: Boolean) {
            val numeric = parseNumericRating(card.rating)
            if (requireHighRating && numeric > 0.0 && numeric < 7.0) return
            if (requireHighRating && card.rating.isBlank()) return
            val dedupKey = card.imdbId.takeIf { it.startsWith("tt") } ?: "vod_${card.primaryMetaId}"
            if (!candidates.containsKey(dedupKey)) {
                candidates[dedupKey] = RoulettePick(
                    key = dedupKey,
                    title = card.title,
                    mediaType = card.mediaType,
                    posterUrl = card.posterUrl,
                    backdropUrl = card.backdropUrl,
                    year = card.year,
                    rating = card.rating,
                    genre = card.genre,
                    synopsis = card.synopsis,
                    sourceLabel = sourceLabel,
                    vodCard = card
                )
            }
        }

        if (mode == RouletteFilterMode.MY_LIST || mode == RouletteFilterMode.ALL) {
            vodWatchlist.value.forEach { wl ->
                val card = VodCatalogCardItem(
                    id = wl.imdbId,
                    imdbId = wl.imdbId.takeIf { it.startsWith("tt") }.orEmpty(),
                    rawCatalogType = wl.rawType,
                    mediaType = wl.mediaType,
                    title = wl.title,
                    posterUrl = wl.posterUrl,
                    backdropUrl = wl.backdropUrl,
                    year = wl.year,
                    rating = wl.rating,
                    genre = wl.genre,
                    synopsis = wl.synopsis,
                    sourceAddonId = wl.sourceAddonId
                )
                addVodCardCandidate(card, "Mi Lista", requireHighRating = false)
            }
            favorites.value.filter { it.mediaType != MediaType.LIVE }.forEach { fav ->
                val key = "m3u_${fav.streamKey}"
                candidates.putIfAbsent(
                    key,
                    RoulettePick(
                        key = key,
                        title = fav.cleanTitle.ifBlank { fav.title },
                        mediaType = fav.mediaType,
                        posterUrl = fav.logoUrl,
                        backdropUrl = fav.backdropUrl,
                        year = fav.year,
                        rating = fav.rating,
                        genre = fav.genre.ifBlank { fav.category },
                        synopsis = fav.synopsis,
                        sourceLabel = "Mi Lista M3U",
                        m3uStreamKey = fav.streamKey
                    )
                )
            }
        }

        if (mode != RouletteFilterMode.MY_LIST) {
            if (mode == RouletteFilterMode.ALL || mode == RouletteFilterMode.MOVIES) {
                movieCatalogRows.value.forEach { row ->
                    row.items.forEach { card ->
                        addVodCardCandidate(card, row.title, requireHighRating = true)
                    }
                }
                movies.value.filter { parseNumericRating(it.rating) >= 7.0 }.take(40).forEach { m ->
                    val key = "m3u_${m.streamKey}"
                    candidates.putIfAbsent(
                        key,
                        RoulettePick(
                            key = key,
                            title = m.cleanTitle.ifBlank { m.title },
                            mediaType = MediaType.MOVIE,
                            posterUrl = m.logoUrl,
                            backdropUrl = m.backdropUrl,
                            year = m.year,
                            rating = m.rating,
                            genre = m.genre.ifBlank { m.category },
                            synopsis = m.synopsis,
                            sourceLabel = "Mis M3U",
                            m3uStreamKey = m.streamKey
                        )
                    )
                }
            }
            if (mode == RouletteFilterMode.ALL || mode == RouletteFilterMode.SERIES) {
                seriesCatalogRows.value.forEach { row ->
                    row.items.forEach { card ->
                        addVodCardCandidate(card, row.title, requireHighRating = true)
                    }
                }
            }

            if (candidates.isEmpty()) {
                (homeAddonRows.value + movieCatalogRows.value + seriesCatalogRows.value).forEach { row ->
                    row.items.take(20).forEach { card ->
                        addVodCardCandidate(card, row.title, requireHighRating = false)
                    }
                }
            }
        }

        val pool = candidates.values.toList()
        if (pool.isEmpty()) {
            _currentRoulettePick.value = null
            return
        }
        val prevKey = _currentRoulettePick.value?.key
        val nonRepeating = if (pool.size > 1 && prevKey != null) {
            pool.filter { it.key != prevKey }
        } else {
            pool
        }
        _currentRoulettePick.value = nonRepeating.random()
    }

    fun watchRoulettePick(pick: RoulettePick) {
        _showAiDialog.value = false
        if (pick.vodCard != null) {
            if (pick.vodCard.id.startsWith("tt") || pick.vodCard.id.contains(':')) {
                openVodCatalogItem(pick.vodCard)
            } else {
                _currentDestination.value = AppDestination.HOME
                _searchQuery.value = pick.title
            }
            return
        }
        if (pick.m3uStreamKey.isNotBlank()) {
            viewModelScope.launch {
                val item = repo.dao.getItemByKey(pick.m3uStreamKey)
                if (item != null) {
                    openItemDetail(item)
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

    // --- v1.1.0 Cyber-Orbital Actions: Smart Folders, Hero Banner, Addon Ping, In-Player Sources & Zueko AI ---

    fun selectLiveSmartFolder(kind: SmartFolderKind?) {
        _selectedLiveSmartFolder.value = kind
        if (kind != null) {
            _viewingDeadFolder.value = false
        }
    }

    fun selectExploreSubTab(tab: ExploreSubTab) {
        _exploreSubTab.value = tab
    }

    fun openExploreSmartFolder(kind: SmartFolderKind?) {
        _openedExploreFolder.value = kind
    }

    fun openSmartFolderFromHome(kind: SmartFolderKind) {
        _cineProSubTab.value = CineProSubTab.FOLDERS_3D
        _openedExploreFolder.value = kind
        _currentDestination.value = AppDestination.CINE_PRO
    }

    fun setChannelViewMode(mode: ChannelViewMode) {
        viewModelScope.launch {
            repo.settingsRepo.setChannelViewMode(mode)
        }
    }

    fun setDirectHttpOnlyAddons(directOnly: Boolean) {
        viewModelScope.launch {
            repo.settingsRepo.setDirectHttpOnlyAddons(directOnly)
            emitToast(
                if (directOnly) "Prioridad HTTP Directo activada (torrents puros filtrados)"
                else "Modo Híbrido Total activo (Torrents P2P + HTTP Directo + Debrid)"
            )
            if (_activeVodDetail.value != null) {
                refreshActiveVodStreams()
            }
        }
    }

    fun validateAddonManifestPing(rawUrl: String) {
        addonPingJob?.cancel()
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            _addonQuickPing.value = AddonQuickPingState()
            return
        }
        _addonQuickPing.value = AddonQuickPingState(url = trimmed, isChecking = true)
        addonPingJob = viewModelScope.launch {
            val res = repo.vodEngine.quickValidateManifestPing(trimmed)
            _addonQuickPing.value = res
        }
    }

    fun selectStreamByIndexInActivePlayer(targetIndex: Int) {
        val curReq = _activePlayback.value ?: return
        if (targetIndex !in curReq.streamQueue.indices) return
        val chosen = curReq.streamQueue[targetIndex]
        emitToast("Cambiando a ${chosen.addonName} (${chosen.languageBadge} • ${chosen.qualityBadge})")

        viewModelScope.launch {
            val isTor = chosen.isTorrent &&
                (chosen.infoHash.isNotBlank() || chosen.externalOrMagnetUri.startsWith("magnet:", true))
            val rawTor = chosen.externalOrMagnetUri.ifBlank { chosen.infoHash }
            val enrichedMagnet = if (isTor) {
                TorrentStreamEngine.buildEnrichedMagnetUri(rawTor, chosen.trackerSources, embedFileIdx = chosen.fileIdx)
            } else ""

            if (isTor) {
                repo.torrentEngine.startStream(
                    magnetOrInfoHash = rawTor,
                    extraTrackers = chosen.trackerSources,
                    requestedFileIdx = chosen.fileIdx,
                    maxPeers = settings.value.torrentMaxPeers,
                    maxCacheMb = settings.value.torrentMaxCacheMb
                )
            } else {
                repo.torrentEngine.stopStream(cleanFiles = true)
            }

            val uaFromHeaders = chosen.requestHeaders.entries
                .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                ?.value
                ?.takeIf { it.isNotBlank() }
                ?: UserAgentPreset.DEFAULT.agentString

            val resumePos = watchProgressMap.value[curReq.streamKey]?.positionMs ?: curReq.startPositionMs
            _activePlayback.value = curReq.copy(
                streamUrl = if (isTor) enrichedMagnet else chosen.directUrl,
                isTorrentStream = isTor,
                torrentMagnetOrHash = enrichedMagnet,
                torrentFileIdx = chosen.fileIdx,
                torrentTrackers = chosen.trackerSources,
                activeStreamIndex = targetIndex,
                addonName = chosen.addonName,
                userAgent = uaFromHeaders,
                extraHeaders = chosen.requestHeaders,
                startPositionMs = resumePos
            )
        }
    }

    fun playHeroShowcaseItem(hero: HeroShowcaseItem) {
        if (hero.m3uStreamKey.isNotBlank()) {
            viewModelScope.launch {
                val item = repo.dao.getItemByKey(hero.m3uStreamKey)
                if (item != null) {
                    playMediaItem(item)
                } else {
                    continueWatching.value.firstOrNull { it.streamKey == hero.m3uStreamKey }?.let {
                        playFromWatchProgress(it)
                    }
                }
            }
            return
        }
        val card = hero.vodCard ?: return
        val cwMatch = continueWatching.value.firstOrNull {
            it.imdbId == card.effectiveId || it.streamKey == card.primaryMetaId
        }
        if (cwMatch != null) {
            playFromWatchProgress(cwMatch)
        } else {
            openVodCatalogItem(card)
        }
    }

    fun openHeroDetailOrAiSummary(hero: HeroShowcaseItem) {
        if (hero.vodCard != null) {
            openVodCatalogItem(hero.vodCard)
        } else if (hero.m3uStreamKey.isNotBlank()) {
            viewModelScope.launch {
                repo.dao.getItemByKey(hero.m3uStreamKey)?.let { item ->
                    if (item.mediaType == MediaType.LIVE) {
                        playMediaItem(item)
                    } else {
                        openItemDetail(item)
                    }
                }
            }
        }
    }

    fun selectM3uPlaylistScope(playlistId: Long) {
        _selectedM3uPlaylistScopeId.value = playlistId
        val visibleIds = M3uPlaylistIsolationEngine.resolveVisiblePlaylistIds(sources.value, playlistId)
        val openGrp = _activeSeriesGroup.value
        if (openGrp != null && openGrp.sourceId !in visibleIds) {
            _activeSeriesGroup.value = null
        }
    }

    fun setSourceEnabled(source: PlaylistSourceEntity, enabled: Boolean) {
        if (source.isEnabled == enabled) return
        viewModelScope.launch {
            repo.setSourceEnabled(source.id, enabled)
            if (enabled) {
                val curScope = _selectedM3uPlaylistScopeId.value
                if (curScope != M3uPlaylistIsolationEngine.ALL_ACTIVE_PLAYLISTS_SCOPE && curScope != source.id) {
                    _selectedM3uPlaylistScopeId.value = M3uPlaylistIsolationEngine.ALL_ACTIVE_PLAYLISTS_SCOPE
                }
            } else {
                if (_selectedM3uPlaylistScopeId.value == source.id) {
                    _selectedM3uPlaylistScopeId.value = M3uPlaylistIsolationEngine.ALL_ACTIVE_PLAYLISTS_SCOPE
                }
                if (_activeSeriesGroup.value?.sourceId == source.id) {
                    _activeSeriesGroup.value = null
                }
            }
            emitToast(
                if (enabled) "Lista '${source.name}' activada"
                else "Lista '${source.name}' desactivada"
            )
        }
    }

    fun toggleSourceEnabled(source: PlaylistSourceEntity) {
        setSourceEnabled(source, !source.isEnabled)
    }

    fun enableOnlyM3uSource(source: PlaylistSourceEntity) {
        viewModelScope.launch {
            repo.enableOnlySource(source.id)
            _selectedM3uPlaylistScopeId.value = source.id
            if (_activeSeriesGroup.value != null && _activeSeriesGroup.value?.sourceId != source.id) {
                _activeSeriesGroup.value = null
            }
            if (_currentDestination.value == AppDestination.LIVE_TV &&
                _m3uExclusiveSubFilter.value == M3uExclusiveSubFilter.TV_COLOMBIA
            ) {
                _m3uExclusiveSubFilter.value = M3uExclusiveSubFilter.LIVE_TV
            }
            emitToast("Viendo solo '${source.name}' (demás listas desactivadas)")
        }
    }

    fun autoCleanM3uWithAi() {
        if (_isCleaningM3uWithAi.value) return
        _isCleaningM3uWithAi.value = true
        viewModelScope.launch {
            val key = if (settings.value.isGroqReady) settings.value.groqApiKey else ""
            repo.autoCleanAndOrganizeM3uWithAi(key)
                .onSuccess { count ->
                    emitToast("✨ $count canales M3U limpiados y clasificados en Carpetas Inteligentes")
                }
                .onFailure { err ->
                    emitToast("Organizador M3U: ${err.message}")
                }
            _isCleaningM3uWithAi.value = false
        }
    }

    // --- Transverse Orbital "Zueko AI" Assistant ---

    fun openZuekoAiModal() {
        openZuekoAiCenter()
    }

    fun closeZuekoAiModal() {
        _showZuekoAiModal.value = false
        _showZuekoAiCenter.value = false
    }

    fun setZuekoAiQuery(query: String) {
        _zuekoAiQuery.value = query
    }

    fun askZuekoAiOrbital(promptOverride: String? = null) {
        val q = (promptOverride ?: _zuekoAiQuery.value).trim()
        if (q.length < 2) return
        _zuekoAiQuery.value = q
        zuekoAiJob?.cancel()
        _isLoadingZuekoAi.value = true

        zuekoAiJob = viewModelScope.launch {
            val s = settings.value
            val activeM3u = allActiveMediaItems.value
            val qLower = q.lowercase(Locale.ROOT)
            val addons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())

            val targetFolder = when {
                qLower.contains("deporte") || qLower.contains("futbol") || qLower.contains("fútbol") || qLower.contains("espn") -> SmartFolderKind.SPORTS
                qLower.contains("noticia") || qLower.contains("informativ") -> SmartFolderKind.NEWS
                qLower.contains("infantil") || qLower.contains("niño") || qLower.contains("disney") || qLower.contains("cartoon") -> SmartFolderKind.KIDS
                qLower.contains("musica") || qLower.contains("música") || qLower.contains("concierto") -> SmartFolderKind.MUSIC
                else -> null
            }

            val tokenWords = qLower.split(' ', ',', '.', '¿', '?')
                .map { it.trim() }
                .filter { it.length >= 4 && it !in setOf("ponme", "quiero", "tengo", "canales", "pelicula", "película", "serie", "español", "latino") }

            val localM3uCandidates = activeM3u.filter { item ->
                val clean = item.cleanTitle.ifBlank { item.title }.lowercase(Locale.ROOT)
                val cat = item.category.lowercase(Locale.ROOT)
                (targetFolder != null && SmartFolderClassifier.matchesSmartFolder(item, targetFolder, recentStreamKeys.value)) ||
                    (tokenWords.isNotEmpty() && tokenWords.any { w -> clean.contains(w) || cat.contains(w) })
            }.take(40)

            val m3uPoolForAi = (localM3uCandidates + activeM3u.take(30)).distinctBy { it.streamKey }.take(45)

            if (s.isGroqReady) {
                val contextLines = m3uPoolForAi.map { item ->
                    "${item.streamKey} | ${item.mediaType.name} | ${item.cleanTitle.ifBlank { item.title }} | ${item.category}"
                }
                val dnaHint = tasteSnapshot.value.toCompactGroqPromptContext()
                repo.groqAiService.askUniversalZuekoAssistant(
                    apiKey = s.groqApiKey,
                    model = s.groqModel,
                    userPromptText = "$q\n($dnaHint)",
                    m3uContextLines = contextLines
                ).onSuccess { reply ->
                    val byKey = m3uPoolForAi.associateBy { it.streamKey }
                    val matchedM3u = reply.matchedM3uKeys.mapNotNull { byKey[it] }
                        .ifEmpty { localM3uCandidates.take(10) }

                    val resolvedVod = coroutineScope {
                        reply.recommendedTitles.map { sug ->
                            async {
                                resolveSemanticSuggestionToCard(sug, s.tmdbApiKey, addons, s.hideBaseCatalog)
                            }
                        }.awaitAll().filterNotNull()
                    }

                    _zuekoAiAnswer.value = reply.answerEs
                    _zuekoAiMatchedM3u.value = matchedM3u
                    _zuekoAiMatchedVod.value = VodCatalogAddonEngine.deduplicateCatalogCards(resolvedVod)
                    _isLoadingZuekoAi.value = false
                    return@launch
                }.onFailure { err ->
                    _zuekoAiAnswer.value = "${err.message ?: "Modo local activo"} — Mostrando resultados directos de tus listas y catálogo."
                }
            } else {
                _zuekoAiAnswer.value = if (localM3uCandidates.isNotEmpty()) {
                    "Encontré ${localM3uCandidates.size} canales/contenidos en tus listas M3U y opciones destacadas del catálogo VOD. (Conecta tu clave gratuita de Groq en Ajustes para conversación generativa completa)."
                } else {
                    "Aquí tienes sugerencias del catálogo para \"$q\". Activa tu API Key gratuita de Groq en Ajustes para recomendaciones conversacionales avanzadas."
                }
            }

            val fallbackVod = runCatching {
                val searchWord = tokenWords.firstOrNull() ?: q.take(24)
                val mHits = repo.vodEngine.searchCatalog(MediaType.MOVIE, searchWord, s.tmdbApiKey, addons, s.hideBaseCatalog)
                val sHits = repo.vodEngine.searchCatalog(MediaType.SERIES, searchWord, s.tmdbApiKey, addons, s.hideBaseCatalog)
                VodCatalogAddonEngine.deduplicateCatalogCards(mHits.take(6) + sHits.take(6))
                    .ifEmpty {
                        (_movieCatalogRows.value.flatMap { it.items.take(4) } + _seriesCatalogRows.value.flatMap { it.items.take(4) })
                            .distinctBy { it.primaryMetaId }
                            .take(8)
                    }
            }.getOrDefault(emptyList())

            _zuekoAiMatchedM3u.value = localM3uCandidates.take(12)
            _zuekoAiMatchedVod.value = fallbackVod
            _isLoadingZuekoAi.value = false
        }
    }

    // --- v1.2.0 PRO Actions: Cine PRO, Fuentes & Ajustes Hub, Dynamic Gallery, ADN Cinéfilo, Orbital Roulette, Weekly Plan & Mejor URL IA ---

    fun selectCineProSubTab(tab: CineProSubTab) {
        _cineProSubTab.value = tab
        ensureActiveTabDataLoaded(AppDestination.CINE_PRO, tab)
    }

    fun selectSettingsHubSubTab(tab: SettingsHubSubTab) {
        _settingsHubSubTab.value = tab
    }

    fun openAddM3uQuickDialog() {
        _showAddM3uQuickDialog.value = true
    }

    fun closeAddM3uQuickDialog() {
        _showAddM3uQuickDialog.value = false
    }

    fun renameM3uSource(sourceId: Long, newName: String) {
        viewModelScope.launch {
            repo.renameSource(sourceId, newName)
            emitToast("Lista renombrada a '${newName.trim()}'")
        }
    }

    fun uploadPhotoToDynamicGallery(uri: Uri) {
        viewModelScope.launch {
            val cached = WallpaperCacheManager.importToCustomBackgroundsGallery(getApplication(), uri)
            if (cached != null) {
                _customGalleryPaths.value = WallpaperCacheManager.listCustomBackgroundsGallery(getApplication())
                    .map { it.absolutePath }
                val keepRand = settings.value.randomWallpaperEnabled
                repo.settingsRepo.setCustomWallpaper(
                    rawPath = cached.sharpPath,
                    blurredPath = cached.blurredPath,
                    timestamp = cached.timestamp,
                    keepRandomMode = keepRand
                )
                emitToast(
                    if (keepRand) "🖼️ Foto guardada y sumada a la rotación de Fondos Dinámicos"
                    else "🖼️ Foto guardada y aplicada como fondo"
                )
            } else {
                emitToast("No se pudo procesar la foto seleccionada")
            }
        }
    }

    fun selectSpecificAtmosphereItem(item: AtmosphereWallpaperItem) {
        viewModelScope.launch {
            applyAtmosphereWallpaperItem(item, keepRandomMode = false, showToast = false)
            emitToast("Fondo fijado: ${item.label}")
        }
    }

    fun lockCurrentAtmosphereBackground() {
        viewModelScope.launch {
            repo.settingsRepo.setRandomWallpaperEnabled(false)
            emitToast("🔒 Fondo actual fijado (rotación pausada)")
        }
    }

    fun toggleWallpaperInRotation(wallpaperKey: String) {
        viewModelScope.launch {
            repo.settingsRepo.toggleWallpaperRotationExclusion(wallpaperKey)
        }
    }

    fun deleteCustomGalleryWallpaper(filePath: String) {
        viewModelScope.launch {
            WallpaperCacheManager.deleteFromCustomBackgroundsGallery(getApplication(), filePath)
            _customGalleryPaths.value = WallpaperCacheManager.listCustomBackgroundsGallery(getApplication())
                .map { it.absolutePath }
            emitToast("Foto personalizada eliminada")
        }
    }

    fun setActiveProfileMood(mood: String) {
        viewModelScope.launch {
            repo.settingsRepo.setActiveProfileMood(mood)
            emitToast("Estado de ánimo IA: $mood")
        }
    }

    fun rateActiveVodTaste(feedbackCode: String) {
        val meta = _activeVodDetail.value ?: return
        viewModelScope.launch {
            val yearInt = meta.year.take(4).toIntOrNull() ?: 0
            repo.setQuickTasteFeedback(
                itemKey = meta.imdbId,
                title = meta.title,
                mediaType = meta.mediaType,
                genresCsv = meta.genres,
                releaseYear = yearInt,
                feedbackCode = feedbackCode
            )
            emitToast(
                if (feedbackCode == "LOVED") "❤️ Guardado en tu ADN Cinéfilo ('Me encantó')"
                else "🚫 Registrado en tu ADN Cinéfilo ('No es para mí')"
            )
        }
    }

    fun resetTasteDna() {
        viewModelScope.launch {
            repo.clearAllTasteHistory()
            orbitalPickedKeys.clear()
            emitToast("🧬 Historial de ADN Cinéfilo reiniciado")
        }
    }

    // --- Orbital AI Roulette (75% DNA Affinity + 25% Surprise Gem) ---

    fun openOrbitalRoulette() {
        openContextualRoulette()
    }

    fun closeOrbitalRoulette() {
        _showOrbitalRouletteDialog.value = false
        orbitalRouletteJob?.cancel()
        _isLoadingOrbitalRoulette.value = false
    }

    fun selectOrbitalRouletteMode(mode: OrbitalRouletteMode) {
        _orbitalRouletteMode.value = mode
        spinOrbitalRouletteInternal(mode)
    }

    fun spinOrbitalRouletteAgain() {
        spinOrbitalRouletteInternal(_orbitalRouletteMode.value)
    }

    private fun buildAllCatalogCandidatesPool(): List<VodCatalogCardItem> {
        val list = ArrayList<VodCatalogCardItem>(160)
        _homeAddonRows.value.forEach { list.addAll(it.items) }
        _movieCatalogRows.value.forEach { list.addAll(it.items) }
        _seriesCatalogRows.value.forEach { list.addAll(it.items) }
        bestRemakes.value.forEach { list.add(it.vodCard) }
        return VodCatalogAddonEngine.deduplicateCatalogCards(list)
    }

    private fun spinOrbitalRouletteInternal(mode: OrbitalRouletteMode) {
        orbitalRouletteJob?.cancel()
        val s = settings.value
        val snapshot = tasteSnapshot.value
        val pool = buildAllCatalogCandidatesPool()

        if (!s.isGroqReady) {
            val localPick = ZuekoTasteEngine.spinOrbitalRoulette(
                candidates = pool,
                snapshot = snapshot,
                mode = mode,
                alreadyPickedKeys = orbitalPickedKeys
            )
            if (localPick != null) {
                orbitalPickedKeys.add(localPick.key)
            }
            _orbitalRoulettePick.value = localPick
            _isLoadingOrbitalRoulette.value = false
            return
        }

        _isLoadingOrbitalRoulette.value = true
        orbitalRouletteJob = viewModelScope.launch {
            val tasteTitles = buildList {
                tasteEvents.value.filter { it.completionRatio >= 0.75f || it.quickFeedback == "LOVED" }
                    .take(8).forEach { add(it.title) }
                vodWatchlist.value.take(5).forEach { add(it.title) }
                continueWatching.value.take(4).forEach { add(it.seriesName.ifBlank { it.title }) }
            }.distinct().take(15)

            val avoidTitles = buildSet {
                addAll(orbitalPickedKeys)
                tasteEvents.value.filter {
                    it.completionRatio >= 0.80f || it.completionRatio in 0.005f..<0.15f || it.quickFeedback == "NOT_FOR_ME"
                }.take(16).forEach { add(it.title) }
            }

            val addons = runCatching { repo.dao.getEnabledVodAddons() }.getOrDefault(emptyList())
            val groqPick = repo.groqAiService.recommendOrbitalRouletteWithDna(
                apiKey = s.groqApiKey,
                model = s.groqModel,
                filterLabel = mode.label,
                filterPromptHint = mode.promptHint,
                userTasteTitles = tasteTitles,
                excludedTitles = avoidTitles,
                tasteDnaContext = snapshot.toCompactGroqPromptContext()
            ).getOrNull()

            if (groqPick != null) {
                val card = resolveSemanticSuggestionToCard(groqPick, s.tmdbApiKey, addons, s.hideBaseCatalog)
                if (card != null) {
                    val key = card.effectiveId
                    orbitalPickedKeys.add(key)
                    orbitalPickedKeys.add(card.title)
                    _orbitalRoulettePick.value = RoulettePick(
                        key = key,
                        title = card.title,
                        mediaType = card.mediaType,
                        posterUrl = card.posterUrl,
                        backdropUrl = card.backdropUrl,
                        year = card.year.ifBlank { groqPick.year },
                        rating = card.rating,
                        genre = card.genre,
                        synopsis = card.synopsis,
                        aiReason = groqPick.reason,
                        sourceLabel = "Groq AI • ADN Cinéfilo",
                        affinityMatchPercent = 93,
                        isSurpriseGem = mode == OrbitalRouletteMode.HIDDEN_GEM,
                        vodCard = card
                    )
                    _isLoadingOrbitalRoulette.value = false
                    return@launch
                }
            }

            val fallback = ZuekoTasteEngine.spinOrbitalRoulette(
                candidates = pool,
                snapshot = snapshot,
                mode = mode,
                alreadyPickedKeys = orbitalPickedKeys
            )
            if (fallback != null) {
                orbitalPickedKeys.add(fallback.key)
            }
            _orbitalRoulettePick.value = fallback
            _isLoadingOrbitalRoulette.value = false
        }
    }

    fun openOrbitalRouletteFullSheet(pick: RoulettePick) {
        closeOrbitalRoulette()
        if (pick.vodCard != null) {
            openVodCatalogItem(pick.vodCard)
        } else {
            watchRoulettePick(pick)
        }
    }

    fun playOrbitalRouletteBestUrl(pick: RoulettePick) {
        closeOrbitalRoulette()
        val card = pick.vodCard
        if (card == null) {
            watchRoulettePick(pick)
            return
        }
        emitToast("⚡ Buscando la #1 Mejor URL para TV de '${card.title}'...")
        openVodCatalogItem(card)
        viewModelScope.launch {
            var waited = 0L
            while ((_isLoadingVodMeta.value || _isLoadingVodStreams.value) && waited < 7_500L) {
                delay(250L)
                waited += 250L
            }
            if (_activeVodStreams.value.isNotEmpty()) {
                selectAndPlayBestVodUrlForTv(playImmediately = true)
            }
        }
    }

    // --- Weekly Plan ("Mi Plan de la Semana") & Semana Zueko ---

    fun addCardToWeeklyPlan(card: VodCatalogCardItem) {
        viewModelScope.launch {
            val exists = weeklyPlanItems.value.any { it.itemKey == card.effectiveId }
            if (exists) {
                repo.removeWeeklyPlanItem(card.effectiveId)
                emitToast("Quitado de Mi Plan de la Semana")
            } else {
                repo.addOrUpdateWeeklyPlanItem(card, WeeklyPriorityTier.THIS_WEEK)
                emitToast("📅 Añadido a Mi Plan de la Semana (${card.title})")
            }
        }
    }

    fun toggleActiveVodWeeklyPlan() {
        val meta = _activeVodDetail.value ?: return
        val card = VodCatalogCardItem(
            id = meta.imdbId,
            imdbId = meta.imdbId.takeIf { it.startsWith("tt") }.orEmpty(),
            rawCatalogType = meta.rawCatalogType,
            mediaType = meta.mediaType,
            title = meta.title,
            posterUrl = meta.posterUrl,
            backdropUrl = meta.backdropUrl,
            year = meta.year,
            rating = meta.rating,
            genre = meta.genres,
            synopsis = meta.synopsis,
            sourceAddonId = meta.sourceAddonId
        )
        viewModelScope.launch {
            val exists = weeklyPlanItems.value.any { it.itemKey == card.effectiveId || it.imdbId == meta.imdbId }
            if (exists) {
                val targetKey = weeklyPlanItems.value.firstOrNull {
                    it.itemKey == card.effectiveId || it.imdbId == meta.imdbId
                }?.itemKey ?: card.effectiveId
                repo.removeWeeklyPlanItem(targetKey)
                emitToast("Quitado de Mi Plan de la Semana")
            } else {
                repo.addOrUpdateWeeklyPlanItem(
                    card = card,
                    priority = WeeklyPriorityTier.THIS_WEEK,
                    knownEpisodeCount = meta.episodes.size
                )
                emitToast("📅 Añadido a Mi Plan de la Semana")
            }
        }
    }

    fun cycleWeeklyPlanPriority(item: WeeklyPlanItemEntity) {
        val current = runCatching { WeeklyPriorityTier.valueOf(item.priorityTier) }
            .getOrDefault(WeeklyPriorityTier.THIS_WEEK)
        val next = when (current) {
            WeeklyPriorityTier.THIS_WEEK -> WeeklyPriorityTier.WATCH_TODAY
            WeeklyPriorityTier.WATCH_TODAY -> WeeklyPriorityTier.BACKLOG
            WeeklyPriorityTier.BACKLOG -> WeeklyPriorityTier.THIS_WEEK
        }
        viewModelScope.launch {
            repo.setWeeklyPlanPriority(item.itemKey, next)
            emitToast("Prioridad actualizada: ${next.label}")
        }
    }

    fun removeWeeklyPlanItem(itemKey: String) {
        viewModelScope.launch {
            repo.removeWeeklyPlanItem(itemKey)
            emitToast("Quitado de Mi Plan de la Semana")
        }
    }

    fun refreshWeeklySeriesEpisodes() {
        viewModelScope.launch {
            emitToast("Verificando nuevos episodios en tus series seguidas...")
            repo.refreshWeeklySeriesNewEpisodeBadges(settings.value.tmdbApiKey)
            emitToast("✓ Revisión de episodios completada")
        }
    }

    fun refreshWeeklyCuratedLists() {
        viewModelScope.launch {
            emitToast("Actualizando Semana Zueko, Rankings y Próximos Estrenos...")
            repo.vodEngine.clearCatalogCache()
            loadVodCatalogInternal(MediaType.MOVIE, forceRefresh = true)
            loadVodCatalogInternal(MediaType.SERIES, forceRefresh = true)
            _upcomingReleases.value = runCatching {
                CineCatalogCurator.fetchUpcomingReleases(repo.httpClient, settings.value.tmdbApiKey)
            }.getOrDefault(_upcomingReleases.value)
            emitToast("✓ Cartelera Semana Zueko actualizada")
        }
    }

    fun startCineProVoiceDictation(subTab: CineProSubTab) {
        val target = when (subTab) {
            CineProSubTab.SERIES_CATALOG -> VoiceTargetScreen.SERIES
            CineProSubTab.MOVIES_CATALOG -> VoiceTargetScreen.MOVIES
            else -> VoiceTargetScreen.ZUEKO_AI
        }
        if (target == VoiceTargetScreen.ZUEKO_AI) {
            _showZuekoAiModal.value = true
        }
        startWhisperVoiceRecording(target)
    }

    // --- Selector IA "⚡ Elegir Mejor URL para TV" (Anti-RAM / Anti-Cache + #2 Runner-Up Anti-Cortes) ---

    fun selectAndPlayBestVodUrlForTv(playImmediately: Boolean = true) {
        val currentStreams = _activeVodStreams.value
        val playable = currentStreams.filter {
            !it.requiresExternalApp && !it.isYouTube && (it.directUrl.isNotBlank() || it.isTorrent)
        }
        if (playable.isEmpty()) {
            if (_isLoadingVodStreams.value) {
                emitToast("Esperando fuentes de tus complementos...")
            } else {
                emitToast("No hay fuentes reproducibles aún; instala un complemento Stremio en Fuentes & Ajustes")
            }
            return
        }

        _isAskingStreamAssistant.value = true
        viewModelScope.launch {
            val appCtx = getApplication<Application>()
            val s = settings.value
            val isTv = s.deviceUiMode == DeviceUiMode.TV || ZuekoApplication.isTvOrLowRamDevice(appCtx)
            val liveHealth = BestUrlSelectorEngine.readDeviceHealthTelemetry(appCtx)
            val telemetryResult = BestUrlSelectorEngine.analyzeVodStreamsLiveForTv(
                streams = playable,
                isTvDevice = isTv,
                client = repo.httpClient,
                health = liveHealth
            )

            var chosenStream = playable[telemetryResult?.bestIndex ?: 0]
            val runnerUpStream = telemetryResult?.runnerUpIndex
                ?.takeIf { it in playable.indices }
                ?.let { playable[it] }
            var explanation = telemetryResult?.summaryLineEs?.takeIf { it.isNotBlank() }
                ?: telemetryResult?.reasonEs
                ?: "1080p Español Latino · Seguro para RAM del TV"

            if (s.isStreamAssistantReady && playable.size > 1) {
                val safeCandidates = playable.filter { !BestUrlSelectorEngine.isTorrentOversizedForTv(it, liveHealth) }
                    .ifEmpty { playable }
                    .take(8)
                repo.groqAiService.pickBestStreamForDevice(
                    apiKey = s.groqApiKey,
                    model = s.groqModel,
                    streams = safeCandidates,
                    deviceRamMb = liveHealth.availRamMb,
                    isTvDevice = isTv,
                    bufferProfileLabel = s.bufferProfile.shortLabel,
                    freeDiskMb = liveHealth.freeDiskMb
                ).onSuccess { advice ->
                    val idx = advice.recommendedIndex.coerceIn(0, safeCandidates.lastIndex)
                    chosenStream = safeCandidates[idx]
                    explanation = advice.explanation
                }
            }

            fun isSameStream(a: VodAddonStream, b: VodAddonStream): Boolean {
                return a.addonName == b.addonName &&
                    a.directUrl == b.directUrl &&
                    a.externalOrMagnetUri == b.externalOrMagnetUri &&
                    a.fileIdx == b.fileIdx
            }

            val promoted = chosenStream.copy(isAiRecommended = true)
            val reordered = buildList {
                add(promoted)
                if (runnerUpStream != null && !isSameStream(runnerUpStream, chosenStream)) {
                    add(runnerUpStream.copy(isAiRecommended = false))
                }
                currentStreams.forEach { item ->
                    val isPrimary = isSameStream(item, chosenStream)
                    val isRunnerUp = runnerUpStream != null && isSameStream(item, runnerUpStream)
                    if (!isPrimary && !isRunnerUp) {
                        add(item.copy(isAiRecommended = false))
                    }
                }
            }
            _activeVodStreams.value = reordered
            _aiStreamExplanation.value = explanation
            _isAskingStreamAssistant.value = false
            emitToast("⚡ #1 Mejor URL TV: $explanation")

            if (playImmediately) {
                playVodStream(promoted)
            }
        }
    }

    fun selectBestLiveM3uUrlForTv(preferredChannel: MediaItemEntity?) {
        val allLive = liveChannels.value.ifEmpty {
            allActiveMediaItems.value.filter { it.mediaType == MediaType.LIVE && !it.isDeadSignal }
        }
        if (allLive.isEmpty()) {
            emitToast("Añade una lista M3U primero con '+ Añadir Lista M3U'")
            openAddM3uQuickDialog()
            return
        }

        val targetName = preferredChannel?.cleanTitle?.ifBlank { preferredChannel.title }?.trim().orEmpty()
        val candidates = if (targetName.length >= 3) {
            val baseWord = targetName.split(' ').firstOrNull { it.length >= 3 } ?: targetName
            allLive.filter {
                val c = it.cleanTitle.ifBlank { it.title }
                c.contains(targetName, ignoreCase = true) || c.contains(baseWord, ignoreCase = true)
            }.ifEmpty { listOfNotNull(preferredChannel) + allLive.take(5) }
        } else {
            allLive.take(8)
        }

        emitToast("⚡ Probando latencia HTTP de ${candidates.size.coerceAtMost(8)} señales en vivo...")
        viewModelScope.launch {
            val winnerPair = BestUrlSelectorEngine.selectBestM3uMirrorForTv(candidates, repo.httpClient)
            if (winnerPair != null) {
                val (winnerChannel, info) = winnerPair
                emitToast(info.reasonEs)
                playMediaItem(winnerChannel)
            } else if (preferredChannel != null) {
                playMediaItem(preferredChannel)
            }
        }
    }

    fun selectBestUrlForSelectedM3uDetail() {
        val item = _selectedDetailItem.value ?: return
        val sameTitleMirrors = allActiveMediaItems.value.filter {
            it.mediaType == item.mediaType &&
                it.cleanTitle.ifBlank { it.title }.equals(item.cleanTitle.ifBlank { it.title }, ignoreCase = true)
        }.ifEmpty { listOf(item) }

        if (sameTitleMirrors.size <= 1) {
            playMediaItem(item)
            return
        }
        emitToast("⚡ Analizando ${sameTitleMirrors.size} enlaces M3U para TV...")
        viewModelScope.launch {
            val best = BestUrlSelectorEngine.selectBestM3uMirrorForTv(sameTitleMirrors, repo.httpClient)
            val chosen = best?.first ?: item
            best?.second?.reasonEs?.let { emitToast(it) }
            playMediaItem(chosen)
        }
    }

    fun selectBestUrlInActivePlayer() {
        val curReq = _activePlayback.value ?: return
        if (curReq.mediaType == MediaType.LIVE) {
            autoRescueLiveM3uInPlayer()
            return
        }
        val queue = curReq.streamQueue
        if (queue.size <= 1) {
            emitToast("Esta es la única fuente activa disponible")
            return
        }
        viewModelScope.launch {
            val appCtx = getApplication<Application>()
            val isTv = settings.value.deviceUiMode == DeviceUiMode.TV || ZuekoApplication.isTvOrLowRamDevice(appCtx)
            val liveHealth = BestUrlSelectorEngine.readDeviceHealthTelemetry(appCtx)
            val alternatives = queue.mapIndexed { idx, s -> idx to s }
                .filter { (idx, _) -> idx != curReq.activeStreamIndex }
            val altStreams = alternatives.map { it.second }
            val best = BestUrlSelectorEngine.analyzeVodStreamsLiveForTv(altStreams, isTv, repo.httpClient, liveHealth)
            val chosenPair = alternatives[best?.bestIndex ?: 0]
            best?.reasonEs?.let { emitToast(it) }
            selectStreamByIndexInActivePlayer(chosenPair.first)
        }
    }

    fun autoRescueLiveM3uInPlayer() {
        val curReq = _activePlayback.value ?: return
        // v1.3.0: TV Colombia → next backup signal of the SAME channel first (silent), then next channel.
        if (curReq.isMultiSignalLive) {
            val nextSignal = ColombiaTvEngine.switchToNextSignal(curReq)
            if (nextSignal != null) {
                _activePlayback.value = nextSignal
                return
            }
            // All backup signals exhausted: never zap to another channel unexpectedly; just inform.
            emitToast("📡 '${curReq.title}': ninguna señal responde ahora. Prueba otro canal o pulsa \"Actualizar señales\".")
            return
        }
        val queue = curReq.liveChannelQueue
        if (queue.size <= 1) return
        val cleanCur = curReq.title.replace(Regex("(?i)\\b(FHD|HD|4K|SD|HEVC)\\b"), "").trim()
        val mirrors = allActiveMediaItems.value.filter {
            it.mediaType == MediaType.LIVE &&
                it.streamKey != curReq.streamKey &&
                !it.isDeadSignal &&
                cleanCur.length >= 3 &&
                it.cleanTitle.ifBlank { it.title }.contains(cleanCur.take(10), ignoreCase = true)
        }
        viewModelScope.launch {
            if (mirrors.isNotEmpty()) {
                val winner = BestUrlSelectorEngine.selectBestM3uMirrorForTv(mirrors, repo.httpClient)?.first ?: mirrors.first()
                emitToast("⚡ Auto-Rescate IA: cambiando a espejo '${winner.cleanTitle.ifBlank { winner.title }}'")
                playMediaItem(winner)
            } else {
                val curIdx = queue.indexOfFirst { it.streamKey == curReq.streamKey }
                val nextReq = queue[(curIdx + 1).coerceAtLeast(0) % queue.size]
                switchPlaybackRequest(nextReq.copy(liveChannelQueue = queue))
            }
        }
    }

    // --- Dedicated "✨ ¿Qué ver hoy? (IA)" Daily 5-Pick Section (Local DataStore Cache + Groq AI) ---

    private val _todayForYouMood = MutableStateFlow(TodayForYouMood.AUTO)
    val todayForYouMood: StateFlow<TodayForYouMood> = _todayForYouMood.asStateFlow()

    private val _todayForYouPicks = MutableStateFlow<List<TodayForYouPick>>(emptyList())
    val todayForYouPicks: StateFlow<List<TodayForYouPick>> = _todayForYouPicks.asStateFlow()

    private val _isLoadingTodayForYou = MutableStateFlow(false)
    val isLoadingTodayForYou: StateFlow<Boolean> = _isLoadingTodayForYou.asStateFlow()

    private var todayForYouRotationOffset: Int = 0
    private var todayForYouJob: Job? = null

    private fun buildTodayCacheKey(mood: TodayForYouMood, rotation: Int): String {
        val cal = Calendar.getInstance()
        val dayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(cal.timeInMillis))
        val hr = cal.get(Calendar.HOUR_OF_DAY)
        val bucket = when (hr) {
            in 6..11 -> "MORNING"
            in 12..18 -> "AFTERNOON"
            else -> "NIGHT"
        }
        return "$dayStr|$bucket|${mood.name}|$rotation"
    }

    fun ensureTodayForYouLoaded() {
        if (_todayForYouPicks.value.isNotEmpty() || _isLoadingTodayForYou.value) return
        val mood = _todayForYouMood.value
        val expectedKey = buildTodayCacheKey(mood, todayForYouRotationOffset)
        val s = settings.value
        if (s.cachedTodayForYouKey == expectedKey && s.cachedTodayForYouJson.isNotBlank()) {
            val cached = StremioM3uSeparationGuard.enforcePureStremioTodayPicks(
                ZuekoTasteEngine.deserializeTodayPicksFromJson(s.cachedTodayForYouJson)
            )
            if (cached.isNotEmpty()) {
                _todayForYouPicks.value = cached
                return
            }
        }
        refreshTodayForYouPicks(forceNewRotation = false)
    }

    fun selectTodayForYouMood(mood: TodayForYouMood) {
        if (_todayForYouMood.value == mood && _todayForYouPicks.value.isNotEmpty()) return
        _todayForYouMood.value = mood
        todayForYouRotationOffset = 0
        refreshTodayForYouPicks(forceNewRotation = false)
    }

    fun refreshTodayForYouPicks(forceNewRotation: Boolean = true) {
        if (forceNewRotation) {
            todayForYouRotationOffset += 1
        }
        todayForYouJob?.cancel()
        todayForYouJob = viewModelScope.launch {
            val mood = _todayForYouMood.value
            val cacheKey = buildTodayCacheKey(mood, todayForYouRotationOffset)
            val s = settings.value

            if (!forceNewRotation && s.cachedTodayForYouKey == cacheKey && s.cachedTodayForYouJson.isNotBlank()) {
                val cached = StremioM3uSeparationGuard.enforcePureStremioTodayPicks(
                    ZuekoTasteEngine.deserializeTodayPicksFromJson(s.cachedTodayForYouJson)
                )
                if (cached.isNotEmpty()) {
                    _todayForYouPicks.value = cached
                    return@launch
                }
            }

            // 100% Pure Stremio catalogs only (zero M3U contamination in "¿Qué ver hoy? (IA)")
            val vodPool = StremioM3uSeparationGuard.enforcePureStremioCards(buildAllCatalogCandidatesPool())
            if (vodPool.isEmpty()) return@launch

            val cal = Calendar.getInstance()
            val hr = cal.get(Calendar.HOUR_OF_DAY)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val isWeekend = dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
            val snapshot = tasteSnapshot.value
            val lastFinished = tasteEvents.value
                .firstOrNull { it.completionRatio >= 0.80f || it.quickFeedback == "LOVED" }
                ?.title
                ?: continueWatching.value.firstOrNull { it.imdbId.isNotBlank() }?.let { it.seriesName.ifBlank { it.title } }
                .orEmpty()

            // Instant 0-lag local 5 pure Stremio picks so UI renders immediately without waiting on network
            val localFive = StremioM3uSeparationGuard.enforcePureStremioTodayPicks(
                ZuekoTasteEngine.buildLocalTodayFivePicks(
                    vodCandidates = vodPool,
                    m3uCandidates = emptyList(),
                    snapshot = snapshot,
                    mood = mood,
                    hourOfDay = hr,
                    isWeekend = isWeekend,
                    lastFinishedTitle = lastFinished,
                    rotationOffset = todayForYouRotationOffset
                )
            )
            if (localFive.isNotEmpty()) {
                _todayForYouPicks.value = localFive
                repo.settingsRepo.saveCachedTodayForYou(
                    cacheKey = cacheKey,
                    jsonPayload = ZuekoTasteEngine.serializeTodayPicksToJson(localFive)
                )
            }

            // Enrich with Groq AI in background on Dispatchers.IO if configured
            if (s.isGroqReady) {
                _isLoadingTodayForYou.value = true
                val recentNames = buildList {
                    tasteEvents.value.take(6).forEach { add(it.title) }
                    continueWatching.value.filter { it.imdbId.isNotBlank() }.take(4)
                        .forEach { add(it.seriesName.ifBlank { it.title }) }
                }.distinct()
                val slotEs = ZuekoTasteEngine.describeCurrentTimeSlotEs(hr, isWeekend)
                val shift = if (vodPool.isNotEmpty()) (todayForYouRotationOffset * 5) % vodPool.size else 0
                val rotatedVod = if (vodPool.isNotEmpty()) vodPool.drop(shift) + vodPool.take(shift) else emptyList()

                repo.groqAiService.recommendTodayFivePicks(
                    apiKey = s.groqApiKey,
                    model = s.groqModel,
                    tastePromptContext = snapshot.toCompactGroqPromptContext(),
                    recentHistoryTitles = recentNames,
                    timeOfDaySlotEs = slotEs,
                    mood = mood,
                    vodCandidates = rotatedVod,
                    m3uCandidates = emptyList()
                ).onSuccess { aiPicks ->
                    val pureAiPicks = StremioM3uSeparationGuard.enforcePureStremioTodayPicks(aiPicks)
                    if (pureAiPicks.isNotEmpty()) {
                        val merged = (pureAiPicks + localFive).distinctBy { it.key }.take(5)
                        _todayForYouPicks.value = merged
                        repo.settingsRepo.saveCachedTodayForYou(
                            cacheKey = cacheKey,
                            jsonPayload = ZuekoTasteEngine.serializeTodayPicksToJson(merged)
                        )
                    }
                }
                _isLoadingTodayForYou.value = false
            }
        }
    }

    fun openTodayForYouPick(pick: TodayForYouPick) {
        if (pick.vodCard != null) {
            openVodCatalogItem(pick.vodCard)
        }
    }

    fun setAutoPlayBestUrlAi(enabled: Boolean) {
        viewModelScope.launch {
            repo.settingsRepo.setAutoPlayBestUrlAi(enabled)
            emitToast(
                if (enabled) "⚡ Auto-Play 1-Clic con IA activado"
                else "Auto-Play 1-Clic con IA desactivado"
            )
        }
    }

    // --- "🩺 Diagnóstico Inteligente IA" ("Doctor Zueko AI") + 1-Tap Fixes + Free RAM & Cache Now ---

    private val _doctorReport = MutableStateFlow<DoctorZuekoReport?>(null)
    val doctorReport: StateFlow<DoctorZuekoReport?> = _doctorReport.asStateFlow()

    private val _isRunningDoctorAi = MutableStateFlow(false)
    val isRunningDoctorAi: StateFlow<Boolean> = _isRunningDoctorAi.asStateFlow()

    fun setTurboTvModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.settingsRepo.setTurboTvModeEnabled(enabled)
            if (enabled) {
                repo.settingsRepo.setBufferProfile(BufferProfile.TURBO_INSTANT)
                repo.settingsRepo.setTorrentMaxCacheMb(200)
                emitToast("⚡ Modo Turbo TV activado (Búfer 24 MB + Ventana 200 MB + 60 FPS)")
            } else {
                emitToast("Modo Turbo TV desactivado")
            }
        }
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun freeRamAndAllCachesNow() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val freedBytes = com.zuekotv.app.util.SmartCacheCleaner.cleanTemporaryCachesOnly(
                context = app,
                torrentEngine = repo.torrentEngine,
                isPlaybackActive = _activePlayback.value != null
            )
            _torrentCacheBytes.value = repo.torrentEngine.getCurrentCacheBytes()
            runCatching { System.gc() }
            val totalMb = freedBytes.toDouble() / (1024.0 * 1024.0)
            emitToast(
                String.format(
                    Locale.US,
                    "🧹 Caché temporal liberada (%.1f MB liberados • perfiles, favoritos y M3U intactos)",
                    totalMb
                )
            )
        }
    }

    fun runDoctorZuekoAiNow() {
        if (_isRunningDoctorAi.value) return
        _isRunningDoctorAi.value = true
        viewModelScope.launch {
            val report = runCatching {
                DoctorZuekoEngine.runFullDiagnostics(
                    context = getApplication(),
                    httpClient = repo.httpClient,
                    groqAiService = repo.groqAiService,
                    settings = settings.value,
                    addons = vodAddons.value,
                    m3uSources = sources.value,
                    activeMediaItems = allActiveMediaItems.value
                )
            }.getOrNull()
            if (report != null) {
                _doctorReport.value = report
            } else {
                emitToast("No se pudo completar el diagnóstico en este momento")
            }
            _isRunningDoctorAi.value = false
        }
    }

    fun applyDoctorZuekoFix(fix: DoctorActionFix) {
        viewModelScope.launch {
            when (fix.kind) {
                DoctorActionKind.DISABLE_DEAD_ADDONS -> {
                    fix.targetAddonIds.forEach { id ->
                        repo.dao.setVodAddonEnabled(id, false)
                    }
                    repo.vodEngine.clearCatalogCache()
                    refreshAllAddonAndCatalogRows()
                    emitToast("✓ Addons caídos desactivados")
                }
                DoctorActionKind.CLEAR_CACHE_AND_RAM -> {
                    freeRamAndAllCachesNow()
                }
                DoctorActionKind.RECOVER_GROQ_MODEL -> {
                    val s = settings.value
                    if (s.groqApiKey.isNotBlank()) {
                        repo.groqAiService.testConnection(s.groqApiKey, GroqAiService.MODEL_GPT_OSS_120B)
                        val activeModel = repo.groqAiService.lastResolvedChatModel
                        repo.settingsRepo.setGroqConfig(s.groqApiKey, activeModel)
                        emitToast("✓ Modelo Groq activo sincronizado: $activeModel")
                    }
                }
                DoctorActionKind.ENABLE_TURBO_TV -> {
                    setTurboTvModeEnabled(true)
                }
            }
            delay(350L)
            runDoctorZuekoAiNow()
        }
    }

    // ==========================================================================================
    // v1.3.0 PRO — 🇨🇴 TV Colombia (En Vivo), Mini-Vista, playback memory, quick profiles & phone remote
    // (declared before the trailing init block so every property is initialized before use)
    // ==========================================================================================

    private val colombiaRepo by lazy { ColombiaTvRepository(getApplication(), repo.httpClient) }

    private val _colombiaChannels = MutableStateFlow<List<ColombiaChannel>>(emptyList())
    val colombiaChannels: StateFlow<List<ColombiaChannel>> = _colombiaChannels.asStateFlow()

    private val _colombiaFolder = MutableStateFlow<ColombiaFolder?>(null)
    val colombiaFolder: StateFlow<ColombiaFolder?> = _colombiaFolder.asStateFlow()

    private val _colombiaOnlyActive = MutableStateFlow(false)
    val colombiaOnlyActive: StateFlow<Boolean> = _colombiaOnlyActive.asStateFlow()

    private val _colombiaRefreshing = MutableStateFlow(false)
    val colombiaRefreshing: StateFlow<Boolean> = _colombiaRefreshing.asStateFlow()

    private val _colombiaProbing = MutableStateFlow(false)
    val colombiaProbing: StateFlow<Boolean> = _colombiaProbing.asStateFlow()

    private val _colombiaUpdatedAt = MutableStateFlow(0L)
    val colombiaUpdatedAt: StateFlow<Long> = _colombiaUpdatedAt.asStateFlow()

    private var colombiaHealthCheckedAt = 0L
    private var colombiaSourceCounts: Map<String, Int> = emptyMap()
    private var colombiaRefreshLoopJob: Job? = null
    private var colombiaLoadStarted = false

    /** Instant open from the parsed disk cache (or bundled seed) + 12 h background refresh loop on IO. */
    fun ensureColombiaLoaded() {
        if (colombiaLoadStarted) return
        colombiaLoadStarted = true
        viewModelScope.launch {
            applyColombiaSnapshot(colombiaRepo.loadInstant())
            colombiaRefreshLoopJob?.cancel()
            colombiaRefreshLoopJob = viewModelScope.launch {
                while (true) {
                    if (ColombiaTvEngine.isStale(_colombiaUpdatedAt.value, System.currentTimeMillis())) {
                        refreshColombiaSignalsInternal(silent = true)
                    }
                    delay(COLOMBIA_STALE_CHECK_MS)
                }
            }
        }
    }

    private fun applyColombiaSnapshot(snapshot: ColombiaSnapshot) {
        if (snapshot.channels.isNotEmpty()) _colombiaChannels.value = snapshot.channels
        _colombiaUpdatedAt.value = snapshot.savedAtMs
        colombiaHealthCheckedAt = snapshot.healthCheckedAtMs
        colombiaSourceCounts = snapshot.sourceCounts
    }

    private fun currentColombiaSnapshot(): ColombiaSnapshot = ColombiaSnapshot(
        channels = _colombiaChannels.value,
        savedAtMs = _colombiaUpdatedAt.value,
        sourceCounts = colombiaSourceCounts,
        healthCheckedAtMs = colombiaHealthCheckedAt
    )

    /** Manual "Actualizar señales" button. */
    fun refreshColombiaSignals() {
        ensureColombiaLoaded()
        viewModelScope.launch { refreshColombiaSignalsInternal(silent = false) }
    }

    private suspend fun refreshColombiaSignalsInternal(silent: Boolean) {
        if (_colombiaRefreshing.value) return
        _colombiaRefreshing.value = true
        val before = _colombiaUpdatedAt.value
        val snapshot = runCatching { colombiaRepo.refresh() }.getOrNull()
        _colombiaRefreshing.value = false
        if (snapshot != null) applyColombiaSnapshot(snapshot)
        val fresh = snapshot != null && snapshot.savedAtMs > before
        if (!silent) {
            emitToast(
                if (fresh) "🇨🇴 Señales actualizadas: ${snapshot?.channels?.size ?: 0} canales"
                else "Sin conexión a las fuentes — se mantiene la copia guardada"
            )
        }
        if (fresh && _colombiaOnlyActive.value) probeColombiaHealth(silent = true)
    }

    /** "Solo señales activas": hides dead channels (and runs the silent health probe when stale). */
    fun toggleColombiaOnlyActive() {
        val enabled = !_colombiaOnlyActive.value
        _colombiaOnlyActive.value = enabled
        if (enabled && System.currentTimeMillis() - colombiaHealthCheckedAt > COLOMBIA_HEALTH_TTL_MS) {
            probeColombiaHealth(silent = false)
        }
    }

    private fun probeColombiaHealth(silent: Boolean) {
        if (_colombiaProbing.value || _colombiaChannels.value.isEmpty()) return
        _colombiaProbing.value = true
        viewModelScope.launch {
            val result = runCatching { colombiaRepo.probeHealth(currentColombiaSnapshot()) }.getOrNull()
            _colombiaProbing.value = false
            if (result != null) {
                applyColombiaSnapshot(result)
                if (!silent) {
                    val alive = result.channels.count { it.isAlive }
                    emitToast("✓ $alive de ${result.channels.size} canales con señal activa")
                }
            }
        }
    }

    fun selectColombiaFolder(folder: ColombiaFolder?) {
        _colombiaFolder.value = folder
    }

    fun visibleColombiaChannels(): List<ColombiaChannel> = KidsModeFilter.filterColombia(
        ColombiaTvEngine.filterChannels(_colombiaChannels.value, _colombiaFolder.value, _colombiaOnlyActive.value),
        isKidsProfile.value
    )

    fun playColombiaChannel(channel: ColombiaChannel) {
        val visible = visibleColombiaChannels().ifEmpty { listOf(channel) }
        val queue = ColombiaTvEngine.buildLiveQueue(visible)
        val number = (visible.indexOfFirst { it.key == channel.key } + 1).coerceAtLeast(1)
        val req = ColombiaTvEngine.toPlaybackRequest(channel, channelNumber = number, liveQueue = queue)
        if (req == null) {
            emitToast("Este canal no tiene señales disponibles")
            return
        }
        _isMiniPlayer.value = false
        switchPlaybackRequest(req)
    }

    /** Remote / side-rail shortcut: opens "🇨🇴 TV Colombia" inside the exclusive Listas M3U box. */
    fun openTvColombia() {
        ensureColombiaLoaded()
        _m3uExclusiveSubFilter.value = M3uExclusiveSubFilter.TV_COLOMBIA
        _activeSeriesGroup.value = null
        navigateTo(AppDestination.LIVE_TV)
    }

    /** Tabs of the translucent guide overlay: switch channels across Colombia, Latina, Premium & each active M3U list without mixing. */
    fun buildLiveGuideTabs(current: PlaybackRequest): List<LiveGuideTab> = runCatching {
        val snap = _multiBlockSnapshot.value
        val kids = isKidsProfile.value
        val coQueue = if (snap.colombiaChannels.isNotEmpty()) {
            com.zuekotv.app.data.live.ZuekoMultiBlockIptvEngine.buildLiveQueue(
                KidsModeFilter.filterMultiBlock(snap.colombiaChannels, kids)
            )
        } else {
            ColombiaTvEngine.buildLiveQueue(visibleColombiaChannels())
        }
        val latQueue = com.zuekotv.app.data.live.ZuekoMultiBlockIptvEngine.buildLiveQueue(
            KidsModeFilter.filterMultiBlock(snap.latamChannels, kids)
        )
        val premQueue = com.zuekotv.app.data.live.ZuekoMultiBlockIptvEngine.buildLiveQueue(
            KidsModeFilter.filterMultiBlock(snap.premiumChannels, kids)
        )

        val epgSnapshot = epgMap.value
        fun resolveCurrentEpgTitle(ch: MediaItemEntity): String = runCatching {
            val key = ch.epgChannelId.ifBlank { ch.cleanTitle }.lowercase()
            (epgSnapshot[key] ?: epgSnapshot[ch.title.lowercase()])?.current?.title.orEmpty()
        }.getOrDefault("")

        val userLiveByPlaylist = KidsModeFilter.filterMediaItems(liveChannels.value, kids)
            .groupBy { it.sourceId }
        val perPlaylistTabs = sources.value
            .filter { it.isEnabled }
            .mapNotNull { src ->
                val list = userLiveByPlaylist[src.id].orEmpty().distinctBy { it.streamKey }.take(300)
                if (list.isEmpty()) null
                else {
                    val queue = list.mapIndexed { idx, ch ->
                        PlaybackRequest(
                            streamKey = ch.streamKey,
                            title = ch.cleanTitle.ifBlank { ch.title },
                            subtitle = ch.category,
                            streamUrl = ch.streamUrl,
                            logoUrl = ch.logoUrl,
                            mediaType = MediaType.LIVE,
                            userAgent = ch.userAgent,
                            channelNumber = idx + 1,
                            currentEpgTitle = resolveCurrentEpgTitle(ch)
                        )
                    }
                    LiveGuideTab("📡 ${src.name}", queue, isColombia = false)
                }
            }

        (listOf(
            LiveGuideTab("🇨🇴 TV Colombia", coQueue, isColombia = true),
            LiveGuideTab("🌎 TV Latina", latQueue, isColombia = false),
            LiveGuideTab("⭐ TV Premium", premQueue, isColombia = false)
        ) + perPlaylistTabs).filter { it.channels.isNotEmpty() }
    }.getOrDefault(emptyList())

    /** Guide overlay pick: keeps the queue of the tab it came from so zapping stays inside that list. */
    fun playFromLiveGuide(req: PlaybackRequest, tabQueue: List<PlaybackRequest>) {
        switchPlaybackRequest(req.copy(liveChannelQueue = tabQueue))
    }

    // --- Mini-Vista (same single ExoPlayer instance, never two decoders) ---
    private val _isMiniPlayer = MutableStateFlow(false)
    val isMiniPlayer: StateFlow<Boolean> = _isMiniPlayer.asStateFlow()

    fun canUseMiniPlayer(): Boolean = _activePlayback.value?.mediaType == MediaType.LIVE

    fun setMiniPlayer(enabled: Boolean) {
        _isMiniPlayer.value = enabled && canUseMiniPlayer()
    }

    /** "Explorar lista": keeps the live channel in a corner and opens its list in Listas M3U. */
    fun enterMiniPlayerAndBrowse() {
        val cur = _activePlayback.value ?: return
        if (cur.mediaType != MediaType.LIVE) return
        _isMiniPlayer.value = true
        _m3uExclusiveSubFilter.value = if (ColombiaTvEngine.isColombiaStreamKey(cur.streamKey)) {
            ensureColombiaLoaded()
            M3uExclusiveSubFilter.TV_COLOMBIA
        } else {
            M3uExclusiveSubFilter.LIVE_TV
        }
        navigateTo(AppDestination.LIVE_TV)
    }

    // --- Full playback memory (Room `playback_memory`) ---
    suspend fun loadPlaybackMemory(req: PlaybackRequest): ResolvedPlaybackMemory? {
        if (req.mediaType == MediaType.LIVE) return null
        return withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val content = repo.dao.getPlaybackMemory(PlaybackMemoryPolicy.contentKeyOf(req))
                val seriesKey = PlaybackMemoryPolicy.seriesKeyOf(req)
                val series = if (seriesKey.isNotBlank()) repo.dao.getLatestSeriesPlaybackMemory(seriesKey) else null
                PlaybackMemoryPolicy.resolve(content, series)
            }.getOrNull()
        }
    }

    fun savePlaybackMemory(snapshot: com.zuekotv.app.ui.player.PlaybackMemorySnapshot) {
        if (snapshot.request.mediaType == MediaType.LIVE) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                repo.dao.upsertPlaybackMemory(
                    PlaybackMemoryPolicy.buildRecord(
                        request = snapshot.request,
                        positionMs = snapshot.positionMs,
                        durationMs = snapshot.durationMs,
                        audioTrackLabel = snapshot.audioTrackLabel,
                        audioLang = snapshot.audioLang,
                        subtitleLabel = snapshot.subtitleLabel,
                        subtitleLang = snapshot.subtitleLang,
                        subtitleOffsetMs = snapshot.subtitleOffsetMs
                    )
                )
            }
        }
    }

    // --- v1.3.1 Crash Diagnostics (`filesDir/last_crash.txt` for Doctor Zueko AI & Puente QR) ---
    private val _lastCrashReport = MutableStateFlow("")
    val lastCrashReport: StateFlow<String> = _lastCrashReport.asStateFlow()

    fun refreshLastCrashReport() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _lastCrashReport.value = com.zuekotv.app.util.CrashDiagnosticsLogger.readLastCrash(
                getApplication<Application>().filesDir
            )
        }
    }

    fun clearLastCrashReport() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            com.zuekotv.app.util.CrashDiagnosticsLogger.clearLastCrash(getApplication<Application>().filesDir)
            _lastCrashReport.value = ""
            emitToast("✓ Registro last_crash.txt limpiado")
        }
    }

    // --- Quick profiles: Principal / Niños (Room `user_profile_state`) ---
    val userProfileState: StateFlow<UserProfileStateEntity> = repo.dao.observeUserProfileState()
        .map { it ?: UserProfileStateEntity() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserProfileStateEntity())

    val isKidsProfile: StateFlow<Boolean> = userProfileState
        .map { KidsModeFilter.isKids(it.profileId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // --- v1.4.8 Off-Main-Thread M3U `group-title` Pre-Grouping on Dispatchers.Default ---
    private val _m3uInternalSearchQuery = MutableStateFlow("")
    val m3uInternalSearchQuery: StateFlow<String> = _m3uInternalSearchQuery.asStateFlow()

    private val _m3uFolderSelectionTick = MutableStateFlow(0)

    fun setM3uInternalSearchQuery(query: String) {
        if (_m3uInternalSearchQuery.value != query) {
            _m3uInternalSearchQuery.value = query
            focusMemoryStore.setStringState("m3u_search_query", query)
        }
    }

    fun selectM3uFolderForScope(folderMemoryScopeKey: String, folderName: String) {
        val clean = folderName.ifBlank { com.zuekotv.app.ui.screens.M3uFolderGroupingEngine.ALL_FOLDERS_CHIP }
        focusMemoryStore.setSelectedM3uFolder(folderMemoryScopeKey, clean)
        _m3uFolderSelectionTick.value += 1
    }

    private data class M3uGroupingControlState(
        val subFilter: M3uExclusiveSubFilter,
        val viewingDead: Boolean,
        val effectiveScopeId: Long,
        val kids: Boolean,
        val searchQuery: String,
        val folderTick: Int,
        val playlistNamesById: Map<Long, String>
    )

    val m3uPreGroupedSnapshot: StateFlow<com.zuekotv.app.ui.screens.M3uGroupedTabSnapshot> = combine(
        combine(_m3uExclusiveSubFilter, _viewingDeadFolder, effectiveM3uPlaylistScopeId) { sub, dead, scope ->
            Triple(sub, dead, scope)
        },
        combine(isKidsProfile, _m3uInternalSearchQuery, _m3uFolderSelectionTick) { kids, q, tick ->
            Triple(kids, q, tick)
        },
        sources.map { list -> list.associate { it.id to it.name } }.distinctUntilChanged()
    ) { (sub, dead, scope), (kids, q, tick), namesMap ->
        M3uGroupingControlState(sub, dead, scope, kids, q, tick, namesMap)
    }.flatMapLatest { ctrl ->
        val tabKey = com.zuekotv.app.ui.navigation.NavigationScreenKeys.m3uAddedList(
            ctrl.subFilter,
            if (ctrl.subFilter == M3uExclusiveSubFilter.LIVE_TV) ctrl.viewingDead else false
        )
        val folderScopeKey = "${tabKey}_pl_${ctrl.effectiveScopeId}"
        val requestedFolder = focusMemoryStore.getSelectedM3uFolder(folderScopeKey)

        when (ctrl.subFilter) {
            M3uExclusiveSubFilter.TV_COLOMBIA -> flowOf(
                com.zuekotv.app.ui.screens.M3uGroupedTabSnapshot(
                    subFilter = ctrl.subFilter,
                    viewingDeadFolder = ctrl.viewingDead,
                    tabStorageKey = tabKey,
                    folderMemoryScopeKey = folderScopeKey
                )
            )
            M3uExclusiveSubFilter.LIVE_TV -> combine(liveChannels, epgMap) { chList, epg ->
                val safeList = KidsModeFilter.filterMediaItems(chList, ctrl.kids)
                val entries = com.zuekotv.app.ui.screens.M3uFolderGroupingEngine.fromMediaItems(
                    items = safeList,
                    epgMap = epg,
                    playlistNamesById = ctrl.playlistNamesById
                )
                com.zuekotv.app.ui.screens.M3uFolderGroupingEngine.buildPreGroupedTabSnapshot(
                    subFilter = ctrl.subFilter,
                    viewingDeadFolder = ctrl.viewingDead,
                    tabStorageKey = tabKey,
                    folderMemoryScopeKey = folderScopeKey,
                    entries = entries,
                    requestedSelectedFolder = requestedFolder,
                    searchQuery = ctrl.searchQuery
                )
            }
            M3uExclusiveSubFilter.MOVIES_M3U -> movies.map { mvList ->
                val safeList = KidsModeFilter.filterMediaItems(mvList, ctrl.kids)
                val entries = com.zuekotv.app.ui.screens.M3uFolderGroupingEngine.fromMediaItems(
                    items = safeList,
                    playlistNamesById = ctrl.playlistNamesById
                )
                com.zuekotv.app.ui.screens.M3uFolderGroupingEngine.buildPreGroupedTabSnapshot(
                    subFilter = ctrl.subFilter,
                    viewingDeadFolder = false,
                    tabStorageKey = tabKey,
                    folderMemoryScopeKey = folderScopeKey,
                    entries = entries,
                    requestedSelectedFolder = requestedFolder,
                    searchQuery = ctrl.searchQuery
                )
            }
            M3uExclusiveSubFilter.SERIES_M3U -> seriesGroups.map { grpList ->
                val entries = com.zuekotv.app.ui.screens.M3uFolderGroupingEngine.fromSeriesGroups(
                    groups = grpList,
                    playlistNamesById = ctrl.playlistNamesById
                )
                com.zuekotv.app.ui.screens.M3uFolderGroupingEngine.buildPreGroupedTabSnapshot(
                    subFilter = ctrl.subFilter,
                    viewingDeadFolder = false,
                    tabStorageKey = tabKey,
                    folderMemoryScopeKey = folderScopeKey,
                    entries = entries,
                    requestedSelectedFolder = requestedFolder,
                    searchQuery = ctrl.searchQuery
                )
            }
            M3uExclusiveSubFilter.FAVORITES_M3U -> combine(favorites, epgMap) { favList, epg ->
                val safeList = KidsModeFilter.filterMediaItems(favList, ctrl.kids)
                val entries = com.zuekotv.app.ui.screens.M3uFolderGroupingEngine.fromMediaItems(
                    items = safeList,
                    epgMap = epg,
                    playlistNamesById = ctrl.playlistNamesById
                )
                com.zuekotv.app.ui.screens.M3uFolderGroupingEngine.buildPreGroupedTabSnapshot(
                    subFilter = ctrl.subFilter,
                    viewingDeadFolder = false,
                    tabStorageKey = tabKey,
                    folderMemoryScopeKey = folderScopeKey,
                    entries = entries,
                    requestedSelectedFolder = requestedFolder,
                    searchQuery = ctrl.searchQuery
                )
            }
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            com.zuekotv.app.ui.screens.M3uGroupedTabSnapshot()
        )

    fun switchToKidsProfile(newPin: String = "") {
        viewModelScope.launch {
            val cur = repo.dao.getUserProfileState() ?: UserProfileStateEntity()
            val hash = if (KidsModeFilter.isValidPin(newPin)) KidsModeFilter.hashPin(newPin) else cur.kidsPinHash
            repo.dao.upsertUserProfileState(
                cur.copy(profileId = KidsModeFilter.PROFILE_KIDS, kidsPinHash = hash, updatedAt = System.currentTimeMillis())
            )
            if (_currentDestination.value == AppDestination.SETTINGS) _currentDestination.value = AppDestination.HOME
            emitToast(if (hash.isNotBlank()) "🧸 Perfil Niños activado (salida con PIN)" else "🧸 Perfil Niños activado")
        }
    }

    /** Returns true when the PIN is correct (or no PIN is configured) and the Principal profile is restored. */
    fun exitKidsProfile(pin: String): Boolean {
        val state = userProfileState.value
        if (!KidsModeFilter.verifyPin(pin, state.kidsPinHash)) {
            emitToast("PIN incorrecto")
            return false
        }
        viewModelScope.launch {
            repo.dao.upsertUserProfileState(
                state.copy(profileId = KidsModeFilter.PROFILE_MAIN, updatedAt = System.currentTimeMillis())
            )
            emitToast("👤 Perfil Principal activado")
        }
        return true
    }

    fun setKidsPin(pin: String) {
        if (pin.isNotBlank() && !KidsModeFilter.isValidPin(pin)) {
            emitToast("El PIN debe tener de 4 a 6 dígitos")
            return
        }
        if (isKidsProfile.value) {
            emitToast("🔒 Cambia al perfil Principal para editar el PIN")
            return
        }
        viewModelScope.launch {
            val cur = repo.dao.getUserProfileState() ?: UserProfileStateEntity()
            repo.dao.upsertUserProfileState(
                cur.copy(kidsPinHash = if (pin.isBlank()) "" else KidsModeFilter.hashPin(pin), updatedAt = System.currentTimeMillis())
            )
            emitToast(if (pin.isBlank()) "PIN de Niños eliminado" else "🔐 PIN de salida de Niños guardado")
        }
    }

    /** Kids mode blocks deleting lists/add-ons and opening Settings. Returns true when the action is blocked. */
    private fun blockedByKidsMode(action: String): Boolean {
        if (!isKidsProfile.value) return false
        emitToast("🔒 Perfil Niños: $action está bloqueado. Cambia al perfil Principal.")
        return true
    }

    // --- 📱 Control Remoto Zueko (QR bridge → TV key injection) ---
    private val _remoteKeyEvents = MutableSharedFlow<Int>(extraBufferCapacity = 32)
    val remoteKeyEvents: SharedFlow<Int> = _remoteKeyEvents.asSharedFlow()

    @Volatile
    private var lastRemoteCommandAtMs = 0L

    private fun isRemoteSessionActive(): Boolean =
        lastRemoteCommandAtMs > 0L && System.currentTimeMillis() - lastRemoteCommandAtMs < REMOTE_SESSION_KEEPALIVE_MS

    private suspend fun handleRemoteCommand(cmd: String, arg: String): Result<String> = runCatching {
        lastRemoteCommandAtMs = System.currentTimeMillis()
        withContext(kotlinx.coroutines.Dispatchers.Main) {
            when (cmd.trim().lowercase()) {
                "up" -> { _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_DPAD_UP); "▲" }
                "down" -> { _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_DPAD_DOWN); "▼" }
                "left" -> { _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_DPAD_LEFT); "◀" }
                "right" -> { _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_DPAD_RIGHT); "▶" }
                "ok" -> { _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_DPAD_CENTER); "OK" }
                "back" -> { _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_BACK); "Atrás" }
                "playpause" -> { _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); "Play/Pausa" }
                "home" -> {
                    if (!_isMiniPlayer.value) setMiniPlayer(true)
                    navigateTo(AppDestination.HOME)
                    "Inicio"
                }
                "text" -> {
                    val q = arg.trim().take(120)
                    if (_currentDestination.value != AppDestination.HOME) navigateTo(AppDestination.HOME)
                    setSearchQuery(q)
                    "Buscando en el TV: $q"
                }
                "colombia" -> {
                    if (!_isMiniPlayer.value) setMiniPlayer(true)
                    openTvColombia()
                    "🇨🇴 TV Colombia abierta en el TV"
                }
                "ai" -> {
                    openZuekoAiModal()
                    "✨ Zueko AI abierto en el TV"
                }
                "ping" -> "Conectado a ZUEKO TV"
                else -> throw IllegalArgumentException("Comando no soportado: $cmd")
            }
        }
    }

    // ==========================================================================================
    // v1.4.0 PRO — 3-Block Auto-Updating IPTV (🇨🇴 Colombia + 🌎 Latina + ⭐ Premium),
    //              Centro Zueko AI, Contextual Orbital Roulette & GPU Wallpaper Studio
    // ==========================================================================================

    private val _multiBlockSnapshot = MutableStateFlow(com.zuekotv.app.data.live.MultiBlockIptvSnapshot())
    val multiBlockSnapshot: StateFlow<com.zuekotv.app.data.live.MultiBlockIptvSnapshot> = _multiBlockSnapshot.asStateFlow()

    private val _iptvCountryFilter = MutableStateFlow(com.zuekotv.app.data.live.IptvCountryFilter.ALL)
    val iptvCountryFilter: StateFlow<com.zuekotv.app.data.live.IptvCountryFilter> = _iptvCountryFilter.asStateFlow()

    private val _iptvGenreFilter = MutableStateFlow(com.zuekotv.app.data.live.IptvGenreFilter.ALL)
    val iptvGenreFilter: StateFlow<com.zuekotv.app.data.live.IptvGenreFilter> = _iptvGenreFilter.asStateFlow()

    private val _iptvOnlyActive = MutableStateFlow(false)
    val iptvOnlyActive: StateFlow<Boolean> = _iptvOnlyActive.asStateFlow()

    private val _multiBlockRefreshing = MutableStateFlow(false)
    val multiBlockRefreshing: StateFlow<Boolean> = _multiBlockRefreshing.asStateFlow()

    private val _multiBlockProbing = MutableStateFlow(false)
    val multiBlockProbing: StateFlow<Boolean> = _multiBlockProbing.asStateFlow()

    private var multiBlockRefreshLoopJob: Job? = null
    private var multiBlockLoadStarted = false

    private val _showZuekoAiCenter = MutableStateFlow(false)
    val showZuekoAiCenter: StateFlow<Boolean> = _showZuekoAiCenter.asStateFlow()

    private val _zuekoAiCenterSection = MutableStateFlow(
        com.zuekotv.app.ui.screens.ZuekoAiCenterSection.WHAT_TO_WATCH
    )
    val zuekoAiCenterSection: StateFlow<com.zuekotv.app.ui.screens.ZuekoAiCenterSection> =
        _zuekoAiCenterSection.asStateFlow()

    private val _showContextualRoulette = MutableStateFlow(false)
    val showContextualRoulette: StateFlow<Boolean> = _showContextualRoulette.asStateFlow()

    private val _showWallpaperStudio = MutableStateFlow(false)
    val showWallpaperStudio: StateFlow<Boolean> = _showWallpaperStudio.asStateFlow()

    private val _pendingGalleryTargetStyle =
        MutableStateFlow<com.zuekotv.app.data.model.WallpaperVisualStyle?>(null)

    fun ensureMultiBlockIptvLoaded() {
        if (multiBlockLoadStarted) return
        multiBlockLoadStarted = true
        viewModelScope.launch {
            val instant = runCatching { repo.multiBlockIptvRepo.loadInstant() }.getOrNull()
            if (instant != null) {
                _multiBlockSnapshot.value = instant
            }
            multiBlockRefreshLoopJob?.cancel()
            multiBlockRefreshLoopJob = viewModelScope.launch {
                while (true) {
                    val savedAt = _multiBlockSnapshot.value.savedAtMs
                    if (com.zuekotv.app.data.live.ZuekoMultiBlockIptvEngine.isStale(savedAt, System.currentTimeMillis())) {
                        refreshMultiBlockIptvInternal(silent = true)
                    }
                    delay(COLOMBIA_STALE_CHECK_MS)
                }
            }
        }
    }

    fun refreshMultiBlockIptvNow() {
        ensureMultiBlockIptvLoaded()
        viewModelScope.launch {
            refreshMultiBlockIptvInternal(silent = false)
        }
    }

    private suspend fun refreshMultiBlockIptvInternal(silent: Boolean) {
        if (_multiBlockRefreshing.value) return
        _multiBlockRefreshing.value = true
        val extUrls = settings.value.externalPremiumM3uUrls
        val updated = runCatching {
            repo.multiBlockIptvRepo.refreshAllBlocks(externalPremiumUrls = extUrls)
        }.getOrNull()
        _multiBlockRefreshing.value = false
        if (updated != null) {
            _multiBlockSnapshot.value = updated
            if (!silent) {
                val total = updated.colombiaChannels.size + updated.latamChannels.size + updated.premiumChannels.size
                emitToast("✓ TV Colombia, TV Latina y TV Premium actualizadas ($total canales)")
            }
        } else if (!silent) {
            emitToast("Sin conexión a fuentes remotas — usando canales en caché")
        }
    }

    fun selectIptvCountryFilter(country: com.zuekotv.app.data.live.IptvCountryFilter) {
        _iptvCountryFilter.value = country
    }

    fun selectIptvGenreFilter(genre: com.zuekotv.app.data.live.IptvGenreFilter) {
        _iptvGenreFilter.value = genre
    }

    fun setIptvOnlyActive(onlyActive: Boolean) {
        _iptvOnlyActive.value = onlyActive
        if (onlyActive && !_multiBlockProbing.value) {
            runMultiBlockSmartSignalDoctor()
        }
    }

    fun runMultiBlockSmartSignalDoctor() {
        ensureMultiBlockIptvLoaded()
        if (_multiBlockProbing.value) return
        _multiBlockProbing.value = true
        viewModelScope.launch {
            val checked = runCatching {
                repo.multiBlockIptvRepo.probeTopSignalsHealth(_multiBlockSnapshot.value)
            }.getOrNull()
            _multiBlockProbing.value = false
            if (checked != null) {
                _multiBlockSnapshot.value = checked
                val deadCount = checked.deadUrlTimestamps.size
                emitToast("🩺 Smart Signal Doctor completado ($deadCount URL(s) caídas en caché 6h)")
            }
        }
    }

    fun recordMultiBlockDeadUrl(deadUrl: String) {
        if (deadUrl.isBlank()) return
        viewModelScope.launch {
            runCatching {
                val next = repo.multiBlockIptvRepo.recordDeadSignalUrl(_multiBlockSnapshot.value, deadUrl)
                _multiBlockSnapshot.value = next
            }
        }
    }

    fun playMultiBlockChannel(
        channel: com.zuekotv.app.data.live.MultiBlockChannel,
        signalIndex: Int = 0,
        rowPool: List<com.zuekotv.app.data.live.MultiBlockChannel> = emptyList()
    ) {
        val visiblePool = rowPool.ifEmpty { listOf(channel) }
        val queue = com.zuekotv.app.data.live.ZuekoMultiBlockIptvEngine.buildLiveQueue(visiblePool)
        val chNum = (visiblePool.indexOfFirst { it.key == channel.key } + 1).coerceAtLeast(1)
        val req = com.zuekotv.app.data.live.ZuekoMultiBlockIptvEngine.toPlaybackRequest(
            channel = channel,
            preferredSignalIndex = signalIndex,
            channelNumber = chNum,
            liveQueue = queue
        )
        if (req == null) {
            emitToast("Este canal no tiene señales activas disponibles")
            return
        }
        _isMiniPlayer.value = false
        switchPlaybackRequest(req)
    }

    fun toggleMultiBlockFavorite(channel: com.zuekotv.app.data.live.MultiBlockChannel) {
        viewModelScope.launch {
            val updated = repo.multiBlockIptvRepo.toggleChannelFavorite(_multiBlockSnapshot.value, channel.key)
            _multiBlockSnapshot.value = updated
            val nowFav = channel.key in updated.favoriteKeys
            emitToast(if (nowFav) "★ ${channel.name} guardado en Favoritos" else "${channel.name} quitado de Favoritos")
        }
    }

    fun addExternalPremiumM3uUrl(url: String) {
        val clean = url.trim()
        if (!clean.startsWith("http", ignoreCase = true)) {
            emitToast("Ingresa una URL http:// o https:// válida")
            return
        }
        viewModelScope.launch {
            repo.settingsRepo.addExternalPremiumM3uUrl(clean)
            emitToast("⭐ URL vinculada a TV Premium — sincronizando...")
            refreshMultiBlockIptvInternal(silent = false)
        }
    }

    fun removeExternalPremiumM3uUrl(url: String) {
        viewModelScope.launch {
            repo.settingsRepo.removeExternalPremiumM3uUrl(url)
            emitToast("URL removida de TV Premium")
            refreshMultiBlockIptvInternal(silent = true)
        }
    }

    // --- Centro Zueko AI, Contextual Orbital Roulette & GPU Wallpaper Studio ---

    fun openZuekoAiCenter(
        section: com.zuekotv.app.ui.screens.ZuekoAiCenterSection =
            com.zuekotv.app.ui.screens.ZuekoAiCenterSection.WHAT_TO_WATCH
    ) {
        _zuekoAiCenterSection.value = section
        _showZuekoAiCenter.value = true
        ensureTodayForYouLoaded()
        if (section == com.zuekotv.app.ui.screens.ZuekoAiCenterSection.DOCTOR_AI) {
            refreshLastCrashReport()
        }
    }

    fun closeZuekoAiCenter() {
        _showZuekoAiCenter.value = false
    }

    fun openContextualRoulette() {
        ensureMultiBlockIptvLoaded()
        _showContextualRoulette.value = true
    }

    fun closeContextualRoulette() {
        _showContextualRoulette.value = false
    }

    fun openWallpaperStudio() {
        _showWallpaperStudio.value = true
    }

    fun closeWallpaperStudio() {
        _showWallpaperStudio.value = false
    }

    fun setHomeVisualStyleMode(mode: com.zuekotv.app.data.model.HomeVisualStyleMode) {
        viewModelScope.launch {
            repo.settingsRepo.setHomeVisualStyleMode(mode)
            emitToast("Estilo activo: ${mode.label}")
        }
    }

    fun setUseGlobalFixedWallpaper(useGlobal: Boolean) {
        viewModelScope.launch {
            repo.settingsRepo.setUseGlobalFixedWallpaper(useGlobal)
            emitToast(
                if (useGlobal) "🔒 Fondo fijo global activado para toda la app"
                else "✨ Fondos independientes por estilo activados"
            )
        }
    }

    fun saveStyleWallpaperBinding(
        style: com.zuekotv.app.data.model.WallpaperVisualStyle,
        binding: com.zuekotv.app.data.model.StyleWallpaperBinding
    ) {
        viewModelScope.launch {
            repo.settingsRepo.saveStyleWallpaperBinding(style, binding)
        }
    }

    fun saveWallpaperTransform(
        scopeKey: String,
        config: com.zuekotv.app.data.model.WallpaperTransformConfig
    ) {
        viewModelScope.launch {
            repo.settingsRepo.saveWallpaperTransform(scopeKey, config)
        }
    }

    fun resetWallpaperTransform(scopeKey: String) {
        viewModelScope.launch {
            repo.settingsRepo.resetWallpaperTransform(scopeKey)
            emitToast("Ajustes de fondo restablecidos")
        }
    }

    fun setPendingGalleryTargetStyle(style: com.zuekotv.app.data.model.WallpaperVisualStyle?) {
        _pendingGalleryTargetStyle.value = style
    }

    fun importWallpaperFromGalleryForTarget(uri: Uri) {
        val targetStyle = _pendingGalleryTargetStyle.value
        _pendingGalleryTargetStyle.value = null
        if (targetStyle == null) {
            importWallpaperFromGallery(uri)
            return
        }
        viewModelScope.launch {
            val cached = WallpaperCacheManager.importFromUri(getApplication(), uri)
            if (cached != null) {
                repo.settingsRepo.setCustomWallpaper(
                    rawPath = cached.sharpPath,
                    blurredPath = cached.blurredPath,
                    timestamp = cached.timestamp,
                    keepRandomMode = false,
                    setGlobalPriority = false
                )
                repo.settingsRepo.saveStyleWallpaperBinding(
                    style = targetStyle,
                    binding = com.zuekotv.app.data.model.StyleWallpaperBinding(
                        sourceKind = com.zuekotv.app.data.model.StyleWallpaperSourceKind.CUSTOM_IMAGE,
                        customImagePath = cached.sharpPath
                    )
                )
                emitToast("📸 Imagen propia aplicada a ${targetStyle.label}")
            } else {
                emitToast("No se pudo procesar la imagen seleccionada")
            }
        }
    }

    fun toggleVodCardInWatchlist(card: VodCatalogCardItem) {
        val key = card.imdbId.ifBlank { card.effectiveId }
        if (key.isBlank()) return
        viewModelScope.launch {
            val added = repo.toggleVodWatchlist(
                VodWatchlistEntity(
                    imdbId = key,
                    rawType = card.rawCatalogType,
                    sourceAddonId = card.sourceAddonId,
                    mediaType = card.mediaType,
                    title = card.title,
                    posterUrl = card.posterUrl,
                    backdropUrl = card.backdropUrl,
                    year = card.year,
                    rating = card.rating,
                    genre = card.genre,
                    synopsis = card.synopsis
                )
            )
            emitToast(if (added) "✓ Guardado en Mi Lista" else "Quitado de Mi Lista")
        }
    }

    fun clearTemporaryCachesForDoctor() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val app = getApplication<Application>()
            runCatching { repo.vodEngine.clearCatalogCache() }
            val freedBytes = com.zuekotv.app.util.SmartCacheCleaner.cleanTemporaryCachesOnly(
                context = app,
                torrentEngine = repo.torrentEngine,
                isPlaybackActive = _activePlayback.value != null
            )
            _torrentCacheBytes.value = repo.torrentEngine.getCurrentCacheBytes()
            val totalMb = freedBytes.toDouble() / (1024.0 * 1024.0)
            emitToast(
                String.format(
                    Locale.US,
                    "🧹 Caché temporal liberada (%.1f MB • perfiles, favoritos y M3U intactos)",
                    totalMb
                )
            )
        }
    }

    init {
        refreshLastCrashReport()
        // v1.4.0: Warm up parsed disk cache / APK seeds right after startup and run 12h auto-sync on Dispatchers.IO.
        viewModelScope.launch {
            delay(1_200L)
            ensureMultiBlockIptvLoaded()
            delay(COLOMBIA_WARMUP_DELAY_MS)
            ensureColombiaLoaded()
        }
    }

    fun emitToast(msg: String) {
        _toastEvents.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        playerController.release()
        voiceRecorder.cancelAndCleanup()
        qrServer?.stop()
        colombiaRefreshLoopJob?.cancel()
        multiBlockRefreshLoopJob?.cancel()
        repo.torrentEngine.stopStream(cleanFiles = true)
        GroqAiService.clearTranslatedSubtitlesCache(getApplication<Application>().cacheDir)
    }

    companion object {
        const val NEXT_EPISODE_PREFETCH_TTL_MS = 15L * 60_000L
        const val COLOMBIA_STALE_CHECK_MS = 60L * 60_000L
        const val COLOMBIA_HEALTH_TTL_MS = 6L * 60L * 60_000L
        const val COLOMBIA_WARMUP_DELAY_MS = 4_000L
        const val REMOTE_SESSION_KEEPALIVE_MS = 15L * 60_000L

        fun shouldMarkAsCompleted(positionMs: Long, durationMs: Long, explicitCompleted: Boolean = false): Boolean {
            return explicitCompleted || (durationMs > 30_000L && positionMs >= (durationMs * 90L) / 100L)
        }
    }
}
