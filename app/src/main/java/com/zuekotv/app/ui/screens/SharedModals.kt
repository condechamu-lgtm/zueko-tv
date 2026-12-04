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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.zuekotv.app.data.model.AiRecommendation
import com.zuekotv.app.data.model.RouletteFilterMode
import com.zuekotv.app.data.model.RoulettePick
import com.zuekotv.app.data.model.UpdateReleaseInfo
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.player.formatDurationMs
import com.zuekotv.app.ui.theme.LocalDynamicAccentColor
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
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
    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(extraOpacityBoost = 0.58f, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "QR Celular → ZUEKO TV",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Escanea este Código QR desde tu celular (en la misma red Wi-Fi) para enviar listas M3U, Extensiones VOD (manifest.json), fondos o restaurar tu configuración (.json).",
                    color = ZuekoTextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))

                if (qrBitmap != null) {
                    Box(
                        modifier = Modifier
                            .size(210.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Código QR ZUEKO TV",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    CircularProgressIndicator(color = dynAccent)
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = serverUrl.ifBlank { "Iniciando servidor local..." },
                    color = dynAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                if (recentLogs.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        recentLogs.take(3).forEach { log ->
                            Text("✓ $log", color = ZuekoEmerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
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
                        if (savedProgressMs > 5_000L) {
                            GlassButton(
                                text = "Continuar (${formatDurationMs(savedProgressMs)})",
                                icon = Icons.Default.PlayArrow,
                                accent = true,
                                onClick = onPlayDirect
                            )
                            GlassButton(
                                text = "Desde el inicio",
                                onClick = onPlayFromStart
                            )
                        } else {
                            GlassButton(
                                text = "Reproducir ahora",
                                icon = Icons.Default.PlayArrow,
                                accent = true,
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
                        text = if (item.isFavorite) "En Mi Lista" else "+ Mi Lista",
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
 * Smart "¿Qué veo hoy?" Roulette Dialog (7.0+ Movies/Series from Active Catalog & Mi Lista + Optional Groq AI).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhatToWatchAiDialog(
    currentRoulettePick: RoulettePick?,
    rouletteFilter: RouletteFilterMode,
    onSelectRouletteFilter: (RouletteFilterMode) -> Unit,
    onSpinRouletteAgain: () -> Unit,
    onWatchRoulettePick: (RoulettePick) -> Unit,
    hasGroqKey: Boolean,
    recommendations: List<AiRecommendation>,
    isLoading: Boolean,
    errorText: String,
    onSelectMood: (String) -> Unit,
    onPlayRecommendation: (AiRecommendation) -> Unit,
    onDismiss: () -> Unit
) {
    val isTv = LocalIsTvDevice.current
    val dynAccent = LocalDynamicAccentColor.current
    var useAiTab by remember { mutableStateOf(false) }
    var spinCounter by remember { mutableIntStateOf(0) }
    val watchNowFocus = remember { FocusRequester() }

    LaunchedEffect(currentRoulettePick?.key, useAiTab) {
        if (!useAiTab && currentRoulettePick != null && isTv) {
            delay(80L)
            runCatching { watchNowFocus.requestFocus() }
        }
    }

    val moods = listOf(
        "Sorpréndeme hoy",
        "Acción y suspenso",
        "Para ver en familia",
        "Comedia ligera",
        "Ciencia ficción"
    )
    var activeMood by remember { mutableStateOf(moods.first()) }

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
                            text = if (useAiTab) "✨ ¿Qué veo hoy? (Groq AI)" else "🎲 Ruleta ¿Qué veo hoy?",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = if (useAiTab) {
                                "Recomendaciones generadas por IA sobre tus listas M3U"
                            } else {
                                "Sorteo inteligente entre joyas mejor valoradas (★ 7.0+) y Mi Lista"
                            },
                            color = dynAccent,
                            fontSize = 12.sp
                        )
                    }

                    if (hasGroqKey) {
                        GlassFilterChip(
                            label = if (useAiTab) "Usar Ruleta" else "Modo IA",
                            selected = useAiTab,
                            onClick = {
                                val next = !useAiTab
                                useAiTab = next
                                if (next && recommendations.isEmpty()) {
                                    onSelectMood(activeMood)
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (!useAiTab) {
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

                    Spacer(Modifier.height(14.dp))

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
                                    text = "No hay títulos disponibles en esta categoría todavía. Prueba el filtro 'Todo (7.0+)' o agrega películas a Mi Lista.",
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

                                        if (pick.genre.isNotBlank() || pick.sourceLabel.isNotBlank()) {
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

                                        Text(
                                            text = pick.synopsis.ifBlank { "Recomendación destacada lista para disfrutar en ZUEKO TV." },
                                            color = ZuekoTextSecondary,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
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
                        if (currentRoulettePick != null) {
                            GlassButton(
                                text = "Ver ahora",
                                icon = Icons.Default.PlayArrow,
                                accent = true,
                                modifier = Modifier.focusRequester(watchNowFocus),
                                onClick = { onWatchRoulettePick(currentRoulettePick) }
                            )
                        }
                        GlassButton(
                            text = "Girar otra vez",
                            icon = Icons.Default.Refresh,
                            onClick = {
                                spinCounter++
                                onSpinRouletteAgain()
                            }
                        )
                        GlassButton(
                            text = "Cerrar",
                            onClick = onDismiss
                        )
                    }
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        moods.forEach { mood ->
                            GlassFilterChip(
                                label = mood,
                                selected = activeMood == mood,
                                onClick = {
                                    activeMood = mood
                                    onSelectMood(mood)
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    when {
                        isLoading -> {
                            Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = dynAccent)
                            }
                        }
                        errorText.isNotBlank() -> {
                            Text(errorText, color = ZuekoAmber, fontSize = 13.sp)
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.heightIn(max = 300.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(recommendations, key = { it.streamKey }) { rec ->
                                    GlassFocusableCard(
                                        onClick = { onPlayRecommendation(rec) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Text(
                                                text = "${rec.title} (${rec.mediaType.label})",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                            Text(
                                                text = rec.reason,
                                                color = dynAccent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (rec.synopsisEs.isNotBlank()) {
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = rec.synopsisEs,
                                                    color = ZuekoTextSecondary,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    GlassButton(text = "Cerrar", onClick = onDismiss, modifier = Modifier.align(Alignment.End))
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
                            text = "Actualizar ahora",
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
