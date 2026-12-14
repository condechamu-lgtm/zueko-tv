package com.zuekotv.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.itemsIndexed as lazyListItemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.VodWatchlistEntity
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.MoviesGridFilterChip
import com.zuekotv.app.data.model.RemakeSpotlightItem
import com.zuekotv.app.data.model.UpcomingReleaseItem
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow
import com.zuekotv.app.ui.components.DynamicStremioHeroBanner
import com.zuekotv.app.ui.components.FluidWaveCatalogRow
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.SaturnOrbitLoader
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import androidx.compose.runtime.CompositionLocalProvider
import com.zuekotv.app.ui.navigation.LaunchScreenFocusRestoration
import com.zuekotv.app.ui.navigation.LocalNavigationFocusMemory
import com.zuekotv.app.ui.navigation.LocalScreenFocusRegistry
import com.zuekotv.app.ui.navigation.NavigationScreenKeys
import com.zuekotv.app.ui.navigation.bindFocusMemoryItem
import com.zuekotv.app.ui.navigation.rememberPersistedLazyGridState
import com.zuekotv.app.ui.navigation.rememberPersistedLazyListState
import com.zuekotv.app.ui.navigation.rememberScreenFocusRegistry
import com.zuekotv.app.ui.navigation.zuekoFocusRestorer
import com.zuekotv.app.util.ZuekoTasteEngine
import kotlinx.coroutines.delay

/**
 * v1.4.0 PRO "Películas" Screen:
 * - Default mode (`🌊 Ondas 3 Filas`, Image 2): Dynamic Stremio Hero Banner updating on D-Pad focus
 *   (▶ Reproducir | ⚡ Mejor URL IA | + Mi Lista) + 3+ Fluid Wave Stremio catalog rows with neon borders.
 * - Optional mode (`▦ Cuadrícula`): 7-column clean poster grid on Android TV / 3-column on Mobile.
 */
@Composable
fun MoviesCleanGridScreen(
    movieCatalogRows: List<VodCatalogRow>,
    topYearMovies: List<VodCatalogCardItem>,
    topMonthMovies: List<VodCatalogCardItem>,
    bestRemakes: List<RemakeSpotlightItem>,
    upcomingReleases: List<UpcomingReleaseItem>,
    m3uMovies: List<MediaItemEntity>,
    isLoadingCatalog: Boolean,
    onRefreshCatalog: () -> Unit,
    onOpenVodCard: (VodCatalogCardItem) -> Unit,
    onOpenUpcomingTrailerOrSheet: (UpcomingReleaseItem) -> Unit,
    onFilterSelected: (MoviesGridFilterChip) -> Unit = {},
    vodWatchlist: List<VodWatchlistEntity> = emptyList(),
    onPlayVodBestUrlAi: (VodCatalogCardItem) -> Unit = onOpenVodCard,
    onToggleVodMyList: (VodCatalogCardItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    val focusStore = LocalNavigationFocusMemory.current
    val screenKey = NavigationScreenKeys.MOVIES_CLEAN
    val focusRegistry = rememberScreenFocusRegistry(screenKey)

    var activeFilter by remember {
        val savedName = focusStore?.getStringState(
            "movies_clean_active_filter",
            MoviesGridFilterChip.RECENT_RELEASES.name
        ).orEmpty()
        val resolved = MoviesGridFilterChip.entries.firstOrNull { it.name == savedName }
            ?: MoviesGridFilterChip.RECENT_RELEASES
        mutableStateOf(resolved)
    }
    var useFluidWavesMode by remember {
        mutableStateOf(focusStore?.getBooleanState("movies_clean_fluid_waves", true) ?: true)
    }
    LaunchedEffect(activeFilter) {
        focusStore?.setStringState("movies_clean_active_filter", activeFilter.name)
        onFilterSelected(activeFilter)
    }
    LaunchedEffect(useFluidWavesMode) {
        focusStore?.setBooleanState("movies_clean_fluid_waves", useFluidWavesMode)
    }

    val firstCardFocus = remember { FocusRequester() }

    val pureRows = remember(movieCatalogRows) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioRows(movieCatalogRows)
    }

    val allCatalogCards = remember(pureRows) {
        val out = LinkedHashMap<String, VodCatalogCardItem>()
        for (row in pureRows) {
            for (card in row.items) {
                if (card.mediaType == MediaType.MOVIE || card.rawCatalogType != "series") {
                    out.putIfAbsent(card.effectiveId, card)
                }
            }
        }
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(out.values.toList())
    }

    val filteredItems = remember(
        activeFilter,
        allCatalogCards,
        topYearMovies,
        topMonthMovies,
        bestRemakes,
        upcomingReleases
    ) {
        val rawList = when (activeFilter) {
            MoviesGridFilterChip.RECENT_RELEASES -> allCatalogCards
            MoviesGridFilterChip.TOP_YEAR -> com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(topYearMovies).ifEmpty { allCatalogCards }
            MoviesGridFilterChip.TOP_MONTH -> com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(topMonthMovies).ifEmpty { allCatalogCards }
            MoviesGridFilterChip.REMAKES -> bestRemakes.map {
                it.vodCard.copy(
                    year = "${it.originalYear} → ${it.remakeYear}",
                    rating = it.rating
                )
            }
            MoviesGridFilterChip.UPCOMING -> upcomingReleases.map { up ->
                up.vodCard ?: VodCatalogCardItem(
                    id = up.id,
                    imdbId = up.id.takeIf { it.startsWith("tt") }.orEmpty(),
                    rawCatalogType = "upcoming",
                    mediaType = MediaType.MOVIE,
                    title = up.title,
                    posterUrl = up.posterUrl,
                    backdropUrl = up.backdropUrl,
                    year = up.releaseDateDisplay,
                    rating = "Faltan ${up.daysRemaining}d",
                    genre = up.genre,
                    synopsis = up.synopsisEs
                )
            }
            else -> {
                val targetCanonical = ZuekoTasteEngine.normalizeGenre(activeFilter.genreToken)
                allCatalogCards.filter { card ->
                    val cardGenres = ZuekoTasteEngine.splitNormalizedGenres(card.genre)
                    cardGenres.any { it.equals(targetCanonical, ignoreCase = true) } ||
                        card.genre.contains(activeFilter.genreToken, ignoreCase = true) ||
                        card.genre.contains(activeFilter.label, ignoreCase = true)
                }.ifEmpty { allCatalogCards }
            }
        }
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(rawList)
    }

    val upcomingById = remember(upcomingReleases) {
        upcomingReleases.associateBy { it.id }
    }

    var focusedMovieCard by remember(activeFilter, filteredItems.firstOrNull()?.effectiveId) {
        val lastId = focusStore?.getLastFocus(screenKey)?.itemId.orEmpty()
        val matched = if (lastId.isNotBlank()) filteredItems.firstOrNull { it.effectiveId == lastId } else null
        mutableStateOf(matched ?: filteredItems.firstOrNull())
    }

    val waveRows = remember(activeFilter, pureRows, filteredItems) {
        val baseRows = if (activeFilter == MoviesGridFilterChip.RECENT_RELEASES && pureRows.isNotEmpty()) {
            pureRows.filter { it.items.isNotEmpty() }
        } else {
            emptyList()
        }
        if (baseRows.size >= 3) {
            baseRows
        } else if (filteredItems.isEmpty()) {
            emptyList()
        } else {
            val chunkSize = ((filteredItems.size + 2) / 3).coerceAtLeast(6)
            val chunks = filteredItems.chunked(chunkSize)
            val rowLabels = listOf(
                "${activeFilter.label} • Destacados en Onda",
                "${activeFilter.label} • Selección Cine PRO",
                "${activeFilter.label} • Más Recomendados"
            )
            chunks.mapIndexed { idx, slice ->
                VodCatalogRow(
                    rowId = "mov_wave_${activeFilter.name}_$idx",
                    title = rowLabels.getOrElse(idx) { "${activeFilter.label} • Fila ${idx + 1}" },
                    items = slice,
                    addonName = "STREMIO CINE"
                )
            }
        }
    }

    val filterChipsListState = rememberPersistedLazyListState("movies_clean_h_chips", focusStore)
    val wavesVerticalListState = rememberPersistedLazyListState(
        "movies_clean_v_waves_${activeFilter.name}",
        focusStore
    )
    val cleanGridState = rememberPersistedLazyGridState(
        "movies_clean_grid_${activeFilter.name}",
        focusStore
    )

    LaunchedEffect(activeFilter, filteredItems.isNotEmpty(), useFluidWavesMode) {
        if (isTv && !useFluidWavesMode && filteredItems.isNotEmpty() &&
            focusStore?.getLastFocus(screenKey) == null
        ) {
            delay(80L)
            runCatching { firstCardFocus.requestFocus() }
        }
    }

    val openCardOrUpcoming: (VodCatalogCardItem) -> Unit = { card ->
        val upcoming = upcomingById[card.id]
        if (activeFilter == MoviesGridFilterChip.UPCOMING && upcoming != null) {
            onOpenUpcomingTrailerOrSheet(upcoming)
        } else {
            onOpenVodCard(card)
        }
    }

    val heroTarget = focusedMovieCard ?: filteredItems.firstOrNull()

    LaunchScreenFocusRestoration(
        screenKey = screenKey,
        registry = focusRegistry,
        store = focusStore,
        verticalListState = if (useFluidWavesMode) wavesVerticalListState else null,
        verticalRowIndexResolver = if (useFluidWavesMode) {
            { rKey ->
                val rowIdx = waveRows.indexOfFirst { "mov_fluid_wave_${it.rowId}" == rKey }
                if (rowIdx < 0) -1 else rowIdx + (if (heroTarget != null) 1 else 0)
            }
        } else null,
        verticalGridState = if (!useFluidWavesMode) cleanGridState else null,
        gridItemIndexResolver = if (!useFluidWavesMode) {
            { itemId, fallback ->
                val found = filteredItems.indexOfFirst { it.effectiveId == itemId }
                if (found >= 0) found else fallback
            }
        } else null
    )

    CompositionLocalProvider(LocalScreenFocusRegistry provides focusRegistry) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = if (isTv) 14.dp else 12.dp,
                vertical = if (isTv) 4.dp else 8.dp
            ),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
    ) {
        // 1. Slim Single-Line Filter Bar + Image 2 Fluid Waves Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) TvVisualDensitySpec.TV_FILTER_BAR_HEIGHT_DP.dp else 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LazyRow(
                state = filterChipsListState,
                modifier = Modifier
                    .weight(1f)
                    .zuekoFocusRestorer()
                    .focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(
                    items = MoviesGridFilterChip.entries,
                    key = { it.name },
                    contentType = { "movie_filter_chip" }
                ) { chip ->
                    GlassFilterChip(
                        label = chip.label,
                        selected = activeFilter == chip,
                        onClick = { activeFilter = chip }
                    )
                }
            }

            GlassFilterChip(
                label = if (useFluidWavesMode) "🌊 Ondas 3 Filas" else "▦ Cuadrícula",
                selected = useFluidWavesMode,
                onClick = { useFluidWavesMode = !useFluidWavesMode }
            )

            Text(
                text = "${filteredItems.size}",
                color = ZuekoSky,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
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

        // 2. Content Body: Image 2 Fluid Waves 3-Row (Default) or 7-Column Clean Poster Grid
        if (isLoadingCatalog && filteredItems.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SaturnOrbitLoader(size = 28.dp)
                    Text("Cargando catálogo de películas...", color = Color.White, fontSize = 13.sp)
                }
            }
        } else if (filteredItems.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                GlassPanel {
                    Text(
                        text = "No hay películas en esta categoría todavía. Pulsa Actualizar arriba o instala add-ons en Ajustes.",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else if (useFluidWavesMode) {
            val heroInWatchlist = remember(heroTarget?.effectiveId, vodWatchlist) {
                val id = heroTarget?.imdbId?.ifBlank { heroTarget.effectiveId }.orEmpty()
                id.isNotBlank() && vodWatchlist.any { it.imdbId == id }
            }

            LazyColumn(
                state = wavesVerticalListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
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
                    item(key = "movies_dynamic_hero") {
                        DynamicStremioHeroBanner(
                            focusedCard = heroTarget,
                            isInWatchlist = heroInWatchlist,
                            onPlayNow = openCardOrUpcoming,
                            onPlayBestUrlAi = { card ->
                                val upcoming = upcomingById[card.id]
                                if (activeFilter == MoviesGridFilterChip.UPCOMING && upcoming != null) {
                                    onOpenUpcomingTrailerOrSheet(upcoming)
                                } else {
                                    onPlayVodBestUrlAi(card)
                                }
                            },
                            onToggleMyList = onToggleVodMyList
                        )
                    }
                }

                lazyListItemsIndexed(
                    items = waveRows,
                    key = { _, row -> "mov_fluid_wave_${row.rowId}" }
                ) { rowIdx, row ->
                    FluidWaveCatalogRow(
                        title = row.title,
                        badge = row.addonName.ifBlank { "PELÍCULAS STREMIO" },
                        items = row.items,
                        rowIndex = rowIdx,
                        isTv = isTv,
                        rowKey = "mov_fluid_wave_${row.rowId}",
                        onFocusedCard = { focusedMovieCard = it },
                        onOpenCard = openCardOrUpcoming
                    )
                }
            }
        } else {
            val gridRowKey = "movies_grid_${activeFilter.name}"
            LazyVerticalGrid(
                state = cleanGridState,
                columns = GridCells.Fixed(
                    if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .zuekoFocusRestorer()
                    .focusGroup(),
                contentPadding = PaddingValues(
                    start = 4.dp,
                    end = 4.dp,
                    top = 3.dp,
                    bottom = if (isTv) 20.dp else 88.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp)
            ) {
                itemsIndexed(
                    items = filteredItems,
                    key = { _, item -> "mov_grid_${activeFilter.name}_${item.effectiveId}" },
                    contentType = { _, _ -> "clean_movie_poster_card" }
                ) { index, card ->
                    val scoreBadge = when {
                        card.rating.isNotBlank() && (card.rating.startsWith("Faltan") || card.rating.startsWith("★")) -> card.rating
                        card.rating.isNotBlank() -> "★ ${card.rating}"
                        else -> card.year.takeIf { it.isNotBlank() }
                    }
                    val topStartTag = if (activeFilter == MoviesGridFilterChip.REMAKES && card.year.contains("→")) {
                        card.year.replace(" ", "")
                    } else if (card.year.isNotBlank() && card.rating.isNotBlank() && !card.year.contains("→")) {
                        card.year.take(4)
                    } else {
                        null
                    }

                    TvAdaptiveCatalogPosterCard(
                        title = card.title,
                        previewItem = card,
                        posterUrl = card.posterUrl.ifBlank { card.backdropUrl },
                        badgeText = scoreBadge,
                        topStartBadgeText = topStartTag,
                        mobileSubtitle = listOfNotNull(
                            card.year.takeIf { it.isNotBlank() },
                            card.genre.takeIf { it.isNotBlank() }
                        ).joinToString(" • ").ifBlank { "Cine" },
                        modifier = Modifier
                            .then(if (index == 0) Modifier.focusRequester(firstCardFocus) else Modifier)
                            .bindFocusMemoryItem(
                                registry = focusRegistry,
                                store = focusStore,
                                screenKey = screenKey,
                                rowKey = gridRowKey,
                                itemId = card.effectiveId,
                                itemIndex = index
                            ),
                        onClick = {
                            focusStore?.recordFocusedItem(screenKey, gridRowKey, card.effectiveId, index)
                            openCardOrUpcoming(card)
                        }
                    )
                }
            }
        }
    }
    } // CompositionLocalProvider(LocalScreenFocusRegistry)
}

