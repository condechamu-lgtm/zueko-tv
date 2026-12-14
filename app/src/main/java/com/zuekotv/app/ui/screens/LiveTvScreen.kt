package com.zuekotv.app.ui.screens

import android.view.LayoutInflater
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.focusProperties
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
import com.zuekotv.app.data.local.PlaylistSourceContentCounts
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.SeriesGroupSummary
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine
import com.zuekotv.app.data.model.ChannelViewMode
import com.zuekotv.app.data.model.M3uExclusiveSubFilter
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.SmartFolderKind
import com.zuekotv.app.data.model.SmartFolderSummary
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.SaturnOrbitLoader
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.navigation.LocalNavigationFocusMemory
import com.zuekotv.app.ui.navigation.NavigationScreenKeys
import com.zuekotv.app.ui.navigation.rememberPersistedLazyListState
import com.zuekotv.app.ui.navigation.zuekoFocusRestorer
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

@OptIn(ExperimentalLayoutApi::class)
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
    onSelectBestLiveUrlForTv: (MediaItemEntity?) -> Unit = {},
    // Exclusive "Listas M3U" Hub extensions (v1.2.3)
    m3uSubFilter: M3uExclusiveSubFilter = M3uExclusiveSubFilter.LIVE_TV,
    onSelectM3uSubFilter: (M3uExclusiveSubFilter) -> Unit = {},
    m3uSources: List<PlaylistSourceEntity> = emptyList(),
    playlistCountsMap: Map<Long, PlaylistSourceContentCounts> = emptyMap(),
    selectedPlaylistScopeId: Long = M3uPlaylistIsolationEngine.ALL_ACTIVE_PLAYLISTS_SCOPE,
    onSelectPlaylistScope: (Long) -> Unit = {},
    isSyncingSources: Boolean = false,
    onToggleSourceEnabled: (PlaylistSourceEntity) -> Unit = {},
    onSetSourceEnabled: (PlaylistSourceEntity, Boolean) -> Unit = { src, _ -> onToggleSourceEnabled(src) },
    onEnableOnlySource: (PlaylistSourceEntity) -> Unit = {},
    onRefreshSource: (PlaylistSourceEntity) -> Unit = {},
    onDeleteSource: (PlaylistSourceEntity) -> Unit = {},
    m3uMovies: List<MediaItemEntity> = emptyList(),
    onOpenM3uMovieDetail: (MediaItemEntity) -> Unit = {},
    m3uSeriesGroups: List<SeriesGroupSummary> = emptyList(),
    activeM3uSeriesGroup: SeriesGroupSummary? = null,
    activeM3uSeriesEpisodes: List<MediaItemEntity> = emptyList(),
    watchProgressMap: Map<String, WatchProgressEntity> = emptyMap(),
    onOpenM3uSeriesGroup: (SeriesGroupSummary) -> Unit = {},
    onCloseM3uSeriesGroup: () -> Unit = {},
    onToggleM3uEpisodeWatched: (MediaItemEntity, Boolean) -> Unit = { _, _ -> },
    m3uFavorites: List<MediaItemEntity> = emptyList(),
    isCheckingDeadChannels: Boolean = false,
    deadCheckProgressText: String = "",
    onCheckAndHideDeadChannels: () -> Unit = {},
    // v1.3.0: built-in "🇨🇴 TV Colombia (En Vivo)" (lives ONLY inside Listas M3U)
    colombiaChannelCount: Int = 0,
    colombiaContent: @Composable (searchQuery: String) -> Unit = {},
    // v1.4.0 PRO: Image 5 Exclusive 3-Row Neon Spheres Hub (🇨🇴 TV Colombia + 🌎 TV Latina + ⭐ TV Premium)
    neonSpheresHubContent: (@Composable (searchQuery: String) -> Unit)? = null,
    // v1.4.8 Off-Main-Thread Pre-Grouped M3U Snapshot (Dispatchers.Default)
    preGroupedSnapshot: M3uGroupedTabSnapshot? = null,
    externalM3uSearchQuery: String? = null,
    onExternalM3uSearchQueryChange: ((String) -> Unit)? = null,
    onSelectM3uFolderInViewModel: ((folderMemoryScopeKey: String, folderName: String) -> Unit)? = null
) {
    val focusStore = LocalNavigationFocusMemory.current
    var prevM3uSeriesKey by remember {
        mutableStateOf(activeM3uSeriesGroup?.let { "${it.sourceId}:${it.seriesName}" })
    }
    LaunchedEffect(activeM3uSeriesGroup?.sourceId, activeM3uSeriesGroup?.seriesName) {
        val currentKey = activeM3uSeriesGroup?.let { "${it.sourceId}:${it.seriesName}" }
        if (!prevM3uSeriesKey.isNullOrBlank() && currentKey.isNullOrBlank() &&
            m3uSubFilter == M3uExclusiveSubFilter.SERIES_M3U
        ) {
            focusStore?.requestReturnFocusRestore(
                NavigationScreenKeys.m3uAddedList(M3uExclusiveSubFilter.SERIES_M3U)
            )
        }
        prevM3uSeriesKey = currentKey
    }

    if (m3uSubFilter == M3uExclusiveSubFilter.SERIES_M3U && activeM3uSeriesGroup != null) {
        M3uSeriesEpisodesNeonSpheresView(
            group = activeM3uSeriesGroup,
            localEpisodes = activeM3uSeriesEpisodes,
            watchProgressMap = watchProgressMap,
            onBack = onCloseM3uSeriesGroup,
            onPlayEpisode = onPlayChannel,
            onToggleWatched = onToggleM3uEpisodeWatched
        )
        return
    }

    LaunchedEffect(selectedCategory) {
        if (selectedCategory.isNotEmpty()) {
            onSelectCategory("")
        }
    }

    val isTv = LocalIsTvDevice.current
    val topSubTabsListState = rememberPersistedLazyListState("m3u_top_subtabs_h", focusStore)

    var showPlaylistManager by remember { mutableStateOf(false) }
    var showM3uSearch by remember {
        mutableStateOf(focusStore?.getBooleanState("m3u_show_search", false) ?: false)
    }
    var localM3uSearchQuery by remember {
        mutableStateOf(focusStore?.getStringState("m3u_search_query", "") ?: "")
    }
    val m3uSearchQuery = externalM3uSearchQuery ?: localM3uSearchQuery
    val updateM3uSearchQuery: (String) -> Unit = { next ->
        localM3uSearchQuery = next
        focusStore?.setStringState("m3u_search_query", next)
        onExternalM3uSearchQueryChange?.invoke(next)
    }
    LaunchedEffect(showM3uSearch) {
        focusStore?.setBooleanState("m3u_show_search", showM3uSearch)
    }

    val enabledSources = remember(m3uSources) {
        m3uSources.filter { it.isEnabled }
    }
    val effectiveScopeId = remember(m3uSources, selectedPlaylistScopeId) {
        M3uPlaylistIsolationEngine.resolveEffectivePlaylistScope(m3uSources, selectedPlaylistScopeId)
    }
    val activeScopedSource = remember(enabledSources, effectiveScopeId) {
        if (enabledSources.size == 1) enabledSources.first()
        else enabledSources.firstOrNull { it.id == effectiveScopeId }
    }
    val playlistNamesById = remember(m3uSources) {
        m3uSources.associate { it.id to it.name }
    }

    val hideDefaultPublicIptvRows = remember(m3uSubFilter, m3uSources.size, channels.size, viewingDeadFolder) {
        M3uFolderGroupingEngine.shouldHideDefaultPublicIptvRows(
            subFilter = m3uSubFilter,
            userM3uSourceCount = m3uSources.size,
            userLiveChannelCount = channels.size,
            viewingDeadFolder = viewingDeadFolder
        )
    }

    // When MainViewModel supplies preGroupedSnapshot (Dispatchers.Default), skip all Main-Thread list mapping!
    val hasOffThreadGrouping = preGroupedSnapshot != null
    val liveSphereEntries = remember(hasOffThreadGrouping, channels, epgMap, playlistNamesById) {
        if (hasOffThreadGrouping) emptyList() else M3uFolderGroupingEngine.fromMediaItems(channels, epgMap, playlistNamesById)
    }
    val movieSphereEntries = remember(hasOffThreadGrouping, m3uMovies, playlistNamesById) {
        if (hasOffThreadGrouping) emptyList() else M3uFolderGroupingEngine.fromMediaItems(m3uMovies, emptyMap(), playlistNamesById)
    }
    val seriesSphereEntries = remember(hasOffThreadGrouping, m3uSeriesGroups, playlistNamesById) {
        if (hasOffThreadGrouping) emptyList() else M3uFolderGroupingEngine.fromSeriesGroups(m3uSeriesGroups, playlistNamesById)
    }
    val favoriteSphereEntries = remember(hasOffThreadGrouping, m3uFavorites, epgMap, playlistNamesById) {
        if (hasOffThreadGrouping) emptyList() else M3uFolderGroupingEngine.fromMediaItems(m3uFavorites, epgMap, playlistNamesById)
    }

    val openPlaylistManagerAction: (() -> Unit)? = if (m3uSources.isNotEmpty()) {
        { showPlaylistManager = true }
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = 14.dp,
                vertical = if (isTv) TvVisualDensitySpec.TV_FILTER_BAR_VERTICAL_PAD_DP.dp else 10.dp
            ),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 5.dp else 8.dp)
    ) {
        if (isTv) {
            // 0. Quick Active-Playlists D-Pad Chip Bar ABOVE the M3U Tabs on Android TV
            if (m3uSources.isNotEmpty()) {
                M3uActivePlaylistsQuickChipBar(
                    m3uSources = m3uSources,
                    enabledSources = enabledSources,
                    playlistCountsMap = playlistCountsMap,
                    effectiveScopeId = effectiveScopeId,
                    m3uSubFilter = m3uSubFilter,
                    showPlaylistManager = showPlaylistManager,
                    onSelectPlaylistScope = onSelectPlaylistScope,
                    onSelectM3uSubFilter = onSelectM3uSubFilter,
                    onTogglePlaylistManager = { showPlaylistManager = !showPlaylistManager }
                )
            }

            // 1. Unified Single-Line 34.dp Filter & Quick-Actions Bar on Android TV (Esferas Neón Exclusivas)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TvVisualDensitySpec.TV_FILTER_BAR_HEIGHT_DP.dp)
                    .focusGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                LazyRow(
                    state = topSubTabsListState,
                    modifier = Modifier
                        .weight(1f)
                        .zuekoFocusRestorer()
                        .focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(M3uExclusiveSubFilter.entries, key = { "tv_m3u_sub_${it.name}" }) { sub ->
                        val countSuffix = when (sub) {
                            M3uExclusiveSubFilter.TV_COLOMBIA -> if (colombiaChannelCount > 0) " ($colombiaChannelCount)" else ""
                            M3uExclusiveSubFilter.LIVE_TV -> if (channels.isNotEmpty()) " (${channels.size})" else ""
                            M3uExclusiveSubFilter.MOVIES_M3U -> if (m3uMovies.isNotEmpty()) " (${m3uMovies.size})" else ""
                            M3uExclusiveSubFilter.SERIES_M3U -> if (m3uSeriesGroups.isNotEmpty()) " (${m3uSeriesGroups.size})" else ""
                            M3uExclusiveSubFilter.FAVORITES_M3U -> if (m3uFavorites.isNotEmpty()) " (${m3uFavorites.size})" else ""
                        }
                        GlassFilterChip(
                            label = "${sub.label}$countSuffix",
                            leadingTextBadge = if (sub == M3uExclusiveSubFilter.TV_COLOMBIA) "🔴" else null,
                            selected = m3uSubFilter == sub && !viewingDeadFolder,
                            onClick = {
                                if (viewingDeadFolder) onToggleDeadFolder(false)
                                onSelectM3uSubFilter(sub)
                            }
                        )
                    }
                }

                val tvBtnPad = PaddingValues(horizontal = 10.dp, vertical = 4.dp)

                @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalMinimumInteractiveComponentSize provides androidx.compose.ui.unit.Dp.Unspecified
                ) {
                    GlassButton(
                        text = "Añadir Lista M3U",
                        icon = Icons.Default.Add,
                        accent = true,
                        contentPadding = tvBtnPad,
                        onClick = onOpenAddM3uDialog
                    )
                }

                GlassFilterChip(
                    label = "Listas (${m3uSources.size})",
                    selected = showPlaylistManager,
                    onClick = { showPlaylistManager = !showPlaylistManager }
                )

                if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && hideDefaultPublicIptvRows && channels.isNotEmpty() && !viewingDeadFolder) {
                    GlassFilterChip(
                        label = if (isCheckingDeadChannels) {
                            deadCheckProgressText.ifBlank { "🧹 Verificando..." }
                        } else {
                            "🧹 Caídos"
                        },
                        selected = isCheckingDeadChannels,
                        onClick = { if (!isCheckingDeadChannels) onCheckAndHideDeadChannels() }
                    )
                }

                if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && (deadChannelCount > 0 || viewingDeadFolder)) {
                    GlassFilterChip(
                        label = if (viewingDeadFolder) "Activos" else "Ocultos ($deadChannelCount)",
                        selected = viewingDeadFolder,
                        onClick = { onToggleDeadFolder(!viewingDeadFolder) }
                    )
                }

                if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && hideDefaultPublicIptvRows && channels.isNotEmpty()) {
                    GlassFilterChip(
                        label = "⚡ IA",
                        selected = false,
                        onClick = { onSelectBestLiveUrlForTv(channels.firstOrNull()) }
                    )
                }

                GlassIconButton(
                    icon = Icons.Default.Search,
                    contentDescription = "Buscar solo en M3U",
                    tint = if (showM3uSearch || m3uSearchQuery.isNotBlank()) ZuekoEmerald else ZuekoSky,
                    buttonSize = 28.dp,
                    iconSize = 14.dp,
                    onClick = {
                        showM3uSearch = !showM3uSearch
                        if (!showM3uSearch && m3uSearchQuery.isNotBlank()) updateM3uSearchQuery("")
                    }
                )
            }
        } else {
            // Mobile Header: "Añadir Lista M3U" + Playlist Manager + Internal M3U Search (Esferas Neón Exclusivas)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            viewingDeadFolder -> "Listas M3U • Caídos ($deadChannelCount)"
                            activeScopedSource != null && m3uSubFilter != M3uExclusiveSubFilter.TV_COLOMBIA ->
                                "${activeScopedSource.name} • ${m3uSubFilter.label}"
                            else -> "Listas M3U • ${m3uSubFilter.label}"
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isCheckingDeadChannels || deadCheckProgressText.isNotBlank() -> deadCheckProgressText
                            viewingDeadFolder -> "Canales ocultos sin respuesta — toca Restaurar para reactivar"
                            !hideDefaultPublicIptvRows && neonSpheresHubContent != null ->
                                "🇨🇴 TV Colombia + 🌎 TV Latina + ⭐ TV Premium (Auto-actualizable 12h)"
                            m3uSources.isNotEmpty() && enabledSources.isEmpty() ->
                                "${m3uSources.size} listas guardadas (todas desactivadas)"
                            else -> "${enabledSources.size}/${m3uSources.size} listas activas • ${channels.size} TV • ${m3uMovies.size} Películas • ${m3uSeriesGroups.size} Series"
                        },
                        fontSize = 11.5.sp,
                        color = if (isCheckingDeadChannels) ZuekoEmerald else ZuekoTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val btnPad = PaddingValues(horizontal = 11.dp, vertical = 7.dp)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    GlassButton(
                        text = "Añadir Lista M3U",
                        icon = Icons.Default.Add,
                        accent = true,
                        contentPadding = btnPad,
                        onClick = onOpenAddM3uDialog
                    )

                    GlassButton(
                        text = "Listas (${m3uSources.size})",
                        icon = ZuekoIcons.Playlists,
                        accent = showPlaylistManager,
                        contentPadding = btnPad,
                        onClick = { showPlaylistManager = !showPlaylistManager }
                    )

                    if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && hideDefaultPublicIptvRows && channels.isNotEmpty() && !viewingDeadFolder) {
                        GlassButton(
                            text = if (isCheckingDeadChannels) "Verificando..." else "🧹 Caídos",
                            icon = ZuekoIcons.SignalOff,
                            enabled = !isCheckingDeadChannels,
                            contentPadding = btnPad,
                            onClick = onCheckAndHideDeadChannels
                        )
                    }

                    GlassIconButton(
                        icon = Icons.Default.Search,
                        contentDescription = "Buscar solo en M3U",
                        tint = if (showM3uSearch || m3uSearchQuery.isNotBlank()) ZuekoEmerald else ZuekoSky,
                        buttonSize = 34.dp,
                        iconSize = 17.dp,
                        onClick = {
                            showM3uSearch = !showM3uSearch
                            if (!showM3uSearch && m3uSearchQuery.isNotBlank()) updateM3uSearchQuery("")
                        }
                    )

                    if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && (deadChannelCount > 0 || viewingDeadFolder)) {
                        GlassButton(
                            text = if (viewingDeadFolder) "Activos" else "Caídos ($deadChannelCount)",
                            icon = if (viewingDeadFolder) Icons.Default.Refresh else ZuekoIcons.SignalOff,
                            accent = viewingDeadFolder,
                            contentPadding = btnPad,
                            onClick = { onToggleDeadFolder(!viewingDeadFolder) }
                        )
                    }
                }
            }
        }

        // 1B. Quick Expandable M3U Playlist Manager — Switch Activar/Desactivar, "Ver solo esta", Per-Playlist Counter & Eliminar
        if (showPlaylistManager) {
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Gestor de Listas M3U (${enabledSources.size} activa${if (enabledSources.size == 1) "" else "s"} de ${m3uSources.size})",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp
                        )
                        if (isSyncingSources) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SaturnOrbitLoader(size = 15.dp)
                                Text("Sincronizando M3U / EPG...", color = ZuekoSky, fontSize = 11.sp)
                            }
                        }
                    }

                    if (m3uSources.isEmpty()) {
                        Text(
                            text = "No tienes listas M3U guardadas. Pulsa 'Añadir Lista M3U' arriba para cargar URL o archivo .m3u/.m3u8 con EPG opcional.",
                            color = ZuekoTextSecondary,
                            fontSize = 11.5.sp
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .zuekoFocusRestorer()
                                .focusGroup()
                        ) {
                            items(m3uSources, key = { "src_mgr_${it.id}" }) { src ->
                                val counts = playlistCountsMap[src.id]
                                val isExclusiveOnly = src.isEnabled && enabledSources.size == 1
                                M3uPlaylistIsolationManagerCard(
                                    source = src,
                                    counts = counts,
                                    isExclusiveOnly = isExclusiveOnly,
                                    totalSavedLists = m3uSources.size,
                                    onSetEnabled = { next -> onSetSourceEnabled(src, next) },
                                    onEnableOnly = { onEnableOnlySource(src) },
                                    onRefresh = { onRefreshSource(src) },
                                    onDelete = { onDeleteSource(src) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1C. Internal M3U-Only Search Bar
        if (showM3uSearch || m3uSearchQuery.isNotBlank()) {
            GlassPanel(shape = RoundedCornerShape(14.dp)) {
                OutlinedTextField(
                    value = m3uSearchQuery,
                    onValueChange = { updateM3uSearchQuery(it) },
                    placeholder = {
                        Text(
                            text = "Buscar exclusivamente dentro de tus Listas M3U (${m3uSubFilter.label})...",
                            color = ZuekoTextMuted,
                            fontSize = 12.5.sp
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = ZuekoCyan)
                    },
                    trailingIcon = {
                        if (m3uSearchQuery.isNotEmpty()) {
                            GlassIconButton(
                                icon = Icons.Default.Close,
                                contentDescription = "Limpiar búsqueda M3U",
                                buttonSize = 28.dp,
                                iconSize = 14.dp,
                                onClick = { updateM3uSearchQuery("") }
                            )
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZuekoCyan,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = ZuekoCyan
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 2. Quick Active-Playlists Chip Bar + Single-Line Exclusive M3U Sub-Filters on Mobile
        if (!isTv) {
            if (m3uSources.isNotEmpty()) {
                M3uActivePlaylistsQuickChipBar(
                    m3uSources = m3uSources,
                    enabledSources = enabledSources,
                    playlistCountsMap = playlistCountsMap,
                    effectiveScopeId = effectiveScopeId,
                    m3uSubFilter = m3uSubFilter,
                    showPlaylistManager = showPlaylistManager,
                    onSelectPlaylistScope = onSelectPlaylistScope,
                    onSelectM3uSubFilter = onSelectM3uSubFilter,
                    onTogglePlaylistManager = { showPlaylistManager = !showPlaylistManager }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(M3uExclusiveSubFilter.entries, key = { "m3u_sub_${it.name}" }) { sub ->
                        val countSuffix = when (sub) {
                            M3uExclusiveSubFilter.TV_COLOMBIA -> if (colombiaChannelCount > 0) " ($colombiaChannelCount)" else ""
                            M3uExclusiveSubFilter.LIVE_TV -> if (channels.isNotEmpty()) " (${channels.size})" else ""
                            M3uExclusiveSubFilter.MOVIES_M3U -> if (m3uMovies.isNotEmpty()) " (${m3uMovies.size})" else ""
                            M3uExclusiveSubFilter.SERIES_M3U -> if (m3uSeriesGroups.isNotEmpty()) " (${m3uSeriesGroups.size})" else ""
                            M3uExclusiveSubFilter.FAVORITES_M3U -> if (m3uFavorites.isNotEmpty()) " (${m3uFavorites.size})" else ""
                        }
                        GlassFilterChip(
                            label = "${sub.label}$countSuffix",
                            leadingTextBadge = if (sub == M3uExclusiveSubFilter.TV_COLOMBIA) "🔴" else null,
                            selected = m3uSubFilter == sub && !viewingDeadFolder,
                            onClick = {
                                if (viewingDeadFolder) onToggleDeadFolder(false)
                                onSelectM3uSubFilter(sub)
                            }
                        )
                    }
                }
            }
        }

        val allDisabledHint = m3uSources.isNotEmpty() && enabledSources.isEmpty()
        val scopedNameSuffix = activeScopedSource?.let { " en '${it.name}'" }.orEmpty()

        // 3. Exclusive M3U Content Body — 100% Esferas Neón (ZERO rectangular grids, pre-grouped on Dispatchers.Default)
        when (m3uSubFilter) {
            M3uExclusiveSubFilter.TV_COLOMBIA -> {
                if (neonSpheresHubContent != null) {
                    neonSpheresHubContent(m3uSearchQuery)
                } else {
                    colombiaContent(m3uSearchQuery)
                }
            }

            M3uExclusiveSubFilter.MOVIES_M3U -> {
                val baseKey = NavigationScreenKeys.m3uAddedList(M3uExclusiveSubFilter.MOVIES_M3U)
                val folderScopeKey = "${baseKey}_pl_$effectiveScopeId"
                M3uAddedListNeonSpheresView(
                    entries = movieSphereEntries,
                    searchQuery = m3uSearchQuery,
                    emptyMessage = if (allDisabledHint) {
                        "Todas tus listas M3U están desactivadas. Pulsa 'Activar Listas' para encender la lista que quieras ver."
                    } else {
                        "No hay películas VOD$scopedNameSuffix. Activa otra lista o pulsa 'Añadir Lista M3U'."
                    },
                    preGroupedSnapshot = preGroupedSnapshot,
                    onSelectFolderExternal = onSelectM3uFolderInViewModel?.let { cb -> { folder -> cb(folderScopeKey, folder) } },
                    tabStorageKey = baseKey,
                    folderMemoryScopeKey = folderScopeKey,
                    onAddM3uList = onOpenAddM3uDialog,
                    onOpenPlaylistManager = openPlaylistManagerAction,
                    onPrimaryAction = { entry ->
                        val movie = entry.mediaItem ?: return@M3uAddedListNeonSpheresView
                        if (movie.streamUrl.isNotBlank()) {
                            onPlayChannel(movie)
                        } else {
                            onOpenM3uMovieDetail(movie)
                        }
                    },
                    onViewDetails = { movie -> onOpenM3uMovieDetail(movie) },
                    onToggleFavorite = { movie -> onToggleFavorite(movie) }
                )
            }

            M3uExclusiveSubFilter.SERIES_M3U -> {
                val baseKey = NavigationScreenKeys.m3uAddedList(M3uExclusiveSubFilter.SERIES_M3U)
                val folderScopeKey = "${baseKey}_pl_$effectiveScopeId"
                M3uAddedListNeonSpheresView(
                    entries = seriesSphereEntries,
                    searchQuery = m3uSearchQuery,
                    emptyMessage = if (allDisabledHint) {
                        "Todas tus listas M3U están desactivadas. Pulsa 'Activar Listas' para encender la lista que quieras ver."
                    } else {
                        "No hay series$scopedNameSuffix. Activa otra lista o pulsa 'Añadir Lista M3U'."
                    },
                    preGroupedSnapshot = preGroupedSnapshot,
                    onSelectFolderExternal = onSelectM3uFolderInViewModel?.let { cb -> { folder -> cb(folderScopeKey, folder) } },
                    tabStorageKey = baseKey,
                    folderMemoryScopeKey = folderScopeKey,
                    onAddM3uList = onOpenAddM3uDialog,
                    onOpenPlaylistManager = openPlaylistManagerAction,
                    onPrimaryAction = { entry ->
                        entry.seriesGroup?.let { grp -> onOpenM3uSeriesGroup(grp) }
                    }
                )
            }

            M3uExclusiveSubFilter.FAVORITES_M3U -> {
                val baseKey = NavigationScreenKeys.m3uAddedList(M3uExclusiveSubFilter.FAVORITES_M3U)
                val folderScopeKey = "${baseKey}_pl_$effectiveScopeId"
                M3uAddedListNeonSpheresView(
                    entries = favoriteSphereEntries,
                    searchQuery = m3uSearchQuery,
                    emptyMessage = if (allDisabledHint) {
                        "Tus listas M3U están desactivadas. Activa una lista para ver sus favoritos."
                    } else {
                        "Aún no tienes canales ni películas M3U marcados como favoritos$scopedNameSuffix."
                    },
                    preGroupedSnapshot = preGroupedSnapshot,
                    onSelectFolderExternal = onSelectM3uFolderInViewModel?.let { cb -> { folder -> cb(folderScopeKey, folder) } },
                    tabStorageKey = baseKey,
                    folderMemoryScopeKey = folderScopeKey,
                    onOpenPlaylistManager = openPlaylistManagerAction,
                    onPrimaryAction = { entry ->
                        val item = entry.mediaItem ?: return@M3uAddedListNeonSpheresView
                        if (item.streamUrl.isNotBlank()) onPlayChannel(item) else onOpenM3uMovieDetail(item)
                    },
                    onViewDetails = { item ->
                        if (item.mediaType == MediaType.MOVIE) onOpenM3uMovieDetail(item)
                    },
                    onToggleFavorite = { item -> onToggleFavorite(item) }
                )
            }

            M3uExclusiveSubFilter.LIVE_TV -> {
                if (!hideDefaultPublicIptvRows && neonSpheresHubContent != null) {
                    neonSpheresHubContent(m3uSearchQuery)
                } else {
                    val baseKey = NavigationScreenKeys.m3uAddedList(
                        M3uExclusiveSubFilter.LIVE_TV,
                        viewingDeadFolder
                    )
                    val folderScopeKey = "${baseKey}_pl_$effectiveScopeId"
                    M3uAddedListNeonSpheresView(
                        entries = liveSphereEntries,
                        searchQuery = m3uSearchQuery,
                        emptyMessage = when {
                            viewingDeadFolder -> "No tienes canales marcados como caídos$scopedNameSuffix."
                            allDisabledHint -> "Todas tus listas M3U están desactivadas. Pulsa 'Activar Listas' para encender la lista que quieras ver."
                            else -> "La lista activa$scopedNameSuffix no contiene canales de TV en Vivo (revisa Películas M3U o Series M3U, o cambia de lista arriba)."
                        },
                        inDeadFolder = viewingDeadFolder,
                        preGroupedSnapshot = preGroupedSnapshot,
                        onSelectFolderExternal = onSelectM3uFolderInViewModel?.let { cb -> { folder -> cb(folderScopeKey, folder) } },
                        tabStorageKey = baseKey,
                        folderMemoryScopeKey = folderScopeKey,
                        onAddM3uList = onOpenAddM3uDialog,
                        onOpenPlaylistManager = openPlaylistManagerAction,
                        onPrimaryAction = { entry ->
                            entry.mediaItem?.let { ch -> onPlayChannel(ch) }
                        },
                        onToggleFavorite = { ch -> onToggleFavorite(ch) },
                        onToggleDeadSignal = { ch -> onSetDeadSignal(ch.streamKey, !viewingDeadFolder) }
                    )
                }
            }
        }
    }
}

@Composable
private fun M3uActivePlaylistsQuickChipBar(
    m3uSources: List<PlaylistSourceEntity>,
    enabledSources: List<PlaylistSourceEntity>,
    playlistCountsMap: Map<Long, PlaylistSourceContentCounts>,
    effectiveScopeId: Long,
    m3uSubFilter: M3uExclusiveSubFilter,
    showPlaylistManager: Boolean,
    onSelectPlaylistScope: (Long) -> Unit,
    onSelectM3uSubFilter: (M3uExclusiveSubFilter) -> Unit,
    onTogglePlaylistManager: () -> Unit
) {
    val isTv = LocalIsTvDevice.current
    val focusStore = LocalNavigationFocusMemory.current
    val activeListsRowState = rememberPersistedLazyListState("m3u_active_playlists_bar_h", focusStore)
    val disabledCount = (m3uSources.size - enabledSources.size).coerceAtLeast(0)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isTv) 32.dp else 36.dp)
            .focusGroup(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "LISTAS ACTIVAS:",
            color = ZuekoSky,
            fontSize = if (isTv) 10.sp else 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        LazyRow(
            state = activeListsRowState,
            modifier = Modifier
                .weight(1f)
                .zuekoFocusRestorer()
                .focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (enabledSources.isEmpty()) {
                item(key = "active_pl_none") {
                    GlassFilterChip(
                        label = "⏸ Ninguna lista activa (${m3uSources.size} guardadas) — Activar",
                        selected = showPlaylistManager,
                        onClick = onTogglePlaylistManager
                    )
                }
            } else {
                items(enabledSources, key = { "active_pl_chip_${it.id}" }) { src ->
                    val counts = playlistCountsMap[src.id]
                    val shortSummary = counts?.formatShortChipSummary(src.itemCount) ?: "${src.itemCount}"
                    val isSelected = enabledSources.size == 1 || effectiveScopeId == src.id
                    GlassFilterChip(
                        label = "${src.name} ($shortSummary)",
                        leadingTextBadge = if (isSelected) "🟢" else "📡",
                        selected = isSelected,
                        onClick = {
                            if (m3uSubFilter == M3uExclusiveSubFilter.TV_COLOMBIA) {
                                onSelectM3uSubFilter(M3uExclusiveSubFilter.LIVE_TV)
                            }
                            if (enabledSources.size == 1) {
                                onTogglePlaylistManager()
                            } else {
                                onSelectPlaylistScope(src.id)
                            }
                        }
                    )
                }

                if (enabledSources.size >= 2) {
                    item(key = "active_pl_all_combined") {
                        GlassFilterChip(
                            label = "Todas activas (${enabledSources.size})",
                            leadingTextBadge = "📚",
                            selected = effectiveScopeId == M3uPlaylistIsolationEngine.ALL_ACTIVE_PLAYLISTS_SCOPE,
                            onClick = {
                                if (m3uSubFilter == M3uExclusiveSubFilter.TV_COLOMBIA) {
                                    onSelectM3uSubFilter(M3uExclusiveSubFilter.LIVE_TV)
                                }
                                onSelectPlaylistScope(M3uPlaylistIsolationEngine.ALL_ACTIVE_PLAYLISTS_SCOPE)
                            }
                        )
                    }
                }

                if (disabledCount > 0) {
                    item(key = "active_pl_disabled_hint") {
                        GlassFilterChip(
                            label = "+$disabledCount apagada${if (disabledCount == 1) "" else "s"}",
                            selected = showPlaylistManager,
                            onClick = onTogglePlaylistManager
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun M3uPlaylistIsolationManagerCard(
    source: PlaylistSourceEntity,
    counts: PlaylistSourceContentCounts?,
    isExclusiveOnly: Boolean,
    totalSavedLists: Int,
    onSetEnabled: (Boolean) -> Unit,
    onEnableOnly: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit
) {
    val isTv = LocalIsTvDevice.current
    val counterLabel = remember(counts, source.itemCount) {
        counts?.formatCompactCounterEs(source.itemCount)
            ?: "${source.itemCount.coerceAtLeast(0)} elementos"
    }

    GlassPanel(
        shape = RoundedCornerShape(12.dp),
        extraOpacityBoost = if (source.isEnabled) 0.10f else 0.0f,
        modifier = Modifier.width(if (isTv) 292.dp else 306.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Focusable Switch Header (D-Pad + Touch, fixed height & constant border on TV)
            GlassFocusableCard(
                onClick = { onSetEnabled(!source.isEnabled) },
                selected = source.isEnabled,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) { _ ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = source.name,
                        color = if (source.isEnabled) Color.White else ZuekoTextMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (source.isEnabled) "ACTIVA" else "OFF",
                            color = if (source.isEnabled) ZuekoEmerald else ZuekoTextMuted,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.5.sp,
                            maxLines = 1
                        )
                        Switch(
                            checked = source.isEnabled,
                            onCheckedChange = null,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ZuekoEmerald,
                                uncheckedThumbColor = ZuekoTextMuted,
                                uncheckedTrackColor = Color.White.copy(alpha = 0.12f)
                            ),
                            modifier = Modifier
                                .scale(0.68f)
                                .focusProperties { canFocus = false }
                        )
                    }
                }
            }

            Text(
                text = counterLabel + if (source.epgUrl.isNotBlank()) " · EPG ✓" else "",
                color = if (source.isEnabled) ZuekoSky else ZuekoTextMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassFilterChip(
                    label = if (isExclusiveOnly && totalSavedLists > 1) "✓ Solo esta" else "Ver solo esta",
                    selected = isExclusiveOnly && totalSavedLists > 1,
                    onClick = onEnableOnly
                )
                GlassFilterChip(
                    label = "↻",
                    selected = false,
                    onClick = onRefresh
                )
                GlassFilterChip(
                    label = "Eliminar",
                    selected = false,
                    onClick = onDelete
                )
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
    val isTv = LocalIsTvDevice.current
    val modes = remember(allowSplit) {
        if (allowSplit) ChannelViewMode.entries
        else listOf(ChannelViewMode.GRID, ChannelViewMode.COMPACT_PRO)
    }

    GlassPanel(shape = RoundedCornerShape(50)) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (isTv) 3.dp else 4.dp,
                vertical = if (isTv) 2.dp else 4.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isTv) 3.dp else 4.dp),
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
                        modifier = Modifier.padding(
                            horizontal = if (isTv) 7.dp else 10.dp,
                            vertical = if (isTv) 3.dp else 6.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = mode.label,
                            tint = if (selected) Color.White else ZuekoSky,
                            modifier = Modifier.size(if (isTv) 13.dp else 15.dp)
                        )
                        Text(
                            text = mode.shortLabel,
                            color = if (selected) Color.White else ZuekoTextSecondary,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            fontSize = if (isTv) 10.5.sp else 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * View 1: Vista Cuadrícula
 * - On Android TV: Exact compact density (`103.dp` artwork box in `102..110.dp` + `11.sp` 1-line title = `121.dp <= 138.dp`)
 *   across 7 columns (`8.dp` spacing) so 3+ complete rows are always visible without scrolling.
 * - On Mobile: Comfortable 3-column touch capsule with favorite button.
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
    if (isTv) {
        TvAdaptiveCatalogPosterCard(
            title = displayTitle,
            posterUrl = channel.logoUrl,
            topStartBadgeText = "#${"%03d".format(channelNumber)}",
            badgeText = if (channel.isFavorite) "★ VIVO" else "● VIVO",
            badgeColor = ZuekoEmerald,
            bottomScrimText = epg?.current?.title?.takeIf { it.isNotBlank() } ?: channel.category.takeIf { it.isNotBlank() },
            artworkContentScale = ContentScale.Fit,
            artworkPaddingDp = 12.dp,
            onClick = onPlay
        )
        return
    }

    GlassFocusableCard(
        onClick = onPlay,
        shape = RoundedCornerShape(18.dp),
        focusScale = TvVisualDensitySpec.TV_FOCUS_SCALE
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${"%03d".format(channelNumber)}",
                    color = ZuekoSky,
                    fontSize = 10.sp,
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

            MediaArtwork(
                imageUrl = channel.logoUrl,
                title = displayTitle,
                contentScale = ContentScale.Fit,
                maxWidthPx = 160,
                maxHeightPx = 160,
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(14.dp))
            )

            Text(
                text = displayTitle,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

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
        else runCatching {
            val renderers = DefaultRenderersFactory(context.applicationContext)
                .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
                .setEnableDecoderFallback(true)
            val loadCtrl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(8_000, 22_000, 1_500, 2_500)
                .build()
            val okFactory = OkHttpDataSource.Factory(StreamPlayerHttp.streamingOkHttpClient)
                .setUserAgent(StreamPlayerHttp.DEFAULT_IPTV_USER_AGENT)
            ExoPlayer.Builder(context.applicationContext, renderers)
                .setMediaSourceFactory(DefaultMediaSourceFactory(okFactory))
                .setLoadControl(loadCtrl)
                .setLooper(android.os.Looper.getMainLooper())
                .build()
        }.getOrNull()
    }

    LaunchedEffect(miniPlayer, channel.streamKey) {
        val player = miniPlayer ?: return@LaunchedEffect
        runCatching {
            val spec = StreamPlayerHttp.parseStreamSpec(channel.streamUrl, channel.userAgent)
            val httpFactory = StreamPlayerHttp.buildNullSafeHttpDataSourceFactory(spec)
            val cleanUrl = spec.cleanUrl.ifBlank { "http://127.0.0.1:0/empty-preview" }
            val src = DefaultMediaSourceFactory(httpFactory).createMediaSource(MediaItem.fromUri(cleanUrl))
            player.setMediaSource(src)
            player.volume = if (isMuted) 0f else 1f
            player.playWhenReady = true
            player.prepare()
        }
    }

    LaunchedEffect(miniPlayer, isMuted) {
        runCatching { miniPlayer?.volume = if (isMuted) 0f else 1f }
    }

    var attachedPreviewView by remember { mutableStateOf<PlayerView?>(null) }

    DisposableEffect(miniPlayer) {
        onDispose {
            runCatching { attachedPreviewView?.player = null }
            attachedPreviewView = null
            runCatching {
                miniPlayer?.stop()
                miniPlayer?.clearMediaItems()
                miniPlayer?.release()
            }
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
                            val pv = runCatching {
                                LayoutInflater.from(ctx).inflate(R.layout.zueko_exoplayer_surface, null) as PlayerView
                            }.getOrElse {
                                PlayerView(ctx)
                            }
                            pv.apply {
                                useController = false
                                isFocusable = false
                                isFocusableInTouchMode = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                player = miniPlayer
                                attachedPreviewView = this
                            }
                        },
                        update = { pv ->
                            attachedPreviewView = pv
                            if (pv.player !== miniPlayer) {
                                pv.player = miniPlayer
                            }
                        },
                        onRelease = { pv ->
                            if (attachedPreviewView === pv) attachedPreviewView = null
                            runCatching { pv.player = null }
                        },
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
