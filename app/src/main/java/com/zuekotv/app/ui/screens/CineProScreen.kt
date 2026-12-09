package com.zuekotv.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.SeriesGroupSummary
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.local.VodWatchlistEntity
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.local.WeeklyPlanItemEntity
import com.zuekotv.app.data.model.ChannelViewMode
import com.zuekotv.app.data.model.CineProSubTab
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.RemakeSpotlightItem
import com.zuekotv.app.data.model.SmartFolderKind
import com.zuekotv.app.data.model.SmartFolderSummary
import com.zuekotv.app.data.model.UpcomingReleaseItem
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow
import com.zuekotv.app.data.model.VodSectionFilter
import com.zuekotv.app.data.model.WeeklyPriorityTier
import com.zuekotv.app.data.stremio.CineCatalogCurator
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyberGlass
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import java.util.Calendar

/**
 * Tab 3: "Cine & Rankings PRO" + "Semana Zueko"
 * Directly linked to Stremio Add-on hybrid playback (Torrent P2P + Direct HTTP + Debrid).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CineProScreen(
    activeSubTab: CineProSubTab,
    onSelectSubTab: (CineProSubTab) -> Unit,
    semanaZuekoRows: List<VodCatalogRow>,
    weeklyPlanItems: List<WeeklyPlanItemEntity>,
    topYearMovies: List<VodCatalogCardItem>,
    topMonthMovies: List<VodCatalogCardItem>,
    bestRemakes: List<RemakeSpotlightItem>,
    upcomingReleases: List<UpcomingReleaseItem>,
    onRefreshWeeklyCurated: () -> Unit,
    onOpenOrbitalRoulette: () -> Unit,
    onAddCardToWeeklyPlan: (VodCatalogCardItem) -> Unit,
    // Smart folders
    smartFolders: List<SmartFolderSummary>,
    openedFolder: SmartFolderKind?,
    onOpenFolder: (SmartFolderKind?) -> Unit,
    viewMode: ChannelViewMode,
    onSelectViewMode: (ChannelViewMode) -> Unit,
    allActiveM3uItems: List<MediaItemEntity>,
    recentStreamKeys: Set<String>,
    catalogAddons: List<VodAddonEntity>,
    onOpenAddonHub: (VodAddonEntity) -> Unit,
    onStartVoiceDictation: (CineProSubTab) -> Unit,
    // Movies catalog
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
    // Series catalog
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
    // Common
    onOpenVodCatalogItem: (VodCatalogCardItem) -> Unit,
    onGoToAddonSettings: () -> Unit,
    onPlayM3uItem: (MediaItemEntity) -> Unit,
    onOpenM3uDetail: (MediaItemEntity) -> Unit,
    onToggleFavoriteM3u: (MediaItemEntity) -> Unit,
    isCategoryLocked: (MediaType, String) -> Boolean
) {
    val context = LocalContext.current
    val isTv = LocalIsTvDevice.current
    val config = LocalConfiguration.current
    val canSplit = isTv || config.screenWidthDp >= 640
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }

    val allCatalogPool = remember(movieCatalogRows, seriesCatalogRows) {
        (movieCatalogRows.flatMap { it.items } + seriesCatalogRows.flatMap { it.items })
            .distinctBy { it.effectiveId }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + Orbital Roulette Quick Trigger
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Cine & Rankings PRO",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Semana Zueko • Top Año & Mes • Ranking Interactivo • Mejores Remakes • Estrenos",
                    color = ZuekoTextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GlassButton(
                text = "Ruleta Orbital IA",
                icon = ZuekoIcons.SaturnOrb,
                accent = true,
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                onClick = onOpenOrbitalRoulette
            )
        }

        // Sub-Tab Horizontal Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(CineProSubTab.entries, key = { "cine_tab_${it.name}" }) { tab ->
                GlassFilterChip(
                    label = tab.label,
                    selected = activeSubTab == tab,
                    onClick = { onSelectSubTab(tab) }
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeSubTab) {
                CineProSubTab.SEMANA_ZUEKO -> {
                    SemanaZuekoSection(
                        semanaRows = semanaZuekoRows,
                        weeklyPlanItems = weeklyPlanItems,
                        onRefreshWeekly = onRefreshWeeklyCurated,
                        onOpenOrbitalRoulette = onOpenOrbitalRoulette,
                        onOpenVodItem = onOpenVodCatalogItem,
                        onAddToWeeklyPlan = onAddCardToWeeklyPlan
                    )
                }

                CineProSubTab.TOP_RANKINGS -> {
                    TopYearAndMonthSection(
                        currentYear = currentYear,
                        topYearMovies = topYearMovies,
                        topMonthMovies = topMonthMovies,
                        onOpenVodItem = onOpenVodCatalogItem,
                        onAddToWeeklyPlan = onAddCardToWeeklyPlan
                    )
                }

                CineProSubTab.INTERACTIVE_RANKING -> {
                    InteractiveDetailedRankingSection(
                        pool = allCatalogPool,
                        isTv = isTv,
                        onOpenVodItem = onOpenVodCatalogItem
                    )
                }

                CineProSubTab.BEST_REMAKES -> {
                    BestRemakesSection(
                        remakes = bestRemakes,
                        isTv = isTv,
                        onOpenVodItem = onOpenVodCatalogItem,
                        onAddToWeeklyPlan = onAddCardToWeeklyPlan
                    )
                }

                CineProSubTab.RELEASES_UPCOMING -> {
                    ReleasesAndUpcomingSection(
                        recentReleases = topYearMovies.ifEmpty { allCatalogPool.take(16) },
                        upcomingReleases = upcomingReleases,
                        onOpenVodItem = onOpenVodCatalogItem,
                        onWatchTrailer = { ytId, title ->
                            val uri = if (ytId.isNotBlank()) {
                                Uri.parse("https://www.youtube.com/watch?v=$ytId")
                            } else {
                                Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode("$title trailer oficial español")}")
                            }
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                    )
                }

                CineProSubTab.MOVIES_CATALOG -> {
                    MoviesScreen(
                        sectionFilter = movieSectionFilter,
                        onSelectSectionFilter = onSelectMovieSectionFilter,
                        catalogAddons = catalogAddons,
                        onOpenAddonHub = onOpenAddonHub,
                        onStartVoiceDictation = { onStartVoiceDictation(CineProSubTab.MOVIES_CATALOG) },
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

                CineProSubTab.SERIES_CATALOG -> {
                    SeriesScreen(
                        sectionFilter = seriesSectionFilter,
                        onSelectSectionFilter = onSelectSeriesSectionFilter,
                        catalogAddons = catalogAddons,
                        onOpenAddonHub = onOpenAddonHub,
                        onStartVoiceDictation = { onStartVoiceDictation(CineProSubTab.SERIES_CATALOG) },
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

                CineProSubTab.FOLDERS_3D -> {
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
                            item(span = { GridItemSpan(maxLineSpan) }, key = "folders_3d_hdr") {
                                Text(
                                    text = "Carpetas Holográficas 3D (M3U + Catálogos)",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 19.sp
                                )
                            }
                            items(smartFolders, key = { "cine_folder_${it.kind.name}" }) { summary ->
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
            }
        }
    }
}

@Composable
private fun SemanaZuekoSection(
    semanaRows: List<VodCatalogRow>,
    weeklyPlanItems: List<WeeklyPlanItemEntity>,
    onRefreshWeekly: () -> Unit,
    onOpenOrbitalRoulette: () -> Unit,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onAddToWeeklyPlan: (VodCatalogCardItem) -> Unit
) {
    val weekTag = remember { CineCatalogCurator.currentIsoWeekTag() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "semana_banner") {
            GlassPanel(modifier = Modifier.fillMaxWidth(), extraOpacityBoost = 0.08f) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "📅 Semana Zueko ($weekTag)",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "Cartelera semanal renovada automáticamente combinando tendencias mundiales con tu ADN Cinéfilo.",
                            color = ZuekoTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassButton(
                            text = "Actualizar Semana",
                            icon = Icons.Default.Refresh,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = onRefreshWeekly
                        )
                    }
                }
            }
        }

        if (weeklyPlanItems.isNotEmpty()) {
            item(key = "weekly_plan_quick_row") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "⭐ Mi Plan de la Semana (${weeklyPlanItems.size})",
                        color = ZuekoSky,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(weeklyPlanItems, key = { "wp_cine_${it.itemKey}" }) { plan ->
                            val tierLabel = runCatching { WeeklyPriorityTier.valueOf(plan.priorityTier).label }
                                .getOrDefault("Esta Semana")
                            val card = VodCatalogCardItem(
                                id = plan.imdbId.ifBlank { plan.itemKey },
                                imdbId = plan.imdbId,
                                rawCatalogType = plan.rawType,
                                mediaType = plan.mediaType,
                                title = plan.title,
                                posterUrl = plan.posterUrl,
                                backdropUrl = plan.backdropUrl,
                                year = plan.year,
                                rating = plan.rating,
                                genre = plan.genres,
                                sourceAddonId = plan.sourceAddonId
                            )
                            GlassFocusableCard(
                                onClick = { onOpenVodItem(card) },
                                modifier = Modifier.width(148.dp)
                            ) {
                                Column {
                                    Box(modifier = Modifier.fillMaxWidth().height(205.dp)) {
                                        MediaArtwork(
                                            imageUrl = plan.posterUrl,
                                            title = plan.title,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(6.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(ZuekoViolet.copy(alpha = 0.88f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(tierLabel, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                        if (plan.hasNewEpisodeBadge) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(6.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(ZuekoEmerald)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text("NUEVO EPISODIO", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                            }
                                        }
                                    }
                                    Text(
                                        text = plan.title,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        items(semanaRows, key = { "semana_row_${it.rowId}" }) { row ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = row.title,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(row.items, key = { "${row.rowId}_${it.effectiveId}" }) { item ->
                        CinePosterActionCard(
                            item = item,
                            medalNumber = null,
                            onClick = { onOpenVodItem(item) },
                            onAddWeekly = { onAddToWeeklyPlan(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopYearAndMonthSection(
    currentYear: Int,
    topYearMovies: List<VodCatalogCardItem>,
    topMonthMovies: List<VodCatalogCardItem>,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onAddToWeeklyPlan: (VodCatalogCardItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item(key = "top_year_row") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "🏆 Top Mejores Películas del Año ($currentYear)",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )
                Text(
                    text = "Las películas mejor valoradas del año listas para reproducir con tus Add-ons Stremio.",
                    color = ZuekoTextSecondary,
                    fontSize = 12.sp
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    itemsIndexed(topYearMovies, key = { _, it -> "top_yr_${it.effectiveId}" }) { index, item ->
                        CinePosterActionCard(
                            item = item,
                            medalNumber = index + 1,
                            onClick = { onOpenVodItem(item) },
                            onAddWeekly = { onAddToWeeklyPlan(item) }
                        )
                    }
                }
            }
        }

        item(key = "top_month_row") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "🔥 Top Mejores Películas del Mes",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )
                Text(
                    text = "Lo más visto y aclamado de este mes en cartelera y streaming.",
                    color = ZuekoTextSecondary,
                    fontSize = 12.sp
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    itemsIndexed(topMonthMovies, key = { _, it -> "top_mo_${it.effectiveId}" }) { index, item ->
                        CinePosterActionCard(
                            item = item,
                            medalNumber = index + 1,
                            onClick = { onOpenVodItem(item) },
                            onAddWeekly = { onAddToWeeklyPlan(item) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveDetailedRankingSection(
    pool: List<VodCatalogCardItem>,
    isTv: Boolean,
    onOpenVodItem: (VodCatalogCardItem) -> Unit
) {
    var minRating by remember { mutableDoubleStateOf(0.0) }
    var selectedGenre by remember { mutableStateOf("Todos") }
    var selectedYear by remember { mutableStateOf("Todos") }
    var selectedType by remember { mutableStateOf("Todos") }

    val ratingOptions = listOf("Todos" to 0.0, "7.0+" to 7.0, "7.5+" to 7.5, "8.0+" to 8.0, "8.5+" to 8.5)
    val genreOptions = listOf("Todos", "Acción", "Ciencia Ficción", "Thriller", "Drama", "Comedia", "Terror", "Animación", "Aventura")
    val yearOptions = listOf("Todos", "2025-2026", "2020-2024", "2010-2019", "Clásicos (<2010)")
    val typeOptions = listOf("Todos", "Películas", "Series", "Add-ons")

    val ranked = remember(pool, minRating, selectedGenre, selectedYear, selectedType) {
        CineCatalogCurator.filterInteractiveRanking(
            pool = pool,
            minRating = minRating,
            genreFilter = selectedGenre,
            yearFilter = selectedYear,
            languageOrSourceFilter = selectedType
        )
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (isTv) 165.dp else 135.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "interactive_filters") {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "🎯 Ranking Detallado Interactivo (${ranked.size} títulos)",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ratingOptions.forEach { (lbl, minVal) ->
                            GlassFilterChip(
                                label = "★ $lbl",
                                selected = minRating == minVal,
                                onClick = { minRating = minVal }
                            )
                        }
                        typeOptions.forEach { tp ->
                            GlassFilterChip(
                                label = tp,
                                selected = selectedType == tp,
                                onClick = { selectedType = tp }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(genreOptions, key = { "rk_g_$it" }) { g ->
                            GlassFilterChip(label = g, selected = selectedGenre == g, onClick = { selectedGenre = g })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(yearOptions, key = { "rk_y_$it" }) { y ->
                            GlassFilterChip(label = y, selected = selectedYear == y, onClick = { selectedYear = y })
                        }
                    }
                }
            }
        }

        itemsIndexed(ranked, key = { _, item -> "ranked_${item.effectiveId}" }) { idx, item ->
            CinePosterActionCard(
                item = item,
                medalNumber = idx + 1,
                onClick = { onOpenVodItem(item) },
                onAddWeekly = null,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun BestRemakesSection(
    remakes: List<RemakeSpotlightItem>,
    isTv: Boolean,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onAddToWeeklyPlan: (VodCatalogCardItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "remakes_hdr") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "🎬 Casilla Especial: Los Mejores Remakes de la Historia",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )
                Text(
                    text = "Comparativa Año Original vs. Remake con análisis IA de qué evolucionó, enlazados directo a reproducción por Add-ons.",
                    color = ZuekoTextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        items(remakes, key = { "remake_${it.id}" }) { remake ->
            GlassFocusableCard(
                onClick = { onOpenVodItem(remake.vodCard) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MediaArtwork(
                        imageUrl = remake.posterUrl,
                        title = remake.title,
                        modifier = Modifier
                            .width(if (isTv) 110.dp else 92.dp)
                            .height(if (isTv) 162.dp else 138.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ZuekoViolet.copy(alpha = 0.30f))
                                    .border(1.dp, ZuekoSky.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Original ${remake.originalYear}  ➔  Remake ${remake.remakeYear}",
                                    color = ZuekoSky,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = "★ ${remake.rating}",
                                color = ZuekoAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Text(
                            text = remake.title,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )

                        Text(
                            text = "Dirección: ${remake.director} • ${remake.genre}",
                            color = ZuekoTextMuted,
                            fontSize = 12.sp
                        )

                        Text(
                            text = "🪐 ${remake.aiComparisonEs}",
                            color = ZuekoTextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassButton(
                                text = "⚡ Ver con Add-ons",
                                icon = Icons.Default.PlayArrow,
                                accent = true,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = { onOpenVodItem(remake.vodCard) }
                            )
                            GlassButton(
                                text = "+ Lista Semanal",
                                icon = Icons.Default.Add,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = { onAddToWeeklyPlan(remake.vodCard) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleasesAndUpcomingSection(
    recentReleases: List<VodCatalogCardItem>,
    upcomingReleases: List<UpcomingReleaseItem>,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onWatchTrailer: (youtubeId: String, title: String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "upcoming_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "⏳ Películas por Estrenar (Próximos Estrenos)",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )
                Text(
                    text = "Cuenta regresiva hacia los próximos grandes estrenos de cine con acceso directo a su tráiler oficial.",
                    color = ZuekoTextSecondary,
                    fontSize = 12.sp
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(upcomingReleases, key = { "up_${it.id}" }) { up ->
                        GlassPanel(
                            modifier = Modifier.width(290.dp),
                            shape = RoundedCornerShape(18.dp),
                            extraOpacityBoost = 0.10f
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(145.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                ) {
                                    MediaArtwork(
                                        imageUrl = up.backdropUrl.ifBlank { up.posterUrl },
                                        title = up.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ZuekoCyberGlass.copy(alpha = 0.90f))
                                            .border(1.dp, ZuekoAmber, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (up.daysRemaining <= 0) "¡Estreno Hoy!" else "Faltan ${up.daysRemaining} días",
                                            color = ZuekoAmber,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Text(
                                    text = up.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Estreno: ${up.releaseDateDisplay} • ${up.genre}",
                                    color = ZuekoSky,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = up.synopsisEs,
                                    color = ZuekoTextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassButton(
                                        text = "Ver Tráiler",
                                        icon = Icons.Default.PlayArrow,
                                        accent = true,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                        onClick = { onWatchTrailer(up.youtubeTrailerId, up.title) }
                                    )
                                    if (up.vodCard != null) {
                                        GlassButton(
                                            text = "Ficha",
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                            onClick = { onOpenVodItem(up.vodCard) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "recent_releases_row") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "⚡ Estrenos Recientes (Listos para Reproducir)",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentReleases, key = { "rec_rel_${it.effectiveId}" }) { item ->
                        CinePosterActionCard(
                            item = item,
                            medalNumber = null,
                            onClick = { onOpenVodItem(item) },
                            onAddWeekly = null
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CinePosterActionCard(
    item: VodCatalogCardItem,
    medalNumber: Int?,
    onClick: () -> Unit,
    onAddWeekly: (() -> Unit)?,
    modifier: Modifier = Modifier.width(154.dp)
) {
    GlassFocusableCard(
        onClick = onClick,
        modifier = modifier
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
            ) {
                MediaArtwork(
                    imageUrl = item.posterUrl,
                    title = item.title,
                    modifier = Modifier.fillMaxSize()
                )
                if (medalNumber != null) {
                    val medalBrush = when (medalNumber) {
                        1 -> Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFFDE047)))
                        2 -> Brush.linearGradient(listOf(Color(0xFF94A3B8), Color(0xFFE2E8F0)))
                        3 -> Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFFBBF24)))
                        else -> Brush.linearGradient(listOf(ZuekoViolet, ZuekoSky))
                    }
                    val textColor = if (medalNumber in 1..3) Color.Black else Color.White
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(medalBrush)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "#$medalNumber",
                            color = textColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                if (item.rating.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ZuekoCyberGlass.copy(alpha = 0.88f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "★ ${item.rating}",
                            color = ZuekoAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.year.ifBlank { item.mediaType.label },
                        color = ZuekoTextSecondary,
                        fontSize = 11.sp
                    )
                    if (onAddWeekly != null) {
                        Text(
                            text = "+ Semanal",
                            color = ZuekoSky,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
