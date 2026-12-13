package com.zuekotv.app.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import com.zuekotv.app.ui.components.SaturnOrbitLoader
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.zuekotv.app.BuildConfig
import com.zuekotv.app.data.ai.GroqAiService
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.model.AddonDiagnosticResult
import com.zuekotv.app.data.model.AddonQuickPingState
import com.zuekotv.app.data.model.AtmosphereWallpaperItem
import com.zuekotv.app.data.model.BufferProfile
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.DeviceUiMode
import com.zuekotv.app.data.model.PreferredAudioLang
import com.zuekotv.app.data.model.PreferredSubtitleLang
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.model.RandomWallpaperInterval
import com.zuekotv.app.data.model.SettingsHubSubTab
import com.zuekotv.app.data.model.UserAgentPreset
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.data.stremio.VodCatalogAddonEngine
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.GlassTvSlider
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalDynamicAccentColor
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import androidx.compose.foundation.focusGroup
import com.zuekotv.app.data.model.DoctorActionFix
import com.zuekotv.app.data.model.DoctorHealthLevel
import com.zuekotv.app.data.model.DoctorZuekoReport
import com.zuekotv.app.util.BestUrlSelectorEngine
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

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
    isSyncingM3u: Boolean = false,
    isCleaningM3uWithAi: Boolean = false,
    onAddM3uUrl: (name: String, url: String, epgUrl: String, ua: UserAgentPreset, customUa: String, autoHours: Int) -> Unit = { _, _, _, _, _, _ -> },
    onAddM3uFile: (name: String, uri: Uri, ua: UserAgentPreset, customUa: String) -> Unit = { _, _, _, _ -> },
    onSyncM3uSource: (PlaylistSourceEntity) -> Unit = {},
    onRenameM3uSource: (Long, String) -> Unit = { _, _ -> },
    onToggleEnableM3uSource: (PlaylistSourceEntity) -> Unit = {},
    onToggleLockM3uSource: (PlaylistSourceEntity) -> Unit = {},
    onDeleteM3uSource: (Long) -> Unit = {},
    onAutoCleanM3uWithAi: () -> Unit = {},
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

    LaunchedEffect(Unit) {
        onRefreshTorrentCacheSize()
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

    var addonUrlInput by remember { mutableStateOf("") }
    var tmdbKeyInput by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
    var newPinInput by remember { mutableStateOf("") }
    var groqKeyInput by remember(settings.groqApiKey) { mutableStateOf(settings.groqApiKey) }
    var groqModelInput by remember(settings.groqModel) { mutableStateOf(settings.groqModel) }

    LaunchedEffect(addonUrlInput) {
        val trimmed = addonUrlInput.trim()
        if (trimmed.length >= 12 && (trimmed.startsWith("http", ignoreCase = true) || trimmed.startsWith("stremio://", ignoreCase = true))) {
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

    var cacheMeasureTick by remember { mutableStateOf(0) }
    var smartCacheSnapshot by remember {
        mutableStateOf(com.zuekotv.app.util.SmartCacheUsageSnapshot())
    }

    LaunchedEffect(torrentCacheBytes, cacheMeasureTick, activeHubTab, doctorReport?.checkedAtMs) {
        if (cacheMeasureTick > 0) {
            delay(450L)
        }
        smartCacheSnapshot = com.zuekotv.app.util.SmartCacheCleaner.measureUsage(
            context = context,
            reportedTorrentBytes = torrentCacheBytes
        )
    }

    val triggerSmartCacheClean: () -> Unit = {
        onFreeRamAndCacheNow()
        cacheMeasureTick += 1
    }

    val torrentCacheMbText = smartCacheSnapshot.torrentBufferMbText

    val liveHealth = remember(torrentCacheBytes, cacheMeasureTick, doctorReport?.checkedAtMs) {
        BestUrlSelectorEngine.readDeviceHealthTelemetry(context)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Fixed Header + Quick Doctor AI / Smart Cache Cleaner + 5 Hub Tabs
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fuentes & Ajustes PRO",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "RAM libre: ${liveHealth.availRamMb}/${liveHealth.totalRamMb} MB • Disco libre: ${liveHealth.freeDiskMb} MB • Coil: ${smartCacheSnapshot.coilImageCacheMbText} • Torrents: $torrentCacheMbText",
                        fontSize = 11.5.sp,
                        color = ZuekoEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassButton(
                        text = if (isRunningDoctorAi) "Analizando..." else "Diagnóstico IA",
                        icon = ZuekoIcons.SaturnOrb,
                        accent = activeHubTab == SettingsHubSubTab.SYSTEM_AI_PLAYER,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        onClick = {
                            onSelectHubTab(SettingsHubSubTab.SYSTEM_AI_PLAYER)
                            onRunDoctorAiNow()
                        }
                    )
                    GlassButton(
                        text = "🧹 Liberar Caché",
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        onClick = triggerSmartCacheClean
                    )
                    GlassButton(
                        text = "Enviar desde Celular (QR)",
                        icon = ZuekoIcons.QrCode,
                        accent = true,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        onClick = onOpenQrMagic
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.focusGroup()
            ) {
                items(SettingsHubSubTab.entries, key = { "hub_tab_${it.name}" }) { tab ->
                    GlassFilterChip(
                        label = tab.label,
                        selected = activeHubTab == tab,
                        onClick = { onSelectHubTab(tab) }
                    )
                }
            }
        }

        // TAB 2: M3U Lists Manager + External Remote URLs for ⭐ TV Premium / Personalizada
        if (activeHubTab == SettingsHubSubTab.M3U_LISTS) {
            var premiumUrlDraft by remember { mutableStateOf("") }
            var expandPremiumUrlsPanel by remember { mutableStateOf(false) }

            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "⭐ TV Premium / Personalizada — URLs M3U Remotas (${externalPremiumM3uUrls.size})",
                                    color = ZuekoAmber,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp
                                )
                                Text(
                                    text = "Se auto-sincronizan cada 12h junto con playlists/premium-custom.m3u en la Fila 3 de Esferas Neón.",
                                    color = ZuekoTextSecondary,
                                    fontSize = 11.5.sp
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                GlassFilterChip(
                                    label = if (expandPremiumUrlsPanel) "▴ Ocultar" else "+ Vincular URL Premium",
                                    selected = expandPremiumUrlsPanel,
                                    onClick = { expandPremiumUrlsPanel = !expandPremiumUrlsPanel }
                                )
                                GlassFilterChip(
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
                                    GlassInput(
                                        value = premiumUrlDraft,
                                        onValueChange = { premiumUrlDraft = it },
                                        label = "https://servidor.com/lista-premium.m3u"
                                    )
                                }
                                GlassButton(
                                    text = "Vincular",
                                    icon = Icons.Default.Add,
                                    accent = true,
                                    onClick = {
                                        val clean = premiumUrlDraft.trim()
                                        if (clean.isNotBlank()) {
                                            onAddExternalPremiumM3uUrl(clean)
                                            premiumUrlDraft = ""
                                        }
                                    }
                                )
                            }

                            if (externalPremiumM3uUrls.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    externalPremiumM3uUrls.forEach { extUrl ->
                                        GlassFilterChip(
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

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    SourcesScreen(
                        sources = m3uSources,
                        isSyncing = isSyncingM3u,
                        isCleaningM3uWithAi = isCleaningM3uWithAi,
                        onOpenQrMagic = onOpenQrMagic,
                        onAddM3uUrl = onAddM3uUrl,
                        onAddM3uFile = onAddM3uFile,
                        onSyncSource = onSyncM3uSource,
                        onRenameSource = onRenameM3uSource,
                        onToggleEnableSource = onToggleEnableM3uSource,
                        onToggleLockSource = onToggleLockM3uSource,
                        onDeleteSource = onDeleteM3uSource,
                        onAutoCleanM3uWithAi = onAutoCleanM3uWithAi,
                        onShowToast = onShowToast
                    )
                }
            }
            return@Column
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // TAB 1: COMPLEMENTOS STREMIO (HYBRID TORRENTS + DIRECT HTTP + DEBRID)
            if (activeHubTab == SettingsHubSubTab.STREMIO_ADDONS) {
                item(key = "settings_addons") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                GlassButton(
                                    text = "Pegar desde portapapeles",
                                    icon = ZuekoIcons.ClipboardPaste,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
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
                                text = "Compatible simultáneamente con addons de Torrents secuenciales (Torrentio, Comet, MediaFusion), Enlaces Directos HTTP (NoTorrent, LAT-ADD, Muvibox), Debrid y catálogos (OmniCatalogs, Cinemeta, Pluto TV).",
                                color = ZuekoTextSecondary,
                                fontSize = 13.sp
                            )

                            GlassInput(
                                value = addonUrlInput,
                                onValueChange = { addonUrlInput = it },
                                label = "URL del Complemento (https://.../manifest.json o stremio://...)"
                            )

                            if (addonQuickPing.isChecking || addonQuickPing.isReachable != null) {
                                val borderCol = when (addonQuickPing.isReachable) {
                                    true -> ZuekoEmerald
                                    false -> ZuekoRose
                                    null -> ZuekoSky
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(borderCol.copy(alpha = 0.14f))
                                        .border(1.dp, borderCol.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (addonQuickPing.isChecking) {
                                        SaturnOrbitLoader(size = 18.dp)
                                        Text(
                                            text = "Validando conexión con manifest.json...",
                                            color = ZuekoSky,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    } else if (addonQuickPing.isReachable == true) {
                                        Text(
                                            text = "✓ Conectado: ${addonQuickPing.addonName} • ${addonQuickPing.latencyMs} ms (${addonQuickPing.message})",
                                            color = ZuekoEmerald,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    } else {
                                        Text(
                                            text = "✕ Sin respuesta válida (${addonQuickPing.latencyMs} ms): ${addonQuickPing.message}",
                                            color = ZuekoRose,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassButton(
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
                                GlassButton(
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

                            if (vodAddons.isEmpty()) {
                                GlassPanel(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    extraOpacityBoost = 0.08f
                                ) {
                                    Text(
                                        text = "Aún no tienes complementos instalados. Pega un enlace manifest.json arriba o envíalo desde tu celular por QR.",
                                        color = ZuekoTextMuted,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Add-ons instalados (${vodAddons.size} — usa ↑/↓ para ordenar tus filas en Inicio):",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    vodAddons.forEachIndexed { idx, addon ->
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
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.12f))
                            )

                            Text(
                                text = "TMDB API Key opcional (Español Latino es-MX)",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Sin clave usa Cinemeta gratis por defecto. Si agregas tu TMDB API Key gratuita (v3), muestra títulos, portadas, tráilers y próximos estrenos en español latino.",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp
                            )
                            GlassInput(
                                value = tmdbKeyInput,
                                onValueChange = { tmdbKeyInput = it },
                                label = "TMDB API Key opcional (v3 auth)",
                                isPassword = true
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassButton(
                                    text = "Guardar TMDB Key",
                                    accent = tmdbKeyInput.isNotBlank(),
                                    onClick = { onSaveTmdbApiKey(tmdbKeyInput) }
                                )
                                if (settings.tmdbApiKey.isNotBlank()) {
                                    GlassButton(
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

            // TAB 3: PUENTE QR MÓVIL ↔ ANDROID TV
            if (activeHubTab == SettingsHubSubTab.QR_BRIDGE) {
                item(key = "settings_qr_bridge") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(ZuekoIcons.QrCode, contentDescription = null, tint = ZuekoSky, modifier = Modifier.size(28.dp))
                                Column {
                                    Text(
                                        text = "Puente QR Celular ↔ Android TV (Servidor Wi-Fi Local)",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp
                                    )
                                    Text(
                                        text = "Sin cables, sin cuentas externas y sin escribir URLs largas con el control remoto.",
                                        color = ZuekoTextSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            Text(
                                text = "Al abrir el Puente QR, ZUEKO TV levanta un servidor web seguro en tu red local Wi-Fi. Escanea el código QR con la cámara de tu teléfono para:",
                                color = Color.White,
                                fontSize = 13.sp
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "🖼️ Subir fotos de fondo personalizadas directo a la rotación dinámica del TV",
                                    "📺 Enviar listas M3U / M3U8 por URL o subir archivos .m3u desde tu teléfono",
                                    "🧩 Instalar o configurar complementos Stremio (manifest.json)",
                                    "🔍 Enviar búsquedas de texto al instante a la pantalla del TV",
                                    "🤖 Pegar tu Groq API Key y respaldar/restaurar toda tu configuración (.json)"
                                ).forEach { bullet ->
                                    Text(text = bullet, color = ZuekoSky, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassButton(
                                    text = "Abrir Puente QR Celular ↔ TV ahora",
                                    icon = ZuekoIcons.QrCode,
                                    accent = true,
                                    onClick = onOpenQrMagic
                                )
                                GlassButton(
                                    text = "Exportar zueko-backup.json",
                                    onClick = {
                                        runCatching { exportBackupLauncher.launch(com.zuekotv.app.data.backup.BackupManager.DEFAULT_BACKUP_FILENAME) }
                                            .onFailure { onOpenQrMagic() }
                                    }
                                )
                                GlassButton(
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

            // TAB 4: MOTOR DE FONDOS DINÁMICOS EN TODA LA APP (45 WebP + Galería + QR + Rotación 1 Min)
            if (activeHubTab == SettingsHubSubTab.DYNAMIC_BACKGROUNDS) {
                item(key = "settings_dynamic_backgrounds") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Motor de Fondos Dinámicos (${BundledWallpaper.entries.size} integrados + ${customGalleryItems.size} subidos)",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp,
                                        color = dynAccent
                                    )
                                    Text(
                                        text = "Rotación barajada sin repeticiones con precarga Coil 5s antes, Crossfade cinematográfico de 1200 ms y pausa automática al reproducir video.",
                                        color = ZuekoTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            // v1.4.0 PRO: GPU Wallpaper Adjustment Studio + Per-Style Background Mode
                            GlassButton(
                                text = "🎨 Abrir Estudio Pro de Ajuste de Fondos (GPU • Por Estilo o Fijo)",
                                icon = ZuekoIcons.SaturnOrb,
                                accent = true,
                                onClick = onOpenWallpaperProStudio
                            )

                            // Upload from Gallery + QR Bridge + Next/Lock controls
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassButton(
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
                                GlassButton(
                                    text = "Subir fotos de fondo al TV (QR)",
                                    icon = ZuekoIcons.QrCode,
                                    onClick = onOpenQrMagic
                                )
                                GlassButton(
                                    text = "Siguiente fondo ahora",
                                    icon = Icons.Default.Refresh,
                                    onClick = onRotateRandomWallpaperNow
                                )
                                if (settings.randomWallpaperEnabled) {
                                    GlassButton(
                                        text = "Fijar fondo actual",
                                        icon = Icons.Default.Lock,
                                        onClick = onLockCurrentBackground
                                    )
                                }
                            }

                            // Mode & Interval Chips: 1 min (Default), 3 min, 5 min, 15 min, 30 min, Fixed
                            Text(
                                text = "Modo de rotación automática:",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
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
                                    GlassFilterChip(
                                        label = label,
                                        selected = settings.randomWallpaperEnabled && settings.randomWallpaperInterval == interval,
                                        onClick = {
                                            if (!settings.randomWallpaperEnabled) onToggleRandomWallpaper(true)
                                            onSelectRandomWallpaperInterval(interval)
                                        }
                                    )
                                }
                                GlassFilterChip(
                                    label = "Fondo fijo",
                                    selected = !settings.randomWallpaperEnabled,
                                    onClick = {
                                        if (settings.randomWallpaperEnabled) onLockCurrentBackground()
                                    }
                                )
                            }

                            // Scrim / Opacity / Blur Sliders right near the top for instant visual feedback
                            GlassTvSlider(
                                label = "Velo oscuro sobre el fondo (0% = brillo y color 100% original)",
                                valueText = "${(settings.backgroundDim * 100).roundToInt()}%",
                                value = settings.backgroundDim,
                                valueRange = 0.0f..0.85f,
                                onValueChange = onUpdateBackgroundDim,
                                stepsCount = 17,
                                formatValue = { "${(it * 100).roundToInt()}%" }
                            )

                            GlassTvSlider(
                                label = "Opacidad de paneles Liquid Glass",
                                valueText = "${(settings.glassOpacity * 100).roundToInt()}%",
                                value = settings.glassOpacity,
                                valueRange = 0.06f..0.55f,
                                onValueChange = onUpdateGlassOpacity,
                                stepsCount = 25,
                                formatValue = { "${(it * 100).roundToInt()}%" }
                            )

                            GlassTvSlider(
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
                                subtitle = "Extrae suavemente el acento dominante del fondo activo y del póster para iluminar bordes y foco D-Pad",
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

                            // Persistent Custom Uploaded Photos (Gallery & QR)
                            if (customGalleryItems.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Tus fotos personalizadas (${customGalleryItems.size} — persisten tras actualizar la app):",
                                        color = ZuekoEmerald,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(customGalleryItems, key = { it.key }) { item ->
                                            val isFixedActive = settings.presetWallpaper == PresetWallpaper.CUSTOM_IMAGE &&
                                                settings.customWallpaperPath == item.customFilePath
                                            GlassPanel(
                                                modifier = Modifier.width(190.dp),
                                                shape = RoundedCornerShape(14.dp),
                                                extraOpacityBoost = 0.1f
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    GlassFocusableCard(
                                                        selected = isFixedActive,
                                                        onClick = { onSelectSpecificAtmosphereItem(item) },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(104.dp)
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
                                                                    Text("Activo", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                                                }
                                                            }
                                                        }
                                                    }
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        GlassFilterChip(
                                                            label = if (item.isIncludedInRotation) "✓ Rotación" else "Excluida",
                                                            selected = item.isIncludedInRotation,
                                                            onClick = { onToggleWallpaperInRotation(item.key) }
                                                        )
                                                        GlassIconButton(
                                                            icon = Icons.Default.Delete,
                                                            contentDescription = "Eliminar foto",
                                                            tint = ZuekoRose,
                                                            buttonSize = 32.dp,
                                                            iconSize = 16.dp,
                                                            onClick = { onDeleteCustomGalleryPhoto(item.customFilePath) }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (customWallpaperFile != null) {
                                GlassPanel(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    extraOpacityBoost = 0.12f
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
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
                                            modifier = Modifier.weight(1f)
                                        )
                                        GlassButton(
                                            text = "Quitar",
                                            icon = Icons.Default.Delete,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            onClick = onRemoveCustomWallpaper
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Fondos cósmicos animados:",
                                color = ZuekoTextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    PresetWallpaper.COSMIC_NEBULA,
                                    PresetWallpaper.QUANTUM_ABYSS,
                                    PresetWallpaper.AURORA_VIOLET,
                                    PresetWallpaper.PURE_OLED
                                ).forEach { preset ->
                                    GlassFilterChip(
                                        label = preset.label,
                                        selected = !settings.randomWallpaperEnabled && settings.presetWallpaper == preset,
                                        onClick = { onSelectPresetWallpaper(preset) }
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Galería de Fondos Incluidos (${BundledWallpaper.entries.size} fondos WebP — toca para fijar o pulsa ↻ para incluir/excluir de la rotación):",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                bundledRows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowItems.forEach { item ->
                                            val key = "bundled:${item.name}"
                                            val inRotation = key !in settings.excludedWallpaperKeys
                                            val isSelected = settings.presetWallpaper == PresetWallpaper.BUNDLED_IMAGE &&
                                                settings.bundledWallpaper == item

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                BundledWallpaperThumbnail(
                                                    wallpaper = item,
                                                    selected = isSelected,
                                                    inRotation = inRotation,
                                                    onClick = { onSelectBundledWallpaper(item) },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                GlassFocusableCard(
                                                    onClick = { onToggleWallpaperInRotation(key) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    focusScale = 1.03f,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 6.dp, vertical = 3.dp),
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
                                                            maxLines = 1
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
                        }
                    }
                }
            }

            // TAB 5: SISTEMA, DOCTOR ZUEKO AI, AUTO-UPDATE IN-PLACE, REPRODUCTOR/CACHÉ TORRENT & GROQ AI
            if (activeHubTab == SettingsHubSubTab.SYSTEM_AI_PLAYER) {
                // "🩺 Diagnóstico Inteligente IA" ("Doctor Zueko AI") + Live Health Monitor + 1-Tap Fixes
                item(key = "settings_doctor_zueko_ai") {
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
                                        color = Color.White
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
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            // Real-time TV Health Monitor Strip
                            Text(
                                text = "Monitor en tiempo real: RAM disponible ${liveHealth.availRamMb}/${liveHealth.totalRamMb} MB • Almacenamiento libre ${liveHealth.freeDiskMb} MB",
                                color = ZuekoSky,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            // v1.4.1 PRO — Smart Cache Cleaner (Coil Image Cache + Temporary Torrent Buffers)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xB8080D1B))
                                    .border(1.dp, ZuekoSky.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "🧹 Limpiador de Caché Inteligente",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "• Caché de imágenes (Coil): ${smartCacheSnapshot.coilImageCacheMbText}   • Buffers temporales de torrents: ${smartCacheSnapshot.torrentBufferMbText}",
                                    color = ZuekoEmerald,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                Text(
                                    text = "Borra únicamente archivos temporales en caché sin tocar perfiles, favoritos, fondos propios, complementos Stremio ni listas M3U.",
                                    color = ZuekoTextSecondary,
                                    fontSize = 11.5.sp
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GlassButton(
                                        text = "🧹 Liberar Caché",
                                        accent = true,
                                        onClick = triggerSmartCacheClean
                                    )
                                    GlassButton(
                                        text = if (isRunningDoctorAi) "Analizando addons, M3U, red y RAM..." else "Analizar mi app ahora",
                                        icon = ZuekoIcons.Sparkles,
                                        enabled = !isRunningDoctorAi,
                                        onClick = onRunDoctorAiNow
                                    )
                                }
                            }

                            if (isRunningDoctorAi) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SaturnOrbitLoader(size = 20.dp)
                                    Text(
                                        text = "Probando en paralelo latencia de Addons Stremio, listas M3U, modelo Groq y memoria del TV...",
                                        color = ZuekoTextSecondary,
                                        fontSize = 12.sp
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
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = rep.aiDiagnosisEs,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    )
                                    Text(
                                        text = "Red: ${if (rep.networkLatencyMs > 0) "${rep.networkLatencyMs} ms" else "Error"} • " +
                                            "Addons OK: ${rep.addonsHealthy}/${rep.addonsChecked} (${rep.avgAddonLatencyMs} ms) • " +
                                            "Listas M3U: ${rep.m3uListsActive} (${rep.m3uChannelsTotal} canales) • " +
                                            "Groq: ${rep.groqStatusEs} [${rep.activeGroqModel}]",
                                        color = ZuekoTextSecondary,
                                        fontSize = 11.5.sp
                                    )

                                    if (rep.actions.isNotEmpty()) {
                                        Text(
                                            text = "Soluciones automáticas en 1 toque:",
                                            color = ZuekoSky,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rep.actions.forEach { fix ->
                                                GlassButton(
                                                    text = fix.buttonLabel,
                                                    icon = Icons.Default.Check,
                                                    accent = true,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                    onClick = { onApplyDoctorFix(fix) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // v1.3.1 Automatic Crash Log (`filesDir/last_crash.txt`) inside Doctor Zueko AI
                            if (lastCrashReport.isBlank()) {
                                Text(
                                    text = "✓ Registro de cierres (last_crash.txt): Sin cierres inesperados registrados.",
                                    color = ZuekoEmerald,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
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
                                        fontSize = 13.5.sp
                                    )
                                    Text(
                                        text = lastCrashReport.take(2_400),
                                        color = Color(0xFFE2E8F0),
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        maxLines = 16,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        GlassButton(
                                            text = "Copiar stacktrace",
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            onClick = {
                                                runCatching {
                                                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("ZUEKO TV Crash", lastCrashReport))
                                                    onShowToast("Stacktrace de last_crash.txt copiado")
                                                }
                                            }
                                        )
                                        if (settings.isGroqReady) {
                                            GlassButton(
                                                text = "Explicar con IA",
                                                icon = ZuekoIcons.Sparkles,
                                                accent = true,
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                onClick = {
                                                    onExplainDiagnosticError(
                                                        "Diagnóstico de last_crash.txt",
                                                        lastCrashReport.take(1_800)
                                                    )
                                                }
                                            )
                                        }
                                        GlassButton(
                                            text = "Actualizar",
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            onClick = onRefreshLastCrash
                                        )
                                        GlassButton(
                                            text = "Limpiar reporte",
                                            icon = Icons.Default.Delete,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            onClick = onClearLastCrash
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Auto-Update In-Place Card
                item(key = "settings_inplace_updater") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Actualización In-Place Permanente (Sin Desinstalar Nunca Más)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = ZuekoEmerald
                            )
                            Text(
                                text = "Versión instalada: v${BuildConfig.VERSION_NAME} (versionCode ${BuildConfig.VERSION_CODE}) • Firma permanente zueko-fixed.jks • applicationId: ${BuildConfig.APPLICATION_ID}",
                                color = ZuekoSky,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Descarga ZUEKO-TV.apk directo desde el release 'latest' en GitHub e instala encima conservando todas tus listas M3U, addons, fotos personalizadas, historial y ADN Cinéfilo.",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp
                            )
                            SettingsSwitchCard(
                                title = "Comprobar actualizaciones automáticamente al iniciar",
                                subtitle = "Consulta condechamu-lgtm/zueko-tv (release latest)",
                                checked = settings.autoCheckUpdates,
                                onToggle = { onToggleAutoCheckUpdates(!settings.autoCheckUpdates) }
                            )
                            GlassButton(
                                text = if (isCheckingUpdate) "Consultando GitHub Releases..." else "Buscar e instalar actualización ahora",
                                icon = Icons.Default.Refresh,
                                accent = true,
                                enabled = !isCheckingUpdate,
                                onClick = onCheckUpdatesNow
                            )
                        }
                    }
                }

                // Interface Mode (Mobile / TV + Modo Turbo TV)
                item(key = "settings_interface") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Interfaz Adaptativa y Modo Turbo TV Anti-RAM (60 FPS)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = dynAccent
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassButton(
                                    text = "Celular / Tablet",
                                    icon = ZuekoIcons.DeviceMobile,
                                    accent = !isTv,
                                    onClick = { onSelectDeviceUiMode(DeviceUiMode.MOBILE) }
                                )
                                GlassButton(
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

                // Player, Buffer 1.5s / 24 MB & Sequential Sliding-Window Torrent Cache (~200 MB)
                item(key = "settings_player_torrent") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Reproductor Media3 Ligero (24 MB) y Torrents con Ventana Deslizante (~200 MB)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = dynAccent
                            )

                            Text(
                                text = "Audio preferido (aplicado automáticamente):",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PreferredAudioLang.entries.forEach { lang ->
                                    GlassFilterChip(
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
                                fontSize = 13.sp
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PreferredSubtitleLang.entries.forEach { subLang ->
                                    GlassFilterChip(
                                        label = subLang.label,
                                        selected = settings.preferredSubtitleLang == subLang,
                                        onClick = { onSelectPreferredSubtitleLang(subLang) }
                                    )
                                }
                            }

                            Text(
                                text = "Búfer de reproducción ExoPlayer (techo estricto de RAM):",
                                color = ZuekoTextSecondary,
                                fontSize = 13.sp
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                BufferProfile.entries.forEach { profile ->
                                    GlassFilterChip(
                                        label = profile.label,
                                        selected = settings.bufferProfile == profile,
                                        onClick = { onSelectBufferProfile(profile) }
                                    )
                                }
                            }
                            val activeBuf = settings.bufferProfile
                            Text(
                                text = "Activo: techo RAM ${activeBuf.targetBufferBytes / (1024 * 1024)} MB • min ${activeBuf.minBufferMs / 1000}s • máx ${activeBuf.maxBufferMs / 1000}s • arranque ${activeBuf.bufferForPlaybackMs}ms • rebuffer ${activeBuf.bufferForPlaybackAfterRebufferMs}ms",
                                color = ZuekoSky,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )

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
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Ventana deslizante máxima en disco (descarta piezas ya reproducidas y elimina el 100% al cerrar):",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    200 to "200 MB (Ventana TV • Recomendado)",
                                    350 to "350 MB (Equilibrado)",
                                    512 to "512 MB (Wi-Fi lento)",
                                    1024 to "1 GB (4K amplio)"
                                ).forEach { (limitMb, label) ->
                                    GlassFilterChip(
                                        label = label,
                                        selected = settings.torrentMaxCacheMb == limitMb,
                                        onClick = { onSelectTorrentMaxCacheMb(limitMb) }
                                    )
                                }
                            }

                            Text(
                                text = "Límite de conexiones P2P simultáneas:",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    35 to "35 peers (TV poca RAM)",
                                    45 to "45 peers (Recomendado)",
                                    60 to "60 peers (Rápido)"
                                ).forEach { (peers, label) ->
                                    GlassFilterChip(
                                        label = label,
                                        selected = settings.torrentMaxPeers == peers,
                                        onClick = { onSelectTorrentMaxPeers(peers) }
                                    )
                                }
                            }
                            GlassButton(
                                text = "Limpiar caché de torrents y subtítulos ahora ($torrentCacheMbText)",
                                icon = Icons.Default.Delete,
                                onClick = onFreeRamAndCacheNow
                            )
                        }
                    }
                }

                // Groq AI + Whisper Voice
                item(key = "settings_groq_ai") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Inteligencia Artificial (Groq + ADN Cinéfilo + Whisper)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = dynAccent
                            )
                            Text(
                                text = "Opcional: toda la app funciona al 100% sin API Key. Con tu clave gratuita de Groq (gsk_...) potencias el Selector 'Mejor URL para TV', la Ruleta Orbital IA, el Resumen sin spoilers y el dictado por voz Whisper.",
                                color = ZuekoTextSecondary,
                                fontSize = 13.sp
                            )

                            SettingsSwitchCard(
                                title = "Activar IA Groq",
                                subtitle = if (settings.isGroqReady) "IA lista y activa con auto-recuperación /openai/v1/models" else "Ingresa tu API Key abajo o envíala desde QR Celular",
                                checked = settings.groqEnabled,
                                onToggle = { onToggleGroqEnabled(!settings.groqEnabled) }
                            )

                            GlassInput(
                                value = groqKeyInput,
                                onValueChange = { groqKeyInput = it },
                                label = "Groq API Key (gsk_...)",
                                isPassword = true
                            )

                            Text(
                                text = "Modelo de chat (Groq):",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                GroqAiService.AVAILABLE_CHAT_MODELS.forEach { (modelId, modelLabel) ->
                                    GlassFilterChip(
                                        label = modelLabel,
                                        selected = groqModelInput == modelId,
                                        onClick = { groqModelInput = modelId }
                                    )
                                }
                            }
                            Text(
                                text = "openai/gpt-oss-120b: máxima calidad • openai/gpt-oss-20b: máxima velocidad • Auto-recuperación dinámica vía /openai/v1/models ante HTTP 404.",
                                color = ZuekoTextMuted,
                                fontSize = 11.sp
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassButton(
                                    text = "Guardar configuración IA",
                                    icon = ZuekoIcons.Sparkles,
                                    accent = true,
                                    onClick = { onSaveGroqSettings(groqKeyInput, groqModelInput) }
                                )
                                GlassButton(
                                    text = if (isTestingGroq) "Probando..." else "Probar conexión",
                                    icon = Icons.Default.Refresh,
                                    enabled = !isTestingGroq && groqKeyInput.isNotBlank(),
                                    onClick = { onTestGroqConnection(groqKeyInput, groqModelInput) }
                                )
                                GlassButton(
                                    text = "Enviar clave por QR Celular",
                                    icon = ZuekoIcons.QrCode,
                                    onClick = onOpenQrMagic
                                )
                            }

                            if (groqConnectionStatus.isNotBlank()) {
                                Text(
                                    text = groqConnectionStatus,
                                    color = if (groqConnectionStatus.startsWith("✓")) ZuekoEmerald else ZuekoAmber,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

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

                // Parental PIN + JSON Backup
                item(key = "settings_pin_and_backup") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Control Parental (PIN de 4 dígitos) y Respaldo JSON", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = dynAccent)
                            Text(
                                text = if (settings.hasParentalPin) "Estado: PIN activo 🔒" else "Estado: Sin PIN configurado",
                                color = if (settings.hasParentalPin) ZuekoEmerald else ZuekoTextSecondary,
                                fontSize = 13.sp
                            )
                            GlassInput(
                                value = newPinInput,
                                onValueChange = { raw -> newPinInput = raw.filter { it.isDigit() }.take(4) },
                                label = "Nuevo PIN de 4 dígitos",
                                isPassword = true
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassButton(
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
                                    GlassButton(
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
                                subtitle = "Al abrir una película o episodio reproduce automáticamente la #1 Mejor URL anti-RAM elegida por la IA con aviso discreto (manteniendo el botón Fuentes para cambiar).",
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
                                fontSize = 14.5.sp
                            )
                            Text(
                                text = "Exporta e importa un único archivo zueko-backup.json con todas tus listas M3U personalizadas, addons de Stremio, favoritos y preferencias de interfaz/fondos.",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp
                            )

                            SettingsSwitchCard(
                                title = "Incluir API Key de Groq en zueko-backup.json",
                                subtitle = "Desmarcado por defecto por seguridad.",
                                checked = includeGroqKeyInBackup,
                                onToggle = { includeGroqKeyInBackup = !includeGroqKeyInBackup }
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassButton(
                                    text = "Exportar zueko-backup.json",
                                    accent = true,
                                    onClick = {
                                        runCatching { exportBackupLauncher.launch(com.zuekotv.app.data.backup.BackupManager.DEFAULT_BACKUP_FILENAME) }
                                            .onFailure { onOpenQrMagic() }
                                    }
                                )
                                GlassButton(
                                    text = "Importar zueko-backup.json",
                                    onClick = {
                                        runCatching { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }
                                            .onFailure { onOpenQrMagic() }
                                    }
                                )
                                GlassButton(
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

@Composable
private fun SettingsSwitchCard(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onToggle: () -> Unit
) {
    GlassFocusableCard(
        onClick = onToggle,
        shape = RoundedCornerShape(14.dp),
        focusScale = 1.015f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = ZuekoTextMuted,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = null
            )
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
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    val thumbReq = remember(wallpaper.resId, isTv) {
        ImageRequest.Builder(context)
            .data(wallpaper.resId)
            .size(360, 240)
            .allowHardware(!isTv)
            .memoryCacheKey("bundled_thumb_${wallpaper.name}")
            .crossfade(false)
            .build()
    }

    GlassFocusableCard(
        onClick = onClick,
        selected = selected,
        shape = RoundedCornerShape(14.dp),
        focusScale = 1.06f,
        modifier = modifier.aspectRatio(1.45f)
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
                        fontSize = 10.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (selected) "✓ ${wallpaper.label}" else wallpaper.label,
                    color = when {
                        selected -> ZuekoEmerald
                        isFocused -> dynAccent
                        else -> Color.White
                    },
                    fontWeight = if (selected || isFocused) FontWeight.ExtraBold else FontWeight.SemiBold,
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
                GlassFocusableCard(
                    onClick = onToggle,
                    shape = RoundedCornerShape(12.dp),
                    focusScale = 1.012f,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = addon.name,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (addon.description.isNotBlank()) {
                                Text(
                                    text = addon.description,
                                    color = ZuekoTextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                    AddonResourceBadge("Requiere Configurar", ZuekoRose)
                                } else if (addon.supportsConfigure) {
                                    AddonResourceBadge("Configurable", dynAccent)
                                }
                                if (detectedPrefixes.isNotEmpty()) {
                                    AddonResourceBadge("ID: ${detectedPrefixes.take(3).joinToString(",")}", ZuekoSky)
                                }
                            }
                        }
                        Switch(
                            checked = addon.isEnabled,
                            onCheckedChange = null
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GlassIconButton(
                        icon = ZuekoIcons.ArrowUp,
                        contentDescription = "Subir orden",
                        tint = if (canMoveUp) Color.White else ZuekoTextMuted.copy(alpha = 0.35f),
                        buttonSize = 32.dp,
                        iconSize = 16.dp,
                        onClick = { if (canMoveUp) onMoveUp() }
                    )
                    GlassIconButton(
                        icon = ZuekoIcons.ArrowDown,
                        contentDescription = "Bajar orden",
                        tint = if (canMoveDown) Color.White else ZuekoTextMuted.copy(alpha = 0.35f),
                        buttonSize = 32.dp,
                        iconSize = 16.dp,
                        onClick = { if (canMoveDown) onMoveDown() }
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlassButton(
                    text = "Configurar",
                    icon = ZuekoIcons.TuneConfig,
                    accent = addon.supportsConfigure || addon.configurationRequired,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                    onClick = onConfigure
                )
                if (addon.supportsCatalog && catalogCount > 0) {
                    GlassButton(
                        text = "Abrir Casilla",
                        icon = ZuekoIcons.AddonPuzzle,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                        onClick = onOpenHub
                    )
                }
                GlassButton(
                    text = if (isTesting) "Probando..." else "Probar / Recargar",
                    icon = Icons.Default.Refresh,
                    enabled = !isTesting,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                    onClick = onTestReload
                )
                GlassButton(
                    text = "Eliminar",
                    icon = Icons.Default.Delete,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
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
                            fontWeight = FontWeight.Bold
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
                            fontSize = 11.sp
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
                            GlassButton(
                                text = "Explicar con IA",
                                icon = ZuekoIcons.Sparkles,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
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
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
