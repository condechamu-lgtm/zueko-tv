package com.zuekotv.app.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.model.UserAgentPreset
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SourcesScreen(
    sources: List<PlaylistSourceEntity>,
    isSyncing: Boolean,
    isCleaningM3uWithAi: Boolean = false,
    onOpenQrMagic: () -> Unit,
    onAddM3uUrl: (name: String, url: String, epgUrl: String, ua: UserAgentPreset, customUa: String, autoHours: Int) -> Unit,
    onAddM3uFile: (name: String, uri: Uri, ua: UserAgentPreset, customUa: String) -> Unit,
    onSyncSource: (PlaylistSourceEntity) -> Unit,
    onRenameSource: (sourceId: Long, newName: String) -> Unit = { _, _ -> },
    onToggleEnableSource: (PlaylistSourceEntity) -> Unit = {},
    onToggleLockSource: (PlaylistSourceEntity) -> Unit,
    onDeleteSource: (Long) -> Unit,
    onAutoCleanM3uWithAi: () -> Unit = {},
    onOpenAddM3uDialog: (() -> Unit)? = null,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    var uaPreset by remember { mutableStateOf(UserAgentPreset.DEFAULT) }
    var customUa by remember { mutableStateOf("") }
    var autoHours by remember { mutableIntStateOf(12) }

    var m3uName by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var m3uEpg by remember { mutableStateOf("") }

    var renamingSource by remember { mutableStateOf<PlaylistSourceEntity?>(null) }
    var renameText by remember { mutableStateOf("") }

    val dateFormatter = remember {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("es", "ES"))
    }

    val localM3uPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onAddM3uFile(m3uName.ifBlank { "Archivo M3U Local" }, uri, uaPreset, customUa)
        }
    }

    renamingSource?.let { target ->
        androidx.compose.ui.window.Dialog(onDismissRequest = { renamingSource = null }) {
            GlassPanel(extraOpacityBoost = 0.64f, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Renombrar Lista M3U", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    GlassInput(
                        value = renameText,
                        onValueChange = { renameText = it },
                        label = "Nuevo nombre de la lista"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Guardar nombre",
                            accent = true,
                            enabled = renameText.trim().isNotBlank(),
                            onClick = {
                                onRenameSource(target.id, renameText.trim())
                                renamingSource = null
                            }
                        )
                        GlassButton(text = "Cancelar", onClick = { renamingSource = null })
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header + Unified Add M3U Dialog Button + AI M3U Auto-Cleaner CTA
        item(key = "sources_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gestor Visual de Listas M3U",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Administra múltiples listas M3U / M3U8 con limpieza inteligente IA, carpetas automáticas y guía EPG",
                        fontSize = 12.sp,
                        color = ZuekoTextSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onOpenAddM3uDialog != null) {
                        GlassButton(
                            text = "Agregar lista M3U",
                            icon = Icons.Default.Add,
                            accent = true,
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
                            onClick = onOpenAddM3uDialog
                        )
                    }
                    if (isSyncing) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            com.zuekotv.app.ui.components.SaturnOrbitLoader(size = 22.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Indexando...", color = ZuekoSky, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (sources.isNotEmpty()) {
                        GlassButton(
                            text = if (isCleaningM3uWithAi) "Organizando IA..." else "✨ Limpiar M3U con IA",
                            icon = ZuekoIcons.Sparkles,
                            accent = true,
                            enabled = !isCleaningM3uWithAi,
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
                            onClick = onAutoCleanM3uWithAi
                        )
                    }
                }
            }
        }

        // 2. QR Celular Card
        item(key = "sources_qr_card") {
            GlassPanel(modifier = Modifier.fillMaxWidth(), extraOpacityBoost = 0.08f) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "QR Celular (Enviar M3U, Addons y Fondo al TV)",
                            color = ZuekoSky,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Escanea el QR con tu teléfono en la misma red Wi-Fi para enviar enlaces M3U / M3U8, subir archivos .m3u o configurar add-ons sin escribir con el control remoto.",
                            color = ZuekoTextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    GlassButton(
                        text = "Enviar por Puente QR",
                        icon = ZuekoIcons.QrCode,
                        accent = true,
                        onClick = onOpenQrMagic
                    )
                }
            }
        }

        // 3. M3U / M3U8 URL + LocalClipboardManager Paste + Puente QR + Local File Form
        item(key = "sources_add_form") {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Agregar Nueva Lista M3U / M3U8",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 16.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassButton(
                                text = "Pegar desde portapapeles",
                                icon = ZuekoIcons.ClipboardPaste,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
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
                                        m3uUrl = clipText
                                        onShowToast("URL pegada desde el portapapeles")
                                    } else {
                                        onShowToast("El portapapeles está vacío")
                                    }
                                }
                            )
                            GlassButton(
                                text = "Enviar por Puente QR",
                                icon = ZuekoIcons.QrCode,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = onOpenQrMagic
                            )
                        }
                    }
                    GlassInput(
                        value = m3uName,
                        onValueChange = { m3uName = it },
                        label = "Nombre personalizado (Ej: Deportes Premium / IPTV Casa)"
                    )
                    GlassInput(
                        value = m3uUrl,
                        onValueChange = { m3uUrl = it.replace("\r", "").replace("\n", "") },
                        label = "URL de la lista (.m3u / .m3u8)"
                    )
                    GlassInput(
                        value = m3uEpg,
                        onValueChange = { m3uEpg = it },
                        label = "URL Guía EPG XMLTV (opcional)"
                    )

                    UserAgentAndSyncSelector(
                        uaPreset = uaPreset,
                        customUa = customUa,
                        autoHours = autoHours,
                        onSelectUa = { uaPreset = it },
                        onCustomUaChange = { customUa = it },
                        onSelectHours = { autoHours = it }
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassButton(
                            text = "Agregar URL M3U",
                            icon = Icons.Default.Add,
                            accent = true,
                            enabled = m3uUrl.trim().isNotBlank() && !isSyncing,
                            onClick = {
                                val cleanUrl = M3uClipboardHelper.sanitizePastedUrl(m3uUrl)
                                if (cleanUrl.isNotBlank()) {
                                    onAddM3uUrl(m3uName, cleanUrl, m3uEpg, uaPreset, customUa, autoHours)
                                    m3uName = ""
                                    m3uUrl = ""
                                }
                            }
                        )
                        GlassButton(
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

        // 4. Visual Multiple M3U Playlists Manager Cards
        item(key = "sources_list_hdr") {
            val activeListsCount = sources.count { it.isEnabled }
            Text(
                text = "Tus listas M3U cargadas (${sources.size} total • $activeListsCount activas)",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = Color.White
            )
        }

        if (sources.isEmpty()) {
            item(key = "sources_empty") {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No has agregado ninguna lista M3U / M3U8 todavía.",
                        color = ZuekoTextSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(sources, key = { "m3u_card_${it.id}" }) { src ->
                val lastUpdateStr = remember(src.lastSyncTimestamp) {
                    if (src.lastSyncTimestamp > 0L) {
                        dateFormatter.format(Date(src.lastSyncTimestamp))
                    } else {
                        "Pendiente de sincronizar"
                    }
                }

                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    extraOpacityBoost = if (src.isEnabled) 0.10f else 0.0f
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = src.name,
                                        color = if (src.isEnabled) Color.White else ZuekoTextMuted,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (src.isEnabled) ZuekoEmerald.copy(alpha = 0.18f)
                                                else Color.White.copy(alpha = 0.08f)
                                            )
                                            .border(
                                                1.dp,
                                                if (src.isEnabled) ZuekoEmerald.copy(alpha = 0.65f) else ZuekoTextMuted.copy(alpha = 0.4f),
                                                RoundedCornerShape(50)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (src.isEnabled) "● ACTIVA" else "OCULTA",
                                            color = if (src.isEnabled) ZuekoEmerald else ZuekoTextMuted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    if (src.isParentalLocked) {
                                        Text("🔒 PIN", color = ZuekoAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    text = "${src.itemCount} canales / títulos activos  •  Últ. actualización: $lastUpdateStr",
                                    color = if (src.isEnabled) ZuekoSky else ZuekoTextMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = "UA: ${src.userAgentPreset.label}  •  ${src.url}",
                                    color = ZuekoTextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Quick Action Buttons: Actualizar | Ocultar/Mostrar | PIN | Eliminar
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassButton(
                                text = "Actualizar",
                                icon = Icons.Default.Refresh,
                                accent = src.isEnabled,
                                enabled = !isSyncing,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = { onSyncSource(src) }
                            )
                            GlassButton(
                                text = "Renombrar",
                                icon = ZuekoIcons.EditPencil,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = {
                                    renameText = src.name
                                    renamingSource = src
                                }
                            )
                            GlassButton(
                                text = if (src.isEnabled) "Ocultar lista" else "Mostrar lista",
                                icon = if (src.isEnabled) ZuekoIcons.EyeHidden else ZuekoIcons.EyeVisible,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = { onToggleEnableSource(src) }
                            )
                            GlassButton(
                                text = if (src.isParentalLocked) "Quitar PIN" else "Bloquear PIN",
                                icon = Icons.Default.Lock,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = { onToggleLockSource(src) }
                            )
                            GlassButton(
                                text = "Eliminar",
                                icon = Icons.Default.Delete,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = { onDeleteSource(src.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserAgentAndSyncSelector(
    uaPreset: UserAgentPreset,
    customUa: String,
    autoHours: Int,
    onSelectUa: (UserAgentPreset) -> Unit,
    onCustomUaChange: (String) -> Unit,
    onSelectHours: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("User-Agent (compatibilidad con proveedores M3U):", color = ZuekoTextSecondary, fontSize = 12.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            UserAgentPreset.entries.forEach { preset ->
                GlassFilterChip(
                    label = preset.label,
                    selected = uaPreset == preset,
                    onClick = { onSelectUa(preset) }
                )
            }
        }
        if (uaPreset == UserAgentPreset.CUSTOM) {
            GlassInput(
                value = customUa,
                onValueChange = onCustomUaChange,
                label = "User-Agent personalizado (Ej: Mozilla/5.0 ...)"
            )
        }

        Text("Actualización automática en segundo plano (Lista + EPG):", color = ZuekoTextSecondary, fontSize = 12.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0 to "Manual", 1 to "Al abrir la app", 12 to "Cada 12h", 24 to "Cada 24h").forEach { (hrs, lbl) ->
                GlassFilterChip(
                    label = lbl,
                    selected = autoHours == hrs,
                    onClick = { onSelectHours(hrs) }
                )
            }
        }
    }
}

@Composable
fun GlassInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isPassword: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = ZuekoTextMuted, fontSize = 12.sp) },
        singleLine = true,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ZuekoCyan,
            unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
            focusedContainerColor = Color(0xFF0F3B5E).copy(alpha = 0.28f),
            unfocusedContainerColor = Color.Transparent,
            focusedLabelColor = ZuekoCyan,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = ZuekoCyan
        ),
        modifier = modifier
    )
}
