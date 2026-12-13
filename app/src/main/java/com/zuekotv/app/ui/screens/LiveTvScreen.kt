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
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.SeriesGroupSummary
import com.zuekotv.app.data.local.WatchProgressEntity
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
    isSyncingSources: Boolean = false,
    onToggleSourceEnabled: (PlaylistSourceEntity) -> Unit = {},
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
    neonSpheresHubContent: (@Composable (searchQuery: String) -> Unit)? = null
) {
    if (m3uSubFilter == M3uExclusiveSubFilter.SERIES_M3U && activeM3uSeriesGroup != null) {
        SeriesDetailView(
            group = activeM3uSeriesGroup,
            localEpisodes = activeM3uSeriesEpisodes,
            watchProgressMap = watchProgressMap,
            onBack = onCloseM3uSeriesGroup,
            onPlayEpisode = onPlayChannel,
            onToggleWatched = onToggleM3uEpisodeWatched
        )
        return
    }

    val isTv = LocalIsTvDevice.current
    val config = LocalConfiguration.current
    val canSplitScreen = isTv || config.screenWidthDp >= 640
    val nowMs = remember(epgMap) { System.currentTimeMillis() }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    var showPlaylistManager by remember { mutableStateOf(false) }
    var showM3uSearch by remember { mutableStateOf(false) }
    var m3uSearchQuery by remember { mutableStateOf("") }
    var useNeonSpheresHub by rememberSaveable { mutableStateOf(true) }

    val categoryFolders = remember {
        listOf(
            null to "Todas",
            SmartFolderKind.SPORTS to "Deportes",
            SmartFolderKind.MOVIES_SERIES to "Cine",
            SmartFolderKind.NEWS to "Noticias",
            SmartFolderKind.KIDS to "Infantil",
            SmartFolderKind.MUSIC to "Música"
        )
    }

    val visibleChannels = remember(channels, selectedSmartFolder, recentStreamKeys, viewingDeadFolder, m3uSearchQuery) {
        val byFolder = if (viewingDeadFolder || selectedSmartFolder == null || selectedSmartFolder == SmartFolderKind.ALL_LISTS) {
            channels
        } else {
            channels.filter { SmartFolderClassifier.matchesSmartFolder(it, selectedSmartFolder, recentStreamKeys) }
        }
        val q = m3uSearchQuery.trim()
        if (q.length < 2) byFolder
        else byFolder.filter {
            it.cleanTitle.contains(q, ignoreCase = true) ||
                it.title.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true)
        }
    }

    val filteredM3uMovies = remember(m3uMovies, m3uSearchQuery) {
        val q = m3uSearchQuery.trim()
        if (q.length < 2) m3uMovies
        else m3uMovies.filter {
            it.cleanTitle.contains(q, ignoreCase = true) ||
                it.title.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true)
        }
    }

    val filteredM3uSeries = remember(m3uSeriesGroups, m3uSearchQuery) {
        val q = m3uSearchQuery.trim()
        if (q.length < 2) m3uSeriesGroups
        else m3uSeriesGroups.filter {
            it.seriesName.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true)
        }
    }

    val filteredM3uFavorites = remember(m3uFavorites, m3uSearchQuery) {
        val q = m3uSearchQuery.trim()
        if (q.length < 2) m3uFavorites
        else m3uFavorites.filter {
            it.cleanTitle.contains(q, ignoreCase = true) ||
                it.title.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true)
        }
    }

    var previewedZappingChannel by remember(visibleChannels) {
        mutableStateOf(visibleChannels.firstOrNull())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = 14.dp,
                vertical = if (isTv) TvVisualDensitySpec.TV_FILTER_BAR_VERTICAL_PAD_DP.dp else 10.dp
            ),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 5.dp else 9.dp)
    ) {
        if (isTv) {
            // 1. Unified Single-Line 34.dp Filter & Quick-Actions Bar on Android TV (maximizes viewport for 3+ full rows)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TvVisualDensitySpec.TV_FILTER_BAR_HEIGHT_DP.dp)
                    .focusGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                LazyRow(
                    modifier = Modifier
                        .weight(1f)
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

                    if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && !viewingDeadFolder && (!useNeonSpheresHub || neonSpheresHubContent == null)) {
                        items(categoryFolders, key = { "tv_m3u_cat_fld_${it.first?.name ?: "ALL"}" }) { (kind, label) ->
                            val isSel = (kind == null && (selectedSmartFolder == null || selectedSmartFolder == SmartFolderKind.ALL_LISTS) && selectedCategory.isEmpty()) ||
                                (kind != null && selectedSmartFolder == kind)
                            GlassFilterChip(
                                label = "📁 $label",
                                selected = isSel,
                                onClick = {
                                    onSelectCategory("")
                                    onSelectSmartFolder(kind)
                                }
                            )
                        }

                        items(categories, key = { "tv_m3u_raw_cat_$it" }) { cat ->
                            val locked = isCategoryLocked(cat)
                            GlassFilterChip(
                                label = cat,
                                leadingTextBadge = if (locked) "🔒" else null,
                                selected = selectedCategory == cat,
                                onClick = {
                                    onSelectSmartFolder(null)
                                    onSelectCategory(if (selectedCategory == cat) "" else cat)
                                }
                            )
                        }
                    }
                }

                val tvBtnPad = PaddingValues(horizontal = 8.dp, vertical = 3.dp)

                if (neonSpheresHubContent != null && m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && !viewingDeadFolder) {
                    GlassFilterChip(
                        label = if (useNeonSpheresHub) "🌐 Esferas 3 Filas" else "📋 Lista Clásica",
                        selected = useNeonSpheresHub,
                        onClick = { useNeonSpheresHub = !useNeonSpheresHub }
                    )
                }

                GlassButton(
                    text = "Añadir Lista M3U",
                    icon = Icons.Default.Add,
                    accent = true,
                    contentPadding = tvBtnPad,
                    onClick = onOpenAddM3uDialog
                )

                GlassFilterChip(
                    label = "Listas (${m3uSources.size})",
                    selected = showPlaylistManager,
                    onClick = { showPlaylistManager = !showPlaylistManager }
                )

                if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && !useNeonSpheresHub && channels.isNotEmpty() && !viewingDeadFolder) {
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

                if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && !useNeonSpheresHub && visibleChannels.isNotEmpty()) {
                    GlassFilterChip(
                        label = "⚡ IA",
                        selected = false,
                        onClick = { onSelectBestLiveUrlForTv(previewedZappingChannel ?: visibleChannels.firstOrNull()) }
                    )
                }

                if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && !useNeonSpheresHub) {
                    InstantChannelViewSwitcher(
                        currentMode = viewMode,
                        allowSplit = canSplitScreen,
                        onSelectMode = onSelectViewMode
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
                        if (!showM3uSearch && m3uSearchQuery.isNotBlank()) m3uSearchQuery = ""
                    }
                )
            }
        } else {
            // Mobile Header: "Añadir Lista M3U" + Playlist Manager + Esferas 3 Filas + View Switcher + Internal M3U Search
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
                            viewingDeadFolder -> "Canales ocultos sin respuesta — toca ↻ para restaurar"
                            useNeonSpheresHub && neonSpheresHubContent != null && m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV ->
                                "🇨🇴 TV Colombia + 🌎 TV Latina + ⭐ TV Premium (Auto-actualizable 12h)"
                            else -> "${m3uSources.size} listas • ${visibleChannels.size} TV • ${m3uMovies.size} Películas • ${m3uSeriesGroups.size} Series"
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
                    if (neonSpheresHubContent != null && m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && !viewingDeadFolder) {
                        GlassFilterChip(
                            label = if (useNeonSpheresHub) "🌐 Esferas 3 Filas" else "📋 Lista Clásica",
                            selected = useNeonSpheresHub,
                            onClick = { useNeonSpheresHub = !useNeonSpheresHub }
                        )
                    }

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

                    if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && !useNeonSpheresHub && channels.isNotEmpty() && !viewingDeadFolder) {
                        GlassButton(
                            text = if (isCheckingDeadChannels) "Verificando..." else "🧹 Caídos",
                            icon = ZuekoIcons.SignalOff,
                            enabled = !isCheckingDeadChannels,
                            contentPadding = btnPad,
                            onClick = onCheckAndHideDeadChannels
                        )
                    }

                    if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && !useNeonSpheresHub && visibleChannels.isNotEmpty()) {
                        GlassButton(
                            text = "⚡ Mejor URL (IA)",
                            icon = ZuekoIcons.SaturnOrb,
                            contentPadding = btnPad,
                            onClick = { onSelectBestLiveUrlForTv(previewedZappingChannel ?: visibleChannels.firstOrNull()) }
                        )
                    }

                    if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && !useNeonSpheresHub) {
                        InstantChannelViewSwitcher(
                            currentMode = viewMode,
                            allowSplit = canSplitScreen,
                            onSelectMode = onSelectViewMode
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
                            if (!showM3uSearch && m3uSearchQuery.isNotBlank()) m3uSearchQuery = ""
                        }
                    )

                    if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV) {
                        GlassButton(
                            text = if (viewingDeadFolder) "Activos" else if (deadChannelCount > 0) "Caídos ($deadChannelCount)" else "Caídos",
                            icon = if (viewingDeadFolder) Icons.Default.Refresh else ZuekoIcons.SignalOff,
                            accent = viewingDeadFolder,
                            contentPadding = btnPad,
                            onClick = { onToggleDeadFolder(!viewingDeadFolder) }
                        )
                    }
                }
            }
        }

        // 1B. Quick Expandable M3U Playlist Manager (Activate/Pause, Refresh, Delete + EPG badge)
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
                            text = "Gestor rápido de Listas M3U (${m3uSources.size})",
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
                            text = "No tienes listas M3U guardadas. Pulsa '+ Añadir Lista M3U' arriba para cargar URL o archivo .m3u/.m3u8 con EPG opcional.",
                            color = ZuekoTextSecondary,
                            fontSize = 11.5.sp
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.focusGroup()
                        ) {
                            items(m3uSources, key = { "src_mgr_${it.id}" }) { src ->
                                GlassPanel(
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.width(if (isTv) 250.dp else 265.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(9.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = src.name,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = if (src.isEnabled) "ACTIVA" else "PAUSADA",
                                                color = if (src.isEnabled) ZuekoEmerald else ZuekoAmber,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 9.5.sp
                                            )
                                        }
                                        Text(
                                            text = "${src.itemCount} ítems${if (src.epgUrl.isNotBlank()) " • EPG XMLTV ✓" else ""}",
                                            color = ZuekoSky,
                                            fontSize = 10.sp,
                                            maxLines = 1
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            GlassFilterChip(
                                                label = if (src.isEnabled) "Ocultar" else "Activar",
                                                selected = src.isEnabled,
                                                onClick = { onToggleSourceEnabled(src) }
                                            )
                                            GlassFilterChip(
                                                label = "↻ Refrescar",
                                                selected = false,
                                                onClick = { onRefreshSource(src) }
                                            )
                                            GlassIconButton(
                                                icon = Icons.Default.Delete,
                                                contentDescription = "Borrar lista",
                                                tint = ZuekoRose,
                                                buttonSize = 26.dp,
                                                iconSize = 14.dp,
                                                onClick = { onDeleteSource(src) }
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

        // 1C. Internal M3U-Only Search Bar
        if (showM3uSearch || m3uSearchQuery.isNotBlank()) {
            GlassPanel(shape = RoundedCornerShape(14.dp)) {
                OutlinedTextField(
                    value = m3uSearchQuery,
                    onValueChange = { m3uSearchQuery = it },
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
                                onClick = { m3uSearchQuery = "" }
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

        // 2. Single-Line Exclusive M3U Sub-Filters + Category Folders on Mobile (on TV already merged into Row 1)
        if (!isTv) {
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

                    if (m3uSubFilter == M3uExclusiveSubFilter.LIVE_TV && !viewingDeadFolder && (!useNeonSpheresHub || neonSpheresHubContent == null)) {
                        items(categoryFolders, key = { "m3u_cat_fld_${it.first?.name ?: "ALL"}" }) { (kind, label) ->
                            val isSel = (kind == null && (selectedSmartFolder == null || selectedSmartFolder == SmartFolderKind.ALL_LISTS) && selectedCategory.isEmpty()) ||
                                (kind != null && selectedSmartFolder == kind)
                            GlassFilterChip(
                                label = "📁 $label",
                                selected = isSel,
                                onClick = {
                                    onSelectCategory("")
                                    onSelectSmartFolder(kind)
                                }
                            )
                        }

                        items(categories, key = { "m3u_raw_cat_$it" }) { cat ->
                            val locked = isCategoryLocked(cat)
                            GlassFilterChip(
                                label = cat,
                                leadingTextBadge = if (locked) "🔒" else null,
                                selected = selectedCategory == cat,
                                onClick = {
                                    onSelectSmartFolder(null)
                                    onSelectCategory(if (selectedCategory == cat) "" else cat)
                                }
                            )
                        }
                    }
                }
            }
        }

        // 3. Exclusive M3U Content Body
        when (m3uSubFilter) {
            M3uExclusiveSubFilter.TV_COLOMBIA -> {
                colombiaContent(m3uSearchQuery)
            }

            M3uExclusiveSubFilter.MOVIES_M3U -> {
                if (filteredM3uMovies.isEmpty()) {
                    GlassPanel(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Text(
                            text = if (m3uSearchQuery.isNotBlank()) {
                                "Sin películas M3U que coincidan con \"$m3uSearchQuery\"."
                            } else {
                                "No hay películas VOD en tus listas M3U activas. Añade una lista M3U con contenido VOD arriba."
                            },
                            color = ZuekoTextSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(
                            if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 88.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredM3uMovies, key = { "m3u_mov_${it.streamKey}" }) { movie ->
                            PosterGridCard(
                                title = movie.cleanTitle.ifBlank { movie.title },
                                posterUrl = movie.logoUrl,
                                badge = movie.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                                    ?: movie.year.takeIf { it.isNotBlank() } ?: "M3U",
                                subtitle = movie.genre.ifBlank { movie.category },
                                onClick = { onOpenM3uMovieDetail(movie) }
                            )
                        }
                    }
                }
            }

            M3uExclusiveSubFilter.SERIES_M3U -> {
                if (filteredM3uSeries.isEmpty()) {
                    GlassPanel(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Text(
                            text = if (m3uSearchQuery.isNotBlank()) {
                                "Sin series M3U que coincidan con \"$m3uSearchQuery\"."
                            } else {
                                "No hay series en tus listas M3U activas. Añade una lista M3U con episodios de series arriba."
                            },
                            color = ZuekoTextSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(
                            if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 88.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredM3uSeries, key = { "m3u_ser_${it.representativeKey}" }) { grp ->
                            val badge = when {
                                grp.rating.isNotBlank() -> "★ ${grp.rating}"
                                grp.episodeCount > 1 -> "${grp.episodeCount} eps"
                                else -> "M3U"
                            }
                            PosterGridCard(
                                title = grp.seriesName,
                                posterUrl = grp.posterUrl,
                                badge = badge,
                                subtitle = grp.genre.ifBlank { grp.category },
                                onClick = { onOpenM3uSeriesGroup(grp) }
                            )
                        }
                    }
                }
            }

            M3uExclusiveSubFilter.FAVORITES_M3U -> {
                if (filteredM3uFavorites.isEmpty()) {
                    GlassPanel(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Text(
                            text = "Aún no tienes canales ni títulos M3U marcados como favoritos.",
                            color = ZuekoTextSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(
                            if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 88.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(filteredM3uFavorites, key = { _, fav -> "m3u_fav_${fav.streamKey}" }) { index, item ->
                            if (item.mediaType == MediaType.LIVE) {
                                val epgKey = item.epgChannelId.ifBlank { item.cleanTitle }.lowercase()
                                val epgInfo = epgMap[epgKey] ?: epgMap[item.title.lowercase()]
                                LiveChannelGridCapsuleCard(
                                    channelNumber = index + 1,
                                    channel = item,
                                    epg = epgInfo,
                                    isTv = isTv,
                                    onPlay = { onPlayChannel(item) },
                                    onToggleFavorite = { onToggleFavorite(item) }
                                )
                            } else {
                                PosterGridCard(
                                    title = item.cleanTitle.ifBlank { item.title },
                                    posterUrl = item.logoUrl,
                                    badge = "★ FAV M3U",
                                    subtitle = item.category,
                                    onClick = {
                                        if (item.streamUrl.isBlank()) onOpenM3uMovieDetail(item) else onPlayChannel(item)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            M3uExclusiveSubFilter.LIVE_TV -> {
                if (neonSpheresHubContent != null && useNeonSpheresHub && !viewingDeadFolder) {
                    neonSpheresHubContent(m3uSearchQuery)
                } else if (visibleChannels.isEmpty()) {
                    GlassPanel(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Text(
                            text = when {
                                viewingDeadFolder -> "No tienes canales marcados como caídos."
                                m3uSearchQuery.isNotBlank() -> "Sin canales M3U que coincidan con \"$m3uSearchQuery\"."
                                selectedSmartFolder != null -> "No hay canales en la carpeta '${selectedSmartFolder.label}'. Elige '📁 Todas' o añade más listas M3U."
                                else -> "No hay canales en vivo cargados aún. Pulsa '+ Añadir Lista M3U' arriba o usa 'QR Celular' para enviar tu lista al TV."
                            },
                            color = ZuekoTextSecondary,
                            modifier = Modifier.padding(18.dp)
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
