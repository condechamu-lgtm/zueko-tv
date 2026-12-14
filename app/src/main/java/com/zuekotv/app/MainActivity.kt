package com.zuekotv.app

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.zIndex
import com.zuekotv.app.data.model.PlaybackRequest
import com.zuekotv.app.ui.components.FocusPreviewHost
import com.zuekotv.app.ui.components.FocusPreviewStrip
import com.zuekotv.app.ui.components.LocalFocusPreviewHost
import com.zuekotv.app.util.KidsModeFilter
import com.zuekotv.app.ui.screens.ColombiaLivePane
import com.zuekotv.app.ui.screens.QuickProfileSwitcher
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.focusGroup
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.CineProSubTab
import com.zuekotv.app.data.model.DeviceUiMode
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.SettingsHubSubTab
import com.zuekotv.app.data.model.SmartFolderKind
import com.zuekotv.app.ui.components.CosmicBackgroundLayer
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.IsolatedAtmosphereBackground
import com.zuekotv.app.ui.components.TopStatusBar
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.components.optionalKeyPanelBlur
import com.zuekotv.app.ui.player.ProPlayerScreen
import com.zuekotv.app.ui.screens.AddM3uQuickDialog
import com.zuekotv.app.ui.screens.AddonConfigureDialog
import com.zuekotv.app.ui.screens.AddonHubScreenModal
import com.zuekotv.app.ui.screens.AiExplanationDialog
import com.zuekotv.app.ui.screens.CineProScreen
import com.zuekotv.app.ui.screens.GitHubUpdateDialog
import com.zuekotv.app.ui.screens.HomeScreen
import com.zuekotv.app.ui.screens.LiveTvScreen
import com.zuekotv.app.ui.screens.LowStorageTorrentWarningDialog
import com.zuekotv.app.ui.screens.MediaDetailDialog
import com.zuekotv.app.ui.screens.MoviesCleanGridScreen
import com.zuekotv.app.ui.screens.OrbitalRouletteDialog
import com.zuekotv.app.ui.screens.ParentalPinDialog
import com.zuekotv.app.ui.screens.ProfileAiScreen
import com.zuekotv.app.ui.screens.QrMagicDialog
import com.zuekotv.app.ui.screens.SettingsScreen
import com.zuekotv.app.ui.screens.VodDetailScreenModal
import com.zuekotv.app.ui.screens.VoiceDictationOverlayDialog
import com.zuekotv.app.ui.screens.WhatIsItAboutAiDialog
import com.zuekotv.app.ui.screens.WhatToWatchAiDialog
import com.zuekotv.app.ui.screens.ZuekoAiAssistantDialog
import com.zuekotv.app.ui.screens.ZuekoAiOrbitalFab
import com.zuekotv.app.ui.splash.CometSplashScreen
import com.zuekotv.app.ui.splash.DeviceModeSetupScreen
import com.zuekotv.app.ui.theme.LocalDynamicAccentColor
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoCyberGlass
import com.zuekotv.app.ui.theme.ZuekoCyberGlassElevated
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoSpaceDark
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoTheme
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.ui.viewmodel.AppDestination
import com.zuekotv.app.ui.viewmodel.MainViewModel
import com.zuekotv.app.ui.viewmodel.VoiceTargetScreen
import com.zuekotv.app.util.DynamicAccentExtractor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@androidx.compose.runtime.Immutable
private data class ThemeShellSlice(
    val glassOpacity: Float,
    val enableRealBlur: Boolean,
    val deviceUiMode: DeviceUiMode,
    val dynamicAccentEnabled: Boolean
)

/**
 * Strips 1-minute random wallpaper rotation fields from UI shell settings so that
 * `BackgroundAtmosphereEngine`'s 60s timer NEVER recomposes TopStatusBar, Side Rail, grids, or D-Pad focus.
 */
private fun com.zuekotv.app.data.prefs.AppSettingsState.withoutWallpaperTickFields(): com.zuekotv.app.data.prefs.AppSettingsState {
    return copy(
        bundledWallpaper = BundledWallpaper.PACK_01,
        bundledBlurredPath = "",
        customWallpaperPath = "",
        customBlurredPath = "",
        wallpaperTimestamp = 0L
    )
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN)

        setContent {
            val context = LocalContext.current
            val themeSliceFlow = remember(viewModel.settings) {
                viewModel.settings.map { s ->
                    ThemeShellSlice(
                        glassOpacity = s.glassOpacity,
                        enableRealBlur = s.enableRealBlurAndroid12,
                        deviceUiMode = s.deviceUiMode,
                        dynamicAccentEnabled = s.dynamicAccentEnabled
                    )
                }.distinctUntilChanged()
            }
            val themeSlice by themeSliceFlow.collectAsStateWithLifecycle(
                initialValue = ThemeShellSlice(
                    glassOpacity = viewModel.settings.value.glassOpacity,
                    enableRealBlur = viewModel.settings.value.enableRealBlurAndroid12,
                    deviceUiMode = viewModel.settings.value.deviceUiMode,
                    dynamicAccentEnabled = viewModel.settings.value.dynamicAccentEnabled
                )
            )
            val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()

            var bgAccent by remember { mutableStateOf(ZuekoSky) }
            LaunchedEffect(themeSlice.dynamicAccentEnabled, themeSlice.deviceUiMode) {
                val isTvMode = themeSlice.deviceUiMode == DeviceUiMode.TV || ZuekoApplication.isTvOrLowRamDevice(context)
                bgAccent = if (isTvMode || !themeSlice.dynamicAccentEnabled) {
                    ZuekoSky
                } else {
                    DynamicAccentExtractor.extractForBackground(context, viewModel.settings.value)
                }
            }

            // Enforce landscape lock in TV mode, flexible rotation in Mobile/Tablet mode,
            // and Android 12+ smooth auto-enter Picture-in-Picture when going Home on mobile
            LaunchedEffect(themeSlice.deviceUiMode, activePlayback != null) {
                val isTvMode = themeSlice.deviceUiMode == DeviceUiMode.TV ||
                    (themeSlice.deviceUiMode == DeviceUiMode.UNSET && packageManager.hasSystemFeature("android.software.leanback"))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val canAutoPip = activePlayback != null &&
                        !isTvMode &&
                        !viewModel.playerController.audioOnlyBackgroundKeepAlive
                    runCatching {
                        setPictureInPictureParams(
                            PictureInPictureParams.Builder()
                                .setAspectRatio(Rational(16, 9))
                                .setAutoEnterEnabled(canAutoPip)
                                .build()
                        )
                    }
                }
                if (activePlayback == null) {
                    when (themeSlice.deviceUiMode) {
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
                glassOpacity = themeSlice.glassOpacity,
                enableRealBlur = themeSlice.enableRealBlur,
                dynamicAccentColor = bgAccent,
                deviceUiMode = themeSlice.deviceUiMode
            ) {
                ZuekoRootApp(viewModel = viewModel)
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.playerController.audioOnlyBackgroundKeepAlive) {
            return
        }
        val playing = viewModel.activePlayback.value != null
        val uiMode = viewModel.settings.value.deviceUiMode
        val isTv = uiMode == DeviceUiMode.TV ||
            (uiMode == DeviceUiMode.UNSET && packageManager.hasSystemFeature("android.software.leanback"))
        if (playing && !isTv && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (viewModel.isMiniPlayer.value) {
                viewModel.setMiniPlayer(false)
            }
            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(true)
            }
            runCatching { enterPictureInPictureMode(builder.build()) }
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
    val kidsProfile by viewModel.isKidsProfile.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val uiSettingsFlow = remember(viewModel.settings) {
        viewModel.settings.map { it.withoutWallpaperTickFields() }.distinctUntilChanged()
    }
    val settings by uiSettingsFlow.collectAsStateWithLifecycle(
        initialValue = viewModel.settings.value.withoutWallpaperTickFields()
    )
    val weatherInfo by viewModel.weatherInfo.collectAsStateWithLifecycle()
    val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()
    val torrentSessionState by viewModel.torrentSessionState.collectAsStateWithLifecycle()
    val isInPipMode by viewModel.isInPipMode.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()

    val vodAddons by viewModel.vodAddons.collectAsStateWithLifecycle()
    val vodWatchlist by viewModel.vodWatchlist.collectAsStateWithLifecycle()
    val weeklyPlanItems by viewModel.weeklyPlanItems.collectAsStateWithLifecycle()
    val tasteEvents by viewModel.tasteEvents.collectAsStateWithLifecycle()
    val tasteSnapshot by viewModel.tasteSnapshot.collectAsStateWithLifecycle()
    val watchProgressMap by viewModel.watchProgressMap.collectAsStateWithLifecycle()

    val activeHubAddon by viewModel.activeHubAddon.collectAsStateWithLifecycle()
    val hubCatalogSpecs by viewModel.hubCatalogSpecs.collectAsStateWithLifecycle()
    val selectedHubSpec by viewModel.selectedHubSpec.collectAsStateWithLifecycle()
    val selectedHubFilterOption by viewModel.selectedHubFilterOption.collectAsStateWithLifecycle()
    val hubItemsRaw by viewModel.hubItems.collectAsStateWithLifecycle()
    val hubItems = remember(hubItemsRaw, kidsProfile) { KidsModeFilter.filterVod(hubItemsRaw, kidsProfile) }
    val isLoadingHub by viewModel.isLoadingHub.collectAsStateWithLifecycle()
    val isLoadingMoreHub by viewModel.isLoadingMoreHub.collectAsStateWithLifecycle()
    val canLoadMoreHub by viewModel.canLoadMoreHub.collectAsStateWithLifecycle()

    val configuringAddon by viewModel.configuringAddon.collectAsStateWithLifecycle()
    val configureAddonUrl by viewModel.configureAddonUrl.collectAsStateWithLifecycle()
    val configureBridgeUrl by viewModel.configureBridgeUrl.collectAsStateWithLifecycle()
    val configureQrBitmap by viewModel.configureQrBitmap.collectAsStateWithLifecycle()

    val activeVodDetail by viewModel.activeVodDetail.collectAsStateWithLifecycle()
    val isLoadingVodMeta by viewModel.isLoadingVodMeta.collectAsStateWithLifecycle()
    val selectedVodEpisode by viewModel.selectedVodEpisode.collectAsStateWithLifecycle()
    val activeVodStreams by viewModel.activeVodStreams.collectAsStateWithLifecycle()
    val isLoadingVodStreams by viewModel.isLoadingVodStreams.collectAsStateWithLifecycle()
    val isAskingStreamAssistant by viewModel.isAskingStreamAssistant.collectAsStateWithLifecycle()
    val aiStreamExplanation by viewModel.aiStreamExplanation.collectAsStateWithLifecycle()

    val showWhatIsItAboutDialog by viewModel.showWhatIsItAboutDialog.collectAsStateWithLifecycle()
    val whatIsItAboutInfo by viewModel.whatIsItAboutInfo.collectAsStateWithLifecycle()
    val isLoadingWhatIsItAbout by viewModel.isLoadingWhatIsItAbout.collectAsStateWithLifecycle()
    val whatIsItAboutError by viewModel.whatIsItAboutError.collectAsStateWithLifecycle()

    val lowStorageTorrentPrompt by viewModel.lowStorageTorrentPrompt.collectAsStateWithLifecycle()

    val isRecordingVoice by viewModel.isRecordingVoice.collectAsStateWithLifecycle()
    val isTranscribingVoice by viewModel.isTranscribingVoice.collectAsStateWithLifecycle()
    val voiceAmplitude by viewModel.voiceAmplitude.collectAsStateWithLifecycle()
    val voiceElapsedSec by viewModel.voiceElapsedSec.collectAsStateWithLifecycle()

    val showZuekoAiModal by viewModel.showZuekoAiModal.collectAsStateWithLifecycle()
    val zuekoAiQuery by viewModel.zuekoAiQuery.collectAsStateWithLifecycle()
    val isLoadingZuekoAi by viewModel.isLoadingZuekoAi.collectAsStateWithLifecycle()
    val zuekoAiAnswer by viewModel.zuekoAiAnswer.collectAsStateWithLifecycle()
    val zuekoAiMatchedM3u by viewModel.zuekoAiMatchedM3u.collectAsStateWithLifecycle()
    val zuekoAiMatchedVod by viewModel.zuekoAiMatchedVod.collectAsStateWithLifecycle()
    val isCleaningM3uWithAi by viewModel.isCleaningM3uWithAi.collectAsStateWithLifecycle()

    val showAddM3uQuickDialog by viewModel.showAddM3uQuickDialog.collectAsStateWithLifecycle()
    val showOrbitalRouletteDialog by viewModel.showOrbitalRouletteDialog.collectAsStateWithLifecycle()
    val orbitalRouletteMode by viewModel.orbitalRouletteMode.collectAsStateWithLifecycle()
    val orbitalRoulettePick by viewModel.orbitalRoulettePick.collectAsStateWithLifecycle()
    val isLoadingOrbitalRoulette by viewModel.isLoadingOrbitalRoulette.collectAsStateWithLifecycle()

    // v1.4.0 PRO: Centro Zueko AI, Contextual Orbital Roulette & GPU Wallpaper Studio
    val showZuekoAiCenter by viewModel.showZuekoAiCenter.collectAsStateWithLifecycle()
    val zuekoAiCenterSection by viewModel.zuekoAiCenterSection.collectAsStateWithLifecycle()
    val showContextualRoulette by viewModel.showContextualRoulette.collectAsStateWithLifecycle()
    val showWallpaperStudio by viewModel.showWallpaperStudio.collectAsStateWithLifecycle()

    val aiErrorTitle by viewModel.aiErrorExplanationTitle.collectAsStateWithLifecycle()
    val aiErrorExplanation by viewModel.aiErrorExplanationText.collectAsStateWithLifecycle()
    val isLoadingAiErrorExplanation by viewModel.isLoadingAiErrorExplanation.collectAsStateWithLifecycle()

    val detailItem by viewModel.selectedDetailItem.collectAsStateWithLifecycle()

    val showPinDialog by viewModel.showPinUnlockDialog.collectAsStateWithLifecycle()
    val qrUrl by viewModel.qrServerUrl.collectAsStateWithLifecycle()
    val qrBitmap by viewModel.qrBitmap.collectAsStateWithLifecycle()
    val qrLogs by viewModel.qrRecentLogs.collectAsStateWithLifecycle()

    val showAiDialog by viewModel.showAiDialog.collectAsStateWithLifecycle()
    val rouletteFilter by viewModel.rouletteFilter.collectAsStateWithLifecycle()
    val selectedMoodChip by viewModel.selectedMoodChip.collectAsStateWithLifecycle()
    val currentRoulettePick by viewModel.currentRoulettePick.collectAsStateWithLifecycle()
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

    // v1.3.0 "📱 Control Remoto Zueko": phone D-Pad / OK / Atrás injected as real key events (same focus path as the TV remote).
    val hostActivity = context as? ComponentActivity
    LaunchedEffect(hostActivity) {
        val act = hostActivity ?: return@LaunchedEffect
        viewModel.remoteKeyEvents.collect { code ->
            if (code == android.view.KeyEvent.KEYCODE_BACK) {
                act.onBackPressedDispatcher.onBackPressed()
            } else {
                act.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code))
                act.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, code))
            }
        }
    }

    // Voice Search Orchestration: Groq Whisper (16kHz mono AAC) with automatic Android RecognizerIntent fallback
    var pendingVoiceTarget by remember { mutableStateOf(VoiceTargetScreen.HOME) }

    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
            .orEmpty()
        if (spoken.isNotBlank()) {
            viewModel.applyDictatedQuery(spoken, pendingVoiceTarget)
        }
    }

    val launchSystemSpeechFallback: (VoiceTargetScreen) -> Unit = { target ->
        pendingVoiceTarget = target
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla para buscar en ZUEKO TV")
        }
        runCatching {
            speechRecognizerLauncher.launch(intent)
        }.onFailure {
            viewModel.emitToast("Dictado del sistema no disponible; activa Groq Whisper en Ajustes")
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (!viewModel.startWhisperVoiceRecording(pendingVoiceTarget)) {
                launchSystemSpeechFallback(pendingVoiceTarget)
            }
        } else {
            viewModel.emitToast("Permiso de micrófono denegado")
        }
    }

    val triggerVoiceSearch: (VoiceTargetScreen) -> Unit = { target ->
        pendingVoiceTarget = target
        if (settings.isWhisperReady) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                if (!viewModel.startWhisperVoiceRecording(target)) {
                    launchSystemSpeechFallback(target)
                }
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            launchSystemSpeechFallback(target)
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

    // 3. v1.3.1 Stable Root Container (ZERO movableContentOf!):
    //    - Fullscreen video (`fullscreenPlayerActive`) unmounts the App Shell for 100% GPU/RAM focus.
    //    - Mini-Vista (`miniActive`) mounts the App Shell underneath while the SAME fixed player slot shrinks
    //      to a corner card via Modifier changes alone (AndroidView(PlayerView) is NEVER reparented).
    val currentPlay = activePlayback
    val isMiniPlayerFlag by viewModel.isMiniPlayer.collectAsStateWithLifecycle()
    val miniActive = currentPlay != null && isMiniPlayerFlag &&
        currentPlay.mediaType == MediaType.LIVE && !isInPipMode
    val fullscreenPlayerActive = currentPlay != null && !miniActive

    val isTv = LocalIsTvDevice.current
    val config = LocalConfiguration.current
    val useSideRail = isTv || config.screenWidthDp >= 700
    val visibleDestinations = remember(settings.cineOnlyMode) {
        AppDestination.PRIMARY_DOCK_TABS.filter { !(settings.cineOnlyMode && it == AppDestination.LIVE_TV) }
    }

    val studioGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importWallpaperFromGalleryForTarget(uri)
        }
    }

    val showVodDetailModal = isLoadingVodMeta || activeVodDetail != null
    val hasActiveModal = detailItem != null || qrUrl.isNotBlank() || showPinDialog || showAiDialog ||
        showZuekoAiModal || showZuekoAiCenter || showContextualRoulette || showWallpaperStudio ||
        showAddM3uQuickDialog || showOrbitalRouletteDialog ||
        availableUpdate != null || configuringAddon != null ||
        isRecordingVoice || isTranscribingVoice || aiErrorTitle != null || lowStorageTorrentPrompt != null

    val activeVisualStyle = remember(destination, settings.homeVisualStyleMode) {
        com.zuekotv.app.ui.components.resolveActiveWallpaperVisualStyle(destination, settings.homeVisualStyleMode)
    }

    val topSectionLabel = when {
        showVodDetailModal -> activeVodDetail?.title?.take(28)?.ifBlank { "Detalles" } ?: "Detalles"
        activeHubAddon != null -> activeHubAddon?.name?.take(26) ?: "Add-on"
        else -> destination.label
    }

    // v1.3.0 Franja de Vista Previa (TV only): cards report focus; the strip debounces 1.0 s on its own.
    val focusPreviewHost = remember { FocusPreviewHost() }
    val previewDestination = destination == AppDestination.HOME || destination == AppDestination.MOVIES ||
        destination == AppDestination.CINE_PRO || destination == AppDestination.SERIES || destination == AppDestination.EXPLORE

    val navigateToTopOrSideDest: (AppDestination) -> Unit = { target ->
        if (showVodDetailModal) viewModel.closeVodDetail()
        if (activeHubAddon != null) viewModel.closeAddonHub()
        if (target == AppDestination.SERIES) {
            viewModel.selectCineProSubTab(CineProSubTab.SERIES_CATALOG)
        }
        viewModel.navigateTo(target)
    }

    val blockingOverlayActive = fullscreenPlayerActive || showVodDetailModal || hasActiveModal
    var prevBlockingOverlayActive by remember { mutableStateOf(blockingOverlayActive) }
    var prevBlockingDestination by remember { mutableStateOf(destination) }
    var prevHubAddonId by remember { mutableStateOf<Long?>(activeHubAddon?.id) }

    LaunchedEffect(blockingOverlayActive, activeHubAddon?.id, destination) {
        val resolveTargetKey: (Long?) -> String = { hubId ->
            val m3uSub = viewModel.m3uExclusiveSubFilter.value
            val deadView = viewModel.viewingDeadFolder.value
            val hideDef = com.zuekotv.app.ui.screens.M3uFolderGroupingEngine.shouldHideDefaultPublicIptvRows(
                subFilter = m3uSub,
                userM3uSourceCount = viewModel.sources.value.size,
                userLiveChannelCount = viewModel.liveChannels.value.size,
                viewingDeadFolder = deadView
            )
            com.zuekotv.app.ui.navigation.NavigationScreenKeys.resolveActiveBaseScreenKey(
                destination = destination,
                cineProSubTab = viewModel.cineProSubTab.value,
                m3uSubFilter = m3uSub,
                viewingDeadFolder = deadView,
                hideDefaultPublicIptvRows = hideDef,
                activeM3uSeriesName = viewModel.activeSeriesGroup.value?.seriesName,
                activeHubAddonId = hubId
            )
        }
        val sameDest = prevBlockingDestination == destination
        val overlayJustClosed = prevBlockingOverlayActive && !blockingOverlayActive && sameDest
        val hubJustClosed = prevHubAddonId != null && activeHubAddon == null && !blockingOverlayActive && sameDest
        if (overlayJustClosed) {
            viewModel.focusMemoryStore.requestReturnFocusRestore(resolveTargetKey(activeHubAddon?.id))
        } else if (hubJustClosed) {
            viewModel.focusMemoryStore.requestReturnFocusRestore(resolveTargetKey(null))
        }
        prevBlockingOverlayActive = blockingOverlayActive
        prevHubAddonId = activeHubAddon?.id
        prevBlockingDestination = destination
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Transparent)) {
    if (!fullscreenPlayerActive) {
    CompositionLocalProvider(
        LocalFocusPreviewHost provides (if (isTv && previewDestination) focusPreviewHost else null),
        com.zuekotv.app.ui.navigation.LocalNavigationFocusMemory provides viewModel.focusMemoryStore
    ) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Transparent)) {
        // 4A. Base Layer (zIndex 0f): Isolated Dynamic Atmosphere Background (Included WebP / Custom Photo / Per-Style GPU Canvas)
        IsolatedAtmosphereBackground(
            settingsFlow = viewModel.settings,
            activeVisualStyle = activeVisualStyle,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(0f)
        )

        // 4B. Rigid Root Shell (zIndex 1f, strictly Color.Transparent so base wallpaper is never occluded)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f)
                .background(Color.Transparent)
                .windowInsetsPadding(WindowInsets.systemBars)
                .then(if (isTv) Modifier else Modifier.optionalKeyPanelBlur(hasActiveModal))
        ) {
            TopStatusBar(
                sectionLabel = topSectionLabel,
                weatherInfo = weatherInfo,
                onOpenZuekoAiSearch = {
                    viewModel.openZuekoAiCenter(com.zuekotv.app.ui.screens.ZuekoAiCenterSection.PLOT_SEARCH)
                },
                onStartVoiceSearch = { triggerVoiceSearch(VoiceTargetScreen.ZUEKO_AI) },
                currentDestination = destination,
                onNavigateTab = navigateToTopOrSideDest,
                onOpenZuekoAiCenter = { viewModel.openZuekoAiCenter() },
                onOpenWallpaperStudio = { viewModel.openWallpaperStudio() },
                isKidsProfile = kidsProfile,
                onToggleProfileQuick = { navigateToTopOrSideDest(AppDestination.PROFILE_AI) }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.Transparent)
            ) {
                if (useSideRail) {
                    val fixedContentStartPad = if (isTv) 80.dp else 226.dp
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Transparent)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = fixedContentStartPad)
                                .zIndex(1f)
                                .background(Color.Transparent)
                        ) {
                            DestinationHost(
                                destination = destination,
                                viewModel = viewModel,
                                onStartVoiceDictation = triggerVoiceSearch
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxHeight()
                                .zIndex(3f)
                        ) {
                            CyberOrbitalSideRail(
                                destinations = visibleDestinations,
                                selected = destination,
                                cineOnlyMode = settings.cineOnlyMode,
                                onSelect = navigateToTopOrSideDest,
                                onSelectSubItem = { subItem ->
                                    if (showVodDetailModal) viewModel.closeVodDetail()
                                    if (activeHubAddon != null) viewModel.closeAddonHub()
                                    subItem.m3uSubFilter?.let { m3uSub ->
                                        viewModel.selectM3uExclusiveSubFilter(m3uSub)
                                    }
                                    subItem.liveFolder?.let { folder ->
                                        viewModel.selectM3uExclusiveSubFilter(com.zuekotv.app.data.model.M3uExclusiveSubFilter.LIVE_TV)
                                        viewModel.selectLiveSmartFolder(
                                            if (folder == SmartFolderKind.ALL_LISTS) null else folder
                                        )
                                    }
                                    subItem.cineSubTab?.let { tab ->
                                        viewModel.selectCineProSubTab(tab)
                                    }
                                    subItem.settingsTab?.let { tab ->
                                        viewModel.selectSettingsHubSubTab(tab)
                                    }
                                    viewModel.navigateTo(subItem.parent)
                                },
                                onOpenSearch = {
                                    if (showVodDetailModal) viewModel.closeVodDetail()
                                    if (activeHubAddon != null) viewModel.closeAddonHub()
                                    viewModel.openZuekoAiCenter(com.zuekotv.app.ui.screens.ZuekoAiCenterSection.PLOT_SEARCH)
                                },
                                onOpenAddons = {
                                    if (showVodDetailModal) viewModel.closeVodDetail()
                                    if (activeHubAddon != null) viewModel.closeAddonHub()
                                    viewModel.selectSettingsHubSubTab(SettingsHubSubTab.STREMIO_ADDONS)
                                    viewModel.navigateTo(AppDestination.SETTINGS)
                                },
                                onOpenZuekoAi = { viewModel.openZuekoAiCenter() }
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Transparent)
                    ) {
                        DestinationHost(
                            destination = destination,
                            viewModel = viewModel,
                            onStartVoiceDictation = triggerVoiceSearch
                        )

                        CyberOrbitalFloatingDock(
                            destinations = visibleDestinations,
                            selected = destination,
                            onSelect = { viewModel.navigateTo(it) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                // 6. Dedicated Add-on Hub Sheet (Strictly inside Content Area below 52.dp TopStatusBar)
                activeHubAddon?.let { hubAddon ->
                    AddonHubScreenModal(
                        addon = hubAddon,
                        catalogSpecs = hubCatalogSpecs,
                        selectedSpec = selectedHubSpec,
                        selectedFilterOption = selectedHubFilterOption,
                        items = hubItems,
                        isLoading = isLoadingHub,
                        isLoadingMore = isLoadingMoreHub,
                        canLoadMore = canLoadMoreHub,
                        onSelectSpec = { viewModel.selectHubSpec(it) },
                        onSelectFilterOption = { viewModel.selectHubFilterOption(it) },
                        onLoadMore = { viewModel.loadMoreHubItems() },
                        onOpenItem = { viewModel.openVodCatalogItem(it) },
                        onConfigureAddon = { viewModel.openAddonConfigure(it) },
                        onDismiss = { viewModel.closeAddonHub() }
                    )
                }

                // 7. Two-Column VOD Detail Sheet (Strictly inside Content Area below 52.dp TopStatusBar!)
                if (showVodDetailModal) {
                    val enabledStreamAddonCount = remember(vodAddons) {
                        vodAddons.count { it.isEnabled && it.supportsStream }
                    }
                    val inWatchlist = remember(activeVodDetail?.imdbId, vodWatchlist) {
                        val id = activeVodDetail?.imdbId.orEmpty()
                        id.isNotBlank() && vodWatchlist.any { it.imdbId == id }
                    }
                    val inWeeklyPlan = remember(activeVodDetail?.imdbId, weeklyPlanItems) {
                        val id = activeVodDetail?.imdbId.orEmpty()
                        id.isNotBlank() && weeklyPlanItems.any { it.itemKey == id || it.imdbId == id }
                    }
                    val curTasteFeedback = remember(activeVodDetail?.imdbId, tasteEvents) {
                        val id = activeVodDetail?.imdbId.orEmpty()
                        tasteEvents.firstOrNull { it.itemKey == id }?.quickFeedback.orEmpty()
                    }
                    VodDetailScreenModal(
                        meta = activeVodDetail,
                        isLoadingMeta = isLoadingVodMeta,
                        selectedEpisode = selectedVodEpisode,
                        streams = activeVodStreams,
                        isLoadingStreams = isLoadingVodStreams,
                        installedAddonCount = enabledStreamAddonCount,
                        isInWatchlist = inWatchlist,
                        isInWeeklyPlan = inWeeklyPlan,
                        currentTasteFeedback = curTasteFeedback,
                        isGroqReady = settings.isGroqReady,
                        isStreamAssistantReady = settings.isStreamAssistantReady,
                        isAskingStreamAssistant = isAskingStreamAssistant,
                        aiStreamExplanation = aiStreamExplanation,
                        dynamicAccentEnabled = settings.dynamicAccentEnabled,
                        watchProgressMap = watchProgressMap,
                        onSelectEpisode = { viewModel.selectVodEpisode(it) },
                        onPlayStream = { stream, fromStart -> viewModel.playVodStream(stream, forceFromStart = fromStart) },
                        onResumeQuick = { fromStart -> viewModel.resumeCurrentVodDetail(forceFromStart = fromStart) },
                        onPlayBestUrlForTvAi = { viewModel.selectAndPlayBestVodUrlForTv(playImmediately = true) },
                        onAddToWeeklyPlan = { viewModel.toggleActiveVodWeeklyPlan() },
                        onRateTasteFeedback = { viewModel.rateActiveVodTaste(it) },
                        onToggleWatchlist = { viewModel.toggleActiveVodWatchlist() },
                        onOpenWhatIsItAboutAi = { viewModel.openWhatIsItAboutForActive() },
                        onAskAiBestStream = { viewModel.selectAndPlayBestVodUrlForTv(playImmediately = false) },
                        onToggleEpisodeWatched = { ep, watched -> viewModel.toggleVodEpisodeWatched(ep, watched) },
                        onRefreshStreams = { viewModel.refreshActiveVodStreams() },
                        onGoToAddonSettings = { viewModel.navigateToVodAddonSettings() },
                        onShowToast = { viewModel.emitToast(it) },
                        onDismiss = { viewModel.closeVodDetail() }
                    )
                }
            }
        }

        // v1.4.6 Android TV: Replace real-time modal RenderEffect blur with flat Color.Black.copy(alpha = 0.65f) scrim
        if (isTv && hasActiveModal && !showWallpaperStudio) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(3f)
                    .background(
                        com.zuekotv.app.ui.components.GpuTvRenderPolicy.resolveTvModalBackdropScrimColor(
                            isTv = true,
                            modalActive = true
                        )
                    )
            )
        }

        // v1.4.0 PRO (Image 3): Compact Floating "RULETA / Girar" Edge Tab anchored on middle-right edge
        if (!hasActiveModal && !showVodDetailModal && activeHubAddon == null) {
            com.zuekotv.app.ui.components.FloatingRouletteEdgeTab(
                onClick = { viewModel.openContextualRoulette() },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .zIndex(12f)
            )
        }

        // Mobile-only Floating Zueko AI FAB (Eliminated on Android TV so nothing ever steals D-Pad focus!)
        if (!isTv && !showVodDetailModal && activeHubAddon == null) {
            ZuekoAiOrbitalFab(
                onClick = { viewModel.openZuekoAiCenter() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(
                        end = 18.dp,
                        bottom = if (useSideRail) 20.dp else 86.dp
                    )
            )
        }

        // 5. v1.4.0 PRO — Unified "Centro Zueko AI" Hub Modal
        if (showZuekoAiCenter) {
            val todayMood by viewModel.todayForYouMood.collectAsStateWithLifecycle()
            val todayPicksRaw by viewModel.todayForYouPicks.collectAsStateWithLifecycle()
            val todayPicks = remember(todayPicksRaw, kidsProfile) {
                com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioTodayPicks(
                    if (!kidsProfile) todayPicksRaw
                    else todayPicksRaw.filter { pick -> pick.vodCard?.let { KidsModeFilter.isVodAllowed(it) } ?: true }
                )
            }
            val isLoadingToday by viewModel.isLoadingTodayForYou.collectAsStateWithLifecycle()
            val multiSnap by viewModel.multiBlockSnapshot.collectAsStateWithLifecycle()
            val torrentBytes by viewModel.torrentCacheBytes.collectAsStateWithLifecycle()
            val crashReport by viewModel.lastCrashReport.collectAsStateWithLifecycle()

            com.zuekotv.app.ui.screens.ZuekoAiCenterModal(
                initialSection = zuekoAiCenterSection,
                onOpenContextualRoulette = {
                    viewModel.closeZuekoAiCenter()
                    viewModel.openContextualRoulette()
                },
                query = zuekoAiQuery,
                onQueryChange = { viewModel.setZuekoAiQuery(it) },
                isSearchingAi = isLoadingZuekoAi,
                answerText = zuekoAiAnswer,
                matchedVodItems = zuekoAiMatchedVod,
                matchedM3uItems = zuekoAiMatchedM3u,
                onAskPlotQuery = { viewModel.askZuekoAiOrbital(it) },
                onStartVoiceInput = { triggerVoiceSearch(VoiceTargetScreen.ZUEKO_AI) },
                onOpenVodItem = { card ->
                    viewModel.closeZuekoAiCenter()
                    viewModel.openVodCatalogItem(card)
                },
                onPlayM3uItem = { item ->
                    viewModel.closeZuekoAiCenter()
                    if (item.mediaType == MediaType.LIVE) {
                        viewModel.playMediaItem(item)
                    } else {
                        viewModel.openItemDetail(item)
                    }
                },
                todayMood = todayMood,
                todayPicks = todayPicks,
                isLoadingTodayPicks = isLoadingToday,
                onSelectTodayMood = { viewModel.selectTodayForYouMood(it) },
                onRefreshTodayPicks = { viewModel.refreshTodayForYouPicks(forceNewRotation = true) },
                onOpenTodayPick = { pick ->
                    viewModel.closeZuekoAiCenter()
                    viewModel.openTodayForYouPick(pick)
                },
                autoPlayBestUrlAi = settings.autoPlayBestUrlAi,
                onToggleAutoPlayBestUrlAi = { viewModel.setAutoPlayBestUrlAi(it) },
                vodAddons = vodAddons,
                iptvActiveChannelsCount = multiSnap.colombiaChannels.count { it.isAlive } +
                    multiSnap.latamChannels.count { it.isAlive } +
                    multiSnap.premiumChannels.count { it.isAlive },
                iptvDeadCachedUrlsCount = multiSnap.deadUrlTimestamps.size,
                torrentCacheBytes = torrentBytes,
                lastCrashReport = crashReport,
                onRefreshLastCrash = { viewModel.refreshLastCrashReport() },
                onClearLastCrash = { viewModel.clearLastCrashReport() },
                onRunSmartSignalDoctor = { viewModel.runMultiBlockSmartSignalDoctor() },
                onClearCachesAndRam = { viewModel.clearTemporaryCachesForDoctor() },
                onDismiss = { viewModel.closeZuekoAiCenter() }
            )
        }

        // 5A-2. v1.4.0 PRO (Image 4) — Contextual Orbital Roulette Modal (~1.2s GPU spin)
        if (showContextualRoulette) {
            val cineSubTab by viewModel.cineProSubTab.collectAsStateWithLifecycle()
            val movieRows by viewModel.movieCatalogRows.collectAsStateWithLifecycle()
            val seriesRows by viewModel.seriesCatalogRows.collectAsStateWithLifecycle()
            val homeAddonRows by viewModel.homeAddonRows.collectAsStateWithLifecycle()
            val forYouRow by viewModel.forYouTodayRow.collectAsStateWithLifecycle()
            val multiSnap by viewModel.multiBlockSnapshot.collectAsStateWithLifecycle()
            val userLiveRaw by viewModel.liveChannels.collectAsStateWithLifecycle()

            val rouletteContext = remember(destination, cineSubTab) {
                if ((destination == AppDestination.CINE_PRO || destination == AppDestination.EXPLORE) &&
                    cineSubTab == CineProSubTab.SERIES_CATALOG
                ) {
                    com.zuekotv.app.ui.components.RouletteScreenContext.SERIES
                } else {
                    com.zuekotv.app.ui.components.ContextualRouletteEngine.resolveContextForDestination(destination)
                }
            }

            val candidates = remember(
                rouletteContext,
                movieRows,
                seriesRows,
                homeAddonRows,
                forYouRow,
                multiSnap,
                userLiveRaw,
                kidsProfile
            ) {
                val stremioPool = KidsModeFilter.filterVod(
                    (forYouRow + movieRows.flatMap { it.items } + seriesRows.flatMap { it.items } + homeAddonRows.flatMap { it.items })
                        .distinctBy { it.effectiveId },
                    kidsProfile
                )
                val mergedPremium = com.zuekotv.app.data.live.ZuekoMultiBlockIptvEngine.mergeUserLiveItemsIntoPremium(
                    premiumChannels = multiSnap.premiumChannels,
                    userM3uLiveItems = KidsModeFilter.filterMediaItems(userLiveRaw, kidsProfile),
                    activeDeadUrls = multiSnap.deadUrlTimestamps.keys,
                    favoriteKeys = multiSnap.favoriteKeys
                )
                val livePool = KidsModeFilter.filterMultiBlock(
                    multiSnap.colombiaChannels + multiSnap.latamChannels + mergedPremium,
                    kidsProfile
                )
                com.zuekotv.app.ui.components.ContextualRouletteEngine.buildContextualCandidates(
                    context = rouletteContext,
                    stremioCards = stremioPool,
                    liveChannels = livePool
                )
            }

            com.zuekotv.app.ui.components.ContextualOrbitalRouletteModal(
                context = rouletteContext,
                candidates = candidates,
                onPlayWinner = { win ->
                    viewModel.closeContextualRoulette()
                    val liveCh = win.liveChannel
                    val vod = win.vodCard
                    if (win.isLiveChannel && liveCh != null) {
                        viewModel.playMultiBlockChannel(liveCh)
                    } else if (vod != null) {
                        viewModel.openVodCatalogItem(vod, forceAutoPlayBestAi = true)
                    }
                },
                onViewDetails = { win ->
                    viewModel.closeContextualRoulette()
                    val liveCh = win.liveChannel
                    val vod = win.vodCard
                    if (win.isLiveChannel && liveCh != null) {
                        viewModel.playMultiBlockChannel(liveCh)
                    } else if (vod != null) {
                        viewModel.openVodCatalogItem(vod, forceAutoPlayBestAi = false)
                    }
                },
                onDismiss = { viewModel.closeContextualRoulette() }
            )
        }

        // 5A-3. v1.4.0 PRO — GPU Wallpaper Adjustment Studio Modal (D-Pad + Touch + Per-Style & Custom Image)
        if (showWallpaperStudio) {
            val fullSettings by viewModel.settings.collectAsStateWithLifecycle()
            com.zuekotv.app.ui.components.WallpaperProStudioModal(
                settings = fullSettings,
                activeAppVisualStyle = activeVisualStyle,
                onSetUseGlobalFixed = { viewModel.setUseGlobalFixedWallpaper(it) },
                onSaveStyleBinding = { st, bind -> viewModel.saveStyleWallpaperBinding(st, bind) },
                onSelectGlobalBundled = { viewModel.selectBundledWallpaper(it) },
                onPickCustomGalleryImage = { targetStyle ->
                    viewModel.setPendingGalleryTargetStyle(targetStyle)
                    runCatching {
                        studioGalleryLauncher.launch("image/*")
                    }.onFailure {
                        viewModel.emitToast("Este TV no incluye Galería local; usa 'Subir desde QR'")
                    }
                },
                onOpenQrUpload = {
                    viewModel.closeWallpaperStudio()
                    viewModel.startQrMagicServer()
                },
                onSaveTransform = { key, cfg -> viewModel.saveWallpaperTransform(key, cfg) },
                onResetTransform = { key -> viewModel.resetWallpaperTransform(key) },
                onDismiss = { viewModel.closeWallpaperStudio() }
            )
        }

        // 5-Legacy. Transverse Orbital "Zueko AI" Assistant Modal (kept intact for legacy callers)
        if (showZuekoAiModal) {
            ZuekoAiAssistantDialog(
                query = zuekoAiQuery,
                onQueryChange = { viewModel.setZuekoAiQuery(it) },
                isLoading = isLoadingZuekoAi,
                answerText = zuekoAiAnswer,
                matchedM3uItems = zuekoAiMatchedM3u,
                matchedVodItems = zuekoAiMatchedVod,
                isCleaningM3u = isCleaningM3uWithAi,
                onAskQuery = { viewModel.askZuekoAiOrbital(it) },
                onStartVoiceInput = { triggerVoiceSearch(VoiceTargetScreen.ZUEKO_AI) },
                onAutoCleanM3uWithAi = { viewModel.autoCleanM3uWithAi() },
                onPlayM3uItem = { item ->
                    viewModel.closeZuekoAiModal()
                    if (item.mediaType == MediaType.LIVE) {
                        viewModel.playMediaItem(item)
                    } else {
                        viewModel.openItemDetail(item)
                    }
                },
                onOpenVodItem = { card ->
                    viewModel.closeZuekoAiModal()
                    viewModel.openVodCatalogItem(card)
                },
                onDismiss = { viewModel.closeZuekoAiModal() }
            )
        }

        // 5B. Global Unified "+ Añadir Lista M3U / Agregar lista M3U" Modal
        if (showAddM3uQuickDialog) {
            AddM3uQuickDialog(
                isSyncing = isSyncing,
                onAddM3uUrl = { name, url, epg, ua, customUa, autoHours ->
                    viewModel.addM3uUrl(name, url, epg, ua, customUa, autoHours)
                },
                onAddM3uFile = { name, uri, ua, customUa ->
                    viewModel.addM3uFile(name, uri, ua, customUa)
                },
                onOpenQrMagic = { viewModel.startQrMagicServer() },
                onShowToast = { viewModel.emitToast(it) },
                onDismiss = { viewModel.closeAddM3uQuickDialog() }
            )
        }

        // 5C. Orbital AI Roulette Modal ("Sorpréndeme al Azar según mi Historial" — 75% ADN + 25% Sorpresa)
        if (showOrbitalRouletteDialog) {
            OrbitalRouletteDialog(
                pick = orbitalRoulettePick,
                selectedMode = orbitalRouletteMode,
                tasteSnapshot = tasteSnapshot,
                isLoading = isLoadingOrbitalRoulette,
                onSelectMode = { viewModel.selectOrbitalRouletteMode(it) },
                onSpinAgain = { viewModel.spinOrbitalRouletteAgain() },
                onPlayBestUrlAi = { viewModel.playOrbitalRouletteBestUrl(it) },
                onOpenFullSheet = { viewModel.openOrbitalRouletteFullSheet(it) },
                onDismiss = { viewModel.closeOrbitalRoulette() }
            )
        }

        // 8. Add-on `/configure` Dialog (Embedded intercepting WebView on Mobile / QR Bridge on Google TV)
        configuringAddon?.let { cfgAddon ->
            AddonConfigureDialog(
                addon = cfgAddon,
                configureUrl = configureAddonUrl,
                tvBridgeUrl = configureBridgeUrl,
                tvQrBitmap = configureQrBitmap,
                onInterceptedManifest = { id, newUrl -> viewModel.applyConfiguredAddonManifest(id, newUrl) },
                onDismiss = { viewModel.closeAddonConfigure() }
            )
        }

        // 9. "Análisis IA sin spoilers" Dialog + Low Storage Torrent Guard Dialog
        if (showWhatIsItAboutDialog) {
            WhatIsItAboutAiDialog(
                info = whatIsItAboutInfo,
                isLoading = isLoadingWhatIsItAbout,
                errorText = whatIsItAboutError,
                onSelectSimilarTitle = { viewModel.openSimilarSuggestionFromAi(it) },
                onDismiss = { viewModel.closeWhatIsItAboutDialog() }
            )
        }

        lowStorageTorrentPrompt?.let { prompt ->
            LowStorageTorrentWarningDialog(
                prompt = prompt,
                onSwitchToDirectHttp = { viewModel.switchLowStorageToDirectAlternative() },
                onProceedAnyway = { viewModel.confirmLowStorageProceedTorrent() },
                onDismiss = { viewModel.dismissLowStoragePrompt() }
            )
        }

        // 10. M3U Detail (+ Mejor URL TV IA), Voice Dictation, QR Bridge, Parental PIN, Mood Roulette, AI Explainer & In-Place Auto-Updater
        detailItem?.let { item ->
            val savedPos = watchProgressMap[item.streamKey]
                ?.takeIf { !it.isCompleted }
                ?.positionMs ?: 0L

            MediaDetailDialog(
                item = item,
                hasGroqKey = settings.isGroqReady,
                savedProgressMs = savedPos,
                onPlayDirect = { viewModel.playMediaItem(item, forceFromStart = false) },
                onPlayFromStart = { viewModel.playMediaItem(item, forceFromStart = true) },
                onSelectBestUrlForTv = { viewModel.selectBestUrlForSelectedM3uDetail() },
                onToggleFavorite = { viewModel.toggleFavorite(item) },
                onGenerateAiSynopsis = { viewModel.generateMissingSynopsisForSelected() },
                onDismiss = { viewModel.closeItemDetail() }
            )
        }

        if (isRecordingVoice || isTranscribingVoice) {
            VoiceDictationOverlayDialog(
                isTranscribing = isTranscribingVoice,
                amplitude = voiceAmplitude,
                elapsedSeconds = voiceElapsedSec,
                onStopAndSearch = { viewModel.stopWhisperAndTranscribe() },
                onCancel = { viewModel.cancelWhisperRecording() }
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
                selectedMoodChip = selectedMoodChip,
                onSelectRouletteFilter = { viewModel.selectRouletteFilter(it) },
                onSelectMoodChip = { viewModel.selectMoodChipAndRecommend(it) },
                onSpinRouletteAgain = { viewModel.spinRouletteAgain() },
                onAnotherAiSuggestion = { viewModel.requestAnotherGroqMoodSuggestion() },
                onWatchRoulettePick = { viewModel.watchRoulettePick(it) },
                isGroqReady = settings.isGroqReady,
                isLoadingAi = isLoadingAi,
                errorText = aiError,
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

        // v1.3.0 Franja de Vista Previa: thin, non-focusable strip at the bottom (TV, Inicio / Películas / Series).
        if (isTv && previewDestination && !hasActiveModal && !showVodDetailModal && activeHubAddon == null) {
            FocusPreviewStrip(
                host = focusPreviewHost,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = if (useSideRail) 112.dp else 24.dp, end = if (miniActive) 380.dp else 24.dp, bottom = 10.dp)
            )
        }
    }
    } // CompositionLocalProvider (focus preview)
    } // if (!fullscreenPlayerActive)

    // v1.3.1 Single Fixed Player Slot (NEVER movableContentOf! Only Modifier changes between fullscreen & Mini-Vista)
    if (currentPlay != null) {
        val playerSlotModifier = if (miniActive) {
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 24.dp, bottom = if (useSideRail) 24.dp else 90.dp)
                .zIndex(20f)
        } else {
            Modifier
                .fillMaxSize()
                .zIndex(30f)
        }
        Box(modifier = playerSlotModifier) {
            ActivePlayerHost(
                viewModel = viewModel,
                request = currentPlay,
                isMini = miniActive
            )
        }
    }

    aiErrorTitle?.let { errTitle ->
        AiExplanationDialog(
            title = errTitle,
            explanation = aiErrorExplanation,
            isLoading = isLoadingAiErrorExplanation,
            onDismiss = { viewModel.dismissAiErrorExplanation() }
        )
    }

    // 11. Floating Cyber-Orbital Toast Notification (above both App Shell and Fullscreen Player)
    AnimatedVisibility(
        visible = toastMessage != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = if (fullscreenPlayerActive) 26.dp else if (useSideRail) 24.dp else 94.dp)
            .zIndex(40f)
    ) {
        GlassPanel(shape = RoundedCornerShape(50), extraOpacityBoost = 0.54f) {
            Text(
                text = toastMessage.orEmpty(),
                color = dynamicAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }
    }
    } // Stable root Box
}

/**
 * v1.3.1 single fixed player host (mounted at a constant Compose tree location in ZuekoRootApp — zero movableContentOf).
 */
@Composable
private fun ActivePlayerHost(viewModel: MainViewModel, request: PlaybackRequest, isMini: Boolean) {
    val uiSettingsFlow = remember(viewModel.settings) {
        viewModel.settings.map { it.withoutWallpaperTickFields() }.distinctUntilChanged()
    }
    val settings by uiSettingsFlow.collectAsStateWithLifecycle(
        initialValue = viewModel.settings.value.withoutWallpaperTickFields()
    )
    val torrentSessionState by viewModel.torrentSessionState.collectAsStateWithLifecycle()
    val isInPipMode by viewModel.isInPipMode.collectAsStateWithLifecycle()

    // Picking a different channel/content while docked returns to full screen (silent signal failover keeps the key).
    var dockedKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(isMini) { dockedKey = if (isMini) request.streamKey else null }
    LaunchedEffect(request.streamKey) {
        val docked = dockedKey
        if (isMini && docked != null && docked != request.streamKey) viewModel.setMiniPlayer(false)
    }

    ProPlayerScreen(
        request = request,
        torrentState = torrentSessionState,
        playerController = viewModel.playerController,
        bufferProfile = settings.bufferProfile,
        preferredAudioLang = settings.preferredAudioLang,
        preferredSubtitleLang = settings.preferredSubtitleLang,
        isGroqReady = settings.isGroqReady,
        voiceBoostEnabled = settings.voiceBoostEnabled,
        onToggleVoiceBoost = { viewModel.setVoiceBoostEnabled(it) },
        subtitleSize = settings.subtitleSize,
        subtitleColor = settings.subtitleColor,
        subtitleBg = settings.subtitleBg,
        onUpdateSubtitleStyle = { sz, col, bg -> viewModel.updateSubtitleStyle(sz, col, bg) },
        isInPipMode = isInPipMode,
        onClose = { viewModel.closePlayer() },
        onSwitchRequest = { viewModel.switchPlaybackRequest(it) },
        onTryNextStreamFromQueue = { viewModel.tryNextStreamInActivePlayer() },
        onSelectStreamIndexFromQueue = { idx -> viewModel.selectStreamByIndexInActivePlayer(idx) },
        onSelectBestUrlAiInPlayer = { viewModel.selectBestUrlInActivePlayer() },
        onAutoRescueStream = { viewModel.autoRescueLiveM3uInPlayer() },
        onTranslateSubtitleToSpanish = { trk, posMs, onFirstReady, prog ->
            viewModel.translateSubtitleTrackToSpanish(trk, posMs, onFirstReady, prog)
        },
        onExplainErrorWithAi = { title, err -> viewModel.explainErrorWithAi(title, err) },
        onPlayNextVodEpisode = { meta, ep -> viewModel.playNextVodEpisodeFromPlayer(meta, ep) },
        onRecallLastChannel = { viewModel.recallPreviousLiveChannel() },
        onMarkDeadChannel = { key -> viewModel.markChannelDeadSignal(key, true) },
        onSaveProgress = { req, pos, dur, done ->
            viewModel.recordPlaybackProgress(req, pos, dur, done)
        },
        isMiniView = isMini,
        onToggleMiniView = { viewModel.setMiniPlayer(it) },
        onBrowseFromMini = { viewModel.enterMiniPlayerAndBrowse() },
        guideTabsProvider = { viewModel.buildLiveGuideTabs(request) },
        onPlayFromGuide = { req, tabQueue -> viewModel.playFromLiveGuide(req, tabQueue) },
        onPrefetchNextEpisode = { meta, ep -> viewModel.prefetchNextVodEpisode(meta, ep) },
        loadPlaybackMemory = { req -> viewModel.loadPlaybackMemory(req) },
        onSavePlaybackMemory = { snapshot -> viewModel.savePlaybackMemory(snapshot) }
    )
}

@Composable
private fun DestinationHost(
    destination: AppDestination,
    viewModel: MainViewModel,
    onStartVoiceDictation: (VoiceTargetScreen) -> Unit
) {
    when (destination) {
        AppDestination.HOME -> HomeDestinationPane(viewModel = viewModel, onStartVoiceDictation = onStartVoiceDictation)
        AppDestination.LIVE_TV -> LiveTvDestinationPane(viewModel = viewModel)
        AppDestination.MOVIES -> MoviesDestinationPane(viewModel = viewModel)
        AppDestination.CINE_PRO,
        AppDestination.EXPLORE,
        AppDestination.SERIES -> CineProDestinationPane(viewModel = viewModel, onStartVoiceDictation = onStartVoiceDictation)
        AppDestination.PROFILE_AI -> ProfileAiDestinationPane(viewModel = viewModel)
        AppDestination.SETTINGS,
        AppDestination.SOURCES -> SettingsDestinationPane(viewModel = viewModel)
    }
}

@Composable
private fun HomeDestinationPane(
    viewModel: MainViewModel,
    onStartVoiceDictation: (VoiceTargetScreen) -> Unit
) {
    val kidsProfile by viewModel.isKidsProfile.collectAsStateWithLifecycle()
    val uiSettingsFlow = remember(viewModel.settings) {
        viewModel.settings.map { it.withoutWallpaperTickFields() }.distinctUntilChanged()
    }
    val settings by uiSettingsFlow.collectAsStateWithLifecycle(
        initialValue = viewModel.settings.value.withoutWallpaperTickFields()
    )
    val weatherInfo by viewModel.weatherInfo.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val liveCount by viewModel.liveCount.collectAsStateWithLifecycle()
    val movieCount by viewModel.movieCount.collectAsStateWithLifecycle()
    val seriesCount by viewModel.seriesCount.collectAsStateWithLifecycle()

    val heroShowcaseItems by viewModel.heroShowcaseItems.collectAsStateWithLifecycle()
    val forYouTodayRowRaw by viewModel.forYouTodayRow.collectAsStateWithLifecycle()
    val forYouTodayRow = remember(forYouTodayRowRaw, kidsProfile) { KidsModeFilter.filterVod(forYouTodayRowRaw, kidsProfile) }
    val movieCatalogRowsRaw by viewModel.movieCatalogRows.collectAsStateWithLifecycle()
    val movieCatalogRows = remember(movieCatalogRowsRaw, kidsProfile) { KidsModeFilter.filterRows(movieCatalogRowsRaw, kidsProfile) }
    val seriesCatalogRowsRaw by viewModel.seriesCatalogRows.collectAsStateWithLifecycle()
    val seriesCatalogRows = remember(seriesCatalogRowsRaw, kidsProfile) { KidsModeFilter.filterRows(seriesCatalogRowsRaw, kidsProfile) }
    val extraOrbitCatalogRows = remember(movieCatalogRows, seriesCatalogRows) {
        movieCatalogRows + seriesCatalogRows
    }

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResultsRaw by viewModel.searchResults.collectAsStateWithLifecycle()
    val searchResults = remember(searchResultsRaw, kidsProfile) { KidsModeFilter.filterMediaItems(searchResultsRaw, kidsProfile) }
    val homeVodSearchResultsRaw by viewModel.homeVodSearchResults.collectAsStateWithLifecycle()
    val homeVodSearchResults = remember(homeVodSearchResultsRaw, kidsProfile) { KidsModeFilter.filterVod(homeVodSearchResultsRaw, kidsProfile) }
    val aiSemanticResults by viewModel.aiSemanticSearchResults.collectAsStateWithLifecycle()
    val isAiSearching by viewModel.isAiSearching.collectAsStateWithLifecycle()

    val enabledCatalogAddons by viewModel.enabledCatalogAddons.collectAsStateWithLifecycle()
    val homeAddonRowsRaw by viewModel.homeAddonRows.collectAsStateWithLifecycle()
    val homeAddonRows = remember(homeAddonRowsRaw, kidsProfile) { KidsModeFilter.filterRows(homeAddonRowsRaw, kidsProfile) }
    val homeCatalogSlots by viewModel.homeCatalogSlots.collectAsStateWithLifecycle()
    val homeCatalogRowStatesRaw by viewModel.homeCatalogRowStates.collectAsStateWithLifecycle()
    val homeCatalogRowStates = remember(homeCatalogRowStatesRaw, kidsProfile) {
        if (!kidsProfile) homeCatalogRowStatesRaw
        else homeCatalogRowStatesRaw.mapValues { (_, st) -> st.copy(items = KidsModeFilter.filterVod(st.items, true)) }
    }
    val continueWatching by viewModel.continueWatching.collectAsStateWithLifecycle()
    val vodWatchlist by viewModel.vodWatchlist.collectAsStateWithLifecycle()
    val weeklyPlanItems by viewModel.weeklyPlanItems.collectAsStateWithLifecycle()

    val todayForYouMood by viewModel.todayForYouMood.collectAsStateWithLifecycle()
    val todayForYouPicks by viewModel.todayForYouPicks.collectAsStateWithLifecycle()
    val isLoadingTodayForYou by viewModel.isLoadingTodayForYou.collectAsStateWithLifecycle()

    LaunchedEffect(movieCatalogRows.size, homeAddonRows.size, settings.isLoaded) {
        if (settings.isLoaded) {
            viewModel.ensureTodayForYouLoaded()
        }
    }

    HomeScreen(
        cineOnlyMode = settings.cineOnlyMode,
        smartSearchReady = settings.isSmartSearchReady,
        searchQuery = searchQuery,
        onSearchQueryChange = { viewModel.setSearchQuery(it) },
        searchResults = searchResults,
        vodCatalogSearchResults = homeVodSearchResults,
        aiSemanticResults = aiSemanticResults,
        isAiSearching = isAiSearching,
        onAskAiSemanticSearch = { viewModel.runSemanticAiSearch() },
        onStartVoiceDictation = { onStartVoiceDictation(VoiceTargetScreen.HOME) },
        heroItems = heroShowcaseItems,
        forYouTodayItems = forYouTodayRow,
        todayForYouMood = todayForYouMood,
        todayForYouPicks = todayForYouPicks,
        isLoadingTodayForYou = isLoadingTodayForYou,
        onSelectTodayForYouMood = { viewModel.selectTodayForYouMood(it) },
        onRefreshTodayForYou = { viewModel.refreshTodayForYouPicks(forceNewRotation = true) },
        onOpenTodayForYouPick = { viewModel.openTodayForYouPick(it) },
        smartFolders = emptyList(),
        onPlayHero = { viewModel.playHeroShowcaseItem(it) },
        onHeroDetailOrAi = { viewModel.openHeroDetailOrAiSummary(it) },
        onOpenSmartFolder = { viewModel.openSmartFolderFromHome(it) },
        catalogAddons = enabledCatalogAddons,
        homeAddonRows = homeAddonRows,
        extraOrbitCatalogRows = extraOrbitCatalogRows,
        onOpenAddonHub = { viewModel.openAddonHub(it) },
        homeCatalogSlots = homeCatalogSlots,
        homeCatalogRowStates = homeCatalogRowStates,
        onRequestHomeCatalogRow = { viewModel.requestHomeCatalogRow(it) },
        onReleaseHomeCatalogRow = { viewModel.releaseHomeCatalogRow(it) },
        onOpenHomeCatalogSeeAll = { viewModel.openHomeCatalogSeeAll(it) },
        continueWatching = continueWatching,
        vodWatchlist = vodWatchlist,
        weeklyPlanItems = weeklyPlanItems,
        favorites = emptyList(),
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
        onOpenWhatToWatchAi = { viewModel.openZuekoAiCenter() },
        onOpenOrbitalRoulette = { viewModel.openContextualRoulette() },
        onOpenAddM3uDialog = { viewModel.openAddM3uQuickDialog() },
        onLoadDemoCatalog = { viewModel.loadOpenDemoContent() },
        visualStyleMode = settings.homeVisualStyleMode,
        onSelectVisualStyleMode = { viewModel.setHomeVisualStyleMode(it) },
        onPlayVodBestUrlAi = { viewModel.openVodCatalogItem(it, forceAutoPlayBestAi = true) },
        onToggleVodMyList = { viewModel.toggleVodCardInWatchlist(it) }
    )
}

@Composable
private fun LiveTvDestinationPane(viewModel: MainViewModel) {
    val kidsProfile by viewModel.isKidsProfile.collectAsStateWithLifecycle()
    val uiSettingsFlow = remember(viewModel.settings) {
        viewModel.settings.map { it.withoutWallpaperTickFields() }.distinctUntilChanged()
    }
    val settings by uiSettingsFlow.collectAsStateWithLifecycle(
        initialValue = viewModel.settings.value.withoutWallpaperTickFields()
    )
    val m3uSubFilter by viewModel.m3uExclusiveSubFilter.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val playlistCountsMap by viewModel.playlistCountsMap.collectAsStateWithLifecycle()
    val selectedPlaylistScopeId by viewModel.selectedM3uPlaylistScopeId.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val liveSmartFolders by viewModel.liveSmartFolderSummaries.collectAsStateWithLifecycle()
    val selectedLiveSmartFolder by viewModel.selectedLiveSmartFolder.collectAsStateWithLifecycle()
    val recentStreamKeys by viewModel.recentStreamKeys.collectAsStateWithLifecycle()
    val liveCategories by viewModel.liveCategories.collectAsStateWithLifecycle()
    val selectedLiveCat by viewModel.selectedLiveCategory.collectAsStateWithLifecycle()
    val viewingDeadFolder by viewModel.viewingDeadFolder.collectAsStateWithLifecycle()
    val deadCount by viewModel.deadChannelCount.collectAsStateWithLifecycle()
    val liveChannelsRaw by viewModel.liveChannels.collectAsStateWithLifecycle()
    val liveChannels = remember(liveChannelsRaw, kidsProfile) { KidsModeFilter.filterMediaItems(liveChannelsRaw, kidsProfile) }
    val epgMap by viewModel.epgMap.collectAsStateWithLifecycle()
    val m3uMoviesRaw by viewModel.movies.collectAsStateWithLifecycle()
    val m3uMovies = remember(m3uMoviesRaw, kidsProfile) { KidsModeFilter.filterMediaItems(m3uMoviesRaw, kidsProfile) }
    val m3uSeriesGroups by viewModel.seriesGroups.collectAsStateWithLifecycle()
    val activeM3uSeriesGroup by viewModel.activeSeriesGroup.collectAsStateWithLifecycle()
    val activeM3uSeriesEpisodes by viewModel.activeSeriesEpisodes.collectAsStateWithLifecycle()
    val watchProgressMap by viewModel.watchProgressMap.collectAsStateWithLifecycle()
    val m3uFavorites by viewModel.favorites.collectAsStateWithLifecycle()
    val isCheckingDeadChannels by viewModel.isCheckingDeadChannels.collectAsStateWithLifecycle()
    val deadCheckProgressText by viewModel.deadCheckProgressText.collectAsStateWithLifecycle()
    // v1.3.0 🇨🇴 TV Colombia (exclusive to Listas M3U; never mixed with Stremio rows)
    val colombiaChannelsRaw by viewModel.colombiaChannels.collectAsStateWithLifecycle()
    val colombiaChannels = remember(colombiaChannelsRaw, kidsProfile) {
        KidsModeFilter.filterColombia(colombiaChannelsRaw, kidsProfile)
    }
    val colombiaFolder by viewModel.colombiaFolder.collectAsStateWithLifecycle()
    val colombiaOnlyActive by viewModel.colombiaOnlyActive.collectAsStateWithLifecycle()
    val colombiaRefreshing by viewModel.colombiaRefreshing.collectAsStateWithLifecycle()
    val colombiaProbing by viewModel.colombiaProbing.collectAsStateWithLifecycle()
    val colombiaUpdatedAt by viewModel.colombiaUpdatedAt.collectAsStateWithLifecycle()

    // v1.4.0 PRO: Triple Auto-Updating IPTV Engine (🇨🇴 TV Colombia + 🌎 TV Latina + ⭐ TV Premium)
    val multiBlockSnapshot by viewModel.multiBlockSnapshot.collectAsStateWithLifecycle()
    val iptvCountryFilter by viewModel.iptvCountryFilter.collectAsStateWithLifecycle()
    val iptvGenreFilter by viewModel.iptvGenreFilter.collectAsStateWithLifecycle()
    val iptvOnlyActive by viewModel.iptvOnlyActive.collectAsStateWithLifecycle()
    val multiBlockRefreshing by viewModel.multiBlockRefreshing.collectAsStateWithLifecycle()
    val multiBlockProbing by viewModel.multiBlockProbing.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.ensureMultiBlockIptvLoaded()
    }

    val filteredCoBlock = remember(multiBlockSnapshot.colombiaChannels, kidsProfile) {
        KidsModeFilter.filterMultiBlock(multiBlockSnapshot.colombiaChannels, kidsProfile)
    }
    val filteredLatamBlock = remember(multiBlockSnapshot.latamChannels, kidsProfile) {
        KidsModeFilter.filterMultiBlock(multiBlockSnapshot.latamChannels, kidsProfile)
    }
    val filteredPremBlock = remember(multiBlockSnapshot.premiumChannels, kidsProfile) {
        KidsModeFilter.filterMultiBlock(multiBlockSnapshot.premiumChannels, kidsProfile)
    }

    LiveTvScreen(
        smartFolders = liveSmartFolders,
        selectedSmartFolder = selectedLiveSmartFolder,
        onSelectSmartFolder = { viewModel.selectLiveSmartFolder(it) },
        viewMode = settings.channelViewMode,
        onSelectViewMode = { viewModel.setChannelViewMode(it) },
        recentStreamKeys = recentStreamKeys,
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
        isCategoryLocked = { viewModel.isCategoryLocked(MediaType.LIVE, it) },
        onOpenAddM3uDialog = { viewModel.openAddM3uQuickDialog() },
        onSelectBestLiveUrlForTv = { ch -> viewModel.selectBestLiveM3uUrlForTv(ch) },
        m3uSubFilter = m3uSubFilter,
        onSelectM3uSubFilter = { viewModel.selectM3uExclusiveSubFilter(it) },
        m3uSources = sources,
        playlistCountsMap = playlistCountsMap,
        selectedPlaylistScopeId = selectedPlaylistScopeId,
        onSelectPlaylistScope = { viewModel.selectM3uPlaylistScope(it) },
        isSyncingSources = isSyncing,
        onToggleSourceEnabled = { viewModel.toggleSourceEnabled(it) },
        onSetSourceEnabled = { src, enabled -> viewModel.setSourceEnabled(src, enabled) },
        onEnableOnlySource = { viewModel.enableOnlyM3uSource(it) },
        onRefreshSource = { viewModel.syncSingleSource(it) },
        onDeleteSource = { viewModel.deleteSource(it.id) },
        m3uMovies = m3uMovies,
        onOpenM3uMovieDetail = { viewModel.openItemDetail(it) },
        m3uSeriesGroups = m3uSeriesGroups,
        activeM3uSeriesGroup = activeM3uSeriesGroup,
        activeM3uSeriesEpisodes = activeM3uSeriesEpisodes,
        watchProgressMap = watchProgressMap,
        onOpenM3uSeriesGroup = { viewModel.openSeriesGroup(it) },
        onCloseM3uSeriesGroup = { viewModel.closeSeriesGroup() },
        onToggleM3uEpisodeWatched = { ep, w -> viewModel.toggleEpisodeWatched(ep, w) },
        m3uFavorites = m3uFavorites,
        isCheckingDeadChannels = isCheckingDeadChannels,
        deadCheckProgressText = deadCheckProgressText,
        onCheckAndHideDeadChannels = { viewModel.verifyAndHideDeadChannels() },
        colombiaChannelCount = if (filteredCoBlock.isNotEmpty()) filteredCoBlock.size else colombiaChannels.size,
        colombiaContent = { query ->
            ColombiaLivePane(
                channels = colombiaChannels,
                selectedFolder = colombiaFolder,
                onlyActive = colombiaOnlyActive,
                isRefreshing = colombiaRefreshing,
                isProbing = colombiaProbing,
                updatedAtMs = colombiaUpdatedAt,
                searchQuery = query,
                onSelectFolder = { viewModel.selectColombiaFolder(it) },
                onRefresh = { viewModel.refreshColombiaSignals() },
                onToggleOnlyActive = { viewModel.toggleColombiaOnlyActive() },
                onPlay = { viewModel.playColombiaChannel(it) }
            )
        },
        neonSpheresHubContent = { query ->
            com.zuekotv.app.ui.screens.M3uNeonSpheresHub(
                colombiaChannels = filteredCoBlock,
                latamChannels = filteredLatamBlock,
                premiumChannels = filteredPremBlock,
                selectedCountry = iptvCountryFilter,
                selectedGenre = iptvGenreFilter,
                onlyActiveSignals = iptvOnlyActive,
                isRefreshing = multiBlockRefreshing,
                isProbingHealth = multiBlockProbing,
                searchQuery = query,
                onSelectCountry = { viewModel.selectIptvCountryFilter(it) },
                onSelectGenre = { viewModel.selectIptvGenreFilter(it) },
                onToggleOnlyActive = { viewModel.setIptvOnlyActive(it) },
                onManualRefreshAll = { viewModel.refreshMultiBlockIptvNow() },
                onRunSmartSignalDoctor = { viewModel.runMultiBlockSmartSignalDoctor() },
                onPlayChannelSignal = { ch, sigIdx, pool ->
                    viewModel.playMultiBlockChannel(ch, sigIdx, pool)
                },
                onToggleFavoriteChannel = { viewModel.toggleMultiBlockFavorite(it) },
                onOpenAddExternalPremiumM3u = {
                    viewModel.selectSettingsHubSubTab(SettingsHubSubTab.M3U_LISTS)
                    viewModel.navigateTo(AppDestination.SETTINGS)
                }
            )
        },
        preGroupedSnapshot = viewModel.m3uPreGroupedSnapshot.collectAsStateWithLifecycle().value,
        externalM3uSearchQuery = viewModel.m3uInternalSearchQuery.collectAsStateWithLifecycle().value,
        onExternalM3uSearchQueryChange = { viewModel.setM3uInternalSearchQuery(it) },
        onSelectM3uFolderInViewModel = { scopeKey, folder -> viewModel.selectM3uFolderForScope(scopeKey, folder) }
    )
}

@Composable
private fun MoviesDestinationPane(viewModel: MainViewModel) {
    val kidsProfile by viewModel.isKidsProfile.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val movieCatalogRowsRaw by viewModel.movieCatalogRows.collectAsStateWithLifecycle()
    val movieCatalogRows = remember(movieCatalogRowsRaw, kidsProfile) { KidsModeFilter.filterRows(movieCatalogRowsRaw, kidsProfile) }
    val topYearMoviesRaw by viewModel.topYearMovies.collectAsStateWithLifecycle()
    val topYearMovies = remember(topYearMoviesRaw, kidsProfile) { KidsModeFilter.filterVod(topYearMoviesRaw, kidsProfile) }
    val topMonthMoviesRaw by viewModel.topMonthMovies.collectAsStateWithLifecycle()
    val topMonthMovies = remember(topMonthMoviesRaw, kidsProfile) { KidsModeFilter.filterVod(topMonthMoviesRaw, kidsProfile) }
    val bestRemakes by viewModel.bestRemakes.collectAsStateWithLifecycle()
    val upcomingReleases by viewModel.upcomingReleases.collectAsStateWithLifecycle()
    val isLoadingMovieCatalog by viewModel.isLoadingMovieCatalog.collectAsStateWithLifecycle()
    val vodWatchlist by viewModel.vodWatchlist.collectAsStateWithLifecycle()

    MoviesCleanGridScreen(
        movieCatalogRows = movieCatalogRows,
        topYearMovies = topYearMovies,
        topMonthMovies = topMonthMovies,
        bestRemakes = bestRemakes,
        upcomingReleases = upcomingReleases,
        m3uMovies = emptyList(),
        isLoadingCatalog = isLoadingMovieCatalog,
        onRefreshCatalog = { viewModel.refreshCatalog(MediaType.MOVIE, force = true) },
        onOpenVodCard = { card -> viewModel.openVodCatalogItem(card) },
        onOpenUpcomingTrailerOrSheet = { upcoming ->
            val card = upcoming.vodCard
            if (card != null) {
                viewModel.openVodCatalogItem(card)
            } else {
                val uri = if (upcoming.youtubeTrailerId.isNotBlank()) {
                    Uri.parse("https://www.youtube.com/watch?v=${upcoming.youtubeTrailerId}")
                } else {
                    Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode("${upcoming.title} trailer oficial español")}")
                }
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        },
        onFilterSelected = { viewModel.ensureMoviesGridFilterLoaded(it) },
        vodWatchlist = vodWatchlist,
        onPlayVodBestUrlAi = { card -> viewModel.openVodCatalogItem(card, forceAutoPlayBestAi = true) },
        onToggleVodMyList = { card -> viewModel.toggleVodCardInWatchlist(card) }
    )
}

@Composable
private fun CineProDestinationPane(
    viewModel: MainViewModel,
    onStartVoiceDictation: (VoiceTargetScreen) -> Unit
) {
    val kidsProfile by viewModel.isKidsProfile.collectAsStateWithLifecycle()
    val uiSettingsFlow = remember(viewModel.settings) {
        viewModel.settings.map { it.withoutWallpaperTickFields() }.distinctUntilChanged()
    }
    val settings by uiSettingsFlow.collectAsStateWithLifecycle(
        initialValue = viewModel.settings.value.withoutWallpaperTickFields()
    )
    val cineProSubTab by viewModel.cineProSubTab.collectAsStateWithLifecycle()
    val semanaZuekoRowsRaw by viewModel.semanaZuekoRows.collectAsStateWithLifecycle()
    val semanaZuekoRows = remember(semanaZuekoRowsRaw, kidsProfile) { KidsModeFilter.filterRows(semanaZuekoRowsRaw, kidsProfile) }
    val weeklyPlanItems by viewModel.weeklyPlanItems.collectAsStateWithLifecycle()
    val topYearMoviesRaw by viewModel.topYearMovies.collectAsStateWithLifecycle()
    val topYearMovies = remember(topYearMoviesRaw, kidsProfile) { KidsModeFilter.filterVod(topYearMoviesRaw, kidsProfile) }
    val topMonthMoviesRaw by viewModel.topMonthMovies.collectAsStateWithLifecycle()
    val topMonthMovies = remember(topMonthMoviesRaw, kidsProfile) { KidsModeFilter.filterVod(topMonthMoviesRaw, kidsProfile) }
    val bestRemakes by viewModel.bestRemakes.collectAsStateWithLifecycle()
    val upcomingReleases by viewModel.upcomingReleases.collectAsStateWithLifecycle()
    val globalSmartFolders by viewModel.globalSmartFolderSummaries.collectAsStateWithLifecycle()
    val openedExploreFolder by viewModel.openedExploreFolder.collectAsStateWithLifecycle()
    val recentStreamKeys by viewModel.recentStreamKeys.collectAsStateWithLifecycle()
    val enabledCatalogAddons by viewModel.enabledCatalogAddons.collectAsStateWithLifecycle()

    val movieSectionFilter by viewModel.movieSectionFilter.collectAsStateWithLifecycle()
    val movieCatalogRowsRaw by viewModel.movieCatalogRows.collectAsStateWithLifecycle()
    val movieCatalogRows = remember(movieCatalogRowsRaw, kidsProfile) { KidsModeFilter.filterRows(movieCatalogRowsRaw, kidsProfile) }
    val isLoadingMovieCatalog by viewModel.isLoadingMovieCatalog.collectAsStateWithLifecycle()
    val movieCatalogSearch by viewModel.movieCatalogSearch.collectAsStateWithLifecycle()
    val movieCatalogSearchResultsRaw by viewModel.movieCatalogSearchResults.collectAsStateWithLifecycle()
    val movieCatalogSearchResults = remember(movieCatalogSearchResultsRaw, kidsProfile) { KidsModeFilter.filterVod(movieCatalogSearchResultsRaw, kidsProfile) }
    val movieWatchlist by viewModel.movieWatchlist.collectAsStateWithLifecycle()

    val seriesSectionFilter by viewModel.seriesSectionFilter.collectAsStateWithLifecycle()
    val seriesCatalogRowsRaw by viewModel.seriesCatalogRows.collectAsStateWithLifecycle()
    val seriesCatalogRows = remember(seriesCatalogRowsRaw, kidsProfile) { KidsModeFilter.filterRows(seriesCatalogRowsRaw, kidsProfile) }
    val isLoadingSeriesCatalog by viewModel.isLoadingSeriesCatalog.collectAsStateWithLifecycle()
    val seriesCatalogSearch by viewModel.seriesCatalogSearch.collectAsStateWithLifecycle()
    val seriesCatalogSearchResultsRaw by viewModel.seriesCatalogSearchResults.collectAsStateWithLifecycle()
    val seriesCatalogSearchResults = remember(seriesCatalogSearchResultsRaw, kidsProfile) { KidsModeFilter.filterVod(seriesCatalogSearchResultsRaw, kidsProfile) }
    val seriesWatchlist by viewModel.seriesWatchlist.collectAsStateWithLifecycle()
    val watchProgressMap by viewModel.watchProgressMap.collectAsStateWithLifecycle()

    LaunchedEffect(cineProSubTab) {
        viewModel.selectCineProSubTab(cineProSubTab)
    }

    CineProScreen(
        activeSubTab = cineProSubTab,
        onSelectSubTab = { viewModel.selectCineProSubTab(it) },
        semanaZuekoRows = semanaZuekoRows,
        weeklyPlanItems = weeklyPlanItems,
        topYearMovies = topYearMovies,
        topMonthMovies = topMonthMovies,
        bestRemakes = bestRemakes,
        upcomingReleases = upcomingReleases,
        onRefreshWeeklyCurated = { viewModel.refreshWeeklyCuratedLists() },
        onOpenOrbitalRoulette = { viewModel.openContextualRoulette() },
        onAddCardToWeeklyPlan = { viewModel.addCardToWeeklyPlan(it) },
        smartFolders = globalSmartFolders,
        openedFolder = openedExploreFolder,
        onOpenFolder = { viewModel.openExploreSmartFolder(it) },
        viewMode = settings.channelViewMode,
        onSelectViewMode = { viewModel.setChannelViewMode(it) },
        allActiveM3uItems = emptyList(),
        recentStreamKeys = recentStreamKeys,
        catalogAddons = enabledCatalogAddons,
        onOpenAddonHub = { viewModel.openAddonHub(it) },
        onStartVoiceDictation = { sub ->
            val target = when (sub) {
                CineProSubTab.SERIES_CATALOG -> VoiceTargetScreen.SERIES
                CineProSubTab.MOVIES_CATALOG -> VoiceTargetScreen.MOVIES
                else -> {
                    viewModel.openZuekoAiCenter(com.zuekotv.app.ui.screens.ZuekoAiCenterSection.PLOT_SEARCH)
                    VoiceTargetScreen.ZUEKO_AI
                }
            }
            onStartVoiceDictation(target)
        },
        movieSectionFilter = movieSectionFilter,
        onSelectMovieSectionFilter = { viewModel.selectMovieSectionFilter(it) },
        movieCatalogRows = movieCatalogRows,
        isLoadingMovieCatalog = isLoadingMovieCatalog,
        movieCatalogSearch = movieCatalogSearch,
        onMovieCatalogSearchChange = { viewModel.setMovieCatalogSearch(it) },
        movieCatalogSearchResults = movieCatalogSearchResults,
        onRefreshMovieCatalog = { viewModel.refreshCatalog(MediaType.MOVIE, force = true) },
        movieWatchlist = movieWatchlist,
        movieCategories = emptyList(),
        selectedMovieCategory = "",
        movies = emptyList(),
        onSelectMovieCategory = { viewModel.selectMovieCategory(it) },
        seriesSectionFilter = seriesSectionFilter,
        onSelectSeriesSectionFilter = { viewModel.selectSeriesSectionFilter(it) },
        seriesCatalogRows = seriesCatalogRows,
        isLoadingSeriesCatalog = isLoadingSeriesCatalog,
        seriesCatalogSearch = seriesCatalogSearch,
        onSeriesCatalogSearchChange = { viewModel.setSeriesCatalogSearch(it) },
        seriesCatalogSearchResults = seriesCatalogSearchResults,
        onRefreshSeriesCatalog = { viewModel.refreshCatalog(MediaType.SERIES, force = true) },
        seriesWatchlist = seriesWatchlist,
        seriesCategories = emptyList(),
        selectedSeriesCategory = "",
        seriesGroups = emptyList(),
        activeSeriesGroup = null,
        activeSeriesEpisodes = emptyList(),
        watchProgressMap = watchProgressMap,
        onSelectSeriesCategory = { viewModel.selectSeriesCategory(it) },
        onOpenSeriesGroup = { viewModel.openSeriesGroup(it) },
        onCloseSeriesGroup = { viewModel.closeSeriesGroup() },
        onToggleEpisodeWatched = { ep, w -> viewModel.toggleEpisodeWatched(ep, w) },
        onOpenVodCatalogItem = { viewModel.openVodCatalogItem(it) },
        onGoToAddonSettings = { viewModel.navigateToVodAddonSettings() },
        onPlayM3uItem = { viewModel.playMediaItem(it) },
        onOpenM3uDetail = { viewModel.openItemDetail(it) },
        onToggleFavoriteM3u = { viewModel.toggleFavorite(it) },
        isCategoryLocked = { type, cat -> viewModel.isCategoryLocked(type, cat) },
        onPlayVodBestUrlAi = { card -> viewModel.openVodCatalogItem(card, forceAutoPlayBestAi = true) },
        onToggleVodMyList = { card -> viewModel.toggleVodCardInWatchlist(card) }
    )
}

@Composable
private fun ProfileAiDestinationPane(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tasteSnapshot by viewModel.tasteSnapshot.collectAsStateWithLifecycle()
    val weeklyPlanItems by viewModel.weeklyPlanItems.collectAsStateWithLifecycle()
    val atmosphereCatalog by viewModel.atmosphereCatalog.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
    // v1.3.0 Perfiles Rápidos (Principal / Niños + PIN opcional de salida)
    QuickProfileSwitcher(
        isKids = KidsModeFilter.isKids(profileState.profileId),
        hasPin = profileState.kidsPinHash.isNotBlank(),
        onEnterKids = { pin -> viewModel.switchToKidsProfile(pin) },
        onExitKids = { pin -> viewModel.exitKidsProfile(pin) },
        onSetPin = { pin -> viewModel.setKidsPin(pin) },
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 6.dp)
    )
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
    ProfileAiScreen(
        settings = settings,
        tasteSnapshot = tasteSnapshot,
        weeklyPlanItems = weeklyPlanItems,
        atmosphereCatalog = atmosphereCatalog,
        onUploadGalleryPhoto = { viewModel.uploadPhotoToDynamicGallery(it) },
        onOpenQrBridge = { viewModel.startQrMagicServer() },
        onToggleRandomWallpaper = { viewModel.setRandomWallpaperEnabled(it) },
        onSelectRandomInterval = { viewModel.setRandomWallpaperInterval(it) },
        onNextBackgroundNow = { viewModel.rotateRandomWallpaperNow() },
        onLockCurrentBackground = { viewModel.lockCurrentAtmosphereBackground() },
        onTogglePhotoInRotation = { viewModel.toggleWallpaperInRotation(it) },
        onSelectSpecificAtmosphereItem = { viewModel.selectSpecificAtmosphereItem(it) },
        onDeleteCustomGalleryPhoto = { viewModel.deleteCustomGalleryWallpaper(it) },
        onUpdateBackgroundDim = { viewModel.updateBackgroundDim(it) },
        onSelectProfileMood = { viewModel.setActiveProfileMood(it) },
        onOpenOrbitalRoulette = { viewModel.openContextualRoulette() },
        onResetTasteDna = { viewModel.resetTasteDna() },
        onCycleWeeklyPriority = { viewModel.cycleWeeklyPlanPriority(it) },
        onRemoveWeeklyItem = { viewModel.removeWeeklyPlanItem(it) },
        onRefreshWeeklyEpisodes = { viewModel.refreshWeeklySeriesEpisodes() },
        onOpenVodItem = { viewModel.openVodCatalogItem(it) },
        onShowToast = { viewModel.emitToast(it) }
    )
    }
    }
}

@Composable
private fun SettingsDestinationPane(viewModel: MainViewModel) {
    val uiSettingsFlow = remember(viewModel.settings) {
        viewModel.settings.map { it.withoutWallpaperTickFields() }.distinctUntilChanged()
    }
    val settings by uiSettingsFlow.collectAsStateWithLifecycle(
        initialValue = viewModel.settings.value.withoutWallpaperTickFields()
    )
    val settingsHubSubTab by viewModel.settingsHubSubTab.collectAsStateWithLifecycle()
    val doctorReport by viewModel.doctorReport.collectAsStateWithLifecycle()
    val isRunningDoctorAi by viewModel.isRunningDoctorAi.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val playlistCountsMap by viewModel.playlistCountsMap.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isCleaningM3uWithAi by viewModel.isCleaningM3uWithAi.collectAsStateWithLifecycle()
    val atmosphereCatalog by viewModel.atmosphereCatalog.collectAsStateWithLifecycle()
    val vodAddons by viewModel.vodAddons.collectAsStateWithLifecycle()
    val addonDiagnostics by viewModel.addonDiagnostics.collectAsStateWithLifecycle()
    val addonQuickPing by viewModel.addonQuickPing.collectAsStateWithLifecycle()
    val testingAddonId by viewModel.testingAddonId.collectAsStateWithLifecycle()
    val isInstallingAddon by viewModel.isInstallingAddon.collectAsStateWithLifecycle()
    val focusAddonsTick by viewModel.focusAddonsInSettingsTick.collectAsStateWithLifecycle()
    val torrentCacheBytes by viewModel.torrentCacheBytes.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val isTestingGroq by viewModel.isTestingGroq.collectAsStateWithLifecycle()
    val groqConnectionStatus by viewModel.groqConnectionStatus.collectAsStateWithLifecycle()
    val lastCrashReport by viewModel.lastCrashReport.collectAsStateWithLifecycle()

    SettingsScreen(
        settings = settings,
        activeHubTab = settingsHubSubTab,
        onSelectHubTab = { viewModel.selectSettingsHubSubTab(it) },
        doctorReport = doctorReport,
        isRunningDoctorAi = isRunningDoctorAi,
        onRunDoctorAiNow = { viewModel.runDoctorZuekoAiNow() },
        onApplyDoctorFix = { viewModel.applyDoctorZuekoFix(it) },
        onFreeRamAndCacheNow = { viewModel.freeRamAndAllCachesNow() },
        onToggleTurboTvMode = { viewModel.setTurboTvModeEnabled(it) },
        m3uSources = sources,
        playlistCountsMap = playlistCountsMap,
        isSyncingM3u = isSyncing,
        isCleaningM3uWithAi = isCleaningM3uWithAi,
        onAddM3uUrl = { n, u, epg, ua, cua, hrs -> viewModel.addM3uUrl(n, u, epg, ua, cua, hrs) },
        onAddM3uFile = { n, uri, ua, cua -> viewModel.addM3uFile(n, uri, ua, cua) },
        onSyncM3uSource = { viewModel.syncSingleSource(it) },
        onRenameM3uSource = { id, newName -> viewModel.renameM3uSource(id, newName) },
        onToggleEnableM3uSource = { viewModel.toggleSourceEnabled(it) },
        onSetM3uSourceEnabled = { src, enabled -> viewModel.setSourceEnabled(src, enabled) },
        onEnableOnlyM3uSource = { viewModel.enableOnlyM3uSource(it) },
        onToggleLockM3uSource = { src ->
            viewModel.requireParentalUnlock { viewModel.toggleSourceParentalLock(src) }
        },
        onDeleteM3uSource = { viewModel.deleteSource(it) },
        onAutoCleanM3uWithAi = { viewModel.autoCleanM3uWithAi() },
        onOpenAddM3uDialog = { viewModel.openAddM3uQuickDialog() },
        atmosphereCatalog = atmosphereCatalog,
        onUploadCustomGalleryWallpaper = { viewModel.uploadPhotoToDynamicGallery(it) },
        onSelectSpecificAtmosphereItem = { viewModel.selectSpecificAtmosphereItem(it) },
        onToggleWallpaperInRotation = { viewModel.toggleWallpaperInRotation(it) },
        onDeleteCustomGalleryPhoto = { viewModel.deleteCustomGalleryWallpaper(it) },
        onLockCurrentBackground = { viewModel.lockCurrentAtmosphereBackground() },
        onSelectTorrentMaxCacheMb = { viewModel.setTorrentMaxCacheMb(it) },
        vodAddons = vodAddons,
        addonDiagnostics = addonDiagnostics,
        addonQuickPing = addonQuickPing,
        testingAddonId = testingAddonId,
        isInstallingAddon = isInstallingAddon,
        focusVodAddonsTrigger = focusAddonsTick,
        torrentCacheBytes = torrentCacheBytes,
        isCheckingUpdate = isCheckingUpdate,
        isTestingGroq = isTestingGroq,
        groqConnectionStatus = groqConnectionStatus,
        onSelectDeviceUiMode = { viewModel.selectDeviceUiMode(it, showToastFeedback = true) },
        onToggleCineOnlyMode = { viewModel.setCineOnlyMode(it) },
        onSelectBufferProfile = { viewModel.setBufferProfile(it) },
        onSelectPreferredAudioLang = { viewModel.setPreferredAudioLang(it) },
        onSelectPreferredSubtitleLang = { viewModel.setPreferredSubtitleLang(it) },
        onSelectTorrentMaxPeers = { viewModel.setTorrentMaxPeers(it) },
        onClearTorrentCacheNow = { viewModel.clearTorrentCacheNow() },
        onRefreshTorrentCacheSize = { viewModel.refreshTorrentCacheSize() },
        onValidateAddonUrlPing = { viewModel.validateAddonManifestPing(it) },
        onToggleDirectHttpOnlyAddons = { viewModel.setDirectHttpOnlyAddons(it) },
        onInstallVodAddon = { viewModel.installVodAddon(it) },
        onToggleVodAddon = { id, enabled -> viewModel.toggleVodAddon(id, enabled) },
        onMoveVodAddonOrder = { id, up -> viewModel.moveVodAddonOrder(id, up) },
        onConfigureVodAddon = { viewModel.openAddonConfigure(it) },
        onOpenAddonHub = { viewModel.openAddonHub(it) },
        onDeleteVodAddon = { viewModel.deleteVodAddon(it) },
        onTestVodAddon = { viewModel.testVodAddon(it) },
        onExplainDiagnosticError = { t, err -> viewModel.explainErrorWithAi(t, err) },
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
        onExportBackup = { uri, incKey -> viewModel.exportBackupToUri(uri, incKey) },
        onImportBackup = { viewModel.importBackupFromUri(it) },
        onToggleGroqEnabled = { viewModel.setGroqEnabled(it) },
        onSaveGroqSettings = { k, m -> viewModel.saveGroqSettings(k, m) },
        onTestGroqConnection = { k, m -> viewModel.testGroqConnection(k, m) },
        onUpdateGroqFeatureFlags = { w, syn, sm, st ->
            viewModel.updateGroqFeatureFlags(w, syn, sm, st)
        },
        onToggleAutoCheckUpdates = { viewModel.setAutoCheckUpdates(it) },
        onCheckUpdatesNow = { viewModel.checkUpdatesManually() },
        onToggleAutoPlayBestUrlAi = { viewModel.setAutoPlayBestUrlAi(it) },
        lastCrashReport = lastCrashReport,
        onRefreshLastCrash = { viewModel.refreshLastCrashReport() },
        onClearLastCrash = { viewModel.clearLastCrashReport() },
        onOpenWallpaperProStudio = { viewModel.openWallpaperStudio() },
        externalPremiumM3uUrls = settings.externalPremiumM3uUrls,
        onAddExternalPremiumM3uUrl = { viewModel.addExternalPremiumM3uUrl(it) },
        onRemoveExternalPremiumM3uUrl = { viewModel.removeExternalPremiumM3uUrl(it) },
        onShowToast = { viewModel.emitToast(it) }
    )
}

private fun iconForDestination(dest: AppDestination): ImageVector = when (dest) {
    AppDestination.HOME -> Icons.Default.Home
    AppDestination.LIVE_TV -> ZuekoIcons.Playlists
    AppDestination.CINE_PRO -> ZuekoIcons.CompassExplore
    AppDestination.PROFILE_AI -> ZuekoIcons.ProfileDna
    AppDestination.SETTINGS -> Icons.Default.Settings
    AppDestination.EXPLORE -> ZuekoIcons.CompassExplore
    AppDestination.MOVIES -> ZuekoIcons.Movie
    AppDestination.SERIES -> ZuekoIcons.Series
    AppDestination.SOURCES -> ZuekoIcons.Playlists
}

private fun compactDockLabel(dest: AppDestination): String = when (dest) {
    AppDestination.HOME -> "Inicio"
    AppDestination.LIVE_TV -> "Listas M3U"
    AppDestination.MOVIES -> "Películas"
    AppDestination.CINE_PRO -> "Cine PRO"
    AppDestination.PROFILE_AI -> "Perfil IA"
    AppDestination.SETTINGS -> "Ajustes"
    else -> dest.label
}

data class SideRailSubItem(
    val key: String,
    val label: String,
    val parent: AppDestination,
    val m3uSubFilter: com.zuekotv.app.data.model.M3uExclusiveSubFilter? = null,
    val liveFolder: SmartFolderKind? = null,
    val cineSubTab: CineProSubTab? = null,
    val settingsTab: SettingsHubSubTab? = null
)

/**
 * Smart Accordion Controller for the Left Cyber-Orbital Side Rail (v1.2.3):
 * - Expanding one left drawer automatically collapses any previously open drawer,
 *   preventing over-long lists inside Android TV's 540 dp viewport.
 * - Clicking a non-expandable destination also collapses any open drawer.
 */
object SideRailAccordionController {
    fun hasExpandableDrawer(dest: AppDestination): Boolean {
        return dest == AppDestination.LIVE_TV ||
            dest == AppDestination.CINE_PRO ||
            dest == AppDestination.SETTINGS
    }

    fun toggleDrawer(
        currentExpanded: AppDestination?,
        clickedDest: AppDestination
    ): AppDestination? {
        if (!hasExpandableDrawer(clickedDest)) return null
        return if (currentExpanded == clickedDest) null else clickedDest
    }

    fun subItemsFor(dest: AppDestination): List<SideRailSubItem> = when (dest) {
        AppDestination.LIVE_TV -> listOf(
            SideRailSubItem("m3u_colombia", "🇨🇴 TV Colombia", AppDestination.LIVE_TV, m3uSubFilter = com.zuekotv.app.data.model.M3uExclusiveSubFilter.TV_COLOMBIA),
            SideRailSubItem("m3u_live", "TV en Vivo", AppDestination.LIVE_TV, m3uSubFilter = com.zuekotv.app.data.model.M3uExclusiveSubFilter.LIVE_TV, liveFolder = SmartFolderKind.ALL_LISTS),
            SideRailSubItem("m3u_movies", "Películas M3U", AppDestination.LIVE_TV, m3uSubFilter = com.zuekotv.app.data.model.M3uExclusiveSubFilter.MOVIES_M3U),
            SideRailSubItem("m3u_series", "Series M3U", AppDestination.LIVE_TV, m3uSubFilter = com.zuekotv.app.data.model.M3uExclusiveSubFilter.SERIES_M3U),
            SideRailSubItem("m3u_favs", "Favoritos M3U", AppDestination.LIVE_TV, m3uSubFilter = com.zuekotv.app.data.model.M3uExclusiveSubFilter.FAVORITES_M3U),
            SideRailSubItem("m3u_sports", "Deportes", AppDestination.LIVE_TV, liveFolder = SmartFolderKind.SPORTS),
            SideRailSubItem("m3u_news", "Noticias", AppDestination.LIVE_TV, liveFolder = SmartFolderKind.NEWS),
            SideRailSubItem("m3u_kids", "Infantil", AppDestination.LIVE_TV, liveFolder = SmartFolderKind.KIDS)
        )
        AppDestination.CINE_PRO -> listOf(
            SideRailSubItem("cine_semana", "Semana Zueko", AppDestination.CINE_PRO, cineSubTab = CineProSubTab.SEMANA_ZUEKO),
            SideRailSubItem("cine_top", "Top Año y Mes", AppDestination.CINE_PRO, cineSubTab = CineProSubTab.TOP_RANKINGS),
            SideRailSubItem("cine_rank", "Ranking Detallado", AppDestination.CINE_PRO, cineSubTab = CineProSubTab.INTERACTIVE_RANKING),
            SideRailSubItem("cine_remakes", "Mejores Remakes", AppDestination.CINE_PRO, cineSubTab = CineProSubTab.BEST_REMAKES),
            SideRailSubItem("cine_upcoming", "Estrenos / Próximos", AppDestination.CINE_PRO, cineSubTab = CineProSubTab.RELEASES_UPCOMING),
            SideRailSubItem("cine_series", "Series VOD", AppDestination.CINE_PRO, cineSubTab = CineProSubTab.SERIES_CATALOG),
            SideRailSubItem("cine_folders", "Carpetas 3D", AppDestination.CINE_PRO, cineSubTab = CineProSubTab.FOLDERS_3D)
        )
        AppDestination.SETTINGS -> listOf(
            SideRailSubItem("set_addons", "Complementos Stremio", AppDestination.SETTINGS, settingsTab = SettingsHubSubTab.STREMIO_ADDONS),
            SideRailSubItem("set_m3u", "Listas M3U", AppDestination.SETTINGS, settingsTab = SettingsHubSubTab.M3U_LISTS),
            SideRailSubItem("set_qr", "Puente QR Celular↔TV", AppDestination.SETTINGS, settingsTab = SettingsHubSubTab.QR_BRIDGE),
            SideRailSubItem("set_bg", "Fondos Dinámicos", AppDestination.SETTINGS, settingsTab = SettingsHubSubTab.DYNAMIC_BACKGROUNDS),
            SideRailSubItem("set_ai", "IA & Sistema", AppDestination.SETTINGS, settingsTab = SettingsHubSubTab.SYSTEM_AI_PLAYER)
        )
        else -> emptyList()
    }
}

/**
 * Android TV / Horizontal Collapsible Cyber-Orbital Side Rail (v1.2.3):
 * - Rigid Two-Zone `Column(Modifier.fillMaxSize())` architecture:
 *   1. Scrollable Top/Middle Zone (`Modifier.weight(1f).verticalScroll(...)`): holds all navigation sections
 *      and expandable Smart Accordion drawers (expanding one drawer automatically collapses all others).
 *   2. Immovable Fixed Footer (below `weight(1f)`): subtle `HorizontalDivider` + fixed bottom container with
 *      safe `12.dp` bottom padding holding the `"Zueko AI"` button (never inside an overlapping `Box` and
 *      never inside the drawers block — 100% visible, clickable, and focusable regardless of drawer state).
 * - Clean D-Pad Focus Wiring: Down from the last visible scrollable item jumps cleanly to `"Zueko AI"`,
 *   and Up from `"Zueko AI"` returns cleanly to the scrollable zone without ever getting stuck.
 */
private data class CosmicSideRailEntry(
    val id: String,
    val label: String,
    val glyph: com.zuekotv.app.ui.components.CosmicSideNavGlyph,
    val matchDestinations: Set<AppDestination> = emptySet(),
    val accordionKeyDest: AppDestination? = null,
    val onClickAction: () -> Unit
)

@Composable
private fun CyberOrbitalSideRail(
    destinations: List<AppDestination>,
    selected: AppDestination,
    cineOnlyMode: Boolean = false,
    onSelect: (AppDestination) -> Unit,
    onSelectSubItem: (SideRailSubItem) -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenAddons: () -> Unit = {},
    onOpenZuekoAi: () -> Unit
) {
    val isTv = LocalIsTvDevice.current
    var pinnedExpanded by remember { mutableStateOf(!isTv) }
    var railHasFocus by remember { mutableStateOf(false) }
    var expandedDrawerDest by remember { mutableStateOf<AppDestination?>(null) }
    val isExpanded = pinnedExpanded || railHasFocus

    // Zero multi-frame layout animation on Android TV for instant 60 FPS D-Pad response
    val railWidth = if (isTv) {
        if (isExpanded) 226.dp else 80.dp
    } else {
        val animWidth by animateDpAsState(
            targetValue = if (isExpanded) 226.dp else 82.dp,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "orbital_rail_width"
        )
        animWidth
    }
    val railShape = RoundedCornerShape(26.dp)
    val navScrollState = rememberScrollState()
    val lastScrollableItemFocusRequester = remember { FocusRequester() }
    val bottomAiFocusRequester = remember { FocusRequester() }
    val bottomSettingsFocusRequester = remember { FocusRequester() }

    val scrollableCosmicEntries = remember(cineOnlyMode, destinations) {
        buildList {
            add(
                CosmicSideRailEntry(
                    id = "cosmic_search",
                    label = "Buscar",
                    glyph = com.zuekotv.app.ui.components.CosmicSideNavGlyph.SEARCH_ORBIT,
                    onClickAction = onOpenSearch
                )
            )
            add(
                CosmicSideRailEntry(
                    id = "cosmic_home",
                    label = "Inicio",
                    glyph = com.zuekotv.app.ui.components.CosmicSideNavGlyph.PORTAL_HOME,
                    matchDestinations = setOf(AppDestination.HOME),
                    onClickAction = { onSelect(AppDestination.HOME) }
                )
            )
            add(
                CosmicSideRailEntry(
                    id = "cosmic_movies",
                    label = "Películas",
                    glyph = com.zuekotv.app.ui.components.CosmicSideNavGlyph.RINGED_REEL_MOVIES,
                    matchDestinations = setOf(AppDestination.MOVIES),
                    onClickAction = { onSelect(AppDestination.MOVIES) }
                )
            )
            add(
                CosmicSideRailEntry(
                    id = "cosmic_series",
                    label = "Series",
                    glyph = com.zuekotv.app.ui.components.CosmicSideNavGlyph.STACKED_SERIES,
                    matchDestinations = setOf(AppDestination.SERIES, AppDestination.CINE_PRO, AppDestination.EXPLORE),
                    accordionKeyDest = AppDestination.CINE_PRO,
                    onClickAction = { onSelect(AppDestination.SERIES) }
                )
            )
            if (!cineOnlyMode) {
                add(
                    CosmicSideRailEntry(
                        id = "cosmic_live_m3u",
                        label = "TV en Vivo / Listas M3U",
                        glyph = com.zuekotv.app.ui.components.CosmicSideNavGlyph.ORBITAL_ANTENNA_LIVE,
                        matchDestinations = setOf(AppDestination.LIVE_TV, AppDestination.SOURCES),
                        accordionKeyDest = AppDestination.LIVE_TV,
                        onClickAction = { onSelect(AppDestination.LIVE_TV) }
                    )
                )
            }
            add(
                CosmicSideRailEntry(
                    id = "cosmic_addons",
                    label = "Complementos",
                    glyph = com.zuekotv.app.ui.components.CosmicSideNavGlyph.CONSTELLATION_CUBE_ADDONS,
                    onClickAction = onOpenAddons
                )
            )
        }
    }

    val lastEntry = scrollableCosmicEntries.lastOrNull()
    val lastEntrySubItems = remember(isExpanded, expandedDrawerDest, lastEntry) {
        val acc = lastEntry?.accordionKeyDest
        if (isExpanded && acc != null && expandedDrawerDest == acc) {
            SideRailAccordionController.subItemsFor(acc)
        } else {
            emptyList()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(railWidth)
            .padding(10.dp)
            .then(
                if (!isTv) {
                    Modifier.shadow(14.dp, railShape, clip = false, ambientColor = ZuekoViolet, spotColor = ZuekoSky)
                } else {
                    Modifier
                }
            )
            .clip(railShape)
            // Image 3 Exact Dark Crystal Background Color(0xB80B0F1E) + Fine Luminous 1.dp Integer Border
            .background(Color(0xB80B0F1E))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        ZuekoSky.copy(alpha = 0.78f),
                        ZuekoViolet.copy(alpha = 0.72f),
                        ZuekoAmber.copy(alpha = 0.42f),
                        ZuekoSky.copy(alpha = 0.55f)
                    )
                ),
                shape = railShape
            )
            .focusGroup()
            .onFocusChanged { railHasFocus = it.hasFocus }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Official ZUEKO TV Logo Header (REGLA 0: 100% Untouched R.drawable.zueko_logo)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isExpanded) Arrangement.SpaceBetween else Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.zueko_logo),
                    contentDescription = "ZUEKO TV",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(if (isExpanded) 40.dp else 34.dp)
                        .weight(1f, fill = false)
                )
                if (isExpanded) {
                    GlassIconButton(
                        icon = if (pinnedExpanded) ZuekoIcons.SidebarCollapse else ZuekoIcons.SidebarExpand,
                        contentDescription = "Colapsar o Fijar Rail",
                        tint = ZuekoSky,
                        buttonSize = 28.dp,
                        iconSize = 14.dp,
                        onClick = { pinnedExpanded = !pinnedExpanded }
                    )
                }
            }

            // ZONE 1: Scrollable Cosmic Navigation Items & Smart Accordion Drawers
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(navScrollState)
                    .padding(vertical = 3.dp)
            ) {
                scrollableCosmicEntries.forEach { entry ->
                    val isSel = selected in entry.matchDestinations
                    val accDest = entry.accordionKeyDest
                    val hasDrawer = accDest != null && SideRailAccordionController.hasExpandableDrawer(accDest)
                    val isDrawerOpen = isExpanded && accDest != null && expandedDrawerDest == accDest
                    val subItems = if (isDrawerOpen && accDest != null) SideRailAccordionController.subItemsFor(accDest) else emptyList()
                    val isVeryLastScrollableNode = (entry.id == lastEntry?.id && lastEntrySubItems.isEmpty())

                    GlassFocusableCard(
                        onClick = {
                            expandedDrawerDest = if (accDest != null) {
                                SideRailAccordionController.toggleDrawer(expandedDrawerDest, accDest)
                            } else {
                                null
                            }
                            entry.onClickAction()
                        },
                        selected = isSel,
                        shape = RoundedCornerShape(16.dp),
                        focusScale = 1.04f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isVeryLastScrollableNode) {
                                    Modifier
                                        .focusRequester(lastScrollableItemFocusRequester)
                                        .focusProperties { down = bottomAiFocusRequester }
                                } else {
                                    Modifier
                                }
                            )
                    ) { isFocused ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (isExpanded) 9.dp else 0.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (isExpanded) Arrangement.Start else Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSel || isFocused) {
                                            Brush.radialGradient(
                                                listOf(
                                                    ZuekoSky.copy(alpha = 0.36f),
                                                    ZuekoViolet.copy(alpha = 0.30f),
                                                    Color.Transparent
                                                )
                                            )
                                        } else {
                                            Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                        }
                                    )
                                    .border(
                                        width = 2.dp,
                                        brush = if (isSel || isFocused) {
                                            Brush.linearGradient(listOf(ZuekoSky, ZuekoViolet, ZuekoAmber))
                                        } else {
                                            Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                com.zuekotv.app.ui.components.CosmicNavIconCanvas(
                                    glyph = entry.glyph,
                                    highlighted = isSel || isFocused,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (isExpanded) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = entry.label,
                                    color = if (isSel || isFocused) Color.White else ZuekoTextSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasDrawer) {
                                    Text(
                                        text = if (isDrawerOpen) "▴" else "▾",
                                        color = if (isDrawerOpen || isFocused) ZuekoSky else ZuekoTextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (subItems.isNotEmpty()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 13.dp, top = 1.dp, bottom = 2.dp)
                        ) {
                            subItems.forEachIndexed { subIdx, subItem ->
                                val isLastSubNode = (entry.id == lastEntry?.id && subIdx == subItems.lastIndex)
                                GlassFocusableCard(
                                    onClick = { onSelectSubItem(subItem) },
                                    shape = RoundedCornerShape(11.dp),
                                    focusScale = 1.03f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isLastSubNode) {
                                                Modifier
                                                    .focusRequester(lastScrollableItemFocusRequester)
                                                    .focusProperties { down = bottomAiFocusRequester }
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) { subFocused ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "✦",
                                            color = if (subFocused) ZuekoAmber else ZuekoSky,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = subItem.label,
                                            color = if (subFocused) Color.White else ZuekoTextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ZONE 2: Immovable Bottom Cosmic Footer — 7) Saturno Brillante "Zueko AI" + 8) Engranaje Orbital "Ajustes"
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.14f),
                thickness = 1.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 10.dp)
            ) {
                // 7) Saturno Brillante: Zueko AI (opens Centro Zueko AI)
                GlassFocusableCard(
                    onClick = onOpenZuekoAi,
                    shape = RoundedCornerShape(16.dp),
                    focusScale = 1.04f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(bottomAiFocusRequester)
                        .focusProperties {
                            up = lastScrollableItemFocusRequester
                            down = bottomSettingsFocusRequester
                        }
                ) { isFocused ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isExpanded) 10.dp else 0.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (isExpanded) Arrangement.Start else Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            ZuekoAmber.copy(alpha = if (isFocused) 0.42f else 0.22f),
                                            ZuekoViolet.copy(alpha = 0.26f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .border(
                                    width = 2.dp,
                                    brush = Brush.linearGradient(listOf(ZuekoAmber, ZuekoSky, ZuekoViolet)),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            com.zuekotv.app.ui.components.CosmicNavIconCanvas(
                                glyph = com.zuekotv.app.ui.components.CosmicSideNavGlyph.GLOWING_SATURN_AI,
                                highlighted = true,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (isExpanded) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Zueko AI",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 8) Engranaje Orbital: Ajustes
                val isSettingsSel = selected == AppDestination.SETTINGS || selected == AppDestination.PROFILE_AI
                GlassFocusableCard(
                    onClick = { onSelect(AppDestination.SETTINGS) },
                    selected = isSettingsSel,
                    shape = RoundedCornerShape(16.dp),
                    focusScale = 1.04f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(bottomSettingsFocusRequester)
                        .focusProperties {
                            up = bottomAiFocusRequester
                        }
                ) { isFocused ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isExpanded) 10.dp else 0.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (isExpanded) Arrangement.Start else Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSettingsSel || isFocused) {
                                        Brush.radialGradient(
                                            listOf(
                                                ZuekoSky.copy(alpha = 0.34f),
                                                ZuekoViolet.copy(alpha = 0.28f),
                                                Color.Transparent
                                            )
                                        )
                                    } else {
                                        Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                    }
                                )
                                .border(
                                    width = 2.dp,
                                    brush = if (isSettingsSel || isFocused) {
                                        Brush.linearGradient(listOf(ZuekoSky, ZuekoViolet, ZuekoAmber))
                                    } else {
                                        Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                    },
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            com.zuekotv.app.ui.components.CosmicNavIconCanvas(
                                glyph = com.zuekotv.app.ui.components.CosmicSideNavGlyph.ORBITAL_GEAR_SETTINGS,
                                highlighted = isSettingsSel || isFocused,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (isExpanded) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Ajustes",
                                color = if (isSettingsSel || isFocused) Color.White else ZuekoTextSecondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mobile Translucent Floating Capsule Dock with Adaptive Sections:
 * Inicio, TV en Vivo, Películas, Cine PRO, Mi Perfil IA, Fuentes & Ajustes.
 */
@Composable
private fun CyberOrbitalFloatingDock(
    destinations: List<AppDestination>,
    selected: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    val capsuleShape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (!isTv) {
                    Modifier.shadow(16.dp, capsuleShape, clip = false, ambientColor = ZuekoViolet, spotColor = ZuekoSky)
                } else {
                    Modifier
                }
            )
            .clip(capsuleShape)
            .background(Color(0xCC0A0D18))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        ZuekoViolet.copy(alpha = 0.78f),
                        ZuekoSky.copy(alpha = 0.78f),
                        ZuekoViolet.copy(alpha = 0.55f)
                    )
                ),
                shape = capsuleShape
            )
            .focusGroup()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val isSel = selected == dest
                GlassFocusableCard(
                    onClick = { onSelect(dest) },
                    selected = isSel,
                    shape = RoundedCornerShape(22.dp),
                    focusScale = 1.04f,
                    modifier = Modifier.weight(1f)
                ) { isFocused ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = iconForDestination(dest),
                            contentDescription = dest.label,
                            tint = if (isSel || isFocused) ZuekoSky else ZuekoTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = compactDockLabel(dest),
                            color = if (isSel || isFocused) Color.White else ZuekoTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (isSel || isFocused) FontWeight.ExtraBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
