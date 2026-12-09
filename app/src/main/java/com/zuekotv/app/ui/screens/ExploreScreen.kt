package com.zuekotv.app.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.SeriesGroupSummary
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.local.VodWatchlistEntity
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.model.ChannelViewMode
import com.zuekotv.app.data.model.ExploreSubTab
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.SmartFolderKind
import com.zuekotv.app.data.model.SmartFolderSummary
import com.zuekotv.app.data.model.UserAgentPreset
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow
import com.zuekotv.app.data.model.VodSectionFilter
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.util.SmartFolderClassifier

/**
 * Unified "Explorar" Hub (Tab 3 of the 4-item Cyber-Orbital Dock & Orbital Rail):
 * Combines 3D Holographic Smart Folders, Movies Catalog, Series Catalog, and Visual Multiple M3U Lists Manager.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    activeSubTab: ExploreSubTab,
    onSelectSubTab: (ExploreSubTab) -> Unit,
    smartFolders: List<SmartFolderSummary>,
    openedFolder: SmartFolderKind?,
    onOpenFolder: (SmartFolderKind?) -> Unit,
    viewMode: ChannelViewMode,
    onSelectViewMode: (ChannelViewMode) -> Unit,
    allActiveM3uItems: List<MediaItemEntity>,
    recentStreamKeys: Set<String>,
    catalogAddons: List<VodAddonEntity>,
    onOpenAddonHub: (VodAddonEntity) -> Unit,
    onStartVoiceDictation: (ExploreSubTab) -> Unit,
    // Movies state
    movieSectionFilter: VodSectionFilter,
    onSelectMovieSectionFilter: (VodSectionFilter) -> Unit,
    movieCatalogRows: List<VodCatalogRow>,
    isLoadingMovieCatalog: Boolean,
    movieCatalogSearch: String,
    onMovieCatalogSearchChange: (String) -> Unit,
    movieCatalogSearchResults: List<VodCatalogCardItem>,
    onRefreshMovieCatalog: () -> Unit,
    movieWatchlist: List<VodWatchlistEntity>,
    movieCategories: List<String>,
    selectedMovieCategory: String,
    movies: List<MediaItemEntity>,
    onSelectMovieCategory: (String) -> Unit,
    // Series state
    seriesSectionFilter: VodSectionFilter,
    onSelectSeriesSectionFilter: (VodSectionFilter) -> Unit,
    seriesCatalogRows: List<VodCatalogRow>,
    isLoadingSeriesCatalog: Boolean,
    seriesCatalogSearch: String,
    onSeriesCatalogSearchChange: (String) -> Unit,
    seriesCatalogSearchResults: List<VodCatalogCardItem>,
    onRefreshSeriesCatalog: () -> Unit,
    seriesWatchlist: List<VodWatchlistEntity>,
    seriesCategories: List<String>,
    selectedSeriesCategory: String,
    seriesGroups: List<SeriesGroupSummary>,
    activeSeriesGroup: SeriesGroupSummary?,
    activeSeriesEpisodes: List<MediaItemEntity>,
    watchProgressMap: Map<String, WatchProgressEntity>,
    onSelectSeriesCategory: (String) -> Unit,
    onOpenSeriesGroup: (SeriesGroupSummary) -> Unit,
    onCloseSeriesGroup: () -> Unit,
    onToggleEpisodeWatched: (MediaItemEntity, Boolean) -> Unit,
    // Playlists Manager state
    sources: List<PlaylistSourceEntity>,
    isSyncing: Boolean,
    isCleaningM3uWithAi: Boolean,
    onOpenQrMagic: () -> Unit,
    onAddM3uUrl: (String, String, String, UserAgentPreset, String, Int) -> Unit,
    onAddM3uFile: (String, Uri, UserAgentPreset, String) -> Unit,
    onSyncSource: (PlaylistSourceEntity) -> Unit,
    onToggleEnableSource: (PlaylistSourceEntity) -> Unit,
    onToggleLockSource: (PlaylistSourceEntity) -> Unit,
    onDeleteSource: (Long) -> Unit,
    onAutoCleanM3uWithAi: () -> Unit,
    // Common actions
    onOpenVodCatalogItem: (VodCatalogCardItem) -> Unit,
    onGoToAddonSettings: () -> Unit,
    onPlayM3uItem: (MediaItemEntity) -> Unit,
    onOpenM3uDetail: (MediaItemEntity) -> Unit,
    onToggleFavoriteM3u: (MediaItemEntity) -> Unit,
    isCategoryLocked: (MediaType, String) -> Boolean,
    onShowToast: (String) -> Unit
) {
    val isTv = LocalIsTvDevice.current
    val config = LocalConfiguration.current
    val canSplit = isTv || config.screenWidthDp >= 640

    Column(modifier = Modifier.fillMaxSize()) {
        // Cyber-Orbital Sub-Navigation Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExploreSubTab.entries.forEach { tab ->
                    val badge = when (tab) {
                        ExploreSubTab.FOLDERS_3D -> "${smartFolders.size}"
                        ExploreSubTab.PLAYLISTS -> if (sources.isNotEmpty()) "${sources.size}" else null
                        else -> null
                    }
                    GlassFilterChip(
                        label = if (badge != null) "${tab.label} ($badge)" else tab.label,
                        selected = activeSubTab == tab,
                        onClick = { onSelectSubTab(tab) }
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeSubTab) {
                ExploreSubTab.FOLDERS_3D -> {
                    if (openedFolder != null) {
                        BackHandler { onOpenFolder(null) }
                        SmartFolderContentsBrowser(
                            folder = openedFolder,
                            viewMode = viewMode,
                            canSplit = canSplit,
                            onSelectViewMode = onSelectViewMode,
                            allActiveM3uItems = allActiveM3uItems,
                            recentStreamKeys = recentStreamKeys,
                            movieCatalogRows = movieCatalogRows,
                            seriesCatalogRows = seriesCatalogRows,
                            vodWatchlist = movieWatchlist + seriesWatchlist,
                            onBack = { onOpenFolder(null) },
                            onPlayM3u = onPlayM3uItem,
                            onOpenM3uDetail = onOpenM3uDetail,
                            onToggleFavoriteM3u = onToggleFavoriteM3u,
                            onOpenVodItem = onOpenVodCatalogItem
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = if (isTv) 225.dp else 170.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 92.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "folders_3d_intro") {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Carpetas Holográficas Inteligentes",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 22.sp
                                    )
                                    Text(
                                        text = "Tus listas M3U y catálogos organizados automáticamente con estado de señal en tiempo real y conmutador de vista.",
                                        color = ZuekoTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            items(smartFolders, key = { "exp_folder_${it.kind.name}" }) { summary ->
                                HolographicFolderCard(
                                    summary = summary,
                                    selected = false,
                                    compact = false,
                                    onClick = { onOpenFolder(summary.kind) }
                                )
                            }
                        }
                    }
                }

                ExploreSubTab.MOVIES -> {
                    MoviesScreen(
                        sectionFilter = movieSectionFilter,
                        onSelectSectionFilter = onSelectMovieSectionFilter,
                        catalogAddons = catalogAddons,
                        onOpenAddonHub = onOpenAddonHub,
                        onStartVoiceDictation = { onStartVoiceDictation(ExploreSubTab.MOVIES) },
                        catalogRows = movieCatalogRows,
                        isLoadingCatalog = isLoadingMovieCatalog,
                        catalogSearchQuery = movieCatalogSearch,
                        onCatalogSearchChange = onMovieCatalogSearchChange,
                        catalogSearchResults = movieCatalogSearchResults,
                        onRefreshCatalog = onRefreshMovieCatalog,
                        onOpenCatalogItem = onOpenVodCatalogItem,
                        onGoToAddonSettings = onGoToAddonSettings,
                        watchlistItems = movieWatchlist,
                        categories = movieCategories,
                        selectedCategory = selectedMovieCategory,
                        movies = movies,
                        onSelectCategory = onSelectMovieCategory,
                        onOpenMovieDetail = onOpenM3uDetail,
                        isCategoryLocked = { isCategoryLocked(MediaType.MOVIE, it) }
                    )
                }

                ExploreSubTab.SERIES -> {
                    SeriesScreen(
                        sectionFilter = seriesSectionFilter,
                        onSelectSectionFilter = onSelectSeriesSectionFilter,
                        catalogAddons = catalogAddons,
                        onOpenAddonHub = onOpenAddonHub,
                        onStartVoiceDictation = { onStartVoiceDictation(ExploreSubTab.SERIES) },
                        catalogRows = seriesCatalogRows,
                        isLoadingCatalog = isLoadingSeriesCatalog,
                        catalogSearchQuery = seriesCatalogSearch,
                        onCatalogSearchChange = onSeriesCatalogSearchChange,
                        catalogSearchResults = seriesCatalogSearchResults,
                        onRefreshCatalog = onRefreshSeriesCatalog,
                        onOpenCatalogItem = onOpenVodCatalogItem,
                        onGoToAddonSettings = onGoToAddonSettings,
                        watchlistItems = seriesWatchlist,
                        categories = seriesCategories,
                        selectedCategory = selectedSeriesCategory,
                        seriesGroups = seriesGroups,
                        activeGroup = activeSeriesGroup,
                        episodes = activeSeriesEpisodes,
                        watchProgressMap = watchProgressMap,
                        onSelectCategory = onSelectSeriesCategory,
                        onOpenSeriesGroup = onOpenSeriesGroup,
                        onCloseSeriesGroup = onCloseSeriesGroup,
                        onPlayEpisode = onPlayM3uItem,
                        onToggleEpisodeWatched = onToggleEpisodeWatched,
                        isCategoryLocked = { isCategoryLocked(MediaType.SERIES, it) }
                    )
                }

                ExploreSubTab.PLAYLISTS -> {
                    SourcesScreen(
                        sources = sources,
                        isSyncing = isSyncing,
                        isCleaningM3uWithAi = isCleaningM3uWithAi,
                        onOpenQrMagic = onOpenQrMagic,
                        onAddM3uUrl = onAddM3uUrl,
                        onAddM3uFile = onAddM3uFile,
                        onSyncSource = onSyncSource,
                        onToggleEnableSource = onToggleEnableSource,
                        onToggleLockSource = onToggleLockSource,
                        onDeleteSource = onDeleteSource,
                        onAutoCleanM3uWithAi = onAutoCleanM3uWithAi,
                        onShowToast = onShowToast
                    )
                }
            }
        }
    }
}

@Composable
internal fun SmartFolderContentsBrowser(
    folder: SmartFolderKind,
    viewMode: ChannelViewMode,
    canSplit: Boolean,
    onSelectViewMode: (ChannelViewMode) -> Unit,
    allActiveM3uItems: List<MediaItemEntity>,
    recentStreamKeys: Set<String>,
    movieCatalogRows: List<VodCatalogRow>,
    seriesCatalogRows: List<VodCatalogRow>,
    vodWatchlist: List<VodWatchlistEntity>,
    onBack: () -> Unit,
    onPlayM3u: (MediaItemEntity) -> Unit,
    onOpenM3uDetail: (MediaItemEntity) -> Unit,
    onToggleFavoriteM3u: (MediaItemEntity) -> Unit,
    onOpenVodItem: (VodCatalogCardItem) -> Unit
) {
    val isTv = LocalIsTvDevice.current
    val matchingM3u = remember(allActiveM3uItems, folder, recentStreamKeys) {
        allActiveM3uItems.filter { SmartFolderClassifier.matchesSmartFolder(it, folder, recentStreamKeys) }
    }

    val matchingVod = remember(folder, movieCatalogRows, seriesCatalogRows, vodWatchlist) {
        when (folder) {
            SmartFolderKind.FAVORITES -> vodWatchlist.map { wl ->
                VodCatalogCardItem(
                    id = wl.imdbId,
                    imdbId = wl.imdbId.takeIf { it.startsWith("tt") }.orEmpty(),
                    rawCatalogType = wl.rawType,
                    mediaType = wl.mediaType,
                    title = wl.title,
                    posterUrl = wl.posterUrl,
                    backdropUrl = wl.backdropUrl,
                    year = wl.year,
                    rating = wl.rating,
                    genre = wl.genre,
                    synopsis = wl.synopsis,
                    sourceAddonId = wl.sourceAddonId
                )
            }
            SmartFolderKind.MOVIES_SERIES -> (movieCatalogRows.flatMap { it.items.take(12) } +
                seriesCatalogRows.flatMap { it.items.take(12) }).distinctBy { it.primaryMetaId }.take(36)
            SmartFolderKind.KIDS -> (movieCatalogRows + seriesCatalogRows)
                .flatMap { it.items }
                .filter {
                    val g = "${it.title} ${it.genre}".lowercase()
                    g.contains("anim") || g.contains("family") || g.contains("familia") || g.contains("kids")
                }
                .distinctBy { it.primaryMetaId }
                .take(24)
            else -> emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                GlassButton(
                    text = "Carpetas",
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    onClick = onBack
                )
                Column {
                    Text(
                        text = folder.label,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp
                    )
                    Text(
                        text = "${matchingM3u.size} canales/M3U • ${matchingVod.size} títulos de catálogo",
                        color = ZuekoSky,
                        fontSize = 12.sp
                    )
                }
            }

            InstantChannelViewSwitcher(
                currentMode = viewMode,
                allowSplit = canSplit,
                onSelectMode = onSelectViewMode
            )
        }

        if (matchingM3u.isEmpty() && matchingVod.isEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Esta carpeta inteligente aún no tiene elementos. Carga una lista M3U o activa complementos en Ajustes.",
                    color = ZuekoTextSecondary,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else if (viewMode == ChannelViewMode.COMPACT_PRO) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 92.dp)
            ) {
                itemsIndexed(matchingM3u, key = { _, item -> "fld_row_${item.streamKey}" }) { idx, item ->
                    GlassFocusableCard(
                        onClick = {
                            if (item.mediaType == MediaType.LIVE) onPlayM3u(item) else onOpenM3uDetail(item)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "#${"%03d".format(idx + 1)}",
                                color = ZuekoSky,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                            MediaArtwork(
                                imageUrl = item.logoUrl,
                                title = item.cleanTitle.ifBlank { item.title },
                                contentScale = ContentScale.Fit,
                                maxWidthPx = 110,
                                maxHeightPx = 110,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.cleanTitle.ifBlank { item.title },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.mediaType.label} • ${item.category}",
                                    color = ZuekoTextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            GlassIconButton(
                                icon = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorito",
                                tint = if (item.isFavorite) ZuekoRose else ZuekoTextSecondary,
                                buttonSize = 32.dp,
                                iconSize = 16.dp,
                                onClick = { onToggleFavoriteM3u(item) }
                            )
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = if (isTv) 164.dp else 144.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 92.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(matchingM3u, key = { _, item -> "fld_grid_${item.streamKey}" }) { idx, item ->
                    val clean = item.cleanTitle.ifBlank { item.title }
                    GlassFocusableCard(
                        onClick = {
                            if (item.mediaType == MediaType.LIVE) onPlayM3u(item) else onOpenM3uDetail(item)
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("#${"%03d".format(idx + 1)}", color = ZuekoSky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (item.mediaType == MediaType.LIVE) "● VIVO" else item.mediaType.label.uppercase(),
                                    color = if (item.mediaType == MediaType.LIVE) ZuekoEmerald else ZuekoViolet,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            MediaArtwork(
                                imageUrl = item.logoUrl,
                                title = clean,
                                contentScale = if (item.mediaType == MediaType.LIVE) ContentScale.Fit else ContentScale.Crop,
                                maxWidthPx = 220,
                                maxHeightPx = 260,
                                modifier = Modifier
                                    .size(if (item.mediaType == MediaType.LIVE) 74.dp else 110.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Text(
                                text = clean,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.category,
                                color = ZuekoTextSecondary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                items(matchingVod, key = { "fld_vod_${it.primaryMetaId}" }) { card ->
                    GlassFocusableCard(onClick = { onOpenVodItem(card) }) {
                        Column {
                            MediaArtwork(
                                imageUrl = card.posterUrl,
                                title = card.title,
                                maxWidthPx = 280,
                                maxHeightPx = 420,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                            )
                            Column(modifier = Modifier.padding(9.dp)) {
                                Text(
                                    text = card.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = card.sourceAddonName.ifBlank { "Catálogo VOD" },
                                    color = ZuekoViolet,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
