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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettingsState,
    vodAddons: List<VodAddonEntity>,
    addonDiagnostics: Map<Long, AddonDiagnosticResult>,
    testingAddonId: Long?,
    isInstallingAddon: Boolean,
    focusVodAddonsTrigger: Int,
    torrentCacheBytes: Long,
    isCheckingUpdate: Boolean,
    onSelectDeviceUiMode: (DeviceUiMode) -> Unit,
    onToggleCineOnlyMode: (Boolean) -> Unit,
    onSelectBufferProfile: (BufferProfile) -> Unit,
    onSelectTorrentMaxPeers: (Int) -> Unit,
    onClearTorrentCacheNow: () -> Unit,
    onRefreshTorrentCacheSize: () -> Unit,
    onInstallVodAddon: (String) -> Unit,
    onToggleVodAddon: (Long, Boolean) -> Unit,
    onDeleteVodAddon: (Long) -> Unit,
    onTestVodAddon: (VodAddonEntity) -> Unit,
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
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onSaveGroqSettings: (String, String) -> Unit,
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
        if (uri != null) onExportBackup(uri)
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
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text("Ajustes", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(
                "Interfaz, Extensiones VOD, Motor Torrent P2P, Galería de ${BundledWallpaper.entries.size} Fondos + Fondo Aleatorio, Liquid Glass Dinámico y Respaldo JSON",
                fontSize = 12.sp,
                color = ZuekoTextSecondary
            )
        }

        // 0. Interfaz: Modo de dispositivo (Celular / TV) + Modo "Solo Cine y Series"
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Interfaz (Celular / TV y Modo Solo Cine y Series)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = dynAccent
                    )
                    Text(
                        text = "Cambia en cualquier momento entre interfaz táctil adaptable (Celular / Tablet) o modo horizontal fijo con barra lateral y foco D-Pad (Televisor / Google TV).",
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

        // 0B. Extensiones VOD (Add-ons HTTP/JSON + Diagnóstico + Ocultar Catálogo Base + TMDB)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Extensiones VOD (Add-ons) y Catálogos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = dynAccent
                    )
                    Text(
                        text = "Instala cualquier add-on compatible con protocolo abierto HTTP/JSON pegando su enlace manifest.json (https:// o stremio://) o envíalo desde tu celular con QR Celular.",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp
                    )

                    GlassInput(
                        value = addonUrlInput,
                        onValueChange = { addonUrlInput = it },
                        label = "URL del Add-on VOD (https://.../manifest.json o stremio://...)"
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassButton(
                            text = if (isInstallingAddon) "Validando manifest.json..." else "Instalar Add-on",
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
                            text = "Enviar Add-on con QR Celular",
                            icon = ZuekoIcons.QrCode,
                            onClick = onOpenQrMagic,
                            modifier = Modifier.focusRequester(addonQrFocusRequester)
                        )
                    }

                    SettingsSwitchCard(
                        title = "Ocultar catálogo base (Cinemeta / TMDB)",
                        subtitle = "Muestra en Películas y Series únicamente las filas de tus Add-ons instalados",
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
                                text = "Aún no tienes add-ons instalados. Instala un add-on de catálogos, streams o subtítulos arriba (los enlaces directos y torrents magnet/infoHash se reproducen nativamente).",
                                color = ZuekoTextMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Add-ons instalados (${vodAddons.size}):",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            vodAddons.forEach { addon ->
                                VodAddonItemRow(
                                    addon = addon,
                                    diagnostic = addonDiagnostics[addon.id],
                                    isTesting = testingAddonId == addon.id,
                                    onToggle = { onToggleVodAddon(addon.id, !addon.isEnabled) },
                                    onTestReload = { onTestVodAddon(addon) },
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
                        text = "Sin clave usa Cinemeta gratis por defecto. Si agregas tu TMDB API Key gratuita (v3), ZUEKO TV muestra títulos, portadas, tráilers y sinopsis en español latino cruzando el imdb_id automáticamente.",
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

        // 0C. Reproductor, Búfer Google TV y Motor Torrent Integrado
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Reproductor, Búfer y Motor Torrent Integrado",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = dynAccent
                    )
                    Text(
                        text = "Búfer de reproducción ExoPlayer (SurfaceView directo, liberación de RAM de portadas y fallback de decodificador):",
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
                        text = "Activo: min ${activeBuf.minBufferMs / 1000}s • máx ${activeBuf.maxBufferMs / 1000}s • arranque ${activeBuf.bufferForPlaybackMs}ms • tras corte ${activeBuf.bufferForPlaybackAfterRebufferMs}ms",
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
                        text = "Motor Torrent integrado (P2P secuencial en caché temporal)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Usa exclusivamente cacheDir/torrent_stream/ y borra los temporales automáticamente al cerrar el reproductor o cambiar de video para proteger el almacenamiento de tu Google TV.",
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassButton(
                            text = "Limpiar caché de torrents ahora ($torrentCacheMbText)",
                            icon = Icons.Default.Delete,
                            onClick = onClearTorrentCacheNow
                        )
                    }
                }
            }
        }

        // 1. Estilo Visual Liquid Glass + Fondo Aleatorio + Color Ambiental Dinámico + 30 Fondos Integrados
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "1. Estilo Visual 'Liquid Glass' y Galería de ${BundledWallpaper.entries.size} Fondos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = dynAccent
                    )

                    // Dynamic Liquid Glass Accent (AndroidX Palette)
                    SettingsSwitchCard(
                        title = "Color ambiental dinámico (Liquid Glass Palette)",
                        subtitle = "Extrae suavemente el acento dominante del fondo activo y del póster para iluminar bordes, botones y foco del control remoto",
                        checked = settings.dynamicAccentEnabled,
                        onToggle = { onToggleDynamicAccent(!settings.dynamicAccentEnabled) }
                    )

                    // Random Wallpaper Mode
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

                    // Integrated WebP Wallpaper Gallery (30 Bundled Wallpapers — D-Pad & Touch Ready)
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

                    // Phone Gallery + QR Magic Wallpaper Upload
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

                    // Active Custom Wallpaper Thumbnail Preview & Remove Button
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

                    // D-Pad Left/Right & Touch Sliders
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

        // 2. Parental Control (4-digit PIN)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Control Parental (PIN de 4 dígitos)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = dynAccent)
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

        // 3. Exportar / Importar Configuración (JSON + QR Celular)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3. Exportar / Importar Configuración (.json)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = dynAccent)
                    Text(
                        "Respalda o restaura tus listas M3U, add-ons VOD, Mi Lista, modo Celular/TV, fondos aleatorios y preferencias visuales (también disponible vía QR Celular para Google TV).",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp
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

        // 4. Optional Groq AI
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("4. Groq AI Opcional ('¿Qué veo hoy?' + Sinopsis en Español)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = dynAccent)
                    Text(
                        "Tu API Key (gsk_...) se guarda únicamente en este dispositivo. Usa openai/gpt-oss-120b con respaldo automático a openai/gpt-oss-20b.",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp
                    )
                    GlassInput(
                        value = groqKeyInput,
                        onValueChange = { groqKeyInput = it },
                        label = "Groq API Key (gsk_...)",
                        isPassword = true
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            GroqAiService.PRIMARY_MODEL,
                            GroqAiService.FALLBACK_MODEL
                        ).forEach { mdl ->
                            GlassFilterChip(
                                label = mdl,
                                selected = groqModelInput == mdl,
                                onClick = { groqModelInput = mdl }
                            )
                        }
                    }
                    GlassButton(
                        text = "Guardar Clave Groq AI",
                        icon = ZuekoIcons.Sparkles,
                        accent = true,
                        onClick = { onSaveGroqSettings(groqKeyInput, groqModelInput) }
                    )
                }
            }
        }

        // 5. Integrated GitHub Releases Auto-Updater
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("5. Actualizador Integrado (GitHub Releases)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = dynAccent)
                    Text(
                        "Versión instalada: v${BuildConfig.VERSION_NAME} • Repositorio: condechamu-lgtm/zueko-tv",
                        color = ZuekoSky,
                        fontSize = 13.sp
                    )
                    SettingsSwitchCard(
                        title = "Comprobar actualizaciones automáticamente al iniciar",
                        subtitle = null,
                        checked = settings.autoCheckUpdates,
                        onToggle = { onToggleAutoCheckUpdates(!settings.autoCheckUpdates) }
                    )
                    GlassButton(
                        text = if (isCheckingUpdate) "Consultando GitHub..." else "Buscar actualización ahora",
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
    diagnostic: AddonDiagnosticResult?,
    isTesting: Boolean,
    onToggle: () -> Unit,
    onTestReload: () -> Unit,
    onDelete: () -> Unit
) {
    val catalogCount = remember(addon.catalogSpecsJson) {
        VodCatalogAddonEngine.countBrowseableCatalogs(addon)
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
                                if (addon.supportsStream) {
                                    AddonResourceBadge("Fuentes", ZuekoEmerald)
                                }
                                if (addon.supportsSubtitles) {
                                    AddonResourceBadge("Subtítulos", ZuekoAmber)
                                }
                            }
                        }
                        Switch(
                            checked = addon.isEnabled,
                            onCheckedChange = null
                        )
                    }
                }

                GlassButton(
                    text = if (isTesting) "Probando..." else "Probar / Recargar",
                    icon = Icons.Default.Refresh,
                    enabled = !isTesting,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp),
                    onClick = onTestReload
                )

                GlassIconButton(
                    icon = Icons.Default.Delete,
                    contentDescription = "Eliminar add-on",
                    tint = ZuekoRose,
                    onClick = onDelete
                )
            }

            if (diagnostic != null) {
                Text(
                    text = diagnostic.summary,
                    color = if (diagnostic.isOk) ZuekoEmerald else ZuekoAmber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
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
