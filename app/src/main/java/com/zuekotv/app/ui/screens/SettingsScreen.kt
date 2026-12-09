package com.zuekotv.app.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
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
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.model.AddonDiagnosticResult
import com.zuekotv.app.data.model.BufferProfile
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.DeviceUiMode
import com.zuekotv.app.data.model.PreferredAudioLang
import com.zuekotv.app.data.model.PreferredSubtitleLang
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.model.RandomWallpaperInterval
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
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material3.CircularProgressIndicator
import com.zuekotv.app.data.model.AddonQuickPingState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettingsState,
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
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val isTv = LocalIsTvDevice.current
    val dynAccent = LocalDynamicAccentColor.current
    val config = LocalConfiguration.current
    val gridColumns = if (isTv || config.screenWidthDp >= 700) 5 else 3
    val listState = rememberLazyListState()
    val addonQrFocusRequester = remember { FocusRequester() }

    var includeGroqKeyInBackup by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshTorrentCacheSize()
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) onImportGalleryWallpaper(uri)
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
            listState.animateScrollToItem(2)
            delay(120L)
            if (isTv) {
                runCatching { addonQrFocusRequester.requestFocus() }
            }
        }
    }

    val customWallpaperFile = remember(settings.customWallpaperPath, settings.wallpaperTimestamp) {
        settings.customWallpaperPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }

    val bundledRows = remember(gridColumns) {
        BundledWallpaper.entries.chunked(gridColumns)
    }

    val torrentCacheMbText = remember(torrentCacheBytes) {
        val mb = torrentCacheBytes.toDouble() / (1024.0 * 1024.0)
        String.format(Locale.US, "%.1f MB", mb)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "settings_header") {
            Text("Ajustes", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(
                "Complementos (Addons) Directos HTTP, Reproductor PRO, Inteligencia Artificial Groq + Whisper, Estilo Cyber-Orbital y Acerca de",
                fontSize = 12.sp,
                color = ZuekoTextSecondary
            )
        }

        // 0. Interfaz: Modo de dispositivo (Celular / TV) + Modo "Solo Cine y Series"
        item(key = "settings_interface") {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Interfaz (Celular / TV y Modo Solo Cine y Series)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = dynAccent
                    )
                    Text(
                        text = "Cambia en cualquier momento entre interfaz táctil con Dock flotante (Celular / Tablet) o Rail Orbital lateral con foco neón (Android TV / Google TV).",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp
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
                            text = "Televisor (Google TV / TV Box)",
                            icon = ZuekoIcons.LiveTv,
                            accent = isTv,
                            onClick = { onSelectDeviceUiMode(DeviceUiMode.TV) }
                        )
                    }

                    SettingsSwitchCard(
                        title = "Solo Cine y Series (ocultar TV en Vivo)",
                        subtitle = "Oculta la pestaña y accesos de TV en Vivo si solo usas Películas y Series VOD",
                        checked = settings.cineOnlyMode,
                        onToggle = { onToggleCineOnlyMode(!settings.cineOnlyMode) }
                    )
                }
            }
        }

        // 1. Complementos (Addons) Stremio Direct HTTP Engine (Paste from clipboard + Instant Connection Ping + Order/Configure)
        item(key = "settings_addons") {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Complementos (Addons)",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = dynAccent
                        )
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
                        text = "Integra manifiestos Stremio (manifest.json como NoTorrent, LAT-ADD, Muvibox, OmniCatalogs, Pluto TV) con validación instantánea, filas en Inicio y prioridad automática de flujos directos HTTP/HTTPS.",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp
                    )

                    GlassInput(
                        value = addonUrlInput,
                        onValueChange = { addonUrlInput = it },
                        label = "URL del Complemento (https://.../manifest.json o stremio://...)"
                    )

                    // Instant Connection Validation Banner (Green/Red Check + Response Time in ms)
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
                                CircularProgressIndicator(color = ZuekoSky, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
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
                        title = "Solo enlaces directos HTTP/HTTPS (filtrar torrents puros)",
                        subtitle = "Oculta automáticamente torrents infoHash puros y prioriza servidores directos MP4, MKV y HLS/M3U8 listos para reproducir al instante",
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
                                text = "Aún no tienes complementos instalados. Pega un enlace manifest.json arriba para integrar sus catálogos y fuentes directas en Inicio.",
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
                        text = "Sin clave usa Cinemeta gratis por defecto. Si agregas tu TMDB API Key gratuita (v3), muestra títulos, portadas y sinopsis en español latino.",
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

        // 2. Reproductor, Idiomas Preferidos, Búfer Google TV y Motor Torrent Integrado
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Reproductor, Idiomas Automáticos, Búfer y Motor Torrent",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = dynAccent
                    )

                    // Preferred Audio Language
                    Text(
                        text = "Audio preferido (aplicado automáticamente al iniciar reproducción):",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreferredAudioLang.entries.forEach { lang ->
                            GlassFilterChip(
                                label = lang.label,
                                selected = settings.preferredAudioLang == lang,
                                onClick = { onSelectPreferredAudioLang(lang) }
                            )
                        }
                    }

                    // Preferred Subtitles Language
                    Text(
                        text = "Subtítulos preferidos:",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreferredSubtitleLang.entries.forEach { subLang ->
                            GlassFilterChip(
                                label = subLang.label,
                                selected = settings.preferredSubtitleLang == subLang,
                                onClick = { onSelectPreferredSubtitleLang(subLang) }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.12f))
                    )

                    Text(
                        text = "Búfer de reproducción ExoPlayer:",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                        text = "Activo: min ${activeBuf.minBufferMs / 1000}s • máx ${activeBuf.maxBufferMs / 1000}s • arranque ${activeBuf.bufferForPlaybackMs}ms",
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
                        text = "Motor Torrent integrado (P2P secuencial + Protector < 500 MB)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Usa exclusivamente cacheDir/torrent_stream/, verifica el espacio libre antes de iniciar y limpia los temporales al cerrar el reproductor.",
                        color = ZuekoTextSecondary,
                        fontSize = 12.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            40 to "40 peers (TV poca RAM)",
                            50 to "50 peers (Equilibrado)",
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
                        text = "Limpiar caché de torrents ahora ($torrentCacheMbText)",
                        icon = Icons.Default.Delete,
                        onClick = onClearTorrentCacheNow
                    )
                }
            }
        }

        // 3. Inteligencia Artificial (Groq + Dictado por Voz Whisper)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Inteligencia Artificial (Groq + Dictado por Voz Whisper)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = dynAccent
                    )
                    Text(
                        text = "Opcional: toda la app funciona al 100% sin API Key. Si activas tu clave gratuita de Groq (gsk_...), habilitas dictado por voz Whisper, búsqueda conversacional, traducción automática de sinopsis/subtítulos y asistente de fuentes.",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp
                    )

                    SettingsSwitchCard(
                        title = "Activar IA Groq",
                        subtitle = if (settings.isGroqReady) "IA lista y activa en todo el sistema" else "Ingresa tu API Key abajo o envíala desde QR Celular",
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GroqAiService.AVAILABLE_CHAT_MODELS.forEach { (modelId, modelLabel) ->
                            GlassFilterChip(
                                label = modelLabel,
                                selected = groqModelInput == modelId,
                                onClick = { groqModelInput = modelId }
                            )
                        }
                    }
                    Text(
                        text = "openai/gpt-oss-120b: calidad (búsqueda inteligente, recomendaciones y asistente de fuentes) • openai/gpt-oss-20b: máxima velocidad (traducción automática de sinopsis, subtítulos y respuestas rápidas) • Respaldo automático vía /models ante HTTP 404.",
                        color = ZuekoTextMuted,
                        fontSize = 11.sp
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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

                    Text(
                        text = "Funciones inteligentes individuales:",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )

                    SettingsSwitchCard(
                        title = "Dictado por voz con Groq Whisper (whisper-large-v3-turbo)",
                        subtitle = "Transcribe tus búsquedas habladas en español con alta precisión (usa reconocimiento Android si está desactivado)",
                        checked = settings.groqVoiceWhisperEnabled,
                        onToggle = { onUpdateGroqFeatureFlags(!settings.groqVoiceWhisperEnabled, null, null, null) }
                    )
                    SettingsSwitchCard(
                        title = "Traducción automática de sinopsis en inglés",
                        subtitle = "Traduce al instante al español latino y guarda en caché local para no repetir llamadas",
                        checked = settings.groqAutoTranslateSynopsis,
                        onToggle = { onUpdateGroqFeatureFlags(null, !settings.groqAutoTranslateSynopsis, null, null) }
                    )
                    SettingsSwitchCard(
                        title = "Búsqueda inteligente conversacional",
                        subtitle = "Permite buscar describiendo tramas o estados de ánimo ('Preguntar a IA')",
                        checked = settings.groqSmartSearchEnabled,
                        onToggle = { onUpdateGroqFeatureFlags(null, null, !settings.groqSmartSearchEnabled, null) }
                    )
                    SettingsSwitchCard(
                        title = "Asistente de fuentes para Google TV",
                        subtitle = "Analiza RAM, códecs, seeds y peso para señalar la fuente más fluida",
                        checked = settings.groqStreamAssistantEnabled,
                        onToggle = { onUpdateGroqFeatureFlags(null, null, null, !settings.groqStreamAssistantEnabled) }
                    )
                }
            }
        }

        // 4. Estilo Visual Liquid Glass + Fondo Aleatorio + Color Ambiental Dinámico + 30 Fondos Integrados
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Estilo Visual 'Liquid Glass' y Galería de ${BundledWallpaper.entries.size} Fondos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = dynAccent
                    )

                    SettingsSwitchCard(
                        title = "Color ambiental dinámico (Liquid Glass Palette)",
                        subtitle = "Extrae suavemente el acento dominante del fondo activo y del póster para iluminar bordes, botones y foco del control remoto",
                        checked = settings.dynamicAccentEnabled,
                        onToggle = { onToggleDynamicAccent(!settings.dynamicAccentEnabled) }
                    )

                    SettingsSwitchCard(
                        title = "Fondo aleatorio automático",
                        subtitle = "Rota sin repetir entre los ${BundledWallpaper.entries.size} fondos integrados (y tu imagen personalizada) con transición Crossfade suave. Se pausa solo al reproducir video.",
                        checked = settings.randomWallpaperEnabled,
                        onToggle = { onToggleRandomWallpaper(!settings.randomWallpaperEnabled) }
                    )

                    if (settings.randomWallpaperEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Frecuencia de rotación:",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RandomWallpaperInterval.entries.forEach { interval ->
                                    GlassFilterChip(
                                        label = interval.label,
                                        selected = settings.randomWallpaperInterval == interval,
                                        onClick = { onSelectRandomWallpaperInterval(interval) }
                                    )
                                }
                                GlassButton(
                                    text = "Cambiar ahora",
                                    icon = Icons.Default.Refresh,
                                    accent = true,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    onClick = onRotateRandomWallpaperNow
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
                            text = "Galería de Fondos Incluidos (${BundledWallpaper.entries.size} fondos — elige con OK o toque para fijar):",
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
                                    val isSelected = settings.presetWallpaper == PresetWallpaper.BUNDLED_IMAGE &&
                                        settings.bundledWallpaper == item

                                    BundledWallpaperThumbnail(
                                        wallpaper = item,
                                        selected = isSelected,
                                        onClick = { onSelectBundledWallpaper(item) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(gridColumns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Elegir imagen de la Galería",
                            accent = settings.presetWallpaper == PresetWallpaper.CUSTOM_IMAGE,
                            onClick = {
                                runCatching { galleryLauncher.launch("image/*") }
                                    .onFailure {
                                        onShowToast("Este TV no incluye Galería; elige uno de los ${BundledWallpaper.entries.size} fondos integrados o usa 'Enviar por QR'")
                                    }
                            }
                        )
                        GlassButton(
                            text = "Enviar fondo desde Celular (QR)",
                            icon = ZuekoIcons.QrCode,
                            onClick = onOpenQrMagic
                        )
                    }

                    if (customWallpaperFile != null) {
                        val previewRequest = remember(customWallpaperFile.absolutePath, settings.wallpaperTimestamp) {
                            ImageRequest.Builder(context)
                                .data(customWallpaperFile)
                                .memoryCacheKey("thumb_${settings.wallpaperTimestamp}")
                                .diskCacheKey("thumb_${settings.wallpaperTimestamp}")
                                .crossfade(false)
                                .build()
                        }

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
                                    model = previewRequest,
                                    contentDescription = "Vista previa del fondo personalizado",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, dynAccent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (settings.presetWallpaper == PresetWallpaper.CUSTOM_IMAGE) {
                                            "Imagen personalizada activa"
                                        } else {
                                            "Imagen personalizada guardada"
                                        },
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    if (settings.presetWallpaper != PresetWallpaper.CUSTOM_IMAGE) {
                                        Spacer(Modifier.height(4.dp))
                                        GlassButton(
                                            text = "Fijar imagen",
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                            onClick = { onSelectPresetWallpaper(PresetWallpaper.CUSTOM_IMAGE) }
                                        )
                                    }
                                }
                                GlassButton(
                                    text = "Quitar",
                                    icon = Icons.Default.Delete,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    onClick = onRemoveCustomWallpaper
                                )
                            }
                        }
                    }

                    GlassTvSlider(
                        label = "Desenfoque del Fondo (0% = nítido)",
                        valueText = "${(settings.backgroundBlur * 100).roundToInt()}%",
                        value = settings.backgroundBlur,
                        valueRange = 0.0f..1.0f,
                        onValueChange = onUpdateBackgroundBlur,
                        stepsCount = 25,
                        formatValue = { "${(it * 100).roundToInt()}%" }
                    )

                    GlassTvSlider(
                        label = "Oscurecimiento del Fondo",
                        valueText = "${(settings.backgroundDim * 100).roundToInt()}%",
                        value = settings.backgroundDim,
                        valueRange = 0.05f..0.94f,
                        onValueChange = onUpdateBackgroundDim,
                        stepsCount = 25,
                        formatValue = { "${(it * 100).roundToInt()}%" }
                    )

                    GlassTvSlider(
                        label = "Opacidad del Cristal",
                        valueText = "${(settings.glassOpacity * 100).roundToInt()}%",
                        value = settings.glassOpacity,
                        valueRange = 0.06f..0.55f,
                        onValueChange = onUpdateGlassOpacity,
                        stepsCount = 25,
                        formatValue = { "${(it * 100).roundToInt()}%" }
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SettingsSwitchCard(
                            title = "Desenfoque RenderEffect en modales clave (Android 12+)",
                            subtitle = "Desactívalo en TV Boxes básicos para mantener 60 FPS clavados",
                            checked = settings.enableRealBlurAndroid12,
                            onToggle = { onToggleRealBlur12(!settings.enableRealBlurAndroid12) }
                        )
                    }
                }
            }
        }

        // 5. Control Parental (PIN de 4 dígitos)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Control Parental (PIN de 4 dígitos)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = dynAccent)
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
                }
            }
        }

        // 6. Exportar / Importar Configuración (.json + Checkbox opcional API Key Groq)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Exportar / Importar Configuración (.json)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = dynAccent)
                    Text(
                        "Respalda o restaura tus listas M3U, add-ons VOD (y su orden), Mi Lista, idiomas preferidos, preferencias de IA y estilo Liquid Glass.",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp
                    )
                    SettingsSwitchCard(
                        title = "Incluir API Key de Groq al exportar .json",
                        subtitle = "Desmarcado por defecto por seguridad. Actívalo solo si quieres migrar tu clave a otro dispositivo tuyo.",
                        checked = includeGroqKeyInBackup,
                        onToggle = { includeGroqKeyInBackup = !includeGroqKeyInBackup }
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Exportar configuración (.json)",
                            accent = true,
                            onClick = {
                                runCatching { exportBackupLauncher.launch("zueko-tv-config.json") }
                                    .onFailure { onShowToast("Usa 'Restaurar / Descargar con QR Celular' en este TV") }
                            }
                        )
                        GlassButton(
                            text = "Importar configuración (.json)",
                            onClick = {
                                runCatching { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }
                                    .onFailure { onShowToast("Usa 'Restaurar / Descargar con QR Celular' en este TV") }
                            }
                        )
                        GlassButton(
                            text = "Restaurar / Descargar con QR Celular",
                            icon = ZuekoIcons.QrCode,
                            onClick = onOpenQrMagic
                        )
                    }
                }
            }
        }

        // 7. Acerca de ZUEKO TV & Buscar Actualización (GitHub Releases)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Acerca de ZUEKO TV", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = dynAccent)
                    Text(
                        text = "Versión instalada: v${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE}) • Repositorio oficial: condechamu-lgtm/zueko-tv",
                        color = ZuekoSky,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Reproductor IPTV M3U/M3U8, Motor Universal de Add-ons VOD, Streaming P2P Secuencial y Asistente Groq + Whisper con interfaz Liquid Glass para Celular y Google TV.",
                        color = ZuekoTextSecondary,
                        fontSize = 12.sp
                    )
                    SettingsSwitchCard(
                        title = "Comprobar actualizaciones automáticamente al iniciar",
                        subtitle = null,
                        checked = settings.autoCheckUpdates,
                        onToggle = { onToggleAutoCheckUpdates(!settings.autoCheckUpdates) }
                    )
                    GlassButton(
                        text = if (isCheckingUpdate) "Consultando GitHub Releases..." else "Buscar actualización",
                        icon = Icons.Default.Refresh,
                        accent = true,
                        enabled = !isCheckingUpdate,
                        onClick = onCheckUpdatesNow
                    )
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dynAccent = LocalDynamicAccentColor.current
    val thumbReq = remember(wallpaper.resId) {
        ImageRequest.Builder(context)
            .data(wallpaper.resId)
            .size(360, 240)
            .memoryCacheKey("bundled_thumb_${wallpaper.name}")
            .crossfade(false)
            .build()
    }

    GlassFocusableCard(
        onClick = onClick,
        selected = selected,
        shape = RoundedCornerShape(14.dp),
        focusScale = 1.07f,
        modifier = modifier.aspectRatio(1.45f)
    ) { isFocused ->
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = thumbReq,
                contentDescription = wallpaper.label,
                contentScale = ContentScale.Crop,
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
                        text = if (selected) "✓ Activo" else "OK",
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

            // Action Buttons Row: Configurar | Abrir Casilla | Probar / Recargar | Eliminar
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
