package com.zuekotv.app.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.model.UserAgentPreset
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SourcesScreen(
    sources: List<PlaylistSourceEntity>,
    isSyncing: Boolean,
    onOpenQrMagic: () -> Unit,
    onAddM3uUrl: (name: String, url: String, epgUrl: String, ua: UserAgentPreset, customUa: String, autoHours: Int) -> Unit,
    onAddM3uFile: (name: String, uri: Uri, ua: UserAgentPreset, customUa: String) -> Unit,
    onAddXtream: (name: String, server: String, user: String, pass: String, ua: UserAgentPreset, customUa: String, autoHours: Int) -> Unit,
    onAddStremioPlugin: (manifestUrl: String) -> Unit,
    onSyncSource: (PlaylistSourceEntity) -> Unit,
    onToggleLockSource: (PlaylistSourceEntity) -> Unit,
    onDeleteSource: (Long) -> Unit,
    onLoadDemoCatalog: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = M3U, 1 = Xtream, 2 = Stremio Plugins

    // Shared User-Agent & Auto-Sync States
    var uaPreset by remember { mutableStateOf(UserAgentPreset.DEFAULT) }
    var customUa by remember { mutableStateOf("") }
    var autoHours by remember { mutableIntStateOf(12) }

    // M3U form
    var m3uName by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var m3uEpg by remember { mutableStateOf("") }

    // Xtream form
    var xtName by remember { mutableStateOf("") }
    var xtServer by remember { mutableStateOf("") }
    var xtUser by remember { mutableStateOf("") }
    var xtPass by remember { mutableStateOf("") }

    // Stremio form
    var stremioUrl by remember { mutableStateOf("") }

    val localM3uPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onAddM3uFile(m3uName.ifBlank { "Archivo M3U Local" }, uri, uaPreset, customUa)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header + QR Magic Upload Hero
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fuentes y Plugins",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Motor híbrido: M3U/M3U8 (30.000+ entradas), Xtream Codes, EPG XMLTV y Plugins Stremio",
                        fontSize = 12.sp,
                        color = ZuekoTextSecondary
                    )
                }
                if (isSyncing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = ZuekoCyan, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Indexando...", color = ZuekoCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Magic QR Card (Phone -> TV)
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), extraOpacityBoost = 0.08f) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Carga Mágica por Código QR (Celular → TV)",
                            color = ZuekoCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Escanea el QR con tu teléfono en la misma red Wi-Fi para pegar URLs largas M3U, cuentas Xtream, plugins Stremio o subir tu fondo de pantalla al instante.",
                            color = ZuekoTextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    GlassButton(
                        text = "Agregar desde celular",
                        icon = ZuekoIcons.QrCode,
                        accent = true,
                        onClick = onOpenQrMagic
                    )
                }
            }
        }

        // 3. Source Type Tabs
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassFilterChip(
                    label = "Lista M3U / M3U8",
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 }
                )
                GlassFilterChip(
                    label = "Xtream Codes",
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 }
                )
                GlassFilterChip(
                    label = "Plugins estilo Stremio",
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 }
                )
            }
        }

        // 4. Active Form Panel
        item {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (activeTab) {
                        0 -> {
                            Text("Agregar Lista M3U / M3U8 (URL o Archivo Local)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                            GlassInput(value = m3uName, onValueChange = { m3uName = it }, label = "Nombre de la lista (Ej: Mi IPTV)")
                            GlassInput(value = m3uUrl, onValueChange = { m3uUrl = it }, label = "URL de la lista (.m3u / .m3u8)")
                            GlassInput(value = m3uEpg, onValueChange = { m3uEpg = it }, label = "URL Guía EPG XMLTV (opcional)")

                            UserAgentAndSyncSelector(
                                uaPreset = uaPreset,
                                customUa = customUa,
                                autoHours = autoHours,
                                onSelectUa = { uaPreset = it },
                                onCustomUaChange = { customUa = it },
                                onSelectHours = { autoHours = it }
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassButton(
                                    text = "Conectar URL M3U",
                                    icon = Icons.Default.Add,
                                    accent = true,
                                    enabled = m3uUrl.isNotBlank() && !isSyncing,
                                    onClick = {
                                        onAddM3uUrl(m3uName, m3uUrl, m3uEpg, uaPreset, customUa, autoHours)
                                        m3uName = ""
                                        m3uUrl = ""
                                    }
                                )
                                GlassButton(
                                    text = "Elegir archivo .m3u local",
                                    onClick = { localM3uPicker.launch(arrayOf("*/*")) }
                                )
                                GlassButton(
                                    text = "Cargar Demo Legal",
                                    onClick = onLoadDemoCatalog
                                )
                            }
                        }

                        1 -> {
                            Text("Conectar Servidor Xtream Codes", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                            GlassInput(value = xtName, onValueChange = { xtName = it }, label = "Nombre (Ej: Servidor Principal)")
                            GlassInput(value = xtServer, onValueChange = { xtServer = it }, label = "URL Servidor (Ej: http://servidor.com:8080)")
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                GlassInput(
                                    value = xtUser,
                                    onValueChange = { xtUser = it },
                                    label = "Usuario",
                                    modifier = Modifier.weight(1f)
                                )
                                GlassInput(
                                    value = xtPass,
                                    onValueChange = { xtPass = it },
                                    label = "Contraseña",
                                    isPassword = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            UserAgentAndSyncSelector(
                                uaPreset = uaPreset,
                                customUa = customUa,
                                autoHours = autoHours,
                                onSelectUa = { uaPreset = it },
                                onCustomUaChange = { customUa = it },
                                onSelectHours = { autoHours = it }
                            )

                            GlassButton(
                                text = "Conectar Xtream Codes",
                                icon = Icons.Default.Add,
                                accent = true,
                                enabled = xtServer.isNotBlank() && xtUser.isNotBlank() && !isSyncing,
                                onClick = {
                                    onAddXtream(xtName, xtServer, xtUser, xtPass, uaPreset, customUa, autoHours)
                                    xtName = ""
                                    xtServer = ""
                                    xtUser = ""
                                    xtPass = ""
                                }
                            )
                        }

                        2 -> {
                            Text("Instalar Plugin HTTP estilo Stremio", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                            Text(
                                text = "Pega la URL de cualquier manifest.json compatible con Stremio (soporta catálogos, pósteres, metadatos y streams directos HTTP / HLS .m3u8 / .mp4 / Debrid).",
                                color = ZuekoTextSecondary,
                                fontSize = 13.sp
                            )
                            GlassInput(
                                value = stremioUrl,
                                onValueChange = { stremioUrl = it },
                                label = "URL del manifest.json (https://.../manifest.json)"
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassButton(
                                    text = "Instalar Plugin",
                                    icon = ZuekoIcons.Plugins,
                                    accent = true,
                                    enabled = stremioUrl.isNotBlank() && !isSyncing,
                                    onClick = {
                                        onAddStremioPlugin(stremioUrl)
                                        stremioUrl = ""
                                    }
                                )
                                GlassButton(
                                    text = "Probar Catálogo Oficial Cinemeta",
                                    onClick = {
                                        onAddStremioPlugin("https://v3-cinemeta.strem.io/manifest.json")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Installed Sources & Plugins List
        item {
            Text(
                text = "Fuentes y Plugins activos (${sources.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.White
            )
        }

        if (sources.isEmpty()) {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No has agregado ninguna lista o plugin todavía.",
                        color = ZuekoTextSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(sources, key = { it.id }) { src ->
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = src.name,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = src.type.label,
                                    color = ZuekoCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (src.isParentalLocked) {
                                    Spacer(Modifier.width(6.dp))
                                    Text("🔒 PIN", color = ZuekoAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${src.itemCount} elementos indexados • UA: ${src.userAgentPreset.label}",
                                color = ZuekoSky,
                                fontSize = 12.sp
                            )
                            Text(
                                text = src.url,
                                color = ZuekoTextMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row {
                            IconButton(onClick = { onToggleLockSource(src) }) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = "Control Parental",
                                    tint = if (src.isParentalLocked) ZuekoAmber else ZuekoTextMuted
                                )
                            }
                            IconButton(onClick = { onSyncSource(src) }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = ZuekoCyan)
                            }
                            IconButton(onClick = { onDeleteSource(src.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = ZuekoRose)
                            }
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
        Text("User-Agent (para destrabar proveedores):", color = ZuekoTextSecondary, fontSize = 12.sp)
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
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ZuekoCyan,
            unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = ZuekoCyan
        ),
        modifier = modifier
    )
}
