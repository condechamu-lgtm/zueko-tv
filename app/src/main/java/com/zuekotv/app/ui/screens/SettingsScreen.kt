package com.zuekotv.app.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.BuildConfig
import com.zuekotv.app.data.local.CategoryPrefEntity
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettingsState,
    liveRawCategories: List<String>,
    movieRawCategories: List<String>,
    seriesRawCategories: List<String>,
    categoryPrefs: List<CategoryPrefEntity>,
    isCheckingUpdate: Boolean,
    onUpdateGlassOpacity: (Float) -> Unit,
    onUpdateBackgroundDim: (Float) -> Unit,
    onSelectPresetWallpaper: (PresetWallpaper) -> Unit,
    onImportGalleryWallpaper: (Uri) -> Unit,
    onOpenQrMagic: () -> Unit,
    onToggleRealBlur12: (Boolean) -> Unit,
    onUpdateCategoryPref: (MediaType, String, Boolean, Int, Boolean) -> Unit,
    onRequirePinBeforeAction: (() -> Unit) -> Unit,
    onSaveParentalPin: (String) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onSaveGroqSettings: (String, String) -> Unit,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onCheckUpdatesNow: () -> Unit
) {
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

    var catManageType by remember { mutableStateOf(MediaType.LIVE) }
    var newPinInput by remember { mutableStateOf("") }
    var groqKeyInput by remember(settings.groqApiKey) { mutableStateOf(settings.groqApiKey) }
    var groqModelInput by remember(settings.groqModel) { mutableStateOf(settings.groqModel) }

    val activeCategoriesForManager = when (catManageType) {
        MediaType.LIVE -> liveRawCategories
        MediaType.MOVIE -> movieRawCategories
        MediaType.SERIES -> seriesRawCategories
    }
    val prefMap = remember(categoryPrefs, catManageType) {
        categoryPrefs.filter { it.mediaType == catManageType }.associateBy { it.categoryName }
    }
    val sortedManagedCategories = remember(activeCategoriesForManager, prefMap) {
        activeCategoriesForManager.sortedWith(
            compareBy<String> { prefMap[it]?.sortOrder ?: 500 }.thenBy { it }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text("Ajustes", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(
                "Personaliza Liquid Glass, fondo 60 FPS, categorías, Control Parental, Respaldo .json, Groq AI y Actualizador",
                fontSize = 12.sp,
                color = ZuekoTextSecondary
            )
        }

        // 1. Liquid Glass & Customizable Wallpaper
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("1. Estilo Visual 'Liquid Glass' y Fondo Personalizable", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZuekoCyan)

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

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Elegir imagen de la Galería",
                            accent = settings.presetWallpaper == PresetWallpaper.CUSTOM_IMAGE,
                            onClick = { galleryLauncher.launch("image/*") }
                        )
                        GlassButton(
                            text = "Enviar fondo desde Celular (QR)",
                            icon = ZuekoIcons.QrCode,
                            onClick = onOpenQrMagic
                        )
                    }

                    Text(
                        text = "Opacidad del Cristal: ${(settings.glassOpacity * 100).roundToInt()}%",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Slider(
                        value = settings.glassOpacity,
                        onValueChange = onUpdateGlassOpacity,
                        valueRange = 0.06f..0.55f,
                        colors = SliderDefaults.colors(thumbColor = ZuekoCyan, activeTrackColor = ZuekoSky)
                    )

                    Text(
                        text = "Oscurecimiento del Fondo: ${(settings.backgroundDim * 100).roundToInt()}%",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Slider(
                        value = settings.backgroundDim,
                        onValueChange = onUpdateBackgroundDim,
                        valueRange = 0.15f..0.94f,
                        colors = SliderDefaults.colors(thumbColor = ZuekoCyan, activeTrackColor = ZuekoSky)
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Desenfoque RenderEffect en paneles clave (Android 12+)", color = Color.White, fontSize = 14.sp)
                                Text("Desactívalo en TV Boxes básicos para mantener 60 FPS clavados", color = ZuekoTextMuted, fontSize = 12.sp)
                            }
                            Switch(
                                checked = settings.enableRealBlurAndroid12,
                                onCheckedChange = onToggleRealBlur12
                            )
                        }
                    }
                }
            }
        }

        // 2. Category Visibility, Reordering & Per-Category Lock
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Gestor de Categorías (Ocultar, Reordenar y Bloquear)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZuekoCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MediaType.entries.forEach { t ->
                            GlassFilterChip(
                                label = t.label,
                                selected = catManageType == t,
                                onClick = { catManageType = t }
                            )
                        }
                    }

                    if (sortedManagedCategories.isEmpty()) {
                        Text("Aún no hay categorías en ${catManageType.label}.", color = ZuekoTextMuted, fontSize = 13.sp)
                    } else {
                        sortedManagedCategories.take(40).forEachIndexed { idx, catName ->
                            val pref = prefMap[catName]
                            val visible = pref?.isVisible != false
                            val locked = pref?.isParentalLocked == true
                            val order = pref?.sortOrder ?: (idx * 10)

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = catName,
                                    color = if (visible) Color.White else ZuekoTextMuted,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = {
                                    onUpdateCategoryPref(catManageType, catName, visible, order - 15, locked)
                                }) {
                                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Subir", tint = ZuekoSky)
                                }
                                IconButton(onClick = {
                                    onUpdateCategoryPref(catManageType, catName, visible, order + 15, locked)
                                }) {
                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Bajar", tint = ZuekoSky)
                                }
                                IconButton(onClick = {
                                    onRequirePinBeforeAction {
                                        onUpdateCategoryPref(catManageType, catName, visible, order, !locked)
                                    }
                                }) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = "Bloquear PIN",
                                        tint = if (locked) ZuekoAmber else ZuekoTextMuted
                                    )
                                }
                                Switch(
                                    checked = visible,
                                    onCheckedChange = { nextVis ->
                                        onUpdateCategoryPref(catManageType, catName, nextVis, order, locked)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Parental Control (4-digit PIN)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3. Control Parental (PIN de 4 dígitos)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZuekoCyan)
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

        // 4. 1-File JSON Backup & Restore
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("4. Copia de Seguridad en 1 Archivo (.json)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZuekoCyan)
                    Text(
                        "Guarda o restaura todas tus listas M3U, cuentas Xtream, Plugins Stremio, favoritos, historial 'Seguir viendo' y diseño Liquid Glass.",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Exportar Respaldo .json",
                            accent = true,
                            onClick = { exportBackupLauncher.launch("zueko-tv-backup.json") }
                        )
                        GlassButton(
                            text = "Importar Respaldo .json",
                            onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }
                        )
                    }
                }
            }
        }

        // 5. Optional Groq AI (User's Local Key)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("5. Groq AI Opcional ('¿Qué veo hoy?' + Sinopsis en Español)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZuekoCyan)
                    Text(
                        "Tu API Key (gsk_...) se guarda únicamente en este dispositivo y permite recomendar títulos reales de tus listas cargadas.",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp
                    )
                    GlassInput(
                        value = groqKeyInput,
                        onValueChange = { groqKeyInput = it },
                        label = "Groq API Key (gsk_...)",
                        isPassword = true
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant").forEach { mdl ->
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

        // 6. Integrated GitHub Releases Auto-Updater
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("6. Actualizador Integrado (GitHub Releases)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZuekoCyan)
                    Text(
                        "Versión instalada: v${BuildConfig.VERSION_NAME} • Repositorio: condechamu-lgtm/zueko-tv",
                        color = ZuekoSky,
                        fontSize = 13.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Comprobar actualizaciones automáticamente al iniciar", color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = settings.autoCheckUpdates,
                            onCheckedChange = onToggleAutoCheckUpdates
                        )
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
