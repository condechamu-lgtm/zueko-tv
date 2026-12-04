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
import com.zuekotv.app.ui.screens.WhatToWatchAiDialog
import com.zuekotv.app.ui.splash.CometSplashScreen
import com.zuekotv.app.ui.splash.DeviceModeSetupScreen
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoSpaceDark
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoTheme
import com.zuekotv.app.ui.viewmodel.AppDestination
import com.zuekotv.app.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()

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
    val isInPipMode by viewModel.isInPipMode.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val weatherInfo by viewModel.weatherInfo.collectAsStateWithLifecycle()

    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val liveCount by viewModel.liveCount.collectAsStateWithLifecycle()
    val movieCount by viewModel.movieCount.collectAsStateWithLifecycle()
    val seriesCount by viewModel.seriesCount.collectAsStateWithLifecycle()
    val deadCount by viewModel.deadChannelCount.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val continueWatching by viewModel.continueWatching.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val watchProgressMap by viewModel.watchProgressMap.collectAsStateWithLifecycle()

    val liveCategories by viewModel.liveCategories.collectAsStateWithLifecycle()
    val selectedLiveCat by viewModel.selectedLiveCategory.collectAsStateWithLifecycle()
    val viewingDeadFolder by viewModel.viewingDeadFolder.collectAsStateWithLifecycle()
    val liveChannels by viewModel.liveChannels.collectAsStateWithLifecycle()
    val epgMap by viewModel.epgMap.collectAsStateWithLifecycle()

    val movieCategories by viewModel.movieCategories.collectAsStateWithLifecycle()
    val selectedMovieCat by viewModel.selectedMovieCategory.collectAsStateWithLifecycle()
    val movies by viewModel.movies.collectAsStateWithLifecycle()

    val seriesCategories by viewModel.seriesCategories.collectAsStateWithLifecycle()
    val selectedSeriesCat by viewModel.selectedSeriesCategory.collectAsStateWithLifecycle()
    val seriesGroups by viewModel.seriesGroups.collectAsStateWithLifecycle()
    val activeSeriesGroup by viewModel.activeSeriesGroup.collectAsStateWithLifecycle()
    val activeSeriesEpisodes by viewModel.activeSeriesEpisodes.collectAsStateWithLifecycle()

    val detailItem by viewModel.selectedDetailItem.collectAsStateWithLifecycle()

    val showPinDialog by viewModel.showPinUnlockDialog.collectAsStateWithLifecycle()
    val qrUrl by viewModel.qrServerUrl.collectAsStateWithLifecycle()
    val qrBitmap by viewModel.qrBitmap.collectAsStateWithLifecycle()
    val qrLogs by viewModel.qrRecentLogs.collectAsStateWithLifecycle()

    val showAiDialog by viewModel.showAiDialog.collectAsStateWithLifecycle()
    val aiRecs by viewModel.aiRecommendations.collectAsStateWithLifecycle()
    val isLoadingAi by viewModel.isLoadingAi.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()

    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val apkDownloadPct by viewModel.apkDownloadProgress.collectAsStateWithLifecycle()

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

    // 3. Fullscreen Pro Player when active
    val currentPlay = activePlayback
    if (currentPlay != null) {
        ProPlayerScreen(
            request = currentPlay,
            isInPipMode = isInPipMode,
            onClose = { viewModel.closePlayer() },
            onSwitchRequest = { viewModel.switchPlaybackRequest(it) },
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
                        selected = destination,
                        onSelect = { viewModel.navigateTo(it) }
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        DestinationHost(
                            destination = destination,
                            viewModel = viewModel,
                            settings = settings,
                            weatherInfo = weatherInfo,
                            sources = sources,
                            isSyncing = isSyncing,
                            liveCount = liveCount,
                            movieCount = movieCount,
                            seriesCount = seriesCount,
                            deadCount = deadCount,
                            searchQuery = searchQuery,
                            searchResults = searchResults,
                            continueWatching = continueWatching,
                            favorites = favorites,
                            watchProgressMap = watchProgressMap,
                            liveCategories = liveCategories,
                            selectedLiveCat = selectedLiveCat,
                            viewingDeadFolder = viewingDeadFolder,
                            liveChannels = liveChannels,
                            epgMap = epgMap,
                            movieCategories = movieCategories,
                            selectedMovieCat = selectedMovieCat,
                            movies = movies,
                            seriesCategories = seriesCategories,
                            selectedSeriesCat = selectedSeriesCat,
                            seriesGroups = seriesGroups,
                            activeSeriesGroup = activeSeriesGroup,
                            activeSeriesEpisodes = activeSeriesEpisodes,
                            isCheckingUpdate = isCheckingUpdate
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
                            viewModel = viewModel,
                            settings = settings,
                            weatherInfo = weatherInfo,
                            sources = sources,
                            isSyncing = isSyncing,
                            liveCount = liveCount,
                            movieCount = movieCount,
                            seriesCount = seriesCount,
                            deadCount = deadCount,
                            searchQuery = searchQuery,
                            searchResults = searchResults,
                            continueWatching = continueWatching,
                            favorites = favorites,
                            watchProgressMap = watchProgressMap,
                            liveCategories = liveCategories,
                            selectedLiveCat = selectedLiveCat,
                            viewingDeadFolder = viewingDeadFolder,
                            liveChannels = liveChannels,
                            epgMap = epgMap,
                            movieCategories = movieCategories,
                            selectedMovieCat = selectedMovieCat,
                            movies = movies,
                            seriesCategories = seriesCategories,
                            selectedSeriesCat = selectedSeriesCat,
                            seriesGroups = seriesGroups,
                            activeSeriesGroup = activeSeriesGroup,
                            activeSeriesEpisodes = activeSeriesEpisodes,
                            isCheckingUpdate = isCheckingUpdate
                        )
                    }
                    LiquidBottomNavigation(
                        selected = destination,
                        onSelect = { viewModel.navigateTo(it) }
                    )
                }
            }
        }

        // 5. Modals & Dialogs
        detailItem?.let { item ->
            MediaDetailDialog(
                item = item,
                hasGroqKey = settings.groqApiKey.isNotBlank(),
                onPlayDirect = { viewModel.playMediaItem(item) },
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

        // 6. Floating Liquid Glass Toast Notification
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
                    color = ZuekoCyan,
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
    viewModel: MainViewModel,
    settings: com.zuekotv.app.data.prefs.AppSettingsState,
    weatherInfo: com.zuekotv.app.data.model.WeatherInfo?,
    sources: List<com.zuekotv.app.data.local.PlaylistSourceEntity>,
    isSyncing: Boolean,
    liveCount: Int,
    movieCount: Int,
    seriesCount: Int,
    deadCount: Int,
    searchQuery: String,
    searchResults: List<com.zuekotv.app.data.local.MediaItemEntity>,
    continueWatching: List<com.zuekotv.app.data.local.WatchProgressEntity>,
    favorites: List<com.zuekotv.app.data.local.MediaItemEntity>,
    watchProgressMap: Map<String, com.zuekotv.app.data.local.WatchProgressEntity>,
    liveCategories: List<String>,
    selectedLiveCat: String,
    viewingDeadFolder: Boolean,
    liveChannels: List<com.zuekotv.app.data.local.MediaItemEntity>,
    epgMap: Map<String, com.zuekotv.app.ui.viewmodel.ChannelEpgNowNext>,
    movieCategories: List<String>,
    selectedMovieCat: String,
    movies: List<com.zuekotv.app.data.local.MediaItemEntity>,
    seriesCategories: List<String>,
    selectedSeriesCat: String,
    seriesGroups: List<com.zuekotv.app.data.local.SeriesGroupSummary>,
    activeSeriesGroup: com.zuekotv.app.data.local.SeriesGroupSummary?,
    activeSeriesEpisodes: List<com.zuekotv.app.data.local.MediaItemEntity>,
    isCheckingUpdate: Boolean
) {
    when (destination) {
        AppDestination.HOME -> HomeScreen(
            searchQuery = searchQuery,
            onSearchQueryChange = { viewModel.setSearchQuery(it) },
            searchResults = searchResults,
            continueWatching = continueWatching,
            favorites = favorites,
            liveCount = liveCount,
            movieCount = movieCount,
            seriesCount = seriesCount,
            sourceCount = sources.size,
            weatherInfo = weatherInfo,
            onNavigate = { viewModel.navigateTo(it) },
            onPlayItem = { viewModel.playMediaItem(it) },
            onOpenDetail = { viewModel.openItemDetail(it) },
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
            categories = movieCategories,
            selectedCategory = selectedMovieCat,
            movies = movies,
            onSelectCategory = { viewModel.selectMovieCategory(it) },
            onOpenMovieDetail = { viewModel.openItemDetail(it) },
            isCategoryLocked = { viewModel.isCategoryLocked(MediaType.MOVIE, it) }
        )

        AppDestination.SERIES -> SeriesScreen(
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
            isCheckingUpdate = isCheckingUpdate,
            onSelectDeviceUiMode = { viewModel.selectDeviceUiMode(it, showToastFeedback = true) },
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
    selected: AppDestination,
    onSelect: (AppDestination) -> Unit
) {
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

            AppDestination.entries.forEach { dest ->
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
                            tint = if (isSel || isFocused) ZuekoCyan else ZuekoTextSecondary,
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
    selected: AppDestination,
    onSelect: (AppDestination) -> Unit
) {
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
            AppDestination.entries.forEach { dest ->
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
                            tint = if (isSel || isFocused) ZuekoCyan else ZuekoTextSecondary,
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
