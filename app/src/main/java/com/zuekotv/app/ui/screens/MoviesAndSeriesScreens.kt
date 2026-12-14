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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.zuekotv.app.ui.components.DynamicStremioHeroBanner
import com.zuekotv.app.ui.components.FluidWaveCatalogRow
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.SaturnOrbitLoader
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
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.zuekotv.app.data.model.CineProSubTab
import com.zuekotv.app.ui.navigation.LaunchScreenFocusRestoration
import com.zuekotv.app.ui.navigation.LocalNavigationFocusMemory
import com.zuekotv.app.ui.navigation.LocalScreenFocusRegistry
import com.zuekotv.app.ui.navigation.NavigationScreenKeys
import com.zuekotv.app.ui.navigation.RegisterRowListState
import com.zuekotv.app.ui.navigation.bindFocusMemoryItem
import com.zuekotv.app.ui.navigation.rememberPersistedLazyGridState
import com.zuekotv.app.ui.navigation.rememberPersistedLazyListState
import com.zuekotv.app.ui.navigation.rememberScreenFocusRegistry
import com.zuekotv.app.ui.navigation.zuekoFocusRestorer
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
    val focusStore = LocalNavigationFocusMemory.current
    val screenKey = NavigationScreenKeys.cinePro(CineProSubTab.MOVIES_CATALOG)
    val focusRegistry = rememberScreenFocusRegistry(screenKey)
    val filterBarState = rememberPersistedLazyListState("movies_tab_h_filters", focusStore)
    val watchlistGridState = rememberPersistedLazyGridState("movies_tab_watchlist_grid", focusStore)

    val pureCatalogRows = remember(catalogRows) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioRows(catalogRows)
    }
    val pureSearchResults = remember(catalogSearchResults) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(catalogSearchResults)
    }
    val addonRows = remember(pureCatalogRows) { pureCatalogRows.filter { it.isAddonRow } }
    val effectiveSectionFilter = if (sectionFilter == VodSectionFilter.MY_M3U) VodSectionFilter.ALL else sectionFilter
    val stremioFilters = remember {
        listOf(VodSectionFilter.ALL, VodSectionFilter.BY_ADDON, VodSectionFilter.MY_LIST)
    }
    var showInlineSearch by remember {
        mutableStateOf(focusStore?.getBooleanState("movies_tab_show_search", false) ?: false)
    }
    var selectedRowIdFilter by remember {
        mutableStateOf(focusStore?.getStringState("movies_tab_selected_row", "") ?: "")
    }
    LaunchedEffect(showInlineSearch) {
        focusStore?.setBooleanState("movies_tab_show_search", showInlineSearch)
    }
    LaunchedEffect(selectedRowIdFilter) {
        focusStore?.setStringState("movies_tab_selected_row", selectedRowIdFilter)
    }

    if (effectiveSectionFilter == VodSectionFilter.MY_LIST) {
        LaunchScreenFocusRestoration(
            screenKey = screenKey,
            registry = focusRegistry,
            store = focusStore,
            verticalGridState = watchlistGridState,
            gridItemIndexResolver = { itemId, fallback ->
                val found = watchlistItems.indexOfFirst { it.imdbId == itemId }
                if (found >= 0) found else fallback
            }
        )
    }

    CompositionLocalProvider(LocalScreenFocusRegistry provides focusRegistry) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = if (isTv) 14.dp else 12.dp,
                vertical = if (isTv) 4.dp else 8.dp
            ),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
    ) {
        // Slim Single-Line Filter Bar (34.dp on TV, 100% Pure Stremio)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) TvVisualDensitySpec.TV_FILTER_BAR_HEIGHT_DP.dp else 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LazyRow(
                state = filterBarState,
                modifier = Modifier.weight(1f).zuekoFocusRestorer().focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(stremioFilters, key = { "mov_sec_${it.name}" }) { filter ->
                    val countBadge = when (filter) {
                        VodSectionFilter.ALL -> null
                        VodSectionFilter.BY_ADDON -> if (addonRows.isNotEmpty()) "${addonRows.size}" else null
                        VodSectionFilter.MY_M3U -> null
                        VodSectionFilter.MY_LIST -> if (watchlistItems.isNotEmpty()) "${watchlistItems.size}" else null
                    }
                    GlassFilterChip(
                        label = if (countBadge != null) "${filter.label} ($countBadge)" else filter.label,
                        selected = effectiveSectionFilter == filter && (filter != VodSectionFilter.ALL || selectedRowIdFilter.isEmpty()),
                        onClick = {
                            onSelectSectionFilter(filter)
                            if (filter == VodSectionFilter.ALL) selectedRowIdFilter = ""
                        }
                    )
                }

                if (effectiveSectionFilter == VodSectionFilter.ALL && pureCatalogRows.size > 1) {
                    items(pureCatalogRows, key = { "mov_row_chip_${it.rowId}" }) { row ->
                        GlassFilterChip(
                            label = row.title,
                            selected = selectedRowIdFilter == row.rowId,
                            onClick = {
                                selectedRowIdFilter = if (selectedRowIdFilter == row.rowId) "" else row.rowId
                            }
                        )
                    }
                }

                if (catalogAddons.isNotEmpty() && (effectiveSectionFilter == VodSectionFilter.ALL || effectiveSectionFilter == VodSectionFilter.BY_ADDON)) {
                    itemsIndexed(catalogAddons, key = { _, it -> "mov_addon_chip_${it.id}" }) { idx, addon ->
                        val chipId = "mov_addon_chip_${addon.id}"
                        GlassFilterChip(
                            label = "🧩 ${addon.name}",
                            selected = false,
                            modifier = Modifier.bindFocusMemoryItem(
                                registry = focusRegistry,
                                store = focusStore,
                                screenKey = screenKey,
                                rowKey = "mov_top_filter_bar",
                                itemId = chipId,
                                itemIndex = idx
                            ),
                            onClick = {
                                focusStore?.recordFocusedItem(screenKey, "mov_top_filter_bar", chipId, idx)
                                onOpenAddonHub(addon)
                            }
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

        when (effectiveSectionFilter) {
            VodSectionFilter.ALL, VodSectionFilter.MY_M3U -> {
                ContinuousMultiRowCatalogGrid(
                    screenKey = screenKey,
                    focusRegistry = focusRegistry,
                    placeholder = "Buscar película o usar micrófono...",
                    showSearchField = showInlineSearch || catalogSearchQuery.isNotBlank(),
                    searchQuery = catalogSearchQuery,
                    onSearchChange = onCatalogSearchChange,
                    onStartVoiceDictation = onStartVoiceDictation,
                    searchResults = pureSearchResults,
                    rows = pureCatalogRows,
                    selectedRowIdFilter = selectedRowIdFilter,
                    isLoading = isLoadingCatalog,
                    isTv = isTv,
                    onOpenItem = onOpenCatalogItem,
                    onGoToAddonSettings = onGoToAddonSettings
                )
            }

            VodSectionFilter.BY_ADDON -> {
                StreamingCatalogRowsView(
                    screenKey = screenKey,
                    focusRegistry = focusRegistry,
                    placeholder = "Buscar película en tus add-ons...",
                    showSearchField = showInlineSearch || catalogSearchQuery.isNotBlank(),
                    searchQuery = catalogSearchQuery,
                    onSearchChange = onCatalogSearchChange,
                    onStartVoiceDictation = onStartVoiceDictation,
                    catalogAddons = catalogAddons,
                    onOpenAddonHub = onOpenAddonHub,
                    searchResults = pureSearchResults,
                    rows = addonRows.ifEmpty { pureCatalogRows },
                    onlyAddonsMode = addonRows.isNotEmpty(),
                    isLoading = isLoadingCatalog,
                    isTv = isTv,
                    onOpenItem = onOpenCatalogItem,
                    onGoToAddonSettings = onGoToAddonSettings
                )
            }

            VodSectionFilter.MY_LIST -> {
                if (watchlistItems.isEmpty()) {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Tu lista de películas de Stremio está vacía. Abre cualquier película del Catálogo y pulsa '+ Mi Lista' para guardarla aquí.",
                            color = ZuekoTextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        state = watchlistGridState,
                        columns = GridCells.Fixed(
                            if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 88.dp),
                        modifier = Modifier.fillMaxSize().zuekoFocusRestorer().focusGroup()
                    ) {
                        gridItemsIndexed(watchlistItems, key = { _, it -> "wl_${it.imdbId}" }) { idx, wl ->
                            PosterGridCard(
                                title = wl.title,
                                posterUrl = wl.posterUrl,
                                badge = wl.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                                    ?: wl.year.takeIf { it.isNotBlank() },
                                subtitle = wl.genre.ifBlank { "Catálogo Stremio" },
                                modifier = Modifier.bindFocusMemoryItem(
                                    registry = focusRegistry,
                                    store = focusStore,
                                    screenKey = screenKey,
                                    rowKey = "movies_watchlist_grid",
                                    itemId = wl.imdbId,
                                    itemIndex = idx
                                ),
                                onClick = {
                                    focusStore?.recordFocusedItem(screenKey, "movies_watchlist_grid", wl.imdbId, idx)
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
    } // CompositionLocalProvider(LocalScreenFocusRegistry)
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
    isCategoryLocked: (String) -> Boolean,
    onPlayBestUrlAi: (VodCatalogCardItem) -> Unit = onOpenCatalogItem,
    onToggleMyList: (VodCatalogCardItem) -> Unit = {}
) {
    val isTv = LocalIsTvDevice.current
    val focusStore = LocalNavigationFocusMemory.current
    val screenKey = NavigationScreenKeys.cinePro(CineProSubTab.SERIES_CATALOG)
    val focusRegistry = rememberScreenFocusRegistry(screenKey)
    val filterBarState = rememberPersistedLazyListState("series_tab_h_filters", focusStore)
    val watchlistGridState = rememberPersistedLazyGridState("series_tab_watchlist_grid", focusStore)

    val pureCatalogRows = remember(catalogRows) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioRows(catalogRows)
    }
    val pureSearchResults = remember(catalogSearchResults) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(catalogSearchResults)
    }
    val addonRows = remember(pureCatalogRows) { pureCatalogRows.filter { it.isAddonRow } }
    val effectiveSectionFilter = if (sectionFilter == VodSectionFilter.MY_M3U) VodSectionFilter.ALL else sectionFilter
    val stremioFilters = remember {
        listOf(VodSectionFilter.ALL, VodSectionFilter.BY_ADDON, VodSectionFilter.MY_LIST)
    }
    var showInlineSearch by remember {
        mutableStateOf(focusStore?.getBooleanState("series_tab_show_search", false) ?: false)
    }
    var selectedRowIdFilter by remember {
        mutableStateOf(focusStore?.getStringState("series_tab_selected_row", "") ?: "")
    }
    var useFluidWavesMode by remember {
        mutableStateOf(focusStore?.getBooleanState("series_tab_fluid_waves", true) ?: true)
    }
    LaunchedEffect(showInlineSearch) {
        focusStore?.setBooleanState("series_tab_show_search", showInlineSearch)
    }
    LaunchedEffect(selectedRowIdFilter) {
        focusStore?.setStringState("series_tab_selected_row", selectedRowIdFilter)
    }
    LaunchedEffect(useFluidWavesMode) {
        focusStore?.setBooleanState("series_tab_fluid_waves", useFluidWavesMode)
    }

    if (effectiveSectionFilter == VodSectionFilter.MY_LIST) {
        LaunchScreenFocusRestoration(
            screenKey = screenKey,
            registry = focusRegistry,
            store = focusStore,
            verticalGridState = watchlistGridState,
            gridItemIndexResolver = { itemId, fallback ->
                val found = watchlistItems.indexOfFirst { it.imdbId == itemId }
                if (found >= 0) found else fallback
            }
        )
    }

    CompositionLocalProvider(LocalScreenFocusRegistry provides focusRegistry) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = if (isTv) 14.dp else 12.dp,
                vertical = if (isTv) 4.dp else 8.dp
            ),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
    ) {
        // Slim Single-Line Filter Bar (34.dp on TV, 100% Pure Stremio + Image 2 Fluid Waves Toggle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) TvVisualDensitySpec.TV_FILTER_BAR_HEIGHT_DP.dp else 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LazyRow(
                state = filterBarState,
                modifier = Modifier.weight(1f).zuekoFocusRestorer().focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(stremioFilters, key = { "ser_sec_${it.name}" }) { filter ->
                    val countBadge = when (filter) {
                        VodSectionFilter.ALL -> null
                        VodSectionFilter.BY_ADDON -> if (addonRows.isNotEmpty()) "${addonRows.size}" else null
                        VodSectionFilter.MY_M3U -> null
                        VodSectionFilter.MY_LIST -> if (watchlistItems.isNotEmpty()) "${watchlistItems.size}" else null
                    }
                    GlassFilterChip(
                        label = if (countBadge != null) "${filter.label} ($countBadge)" else filter.label,
                        selected = effectiveSectionFilter == filter && (filter != VodSectionFilter.ALL || selectedRowIdFilter.isEmpty()),
                        onClick = {
                            onSelectSectionFilter(filter)
                            if (filter == VodSectionFilter.ALL) selectedRowIdFilter = ""
                        }
                    )
                }

                if (effectiveSectionFilter == VodSectionFilter.ALL && pureCatalogRows.size > 1) {
                    items(pureCatalogRows, key = { "ser_row_chip_${it.rowId}" }) { row ->
                        GlassFilterChip(
                            label = row.title,
                            selected = selectedRowIdFilter == row.rowId,
                            onClick = {
                                selectedRowIdFilter = if (selectedRowIdFilter == row.rowId) "" else row.rowId
                            }
                        )
                    }
                }

                if (catalogAddons.isNotEmpty() && (effectiveSectionFilter == VodSectionFilter.ALL || effectiveSectionFilter == VodSectionFilter.BY_ADDON)) {
                    itemsIndexed(catalogAddons, key = { _, it -> "ser_addon_chip_${it.id}" }) { idx, addon ->
                        val chipId = "ser_addon_chip_${addon.id}"
                        GlassFilterChip(
                            label = "🧩 ${addon.name}",
                            selected = false,
                            modifier = Modifier.bindFocusMemoryItem(
                                registry = focusRegistry,
                                store = focusStore,
                                screenKey = screenKey,
                                rowKey = "ser_top_filter_bar",
                                itemId = chipId,
                                itemIndex = idx
                            ),
                            onClick = {
                                focusStore?.recordFocusedItem(screenKey, "ser_top_filter_bar", chipId, idx)
                                onOpenAddonHub(addon)
                            }
                        )
                    }
                }
            }

            if (effectiveSectionFilter != VodSectionFilter.MY_LIST) {
                GlassFilterChip(
                    label = if (useFluidWavesMode) "🌊 Ondas 3 Filas" else "▦ Cuadrícula",
                    selected = useFluidWavesMode,
                    onClick = { useFluidWavesMode = !useFluidWavesMode }
                )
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

        when (effectiveSectionFilter) {
            VodSectionFilter.ALL, VodSectionFilter.MY_M3U -> {
                ContinuousMultiRowCatalogGrid(
                    screenKey = screenKey,
                    focusRegistry = focusRegistry,
                    placeholder = "Buscar serie o anime o usar micrófono...",
                    showSearchField = showInlineSearch || catalogSearchQuery.isNotBlank(),
                    searchQuery = catalogSearchQuery,
                    onSearchChange = onCatalogSearchChange,
                    onStartVoiceDictation = onStartVoiceDictation,
                    searchResults = pureSearchResults,
                    rows = pureCatalogRows,
                    selectedRowIdFilter = selectedRowIdFilter,
                    isLoading = isLoadingCatalog,
                    isTv = isTv,
                    onOpenItem = onOpenCatalogItem,
                    onGoToAddonSettings = onGoToAddonSettings,
                    useFluidWavesMode = useFluidWavesMode,
                    watchlistItems = watchlistItems,
                    onPlayBestUrlAi = onPlayBestUrlAi,
                    onToggleMyList = onToggleMyList
                )
            }

            VodSectionFilter.BY_ADDON -> {
                StreamingCatalogRowsView(
                    screenKey = screenKey,
                    focusRegistry = focusRegistry,
                    placeholder = "Buscar serie en tus add-ons...",
                    showSearchField = showInlineSearch || catalogSearchQuery.isNotBlank(),
                    searchQuery = catalogSearchQuery,
                    onSearchChange = onCatalogSearchChange,
                    onStartVoiceDictation = onStartVoiceDictation,
                    catalogAddons = catalogAddons,
                    onOpenAddonHub = onOpenAddonHub,
                    searchResults = pureSearchResults,
                    rows = addonRows.ifEmpty { pureCatalogRows },
                    onlyAddonsMode = addonRows.isNotEmpty(),
                    isLoading = isLoadingCatalog,
                    isTv = isTv,
                    onOpenItem = onOpenCatalogItem,
                    onGoToAddonSettings = onGoToAddonSettings
                )
            }

            VodSectionFilter.MY_LIST -> {
                if (watchlistItems.isEmpty()) {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Tu lista de series de Stremio está vacía. Abre cualquier serie del Catálogo y pulsa '+ Mi Lista' para guardarla aquí.",
                            color = ZuekoTextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        state = watchlistGridState,
                        columns = GridCells.Fixed(
                            if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 88.dp),
                        modifier = Modifier.fillMaxSize().zuekoFocusRestorer().focusGroup()
                    ) {
                        gridItemsIndexed(watchlistItems, key = { _, it -> "wl_${it.imdbId}" }) { idx, wl ->
                            PosterGridCard(
                                title = wl.title,
                                posterUrl = wl.posterUrl,
                                badge = wl.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                                    ?: wl.year.takeIf { it.isNotBlank() },
                                subtitle = wl.genre.ifBlank { "Catálogo Stremio" },
                                modifier = Modifier.bindFocusMemoryItem(
                                    registry = focusRegistry,
                                    store = focusStore,
                                    screenKey = screenKey,
                                    rowKey = "series_watchlist_grid",
                                    itemId = wl.imdbId,
                                    itemIndex = idx
                                ),
                                onClick = {
                                    focusStore?.recordFocusedItem(screenKey, "series_watchlist_grid", wl.imdbId, idx)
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
    } // CompositionLocalProvider(LocalScreenFocusRegistry)
}

/**
 * v1.4.0 PRO Multi-Row Catalog View for Películas PRO and Series:
 * - `useFluidWavesMode = true` (Image 2 Default): Dynamic Hero Banner updating on D-Pad focus + 3+ Fluid Wave rows.
 * - `useFluidWavesMode = false`: 7-column poster grid on Android TV / 3-column on Mobile.
 */
@Composable
private fun ContinuousMultiRowCatalogGrid(
    screenKey: String,
    focusRegistry: com.zuekotv.app.ui.navigation.ScreenFocusRegistry,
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
    onGoToAddonSettings: () -> Unit,
    useFluidWavesMode: Boolean = true,
    watchlistItems: List<VodWatchlistEntity> = emptyList(),
    onPlayBestUrlAi: (VodCatalogCardItem) -> Unit = onOpenItem,
    onToggleMyList: (VodCatalogCardItem) -> Unit = {}
) {
    val dynAccent = LocalDynamicAccentColor.current
    val focusStore = LocalNavigationFocusMemory.current
    val sourceRows = remember(rows, selectedRowIdFilter) {
        if (selectedRowIdFilter.isNotBlank()) {
            rows.filter { it.rowId == selectedRowIdFilter }
        } else {
            rows
        }
    }
    val gridItems = remember(sourceRows, searchQuery, searchResults) {
        if (searchQuery.trim().length >= 2) {
            searchResults
        } else {
            val dedup = LinkedHashMap<String, VodCatalogCardItem>()
            for (r in sourceRows) {
                for (item in r.items) {
                    dedup.putIfAbsent(item.effectiveId, item)
                }
            }
            dedup.values.toList()
        }
    }

    var focusedCard by remember(screenKey, selectedRowIdFilter, gridItems.firstOrNull()?.effectiveId) {
        val lastId = focusStore?.getLastFocus(screenKey)?.itemId.orEmpty()
        val matched = if (lastId.isNotBlank()) gridItems.firstOrNull { it.effectiveId == lastId } else null
        mutableStateOf(matched ?: gridItems.firstOrNull())
    }

    val waveRows = remember(sourceRows, gridItems, searchQuery) {
        if (searchQuery.trim().length < 2 && sourceRows.count { it.items.isNotEmpty() } >= 3) {
            sourceRows.filter { it.items.isNotEmpty() }
        } else if (gridItems.isEmpty()) {
            emptyList()
        } else {
            val chunkSize = ((gridItems.size + 2) / 3).coerceAtLeast(6)
            gridItems.chunked(chunkSize).mapIndexed { idx, slice ->
                val title = when (idx) {
                    0 -> if (searchQuery.trim().length >= 2) "Resultados Destacados" else "Tendencias & Destacados Stremio"
                    1 -> "Selección en Onda Neón"
                    else -> "Más Catálogos Recomendados"
                }
                VodCatalogRow(
                    rowId = "wave_cont_$idx",
                    title = title,
                    items = slice,
                    addonName = "STREMIO"
                )
            }
        }
    }

    val wavesListState = rememberPersistedLazyListState(
        "cont_waves_v_${screenKey}_$selectedRowIdFilter",
        focusStore
    )
    val contGridState = rememberPersistedLazyGridState(
        "cont_grid_${screenKey}_$selectedRowIdFilter",
        focusStore
    )
    val heroTarget = focusedCard ?: gridItems.firstOrNull()

    LaunchScreenFocusRestoration(
        screenKey = screenKey,
        registry = focusRegistry,
        store = focusStore,
        verticalListState = if (useFluidWavesMode) wavesListState else null,
        verticalRowIndexResolver = if (useFluidWavesMode) {
            { rKey ->
                val idx = waveRows.indexOfFirst { "ser_fluid_wave_${it.rowId}" == rKey }
                if (idx < 0) -1 else idx + (if (heroTarget != null) 1 else 0)
            }
        } else null,
        verticalGridState = if (!useFluidWavesMode) contGridState else null,
        gridItemIndexResolver = if (!useFluidWavesMode) {
            { itemId, fallback ->
                val found = gridItems.indexOfFirst { it.effectiveId == itemId }
                if (found >= 0) found else fallback
            }
        } else null
    )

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
                        SaturnOrbitLoader(size = 28.dp)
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

            useFluidWavesMode -> {
                val heroInWatchlist = remember(heroTarget?.effectiveId, watchlistItems) {
                    val id = heroTarget?.imdbId?.ifBlank { heroTarget.effectiveId }.orEmpty()
                    id.isNotBlank() && watchlistItems.any { it.imdbId == id }
                }
                LazyColumn(
                    state = wavesListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .zuekoFocusRestorer()
                        .focusGroup(),
                    contentPadding = PaddingValues(
                        start = 4.dp,
                        end = 4.dp,
                        top = 2.dp,
                        bottom = if (isTv) 22.dp else 90.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 14.dp)
                ) {
                    if (heroTarget != null) {
                        item(key = "series_dynamic_hero") {
                            DynamicStremioHeroBanner(
                                focusedCard = heroTarget,
                                isInWatchlist = heroInWatchlist,
                                onPlayNow = onOpenItem,
                                onPlayBestUrlAi = onPlayBestUrlAi,
                                onToggleMyList = onToggleMyList
                            )
                        }
                    }
                    itemsIndexed(
                        items = waveRows,
                        key = { _, row -> "ser_fluid_wave_${row.rowId}" }
                    ) { rowIdx, row ->
                        FluidWaveCatalogRow(
                            title = row.title,
                            badge = row.addonName.ifBlank { "SERIES STREMIO" },
                            items = row.items,
                            rowIndex = rowIdx,
                            isTv = isTv,
                            rowKey = "ser_fluid_wave_${row.rowId}",
                            onFocusedCard = { focusedCard = it },
                            onOpenCard = onOpenItem
                        )
                    }
                }
            }

            else -> {
                val contGridRowKey = "cont_grid_$selectedRowIdFilter"
                LazyVerticalGrid(
                    state = contGridState,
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
                    modifier = Modifier
                        .fillMaxSize()
                        .zuekoFocusRestorer()
                        .focusGroup()
                ) {
                    gridItemsIndexed(gridItems, key = { _, it -> "cont_grid_${it.rawCatalogType}_${it.effectiveId}" }) { idx, item ->
                        val badge = item.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                            ?: item.year.takeIf { it.isNotBlank() }
                        TvAdaptiveCatalogPosterCard(
                            title = item.title,
                            previewItem = item,
                            posterUrl = item.posterUrl.ifBlank { item.backdropUrl },
                            badgeText = badge,
                            topStartBadgeText = item.year.takeIf { it.isNotBlank() && item.rating.isNotBlank() }?.take(4),
                            mobileSubtitle = listOfNotNull(
                                item.year.takeIf { it.isNotBlank() },
                                item.genre.takeIf { it.isNotBlank() }
                            ).joinToString(" • ").ifBlank { item.mediaType.label },
                            modifier = Modifier.bindFocusMemoryItem(
                                registry = focusRegistry,
                                store = focusStore,
                                screenKey = screenKey,
                                rowKey = contGridRowKey,
                                itemId = item.effectiveId,
                                itemIndex = idx
                            ),
                            onClick = {
                                focusStore?.recordFocusedItem(screenKey, contGridRowKey, item.effectiveId, idx)
                                onOpenItem(item)
                            }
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
    screenKey: String,
    focusRegistry: com.zuekotv.app.ui.navigation.ScreenFocusRegistry,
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
    val focusStore = LocalNavigationFocusMemory.current

    val distinctAddonNames = remember(rows) {
        rows.filter { it.isAddonRow && it.addonName.isNotBlank() }
            .map { it.addonName }
            .distinct()
    }
    var selectedAddonFilter by remember(screenKey) {
        mutableStateOf(focusStore?.getStringState("addon_rows_filter_$screenKey", "") ?: "")
    }
    LaunchedEffect(selectedAddonFilter) {
        focusStore?.setStringState("addon_rows_filter_$screenKey", selectedAddonFilter)
    }

    val filteredRows = remember(rows, onlyAddonsMode, selectedAddonFilter) {
        if (onlyAddonsMode && selectedAddonFilter.isNotBlank()) {
            rows.filter { it.addonName == selectedAddonFilter }
        } else {
            rows
        }
    }

    val searchGridState = rememberPersistedLazyGridState("stream_rows_search_grid_$screenKey", focusStore)
    val rowsVerticalState = rememberPersistedLazyListState(
        "stream_rows_v_${screenKey}_$selectedAddonFilter",
        focusStore
    )

    val inSearchMode = searchQuery.trim().length >= 2
    LaunchScreenFocusRestoration(
        screenKey = screenKey,
        registry = focusRegistry,
        store = focusStore,
        verticalListState = if (!inSearchMode) rowsVerticalState else null,
        verticalRowIndexResolver = if (!inSearchMode) {
            { rKey ->
                val baseIdx = filteredRows.indexOfFirst { it.rowId == rKey }
                if (baseIdx < 0) -1
                else baseIdx +
                    (if (showSearchField) 1 else 0) +
                    (if (onlyAddonsMode && distinctAddonNames.size > 1) 1 else 0)
            }
        } else null,
        verticalGridState = if (inSearchMode) searchGridState else null,
        gridItemIndexResolver = if (inSearchMode) {
            { itemId, fallback ->
                val found = searchResults.indexOfFirst { it.effectiveId == itemId }
                if (found >= 0) found else fallback
            }
        } else null
    )

    if (inSearchMode) {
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
                    state = searchGridState,
                    columns = GridCells.Fixed(
                        if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                    contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 88.dp),
                    modifier = Modifier.fillMaxSize().zuekoFocusRestorer().focusGroup()
                ) {
                    gridItemsIndexed(searchResults, key = { _, it -> it.primaryMetaId }) { idx, item ->
                        CatalogRowPosterCard(
                            item = item,
                            modifier = Modifier.bindFocusMemoryItem(
                                registry = focusRegistry,
                                store = focusStore,
                                screenKey = screenKey,
                                rowKey = "addon_search_grid",
                                itemId = item.effectiveId,
                                itemIndex = idx
                            ),
                            onClick = {
                                focusStore?.recordFocusedItem(screenKey, "addon_search_grid", item.effectiveId, idx)
                                onOpenItem(item)
                            }
                        )
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        state = rowsVerticalState,
        modifier = Modifier
            .fillMaxSize()
            .zuekoFocusRestorer()
            .focusGroup(),
        verticalArrangement = Arrangement.spacedBy(
            if (isTv) TvVisualDensitySpec.TV_CATEGORY_ROW_SPACING_DP.dp else 14.dp
        ),
        contentPadding = PaddingValues(bottom = if (isTv) 20.dp else 88.dp)
    ) {
        if (showSearchField) {
            item(key = "cat_rows_search") {
                CompactCatalogSearchBar(placeholder, searchQuery, onSearchChange, onStartVoiceDictation, dynAccent)
            }
        }

        if (onlyAddonsMode && distinctAddonNames.size > 1) {
            item(key = "addon_name_filter_strip") {
                val filterStripState = rememberPersistedLazyListState("addon_filter_strip_$screenKey", focusStore)
                LazyRow(
                    state = filterStripState,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.zuekoFocusRestorer().focusGroup()
                ) {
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
                        SaturnOrbitLoader(size = 24.dp)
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
                val rowListState = rememberPersistedLazyListState("addon_row_h_${screenKey}_${row.rowId}", focusStore)
                RegisterRowListState(focusRegistry, row.rowId, rowListState)
                val matchingAddon = remember(row.addonId, catalogAddons) {
                    catalogAddons.firstOrNull { it.id == row.addonId }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(
                        if (isTv) TvVisualDensitySpec.TV_CATEGORY_HEADER_GAP_DP.dp else 8.dp
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isTv) Modifier.height(TvVisualDensitySpec.TV_CATEGORY_HEADER_HEIGHT_DP.dp)
                                else Modifier.padding(vertical = 2.dp)
                            ),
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
                                        .border(1.dp, ZuekoViolet.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "ADD-ON",
                                        color = Color.White,
                                        fontSize = 8.5.sp,
                                        lineHeight = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Text(
                                text = row.title,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isTv) TvVisualDensitySpec.TV_CATEGORY_TITLE_SP.sp else 15.sp,
                                lineHeight = if (isTv) 14.sp else 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (matchingAddon != null) {
                            val seeAllId = "see_all_${row.rowId}"
                            if (isTv) {
                                TvSlimInlineHeaderPill(
                                    label = "Ver todo",
                                    modifier = Modifier.bindFocusMemoryItem(
                                        registry = focusRegistry,
                                        store = focusStore,
                                        screenKey = screenKey,
                                        rowKey = row.rowId,
                                        itemId = seeAllId,
                                        itemIndex = -1
                                    ),
                                    onClick = {
                                        focusStore?.recordFocusedItem(screenKey, row.rowId, seeAllId, -1)
                                        onOpenAddonHub(matchingAddon)
                                    }
                                )
                            } else {
                                GlassFilterChip(
                                    label = "Ver todo",
                                    selected = false,
                                    modifier = Modifier.bindFocusMemoryItem(
                                        registry = focusRegistry,
                                        store = focusStore,
                                        screenKey = screenKey,
                                        rowKey = row.rowId,
                                        itemId = seeAllId,
                                        itemIndex = -1
                                    ),
                                    onClick = {
                                        focusStore?.recordFocusedItem(screenKey, row.rowId, seeAllId, -1)
                                        onOpenAddonHub(matchingAddon)
                                    }
                                )
                            }
                        }
                    }
                    LazyRow(
                        state = rowListState,
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = if (isTv) 0.dp else 3.dp),
                        modifier = Modifier.zuekoFocusRestorer().focusGroup()
                    ) {
                        itemsIndexed(row.items, key = { _, it -> "${row.rowId}_${it.primaryMetaId}" }) { idx, item ->
                            CatalogRowPosterCard(
                                item = item,
                                isCarouselItem = true,
                                modifier = Modifier.bindFocusMemoryItem(
                                    registry = focusRegistry,
                                    store = focusStore,
                                    screenKey = screenKey,
                                    rowKey = row.rowId,
                                    itemId = item.effectiveId,
                                    itemIndex = idx
                                ),
                                onClick = {
                                    focusStore?.recordFocusedItem(screenKey, row.rowId, item.effectiveId, idx)
                                    onOpenItem(item)
                                }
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badge = item.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
        ?: item.year.takeIf { it.isNotBlank() }

    TvAdaptiveCatalogPosterCard(
        title = item.title,
        previewItem = item,
        posterUrl = item.posterUrl.ifBlank { item.backdropUrl },
        badgeText = badge,
        topStartBadgeText = item.year.takeIf { it.isNotBlank() && item.rating.isNotBlank() }?.take(4),
        mobileSubtitle = listOfNotNull(
            item.year.takeIf { it.isNotBlank() },
            item.genre.takeIf { it.isNotBlank() }
        ).joinToString(" • ").ifBlank { item.mediaType.label },
        tvFixedWidth = if (isCarouselItem) TvVisualDensitySpec.TV_CAROUSEL_CARD_WIDTH_DP.dp else null,
        mobileFixedWidth = if (isCarouselItem) 132.dp else null,
        modifier = modifier,
        onClick = onClick
    )
}

@Composable
internal fun SeriesDetailView(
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
internal fun PosterGridCard(
    title: String,
    posterUrl: String,
    badge: String?,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TvAdaptiveCatalogPosterCard(
        title = title,
        posterUrl = posterUrl,
        badgeText = badge,
        mobileSubtitle = subtitle,
        modifier = modifier,
        onClick = onClick
    )
}

