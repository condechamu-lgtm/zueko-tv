package com.zuekotv.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.GroqMoodChip
import com.zuekotv.app.data.model.RouletteFilterMode
import com.zuekotv.app.data.model.RoulettePick
import com.zuekotv.app.data.model.UpdateReleaseInfo
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.player.formatDurationMs
import com.zuekotv.app.ui.theme.LocalDynamicAccentColor
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import kotlinx.coroutines.delay

@Composable
fun QrMagicDialog(
    serverUrl: String,
    qrBitmap: Bitmap?,
    recentLogs: List<String>,
    onDismiss: () -> Unit
) {
    val dynAccent = LocalDynamicAccentColor.current
    var showDirectBackupQr by remember { mutableStateOf(false) }
    val directBackupUrl = remember(serverUrl) {
        if (serverUrl.isNotBlank()) "${serverUrl.trimEnd('/')}/api/backup/export" else ""
    }
    var backupQrBitmap by remember(directBackupUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(showDirectBackupQr, directBackupUrl) {
        if (showDirectBackupQr && directBackupUrl.isNotBlank() && backupQrBitmap == null) {
            backupQrBitmap = com.zuekotv.app.util.QrCodeGenerator.generateQrBitmap(directBackupUrl, 512)
        }
    }

    val displayedQr = if (showDirectBackupQr) (backupQrBitmap ?: qrBitmap) else qrBitmap
    val displayedUrl = if (showDirectBackupQr) directBackupUrl else serverUrl

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.58f, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🪐 Puente QR & Backup Zueko (Celular ↔ TV)",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (showDirectBackupQr) {
                        "Escanea en 1 toque para clonar/descargar tu Configuración Zueko (.json: Listas M3U + EPG, Addons Stremio, Favoritos y Plan Semanal). Para importar un backup al TV, usa 'Portal Completo'."
                    } else {
                        "Escanea desde tu celular (misma red Wi-Fi) para enviar listas M3U, complementos Stremio (manifest.json), fotos de fondo o Exportar / Importar Configuración Zueko."
                    },
                    color = ZuekoTextSecondary,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassFilterChip(
                        label = "🌐 Portal Completo",
                        selected = !showDirectBackupQr,
                        onClick = { showDirectBackupQr = false }
                    )
                    GlassFilterChip(
                        label = "📦 Exportar Backup Zueko (1 Escaneo)",
                        selected = showDirectBackupQr,
                        onClick = { showDirectBackupQr = true }
                    )
                }

                Spacer(Modifier.height(14.dp))

                if (displayedQr != null) {
                    Box(
                        modifier = Modifier
                            .size(204.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = displayedQr.asImageBitmap(),
                            contentDescription = "Código QR ZUEKO TV",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    CircularProgressIndicator(color = dynAccent)
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = displayedUrl.ifBlank { "Iniciando servidor local..." },
                    color = dynAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (recentLogs.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        recentLogs.take(4).forEach { log ->
                            Text("✓ $log", color = ZuekoEmerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                GlassButton(text = "Cerrar", onClick = onDismiss)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaDetailDialog(
    item: MediaItemEntity,
    hasGroqKey: Boolean,
    savedProgressMs: Long = 0L,
    onPlayDirect: () -> Unit,
    onPlayFromStart: () -> Unit = onPlayDirect,
    onSelectBestUrlForTv: () -> Unit = onPlayDirect,
    onToggleFavorite: () -> Unit,
    onGenerateAiSynopsis: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val dynAccent = LocalDynamicAccentColor.current

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.62f, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    MediaArtwork(
                        imageUrl = item.logoUrl,
                        title = item.title,
                        modifier = Modifier
                            .width(105.dp)
                            .height(152.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.cleanTitle.ifBlank { item.title },
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = listOfNotNull(
                                "M3U",
                                item.year.takeIf { it.isNotBlank() },
                                item.rating.takeIf { it.isNotBlank() }?.let { "★ $it" },
                                item.genre.ifBlank { item.category }.takeIf { it.isNotBlank() }
                            ).joinToString(" • "),
                            color = dynAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(8.dp))
                        if (item.synopsis.isNotBlank()) {
                            Text(
                                text = item.synopsis,
                                color = ZuekoTextSecondary,
                                fontSize = 13.sp,
                                maxLines = 5,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = "Sin sinopsis incluida en esta lista M3U.",
                                color = ZuekoTextMuted,
                                fontSize = 12.sp
                            )
                            if (hasGroqKey) {
                                Spacer(Modifier.height(6.dp))
                                GlassButton(
                                    text = "Generar sinopsis en español (Groq AI)",
                                    icon = ZuekoIcons.Sparkles,
                                    onClick = onGenerateAiSynopsis
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (item.streamUrl.isNotBlank()) {
                        GlassButton(
                            text = "⚡ Elegir Mejor URL para TV",
                            icon = ZuekoIcons.SaturnOrb,
                            accent = true,
                            onClick = onSelectBestUrlForTv
                        )
                        if (savedProgressMs > 5_000L) {
                            GlassButton(
                                text = "Continuar (${formatDurationMs(savedProgressMs)})",
                                icon = Icons.Default.PlayArrow,
                                onClick = onPlayDirect
                            )
                            GlassButton(
                                text = "Desde el inicio",
                                onClick = onPlayFromStart
                            )
                        } else {
                            GlassButton(
                                text = "Reproducir directo",
                                icon = Icons.Default.PlayArrow,
                                onClick = onPlayDirect
                            )
                        }
                        GlassButton(
                            text = "Reproductor externo",
                            icon = ZuekoIcons.ExternalPlayer,
                            onClick = {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.parse(item.streamUrl), "video/*")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Abrir con"))
                                }
                            }
                        )
                    }
                    GlassButton(
                        text = "Favorito",
                        icon = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        onClick = onToggleFavorite
                    )
                    GlassButton(text = "Cerrar", onClick = onDismiss)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParentalPinDialog(
    onVerifyPin: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }
    val dynAccent = LocalDynamicAccentColor.current

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.62f, modifier = Modifier.width(340.dp)) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Control Parental 🔒", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = Color.White)
                Spacer(Modifier.height(6.dp))
                Text("Ingresa tu PIN de 4 dígitos", color = ZuekoTextSecondary, fontSize = 13.sp)
                Spacer(Modifier.height(14.dp))

                Text(
                    text = entered.map { '●' }.joinToString("  ").ifBlank { "○  ○  ○  ○" },
                    fontSize = 24.sp,
                    color = dynAccent,
                    fontWeight = FontWeight.Bold
                )

                if (errorMsg.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(errorMsg, color = ZuekoRose, fontSize = 12.sp)
                }

                Spacer(Modifier.height(16.dp))

                val digits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "Borrar", "0", "Cancelar")
                FlowRow(
                    maxItemsInEachRow = 3,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    digits.forEach { key ->
                        GlassButton(
                            text = key,
                            onClick = {
                                when (key) {
                                    "Borrar" -> {
                                        if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                        errorMsg = ""
                                    }
                                    "Cancelar" -> onDismiss()
                                    else -> {
                                        if (entered.length < 4) {
                                            val next = entered + key
                                            entered = next
                                            if (next.length == 4) {
                                                val ok = onVerifyPin(next)
                                                if (!ok) {
                                                    errorMsg = "PIN incorrecto"
                                                    entered = ""
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.width(92.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Smart "¿Qué veo hoy?" Personalized Groq Mood Roulette + Local 7.0+ Roulette Fallback.
 * Mood chips: Sorpréndeme | Acción | Reír | Suspenso | Corta (<95 min) | Anime
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhatToWatchAiDialog(
    currentRoulettePick: RoulettePick?,
    rouletteFilter: RouletteFilterMode,
    selectedMoodChip: GroqMoodChip,
    onSelectRouletteFilter: (RouletteFilterMode) -> Unit,
    onSelectMoodChip: (GroqMoodChip) -> Unit,
    onSpinRouletteAgain: () -> Unit,
    onAnotherAiSuggestion: () -> Unit,
    onWatchRoulettePick: (RoulettePick) -> Unit,
    isGroqReady: Boolean,
    isLoadingAi: Boolean,
    errorText: String,
    onDismiss: () -> Unit
) {
    val isTv = LocalIsTvDevice.current
    val dynAccent = LocalDynamicAccentColor.current
    var useAiMode by remember(isGroqReady) { mutableStateOf(isGroqReady) }
    var spinCounter by remember { mutableIntStateOf(0) }
    val watchNowFocus = remember { FocusRequester() }

    LaunchedEffect(currentRoulettePick?.key, isLoadingAi, useAiMode) {
        if (!isLoadingAi && currentRoulettePick != null && isTv) {
            delay(80L)
            runCatching { watchNowFocus.requestFocus() }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.64f, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (useAiMode) "✨ ¿Qué veo hoy? (IA Personalizada)" else "🎲 Ruleta ¿Qué veo hoy?",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = if (useAiMode) {
                                "Sugerencia sin spoilers basada en tu humor, Seguir viendo y Mi Lista"
                            } else {
                                "Sorteo instantáneo entre joyas mejor valoradas (★ 7.0+) y Mi Lista"
                            },
                            color = dynAccent,
                            fontSize = 12.sp
                        )
                    }

                    if (isGroqReady) {
                        GlassFilterChip(
                            label = if (useAiMode) "Ruleta Local" else "Modo IA",
                            selected = useAiMode,
                            onClick = {
                                val next = !useAiMode
                                useAiMode = next
                                if (next) onSelectMoodChip(selectedMoodChip) else onSpinRouletteAgain()
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (useAiMode) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GroqMoodChip.entries.forEach { mood ->
                            GlassFilterChip(
                                label = mood.label,
                                selected = selectedMoodChip == mood,
                                onClick = {
                                    spinCounter++
                                    onSelectMoodChip(mood)
                                }
                            )
                        }
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RouletteFilterMode.entries.forEach { mode ->
                            GlassFilterChip(
                                label = mode.label,
                                selected = rouletteFilter == mode,
                                onClick = {
                                    spinCounter++
                                    onSelectRouletteFilter(mode)
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (useAiMode && isLoadingAi) {
                    GlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        extraOpacityBoost = 0.14f
                    ) {
                        Row(
                            modifier = Modifier.padding(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(color = dynAccent, modifier = Modifier.size(26.dp))
                            Text(
                                text = "Eligiendo la mejor opción para '${selectedMoodChip.label}'...",
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    if (useAiMode && errorText.isNotBlank()) {
                        Text(errorText, color = ZuekoAmber, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
                    }

                    AnimatedContent(
                        targetState = currentRoulettePick to spinCounter,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.94f))
                                .togetherWith(fadeOut(tween(160)))
                        },
                        label = "roulette_card_anim"
                    ) { (pick, _) ->
                        if (pick == null) {
                            GlassPanel(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                extraOpacityBoost = 0.12f
                            ) {
                                Text(
                                    text = "No hay títulos disponibles en esta categoría todavía. Prueba otro humor o agrega títulos a Mi Lista.",
                                    color = ZuekoTextSecondary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        } else {
                            GlassPanel(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                extraOpacityBoost = 0.16f
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    MediaArtwork(
                                        imageUrl = pick.posterUrl,
                                        title = pick.title,
                                        modifier = Modifier
                                            .width(108.dp)
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(ZuekoViolet.copy(alpha = 0.30f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = pick.mediaType.label,
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            if (pick.rating.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(ZuekoAmber.copy(alpha = 0.25f))
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "★ ${pick.rating}",
                                                        color = ZuekoAmber,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                            }
                                            if (pick.year.isNotBlank()) {
                                                Text(
                                                    text = pick.year,
                                                    color = ZuekoTextSecondary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        Text(
                                            text = pick.title,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        if (pick.aiReason.isNotBlank()) {
                                            Text(
                                                text = "✨ ${pick.aiReason}",
                                                color = dynAccent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                lineHeight = 17.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else if (pick.genre.isNotBlank() || pick.sourceLabel.isNotBlank()) {
                                            Text(
                                                text = listOfNotNull(
                                                    pick.genre.takeIf { it.isNotBlank() },
                                                    pick.sourceLabel.takeIf { it.isNotBlank() }
                                                ).joinToString(" • "),
                                                color = dynAccent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (pick.synopsis.isNotBlank()) {
                                            Text(
                                                text = pick.synopsis,
                                                color = ZuekoTextSecondary,
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (currentRoulettePick != null && !isLoadingAi) {
                        GlassButton(
                            text = "Ver ahora",
                            icon = Icons.Default.PlayArrow,
                            accent = true,
                            modifier = Modifier.focusRequester(watchNowFocus),
                            onClick = { onWatchRoulettePick(currentRoulettePick) }
                        )
                    }
                    GlassButton(
                        text = if (useAiMode) "Otra sugerencia" else "Girar otra vez",
                        icon = Icons.Default.Refresh,
                        enabled = !isLoadingAi,
                        onClick = {
                            spinCounter++
                            if (useAiMode) onAnotherAiSuggestion() else onSpinRouletteAgain()
                        }
                    )
                    GlassButton(
                        text = "Cerrar",
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
fun GitHubUpdateDialog(
    release: UpdateReleaseInfo,
    downloadProgress: Int?,
    onConfirmUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    val dynAccent = LocalDynamicAccentColor.current
    Dialog(onDismissRequest = { if (downloadProgress == null) onDismiss() }) {
        GlassPanel(extraOpacityBoost = 0.62f, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = "Nueva versión disponible — Actualizar",
                    color = dynAccent,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${release.releaseName} (v${release.versionClean})",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = release.releaseNotes.ifBlank { "Incluye mejoras de fluidez y estabilidad." },
                    color = ZuekoTextSecondary,
                    fontSize = 13.sp,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )

                if (downloadProgress != null) {
                    Spacer(Modifier.height(16.dp))
                    Text("Descargando ZUEKO-TV.apk ($downloadProgress%)...", color = dynAccent, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        color = dynAccent,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                    )
                } else {
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Actualizar ahora (In-Place)",
                            accent = true,
                            onClick = onConfirmUpdate
                        )
                        GlassButton(
                            text = "Más tarde",
                            onClick = onDismiss
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sanitizes M3U / M3U8 URLs pasted from Google TV virtual remote or clipboard.
 */
object M3uClipboardHelper {
    private val HTTP_TOKEN_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)

    fun sanitizePastedUrl(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val cleaned = raw
            .replace("\u200B", "")
            .replace("\uFEFF", "")
            .replace("\r", " ")
            .replace("\n", " ")
            .replace("\t", " ")
            .trim()
        if (cleaned.isEmpty()) return ""
        if (cleaned.startsWith("http://", ignoreCase = true) ||
            cleaned.startsWith("https://", ignoreCase = true)
        ) {
            return cleaned.substringBefore(' ').trim()
        }
        return HTTP_TOKEN_REGEX.find(cleaned)?.value?.trim() ?: cleaned
    }
}

/**
 * Unified "+ Añadir Lista M3U / Agregar lista M3U" dialog shared identically between
 * the top "+ Añadir Lista M3U" button in Listas M3U and "Ajustes → Agregar lista M3U".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddM3uQuickDialog(
    isSyncing: Boolean,
    onAddM3uUrl: (
        name: String,
        url: String,
        epgUrl: String,
        ua: com.zuekotv.app.data.model.UserAgentPreset,
        customUa: String,
        autoHours: Int
    ) -> Unit,
    onAddM3uFile: (
        name: String,
        uri: Uri,
        ua: com.zuekotv.app.data.model.UserAgentPreset,
        customUa: String
    ) -> Unit,
    onOpenQrMagic: () -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isTv = LocalIsTvDevice.current
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var epg by remember { mutableStateOf("") }
    var uaPreset by remember { mutableStateOf(com.zuekotv.app.data.model.UserAgentPreset.DEFAULT) }
    var customUa by remember { mutableStateOf("") }
    var autoHours by remember { mutableIntStateOf(12) }
    var showAdvancedOptions by remember { mutableStateOf(false) }

    val urlFocusRequester = remember { FocusRequester() }
    var isUrlFieldFocused by remember { mutableStateOf(false) }

    // Auto-focus URL text field on Android TV so Google TV virtual remote can paste immediately
    LaunchedEffect(Unit) {
        if (isTv) {
            repeat(4) { attempt ->
                delay(if (attempt == 0) 60L else 110L)
                runCatching { urlFocusRequester.requestFocus() }
                if (isUrlFieldFocused) return@LaunchedEffect
            }
        }
    }

    val filePicker = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onAddM3uFile(name.ifBlank { "Archivo M3U Local" }, uri, uaPreset, customUa)
            onDismiss()
        }
    }

    val submitM3uUrl: () -> Unit = {
        val cleanUrl = M3uClipboardHelper.sanitizePastedUrl(url)
        if (cleanUrl.isNotBlank() && !isSyncing) {
            onAddM3uUrl(
                name.trim().ifBlank { "Lista M3U" },
                cleanUrl,
                epg.trim(),
                uaPreset,
                customUa.trim(),
                autoHours
            )
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassPanel(
                extraOpacityBoost = 0.72f,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "+ Agregar Nueva Lista M3U / M3U8",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp
                        )
                        Text(
                            text = "Pega tu enlace con el control virtual de Google TV, desde el portapapeles o envíalo sin teclado por Puente QR.",
                            color = com.zuekotv.app.ui.theme.ZuekoSky,
                            fontSize = 12.sp
                        )
                    }

                    // Direct Clipboard Paste (LocalClipboardManager) + Puente QR shortcuts
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassButton(
                            text = "Pegar desde portapapeles",
                            icon = ZuekoIcons.ClipboardPaste,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 12.dp,
                                vertical = 8.dp
                            ),
                            onClick = {
                                val composeClip = clipboardManager.getText()?.text
                                val fallbackClip = if (composeClip.isNullOrBlank()) {
                                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                } else {
                                    composeClip
                                }
                                val cleanClip = M3uClipboardHelper.sanitizePastedUrl(fallbackClip)
                                if (cleanClip.isNotBlank()) {
                                    url = cleanClip
                                    onShowToast("URL M3U pegada desde portapapeles")
                                } else {
                                    onShowToast("El portapapeles está vacío")
                                }
                            }
                        )
                        GlassButton(
                            text = "Enviar por Puente QR",
                            icon = ZuekoIcons.QrCode,
                            accent = true,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 12.dp,
                                vertical = 8.dp
                            ),
                            onClick = {
                                onDismiss()
                                onOpenQrMagic()
                            }
                        )
                    }

                    androidx.compose.material3.OutlinedTextField(
                        value = url,
                        onValueChange = { raw ->
                            url = raw.replace("\r", "").replace("\n", "")
                        },
                        label = {
                            Text(
                                "URL de la lista (.m3u / .m3u8 — https://... o http://...)",
                                color = ZuekoTextMuted,
                                fontSize = 12.sp
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                            onDone = { submitM3uUrl() }
                        ),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = com.zuekotv.app.ui.theme.ZuekoCyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.26f),
                            focusedContainerColor = Color(0xFF0F3B5E).copy(alpha = 0.28f),
                            unfocusedContainerColor = Color.Transparent,
                            focusedLabelColor = com.zuekotv.app.ui.theme.ZuekoCyan,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = com.zuekotv.app.ui.theme.ZuekoCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(urlFocusRequester)
                            .onFocusChanged { st ->
                                isUrlFieldFocused = st.isFocused || st.hasFocus
                            }
                    )

                    GlassInput(
                        value = name,
                        onValueChange = { name = it },
                        label = "Nombre personalizado (Ej: Deportes Premium / IPTV Casa)"
                    )

                    GlassInput(
                        value = epg,
                        onValueChange = { epg = it },
                        label = "URL Guía EPG XMLTV (opcional)"
                    )

                    val autoHoursLabel = when (autoHours) {
                        0 -> "Manual"
                        1 -> "Al abrir la app"
                        24 -> "Cada 24h"
                        else -> "Cada 12h"
                    }
                    GlassFilterChip(
                        label = if (showAdvancedOptions) {
                            "▴ Ocultar User-Agent y Auto-actualización"
                        } else {
                            "⚙️ User-Agent: ${uaPreset.label} • Sync: $autoHoursLabel"
                        },
                        selected = showAdvancedOptions,
                        onClick = { showAdvancedOptions = !showAdvancedOptions }
                    )

                    if (showAdvancedOptions) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "User-Agent (compatibilidad con proveedores M3U):",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                com.zuekotv.app.data.model.UserAgentPreset.entries.forEach { preset ->
                                    GlassFilterChip(
                                        label = preset.label,
                                        selected = uaPreset == preset,
                                        onClick = { uaPreset = preset }
                                    )
                                }
                            }
                            if (uaPreset == com.zuekotv.app.data.model.UserAgentPreset.CUSTOM) {
                                GlassInput(
                                    value = customUa,
                                    onValueChange = { customUa = it },
                                    label = "User-Agent personalizado (Ej: VLC/3.0.18 LibVLC/3.0.18)"
                                )
                            }

                            Text(
                                text = "Actualización automática en segundo plano (Lista + EPG):",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    0 to "Manual",
                                    1 to "Al abrir la app",
                                    12 to "Cada 12h",
                                    24 to "Cada 24h"
                                ).forEach { (hrs, lbl) ->
                                    GlassFilterChip(
                                        label = lbl,
                                        selected = autoHours == hrs,
                                        onClick = { autoHours = hrs }
                                    )
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassButton(
                            text = if (isSyncing) "Cargando..." else "Agregar URL M3U",
                            icon = Icons.Default.Add,
                            accent = true,
                            enabled = url.trim().isNotBlank() && !isSyncing,
                            onClick = submitM3uUrl
                        )
                        GlassButton(
                            text = "Importar archivo .m3u / .m3u8",
                            icon = ZuekoIcons.FolderHolo,
                            onClick = {
                                runCatching { filePicker.launch(arrayOf("*/*")) }
                                    .onFailure {
                                        onShowToast("Sin explorador local en este TV; usa 'Enviar por Puente QR'")
                                    }
                            }
                        )
                        GlassButton(text = "Cerrar", onClick = onDismiss)
                    }
                }
            }
        }
    }
}

/**
 * Orbital AI Roulette ("Sorpréndeme al Azar según mi Historial"):
 * Crosses Mi ADN Cinéfilo (75% DNA Affinity + 25% Hidden Gem Surprise) with Groq AI,
 * excluding already watched (>80%) or abandoned (<15%) titles, with 1-tap filters
 * and "⚡ Reproducir Mejor URL IA" button featuring the Saturn icon.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrbitalRouletteDialog(
    pick: RoulettePick?,
    selectedMode: com.zuekotv.app.data.model.OrbitalRouletteMode,
    tasteSnapshot: com.zuekotv.app.data.model.UserTasteSnapshot,
    isLoading: Boolean,
    onSelectMode: (com.zuekotv.app.data.model.OrbitalRouletteMode) -> Unit,
    onSpinAgain: () -> Unit,
    onPlayBestUrlAi: (RoulettePick) -> Unit,
    onOpenFullSheet: (RoulettePick) -> Unit,
    onDismiss: () -> Unit
) {
    val isTv = LocalIsTvDevice.current
    val dynAccent = LocalDynamicAccentColor.current
    val playFocus = remember { FocusRequester() }
    var spinTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(pick?.key, isLoading) {
        if (!isLoading && pick != null && isTv) {
            delay(80L)
            runCatching { playFocus.requestFocus() }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.66f, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = ZuekoIcons.SaturnOrb,
                        contentDescription = "Saturno",
                        tint = com.zuekotv.app.ui.theme.ZuekoSky,
                        modifier = Modifier.size(30.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ruleta Orbital IA • Mi ADN Cinéfilo",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp
                        )
                        Text(
                            text = "75% Afinidad a tu Historial + 25% Joya Sorpresa • ${tasteSnapshot.paceAndTone}",
                            color = dynAccent,
                            fontSize = 12.sp
                        )
                    }
                }

                // 1-Tap Orbital Filters
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.zuekotv.app.data.model.OrbitalRouletteMode.entries.forEach { mode ->
                        GlassFilterChip(
                            label = mode.label,
                            selected = selectedMode == mode,
                            onClick = {
                                spinTick++
                                onSelectMode(mode)
                            }
                        )
                    }
                }

                if (isLoading) {
                    GlassPanel(modifier = Modifier.fillMaxWidth(), extraOpacityBoost = 0.14f) {
                        Row(
                            modifier = Modifier.padding(22.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(color = com.zuekotv.app.ui.theme.ZuekoSky, modifier = Modifier.size(26.dp))
                            Text(
                                text = "Cruzando tu ADN Cinéfilo con Groq AI (${selectedMode.label})...",
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = pick to spinTick,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.94f))
                                .togetherWith(fadeOut(tween(150)))
                        },
                        label = "orbital_roulette_reveal"
                    ) { (currentPick, _) ->
                        if (currentPick == null) {
                            GlassPanel(modifier = Modifier.fillMaxWidth(), extraOpacityBoost = 0.12f) {
                                Text(
                                    text = "Pulsa 'Girar otra vez' para descubrir una película o serie según tu historial.",
                                    color = ZuekoTextSecondary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        } else {
                            GlassPanel(modifier = Modifier.fillMaxWidth(), extraOpacityBoost = 0.18f) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    MediaArtwork(
                                        imageUrl = currentPick.posterUrl,
                                        title = currentPick.title,
                                        modifier = Modifier
                                            .width(108.dp)
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(
                                                        if (currentPick.isSurpriseGem) ZuekoAmber.copy(alpha = 0.25f)
                                                        else ZuekoEmerald.copy(alpha = 0.25f)
                                                    )
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = if (currentPick.isSurpriseGem) {
                                                        "✨ JOYA SORPRESA (25%)"
                                                    } else {
                                                        "🧬 ${currentPick.affinityMatchPercent}% ADN AFINIDAD"
                                                    },
                                                    color = if (currentPick.isSurpriseGem) ZuekoAmber else ZuekoEmerald,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                            if (currentPick.rating.isNotBlank()) {
                                                Text(
                                                    text = "★ ${currentPick.rating}",
                                                    color = ZuekoAmber,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            if (currentPick.year.isNotBlank()) {
                                                Text(
                                                    text = currentPick.year,
                                                    color = ZuekoTextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }

                                        Text(
                                            text = currentPick.title,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Text(
                                            text = currentPick.aiReason.ifBlank {
                                                "Seleccionada especialmente según tu historial de visualización."
                                            },
                                            color = com.zuekotv.app.ui.theme.ZuekoSky,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 17.sp,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        if (currentPick.synopsis.isNotBlank()) {
                                            Text(
                                                text = currentPick.synopsis,
                                                color = ZuekoTextSecondary,
                                                fontSize = 12.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pick != null && !isLoading) {
                        GlassButton(
                            text = "⚡ Reproducir Mejor URL IA",
                            icon = ZuekoIcons.SaturnOrb,
                            accent = true,
                            modifier = Modifier.focusRequester(playFocus),
                            onClick = { onPlayBestUrlAi(pick) }
                        )
                        GlassButton(
                            text = "Ver Ficha / Fuentes",
                            onClick = { onOpenFullSheet(pick) }
                        )
                    }
                    GlassButton(
                        text = "Girar otra vez",
                        icon = Icons.Default.Refresh,
                        enabled = !isLoading,
                        onClick = {
                            spinTick++
                            onSpinAgain()
                        }
                    )
                    GlassButton(text = "Cerrar", onClick = onDismiss)
                }
            }
        }
    }
}
