package com.zuekotv.app.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.zuekotv.app.BuildConfig
import com.zuekotv.app.data.ai.GroqAiService
import com.zuekotv.app.data.backup.BackupManager
import com.zuekotv.app.data.local.PlaylistSourceContentCounts
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.model.AddonDiagnosticResult
import com.zuekotv.app.data.model.AddonQuickPingState
import com.zuekotv.app.data.model.AtmosphereWallpaperItem
import com.zuekotv.app.data.model.BufferProfile
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.DeviceUiMode
import com.zuekotv.app.data.model.DoctorActionFix
import com.zuekotv.app.data.model.DoctorHealthLevel
import com.zuekotv.app.data.model.DoctorZuekoReport
import com.zuekotv.app.data.model.PreferredAudioLang
import com.zuekotv.app.data.model.PreferredSubtitleLang
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.model.RandomWallpaperInterval
import com.zuekotv.app.data.model.SettingsHubSubTab
import com.zuekotv.app.data.model.UserAgentPreset
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.data.stremio.VodCatalogAddonEngine
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.SaturnOrbitLoader
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalDynamicAccentColor
import com.zuekotv.app.ui.theme.LocalGlassOpacity
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoCyberGlass
import com.zuekotv.app.ui.theme.ZuekoCyberGlassElevated
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextPrimary
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.util.BestUrlSelectorEngine
import com.zuekotv.app.util.SmartCacheCleaner
import com.zuekotv.app.util.SmartCacheUsageSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Anti-jitter invariants for Android TV & Mobile SettingsScreen:
 * - Zero layout/measurement mutation on focus (fixed 1.5.dp border, fixed padding, fixed fontWeight, fixed height, fixed maxLines).
 * - GPU-only focus highlight via Modifier.graphicsLayer { scaleX = 1.02f; scaleY = 1.02f } + border/background color change.
 * - BringIntoViewRequester triggered strictly on false -> true transition of focusState.isFocused.
 */
object SettingsFocusSpec {
    const val FIXED_BORDER_DP: Int = 2
    const val FOCUS_SCALE_GPU: Float = 1.02f
    const val TV_STATIC_SCALE_GPU: Float = 1.0f
    const val UNFOCUSED_SCALE_GPU: Float = 1.0f
    const val CONTENT_PADDING_DP: Int = 24

    fun shouldTriggerBringIntoView(wasFocused: Boolean, isNowFocused: Boolean): Boolean {
        return !wasFocused && isNowFocused
    }

    fun borderWidthDpForState(@Suppress("UNUSED_PARAMETER") isFocused: Boolean): Int {
        return FIXED_BORDER_DP
    }

    fun targetFocusScale(isTv: Boolean, isFocused: Boolean): Float {
        if (isTv || !isFocused) return TV_STATIC_SCALE_GPU
        return FOCUS_SCALE_GPU
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.settingsGpuFocus(
    enabled: Boolean = true,
    focusScale: Float = SettingsFocusSpec.FOCUS_SCALE_GPU,
    enableBringIntoView: Boolean = true,
    onFocusStateChanged: (Boolean) -> Unit
): Modifier {
    val isTv = LocalIsTvDevice.current
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    var wasFocused by remember { mutableStateOf(false) }

    val scaleMod = if (isTv) {
        Modifier
    } else {
        val scale by animateFloatAsState(
            targetValue = if (wasFocused && enabled) focusScale else SettingsFocusSpec.UNFOCUSED_SCALE_GPU,
            animationSpec = tween(durationMillis = 120),
            label = "settings_gpu_focus_scale"
        )
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }

    val relocationMod = if (enableBringIntoView) {
        Modifier.bringIntoViewRequester(bringIntoViewRequester)
    } else {
        Modifier
    }

    return this
        .zIndex(if (wasFocused && enabled) 1f else 0f)
        .then(relocationMod)
        .onFocusChanged { focusState ->
            val nowFocused = focusState.isFocused
            if (enableBringIntoView &&
                enabled &&
                SettingsFocusSpec.shouldTriggerBringIntoView(wasFocused, nowFocused)
            ) {
                scope.launch {
                    runCatching { bringIntoViewRequester.bringIntoView() }
                }
            }
            if (wasFocused != nowFocused) {
                wasFocused = nowFocused
                onFocusStateChanged(nowFocused)
            }
        }
        .then(scaleMod)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettingsState,
    activeHubTab: SettingsHubSubTab = SettingsHubSubTab.STREMIO_ADDONS,
    onSelectHubTab: (SettingsHubSubTab) -> Unit = {},
    // Doctor Zueko AI & Anti-RAM / Anti-Cache Controls
    doctorReport: DoctorZuekoReport? = null,
    isRunningDoctorAi: Boolean = false,
    onRunDoctorAiNow: () -> Unit = {},
    onApplyDoctorFix: (DoctorActionFix) -> Unit = {},
    onFreeRamAndCacheNow: () -> Unit = {},
    onToggleTurboTvMode: (Boolean) -> Unit = {},
    // M3U Sources Hub props
    m3uSources: List<PlaylistSourceEntity> = emptyList(),
    playlistCountsMap: Map<Long, PlaylistSourceContentCounts> = emptyMap(),
    isSyncingM3u: Boolean = false,
    isCleaningM3uWithAi: Boolean = false,
    onAddM3uUrl: (name: String, url: String, epgUrl: String, ua: UserAgentPreset, customUa: String, autoHours: Int) -> Unit = { _, _, _, _, _, _ -> },
    onAddM3uFile: (name: String, uri: Uri, ua: UserAgentPreset, customUa: String) -> Unit = { _, _, _, _ -> },
    onSyncM3uSource: (PlaylistSourceEntity) -> Unit = {},
    onRenameM3uSource: (Long, String) -> Unit = { _, _ -> },
    onToggleEnableM3uSource: (PlaylistSourceEntity) -> Unit = {},
    onSetM3uSourceEnabled: (PlaylistSourceEntity, Boolean) -> Unit = { src, _ -> onToggleEnableM3uSource(src) },
    onEnableOnlyM3uSource: (PlaylistSourceEntity) -> Unit = {},
    onToggleLockM3uSource: (PlaylistSourceEntity) -> Unit = {},
    onDeleteM3uSource: (Long) -> Unit = {},
    onAutoCleanM3uWithAi: () -> Unit = {},
    onOpenAddM3uDialog: () -> Unit = {},
    // Dynamic Backgrounds Catalog & Torrent Cache limit
    atmosphereCatalog: List<AtmosphereWallpaperItem> = emptyList(),
    onUploadCustomGalleryWallpaper: (Uri) -> Unit = {},
    onSelectSpecificAtmosphereItem: (AtmosphereWallpaperItem) -> Unit = {},
    onToggleWallpaperInRotation: (String) -> Unit = {},
    onDeleteCustomGalleryPhoto: (String) -> Unit = {},
    onLockCurrentBackground: () -> Unit = {},
    onSelectTorrentMaxCacheMb: (Int) -> Unit = {},
    // Existing Addons, Player & System props
    vodAddons: List<VodAddonEntity>,
    addonDiagnostics: Map<Long, AddonDiagnosticResult>,
    addonQuickPing: AddonQuickPingState = AddonQuickPingState(),
    testingAddonId: Long?,
    isInstallingAddon: Boolean,
    focusVodAddonsTrigger: Int,
    torrentCacheBytes: Long,
    isCheckingUpdate: Boolean,
    isTestingGroq: Boolean,
    groqConnectionStatus: String,
    onSelectDeviceUiMode: (DeviceUiMode) -> Unit,
    onToggleCineOnlyMode: (Boolean) -> Unit,
    onSelectBufferProfile: (BufferProfile) -> Unit,
    onSelectPreferredAudioLang: (PreferredAudioLang) -> Unit,
    onSelectPreferredSubtitleLang: (PreferredSubtitleLang) -> Unit,
    onSelectTorrentMaxPeers: (Int) -> Unit,
    onClearTorrentCacheNow: () -> Unit,
    onRefreshTorrentCacheSize: () -> Unit,
    onValidateAddonUrlPing: (String) -> Unit = {},
    onToggleDirectHttpOnlyAddons: (Boolean) -> Unit = {},
    onInstallVodAddon: (String) -> Unit,
    onToggleVodAddon: (Long, Boolean) -> Unit,
    onMoveVodAddonOrder: (Long, Boolean) -> Unit,
    onConfigureVodAddon: (VodAddonEntity) -> Unit,
    onOpenAddonHub: (VodAddonEntity) -> Unit,
    onDeleteVodAddon: (Long) -> Unit,
    onTestVodAddon: (VodAddonEntity) -> Unit,
    onExplainDiagnosticError: (String, String) -> Unit,
    onToggleHideBaseCatalog: (Boolean) -> Unit,
    onSaveTmdbApiKey: (String) -> Unit,
    onToggleRandomWallpaper: (Boolean) -> Unit,
    onSelectRandomWallpaperInterval: (RandomWallpaperInterval) -> Unit,
    onRotateRandomWallpaperNow: () -> Unit,
    onToggleDynamicAccent: (Boolean) -> Unit,
    onUpdateGlassOpacity: (Float) -> Unit,
    onUpdateBackgroundDim: (Float) -> Unit,
    onUpdateBackgroundBlur: (Float) -> Unit,
    onSelectPresetWallpaper: (PresetWallpaper) -> Unit,
    onSelectBundledWallpaper: (BundledWallpaper) -> Unit,
    onImportGalleryWallpaper: (Uri) -> Unit,
    onRemoveCustomWallpaper: () -> Unit,
    onOpenQrMagic: () -> Unit,
    onToggleRealBlur12: (Boolean) -> Unit,
    onRequirePinBeforeAction: (() -> Unit) -> Unit,
    onSaveParentalPin: (String) -> Unit,
    onExportBackup: (Uri, Boolean) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onToggleGroqEnabled: (Boolean) -> Unit,
    onSaveGroqSettings: (String, String) -> Unit,
    onTestGroqConnection: (String, String) -> Unit,
    onUpdateGroqFeatureFlags: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onToggleAutoPlayBestUrlAi: (Boolean) -> Unit = {},
    lastCrashReport: String = "",
    onRefreshLastCrash: () -> Unit = {},
    onClearLastCrash: () -> Unit = {},
    onOpenWallpaperProStudio: () -> Unit = {},
    externalPremiumM3uUrls: List<String> = emptyList(),
    onAddExternalPremiumM3uUrl: (String) -> Unit = {},
    onRemoveExternalPremiumM3uUrl: (String) -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val isTv = LocalIsTvDevice.current
    val dynAccent = LocalDynamicAccentColor.current
    val config = LocalConfiguration.current
    val gridColumns = if (isTv || config.screenWidthDp >= 700) 5 else 3
    val listState = rememberLazyListState()
    val addonQrFocusRequester = remember { FocusRequester() }

    LaunchedEffect(activeHubTab) {
        if (activeHubTab == SettingsHubSubTab.SYSTEM_AI_PLAYER) {
            onRefreshLastCrash()
        }
    }

    var includeGroqKeyInBackup by remember { mutableStateOf(false) }
    var cacheMeasureTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        onRefreshTorrentCacheSize()
    }

    val triggerSmartCacheClean: () -> Unit = {
        onFreeRamAndCacheNow()
        cacheMeasureTick += 1
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onUploadCustomGalleryWallpaper(uri)
    }

    val legacyGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) onUploadCustomGalleryWallpaper(uri)
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) onExportBackup(uri, includeGroqKeyInBackup)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) onImportBackup(uri)
    }

    // M3U Inline Tab state + Rename Dialog state
    var m3uUaPreset by remember { mutableStateOf(UserAgentPreset.DEFAULT) }
    var m3uCustomUa by remember { mutableStateOf("") }
    var m3uAutoHours by remember { mutableIntStateOf(12) }
    var m3uNameDraft by remember { mutableStateOf("") }
    var m3uUrlDraft by remember { mutableStateOf("") }
    var m3uEpgDraft by remember { mutableStateOf("") }
    var premiumUrlDraft by remember { mutableStateOf("") }
    var expandPremiumUrlsPanel by remember { mutableStateOf(false) }
    var renamingM3uSource by remember { mutableStateOf<PlaylistSourceEntity?>(null) }
    var renameM3uText by remember { mutableStateOf("") }

    val localM3uPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onAddM3uFile(m3uNameDraft.ifBlank { "Archivo M3U Local" }, uri, m3uUaPreset, m3uCustomUa)
        }
    }

    var addonUrlInput by remember { mutableStateOf("") }
    var tmdbKeyInput by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
    var newPinInput by remember { mutableStateOf("") }
    var groqKeyInput by remember(settings.groqApiKey) { mutableStateOf(settings.groqApiKey) }
    var groqModelInput by remember(settings.groqModel) { mutableStateOf(settings.groqModel) }

    LaunchedEffect(addonUrlInput) {
        val trimmed = addonUrlInput.trim()
        if (trimmed.length >= 12 &&
            (trimmed.startsWith("http", ignoreCase = true) || trimmed.startsWith("stremio://", ignoreCase = true))
        ) {
            delay(420L)
            onValidateAddonUrlPing(trimmed)
        } else if (trimmed.isEmpty()) {
            onValidateAddonUrlPing("")
        }
    }

    LaunchedEffect(focusVodAddonsTrigger) {
        if (focusVodAddonsTrigger > 0) {
            onSelectHubTab(SettingsHubSubTab.STREMIO_ADDONS)
            delay(120L)
            if (isTv) {
                runCatching { addonQrFocusRequester.requestFocus() }
            }
        }
    }

    val customWallpaperFile = remember(settings.customWallpaperPath, settings.wallpaperTimestamp) {
        settings.customWallpaperPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }

    val customGalleryItems = remember(atmosphereCatalog) {
        atmosphereCatalog.filter { it.isCustomPhoto }
    }

    val bundledRows = remember(gridColumns) {
        BundledWallpaper.entries.chunked(gridColumns)
    }

    renamingM3uSource?.let { target ->
        Dialog(onDismissRequest = { renamingM3uSource = null }) {
            GlassPanel(extraOpacityBoost = 0.68f, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Renombrar Lista M3U",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        maxLines = 1
                    )
                    SettingsStableTextField(
                        value = renameM3uText,
                        onValueChange = { renameM3uText = it },
                        label = "Nuevo nombre de la lista"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsStableButton(
                            text = "Guardar nombre",
                            accent = true,
                            enabled = renameM3uText.trim().isNotBlank(),
                            onClick = {
                                onRenameM3uSource(target.id, renameM3uText.trim())
                                renamingM3uSource = null
                            }
                        )
                        SettingsStableButton(
                            text = "Cancelar",
                            onClick = { renamingM3uSource = null }
                        )
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Fixed Top Header (overscan-safe 24.dp horizontal padding, fixed layout height, isolated dynamic leaves)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Fuentes & Ajustes PRO",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        SettingsHeaderClockLeaf()
                    }
                    SettingsHeaderTelemetryLeaf(
                        torrentCacheBytes = torrentCacheBytes,
                        cacheMeasureTick = cacheMeasureTick,
                        doctorCheckedAtMs = doctorReport?.checkedAtMs
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsStableButton(
                        text = if (isRunningDoctorAi) "Analizando..." else "Diagnóstico IA",
                        icon = ZuekoIcons.SaturnOrb,
                        accent = activeHubTab == SettingsHubSubTab.SYSTEM_AI_PLAYER,
                        enableBringIntoView = false,
                        onClick = {
                            onSelectHubTab(SettingsHubSubTab.SYSTEM_AI_PLAYER)
                            onRunDoctorAiNow()
                        }
                    )
                    SettingsStableButton(
                        text = "🧹 Liberar Caché",
                        enableBringIntoView = false,
                        onClick = triggerSmartCacheClean
                    )
                    SettingsStableButton(
                        text = "Puente QR",
                        icon = ZuekoIcons.QrCode,
                        accent = true,
                        enableBringIntoView = false,
                        onClick = onOpenQrMagic
                    )
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(SettingsHubSubTab.entries, key = { "hub_tab_${it.name}" }) { tab ->
                    SettingsStableChip(
                        label = tab.label,
                        selected = activeHubTab == tab,
                        onClick = { onSelectHubTab(tab) }
                    )
                }
            }
        }

        // Single Unified LazyColumn with stable keys and 24.dp overscan-safe contentPadding
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(SettingsFocusSpec.CONTENT_PADDING_DP.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // =========================================================================
            // TAB 1: COMPLEMENTOS STREMIO (TORRENTS + DIRECT HTTP + DEBRID)
            // =========================================================================
            if (activeHubTab == SettingsHubSubTab.STREMIO_ADDONS) {
                item(key = "tab1_stremio_installer_card") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Complementos Stremio Híbridos (Torrents ⚡ + HTTP Directo + Debrid)",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = dynAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                SettingsStableButton(
                                    text = "Pegar desde portapapeles",
                                    icon = ZuekoIcons.ClipboardPaste,
                                    onClick = {
                                        val composeClip = clipboardManager.getText()?.text
                                        val fallbackClip = if (composeClip.isNullOrBlank()) {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                        } else {
                                            composeClip
                                        }
                                        val clipText = fallbackClip?.trim().orEmpty()
                                        if (clipText.isNotBlank()) {
                                            addonUrlInput = clipText
                                            onValidateAddonUrlPing(clipText)
                                        } else {
                                            onShowToast("El portapapeles está vacío")
                                        }
                                    }
                                )
                            }
                            Text(
                                text = "Compatible con addons de Torrents secuenciales (Torrentio, Comet, MediaFusion), HTTP Directo, Debrid y catálogos (Cinemeta, OmniCatalogs).",
                                color = ZuekoTextSecondary,
                                fontSize = 12.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            SettingsStableTextField(
                                value = addonUrlInput,
                                onValueChange = { addonUrlInput = it.replace("\r", "").replace("\n", "") },
                                label = "URL del Complemento (https://.../manifest.json o stremio://...)"
                            )

                            AddonQuickPingNetworkLeaf(addonQuickPing = addonQuickPing)

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsStableButton(
                                    text = if (isInstallingAddon) "Instalando complemento..." else "Activar e Instalar Addon",
                                    icon = Icons.Default.Add,
                                    accent = true,
                                    enabled = addonUrlInput.isNotBlank() && !isInstallingAddon,
                                    onClick = {
                                        val raw = addonUrlInput.trim()
                                        if (raw.isNotBlank()) {
                                            onInstallVodAddon(raw)
                                            addonUrlInput = ""
                                        }
                                    }
                                )
                                SettingsStableButton(
                                    text = "Enviar Addon con QR Celular",
                                    icon = ZuekoIcons.QrCode,
                                    onClick = onOpenQrMagic,
                                    modifier = Modifier.focusRequester(addonQrFocusRequester)
                                )
                            }

                            SettingsSwitchCard(
                                title = "Ocultar torrents P2P (solo enlaces HTTP / Debrid)",
                                subtitle = if (!settings.directHttpOnlyAddons) {
                                    "Modo Híbrido Total activo: Torrents P2P secuenciales + HTTP Directo + Debrid habilitados"
                                } else {
                                    "Filtrando torrents infoHash puros; mostrando solo HTTP/HTTPS y Debrid"
                                },
                                checked = settings.directHttpOnlyAddons,
                                onToggle = { onToggleDirectHttpOnlyAddons(!settings.directHttpOnlyAddons) }
                            )

                            SettingsSwitchCard(
                                title = "Ocultar catálogo base (Cinemeta / TMDB)",
                                subtitle = "Muestra en Películas y Series únicamente las filas de tus Complementos instalados",
                                checked = settings.hideBaseCatalog,
                                onToggle = { onToggleHideBaseCatalog(!settings.hideBaseCatalog) }
                            )
                        }
                    }
                }

                if (vodAddons.isEmpty()) {
                    item(key = "tab1_stremio_empty") {
                        GlassPanel(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            extraOpacityBoost = 0.08f
                        ) {
                            Text(
                                text = "Aún no tienes complementos instalados. Pega un enlace manifest.json arriba o envíalo desde tu celular por QR.",
                                color = ZuekoTextMuted,
                                fontSize = 12.5.sp,
                                maxLines = 2,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    item(key = "tab1_stremio_list_header") {
                        Text(
                            text = "Add-ons instalados (${vodAddons.size} — usa ↑/↓ para ordenar tus filas en Inicio):",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                    }
                    itemsIndexed(
                        items = vodAddons,
                        key = { _, addon -> "tab1_vod_addon_${addon.id}" }
                    ) { idx, addon ->
                        VodAddonItemRow(
                            addon = addon,
                            canMoveUp = idx > 0,
                            canMoveDown = idx < vodAddons.lastIndex,
                            diagnostic = addonDiagnostics[addon.id],
                            isTesting = testingAddonId == addon.id,
                            isGroqReady = settings.isGroqReady,
                            onToggle = { onToggleVodAddon(addon.id, !addon.isEnabled) },
                            onMoveUp = { onMoveVodAddonOrder(addon.id, true) },
                            onMoveDown = { onMoveVodAddonOrder(addon.id, false) },
                            onConfigure = { onConfigureVodAddon(addon) },
                            onOpenHub = { onOpenAddonHub(addon) },
                            onTestReload = { onTestVodAddon(addon) },
                            onExplainError = { rawErr ->
                                onExplainDiagnosticError(addon.name, rawErr)
                            },
                            onDelete = { onDeleteVodAddon(addon.id) }
                        )
                    }
                }

                item(key = "tab1_stremio_tmdb_card") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "TMDB API Key opcional (Español Latino es-MX)",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1
                            )
                            Text(
                                text = "Sin clave usa Cinemeta gratis por defecto. Si agregas tu TMDB API Key gratuita (v3), muestra títulos, portadas y tráilers en español latino.",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            SettingsStableTextField(
                                value = tmdbKeyInput,
                                onValueChange = { tmdbKeyInput = it.trim() },
                                label = "TMDB API Key opcional (v3 auth)",
                                isPassword = true
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SettingsStableButton(
                                    text = "Guardar TMDB Key",
                                    accent = tmdbKeyInput.isNotBlank(),
                                    onClick = { onSaveTmdbApiKey(tmdbKeyInput) }
                                )
                                if (settings.tmdbApiKey.isNotBlank()) {
                                    SettingsStableButton(
                                        text = "Usar solo Cinemeta",
                                        onClick = {
                                            tmdbKeyInput = ""
                                            onSaveTmdbApiKey("")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // TAB 2: LISTAS M3U (UNIFIED DIALOG + INLINE FORM + PREMIUM URLS + LISTS)
            // =========================================================================
            if (activeHubTab == SettingsHubSubTab.M3U_LISTS) {
                item(key = "tab2_m3u_header_actions_card") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = "Gestor Visual de Listas M3U",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Agrega listas por URL, portapapeles, control virtual de Google TV o Puente QR.",
                                    fontSize = 12.sp,
                                    color = ZuekoTextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SettingsStableButton(
                                    text = "Agregar lista M3U",
                                    icon = Icons.Default.Add,
                                    accent = true,
                                    onClick = onOpenAddM3uDialog
                                )
                                SettingsStableButton(
                                    text = "Enviar por Puente QR",
                                    icon = ZuekoIcons.QrCode,
                                    onClick = onOpenQrMagic
                                )
                                if (m3uSources.isNotEmpty()) {
                                    SettingsStableButton(
                                        text = if (isCleaningM3uWithAi) "Organizando IA..." else "✨ Limpiar M3U con IA",
                                        icon = ZuekoIcons.Sparkles,
                                        enabled = !isCleaningM3uWithAi && !isSyncingM3u,
                                        onClick = onAutoCleanM3uWithAi
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "tab2_m3u_premium_remote_card") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp)
                                ) {
                                    Text(
                                        text = "⭐ TV Premium / Personalizada — URLs M3U Remotas (${externalPremiumM3uUrls.size})",
                                        color = ZuekoAmber,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Se auto-sincronizan cada 12h junto con playlists/premium-custom.m3u en la Fila 3 de Esferas Neón.",
                                        color = ZuekoTextSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SettingsStableChip(
                                        label = if (expandPremiumUrlsPanel) "▴ Ocultar" else "+ Vincular URL Premium",
                                        selected = expandPremiumUrlsPanel,
                                        onClick = { expandPremiumUrlsPanel = !expandPremiumUrlsPanel }
                                    )
                                    SettingsStableChip(
                                        label = "📱 QR",
                                        selected = false,
                                        onClick = onOpenQrMagic
                                    )
                                }
                            }

                            if (expandPremiumUrlsPanel || externalPremiumM3uUrls.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        SettingsStableTextField(
                                            value = premiumUrlDraft,
                                            onValueChange = { premiumUrlDraft = it.replace("\r", "").replace("\n", "") },
                                            label = "https://servidor.com/lista-premium.m3u"
                                        )
                                    }
                                    SettingsStableButton(
                                        text = "Vincular",
                                        icon = Icons.Default.Add,
                                        accent = true,
                                        onClick = {
                                            val clean = M3uClipboardHelper.sanitizePastedUrl(premiumUrlDraft)
                                            if (clean.isNotBlank()) {
                                                onAddExternalPremiumM3uUrl(clean)
                                                premiumUrlDraft = ""
                                            }
                                        }
                                    )
                                }

                                if (externalPremiumM3uUrls.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        externalPremiumM3uUrls.forEach { extUrl ->
                                            SettingsStableChip(
                                                label = "✕ ${extUrl.take(44)}",
                                                selected = true,
                                                onClick = { onRemoveExternalPremiumM3uUrl(extUrl) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "tab2_m3u_inline_add_card") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Agregar Nueva Lista M3U / M3U8",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SettingsStableButton(
                                        text = "Pegar desde portapapeles",
                                        icon = ZuekoIcons.ClipboardPaste,
                                        onClick = {
                                            val composeClip = clipboardManager.getText()?.text
                                            val fallbackClip = if (composeClip.isNullOrBlank()) {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                            } else {
                                                composeClip
                                            }
                                            val clipText = M3uClipboardHelper.sanitizePastedUrl(fallbackClip)
                                            if (clipText.isNotBlank()) {
                                                m3uUrlDraft = clipText
                                                onShowToast("URL pegada desde el portapapeles")
                                            } else {
                                                onShowToast("El portapapeles está vacío")
                                            }
                                        }
                                    )
                                    SettingsStableButton(
                                        text = "Enviar por Puente QR",
                                        icon = ZuekoIcons.QrCode,
                                        onClick = onOpenQrMagic
                                    )
                                }
                            }

                            SettingsStableTextField(
                                value = m3uUrlDraft,
                                onValueChange = { m3uUrlDraft = it.replace("\r", "").replace("\n", "") },
                                label = "URL de la lista (.m3u / .m3u8)"
                            )
                            SettingsStableTextField(
                                value = m3uNameDraft,
                                onValueChange = { m3uNameDraft = it },
                                label = "Nombre personalizado (Ej: Deportes Premium / IPTV Casa)"
                            )
                            SettingsStableTextField(
                                value = m3uEpgDraft,
                                onValueChange = { m3uEpgDraft = it.replace("\r", "").replace("\n", "") },
                                label = "URL Guía EPG XMLTV (opcional)"
                            )

                            Text(
                                text = "User-Agent (compatibilidad con proveedores M3U):",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                UserAgentPreset.entries.forEach { preset ->
                                    SettingsStableChip(
                                        label = preset.label,
                                        selected = m3uUaPreset == preset,
                                        onClick = { m3uUaPreset = preset }
                                    )
                                }
                            }
                            if (m3uUaPreset == UserAgentPreset.CUSTOM) {
                                SettingsStableTextField(
                                    value = m3uCustomUa,
                                    onValueChange = { m3uCustomUa = it },
                                    label = "User-Agent personalizado (Ej: VLC/3.0.18 LibVLC/3.0.18)"
                                )
                            }

                            Text(
                                text = "Actualización automática en segundo plano (Lista + EPG):",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    0 to "Manual",
                                    1 to "Al abrir la app",
                                    12 to "Cada 12h",
                                    24 to "Cada 24h"
                                ).forEach { (hrs, lbl) ->
                                    SettingsStableChip(
                                        label = lbl,
                                        selected = m3uAutoHours == hrs,
                                        onClick = { m3uAutoHours = hrs }
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsStableButton(
                                    text = if (isSyncingM3u) "Cargando..." else "Agregar URL M3U",
                                    icon = Icons.Default.Add,
                                    accent = true,
                                    enabled = m3uUrlDraft.trim().isNotBlank() && !isSyncingM3u,
                                    onClick = {
                                        val cleanUrl = M3uClipboardHelper.sanitizePastedUrl(m3uUrlDraft)
                                        if (cleanUrl.isNotBlank()) {
                                            onAddM3uUrl(
                                                m3uNameDraft.ifBlank { "Lista M3U" },
                                                cleanUrl,
                                                m3uEpgDraft.trim(),
                                                m3uUaPreset,
                                                m3uCustomUa,
                                                m3uAutoHours
                                            )
                                            m3uNameDraft = ""
                                            m3uUrlDraft = ""
                                        }
                                    }
                                )
                                SettingsStableButton(
                                    text = "Importar archivo .m3u / .m3u8",
                                    onClick = {
                                        runCatching { localM3uPicker.launch(arrayOf("*/*")) }
                                            .onFailure {
                                                onShowToast("Sin explorador local en este TV; usa 'Enviar por Puente QR'")
                                            }
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "tab2_m3u_sources_header") {
                    val activeListsCount = m3uSources.count { it.isEnabled }
                    Text(
                        text = "Tus listas M3U cargadas (${m3uSources.size} total • $activeListsCount activas)",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                if (m3uSources.isEmpty()) {
                    item(key = "tab2_m3u_sources_empty") {
                        GlassPanel(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No has agregado ninguna lista M3U / M3U8 todavía.",
                                color = ZuekoTextSecondary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    val activeListsCount = m3uSources.count { it.isEnabled }
                    items(
                        items = m3uSources,
                        key = { src -> "tab2_m3u_src_${src.id}" }
                    ) { src ->
                        SettingsM3uSourceCard(
                            source = src,
                            counts = playlistCountsMap[src.id],
                            isExclusiveOnly = src.isEnabled && activeListsCount == 1 && m3uSources.size > 1,
                            isSyncing = isSyncingM3u,
                            onSync = { onSyncM3uSource(src) },
                            onRename = {
                                renameM3uText = src.name
                                renamingM3uSource = src
                            },
                            onSetEnabled = { next -> onSetM3uSourceEnabled(src, next) },
                            onEnableOnly = { onEnableOnlyM3uSource(src) },
                            onToggleLock = { onToggleLockM3uSource(src) },
                            onDelete = { onDeleteM3uSource(src.id) }
                        )
                    }
                }
            }

            // =========================================================================
            // TAB 3: PUENTE QR MÓVIL ↔ ANDROID TV
            // =========================================================================
            if (activeHubTab == SettingsHubSubTab.QR_BRIDGE) {
                item(key = "tab3_qr_bridge_card") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    ZuekoIcons.QrCode,
                                    contentDescription = null,
                                    tint = ZuekoSky,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column {
                                    Text(
                                        text = "Puente QR Celular ↔ Android TV (Servidor Wi-Fi Local)",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Sin cables, sin cuentas externas y sin escribir URLs largas con el control remoto.",
                                        color = ZuekoTextSecondary,
                                        fontSize = 13.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = "Al abrir el Puente QR, ZUEKO TV levanta un servidor web seguro en tu red local Wi-Fi. Escanea el código QR con la cámara de tu teléfono para:",
                                color = Color.White,
                                fontSize = 13.sp,
                                maxLines = 2
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "🖼️ Subir fotos de fondo personalizadas directo a la rotación dinámica del TV",
                                    "📺 Enviar listas M3U / M3U8 por URL o subir archivos .m3u desde tu teléfono",
                                    "🧩 Instalar o configurar complementos Stremio (manifest.json)",
                                    "🔍 Enviar búsquedas de texto al instante a la pantalla del TV",
                                    "🤖 Pegar tu Groq API Key y respaldar/restaurar toda tu configuración (.json)"
                                ).forEach { bullet ->
                                    Text(
                                        text = bullet,
                                        color = ZuekoSky,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsStableButton(
                                    text = "Abrir Puente QR Celular ↔ TV ahora",
                                    icon = ZuekoIcons.QrCode,
                                    accent = true,
                                    onClick = onOpenQrMagic
                                )
                                SettingsStableButton(
                                    text = "Exportar zueko-backup.json",
                                    onClick = {
                                        runCatching { exportBackupLauncher.launch(BackupManager.DEFAULT_BACKUP_FILENAME) }
                                            .onFailure { onOpenQrMagic() }
                                    }
                                )
                                SettingsStableButton(
                                    text = "Importar zueko-backup.json",
                                    onClick = {
                                        runCatching { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }
                                            .onFailure { onOpenQrMagic() }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // TAB 4: MOTOR DE FONDOS DINÁMICOS (DISCRETE STABLE ITEMS — ZERO JITTER)
            // =========================================================================
            if (activeHubTab == SettingsHubSubTab.DYNAMIC_BACKGROUNDS) {
                item(key = "tab4_bg_controls_card") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Motor de Fondos Dinámicos (${BundledWallpaper.entries.size} integrados + ${customGalleryItems.size} subidos)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = dynAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Rotación barajada sin repeticiones con precarga Coil, Crossfade suave y pausa automática al reproducir video.",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            SettingsStableButton(
                                text = "🎨 Abrir Estudio Pro de Ajuste de Fondos (GPU • Por Estilo o Fijo)",
                                icon = ZuekoIcons.SaturnOrb,
                                accent = true,
                                onClick = onOpenWallpaperProStudio
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsStableButton(
                                    text = "+ Subir foto desde galería",
                                    icon = ZuekoIcons.PhotoGallery,
                                    accent = true,
                                    onClick = {
                                        runCatching {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }.onFailure {
                                            runCatching { legacyGalleryLauncher.launch("image/*") }
                                                .onFailure {
                                                    onShowToast("Este TV no incluye Galería local; usa 'Subir fotos de fondo al TV (QR)'")
                                                }
                                        }
                                    }
                                )
                                SettingsStableButton(
                                    text = "Subir fotos de fondo al TV (QR)",
                                    icon = ZuekoIcons.QrCode,
                                    onClick = onOpenQrMagic
                                )
                                SettingsStableButton(
                                    text = "Siguiente fondo ahora",
                                    icon = Icons.Default.Refresh,
                                    onClick = onRotateRandomWallpaperNow
                                )
                                if (settings.randomWallpaperEnabled) {
                                    SettingsStableButton(
                                        text = "Fijar fondo actual",
                                        icon = Icons.Default.Lock,
                                        onClick = onLockCurrentBackground
                                    )
                                }
                            }

                            Text(
                                text = "Modo de rotación automática:",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    RandomWallpaperInterval.EVERY_1_MIN to "Aleatorio 1 min (Predeterminado)",
                                    RandomWallpaperInterval.EVERY_3_MIN to "Cada 3 min",
                                    RandomWallpaperInterval.EVERY_5_MIN to "Cada 5 min",
                                    RandomWallpaperInterval.EVERY_15_MIN to "Cada 15 min",
                                    RandomWallpaperInterval.EVERY_30_MIN to "Cada 30 min",
                                    RandomWallpaperInterval.ON_APP_OPEN to "Al abrir la app"
                                ).forEach { (interval, label) ->
                                    SettingsStableChip(
                                        label = label,
                                        selected = settings.randomWallpaperEnabled && settings.randomWallpaperInterval == interval,
                                        onClick = {
                                            if (!settings.randomWallpaperEnabled) onToggleRandomWallpaper(true)
                                            onSelectRandomWallpaperInterval(interval)
                                        }
                                    )
                                }
                                SettingsStableChip(
                                    label = "Fondo fijo",
                                    selected = !settings.randomWallpaperEnabled,
                                    onClick = {
                                        if (settings.randomWallpaperEnabled) onLockCurrentBackground()
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "tab4_bg_sliders_card") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsStableSlider(
                                label = "Velo oscuro sobre el fondo (0% = brillo y color 100% original)",
                                valueText = "${(settings.backgroundDim * 100).roundToInt()}%",
                                value = settings.backgroundDim,
                                valueRange = 0.0f..0.85f,
                                onValueChange = onUpdateBackgroundDim,
                                stepsCount = 17,
                                formatValue = { "${(it * 100).roundToInt()}%" }
                            )

                            SettingsStableSlider(
                                label = "Opacidad de paneles Liquid Glass",
                                valueText = "${(settings.glassOpacity * 100).roundToInt()}%",
                                value = settings.glassOpacity,
                                valueRange = 0.06f..0.55f,
                                onValueChange = onUpdateGlassOpacity,
                                stepsCount = 25,
                                formatValue = { "${(it * 100).roundToInt()}%" }
                            )

                            SettingsStableSlider(
                                label = "Desenfoque del Fondo (0% = ultra nítido)",
                                valueText = "${(settings.backgroundBlur * 100).roundToInt()}%",
                                value = settings.backgroundBlur,
                                valueRange = 0.0f..1.0f,
                                onValueChange = onUpdateBackgroundBlur,
                                stepsCount = 25,
                                formatValue = { "${(it * 100).roundToInt()}%" }
                            )

                            SettingsSwitchCard(
                                title = "Color ambiental dinámico (Liquid Glass Palette)",
                                subtitle = "Extrae el acento dominante del fondo activo y del póster para iluminar bordes y foco D-Pad",
                                checked = settings.dynamicAccentEnabled,
                                onToggle = { onToggleDynamicAccent(!settings.dynamicAccentEnabled) }
                            )

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                SettingsSwitchCard(
                                    title = "Desenfoque RenderEffect solo en modales activos (Android 12+)",
                                    subtitle = "Reservado exclusivamente a modales para mantener 60 FPS constantes",
                                    checked = settings.enableRealBlurAndroid12,
                                    onToggle = { onToggleRealBlur12(!settings.enableRealBlurAndroid12) }
                                )
                            }
                        }
                    }
                }

                if (customGalleryItems.isNotEmpty()) {
                    item(key = "tab4_bg_custom_gallery_card") {
                        GlassPanel(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Tus fotos personalizadas (${customGalleryItems.size} — persisten tras actualizar la app):",
                                    color = ZuekoEmerald,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    maxLines = 1
                                )
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(162.dp)
                                        .focusGroup(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(customGalleryItems, key = { "custom_bg_${it.key}" }) { item ->
                                        val isFixedActive = settings.presetWallpaper == PresetWallpaper.CUSTOM_IMAGE &&
                                            settings.customWallpaperPath == item.customFilePath
                                        CustomGalleryThumbnailCard(
                                            item = item,
                                            isFixedActive = isFixedActive,
                                            onSelect = { onSelectSpecificAtmosphereItem(item) },
                                            onToggleRotation = { onToggleWallpaperInRotation(item.key) },
                                            onDelete = { onDeleteCustomGalleryPhoto(item.customFilePath) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (customWallpaperFile != null) {
                    item(key = "tab4_bg_single_custom_card") {
                        GlassPanel(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            extraOpacityBoost = 0.12f
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = customWallpaperFile,
                                    contentDescription = "Fondo personalizado",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "Imagen personalizada activa",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                SettingsStableButton(
                                    text = "Quitar",
                                    icon = Icons.Default.Delete,
                                    onClick = onRemoveCustomWallpaper
                                )
                            }
                        }
                    }
                }

                item(key = "tab4_bg_presets_and_gallery_header") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Fondos cósmicos animados:",
                                color = ZuekoTextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    PresetWallpaper.COSMIC_NEBULA,
                                    PresetWallpaper.QUANTUM_ABYSS,
                                    PresetWallpaper.AURORA_VIOLET,
                                    PresetWallpaper.PURE_OLED
                                ).forEach { preset ->
                                    SettingsStableChip(
                                        label = preset.label,
                                        selected = !settings.randomWallpaperEnabled && settings.presetWallpaper == preset,
                                        onClick = { onSelectPresetWallpaper(preset) }
                                    )
                                }
                            }
                            Text(
                                text = "Galería de Fondos Incluidos (${BundledWallpaper.entries.size} fondos WebP — toca para fijar o cambia En rotación):",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = bundledRows,
                    key = { rowIdx, _ -> "tab4_bundled_row_$rowIdx" }
                ) { _, rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            val key = "bundled:${item.name}"
                            val inRotation = key !in settings.excludedWallpaperKeys
                            val isSelected = settings.presetWallpaper == PresetWallpaper.BUNDLED_IMAGE &&
                                settings.bundledWallpaper == item

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(142.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BundledWallpaperThumbnail(
                                    wallpaper = item,
                                    selected = isSelected,
                                    inRotation = inRotation,
                                    onClick = { onSelectBundledWallpaper(item) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(108.dp)
                                )
                                SettingsStableCard(
                                    onClick = { onToggleWallpaperInRotation(key) },
                                    selected = inRotation,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(28.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 6.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (inRotation) Icons.Default.Check else Icons.Default.Refresh,
                                            contentDescription = null,
                                            tint = if (inRotation) ZuekoEmerald else ZuekoTextMuted,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (inRotation) "En rotación" else "Excluido",
                                            color = if (inRotation) ZuekoEmerald else ZuekoTextMuted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        repeat(gridColumns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // =========================================================================
            // TAB 5: SISTEMA, DOCTOR ZUEKO AI, AUTO-UPDATE, PLAYER/TORRENT & GROQ AI
            // =========================================================================
            if (activeHubTab == SettingsHubSubTab.SYSTEM_AI_PLAYER) {
                item(key = "tab5_doctor_zueko_ai") {
                    GlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        borderAlpha = 0.60f,
                        extraOpacityBoost = 0.16f
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = ZuekoIcons.SaturnOrb,
                                        contentDescription = null,
                                        tint = ZuekoEmerald,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "🩺 Diagnóstico Inteligente IA (Doctor Zueko AI)",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.5.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                doctorReport?.let { rep ->
                                    val (badgeColor, badgeLabel) = when (rep.level) {
                                        DoctorHealthLevel.GREEN -> ZuekoEmerald to "● VERDE • ${rep.level.label}"
                                        DoctorHealthLevel.YELLOW -> ZuekoAmber to "● AMARILLO • ${rep.level.label}"
                                        DoctorHealthLevel.RED -> ZuekoRose to "● ROJO • ${rep.level.label}"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(badgeColor.copy(alpha = 0.20f))
                                            .border(1.dp, badgeColor.copy(alpha = 0.75f), RoundedCornerShape(50))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = badgeLabel,
                                            color = badgeColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            DoctorTelemetryAndCacheLeaf(
                                torrentCacheBytes = torrentCacheBytes,
                                cacheMeasureTick = cacheMeasureTick,
                                doctorCheckedAtMs = doctorReport?.checkedAtMs,
                                isRunningDoctorAi = isRunningDoctorAi,
                                onCleanCache = triggerSmartCacheClean,
                                onRunDoctorAi = onRunDoctorAiNow
                            )

                            if (isRunningDoctorAi) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SaturnOrbitLoader(size = 20.dp)
                                    Text(
                                        text = "Probando en paralelo latencia de Addons Stremio, listas M3U, modelo Groq y memoria del TV...",
                                        color = ZuekoTextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 2
                                    )
                                }
                            }

                            doctorReport?.let { rep ->
                                val cardBorder = when (rep.level) {
                                    DoctorHealthLevel.GREEN -> ZuekoEmerald
                                    DoctorHealthLevel.YELLOW -> ZuekoAmber
                                    DoctorHealthLevel.RED -> ZuekoRose
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xCC070B16))
                                        .border(1.dp, cardBorder.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = rep.headlineEs,
                                        color = cardBorder,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        maxLines = 2
                                    )
                                    Text(
                                        text = rep.aiDiagnosisEs,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        maxLines = 6,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    DoctorReportNetworkSummaryLeaf(report = rep)

                                    if (rep.actions.isNotEmpty()) {
                                        Text(
                                            text = "Soluciones automáticas en 1 toque:",
                                            color = ZuekoSky,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rep.actions.forEach { fix ->
                                                SettingsStableButton(
                                                    text = fix.buttonLabel,
                                                    icon = Icons.Default.Check,
                                                    accent = true,
                                                    onClick = { onApplyDoctorFix(fix) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (lastCrashReport.isBlank()) {
                                Text(
                                    text = "✓ Registro de cierres (last_crash.txt): Sin cierres inesperados registrados.",
                                    color = ZuekoEmerald,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xD9070B16))
                                        .border(1.dp, ZuekoRose.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "⚠️ Último cierre capturado (last_crash.txt)",
                                        color = ZuekoRose,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = lastCrashReport.take(2_400),
                                        color = Color(0xFFE2E8F0),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        maxLines = 14,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SettingsStableButton(
                                            text = "Copiar stacktrace",
                                            onClick = {
                                                runCatching {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cm?.setPrimaryClip(
                                                        android.content.ClipData.newPlainText("ZUEKO TV Crash", lastCrashReport)
                                                    )
                                                    onShowToast("Stacktrace de last_crash.txt copiado")
                                                }
                                            }
                                        )
                                        if (settings.isGroqReady) {
                                            SettingsStableButton(
                                                text = "Explicar con IA",
                                                icon = ZuekoIcons.Sparkles,
                                                accent = true,
                                                onClick = {
                                                    onExplainDiagnosticError(
                                                        "Diagnóstico de last_crash.txt",
                                                        lastCrashReport.take(1_800)
                                                    )
                                                }
                                            )
                                        }
                                        SettingsStableButton(
                                            text = "Actualizar",
                                            onClick = onRefreshLastCrash
                                        )
                                        SettingsStableButton(
                                            text = "Limpiar reporte",
                                            icon = Icons.Default.Delete,
                                            onClick = onClearLastCrash
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "tab5_inplace_updater") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Actualización In-Place Permanente (Sin Desinstalar Nunca Más)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = ZuekoEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Versión instalada: v${BuildConfig.VERSION_NAME} (versionCode ${BuildConfig.VERSION_CODE}) • Firma permanente zueko-fixed.jks • applicationId: ${BuildConfig.APPLICATION_ID}",
                                color = ZuekoSky,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Descarga ZUEKO-TV.apk directo desde el release 'latest' en GitHub e instala encima conservando todas tus listas M3U, addons, fotos personalizadas e historial.",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            SettingsSwitchCard(
                                title = "Comprobar actualizaciones automáticamente al iniciar",
                                subtitle = "Consulta condechamu-lgtm/zueko-tv (release latest)",
                                checked = settings.autoCheckUpdates,
                                onToggle = { onToggleAutoCheckUpdates(!settings.autoCheckUpdates) }
                            )
                            SettingsStableButton(
                                text = if (isCheckingUpdate) "Consultando GitHub Releases..." else "Buscar e instalar actualización ahora",
                                icon = Icons.Default.Refresh,
                                accent = true,
                                enabled = !isCheckingUpdate,
                                onClick = onCheckUpdatesNow
                            )
                        }
                    }
                }

                item(key = "tab5_interface_mode") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Interfaz Adaptativa y Modo Turbo TV Anti-RAM (60 FPS)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = dynAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsStableButton(
                                    text = "Celular / Tablet",
                                    icon = ZuekoIcons.DeviceMobile,
                                    accent = !isTv,
                                    onClick = { onSelectDeviceUiMode(DeviceUiMode.MOBILE) }
                                )
                                SettingsStableButton(
                                    text = "Televisor (Google TV / Android TV)",
                                    icon = ZuekoIcons.LiveTv,
                                    accent = isTv,
                                    onClick = { onSelectDeviceUiMode(DeviceUiMode.TV) }
                                )
                            }
                            SettingsSwitchCard(
                                title = "Modo Turbo TV Automático (Anti-RAM / 60 FPS)",
                                subtitle = "Limita Coil a 15% RAM y 40 MB disco, ExoPlayer a 24 MB máx. y elimina sombras/blur pesados",
                                checked = settings.turboTvModeEnabled,
                                onToggle = { onToggleTurboTvMode(!settings.turboTvModeEnabled) }
                            )
                            SettingsSwitchCard(
                                title = "Solo Cine y Series (ocultar TV en Vivo)",
                                subtitle = "Oculta la pestaña y accesos de TV en Vivo si solo usas Películas y Series VOD",
                                checked = settings.cineOnlyMode,
                                onToggle = { onToggleCineOnlyMode(!settings.cineOnlyMode) }
                            )
                        }
                    }
                }

                item(key = "tab5_player_torrent") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Reproductor Media3 Ligero (24 MB) y Torrents con Ventana Deslizante (~200 MB)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = dynAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = "Audio preferido (aplicado automáticamente):",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PreferredAudioLang.entries.forEach { lang ->
                                    SettingsStableChip(
                                        label = lang.label,
                                        selected = settings.preferredAudioLang == lang,
                                        onClick = { onSelectPreferredAudioLang(lang) }
                                    )
                                }
                            }

                            Text(
                                text = "Subtítulos preferidos:",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PreferredSubtitleLang.entries.forEach { subLang ->
                                    SettingsStableChip(
                                        label = subLang.label,
                                        selected = settings.preferredSubtitleLang == subLang,
                                        onClick = { onSelectPreferredSubtitleLang(subLang) }
                                    )
                                }
                            }

                            Text(
                                text = "Búfer de reproducción ExoPlayer (techo estricto de RAM):",
                                color = ZuekoTextSecondary,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BufferProfile.entries.forEach { profile ->
                                    SettingsStableChip(
                                        label = profile.label,
                                        selected = settings.bufferProfile == profile,
                                        onClick = { onSelectBufferProfile(profile) }
                                    )
                                }
                            }
                            BufferProfileMetricsLeaf(activeProfile = settings.bufferProfile)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.12f))
                            )

                            Text(
                                text = "Motor Torrent con Ventana Deslizante (Cabecera 2% + moov 1% + Borrado Total)",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Ventana deslizante máxima en disco (descarta piezas ya reproducidas y elimina el 100% al cerrar):",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 2
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    200 to "200 MB (Ventana TV • Recomendado)",
                                    350 to "350 MB (Equilibrado)",
                                    512 to "512 MB (Wi-Fi lento)",
                                    1024 to "1 GB (4K amplio)"
                                ).forEach { (limitMb, label) ->
                                    SettingsStableChip(
                                        label = label,
                                        selected = settings.torrentMaxCacheMb == limitMb,
                                        onClick = { onSelectTorrentMaxCacheMb(limitMb) }
                                    )
                                }
                            }

                            Text(
                                text = "Límite de conexiones P2P simultáneas:",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    35 to "35 peers (TV poca RAM)",
                                    45 to "45 peers (Recomendado)",
                                    60 to "60 peers (Rápido)"
                                ).forEach { (peers, label) ->
                                    SettingsStableChip(
                                        label = label,
                                        selected = settings.torrentMaxPeers == peers,
                                        onClick = { onSelectTorrentMaxPeers(peers) }
                                    )
                                }
                            }
                            TorrentCacheCleanButtonLeaf(
                                torrentCacheBytes = torrentCacheBytes,
                                cacheMeasureTick = cacheMeasureTick,
                                onClean = triggerSmartCacheClean
                            )
                        }
                    }
                }

                item(key = "tab5_groq_ai") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Inteligencia Artificial (Groq + ADN Cinéfilo + Whisper)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = dynAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Opcional: toda la app funciona al 100% sin API Key. Con tu clave gratuita de Groq (gsk_...) potencias el Selector 'Mejor URL para TV', la Ruleta Orbital IA y el dictado por voz.",
                                color = ZuekoTextSecondary,
                                fontSize = 12.5.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )

                            SettingsSwitchCard(
                                title = "Activar IA Groq",
                                subtitle = if (settings.isGroqReady) {
                                    "IA lista y activa con auto-recuperación /openai/v1/models"
                                } else {
                                    "Ingresa tu API Key abajo o envíala desde QR Celular"
                                },
                                checked = settings.groqEnabled,
                                onToggle = { onToggleGroqEnabled(!settings.groqEnabled) }
                            )

                            SettingsStableTextField(
                                value = groqKeyInput,
                                onValueChange = { groqKeyInput = it.trim() },
                                label = "Groq API Key (gsk_...)",
                                isPassword = true
                            )

                            Text(
                                text = "Modelo de chat (Groq):",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GroqAiService.AVAILABLE_CHAT_MODELS.forEach { (modelId, modelLabel) ->
                                    SettingsStableChip(
                                        label = modelLabel,
                                        selected = groqModelInput == modelId,
                                        onClick = { groqModelInput = modelId }
                                    )
                                }
                            }
                            Text(
                                text = "openai/gpt-oss-120b: máxima calidad • openai/gpt-oss-20b: máxima velocidad • Auto-recuperación dinámica vía /openai/v1/models ante HTTP 404.",
                                color = ZuekoTextMuted,
                                fontSize = 11.sp,
                                maxLines = 2
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsStableButton(
                                    text = "Guardar configuración IA",
                                    icon = ZuekoIcons.Sparkles,
                                    accent = true,
                                    onClick = { onSaveGroqSettings(groqKeyInput, groqModelInput) }
                                )
                                SettingsStableButton(
                                    text = if (isTestingGroq) "Probando..." else "Probar conexión",
                                    icon = Icons.Default.Refresh,
                                    enabled = !isTestingGroq && groqKeyInput.isNotBlank(),
                                    onClick = { onTestGroqConnection(groqKeyInput, groqModelInput) }
                                )
                                SettingsStableButton(
                                    text = "Enviar clave por QR Celular",
                                    icon = ZuekoIcons.QrCode,
                                    onClick = onOpenQrMagic
                                )
                            }

                            GroqConnectionStatusLeaf(groqConnectionStatus = groqConnectionStatus)

                            SettingsSwitchCard(
                                title = "Dictado por voz con Groq Whisper (whisper-large-v3-turbo)",
                                subtitle = "Transcribe tus búsquedas habladas en español con alta precisión",
                                checked = settings.groqVoiceWhisperEnabled,
                                onToggle = { onUpdateGroqFeatureFlags(!settings.groqVoiceWhisperEnabled, null, null, null) }
                            )
                            SettingsSwitchCard(
                                title = "Traducción automática de sinopsis en inglés",
                                subtitle = "Traduce al instante al español latino con caché local",
                                checked = settings.groqAutoTranslateSynopsis,
                                onToggle = { onUpdateGroqFeatureFlags(null, !settings.groqAutoTranslateSynopsis, null, null) }
                            )
                            SettingsSwitchCard(
                                title = "Búsqueda inteligente conversacional",
                                subtitle = "Permite buscar por tramas o estados de ánimo en Zueko AI",
                                checked = settings.groqSmartSearchEnabled,
                                onToggle = { onUpdateGroqFeatureFlags(null, null, !settings.groqSmartSearchEnabled, null) }
                            )
                            SettingsSwitchCard(
                                title = "Selector IA '⚡ Elegir Mejor URL para TV'",
                                subtitle = "Analiza latencia HTTP, seeders, códecs e idioma Español Latino",
                                checked = settings.groqStreamAssistantEnabled,
                                onToggle = { onUpdateGroqFeatureFlags(null, null, null, !settings.groqStreamAssistantEnabled) }
                            )
                        }
                    }
                }

                item(key = "tab5_pin_and_backup") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Control Parental (PIN de 4 dígitos) y Respaldo JSON",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = dynAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (settings.hasParentalPin) "Estado: PIN activo 🔒" else "Estado: Sin PIN configurado",
                                color = if (settings.hasParentalPin) ZuekoEmerald else ZuekoTextSecondary,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                            SettingsStableTextField(
                                value = newPinInput,
                                onValueChange = { raw -> newPinInput = raw.filter { it.isDigit() }.take(4) },
                                label = "Nuevo PIN de 4 dígitos",
                                isPassword = true
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SettingsStableButton(
                                    text = "Guardar PIN",
                                    accent = true,
                                    enabled = newPinInput.length == 4,
                                    onClick = {
                                        val pinToSave = newPinInput
                                        onRequirePinBeforeAction {
                                            onSaveParentalPin(pinToSave)
                                            newPinInput = ""
                                        }
                                    }
                                )
                                if (settings.hasParentalPin) {
                                    SettingsStableButton(
                                        text = "Desactivar PIN",
                                        onClick = {
                                            onRequirePinBeforeAction { onSaveParentalPin("") }
                                        }
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.12f))
                            )

                            SettingsSwitchCard(
                                title = "⚡ Auto-Play 1-Clic con IA (Anti-RAM)",
                                subtitle = "Al abrir una película o episodio reproduce automáticamente la #1 Mejor URL elegida por la IA.",
                                checked = settings.autoPlayBestUrlAi,
                                onToggle = { onToggleAutoPlayBestUrlAi(!settings.autoPlayBestUrlAi) }
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.12f))
                            )

                            Text(
                                text = "📦 Respaldo 1-Clic (zueko-backup.json — Ajustes y Puente QR)",
                                color = dynAccent,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Exporta e importa un único archivo zueko-backup.json con tus listas M3U, addons de Stremio, favoritos y preferencias.",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 2
                            )

                            SettingsSwitchCard(
                                title = "Incluir API Key de Groq en zueko-backup.json",
                                subtitle = "Desmarcado por defecto por seguridad.",
                                checked = includeGroqKeyInBackup,
                                onToggle = { includeGroqKeyInBackup = !includeGroqKeyInBackup }
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsStableButton(
                                    text = "Exportar zueko-backup.json",
                                    accent = true,
                                    onClick = {
                                        runCatching { exportBackupLauncher.launch(BackupManager.DEFAULT_BACKUP_FILENAME) }
                                            .onFailure { onOpenQrMagic() }
                                    }
                                )
                                SettingsStableButton(
                                    text = "Importar zueko-backup.json",
                                    onClick = {
                                        runCatching { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }
                                            .onFailure { onOpenQrMagic() }
                                    }
                                )
                                SettingsStableButton(
                                    text = "Clonar por QR Celular ↔ TV",
                                    icon = ZuekoIcons.QrCode,
                                    onClick = onOpenQrMagic
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// ISOLATED DYNAMIC LEAF COMPOSABLES (Clock, RAM/Cache, Network Latency/Status)
// =============================================================================

@Composable
private fun SettingsHeaderClockLeaf() {
    com.zuekotv.app.ui.components.IsolatedCompactClockBadge()
}

@Composable
private fun SettingsHeaderTelemetryLeaf(
    torrentCacheBytes: Long,
    cacheMeasureTick: Int,
    @Suppress("UNUSED_PARAMETER") doctorCheckedAtMs: Long?
) {
    com.zuekotv.app.ui.components.IsolatedSystemTelemetryBar(
        reportedTorrentBytes = torrentCacheBytes,
        refreshTick = cacheMeasureTick
    )
}

@Composable
private fun AddonQuickPingNetworkLeaf(addonQuickPing: AddonQuickPingState) {
    if (!addonQuickPing.isChecking && addonQuickPing.isReachable == null) return
    val borderCol = when (addonQuickPing.isReachable) {
        true -> ZuekoEmerald
        false -> ZuekoRose
        null -> ZuekoSky
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(borderCol.copy(alpha = 0.14f))
            .border(1.dp, borderCol.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (addonQuickPing.isChecking) {
            SaturnOrbitLoader(size = 16.dp)
            Text(
                text = "Validando conexión de red con manifest.json...",
                color = ZuekoSky,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else if (addonQuickPing.isReachable == true) {
            Text(
                text = "✓ Conectado: ${addonQuickPing.addonName} • ${addonQuickPing.latencyMs} ms (${addonQuickPing.message})",
                color = ZuekoEmerald,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Text(
                text = "✕ Sin respuesta válida (${addonQuickPing.latencyMs} ms): ${addonQuickPing.message}",
                color = ZuekoRose,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DoctorTelemetryAndCacheLeaf(
    torrentCacheBytes: Long,
    cacheMeasureTick: Int,
    @Suppress("UNUSED_PARAMETER") doctorCheckedAtMs: Long?,
    isRunningDoctorAi: Boolean,
    onCleanCache: () -> Unit,
    onRunDoctorAi: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xB8080D1B))
            .border(1.dp, ZuekoSky.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "🧹 Limpiador de Caché Inteligente & Telemetría Aislada",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            maxLines = 1
        )
        com.zuekotv.app.ui.components.IsolatedDoctorLiveMetricsSummary(
            reportedTorrentBytes = torrentCacheBytes,
            refreshTick = cacheMeasureTick
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsStableButton(
                text = "🧹 Liberar Caché",
                accent = true,
                onClick = onCleanCache
            )
            SettingsStableButton(
                text = if (isRunningDoctorAi) "Analizando app..." else "Analizar mi app ahora",
                icon = ZuekoIcons.Sparkles,
                enabled = !isRunningDoctorAi,
                onClick = onRunDoctorAi
            )
        }
    }
}

@Composable
private fun DoctorReportNetworkSummaryLeaf(report: DoctorZuekoReport) {
    Text(
        text = "Red: ${if (report.networkLatencyMs > 0) "${report.networkLatencyMs} ms" else "Error"} • " +
            "Addons OK: ${report.addonsHealthy}/${report.addonsChecked} (${report.avgAddonLatencyMs} ms) • " +
            "Listas M3U: ${report.m3uListsActive} (${report.m3uChannelsTotal} canales) • " +
            "Groq: ${report.groqStatusEs} [${report.activeGroqModel}]",
        color = ZuekoTextSecondary,
        fontSize = 11.5.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun BufferProfileMetricsLeaf(activeProfile: BufferProfile) {
    Text(
        text = "Activo: techo RAM ${activeProfile.targetBufferBytes / (1024 * 1024)} MB • min ${activeProfile.minBufferMs / 1000}s • máx ${activeProfile.maxBufferMs / 1000}s • arranque ${activeProfile.bufferForPlaybackMs}ms • rebuffer ${activeProfile.bufferForPlaybackAfterRebufferMs}ms",
        color = ZuekoSky,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun TorrentCacheCleanButtonLeaf(
    torrentCacheBytes: Long,
    cacheMeasureTick: Int,
    onClean: () -> Unit
) {
    val context = LocalContext.current
    var mbText by remember { mutableStateOf("0.0 MB") }

    LaunchedEffect(torrentCacheBytes, cacheMeasureTick) {
        if (cacheMeasureTick > 0) delay(420L)
        val snap = withContext(Dispatchers.IO) {
            SmartCacheCleaner.measureUsage(context, torrentCacheBytes)
        }
        mbText = snap.torrentBufferMbText
    }

    SettingsStableButton(
        text = "Limpiar caché de torrents y subtítulos ahora ($mbText)",
        icon = Icons.Default.Delete,
        onClick = onClean
    )
}

@Composable
private fun GroqConnectionStatusLeaf(groqConnectionStatus: String) {
    if (groqConnectionStatus.isBlank()) return
    Text(
        text = groqConnectionStatus,
        color = if (groqConnectionStatus.startsWith("✓")) ZuekoEmerald else ZuekoAmber,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

// =============================================================================
// 100% FIXED-LAYOUT, GPU-ONLY FOCUS PRIMITIVES FOR SETTINGS SCREEN
// =============================================================================

@Composable
private fun SettingsStableButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Boolean = false,
    enabled: Boolean = true,
    buttonHeight: Dp = 38.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
    enableBringIntoView: Boolean = true
) {
    val isTv = LocalIsTvDevice.current
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(13.dp)
    val baseOpacity = if (isTv) 0.82f else (LocalGlassOpacity.current + 0.42f).coerceIn(0.48f, 0.92f)

    val bgBrush = when {
        !enabled -> Brush.linearGradient(listOf(Color(0x440A0D18), Color(0x440A0D18)))
        isFocused -> Brush.linearGradient(listOf(ZuekoSky.copy(alpha = 0.94f), ZuekoViolet.copy(alpha = 0.94f)))
        accent -> Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.84f), ZuekoSky.copy(alpha = 0.82f)))
        else -> Brush.linearGradient(
            listOf(
                ZuekoCyberGlassElevated.copy(alpha = baseOpacity),
                Color(0xCC0A0D18).copy(alpha = baseOpacity)
            )
        )
    }

    // Strictly identical 2.dp border width across normal, accent, disabled, and focused states (solid bright neon on TV)
    val borderBrush = if (isTv) {
        when {
            !enabled -> SolidColor(Color.White.copy(alpha = 0.14f))
            isFocused -> SolidColor(ZuekoCyan)
            accent -> SolidColor(ZuekoSky.copy(alpha = 0.85f))
            else -> SolidColor(ZuekoViolet.copy(alpha = 0.36f))
        }
    } else {
        when {
            !enabled -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.10f)))
            isFocused -> Brush.linearGradient(listOf(Color.White, ZuekoSky, ZuekoViolet, Color.White))
            accent -> Brush.linearGradient(listOf(ZuekoSky.copy(alpha = 0.85f), ZuekoViolet.copy(alpha = 0.85f)))
            else -> Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.36f), ZuekoSky.copy(alpha = 0.36f)))
        }
    }

    Row(
        modifier = modifier
            .height(buttonHeight)
            .settingsGpuFocus(
                enabled = enabled,
                enableBringIntoView = enableBringIntoView,
                onFocusStateChanged = { isFocused = it }
            )
            .clip(shape)
            .background(bgBrush)
            .border(SettingsFocusSpec.FIXED_BORDER_DP.dp, borderBrush, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) Color.White else ZuekoTextSecondary.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = if (enabled) Color.White else ZuekoTextSecondary.copy(alpha = 0.5f),
            fontWeight = FontWeight.SemiBold, // Strictly constant normal & focused
            fontSize = if (isTv) 12.5.sp else 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsStableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(50)
    val baseOpacity = if (isTv) 0.80f else (LocalGlassOpacity.current + 0.36f).coerceIn(0.42f, 0.90f)

    val bgBrush = when {
        isFocused -> Brush.linearGradient(
            listOf(
                lerp(ZuekoCyberGlassElevated, ZuekoSky, 0.28f).copy(alpha = 0.95f),
                lerp(ZuekoCyberGlass, ZuekoViolet, 0.32f).copy(alpha = 0.95f)
            )
        )
        selected -> Brush.linearGradient(
            listOf(ZuekoViolet.copy(alpha = 0.34f), ZuekoSky.copy(alpha = 0.30f))
        )
        else -> Brush.linearGradient(
            listOf(
                ZuekoCyberGlassElevated.copy(alpha = baseOpacity),
                Color(0xCC0A0D18).copy(alpha = baseOpacity)
            )
        )
    }

    // Strictly identical 2.dp border width across normal, selected, and focused states (solid bright neon on TV)
    val borderBrush = if (isTv) {
        when {
            isFocused -> SolidColor(ZuekoCyan)
            selected -> SolidColor(ZuekoSky)
            else -> SolidColor(ZuekoViolet.copy(alpha = 0.32f))
        }
    } else {
        when {
            isFocused -> Brush.linearGradient(listOf(Color.White, ZuekoSky, ZuekoViolet, Color.White))
            selected -> Brush.linearGradient(listOf(ZuekoSky.copy(alpha = 0.95f), ZuekoViolet.copy(alpha = 0.95f)))
            else -> Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.32f), ZuekoSky.copy(alpha = 0.28f)))
        }
    }

    Row(
        modifier = modifier
            .height(34.dp)
            .settingsGpuFocus(onFocusStateChanged = { isFocused = it })
            .clip(shape)
            .background(bgBrush)
            .border(SettingsFocusSpec.FIXED_BORDER_DP.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            fontSize = if (isTv) 12.sp else 13.sp,
            fontWeight = FontWeight.SemiBold, // Strictly constant normal, selected, and focused
            color = if (selected || isFocused) Color.White else ZuekoTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsStableIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    tint: Color = Color.White,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 34.dp,
    iconSize: Dp = 16.dp
) {
    val isTv = LocalIsTvDevice.current
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    val bgBrush = if (isFocused) {
        Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.55f), ZuekoSky.copy(alpha = 0.55f)))
    } else {
        Brush.linearGradient(listOf(ZuekoCyberGlassElevated.copy(alpha = 0.76f), ZuekoCyberGlass.copy(alpha = 0.76f)))
    }

    val borderBrush = if (isTv) {
        if (isFocused) SolidColor(ZuekoCyan) else SolidColor(ZuekoSky.copy(alpha = 0.36f))
    } else if (isFocused) {
        Brush.linearGradient(listOf(Color.White, ZuekoSky, ZuekoViolet))
    } else {
        Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.36f), ZuekoSky.copy(alpha = 0.36f)))
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(buttonSize)
            .settingsGpuFocus(onFocusStateChanged = { isFocused = it })
            .clip(CircleShape)
            .background(bgBrush)
            .border(SettingsFocusSpec.FIXED_BORDER_DP.dp, borderBrush, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isFocused) Color.White else tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun SettingsStableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    selected: Boolean = false,
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    val isTv = LocalIsTvDevice.current
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val baseOpacity = if (isTv) 0.80f else (LocalGlassOpacity.current + 0.36f).coerceIn(0.42f, 0.90f)

    val bgBrush = when {
        isFocused -> Brush.linearGradient(
            listOf(
                lerp(ZuekoCyberGlassElevated, ZuekoSky, 0.24f).copy(alpha = 0.95f),
                lerp(ZuekoCyberGlass, ZuekoViolet, 0.28f).copy(alpha = 0.94f)
            )
        )
        selected -> Brush.linearGradient(
            listOf(ZuekoViolet.copy(alpha = 0.28f), ZuekoSky.copy(alpha = 0.24f))
        )
        else -> Brush.linearGradient(
            listOf(
                ZuekoCyberGlassElevated.copy(alpha = baseOpacity),
                Color(0xCC0A0D18).copy(alpha = baseOpacity)
            )
        )
    }

    val borderBrush = if (isTv) {
        when {
            isFocused -> SolidColor(ZuekoCyan)
            selected -> SolidColor(ZuekoEmerald)
            else -> SolidColor(ZuekoViolet.copy(alpha = 0.30f))
        }
    } else {
        when {
            isFocused -> Brush.linearGradient(listOf(Color.White, ZuekoSky, ZuekoViolet, Color.White))
            selected -> Brush.linearGradient(listOf(ZuekoEmerald.copy(alpha = 0.90f), ZuekoSky.copy(alpha = 0.90f)))
            else -> Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.30f), ZuekoSky.copy(alpha = 0.26f)))
        }
    }

    Box(
        modifier = modifier
            .settingsGpuFocus(onFocusStateChanged = { isFocused = it })
            .clip(shape)
            .background(bgBrush)
            .border(SettingsFocusSpec.FIXED_BORDER_DP.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        content(isFocused)
    }
}

@Composable
private fun SettingsSwitchCard(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onToggle: () -> Unit
) {
    SettingsStableCard(
        onClick = onToggle,
        selected = checked,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold, // Constant normal & focused
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = ZuekoTextMuted,
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                modifier = Modifier.focusProperties { canFocus = false }
            )
        }
    }
}

@Composable
private fun SettingsStableSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    stepsCount: Int = 25,
    formatValue: ((Float) -> String)? = null
) {
    val isTv = LocalIsTvDevice.current
    var isFocused by remember { mutableStateOf(false) }
    var localValue by remember { mutableFloatStateOf(value.coerceIn(valueRange.start, valueRange.endInclusive)) }
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val dynAccent = LocalDynamicAccentColor.current

    LaunchedEffect(value) {
        val clamped = value.coerceIn(valueRange.start, valueRange.endInclusive)
        if (abs(localValue - clamped) > 0.0005f) {
            localValue = clamped
        }
    }

    val shape = RoundedCornerShape(14.dp)
    val stepDelta = (valueRange.endInclusive - valueRange.start) / stepsCount.coerceAtLeast(5).toFloat()
    val displayText = formatValue?.invoke(localValue) ?: valueText

    val borderBrush = if (isTv) {
        if (isFocused) SolidColor(ZuekoCyan) else SolidColor(ZuekoViolet.copy(alpha = 0.30f))
    } else if (isFocused) {
        Brush.linearGradient(listOf(Color.White, ZuekoSky, ZuekoViolet, Color.White))
    } else {
        Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.28f), ZuekoSky.copy(alpha = 0.28f)))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .settingsGpuFocus(onFocusStateChanged = { isFocused = it })
            .clip(shape)
            .background(
                if (isFocused) lerp(ZuekoCyberGlassElevated, ZuekoViolet, 0.24f).copy(alpha = 0.86f)
                else ZuekoCyberGlass.copy(alpha = 0.68f)
            )
            .border(SettingsFocusSpec.FIXED_BORDER_DP.dp, borderBrush, shape)
            .onPreviewKeyEvent { ev ->
                when (ev.key) {
                    Key.DirectionLeft, Key.Minus -> {
                        if (ev.type == KeyEventType.KeyDown) {
                            val next = (localValue - stepDelta).coerceIn(valueRange.start, valueRange.endInclusive)
                            localValue = next
                            latestOnValueChange(next)
                        }
                        true
                    }
                    Key.DirectionRight, Key.Plus, Key.Equals -> {
                        if (ev.type == KeyEventType.KeyDown) {
                            val next = (localValue + stepDelta).coerceIn(valueRange.start, valueRange.endInclusive)
                            localValue = next
                            latestOnValueChange(next)
                        }
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold, // Constant normal & focused
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "◀ $displayText ▶", // Constant character layout width normal & focused
                    color = if (isFocused) ZuekoSky else dynAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    textAlign = TextAlign.End
                )
            }
            Slider(
                value = localValue.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = { next ->
                    localValue = next
                    latestOnValueChange(next)
                },
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = if (isFocused) Color.White else ZuekoSky,
                    activeTrackColor = if (isFocused) ZuekoViolet else ZuekoSky,
                    inactiveTrackColor = Color.White.copy(alpha = 0.20f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .focusProperties { canFocus = false }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsStableTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isPassword: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    var wasFocused by remember { mutableStateOf(false) }
    val scaleMod = if (isTv) {
        Modifier
    } else {
        val scale by animateFloatAsState(
            targetValue = if (wasFocused) SettingsFocusSpec.FOCUS_SCALE_GPU else SettingsFocusSpec.UNFOCUSED_SCALE_GPU,
            animationSpec = tween(durationMillis = 120),
            label = "settings_input_gpu_scale"
        )
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }
    val shape = RoundedCornerShape(12.dp)
    val borderColor = if (wasFocused) ZuekoCyan else Color.White.copy(alpha = 0.24f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .zIndex(if (wasFocused) 1f else 0f)
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusChanged { focusState ->
                val nowFocused = focusState.isFocused || focusState.hasFocus
                if (SettingsFocusSpec.shouldTriggerBringIntoView(wasFocused, nowFocused)) {
                    scope.launch {
                        runCatching { bringIntoViewRequester.bringIntoView() }
                    }
                }
                wasFocused = nowFocused
            }
            .then(scaleMod)
            .clip(shape)
            .background(if (wasFocused) Color(0xFF0F3B5E).copy(alpha = 0.30f) else Color(0x55080C18))
            .border(SettingsFocusSpec.FIXED_BORDER_DP.dp, borderColor, shape)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = label,
                    color = ZuekoTextMuted,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            shape = shape,
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = ZuekoCyan
            ),
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun CustomGalleryThumbnailCard(
    item: AtmosphereWallpaperItem,
    isFixedActive: Boolean,
    onSelect: () -> Unit,
    onToggleRotation: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    GlassPanel(
        modifier = Modifier
            .width(194.dp)
            .height(156.dp),
        shape = RoundedCornerShape(14.dp),
        extraOpacityBoost = 0.1f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            SettingsStableCard(
                selected = isFixedActive,
                onClick = onSelect,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(File(item.customFilePath))
                            .size(380, 240)
                            .crossfade(false)
                            .build(),
                        contentDescription = item.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isFixedActive) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(ZuekoEmerald)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Activo",
                                color = Color.Black,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsStableChip(
                    label = if (item.isIncludedInRotation) "✓ Rotación" else "Excluida",
                    selected = item.isIncludedInRotation,
                    onClick = onToggleRotation
                )
                SettingsStableIconButton(
                    icon = Icons.Default.Delete,
                    contentDescription = "Eliminar foto",
                    tint = ZuekoRose,
                    buttonSize = 34.dp,
                    iconSize = 16.dp,
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun BundledWallpaperThumbnail(
    wallpaper: BundledWallpaper,
    selected: Boolean,
    inRotation: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dynAccent = LocalDynamicAccentColor.current
    val isTv = LocalIsTvDevice.current
    val thumbReq = remember(wallpaper.resId, isTv) {
        ImageRequest.Builder(context)
            .data(wallpaper.resId)
            .size(360, 240)
            .allowHardware(!isTv)
            .memoryCacheKey("bundled_thumb_${wallpaper.name}")
            .crossfade(false)
            .build()
    }

    SettingsStableCard(
        onClick = onClick,
        selected = selected,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) { isFocused ->
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = thumbReq,
                contentDescription = wallpaper.label,
                contentScale = ContentScale.Crop,
                alpha = if (inRotation || selected) 1f else 0.45f,
                modifier = Modifier.fillMaxSize()
            )
            if (selected || isFocused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) ZuekoEmerald.copy(alpha = 0.92f)
                            else dynAccent.copy(alpha = 0.92f)
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (selected) "✓ Fijo" else "Fijar",
                        color = Color(0xFF020617),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(26.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                        )
                    )
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = if (selected) "✓ ${wallpaper.label}" else wallpaper.label,
                    color = when {
                        selected -> ZuekoEmerald
                        isFocused -> dynAccent
                        else -> Color.White
                    },
                    fontWeight = FontWeight.SemiBold, // Constant normal, selected, and focused
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsM3uSourceCard(
    source: PlaylistSourceEntity,
    counts: PlaylistSourceContentCounts?,
    isExclusiveOnly: Boolean,
    isSyncing: Boolean,
    onSync: () -> Unit,
    onRename: () -> Unit,
    onSetEnabled: (Boolean) -> Unit,
    onEnableOnly: () -> Unit,
    onToggleLock: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormatter = remember {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("es", "ES"))
    }
    val lastUpdateStr = remember(source.lastSyncTimestamp) {
        if (source.lastSyncTimestamp > 0L) {
            dateFormatter.format(Date(source.lastSyncTimestamp))
        } else {
            "Pendiente de sincronizar"
        }
    }
    val breakdownText = remember(counts, source.itemCount) {
        counts?.formatCompactCounterEs(source.itemCount)
            ?: "${source.itemCount.coerceAtLeast(0)} elementos"
    }

    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        extraOpacityBoost = if (source.isEnabled) 0.10f else 0.0f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Focusable real-time Switch header (100% static TV height & solid border, zero vibration)
            SettingsStableCard(
                onClick = { onSetEnabled(!source.isEnabled) },
                selected = source.isEnabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = source.name,
                                color = if (source.isEnabled) Color.White else ZuekoTextMuted,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (source.isEnabled) ZuekoEmerald.copy(alpha = 0.18f)
                                        else Color.White.copy(alpha = 0.08f)
                                    )
                                    .border(
                                        1.dp,
                                        if (source.isEnabled) ZuekoEmerald.copy(alpha = 0.65f) else ZuekoTextMuted.copy(alpha = 0.4f),
                                        RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (source.isEnabled) "● ACTIVA" else "APAGADA",
                                    color = if (source.isEnabled) ZuekoEmerald else ZuekoTextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                            if (source.isParentalLocked) {
                                Text(
                                    text = "🔒 PIN",
                                    color = ZuekoAmber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = "$breakdownText  •  Últ. actualización: $lastUpdateStr",
                            color = if (source.isEnabled) ZuekoSky else ZuekoTextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Switch(
                        checked = source.isEnabled,
                        onCheckedChange = null,
                        modifier = Modifier.focusProperties { canFocus = false }
                    )
                }
            }

            Text(
                text = "ID #${source.playlistId}  •  UA: ${source.userAgentPreset.label}  •  ${source.url}",
                color = ZuekoTextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsStableButton(
                    text = if (isExclusiveOnly) "✓ Viendo solo esta" else "Ver solo esta",
                    icon = ZuekoIcons.EyeVisible,
                    accent = isExclusiveOnly,
                    onClick = onEnableOnly
                )
                SettingsStableButton(
                    text = "Actualizar",
                    icon = Icons.Default.Refresh,
                    accent = source.isEnabled && !isExclusiveOnly,
                    enabled = !isSyncing,
                    onClick = onSync
                )
                SettingsStableButton(
                    text = "Renombrar",
                    icon = ZuekoIcons.EditPencil,
                    onClick = onRename
                )
                SettingsStableButton(
                    text = if (source.isParentalLocked) "Quitar PIN" else "Bloquear PIN",
                    icon = Icons.Default.Lock,
                    onClick = onToggleLock
                )
                SettingsStableButton(
                    text = "Eliminar",
                    icon = Icons.Default.Delete,
                    onClick = onDelete
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VodAddonItemRow(
    addon: VodAddonEntity,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    diagnostic: AddonDiagnosticResult?,
    isTesting: Boolean,
    isGroqReady: Boolean,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onConfigure: () -> Unit,
    onOpenHub: () -> Unit,
    onTestReload: () -> Unit,
    onExplainError: (String) -> Unit,
    onDelete: () -> Unit
) {
    val dynAccent = LocalDynamicAccentColor.current
    val catalogCount = remember(addon.catalogSpecsJson) {
        VodCatalogAddonEngine.countBrowseableCatalogs(addon)
    }
    val detectedTypes = remember(addon.typesJson) {
        VodCatalogAddonEngine.parseJsonStringList(addon.typesJson)
    }
    val detectedPrefixes = remember(addon.idPrefixesJson) {
        VodCatalogAddonEngine.parseJsonStringList(addon.idPrefixesJson)
    }

    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        extraOpacityBoost = 0.08f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsStableCard(
                    onClick = onToggle,
                    selected = addon.isEnabled,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(86.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MediaArtwork(
                            imageUrl = addon.logoUrl,
                            title = addon.name,
                            maxWidthPx = 120,
                            maxHeightPx = 120,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = addon.name,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = addon.description.ifBlank { addon.manifestUrl },
                                color = ZuekoTextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (addon.supportsCatalog || catalogCount > 0) {
                                    AddonResourceBadge("Catálogos ($catalogCount)", ZuekoViolet)
                                }
                                if (addon.supportsMeta) {
                                    AddonResourceBadge("Meta", ZuekoSky)
                                }
                                if (addon.supportsStream) {
                                    AddonResourceBadge("Fuentes", ZuekoEmerald)
                                }
                                if (addon.supportsSubtitles) {
                                    AddonResourceBadge("Subtítulos", ZuekoAmber)
                                }
                                if (addon.configurationRequired) {
                                    AddonResourceBadge("Configurar", ZuekoRose)
                                } else if (addon.supportsConfigure) {
                                    AddonResourceBadge("Config", dynAccent)
                                }
                            }
                        }
                        Switch(
                            checked = addon.isEnabled,
                            onCheckedChange = null,
                            modifier = Modifier.focusProperties { canFocus = false }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsStableIconButton(
                        icon = ZuekoIcons.ArrowUp,
                        contentDescription = "Subir orden",
                        tint = if (canMoveUp) Color.White else ZuekoTextMuted.copy(alpha = 0.35f),
                        buttonSize = 34.dp,
                        iconSize = 16.dp,
                        onClick = { if (canMoveUp) onMoveUp() }
                    )
                    SettingsStableIconButton(
                        icon = ZuekoIcons.ArrowDown,
                        contentDescription = "Bajar orden",
                        tint = if (canMoveDown) Color.White else ZuekoTextMuted.copy(alpha = 0.35f),
                        buttonSize = 34.dp,
                        iconSize = 16.dp,
                        onClick = { if (canMoveDown) onMoveDown() }
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SettingsStableButton(
                    text = "Configurar",
                    icon = ZuekoIcons.TuneConfig,
                    accent = addon.supportsConfigure || addon.configurationRequired,
                    buttonHeight = 36.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    onClick = onConfigure
                )
                if (addon.supportsCatalog && catalogCount > 0) {
                    SettingsStableButton(
                        text = "Abrir Casilla",
                        icon = ZuekoIcons.AddonPuzzle,
                        buttonHeight = 36.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        onClick = onOpenHub
                    )
                }
                SettingsStableButton(
                    text = if (isTesting) "Probando..." else "Probar / Recargar",
                    icon = Icons.Default.Refresh,
                    enabled = !isTesting,
                    buttonHeight = 36.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    onClick = onTestReload
                )
                SettingsStableButton(
                    text = "Eliminar",
                    icon = Icons.Default.Delete,
                    buttonHeight = 36.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    onClick = onDelete
                )
            }

            if (diagnostic != null) {
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    extraOpacityBoost = 0.14f
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = diagnostic.summary,
                            color = if (diagnostic.isOk) ZuekoEmerald else ZuekoAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val metaLine = buildList {
                            if (diagnostic.latencyMs > 0) add("⚡ ${diagnostic.latencyMs} ms")
                            val t = diagnostic.typesDetected.ifEmpty { detectedTypes }
                            if (t.isNotEmpty()) add("Tipos: ${t.joinToString(", ")}")
                            val p = diagnostic.idPrefixesDetected.ifEmpty { detectedPrefixes }
                            if (p.isNotEmpty()) add("Prefijos: ${p.joinToString(", ")}")
                            add("Catálogos: ${diagnostic.catalogCount}")
                            if (diagnostic.httpCode > 0) add("HTTP ${diagnostic.httpCode}")
                            if (diagnostic.itemsReturned > 0) add("Títulos: ${diagnostic.itemsReturned}")
                        }.joinToString(" • ")

                        Text(
                            text = metaLine,
                            color = ZuekoTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (diagnostic.testedUrl.isNotBlank()) {
                            Text(
                                text = "URL probada: ${diagnostic.testedUrl}",
                                color = ZuekoTextMuted,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!diagnostic.isOk && isGroqReady) {
                            Spacer(Modifier.height(4.dp))
                            SettingsStableButton(
                                text = "Explicar con IA",
                                icon = ZuekoIcons.Sparkles,
                                buttonHeight = 34.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                onClick = {
                                    onExplainError(
                                        "${diagnostic.summary} | HTTP ${diagnostic.httpCode} | URL: ${diagnostic.testedUrl} | ${diagnostic.rawError}"
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddonResourceBadge(label: String, color: Color) {
    Box(
        modifier = Modifier
            .height(20.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
