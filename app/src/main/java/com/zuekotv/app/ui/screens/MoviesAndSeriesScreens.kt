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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Películas",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = when (sectionFilter) {
                        VodSectionFilter.ALL -> "Add-ons activos, estrenos del año y tendencias"
                        VodSectionFilter.BY_ADDON -> "${addonRows.size} fila(s) desde tus Extensiones VOD"
                        VodSectionFilter.MY_M3U -> "${movies.size} títulos desde tus listas M3U / M3U8"
                        VodSectionFilter.MY_LIST -> "Tus películas guardadas en Mi Lista"
                    },
                    fontSize = 12.sp,
                    color = ZuekoTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (sectionFilter == VodSectionFilter.ALL || sectionFilter == VodSectionFilter.BY_ADDON) {
                Spacer(Modifier.width(10.dp))
                GlassButton(
                    text = if (isLoadingCatalog) "Actualizando..." else "Actualizar cartelera",
                    icon = Icons.Default.Refresh,
                    enabled = !isLoadingCatalog,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = onRefreshCatalog
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VodSectionFilter.entries.forEach { filter ->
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
                    selected = sectionFilter == filter,
                    onClick = { onSelectSectionFilter(filter) }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        when (sectionFilter) {
            VodSectionFilter.ALL -> {
                StreamingCatalogRowsView(
                    placeholder = "Buscar película o usar micrófono...",
                    searchQuery = catalogSearchQuery,
                    onSearchChange = onCatalogSearchChange,
                    onStartVoiceDictation = onStartVoiceDictation,
                    catalogAddons = catalogAddons,
                    onOpenAddonHub = onOpenAddonHub,
                    searchResults = catalogSearchResults,
                    rows = catalogRows,
                    onlyAddonsMode = false,
                    isLoading = isLoadingCatalog,
                    isTv = isTv,
                    onOpenItem = onOpenCatalogItem,
                    onGoToAddonSettings = onGoToAddonSettings
                )
            }

            VodSectionFilter.BY_ADDON -> {
                StreamingCatalogRowsView(
                    placeholder = "Buscar película en tus add-ons...",
                    searchQuery = catalogSearchQuery,
                    onSearchChange = onCatalogSearchChange,
                    onStartVoiceDictation = onStartVoiceDictation,
                    catalogAddons = catalogAddons,
                    onOpenAddonHub = onOpenAddonHub,
                    searchResults = catalogSearchResults,
                    rows = addonRows,
                    onlyAddonsMode = true,
                    isLoading = isLoadingCatalog,
                    isTv = isTv,
                    onOpenItem = onOpenCatalogItem,
                    onGoToAddonSettings = onGoToAddonSettings
                )
            }

            VodSectionFilter.MY_M3U -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 14.dp)
                ) {
                    item {
                        GlassFilterChip(
                            label = "Todos los géneros",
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

                if (movies.isEmpty()) {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Aún no hay películas cargadas en Mis M3U. Explora 'Todos' arriba o agrega una lista M3U en 'Listas'.",
                            color = ZuekoTextSecondary,
                            modifier = Modifier.padding(22.dp)
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isTv) 164.dp else 148.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 26.dp),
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
                            modifier = Modifier.padding(22.dp)
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isTv) 164.dp else 148.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 26.dp),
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Series",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = when (sectionFilter) {
                        VodSectionFilter.ALL -> "Add-ons activos, tendencias, anime y temporadas completas"
                        VodSectionFilter.BY_ADDON -> "${addonRows.size} fila(s) desde tus Extensiones VOD"
                        VodSectionFilter.MY_M3U -> "${seriesGroups.size} series agrupadas desde tus listas M3U"
                        VodSectionFilter.MY_LIST -> "Tus series guardadas en Mi Lista"
                    },
                    fontSize = 12.sp,
                    color = ZuekoTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (sectionFilter == VodSectionFilter.ALL || sectionFilter == VodSectionFilter.BY_ADDON) {
                Spacer(Modifier.width(10.dp))
                GlassButton(
                    text = if (isLoadingCatalog) "Actualizando..." else "Actualizar cartelera",
                    icon = Icons.Default.Refresh,
                    enabled = !isLoadingCatalog,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = onRefreshCatalog
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VodSectionFilter.entries.forEach { filter ->
                val countBadge = when (filter) {
                    VodSectionFilter.ALL -> null
                    VodSectionFilter.BY_ADDON -> if (addonRows.isNotEmpty()) "${addonRows.size}" else null
                    VodSectionFilter.MY_M3U -> if (seriesGroups.isNotEmpty()) "${seriesGroups.size}" else null
                    VodSectionFilter.MY_LIST -> if (watchlistItems.isNotEmpty()) "${watchlistItems.size}" else null
                }
                GlassFilterChip(
                    label = if (countBadge != null) "${filter.label} ($countBadge)" else filter.label,
                    selected = sectionFilter == filter,
                    onClick = { onSelectSectionFilter(filter) }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        when (sectionFilter) {
            VodSectionFilter.ALL -> {
                StreamingCatalogRowsView(
                    placeholder = "Buscar serie o anime o usar micrófono...",
                    searchQuery = catalogSearchQuery,
                    onSearchChange = onCatalogSearchChange,
                    onStartVoiceDictation = onStartVoiceDictation,
                    catalogAddons = catalogAddons,
                    onOpenAddonHub = onOpenAddonHub,
                    searchResults = catalogSearchResults,
                    rows = catalogRows,
                    onlyAddonsMode = false,
                    isLoading = isLoadingCatalog,
                    isTv = isTv,
                    onOpenItem = onOpenCatalogItem,
                    onGoToAddonSettings = onGoToAddonSettings
                )
            }

            VodSectionFilter.BY_ADDON -> {
                StreamingCatalogRowsView(
                    placeholder = "Buscar serie en tus add-ons...",
                    searchQuery = catalogSearchQuery,
                    onSearchChange = onCatalogSearchChange,
                    onStartVoiceDictation = onStartVoiceDictation,
                    catalogAddons = catalogAddons,
                    onOpenAddonHub = onOpenAddonHub,
                    searchResults = catalogSearchResults,
                    rows = addonRows,
                    onlyAddonsMode = true,
                    isLoading = isLoadingCatalog,
                    isTv = isTv,
                    onOpenItem = onOpenCatalogItem,
                    onGoToAddonSettings = onGoToAddonSettings
                )
            }

            VodSectionFilter.MY_M3U -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 14.dp)
                ) {
                    item {
                        GlassFilterChip(
                            label = "Todas",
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

                if (seriesGroups.isEmpty()) {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Aún no hay series cargadas en Mis M3U. Explora 'Todos' arriba o carga una lista M3U con series (S01E02, T1E2, 1x02).",
                            color = ZuekoTextSecondary,
                            modifier = Modifier.padding(22.dp)
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isTv) 164.dp else 148.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 26.dp),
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
                            modifier = Modifier.padding(22.dp)
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isTv) 164.dp else 148.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 26.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamingCatalogRowsView(
    placeholder: String,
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
    val cardWidth = if (isTv) 160.dp else 144.dp
    val posterHeight = if (isTv) 224.dp else 204.dp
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Catalog Search Bar + Mic
        item {
            GlassPanel(shape = RoundedCornerShape(16.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(placeholder, color = ZuekoTextMuted, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = dynAccent) },
                    trailingIcon = {
                        Row(
                            modifier = Modifier.padding(end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GlassIconButton(
                                icon = ZuekoIcons.Microphone,
                                contentDescription = "Dictado por voz",
                                tint = dynAccent,
                                onClick = onStartVoiceDictation
                            )
                            if (searchQuery.isNotEmpty()) {
                                GlassIconButton(
                                    icon = Icons.Default.Close,
                                    contentDescription = "Limpiar",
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

        // Quick "Mis Add-ons" Hub Tiles Row
        if (catalogAddons.isNotEmpty() && searchQuery.trim().length < 2) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(catalogAddons, key = { "vod_hub_${it.id}" }) { addon ->
                        AddonQuickHubTile(
                            addon = addon,
                            onClick = { onOpenAddonHub(addon) }
                        )
                    }
                }
            }
        }

        if (onlyAddonsMode && distinctAddonNames.size > 1 && searchQuery.trim().length < 2) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassFilterChip(
                        label = "Todos los Add-ons",
                        selected = selectedAddonFilter.isEmpty(),
                        onClick = { selectedAddonFilter = "" }
                    )
                    distinctAddonNames.forEach { name ->
                        GlassFilterChip(
                            label = name,
                            selected = selectedAddonFilter == name,
                            onClick = { selectedAddonFilter = name }
                        )
                    }
                }
            }
        }

        if (searchQuery.trim().length >= 2) {
            item {
                Text(
                    text = "Resultados sin duplicados (${searchResults.size})",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }
            if (searchResults.isEmpty()) {
                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No se encontraron títulos para \"$searchQuery\".",
                            color = ZuekoTextSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(searchResults, key = { it.primaryMetaId }) { item ->
                            CatalogRowPosterCard(
                                item = item,
                                cardWidth = cardWidth,
                                posterHeight = posterHeight,
                                onClick = { onOpenItem(item) }
                            )
                        }
                    }
                }
            }
        } else {
            if (isLoading && filteredRows.isEmpty()) {
                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(color = dynAccent, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            Text("Cargando catálogos y add-ons...", color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            } else if (filteredRows.isEmpty()) {
                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (onlyAddonsMode) {
                                    "Aún no tienes filas de catálogos de Add-ons activas aquí. Instala o configura un Add-on con recurso 'catalog' en Ajustes → Extensiones VOD."
                                } else {
                                    "No hay filas visibles actualmente (verifica tu conexión o si activaste 'Ocultar catálogo base')."
                                },
                                color = ZuekoTextSecondary,
                                fontSize = 14.sp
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
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (row.isAddonRow) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(ZuekoViolet.copy(alpha = 0.24f))
                                            .border(1.dp, ZuekoViolet.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "ADD-ON",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Text(
                                    text = row.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (isTv) 19.sp else 17.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (matchingAddon != null) {
                                GlassButton(
                                    text = "Ver todo",
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 5.dp),
                                    onClick = { onOpenAddonHub(matchingAddon) }
                                )
                            }
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                        ) {
                            items(row.items, key = { "${row.rowId}_${it.primaryMetaId}" }) { item ->
                                CatalogRowPosterCard(
                                    item = item,
                                    cardWidth = cardWidth,
                                    posterHeight = posterHeight,
                                    onClick = { onOpenItem(item) }
                                )
                            }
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
    cardWidth: androidx.compose.ui.unit.Dp,
    posterHeight: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val badge = item.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
        ?: item.year.takeIf { it.isNotBlank() }

    GlassFocusableCard(
        onClick = onClick,
        modifier = Modifier.width(cardWidth)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(posterHeight)) {
                MediaArtwork(
                    imageUrl = item.posterUrl,
                    title = item.title,
                    maxWidthPx = 300,
                    maxHeightPx = 450,
                    modifier = Modifier.fillMaxSize()
                )
                if (!badge.isNullOrBlank()) {
                    GlassPanel(
                        shape = RoundedCornerShape(8.dp),
                        extraOpacityBoost = 0.48f,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp)
                    ) {
                        Text(
                            text = badge,
                            color = ZuekoAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        item.year.takeIf { it.isNotBlank() },
                        item.genre.takeIf { it.isNotBlank() }
                    ).joinToString(" • ").ifBlank { item.mediaType.label },
                    color = ZuekoSky,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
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
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassButton(
                text = "Series",
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                onClick = onBack
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.seriesName,
                    fontSize = 22.sp,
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
                    fontSize = 12.sp
                )
            }
        }

        if (group.synopsis.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = group.synopsis,
                color = ZuekoTextSecondary,
                fontSize = 13.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(14.dp))

        if (seasons.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ZuekoCyan)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "T${ep.seasonNumber.coerceAtLeast(1)} E${ep.episodeNumber.coerceAtLeast(1)} — ${ep.title}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ep.synopsis.isNotBlank()) {
                                    Text(
                                        text = ep.synopsis,
                                        color = ZuekoTextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (frac > 0.02f && !isWatched) {
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        color = ZuekoCyan,
                                        trackColor = Color.White.copy(alpha = 0.18f),
                                        modifier = Modifier.fillMaxWidth(0.55f).height(4.dp)
                                    )
                                }
                            }
                            if (isWatched) {
                                Text(
                                    text = "✓ Visto",
                                    color = ZuekoEmerald,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                            GlassIconButton(
                                icon = Icons.Default.Check,
                                contentDescription = "Marcar visto",
                                tint = if (isWatched) ZuekoEmerald else ZuekoTextMuted,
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
                            modifier = Modifier.padding(18.dp)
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
    GlassFocusableCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(215.dp)) {
                MediaArtwork(
                    imageUrl = posterUrl,
                    title = title,
                    maxWidthPx = 300,
                    maxHeightPx = 450,
                    modifier = Modifier.fillMaxSize()
                )
                if (!badge.isNullOrBlank()) {
                    GlassPanel(
                        shape = RoundedCornerShape(8.dp),
                        extraOpacityBoost = 0.45f,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = badge,
                            color = ZuekoAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = ZuekoSky,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
