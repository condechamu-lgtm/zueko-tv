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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.DeviceUiMode
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.GlassTvSlider
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettingsState,
    isCheckingUpdate: Boolean,
    onSelectDeviceUiMode: (DeviceUiMode) -> Unit,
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
    val config = LocalConfiguration.current
    val gridColumns = if (isTv || config.screenWidthDp >= 700) 5 else 3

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

    var newPinInput by remember { mutableStateOf("") }
    var groqKeyInput by remember(settings.groqApiKey) { mutableStateOf(settings.groqApiKey) }
    var groqModelInput by remember(settings.groqModel) { mutableStateOf(settings.groqModel) }

    val customWallpaperFile = remember(settings.customWallpaperPath, settings.wallpaperTimestamp) {
        settings.customWallpaperPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }

    val bundledRows = remember(gridColumns) {
        BundledWallpaper.entries.chunked(gridColumns)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text("Ajustes", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(
                "Personaliza Modo de interfaz (Celular / TV), Liquid Glass, galería de fondos incluidos, Control Parental, Respaldo .json, Groq AI y Actualizador",
                fontSize = 12.sp,
                color = ZuekoTextSecondary
            )
        }

        // 0. Modo de interfaz (Celular / TV)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Modo de interfaz (Celular / TV)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = ZuekoCyan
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
                }
            }
        }

        // 1. Estilo Visual Liquid Glass + Galería de Fondos Integrados + Sliders con D-Pad
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "1. Estilo Visual 'Liquid Glass' y Fondos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = ZuekoCyan
                    )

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
                                selected = settings.presetWallpaper == preset,
                                onClick = { onSelectPresetWallpaper(preset) }
                            )
                        }
                    }

                    // Integrated WebP Wallpaper Gallery (15 Bundled Wallpapers — D-Pad & Touch Ready)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Galería de Fondos Incluidos (elige con OK o un toque):",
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
                                        onShowToast("Este TV no incluye Galería; elige un fondo integrado arriba o usa 'Enviar por QR'")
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
                                        .border(1.dp, ZuekoCyan.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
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
                                            text = "Usar imagen",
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
                        GlassFocusableCard(
                            onClick = { onToggleRealBlur12(!settings.enableRealBlurAndroid12) },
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
                                    Text("Desenfoque RenderEffect en modales clave (Android 12+)", color = Color.White, fontSize = 14.sp)
                                    Text("Desactívalo en TV Boxes básicos para mantener 60 FPS clavados", color = ZuekoTextMuted, fontSize = 12.sp)
                                }
                                Switch(
                                    checked = settings.enableRealBlurAndroid12,
                                    onCheckedChange = null
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Parental Control (4-digit PIN)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Control Parental (PIN de 4 dígitos)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZuekoCyan)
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

        // 3. 1-File JSON Backup & Restore
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3. Copia de Seguridad en 1 Archivo (.json)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZuekoCyan)
                    Text(
                        "Guarda o restaura todas tus listas M3U / M3U8, favoritos, historial 'Seguir viendo' y diseño Liquid Glass.",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Exportar Respaldo .json",
                            accent = true,
                            onClick = {
                                runCatching { exportBackupLauncher.launch("zueko-tv-backup.json") }
                                    .onFailure { onShowToast("No se encontró gestor de archivos en este dispositivo") }
                            }
                        )
                        GlassButton(
                            text = "Importar Respaldo .json",
                            onClick = {
                                runCatching { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }
                                    .onFailure { onShowToast("No se encontró gestor de archivos en este dispositivo") }
                            }
                        )
                    }
                }
            }
        }

        // 4. Optional Groq AI
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("4. Groq AI Opcional ('¿Qué veo hoy?' + Sinopsis en Español)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZuekoCyan)
                    Text(
                        "Tu API Key (gsk_...) se guarda únicamente en este dispositivo. Usa openai/gpt-oss-120b con respaldo automático a openai/gpt-oss-20b y detección dinámica de modelos activos.",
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
                    Text("5. Actualizador Integrado (GitHub Releases)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZuekoCyan)
                    Text(
                        "Versión instalada: v${BuildConfig.VERSION_NAME} • Repositorio: condechamu-lgtm/zueko-tv",
                        color = ZuekoSky,
                        fontSize = 13.sp
                    )
                    GlassFocusableCard(
                        onClick = { onToggleAutoCheckUpdates(!settings.autoCheckUpdates) },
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
                            Text(
                                text = "Comprobar actualizaciones automáticamente al iniciar",
                                color = Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = settings.autoCheckUpdates,
                                onCheckedChange = null
                            )
                        }
                    }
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
private fun BundledWallpaperThumbnail(
    wallpaper: BundledWallpaper,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
                            else ZuekoCyan.copy(alpha = 0.92f)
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
                        isFocused -> ZuekoCyan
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
