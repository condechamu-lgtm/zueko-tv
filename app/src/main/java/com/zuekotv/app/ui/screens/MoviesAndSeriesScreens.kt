package com.zuekotv.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.SeriesGroupSummary
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.local.VodWatchlistEntity
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow
import com.zuekotv.app.data.model.VodSectionFilter
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalDynamicAccentColor
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoviesScreen(
    sectionFilter: VodSectionFilter,
    onSelectSectionFilter: (VodSectionFilter) -> Unit,
    catalogAddons: List<VodAddonEntity>,
    onOpenAddonHub: (VodAddonEntity) -> Unit,
    onStartVoiceDictation: () -> Unit,
    catalogRows: List<VodCatalogRow>,
    isLoadingCatalog: Boolean,
    catalogSearchQuery: String,
    onCatalogSearchChange: (String) -> Unit,
    catalogSearchResults: List<VodCatalogCardItem>,
    onRefreshCatalog: () -> Unit,
    onOpenCatalogItem: (VodCatalogCardItem) -> Unit,
    onGoToAddonSettings: () -> Unit = {},
    watchlistItems: List<VodWatchlistEntity>,
    categories: List<String>,
    selectedCategory: String,
    movies: List<MediaItemEntity>,
    onSelectCategory: (String) -> Unit,
    onOpenMovieDetail: (MediaItemEntity) -> Unit,
    isCategoryLocked: (String) -> Boolean
) {
    val isTv = LocalIsTvDevice.current
    val addonRows = remember(catalogRows) { catalogRows.filter { it.isAddonRow } }
    var showInlineSearch by remember { mutableStateOf(false) }
    var selectedRowIdFilter by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = if (isTv) 14.dp else 12.dp,
                vertical = if (isTv) 4.dp else 8.dp
            ),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
    ) {
        // Slim Single-Line Filter Bar (34.dp on TV, zero banners or dead vertical padding)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) TvVisualDensitySpec.TV_FILTER_BAR_HEIGHT_DP.dp else 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(VodSectionFilter.entries, key = { "mov_sec_${it.name}" }) { filter ->
                    val countBadge = when (filter) {
                        VodSectionFilter.ALL -> null
                        VodSectionFilter.BY_ADDON -> if (addonRows.isNotEmpty()) "${addonRows.size}" else null
                        VodSectionFilter.MY_M3U -> if (movies.isNotEmpty()) "${movies.size}" else null
                        VodSectionFilter.MY_LIST -> {
                            val total = watchlistItems.size + movies.count { it.isFavorite }
                            if (total > 0) "$total" else null
                        }
                    }
                    GlassFilterChip(
                        label = if (countBadge != null) "${filter.label} ($countBadge)" else filter.label,
                        selected = sectionFilter == filter && (filter != VodSectionFilter.ALL || selectedRowIdFilter.isEmpty()),
                        onClick = {
                            onSelectSectionFilter(filter)
                            if (filter == VodSectionFilter.ALL) selectedRowIdFilter = ""
                        }
                    )
                }

                if (sectionFilter == VodSectionFilter.ALL && catalogRows.size > 1) {
                    items(catalogRows, key = { "mov_row_chip_${it.rowId}" }) { row ->
                        GlassFilterChip(
                            label = row.title,
                            selected = selectedRowIdFilter == row.rowId,
                            onClick = {
                                selectedRowIdFilter = if (selectedRowIdFilter == row.rowId) "" else row.rowId
                            }
                        )
                    }
                }

                if (sectionFilter == VodSectionFilter.MY_M3U && categories.isNotEmpty()) {
                    item(key = "m3u_mov_cat_all") {
                        GlassFilterChip(
                            label = "Todos los géneros",
                            selected = selectedCategory.isEmpty(),
                            onClick = { onSelectCategory("") }
                        )
                    }
                    items(categories, key = { "m3u_mov_cat_$it" }) { cat ->
                        val locked = isCategoryLocked(cat)
                        GlassFilterChip(
                            label = cat,
                            leadingTextBadge = if (locked) "🔒" else null,
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(cat) }
                        )
                    }
                }

                if (catalogAddons.isNotEmpty() && (sectionFilter == VodSectionFilter.ALL || sectionFilter == VodSectionFilter.BY_ADDON)) {
                    items(catalogAddons, key = { "mov_addon_chip_${it.id}" }) { addon ->
                        GlassFilterChip(
                            label = "🧩 ${addon.name}",
                            selected = false,
                            onClick = { onOpenAddonHub(addon) }
                        )
                    }
                }
            }

            GlassIconButton(
                icon = Icons.Default.Search,
                contentDescription = "Buscar película",
                tint = if (showInlineSearch || catalogSearchQuery.isNotBlank()) ZuekoEmerald else ZuekoSky,
                buttonSize = if (isTv) 30.dp else 34.dp,
                iconSize = if (isTv) 15.dp else 17.dp,
                onClick = {
                    showInlineSearch = !showInlineSearch
                    if (!showInlineSearch && catalogSearchQuery.isNotBlank()) onCatalogSearchChange("")
                }
            )
            GlassIconButton(
                icon = ZuekoIcons.Microphone,
                contentDescription = "Dictado por voz",
                tint = ZuekoSky,
                buttonSize = if (isTv) 30.dp else 34.dp,
                iconSize = if (isTv) 15.dp else 17.dp,
                onClick = {
                    showInlineSearch = true
                    onStartVoiceDictation()
                }
            )
            GlassIconButton(
                icon = Icons.Default.Refresh,
                contentDescription = "Actualizar cartelera",
                tint = ZuekoSky,
                buttonSize = if (isTv) 30.dp else 34.dp,
                iconSize = if (isTv) 15.dp else 17.dp,
                onClick = onRefreshCatalog
            )
        }

        when (sectionFilter) {
            VodSectionFilter.ALL -> {
                ContinuousMultiRowCatalogGrid(
                    placeholder = "Buscar película o usar micrófono...",
                    showSearchField = showInlineSearch || catalogSearchQuery.isNotBlank(),
                    searchQuery = catalogSearchQuery,
                    onSearchChange = onCatalogSearchChange,
                    onStartVoiceDictation = onStartVoiceDictation,
                    searchResults = catalogSearchResults,
                    rows = catalogRows,
                    selectedRowIdFilter = selectedRowIdFilter,
                    isLoading = isLoadingCatalog,
                    isTv = isTv,
                    onOpenItem = onOpenCatalogItem,
                    onGoToAddonSettings = onGoToAddonSettings
                )
            }

            VodSectionFilter.BY_ADDON -> {
                StreamingCatalogRowsView(
                    placeholder = "Buscar película en tus add-ons...",
                    showSearchField = showInlineSearch || catalogSearchQuery.isNotBlank(),
                    searchQuery = catalogSearchQuery,
                    onSearchChange = onCatalogSearchChange,
                    onStartVoiceDictation = onStartVoiceDictation,
                    catalogAddons = catalogAddons,
                    onOpenAddonHub = onOpenAddonHub,
                    searchResults = catalogSearchResults,
                    rows = addonRows.ifEmpty { catalogRows },
                    onlyAddonsMode = addonRows.isNotEmpty(),
                    isLoading = isLoadingCatalog,
                    isTv = isTv,
                    onOpenItem = onOpenCatalogItem,
                    onGoToAddonSettings = onGoToAddonSettings
                )
            }

            VodSectionFilter.MY_M3U -> {
                if (movies.isEmpty()) {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Aún no hay películas cargadas en Mis M3U. Explora 'Todos' arriba o agrega una lista M3U.",
                            color = ZuekoTextSecondary,
                            fontSize = 13.sp,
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
                        items(movies, key = { it.streamKey }) { movie ->
                            PosterGridCard(
                                title = movie.cleanTitle.ifBlank { movie.title },
                                posterUrl = movie.logoUrl,
                                badge = movie.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                                    ?: movie.year.takeIf { it.isNotBlank() },
                                subtitle = movie.genre.ifBlank { movie.category },
                                onClick = { onOpenMovieDetail(movie) }
                            )
                        }
                    }
                }
            }

            VodSectionFilter.MY_LIST -> {
                val m3uFavMovies = remember(movies) { movies.filter { it.isFavorite } }
                if (watchlistItems.isEmpty() && m3uFavMovies.isEmpty()) {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Tu lista de películas está vacía. Abre cualquier película del Catálogo y pulsa '+ Mi Lista' para guardarla aquí.",
                            color = ZuekoTextSecondary,
                            fontSize = 13.sp,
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
                        items(watchlistItems, key = { "wl_${it.imdbId}" }) { wl ->
                            PosterGridCard(
                                title = wl.title,
                                posterUrl = wl.posterUrl,
                                badge = wl.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                                    ?: wl.year.takeIf { it.isNotBlank() },
                                subtitle = wl.genre.ifBlank { "Catálogo VOD" },
                                onClick = {
                                    onOpenCatalogItem(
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
                                    )
                                }
                            )
                        }
                        items(m3uFavMovies, key = { "m3u_${it.streamKey}" }) { movie ->
                            PosterGridCard(
                                title = movie.cleanTitle.ifBlank { movie.title },
                                posterUrl = movie.logoUrl,
                                badge = movie.year.takeIf { it.isNotBlank() } ?: "M3U",
                                subtitle = movie.category,
                                onClick = { onOpenMovieDetail(movie) }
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
fun SeriesScreen(
    sectionFilter: VodSectionFilter,
    onSelectSectionFilter: (VodSectionFilter) -> Unit,
    catalogAddons: List<VodAddonEntity>,
    onOpenAddonHub: (VodAddonEntity) -> Unit,
    onStartVoiceDictation: () -> Unit,
    catalogRows: List<VodCatalogRow>,
    isLoadingCatalog: Boolean,
    catalogSearchQuery: String,
    onCatalogSearchChange: (String) -> Unit,
    catalogSearchResults: List<VodCatalogCardItem>,
    onRefreshCatalog: () -> Unit,
    onOpenCatalogItem: (VodCatalogCardItem) -> Unit,
    onGoToAddonSettings: () -> Unit = {},
    watchlistItems: List<VodWatchlistEntity>,
    categories: List<String>,
    selectedCategory: String,
    seriesGroups: List<SeriesGroupSummary>,
    activeGroup: SeriesGroupSummary?,
    episodes: List<MediaItemEntity>,
    watchProgressMap: Map<String, WatchProgressEntity>,
    onSelectCategory: (String) -> Unit,
    onOpenSeriesGroup: (SeriesGroupSummary) -> Unit,
    onCloseSeriesGroup: () -> Unit,
    onPlayEpisode: (MediaItemEntity) -> Unit,
    onToggleEpisodeWatched: (MediaItemEntity, Boolean) -> Unit,
    isCategoryLocked: (String) -> Boolean
) {
    if (sectionFilter == VodSectionFilter.MY_M3U && activeGroup != null) {
        SeriesDetailView(
            group = activeGroup,
            localEpisodes = episodes,
            watchProgressMap = watchProgressMap,
            onBack = onCloseSeriesGroup,
            onPlayEpisode = onPlayEpisode,
            onToggleWatched = onToggleEpisodeWatched
        )
        return
    }

    val isTv = LocalIsTvDevice.current
    val addonRows = remember(catalogRows) { catalogRows.filter { it.isAddonRow } }
    var showInlineSearch by remember { mutableStateOf(false) }
    var selectedRowIdFilter by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = if (isTv) 14.dp else 12.dp,
                vertical = if (isTv) 4.dp else 8.dp
            ),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
    ) {
        // Slim Single-Line Filter Bar (34.dp on TV, zero banners or dead vertical space)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) TvVisualDensitySpec.TV_FILTER_BAR_HEIGHT_DP.dp else 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(VodSectionFilter.entries, key = { "ser_sec_${it.name}" }) { filter ->
                    val countBadge = when (filter) {
                        VodSectionFilter.ALL -> null
                        VodSectionFilter.BY_ADDON -> if (addonRows.isNotEmpty()) "${addonRows.size}" else null
                        VodSectionFilter.MY_M3U -> if (seriesGroups.isNotEmpty()) "${seriesGroups.size}" else null
                        VodSectionFilter.MY_LIST -> if (watchlistItems.isNotEmpty()) "${watchlistItems.size}" else null
                    }
                    GlassFilterChip(
                        label = if (countBadge != null) "${filter.label} ($countBadge)" else filter.label,
                        selected = sectionFilter == filter && (filter != VodSectionFilter.ALL || selectedRowIdFilter.isEmpty()),
                        onClick = {
                            onSelectSectionFilter(filter)
                            if (filter == VodSectionFilter.ALL) selectedRowIdFilter = ""
                        }
                    )
                }

                if (sectionFilter == VodSectionFilter.ALL && catalogRows.size > 1) {
                    items(catalogRows, key = { "ser_row_chip_${it.rowId}" }) { row ->
                        GlassFilterChip(
                            label = row.title,
                            selected = selectedRowIdFilter == row.rowId,
                            onClick = {
                                selectedRowIdFilter = if (selectedRowIdFilter == row.rowId) "" else row.rowId
                            }
                        )
                    }
                }

                if (sectionFilter == VodSectionFilter.MY_M3U && categories.isNotEmpty()) {
                    item(key = "m3u_ser_cat_all") {
                        GlassFilterChip(
                            label = "Todas",
                            selected = selectedCategory.isEmpty(),
                            onClick = { onSelectCategory("") }
                        )
                    }
                    items(categories, key = { "m3u_ser_cat_$it" }) { cat ->
                        val locked = isCategoryLocked(cat)
                        GlassFilterChip(
                            label = cat,
                            leadingTextBadge = if (locked) "🔒" else null,
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(cat) }
                        )
                    }
                }

                if (catalogAddons.isNotEmpty() && (sectionFilter == VodSectionFilter.ALL || sectionFilter == VodSectionFilter.BY_ADDON)) {
                    items(catalogAddons, key = { "ser_addon_chip_${it.id}" }) { addon ->
                        GlassFilterChip(
                            label = "🧩 ${addon.name}",
                            selected = false,
                            onClick = { onOpenAddonHub(addon) }
                        )
                    }
                }
            }

            GlassIconButton(
                icon = Icons.Default.Search,
                contentDescription = "Buscar serie",
                tint = if (showInlineSearch || catalogSearchQuery.isNotBlank()) ZuekoEmerald else ZuekoSky,
                buttonSize = if (isTv) 30.dp else 34.dp,
                iconSize = if (isTv) 15.dp else 17.dp,
                onClick = {
                    showInlineSearch = !showInlineSearch
                    if (!showInlineSearch && catalogSearchQuery.isNotBlank()) onCatalogSearchChange("")
                }
            )
            GlassIconButton(
                icon = ZuekoIcons.Microphone,
                contentDescription = "Dictado por voz",
                tint = ZuekoSky,
                buttonSize = if (isTv) 30.dp else 34.dp,
                iconSize = if (isTv) 15.dp else 17.dp,
                onClick = {
                    showInlineSearch = true
                    onStartVoiceDictation()
                }
            )
            GlassIconButton(
                icon = Icons.Default.Refresh,
                contentDescription = "Actualizar cartelera",
                tint = ZuekoSky,
                buttonSize = if (isTv) 30.dp else 34.dp,
                iconSize = if (isTv) 15.dp else 17.dp,
                onClick = onRefreshCatalog
            )
        }

        when (sectionFilter) {
            VodSectionFilter.ALL -> {
                ContinuousMultiRowCatalogGrid(
                    placeholder = "Buscar serie o anime o usar micrófono...",
                    showSearchField = showInlineSearch || catalogSearchQuery.isNotBlank(),
                    searchQuery = catalogSearchQuery,
                    onSearchChange = onCatalogSearchChange,
                    onStartVoiceDictation = onStartVoiceDictation,
                    searchResults = catalogSearchResults,
                    rows = catalogRows,
                    selectedRowIdFilter = selectedRowIdFilter,
                    isLoading = isLoadingCatalog,
                    isTv = isTv,
                    onOpenItem = onOpenCatalogItem,
                    onGoToAddonSettings = onGoToAddonSettings
                )
            }

            VodSectionFilter.BY_ADDON -> {
                StreamingCatalogRowsView(
                    placeholder = "Buscar serie en tus add-ons...",
                    showSearchField = showInlineSearch || catalogSearchQuery.isNotBlank(),
                    searchQuery = catalogSearchQuery,
                    onSearchChange = onCatalogSearchChange,
                    onStartVoiceDictation = onStartVoiceDictation,
                    catalogAddons = catalogAddons,
                    onOpenAddonHub = onOpenAddonHub,
                    searchResults = catalogSearchResults,
                    rows = addonRows.ifEmpty { catalogRows },
                    onlyAddonsMode = addonRows.isNotEmpty(),
                    isLoading = isLoadingCatalog,
                    isTv = isTv,
                    onOpenItem = onOpenCatalogItem,
                    onGoToAddonSettings = onGoToAddonSettings
                )
            }

            VodSectionFilter.MY_M3U -> {
                if (seriesGroups.isEmpty()) {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Aún no hay series cargadas en Mis M3U. Explora 'Todos' arriba o carga una lista M3U con series.",
                            color = ZuekoTextSecondary,
                            fontSize = 13.sp,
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
                        items(seriesGroups, key = { it.representativeKey }) { grp ->
                            val badge = when {
                                grp.rating.isNotBlank() -> "★ ${grp.rating}"
                                grp.episodeCount > 1 -> "${grp.episodeCount} eps"
                                else -> "Serie"
                            }
                            PosterGridCard(
                                title = grp.seriesName,
                                posterUrl = grp.posterUrl,
                                badge = badge,
                                subtitle = grp.genre.ifBlank { grp.category },
                                onClick = { onOpenSeriesGroup(grp) }
                            )
                        }
                    }
                }
            }

            VodSectionFilter.MY_LIST -> {
                if (watchlistItems.isEmpty()) {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Tu lista de series está vacía. Abre cualquier serie del Catálogo y pulsa '+ Mi Lista' para guardarla aquí.",
                            color = ZuekoTextSecondary,
                            fontSize = 13.sp,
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
                        items(watchlistItems, key = { "wl_${it.imdbId}" }) { wl ->
                            PosterGridCard(
                                title = wl.title,
                                posterUrl = wl.posterUrl,
                                badge = wl.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                                    ?: wl.year.takeIf { it.isNotBlank() },
                                subtitle = wl.genre.ifBlank { "Catálogo VOD" },
                                onClick = {
                                    onOpenCatalogItem(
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
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Continuous Multi-Row Catalog Grid for Películas PRO and Series (v1.2.2):
 * Displays all active catalog titles in a 7-column grid on Android TV (3+ full rows visible simultaneously)
 * and a comfortable 3-column grid on mobile.
 */
@Composable
private fun ContinuousMultiRowCatalogGrid(
    placeholder: String,
    showSearchField: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onStartVoiceDictation: () -> Unit,
    searchResults: List<VodCatalogCardItem>,
    rows: List<VodCatalogRow>,
    selectedRowIdFilter: String,
    isLoading: Boolean,
    isTv: Boolean,
    onOpenItem: (VodCatalogCardItem) -> Unit,
    onGoToAddonSettings: () -> Unit
) {
    val dynAccent = LocalDynamicAccentColor.current
    val gridItems = remember(rows, selectedRowIdFilter, searchQuery, searchResults) {
        if (searchQuery.trim().length >= 2) {
            searchResults
        } else {
            val sourceRows = if (selectedRowIdFilter.isNotBlank()) {
                rows.filter { it.rowId == selectedRowIdFilter }
            } else {
                rows
            }
            val dedup = LinkedHashMap<String, VodCatalogCardItem>()
            for (r in sourceRows) {
                for (item in r.items) {
                    dedup.putIfAbsent(item.effectiveId, item)
                }
            }
            dedup.values.toList()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showSearchField) {
            CompactCatalogSearchBar(
                placeholder = placeholder,
                searchQuery = searchQuery,
                onSearchChange = onSearchChange,
                onStartVoiceDictation = onStartVoiceDictation,
                dynAccent = dynAccent
            )
        }

        when {
            isLoading && gridItems.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = dynAccent, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Text("Cargando catálogos y add-ons...", color = Color.White, fontSize = 13.sp)
                    }
                }
            }

            gridItems.isEmpty() -> {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (searchQuery.trim().length >= 2) {
                                "No se encontraron títulos para \"$searchQuery\"."
                            } else {
                                "No hay títulos visibles actualmente. Verifica tu conexión o configura Extensiones VOD en Ajustes."
                            },
                            color = ZuekoTextSecondary,
                            fontSize = 13.sp
                        )
                        if (searchQuery.trim().length < 2) {
                            GlassButton(
                                text = "Ir a Ajustes → Extensiones VOD",
                                icon = Icons.Default.Settings,
                                accent = true,
                                onClick = onGoToAddonSettings
                            )
                        }
                    }
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(
                        if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                    contentPadding = PaddingValues(
                        start = 4.dp,
                        end = 4.dp,
                        top = 3.dp,
                        bottom = if (isTv) 20.dp else 88.dp
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(gridItems, key = { "cont_grid_${it.rawCatalogType}_${it.effectiveId}" }) { item ->
                        val badge = item.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                            ?: item.year.takeIf { it.isNotBlank() }
                        TvAdaptiveCatalogPosterCard(
                            title = item.title,
                            posterUrl = item.posterUrl.ifBlank { item.backdropUrl },
                            badgeText = badge,
                            topStartBadgeText = item.year.takeIf { it.isNotBlank() && item.rating.isNotBlank() }?.take(4),
                            mobileSubtitle = listOfNotNull(
                                item.year.takeIf { it.isNotBlank() },
                                item.genre.takeIf { it.isNotBlank() }
                            ).joinToString(" • ").ifBlank { item.mediaType.label },
                            onClick = { onOpenItem(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactCatalogSearchBar(
    placeholder: String,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onStartVoiceDictation: () -> Unit,
    dynAccent: Color
) {
    GlassPanel(shape = RoundedCornerShape(14.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(placeholder, color = ZuekoTextMuted, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = dynAccent, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                Row(
                    modifier = Modifier.padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GlassIconButton(
                        icon = ZuekoIcons.Microphone,
                        contentDescription = "Dictado por voz",
                        tint = dynAccent,
                        buttonSize = 28.dp,
                        iconSize = 15.dp,
                        onClick = onStartVoiceDictation
                    )
                    if (searchQuery.isNotEmpty()) {
                        GlassIconButton(
                            icon = Icons.Default.Close,
                            contentDescription = "Limpiar",
                            buttonSize = 28.dp,
                            iconSize = 15.dp,
                            onClick = { onSearchChange("") }
                        )
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = dynAccent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = dynAccent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamingCatalogRowsView(
    placeholder: String,
    showSearchField: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onStartVoiceDictation: () -> Unit,
    catalogAddons: List<VodAddonEntity>,
    onOpenAddonHub: (VodAddonEntity) -> Unit,
    searchResults: List<VodCatalogCardItem>,
    rows: List<VodCatalogRow>,
    onlyAddonsMode: Boolean,
    isLoading: Boolean,
    isTv: Boolean,
    onOpenItem: (VodCatalogCardItem) -> Unit,
    onGoToAddonSettings: () -> Unit
) {
    val dynAccent = LocalDynamicAccentColor.current

    val distinctAddonNames = remember(rows) {
        rows.filter { it.isAddonRow && it.addonName.isNotBlank() }
            .map { it.addonName }
            .distinct()
    }
    var selectedAddonFilter by remember { mutableStateOf("") }
    val filteredRows = remember(rows, onlyAddonsMode, selectedAddonFilter) {
        if (onlyAddonsMode && selectedAddonFilter.isNotBlank()) {
            rows.filter { it.addonName == selectedAddonFilter }
        } else {
            rows
        }
    }

    if (searchQuery.trim().length >= 2) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (showSearchField) {
                CompactCatalogSearchBar(placeholder, searchQuery, onSearchChange, onStartVoiceDictation, dynAccent)
            }
            if (searchResults.isEmpty()) {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No se encontraron títulos para \"$searchQuery\".",
                        color = ZuekoTextSecondary,
                        modifier = Modifier.padding(16.dp)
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
                    items(searchResults, key = { it.primaryMetaId }) { item ->
                        CatalogRowPosterCard(item = item, onClick = { onOpenItem(item) })
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 14.dp),
        contentPadding = PaddingValues(bottom = if (isTv) 20.dp else 88.dp)
    ) {
        if (showSearchField) {
            item(key = "cat_rows_search") {
                CompactCatalogSearchBar(placeholder, searchQuery, onSearchChange, onStartVoiceDictation, dynAccent)
            }
        }

        if (onlyAddonsMode && distinctAddonNames.size > 1) {
            item(key = "addon_name_filter_strip") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        GlassFilterChip(
                            label = "Todos los Add-ons",
                            selected = selectedAddonFilter.isEmpty(),
                            onClick = { selectedAddonFilter = "" }
                        )
                    }
                    items(distinctAddonNames, key = { it }) { name ->
                        GlassFilterChip(
                            label = name,
                            selected = selectedAddonFilter == name,
                            onClick = { selectedAddonFilter = name }
                        )
                    }
                }
            }
        }

        if (isLoading && filteredRows.isEmpty()) {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = dynAccent, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Text("Cargando catálogos y add-ons...", color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        } else if (filteredRows.isEmpty()) {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (onlyAddonsMode) {
                                "Aún no tienes filas de catálogos de Add-ons activas aquí. Instala o configura un Add-on con recurso 'catalog' en Ajustes → Extensiones VOD."
                            } else {
                                "No hay filas visibles actualmente."
                            },
                            color = ZuekoTextSecondary,
                            fontSize = 13.sp
                        )
                        GlassButton(
                            text = "Ir a Ajustes → Extensiones VOD",
                            icon = Icons.Default.Settings,
                            accent = true,
                            onClick = onGoToAddonSettings
                        )
                    }
                }
            }
        } else {
            items(filteredRows, key = { it.rowId }) { row ->
                val matchingAddon = remember(row.addonId, catalogAddons) {
                    catalogAddons.firstOrNull { it.id == row.addonId }
                }
                Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 3.dp else 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (isTv) 1.dp else 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (row.isAddonRow) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(ZuekoViolet.copy(alpha = 0.24f))
                                        .border(0.8.dp, ZuekoViolet.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "ADD-ON",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Text(
                                text = row.title,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isTv) 13.sp else 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (matchingAddon != null) {
                            GlassFilterChip(
                                label = "Ver todo",
                                selected = false,
                                onClick = { onOpenAddonHub(matchingAddon) }
                            )
                        }
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 3.dp)
                    ) {
                        items(row.items, key = { "${row.rowId}_${it.primaryMetaId}" }) { item ->
                            CatalogRowPosterCard(
                                item = item,
                                isCarouselItem = true,
                                onClick = { onOpenItem(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogRowPosterCard(
    item: VodCatalogCardItem,
    isCarouselItem: Boolean = false,
    onClick: () -> Unit
) {
    val badge = item.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
        ?: item.year.takeIf { it.isNotBlank() }

    TvAdaptiveCatalogPosterCard(
        title = item.title,
        posterUrl = item.posterUrl.ifBlank { item.backdropUrl },
        badgeText = badge,
        topStartBadgeText = item.year.takeIf { it.isNotBlank() && item.rating.isNotBlank() }?.take(4),
        mobileSubtitle = listOfNotNull(
            item.year.takeIf { it.isNotBlank() },
            item.genre.takeIf { it.isNotBlank() }
        ).joinToString(" • ").ifBlank { item.mediaType.label },
        tvFixedWidth = if (isCarouselItem) TvVisualDensitySpec.TV_CAROUSEL_CARD_WIDTH_DP.dp else null,
        mobileFixedWidth = if (isCarouselItem) 132.dp else null,
        onClick = onClick
    )
}

@Composable
private fun SeriesDetailView(
    group: SeriesGroupSummary,
    localEpisodes: List<MediaItemEntity>,
    watchProgressMap: Map<String, WatchProgressEntity>,
    onBack: () -> Unit,
    onPlayEpisode: (MediaItemEntity) -> Unit,
    onToggleWatched: (MediaItemEntity, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    val playableLocal = remember(localEpisodes) {
        localEpisodes.filter { it.streamUrl.isNotBlank() }
    }

    val seasons = remember(playableLocal) {
        playableLocal.map { it.seasonNumber.coerceAtLeast(1) }.distinct().sorted()
    }

    var selectedSeason by remember(seasons) {
        mutableIntStateOf(seasons.firstOrNull() ?: 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassButton(
                text = "Series",
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                onClick = onBack
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.seriesName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        group.category.takeIf { it.isNotBlank() },
                        group.genre.takeIf { it.isNotBlank() },
                        group.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                    ).joinToString(" • "),
                    color = ZuekoCyan,
                    fontSize = 11.5.sp
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (seasons.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(seasons, key = { it }) { sNum ->
                    GlassFilterChip(
                        label = "Temporada $sNum",
                        selected = selectedSeason == sNum,
                        onClick = { selectedSeason = sNum }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 26.dp)
        ) {
            if (playableLocal.isNotEmpty()) {
                val filtered = playableLocal.filter { it.seasonNumber.coerceAtLeast(1) == selectedSeason }
                items(filtered, key = { it.streamKey }) { ep ->
                    val wp = watchProgressMap[ep.streamKey]
                    val isWatched = wp?.isCompleted == true
                    val frac = if (wp != null && wp.durationMs > 0) {
                        (wp.positionMs.toFloat() / wp.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    GlassFocusableCard(
                        onClick = { onPlayEpisode(ep) },
                        focusScale = 1.02f,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ZuekoCyan)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "T${ep.seasonNumber.coerceAtLeast(1)} E${ep.episodeNumber.coerceAtLeast(1)} — ${ep.title}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ep.synopsis.isNotBlank()) {
                                    Text(
                                        text = ep.synopsis,
                                        color = ZuekoTextSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (frac > 0.02f && !isWatched) {
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        color = ZuekoCyan,
                                        trackColor = Color.White.copy(alpha = 0.18f),
                                        modifier = Modifier.fillMaxWidth(0.55f).height(3.5.dp)
                                    )
                                }
                            }
                            if (isWatched) {
                                Text(
                                    text = "✓ Visto",
                                    color = ZuekoEmerald,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                            GlassIconButton(
                                icon = Icons.Default.Check,
                                contentDescription = "Marcar visto",
                                tint = if (isWatched) ZuekoEmerald else ZuekoTextMuted,
                                buttonSize = 30.dp,
                                iconSize = 15.dp,
                                onClick = { onToggleWatched(ep, !isWatched) }
                            )
                        }
                    }
                }
            } else {
                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No se encontraron episodios reproducibles para esta serie.",
                            color = ZuekoTextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterGridCard(
    title: String,
    posterUrl: String,
    badge: String?,
    subtitle: String,
    onClick: () -> Unit
) {
    TvAdaptiveCatalogPosterCard(
        title = title,
        posterUrl = posterUrl,
        badgeText = badge,
        mobileSubtitle = subtitle,
        onClick = onClick
    )
}

