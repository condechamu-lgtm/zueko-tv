package com.zuekotv.app.ui.screens

import android.view.LayoutInflater
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.zuekotv.app.R
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.ChannelViewMode
import com.zuekotv.app.data.model.SmartFolderKind
import com.zuekotv.app.data.model.SmartFolderSummary
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoCyberGlass
import com.zuekotv.app.ui.theme.ZuekoCyberGlassElevated
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.ui.viewmodel.ChannelEpgNowNext
import com.zuekotv.app.util.SmartFolderClassifier
import com.zuekotv.app.util.StreamPlayerHttp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LiveTvScreen(
    smartFolders: List<SmartFolderSummary>,
    selectedSmartFolder: SmartFolderKind?,
    onSelectSmartFolder: (SmartFolderKind?) -> Unit,
    viewMode: ChannelViewMode,
    onSelectViewMode: (ChannelViewMode) -> Unit,
    recentStreamKeys: Set<String>,
    categories: List<String>,
    selectedCategory: String,
    viewingDeadFolder: Boolean,
    deadChannelCount: Int,
    channels: List<MediaItemEntity>,
    epgMap: Map<String, ChannelEpgNowNext>,
    onSelectCategory: (String) -> Unit,
    onToggleDeadFolder: (Boolean) -> Unit,
    onPlayChannel: (MediaItemEntity) -> Unit,
    onPlayMultiview: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onSetDeadSignal: (String, Boolean) -> Unit,
    isCategoryLocked: (String) -> Boolean,
    onOpenAddM3uDialog: () -> Unit = {},
    onSelectBestLiveUrlForTv: (MediaItemEntity?) -> Unit = {}
) {
    val isTv = LocalIsTvDevice.current
    val config = LocalConfiguration.current
    val canSplitScreen = isTv || config.screenWidthDp >= 640
    val nowMs = remember(epgMap) { System.currentTimeMillis() }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val visibleChannels = remember(channels, selectedSmartFolder, recentStreamKeys, viewingDeadFolder) {
        if (viewingDeadFolder || selectedSmartFolder == null || selectedSmartFolder == SmartFolderKind.ALL_LISTS) {
            channels
        } else {
            channels.filter { SmartFolderClassifier.matchesSmartFolder(it, selectedSmartFolder, recentStreamKeys) }
        }
    }

    var previewedZappingChannel by remember(visibleChannels) {
        mutableStateOf(visibleChannels.firstOrNull())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // Header + Always-Visible "+ Añadir Lista M3U" + "⚡ Mejor URL para TV" (Saturn icon) + 1-Tap View Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        viewingDeadFolder -> "Canales Caídos ($deadChannelCount)"
                        selectedSmartFolder != null -> "TV en Vivo • ${selectedSmartFolder.label}"
                        else -> "TV en Vivo"
                    },
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (viewingDeadFolder) {
                        "Ocultos por falla — toca ↻ para restaurar"
                    } else {
                        "${visibleChannels.size} canales • Carpetas Holográficas • Zapping ↑↓"
                    },
                    fontSize = 12.sp,
                    color = ZuekoTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlassButton(
                    text = "+ Añadir Lista M3U",
                    icon = androidx.compose.material.icons.Icons.Default.Add,
                    accent = true,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = onOpenAddM3uDialog
                )

                if (visibleChannels.isNotEmpty()) {
                    GlassButton(
                        text = "⚡ Mejor URL TV",
                        icon = ZuekoIcons.SaturnOrb,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp),
                        onClick = { onSelectBestLiveUrlForTv(previewedZappingChannel ?: visibleChannels.firstOrNull()) }
                    )
                }

                InstantChannelViewSwitcher(
                    currentMode = viewMode,
                    allowSplit = canSplitScreen,
                    onSelectMode = onSelectViewMode
                )

                GlassButton(
                    text = if (viewingDeadFolder) "Activos" else if (deadChannelCount > 0) "Caídos ($deadChannelCount)" else "Caídos",
                    icon = if (viewingDeadFolder) Icons.Default.Refresh else ZuekoIcons.SignalOff,
                    accent = viewingDeadFolder,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    onClick = { onToggleDeadFolder(!viewingDeadFolder) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Holographic 3D Smart Folders Strip
        if (!viewingDeadFolder && smartFolders.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(smartFolders, key = { "live_folder_${it.kind.name}" }) { summary ->
                    val isSel = selectedSmartFolder == summary.kind ||
                        (selectedSmartFolder == null && summary.kind == SmartFolderKind.ALL_LISTS)
                    HolographicFolderCard(
                        summary = summary,
                        selected = isSel,
                        compact = true,
                        onClick = {
                            if (summary.kind == SmartFolderKind.ALL_LISTS) {
                                onSelectSmartFolder(null)
                            } else {
                                onSelectSmartFolder(if (selectedSmartFolder == summary.kind) null else summary.kind)
                            }
                        },
                        modifier = Modifier.width(172.dp)
                    )
                }
            }
        }

        // Sub-Category Chips from M3U Playlists
        if (!viewingDeadFolder && categories.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 10.dp)
            ) {
                item(key = "cat_all") {
                    GlassFilterChip(
                        label = "Todas las categorías",
                        selected = selectedCategory.isEmpty(),
                        onClick = { onSelectCategory("") }
                    )
                }
                items(categories, key = { it }) { cat ->
                    val locked = isCategoryLocked(cat)
                    GlassFilterChip(
                        label = cat,
                        leadingTextBadge = if (locked) "🔒" else null,
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) }
                    )
                }
            }
        }

        if (visibleChannels.isEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Text(
                    text = when {
                        viewingDeadFolder -> "No tienes canales marcados como caídos."
                        selectedSmartFolder != null -> "No hay canales en la carpeta '${selectedSmartFolder.label}' actualmente. Elige 'Todas las Listas' o carga más fuentes M3U."
                        else -> "No hay canales en vivo cargados aún. Ve a 'Explorar → Listas M3U' o usa 'QR Celular' para cargar tu lista."
                    },
                    color = ZuekoTextSecondary,
                    modifier = Modifier.padding(22.dp)
                )
            }
        } else {
            val effectiveMode = if (viewMode == ChannelViewMode.ZAPPING_SPLIT && !canSplitScreen) {
                ChannelViewMode.COMPACT_PRO
            } else {
                viewMode
            }

            when (effectiveMode) {
                ChannelViewMode.GRID -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(
                            if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 90.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(visibleChannels, key = { _, ch -> ch.streamKey }) { index, channel ->
                            val epgKey = channel.epgChannelId.ifBlank { channel.cleanTitle }.lowercase()
                            val epgInfo = epgMap[epgKey] ?: epgMap[channel.title.lowercase()]
                            LiveChannelGridCapsuleCard(
                                channelNumber = index + 1,
                                channel = channel,
                                epg = epgInfo,
                                isTv = isTv,
                                onPlay = { onPlayChannel(channel) },
                                onToggleFavorite = { onToggleFavorite(channel) }
                            )
                        }
                    }
                }

                ChannelViewMode.COMPACT_PRO -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 90.dp)
                    ) {
                        itemsIndexed(visibleChannels, key = { _, ch -> ch.streamKey }) { index, channel ->
                            val epgKey = channel.epgChannelId.ifBlank { channel.cleanTitle }.lowercase()
                            val epgInfo = epgMap[epgKey] ?: epgMap[channel.title.lowercase()]

                            LiveChannelCompactProRow(
                                channelNumber = index + 1,
                                channel = channel,
                                epg = epgInfo,
                                nowMs = nowMs,
                                timeFmt = timeFmt,
                                inDeadFolder = viewingDeadFolder,
                                onPlay = { onPlayChannel(channel) },
                                onMultiview = { onPlayMultiview(channel) },
                                onToggleFavorite = { onToggleFavorite(channel) },
                                onToggleDead = { onSetDeadSignal(channel.streamKey, !viewingDeadFolder) }
                            )
                        }
                    }
                }

                ChannelViewMode.ZAPPING_SPLIT -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Left Column: Fast Zapping Channel List
                        LazyColumn(
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            contentPadding = PaddingValues(bottom = 80.dp)
                        ) {
                            itemsIndexed(visibleChannels, key = { _, ch -> "zap_${ch.streamKey}" }) { index, channel ->
                                val isPreviewing = previewedZappingChannel?.streamKey == channel.streamKey
                                GlassFocusableCard(
                                    selected = isPreviewing,
                                    focusScale = 1.02f,
                                    onClick = {
                                        if (isPreviewing) {
                                            onPlayChannel(channel)
                                        } else {
                                            previewedZappingChannel = channel
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "#${"%03d".format(index + 1)}",
                                            color = if (isPreviewing) ZuekoSky else ZuekoTextMuted,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp
                                        )
                                        MediaArtwork(
                                            imageUrl = channel.logoUrl,
                                            title = channel.cleanTitle.ifBlank { channel.title },
                                            contentScale = ContentScale.Fit,
                                            maxWidthPx = 100,
                                            maxHeightPx = 100,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = channel.cleanTitle.ifBlank { channel.title },
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = channel.category,
                                                color = ZuekoSky,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isPreviewing) {
                                            CyberNeonBadge(text = "EN PANTALLA", color = ZuekoEmerald)
                                        }
                                    }
                                }
                            }
                        }

                        // Right Pane: Live Mini-Preview & Instant Zapping Control Deck
                        val activePreview = previewedZappingChannel ?: visibleChannels.first()
                        val epgKey = activePreview.epgChannelId.ifBlank { activePreview.cleanTitle }.lowercase()
                        val epgInfo = epgMap[epgKey] ?: epgMap[activePreview.title.lowercase()]

                        SplitZappingLivePreviewDeck(
                            channel = activePreview,
                            epg = epgInfo,
                            onOpenFullscreen = { onPlayChannel(activePreview) },
                            onPrevChannel = {
                                val curIdx = visibleChannels.indexOfFirst { it.streamKey == activePreview.streamKey }
                                val prevIdx = if (curIdx <= 0) visibleChannels.lastIndex else curIdx - 1
                                previewedZappingChannel = visibleChannels[prevIdx]
                            },
                            onNextChannel = {
                                val curIdx = visibleChannels.indexOfFirst { it.streamKey == activePreview.streamKey }
                                val nextIdx = (curIdx + 1) % visibleChannels.size
                                previewedZappingChannel = visibleChannels[nextIdx]
                            },
                            onToggleFavorite = { onToggleFavorite(activePreview) },
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

/**
 * 1-Tap Segmented Switcher for Cuadrícula / Lista Compacta Pro / Zapping Rápido.
 */
@Composable
fun InstantChannelViewSwitcher(
    currentMode: ChannelViewMode,
    allowSplit: Boolean,
    onSelectMode: (ChannelViewMode) -> Unit
) {
    val modes = remember(allowSplit) {
        if (allowSplit) ChannelViewMode.entries
        else listOf(ChannelViewMode.GRID, ChannelViewMode.COMPACT_PRO)
    }

    GlassPanel(shape = RoundedCornerShape(50)) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            modes.forEach { mode ->
                val selected = currentMode == mode
                val icon = when (mode) {
                    ChannelViewMode.GRID -> ZuekoIcons.GridView
                    ChannelViewMode.COMPACT_PRO -> ZuekoIcons.CompactListView
                    ChannelViewMode.ZAPPING_SPLIT -> ZuekoIcons.SplitZappingView
                }
                GlassFocusableCard(
                    selected = selected,
                    shape = RoundedCornerShape(50),
                    focusScale = 1.04f,
                    onClick = { onSelectMode(mode) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = mode.label,
                            tint = if (selected) Color.White else ZuekoSky,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = mode.shortLabel,
                            color = if (selected) Color.White else ZuekoTextSecondary,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * View 1: Vista Cuadrícula (Compact 108.dp capsule on Android TV so 3+ full rows fit simultaneously,
 * comfortable 3-column card on Mobile).
 */
@Composable
private fun LiveChannelGridCapsuleCard(
    channelNumber: Int,
    channel: MediaItemEntity,
    epg: ChannelEpgNowNext?,
    isTv: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val displayTitle = channel.cleanTitle.ifBlank { channel.title }
    GlassFocusableCard(
        onClick = onPlay,
        shape = RoundedCornerShape(if (isTv) 10.dp else 18.dp),
        focusScale = TvVisualDensitySpec.TV_FOCUS_SCALE
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isTv) 7.dp else 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isTv) 4.dp else 7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${"%03d".format(channelNumber)}",
                    color = ZuekoSky,
                    fontSize = if (isTv) 9.sp else 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(ZuekoEmerald)
                    )
                    if (!isTv) {
                        GlassIconButton(
                            icon = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorito",
                            tint = if (channel.isFavorite) ZuekoRose else ZuekoTextMuted,
                            buttonSize = 24.dp,
                            iconSize = 13.dp,
                            onClick = onToggleFavorite
                        )
                    }
                }
            }

            MediaArtwork(
                imageUrl = channel.logoUrl,
                title = displayTitle,
                contentScale = ContentScale.Fit,
                maxWidthPx = 160,
                maxHeightPx = 160,
                modifier = Modifier
                    .size(if (isTv) 52.dp else 68.dp)
                    .clip(RoundedCornerShape(if (isTv) 10.dp else 14.dp))
            )

            Text(
                text = displayTitle,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = if (isTv) 11.sp else 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            if (!isTv) {
                Text(
                    text = epg?.current?.title?.takeIf { it.isNotBlank() } ?: channel.category,
                    color = if (epg?.current != null) ZuekoEmerald else ZuekoTextSecondary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * View 2: Vista Lista Compacta Pro (Channel Number + Crisp Logo + Clean Name + Category + Live Status).
 */
@Composable
private fun LiveChannelCompactProRow(
    channelNumber: Int,
    channel: MediaItemEntity,
    epg: ChannelEpgNowNext?,
    nowMs: Long,
    timeFmt: SimpleDateFormat,
    inDeadFolder: Boolean,
    onPlay: () -> Unit,
    onMultiview: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleDead: () -> Unit
) {
    val displayTitle = channel.cleanTitle.ifBlank { channel.title }
    GlassFocusableCard(
        onClick = onPlay,
        focusScale = 1.015f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ZuekoCyberGlassElevated)
                    .border(1.dp, ZuekoViolet.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "%03d".format(channelNumber),
                    color = ZuekoSky,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.width(10.dp))

            MediaArtwork(
                imageUrl = channel.logoUrl,
                title = displayTitle,
                contentScale = ContentScale.Fit,
                maxWidthPx = 120,
                maxHeightPx = 120,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
            )

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = displayTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!inDeadFolder) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ZuekoEmerald.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text("● EN VIVO", color = ZuekoEmerald, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                Text(
                    text = channel.category,
                    color = ZuekoSky,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val currentProg = epg?.current
                if (currentProg != null) {
                    val rangeStr = "${timeFmt.format(Date(currentProg.startTimeMs))} - ${timeFmt.format(Date(currentProg.endTimeMs))}"
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Ahora ($rangeStr): ${currentProg.title}",
                        color = ZuekoEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { epg.progressFraction(nowMs) },
                        color = ZuekoCyan,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }

            Spacer(Modifier.width(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!inDeadFolder) {
                    GlassIconButton(
                        icon = ZuekoIcons.Multiview,
                        contentDescription = "Multivista",
                        tint = ZuekoCyan,
                        buttonSize = 32.dp,
                        iconSize = 17.dp,
                        onClick = onMultiview
                    )
                }
                GlassIconButton(
                    icon = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorito",
                    tint = if (channel.isFavorite) ZuekoRose else ZuekoTextSecondary,
                    buttonSize = 32.dp,
                    iconSize = 17.dp,
                    onClick = onToggleFavorite
                )
                GlassIconButton(
                    icon = if (inDeadFolder) Icons.Default.Refresh else ZuekoIcons.SignalOff,
                    contentDescription = if (inDeadFolder) "Restaurar canal" else "Mover a Caídos",
                    tint = if (inDeadFolder) ZuekoEmerald else ZuekoAmber,
                    buttonSize = 32.dp,
                    iconSize = 17.dp,
                    onClick = onToggleDead
                )
            }
        }
    }
}

/**
 * View 3: Vista Zapping Rápido (Split-Screen Live Mini-Preview & Instant Control Deck for TV/Tablet).
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun SplitZappingLivePreviewDeck(
    channel: MediaItemEntity,
    epg: ChannelEpgNowNext?,
    onOpenFullscreen: () -> Unit,
    onPrevChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var miniPreviewActive by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }

    val miniPlayer = remember(miniPreviewActive) {
        if (!miniPreviewActive) null
        else {
            val renderers = DefaultRenderersFactory(context)
                .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
                .setEnableDecoderFallback(true)
            val loadCtrl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(8_000, 22_000, 1_500, 2_500)
                .build()
            val okFactory = OkHttpDataSource.Factory(StreamPlayerHttp.streamingOkHttpClient)
                .setUserAgent(StreamPlayerHttp.DEFAULT_IPTV_USER_AGENT)
            ExoPlayer.Builder(context, renderers)
                .setMediaSourceFactory(DefaultMediaSourceFactory(okFactory))
                .setLoadControl(loadCtrl)
                .build()
        }
    }

    LaunchedEffect(miniPlayer, channel.streamKey) {
        val player = miniPlayer ?: return@LaunchedEffect
        val spec = StreamPlayerHttp.parseStreamSpec(channel.streamUrl, channel.userAgent)
        val okFactory = OkHttpDataSource.Factory(StreamPlayerHttp.streamingOkHttpClient)
            .setUserAgent(spec.userAgent)
            .setDefaultRequestProperties(spec.headers)
        val src = DefaultMediaSourceFactory(okFactory).createMediaSource(MediaItem.fromUri(spec.cleanUrl))
        player.setMediaSource(src)
        player.volume = if (isMuted) 0f else 1f
        player.playWhenReady = true
        player.prepare()
    }

    LaunchedEffect(miniPlayer, isMuted) {
        miniPlayer?.volume = if (isMuted) 0f else 1f
    }

    DisposableEffect(miniPlayer) {
        onDispose {
            miniPlayer?.release()
        }
    }

    GlassPanel(
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Video Mini-Window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
                    .border(1.dp, ZuekoSky.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (miniPlayer != null) {
                    AndroidView(
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(R.layout.zueko_exoplayer_surface, null) as PlayerView).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                player = miniPlayer
                            }
                        },
                        update = { pv -> pv.player = miniPlayer },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    MediaArtwork(
                        imageUrl = channel.logoUrl,
                        title = channel.cleanTitle.ifBlank { channel.title },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(96.dp)
                    )
                }

                CyberNeonBadge(
                    text = "● VISTA PREVIA EN VIVO",
                    color = ZuekoEmerald,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
            }

            // Channel Info & EPG
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = channel.cleanTitle.ifBlank { channel.title },
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = epg?.current?.title?.let { "Ahora: $it" } ?: "Categoría: ${channel.category}",
                    color = ZuekoSky,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Quick Zapping Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassButton(
                    text = "Pantalla completa",
                    icon = Icons.Default.PlayArrow,
                    accent = true,
                    onClick = onOpenFullscreen
                )
                GlassIconButton(
                    icon = ZuekoIcons.ArrowUp,
                    contentDescription = "Canal anterior",
                    onClick = onPrevChannel
                )
                GlassIconButton(
                    icon = ZuekoIcons.ArrowDown,
                    contentDescription = "Siguiente canal",
                    onClick = onNextChannel
                )
                GlassIconButton(
                    icon = ZuekoIcons.AudioWave,
                    contentDescription = if (isMuted) "Activar sonido" else "Silenciar",
                    tint = if (isMuted) ZuekoAmber else ZuekoEmerald,
                    onClick = { isMuted = !isMuted }
                )
                GlassIconButton(
                    icon = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorito",
                    tint = if (channel.isFavorite) ZuekoRose else Color.White,
                    onClick = onToggleFavorite
                )
            }
        }
    }
}
