package com.zuekotv.app.ui.screens

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.imageLoader
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.model.TodayForYouMood
import com.zuekotv.app.data.model.TodayForYouPick
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.ui.components.CosmicNavIconCanvas
import com.zuekotv.app.ui.components.CosmicSideNavGlyph
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.SaturnOrbitLoader
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.util.SystemStorageAndMonitorHelper
import java.util.Locale

enum class ZuekoAiCenterSection(val label: String) {
    PLOT_SEARCH("🔎 Trama IA"),
    WHAT_TO_WATCH("✨ ¿Qué ver hoy?"),
    DOCTOR_AI("🩺 Doctor Zueko AI")
}

/**
 * v1.4.0 PRO — Unified "Centro Zueko AI" Hub (Instant 1-click access from Side Rail, Top Bar `IA` chip, or Tab):
 *  1) 🪐 Ruleta Orbital IA
 *  2) 🔎 Buscador por Descripción de Trama (Voice + Natural Language)
 *  3) ✨ ¿Qué ver hoy? (chips: Auto, Acción, Suspenso, Corta < 95m, Familia)
 *  4) ⚡ Interruptor Auto-Play Mejor URL IA
 *  5) 🩺 Doctor Zueko AI (salud de addons, señales IPTV + caché 6h, RAM y `last_crash.txt`)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZuekoAiCenterModal(
    initialSection: ZuekoAiCenterSection = ZuekoAiCenterSection.WHAT_TO_WATCH,
    // 1) Ruleta Orbital IA
    onOpenContextualRoulette: () -> Unit,
    // 2) Buscador por Trama
    query: String,
    onQueryChange: (String) -> Unit,
    isSearchingAi: Boolean,
    answerText: String,
    matchedVodItems: List<VodCatalogCardItem>,
    matchedM3uItems: List<MediaItemEntity>,
    onAskPlotQuery: (String) -> Unit,
    onStartVoiceInput: () -> Unit,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onPlayM3uItem: (MediaItemEntity) -> Unit,
    // 3) ¿Qué ver hoy?
    todayMood: TodayForYouMood,
    todayPicks: List<TodayForYouPick>,
    isLoadingTodayPicks: Boolean,
    onSelectTodayMood: (TodayForYouMood) -> Unit,
    onRefreshTodayPicks: () -> Unit,
    onOpenTodayPick: (TodayForYouPick) -> Unit,
    // 4) Auto-Play Mejor URL IA
    autoPlayBestUrlAi: Boolean,
    onToggleAutoPlayBestUrlAi: (Boolean) -> Unit,
    // 5) Doctor Zueko AI
    vodAddons: List<VodAddonEntity>,
    iptvActiveChannelsCount: Int,
    iptvDeadCachedUrlsCount: Int,
    torrentCacheBytes: Long,
    lastCrashReport: String,
    onRefreshLastCrash: () -> Unit,
    onClearLastCrash: () -> Unit,
    onRunSmartSignalDoctor: () -> Unit,
    onClearCachesAndRam: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isTv = LocalIsTvDevice.current
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    val primaryFocus = remember { FocusRequester() }
    var ramSampleTick by remember { mutableIntStateOf(0) }

    val (usedRamMb, totalRamMb) = remember(ramSampleTick) {
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(mi)
            val total = (mi.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
            val used = ((mi.totalMem - mi.availMem) / (1024L * 1024L)).coerceAtLeast(1L)
            used to total
        }.getOrDefault(0L to 0L)
    }

    LaunchedEffect(activeSection) {
        if (activeSection == ZuekoAiCenterSection.DOCTOR_AI) {
            onRefreshLastCrash()
        }
    }

    LaunchedEffect(Unit) {
        if (isTv) {
            kotlinx.coroutines.delay(60L)
            runCatching { primaryFocus.requestFocus() }
        }
    }

    val curatedMoods = remember {
        listOf(
            TodayForYouMood.AUTO to "✨ Auto",
            TodayForYouMood.ACTION to "🔥 Acción",
            TodayForYouMood.SUSPENSE to "🕵️ Suspenso",
            TodayForYouMood.SHORT_UNDER_95 to "⏱ Corta < 95m",
            TodayForYouMood.FAMILY to "👨‍👩‍👧 Familia"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassPanel(
            modifier = Modifier
                .fillMaxWidth(if (isTv) 0.88f else 0.96f)
                .heightIn(max = if (isTv) 510.dp else 680.dp)
                .padding(12.dp),
            shape = RoundedCornerShape(26.dp),
            extraOpacityBoost = 0.64f
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header + Quick 1-Click Action Bar (Ruleta Orbital IA + Auto-Play Mejor URL IA Switch)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CosmicNavIconCanvas(
                            glyph = CosmicSideNavGlyph.GLOWING_SATURN_AI,
                            highlighted = true,
                            modifier = Modifier.size(30.dp)
                        )
                        Column {
                            Text(
                                text = "Centro Zueko AI",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp
                            )
                            Text(
                                text = "Ruleta Orbital • Buscador de Trama • ¿Qué ver hoy? • Doctor Zueko AI",
                                color = ZuekoCyan,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    GlassIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Cerrar Centro Zueko AI",
                        onClick = onDismiss
                    )
                }

                // Instant 1-Click Top Row: [1) Ruleta Orbital IA] + [4) Interruptor Auto-Play Mejor URL IA] + [2/3/5 Section Tabs]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassButton(
                        text = "🪐 1. Girar Ruleta Orbital IA",
                        accent = true,
                        modifier = Modifier.focusRequester(primaryFocus),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        onClick = {
                            onDismiss()
                            onOpenContextualRoulette()
                        }
                    )

                    ZuekoAiCenterSection.entries.forEach { sec ->
                        GlassFilterChip(
                            label = sec.label,
                            selected = activeSection == sec,
                            onClick = { activeSection = sec }
                        )
                    }

                    // 4) Interruptor Auto-Play Mejor URL IA (1-click toggle)
                    GlassFocusableCard(
                        onClick = { onToggleAutoPlayBestUrlAi(!autoPlayBestUrlAi) },
                        selected = autoPlayBestUrlAi,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (autoPlayBestUrlAi) "⚡ Auto-Play Mejor URL IA: ON" else "⚡ Auto-Play Mejor URL IA: OFF",
                                color = if (autoPlayBestUrlAi) ZuekoEmerald else Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                // Active Section Content
                when (activeSection) {
                    ZuekoAiCenterSection.WHAT_TO_WATCH -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    curatedMoods.forEach { (mood, chipText) ->
                                        GlassFilterChip(
                                            label = chipText,
                                            selected = todayMood == mood,
                                            onClick = { onSelectTodayMood(mood) }
                                        )
                                    }
                                }
                                GlassButton(
                                    text = "🔄 Nuevas",
                                    icon = Icons.Default.Refresh,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    onClick = onRefreshTodayPicks
                                )
                            }

                            if (isLoadingTodayPicks) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    SaturnOrbitLoader(size = 26.dp)
                                    Text("Analizando tu ADN Cinéfilo con Zueko AI...", color = Color.White, fontSize = 13.sp)
                                }
                            } else if (todayPicks.isEmpty()) {
                                Text(
                                    text = "Pulsa '🔄 Nuevas' o elige un estado de ánimo para generar recomendaciones al instante.",
                                    color = ZuekoTextSecondary,
                                    fontSize = 13.sp
                                )
                            } else {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    items(todayPicks, key = { "ai_hub_pick_${it.key}" }) { pick ->
                                        GlassFocusableCard(
                                            onClick = {
                                                onDismiss()
                                                onOpenTodayPick(pick)
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.width(220.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                MediaArtwork(
                                                    imageUrl = pick.posterUrl.ifBlank { pick.backdropUrl },
                                                    title = pick.title,
                                                    modifier = Modifier
                                                        .width(68.dp)
                                                        .height(98.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = pick.title,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 13.sp,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = pick.reasonTodayEs,
                                                        color = ZuekoSky,
                                                        fontSize = 10.5.sp,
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
                    }

                    ZuekoAiCenterSection.PLOT_SEARCH -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Describe la trama aunque no recuerdes el nombre (ej. \"película de un astronauta atrapado en Marte\" o \"canal de noticias de Colombia\"):",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = query,
                                    onValueChange = onQueryChange,
                                    placeholder = {
                                        Text("Escribe o dicta la descripción de la trama...", color = ZuekoTextMuted, fontSize = 13.sp)
                                    },
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(Icons.Default.Search, contentDescription = null, tint = ZuekoCyan)
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ZuekoCyan,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                GlassIconButton(
                                    icon = ZuekoIcons.Microphone,
                                    contentDescription = "Dictar por voz",
                                    tint = ZuekoCyan,
                                    onClick = onStartVoiceInput
                                )
                                GlassButton(
                                    text = if (isSearchingAi) "Buscando..." else "Buscar IA",
                                    accent = true,
                                    enabled = !isSearchingAi && query.trim().length >= 2,
                                    onClick = { onAskPlotQuery(query) }
                                )
                            }

                            if (isSearchingAi) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SaturnOrbitLoader(size = 26.dp)
                                    Text("Zueko AI está identificando títulos y canales...", color = Color.White, fontSize = 13.sp)
                                }
                            } else {
                                if (answerText.isNotBlank()) {
                                    GlassPanel(modifier = Modifier.fillMaxWidth(), extraOpacityBoost = 0.14f) {
                                        Text(
                                            text = answerText,
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                                if (matchedVodItems.isNotEmpty()) {
                                    Text("🎬 Coincidencias en Stremio (${matchedVodItems.size})", color = ZuekoCyan, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(matchedVodItems, key = { "plot_vod_${it.effectiveId}" }) { card ->
                                            GlassFocusableCard(
                                                onClick = { onOpenVodItem(card) },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.width(126.dp)
                                            ) {
                                                Column(modifier = Modifier.padding(6.dp)) {
                                                    MediaArtwork(
                                                        imageUrl = card.posterUrl.ifBlank { card.backdropUrl },
                                                        title = card.title,
                                                        modifier = Modifier.fillMaxWidth().height(145.dp).clip(RoundedCornerShape(8.dp))
                                                    )
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(card.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                                if (matchedM3uItems.isNotEmpty()) {
                                    Text("📡 Coincidencias en Listas M3U (${matchedM3uItems.size})", color = ZuekoAmber, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(matchedM3uItems, key = { "plot_m3u_${it.streamKey}" }) { item ->
                                            GlassFocusableCard(
                                                onClick = { onPlayM3uItem(item) },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.width(150.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    MediaArtwork(
                                                        imageUrl = item.logoUrl,
                                                        title = item.title,
                                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp))
                                                    )
                                                    Text(item.cleanTitle.ifBlank { item.title }, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ZuekoAiCenterSection.DOCTOR_AI -> {
                        val activeAddons = vodAddons.count { it.isEnabled }
                        var cacheStats by remember {
                            mutableStateOf(com.zuekotv.app.util.SmartCacheUsageSnapshot())
                        }
                        LaunchedEffect(torrentCacheBytes, ramSampleTick) {
                            if (ramSampleTick > 0) {
                                kotlinx.coroutines.delay(450L)
                            }
                            cacheStats = com.zuekotv.app.util.SmartCacheCleaner.measureUsage(
                                context = context,
                                reportedTorrentBytes = torrentCacheBytes
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DoctorMetricPill(
                                    title = "Complementos Stremio",
                                    value = "$activeAddons / ${vodAddons.size} activos",
                                    accent = ZuekoViolet
                                )
                                DoctorMetricPill(
                                    title = "Señales IPTV Activas",
                                    value = "$iptvActiveChannelsCount canales • $iptvDeadCachedUrlsCount en caché 6h",
                                    accent = ZuekoCyan
                                )
                                DoctorMetricPill(
                                    title = "Caché Imágenes (Coil) y Torrents",
                                    value = "Coil: ${cacheStats.coilImageCacheMbText} • Torrents: ${cacheStats.torrentBufferMbText}",
                                    accent = ZuekoEmerald
                                )
                                DoctorMetricPill(
                                    title = "Memoria RAM",
                                    value = "${usedRamMb} / ${totalRamMb} MB",
                                    accent = ZuekoSky
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GlassButton(
                                    text = "🧹 Liberar Caché",
                                    accent = true,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    onClick = {
                                        runCatching { context.imageLoader.memoryCache?.clear() }
                                        onClearCachesAndRam()
                                        ramSampleTick++
                                    }
                                )
                                GlassButton(
                                    text = "🩺 Analizar señales IPTV (6h caché)",
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    onClick = onRunSmartSignalDoctor
                                )
                                GlassButton(
                                    text = "Leer last_crash.txt",
                                    icon = Icons.Default.Refresh,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    onClick = onRefreshLastCrash
                                )
                                if (lastCrashReport.isNotBlank()) {
                                    GlassButton(
                                        text = "Limpiar registro",
                                        icon = Icons.Default.Delete,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                        onClick = onClearLastCrash
                                    )
                                }
                            }

                            GlassPanel(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                extraOpacityBoost = 0.22f
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (lastCrashReport.isBlank()) {
                                            "✅ Diagnóstico last_crash.txt: Cero cierres inesperados registrados en esta instalación."
                                        } else {
                                            "⚠ Último stacktrace capturado (filesDir/last_crash.txt):"
                                        },
                                        color = if (lastCrashReport.isBlank()) ZuekoEmerald else ZuekoAmber,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    if (lastCrashReport.isNotBlank()) {
                                        Text(
                                            text = lastCrashReport.take(2_400),
                                            color = Color.White.copy(alpha = 0.88f),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.5.sp,
                                            maxLines = 12,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DoctorMetricPill(
    title: String,
    value: String,
    accent: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xD90A1024))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = ZuekoTextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            Text(value, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
