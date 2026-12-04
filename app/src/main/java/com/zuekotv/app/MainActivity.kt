package com.zuekotv.app

import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zuekotv.app.data.model.DeviceUiMode
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.ui.components.CosmicBackgroundLayer
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.components.optionalKeyPanelBlur
import com.zuekotv.app.ui.player.ProPlayerScreen
import com.zuekotv.app.ui.screens.GitHubUpdateDialog
import com.zuekotv.app.ui.screens.HomeScreen
import com.zuekotv.app.ui.screens.LiveTvScreen
import com.zuekotv.app.ui.screens.MediaDetailDialog
import com.zuekotv.app.ui.screens.MoviesScreen
import com.zuekotv.app.ui.screens.ParentalPinDialog
import com.zuekotv.app.ui.screens.QrMagicDialog
import com.zuekotv.app.ui.screens.SeriesScreen
import com.zuekotv.app.ui.screens.SettingsScreen
import com.zuekotv.app.ui.screens.SourcesScreen
import com.zuekotv.app.ui.screens.VodDetailScreenModal
import com.zuekotv.app.ui.screens.WhatToWatchAiDialog
import com.zuekotv.app.ui.splash.CometSplashScreen
import com.zuekotv.app.ui.splash.DeviceModeSetupScreen
import com.zuekotv.app.ui.theme.LocalDynamicAccentColor
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoSpaceDark
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoTheme
import com.zuekotv.app.ui.viewmodel.AppDestination
import com.zuekotv.app.ui.viewmodel.MainViewModel
import com.zuekotv.app.util.DynamicAccentExtractor
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()

            var bgAccent by remember { mutableStateOf(ZuekoCyan) }
            LaunchedEffect(
                settings.dynamicAccentEnabled,
                settings.presetWallpaper,
                settings.bundledWallpaper,
                settings.customWallpaperPath,
                settings.wallpaperTimestamp
            ) {
                bgAccent = DynamicAccentExtractor.extractForBackground(context, settings)
            }

            // Enforce landscape lock in TV mode and flexible rotation in Mobile/Tablet mode
            LaunchedEffect(settings.deviceUiMode, activePlayback != null) {
                if (activePlayback == null) {
                    when (settings.deviceUiMode) {
                        DeviceUiMode.TV -> {
                            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }
                        DeviceUiMode.MOBILE -> {
                            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        }
                        DeviceUiMode.UNSET -> Unit
                    }
                }
            }

            ZuekoTheme(
                glassOpacity = settings.glassOpacity,
                enableRealBlur = settings.enableRealBlurAndroid12,
                dynamicAccentColor = bgAccent,
                deviceUiMode = settings.deviceUiMode
            ) {
                ZuekoRootApp(viewModel = viewModel)
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val playing = viewModel.activePlayback.value != null
        val uiMode = viewModel.settings.value.deviceUiMode
        val isTv = uiMode == DeviceUiMode.TV ||
            (uiMode == DeviceUiMode.UNSET && packageManager.hasSystemFeature("android.software.leanback"))
        if (playing && !isTv && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.setPipMode(isInPictureInPictureMode)
    }
}

@Composable
private fun ZuekoRootApp(viewModel: MainViewModel) {
    val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()
    val torrentSessionState by viewModel.torrentSessionState.collectAsStateWithLifecycle()
    val isInPipMode by viewModel.isInPipMode.collectAsStateWithLifecycle()

    val vodAddons by viewModel.vodAddons.collectAsStateWithLifecycle()
    val vodWatchlist by viewModel.vodWatchlist.collectAsStateWithLifecycle()
    val watchProgressMap by viewModel.watchProgressMap.collectAsStateWithLifecycle()

    val activeVodDetail by viewModel.activeVodDetail.collectAsStateWithLifecycle()
    val isLoadingVodMeta by viewModel.isLoadingVodMeta.collectAsStateWithLifecycle()
    val selectedVodEpisode by viewModel.selectedVodEpisode.collectAsStateWithLifecycle()
    val activeVodStreams by viewModel.activeVodStreams.collectAsStateWithLifecycle()
    val isLoadingVodStreams by viewModel.isLoadingVodStreams.collectAsStateWithLifecycle()

    val detailItem by viewModel.selectedDetailItem.collectAsStateWithLifecycle()

    val showPinDialog by viewModel.showPinUnlockDialog.collectAsStateWithLifecycle()
    val qrUrl by viewModel.qrServerUrl.collectAsStateWithLifecycle()
    val qrBitmap by viewModel.qrBitmap.collectAsStateWithLifecycle()
    val qrLogs by viewModel.qrRecentLogs.collectAsStateWithLifecycle()

    val showAiDialog by viewModel.showAiDialog.collectAsStateWithLifecycle()
    val rouletteFilter by viewModel.rouletteFilter.collectAsStateWithLifecycle()
    val currentRoulettePick by viewModel.currentRoulettePick.collectAsStateWithLifecycle()
    val aiRecs by viewModel.aiRecommendations.collectAsStateWithLifecycle()
    val isLoadingAi by viewModel.isLoadingAi.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()

    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val apkDownloadPct by viewModel.apkDownloadProgress.collectAsStateWithLifecycle()
    val dynamicAccent = LocalDynamicAccentColor.current

    var toastMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            toastMessage = msg
            delay(3_200L)
            if (toastMessage == msg) toastMessage = null
        }
    }

    // 1. Immersive Video + Transparent ZUEKO TV Logo Intro Splash
    if (showSplash) {
        CometSplashScreen(onFinished = { viewModel.dismissSplash() })
        return
    }

    // Wait until DataStore finishes initial read before deciding whether to show first-run selector
    if (!settings.isLoaded) {
        Box(modifier = Modifier.fillMaxSize().background(ZuekoSpaceDark))
        return
    }

    // 2. First-run Device Mode Selector (Celular / Tablet vs. Televisor / Google TV)
    if (settings.deviceUiMode == DeviceUiMode.UNSET) {
        DeviceModeSetupScreen(
            settings = settings,
            onSelectMode = { chosen ->
                viewModel.selectDeviceUiMode(chosen, showToastFeedback = true)
            }
        )
        return
    }

    // 3. Fullscreen Pro Player when active (unmounts background & grids completely for 100% GPU/RAM focus)
    val currentPlay = activePlayback
    if (currentPlay != null) {
        ProPlayerScreen(
            request = currentPlay,
            torrentState = torrentSessionState,
            bufferProfile = settings.bufferProfile,
            voiceBoostEnabled = settings.voiceBoostEnabled,
            onToggleVoiceBoost = { viewModel.setVoiceBoostEnabled(it) },
            subtitleSize = settings.subtitleSize,
            subtitleColor = settings.subtitleColor,
            subtitleBg = settings.subtitleBg,
            onUpdateSubtitleStyle = { sz, col, bg -> viewModel.updateSubtitleStyle(sz, col, bg) },
            isInPipMode = isInPipMode,
            onClose = { viewModel.closePlayer() },
            onSwitchRequest = { viewModel.switchPlaybackRequest(it) },
            onPlayNextVodEpisode = { meta, ep -> viewModel.playNextVodEpisodeFromPlayer(meta, ep) },
            onRecallLastChannel = { viewModel.recallPreviousLiveChannel() },
            onMarkDeadChannel = { key -> viewModel.markChannelDeadSignal(key, true) },
            onSaveProgress = { req, pos, dur, done ->
                viewModel.recordPlaybackProgress(req, pos, dur, done)
            }
        )
        return
    }

    val isTv = LocalIsTvDevice.current
    val config = LocalConfiguration.current
    val useSideRail = isTv || config.screenWidthDp >= 700
    val visibleDestinations = remember(settings.cineOnlyMode) {
        AppDestination.entries.filter { !(settings.cineOnlyMode && it == AppDestination.LIVE_TV) }
    }

    val showVodDetailModal = isLoadingVodMeta || activeVodDetail != null
    val hasActiveModal = detailItem != null || qrUrl.isNotBlank() || showPinDialog || showAiDialog || availableUpdate != null

    Box(modifier = Modifier.fillMaxSize()) {
        // 4. Cached 60 FPS Cosmic / Bundled / Custom Background + adaptive Navigation Layout
        Box(modifier = Modifier.fillMaxSize().optionalKeyPanelBlur(hasActiveModal)) {
            CosmicBackgroundLayer(settings = settings)

            if (useSideRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.systemBars)
                ) {
                    LiquidSideNavigation(
                        destinations = visibleDestinations,
                        selected = destination,
                        onSelect = { viewModel.navigateTo(it) }
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        DestinationHost(
                            destination = destination,
                            viewModel = viewModel
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        DestinationHost(
                            destination = destination,
                            viewModel = viewModel
                        )
                    }
                    LiquidBottomNavigation(
                        destinations = visibleDestinations,
                        selected = destination,
                        onSelect = { viewModel.navigateTo(it) }
                    )
                }
            }
        }

        // 5. Fullscreen VOD Detail Modal (Liquid Glass + D-Pad + Seasons/Episodes + Parallel Add-on Streams)
        if (showVodDetailModal) {
            val enabledStreamAddonCount = remember(vodAddons) {
                vodAddons.count { it.isEnabled && it.supportsStream }
            }
            val inWatchlist = remember(activeVodDetail?.imdbId, vodWatchlist) {
                val id = activeVodDetail?.imdbId.orEmpty()
                id.isNotBlank() && vodWatchlist.any { it.imdbId == id }
            }
            VodDetailScreenModal(
                meta = activeVodDetail,
                isLoadingMeta = isLoadingVodMeta,
                selectedEpisode = selectedVodEpisode,
                streams = activeVodStreams,
                isLoadingStreams = isLoadingVodStreams,
                installedAddonCount = enabledStreamAddonCount,
                isInWatchlist = inWatchlist,
                dynamicAccentEnabled = settings.dynamicAccentEnabled,
                watchProgressMap = watchProgressMap,
                onSelectEpisode = { viewModel.selectVodEpisode(it) },
                onPlayStream = { stream, fromStart -> viewModel.playVodStream(stream, forceFromStart = fromStart) },
                onResumeQuick = { fromStart -> viewModel.resumeCurrentVodDetail(forceFromStart = fromStart) },
                onToggleWatchlist = { viewModel.toggleActiveVodWatchlist() },
                onToggleEpisodeWatched = { ep, watched -> viewModel.toggleVodEpisodeWatched(ep, watched) },
                onRefreshStreams = { viewModel.refreshActiveVodStreams() },
                onGoToAddonSettings = { viewModel.navigateToVodAddonSettings() },
                onShowToast = { viewModel.emitToast(it) },
                onDismiss = { viewModel.closeVodDetail() }
            )
        }

        // 6. M3U Detail & Utility Dialogs
        detailItem?.let { item ->
            val savedPos = watchProgressMap[item.streamKey]
                ?.takeIf { !it.isCompleted }
                ?.positionMs ?: 0L

            MediaDetailDialog(
                item = item,
                hasGroqKey = settings.groqApiKey.isNotBlank(),
                savedProgressMs = savedPos,
                onPlayDirect = { viewModel.playMediaItem(item, forceFromStart = false) },
                onPlayFromStart = { viewModel.playMediaItem(item, forceFromStart = true) },
                onToggleFavorite = { viewModel.toggleFavorite(item) },
                onGenerateAiSynopsis = { viewModel.generateMissingSynopsisForSelected() },
                onDismiss = { viewModel.closeItemDetail() }
            )
        }

        if (qrUrl.isNotBlank()) {
            QrMagicDialog(
                serverUrl = qrUrl,
                qrBitmap = qrBitmap,
                recentLogs = qrLogs,
                onDismiss = { viewModel.stopQrMagicServer() }
            )
        }

        if (showPinDialog) {
            ParentalPinDialog(
                onVerifyPin = { viewModel.submitParentalPin(it) },
                onDismiss = { viewModel.dismissPinDialog() }
            )
        }

        if (showAiDialog) {
            WhatToWatchAiDialog(
                currentRoulettePick = currentRoulettePick,
                rouletteFilter = rouletteFilter,
                onSelectRouletteFilter = { viewModel.selectRouletteFilter(it) },
                onSpinRouletteAgain = { viewModel.spinRouletteAgain() },
                onWatchRoulettePick = { viewModel.watchRoulettePick(it) },
                hasGroqKey = settings.groqApiKey.isNotBlank(),
                recommendations = aiRecs,
                isLoading = isLoadingAi,
                errorText = aiError,
                onSelectMood = { viewModel.requestAiRecommendations(it) },
                onPlayRecommendation = { viewModel.playAiRecommendation(it) },
                onDismiss = { viewModel.closeWhatToWatchDialog() }
            )
        }

        availableUpdate?.let { rel ->
            GitHubUpdateDialog(
                release = rel,
                downloadProgress = apkDownloadPct,
                onConfirmUpdate = { viewModel.downloadAndInstallUpdate(rel) },
                onDismiss = { viewModel.dismissUpdateDialog() }
            )
        }

        // 7. Floating Liquid Glass Toast Notification
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (useSideRail) 24.dp else 88.dp)
        ) {
            GlassPanel(shape = RoundedCornerShape(50), extraOpacityBoost = 0.50f) {
                Text(
                    text = toastMessage.orEmpty(),
                    color = dynamicAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun DestinationHost(
    destination: AppDestination,
    viewModel: MainViewModel
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val weatherInfo by viewModel.weatherInfo.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()

    val liveCount by viewModel.liveCount.collectAsStateWithLifecycle()
    val movieCount by viewModel.movieCount.collectAsStateWithLifecycle()
    val seriesCount by viewModel.seriesCount.collectAsStateWithLifecycle()
    val deadCount by viewModel.deadChannelCount.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val homeVodSearchResults by viewModel.homeVodSearchResults.collectAsStateWithLifecycle()
    val continueWatching by viewModel.continueWatching.collectAsStateWithLifecycle()
    val vodWatchlist by viewModel.vodWatchlist.collectAsStateWithLifecycle()
    val movieWatchlist by viewModel.movieWatchlist.collectAsStateWithLifecycle()
    val seriesWatchlist by viewModel.seriesWatchlist.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val watchProgressMap by viewModel.watchProgressMap.collectAsStateWithLifecycle()

    val liveCategories by viewModel.liveCategories.collectAsStateWithLifecycle()
    val selectedLiveCat by viewModel.selectedLiveCategory.collectAsStateWithLifecycle()
    val viewingDeadFolder by viewModel.viewingDeadFolder.collectAsStateWithLifecycle()
    val liveChannels by viewModel.liveChannels.collectAsStateWithLifecycle()
    val epgMap by viewModel.epgMap.collectAsStateWithLifecycle()

    val movieSectionFilter by viewModel.movieSectionFilter.collectAsStateWithLifecycle()
    val movieCatalogRows by viewModel.movieCatalogRows.collectAsStateWithLifecycle()
    val isLoadingMovieCatalog by viewModel.isLoadingMovieCatalog.collectAsStateWithLifecycle()
    val movieCatalogSearch by viewModel.movieCatalogSearch.collectAsStateWithLifecycle()
    val movieCatalogSearchResults by viewModel.movieCatalogSearchResults.collectAsStateWithLifecycle()
    val movieCategories by viewModel.movieCategories.collectAsStateWithLifecycle()
    val selectedMovieCat by viewModel.selectedMovieCategory.collectAsStateWithLifecycle()
    val movies by viewModel.movies.collectAsStateWithLifecycle()

    val seriesSectionFilter by viewModel.seriesSectionFilter.collectAsStateWithLifecycle()
    val seriesCatalogRows by viewModel.seriesCatalogRows.collectAsStateWithLifecycle()
    val isLoadingSeriesCatalog by viewModel.isLoadingSeriesCatalog.collectAsStateWithLifecycle()
    val seriesCatalogSearch by viewModel.seriesCatalogSearch.collectAsStateWithLifecycle()
    val seriesCatalogSearchResults by viewModel.seriesCatalogSearchResults.collectAsStateWithLifecycle()
    val seriesCategories by viewModel.seriesCategories.collectAsStateWithLifecycle()
    val selectedSeriesCat by viewModel.selectedSeriesCategory.collectAsStateWithLifecycle()
    val seriesGroups by viewModel.seriesGroups.collectAsStateWithLifecycle()
    val activeSeriesGroup by viewModel.activeSeriesGroup.collectAsStateWithLifecycle()
    val activeSeriesEpisodes by viewModel.activeSeriesEpisodes.collectAsStateWithLifecycle()

    val vodAddons by viewModel.vodAddons.collectAsStateWithLifecycle()
    val addonDiagnostics by viewModel.addonDiagnostics.collectAsStateWithLifecycle()
    val testingAddonId by viewModel.testingAddonId.collectAsStateWithLifecycle()
    val isInstallingAddon by viewModel.isInstallingAddon.collectAsStateWithLifecycle()
    val focusAddonsTick by viewModel.focusAddonsInSettingsTick.collectAsStateWithLifecycle()
    val torrentCacheBytes by viewModel.torrentCacheBytes.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()

    when (destination) {
        AppDestination.HOME -> HomeScreen(
            cineOnlyMode = settings.cineOnlyMode,
            searchQuery = searchQuery,
            onSearchQueryChange = { viewModel.setSearchQuery(it) },
            searchResults = searchResults,
            vodCatalogSearchResults = homeVodSearchResults,
            continueWatching = continueWatching,
            vodWatchlist = vodWatchlist,
            favorites = favorites,
            liveCount = liveCount,
            movieCount = movieCount,
            seriesCount = seriesCount,
            sourceCount = sources.size,
            weatherInfo = weatherInfo,
            onNavigate = { viewModel.navigateTo(it) },
            onPlayItem = { viewModel.playMediaItem(it) },
            onOpenDetail = { viewModel.openItemDetail(it) },
            onOpenVodCatalogItem = { viewModel.openVodCatalogItem(it) },
            onResumeProgress = { viewModel.playFromWatchProgress(it) },
            onRemoveProgress = { viewModel.removeFromContinueWatching(it) },
            onOpenQrMagic = { viewModel.startQrMagicServer() },
            onOpenWhatToWatchAi = { viewModel.openWhatToWatchDialog() },
            onLoadDemoCatalog = { viewModel.loadOpenDemoContent() }
        )

        AppDestination.LIVE_TV -> LiveTvScreen(
            categories = liveCategories,
            selectedCategory = selectedLiveCat,
            viewingDeadFolder = viewingDeadFolder,
            deadChannelCount = deadCount,
            channels = liveChannels,
            epgMap = epgMap,
            onSelectCategory = { viewModel.selectLiveCategory(it) },
            onToggleDeadFolder = { viewModel.toggleDeadFolderView(it) },
            onPlayChannel = { viewModel.playMediaItem(it) },
            onPlayMultiview = { ch ->
                val partner = liveChannels.firstOrNull { it.streamKey != ch.streamKey }
                viewModel.playMediaItem(ch, partner)
            },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onSetDeadSignal = { key, dead -> viewModel.markChannelDeadSignal(key, dead) },
            isCategoryLocked = { viewModel.isCategoryLocked(MediaType.LIVE, it) }
        )

        AppDestination.MOVIES -> MoviesScreen(
            sectionFilter = movieSectionFilter,
            onSelectSectionFilter = { viewModel.selectMovieSectionFilter(it) },
            catalogRows = movieCatalogRows,
            isLoadingCatalog = isLoadingMovieCatalog,
            catalogSearchQuery = movieCatalogSearch,
            onCatalogSearchChange = { viewModel.setMovieCatalogSearch(it) },
            catalogSearchResults = movieCatalogSearchResults,
            onRefreshCatalog = { viewModel.refreshCatalog(MediaType.MOVIE, force = true) },
            onOpenCatalogItem = { viewModel.openVodCatalogItem(it) },
            onGoToAddonSettings = { viewModel.navigateToVodAddonSettings() },
            watchlistItems = movieWatchlist,
            categories = movieCategories,
            selectedCategory = selectedMovieCat,
            movies = movies,
            onSelectCategory = { viewModel.selectMovieCategory(it) },
            onOpenMovieDetail = { viewModel.openItemDetail(it) },
            isCategoryLocked = { viewModel.isCategoryLocked(MediaType.MOVIE, it) }
        )

        AppDestination.SERIES -> SeriesScreen(
            sectionFilter = seriesSectionFilter,
            onSelectSectionFilter = { viewModel.selectSeriesSectionFilter(it) },
            catalogRows = seriesCatalogRows,
            isLoadingCatalog = isLoadingSeriesCatalog,
            catalogSearchQuery = seriesCatalogSearch,
            onCatalogSearchChange = { viewModel.setSeriesCatalogSearch(it) },
            catalogSearchResults = seriesCatalogSearchResults,
            onRefreshCatalog = { viewModel.refreshCatalog(MediaType.SERIES, force = true) },
            onOpenCatalogItem = { viewModel.openVodCatalogItem(it) },
            onGoToAddonSettings = { viewModel.navigateToVodAddonSettings() },
            watchlistItems = seriesWatchlist,
            categories = seriesCategories,
            selectedCategory = selectedSeriesCat,
            seriesGroups = seriesGroups,
            activeGroup = activeSeriesGroup,
            episodes = activeSeriesEpisodes,
            watchProgressMap = watchProgressMap,
            onSelectCategory = { viewModel.selectSeriesCategory(it) },
            onOpenSeriesGroup = { viewModel.openSeriesGroup(it) },
            onCloseSeriesGroup = { viewModel.closeSeriesGroup() },
            onPlayEpisode = { viewModel.playMediaItem(it) },
            onToggleEpisodeWatched = { ep, w -> viewModel.toggleEpisodeWatched(ep, w) },
            isCategoryLocked = { viewModel.isCategoryLocked(MediaType.SERIES, it) }
        )

        AppDestination.SOURCES -> SourcesScreen(
            sources = sources,
            isSyncing = isSyncing,
            onOpenQrMagic = { viewModel.startQrMagicServer() },
            onAddM3uUrl = { n, u, epg, ua, cua, hrs -> viewModel.addM3uUrl(n, u, epg, ua, cua, hrs) },
            onAddM3uFile = { n, uri, ua, cua -> viewModel.addM3uFile(n, uri, ua, cua) },
            onSyncSource = { viewModel.syncSingleSource(it) },
            onToggleLockSource = { src ->
                viewModel.requireParentalUnlock { viewModel.toggleSourceParentalLock(src) }
            },
            onDeleteSource = { viewModel.deleteSource(it) },
            onShowToast = { viewModel.emitToast(it) }
        )

        AppDestination.SETTINGS -> SettingsScreen(
            settings = settings,
            vodAddons = vodAddons,
            addonDiagnostics = addonDiagnostics,
            testingAddonId = testingAddonId,
            isInstallingAddon = isInstallingAddon,
            focusVodAddonsTrigger = focusAddonsTick,
            torrentCacheBytes = torrentCacheBytes,
            isCheckingUpdate = isCheckingUpdate,
            onSelectDeviceUiMode = { viewModel.selectDeviceUiMode(it, showToastFeedback = true) },
            onToggleCineOnlyMode = { viewModel.setCineOnlyMode(it) },
            onSelectBufferProfile = { viewModel.setBufferProfile(it) },
            onSelectTorrentMaxPeers = { viewModel.setTorrentMaxPeers(it) },
            onClearTorrentCacheNow = { viewModel.clearTorrentCacheNow() },
            onRefreshTorrentCacheSize = { viewModel.refreshTorrentCacheSize() },
            onInstallVodAddon = { viewModel.installVodAddon(it) },
            onToggleVodAddon = { id, enabled -> viewModel.toggleVodAddon(id, enabled) },
            onDeleteVodAddon = { viewModel.deleteVodAddon(it) },
            onTestVodAddon = { viewModel.testVodAddon(it) },
            onToggleHideBaseCatalog = { viewModel.setHideBaseCatalog(it) },
            onSaveTmdbApiKey = { viewModel.saveTmdbApiKey(it) },
            onToggleRandomWallpaper = { viewModel.setRandomWallpaperEnabled(it) },
            onSelectRandomWallpaperInterval = { viewModel.setRandomWallpaperInterval(it) },
            onRotateRandomWallpaperNow = { viewModel.rotateRandomWallpaperNow() },
            onToggleDynamicAccent = { viewModel.setDynamicAccentEnabled(it) },
            onUpdateGlassOpacity = { viewModel.updateGlassOpacity(it) },
            onUpdateBackgroundDim = { viewModel.updateBackgroundDim(it) },
            onUpdateBackgroundBlur = { viewModel.updateBackgroundBlur(it) },
            onSelectPresetWallpaper = { viewModel.selectPresetWallpaper(it) },
            onSelectBundledWallpaper = { viewModel.selectBundledWallpaper(it) },
            onImportGalleryWallpaper = { viewModel.importWallpaperFromGallery(it) },
            onRemoveCustomWallpaper = { viewModel.removeCustomWallpaper() },
            onOpenQrMagic = { viewModel.startQrMagicServer() },
            onToggleRealBlur12 = { viewModel.setRealBlurAndroid12(it) },
            onRequirePinBeforeAction = { action -> viewModel.requireParentalUnlock(action) },
            onSaveParentalPin = { viewModel.updateParentalPin(it) },
            onExportBackup = { viewModel.exportBackupToUri(it) },
            onImportBackup = { viewModel.importBackupFromUri(it) },
            onSaveGroqSettings = { k, m -> viewModel.saveGroqSettings(k, m) },
            onToggleAutoCheckUpdates = { viewModel.setAutoCheckUpdates(it) },
            onCheckUpdatesNow = { viewModel.checkUpdatesManually() },
            onShowToast = { viewModel.emitToast(it) }
        )
    }
}

private fun iconForDestination(dest: AppDestination): ImageVector = when (dest) {
    AppDestination.HOME -> Icons.Default.Home
    AppDestination.LIVE_TV -> ZuekoIcons.LiveTv
    AppDestination.MOVIES -> ZuekoIcons.Movie
    AppDestination.SERIES -> ZuekoIcons.Series
    AppDestination.SOURCES -> ZuekoIcons.Playlists
    AppDestination.SETTINGS -> Icons.Default.Settings
}

@Composable
private fun LiquidSideNavigation(
    destinations: List<AppDestination>,
    selected: AppDestination,
    onSelect: (AppDestination) -> Unit
) {
    val accent = LocalDynamicAccentColor.current
    GlassPanel(
        modifier = Modifier
            .fillMaxHeight()
            .width(205.dp)
            .padding(12.dp),
        shape = RoundedCornerShape(24.dp),
        extraOpacityBoost = 0.08f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.zueko_logo),
                contentDescription = "ZUEKO TV",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
            Spacer(Modifier.height(4.dp))

            destinations.forEach { dest ->
                val isSel = selected == dest
                GlassFocusableCard(
                    onClick = { onSelect(dest) },
                    selected = isSel,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { isFocused ->
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = iconForDestination(dest),
                            contentDescription = dest.label,
                            tint = if (isSel || isFocused) accent else ZuekoTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = dest.label,
                            color = if (isSel || isFocused) Color.White else ZuekoTextSecondary,
                            fontWeight = if (isSel || isFocused) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidBottomNavigation(
    destinations: List<AppDestination>,
    selected: AppDestination,
    onSelect: (AppDestination) -> Unit
) {
    val accent = LocalDynamicAccentColor.current
    GlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        shape = RoundedCornerShape(22.dp),
        extraOpacityBoost = 0.22f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val isSel = selected == dest
                val shortLabel = when (dest) {
                    AppDestination.LIVE_TV -> "En Vivo"
                    else -> dest.label
                }
                GlassFocusableCard(
                    onClick = { onSelect(dest) },
                    selected = isSel,
                    shape = RoundedCornerShape(14.dp),
                    focusScale = 1.03f
                ) { isFocused ->
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = iconForDestination(dest),
                            contentDescription = shortLabel,
                            tint = if (isSel || isFocused) accent else ZuekoTextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = shortLabel,
                            color = if (isSel || isFocused) Color.White else ZuekoTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (isSel || isFocused) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
