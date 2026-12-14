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
import com.zuekotv.app.ui.components.DynamicStremioHeroBanner
import com.zuekotv.app.ui.components.FluidWaveCatalogRow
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
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.zuekotv.app.ui.navigation.LaunchScreenFocusRestoration
import com.zuekotv.app.ui.navigation.LocalNavigationFocusMemory
import com.zuekotv.app.ui.navigation.LocalScreenFocusRegistry
import com.zuekotv.app.ui.navigation.NavigationScreenKeys
import com.zuekotv.app.ui.navigation.bindFocusMemoryItem
import com.zuekotv.app.ui.navigation.rememberPersistedLazyGridState
import com.zuekotv.app.ui.navigation.rememberPersistedLazyListState
import com.zuekotv.app.ui.navigation.rememberScreenFocusRegistry
import com.zuekotv.app.ui.navigation.zuekoFocusRestorer
import com.zuekotv.app.ui.theme.ZuekoViolet
import java.util.Calendar

/**
 * Tab 3: "Cine & Rankings PRO" + "Semana Zueko" + "Series"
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
    isCategoryLocked: (MediaType, String) -> Boolean,
    onPlayVodBestUrlAi: (VodCatalogCardItem) -> Unit = onOpenVodCatalogItem,
    onToggleVodMyList: (VodCatalogCardItem) -> Unit = {}
) {
    val context = LocalContext.current
    val isTv = LocalIsTvDevice.current
    val config = LocalConfiguration.current
    val canSplit = isTv || config.screenWidthDp >= 640
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }

    val pureMovieRows = remember(movieCatalogRows) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioRows(movieCatalogRows)
    }
    val pureSeriesRows = remember(seriesCatalogRows) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioRows(seriesCatalogRows)
    }
    val pureSemanaRows = remember(semanaZuekoRows) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioRows(semanaZuekoRows)
    }
    val pureTopYear = remember(topYearMovies) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(topYearMovies)
    }
    val pureTopMonth = remember(topMonthMovies) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(topMonthMovies)
    }

    val allCatalogPool = remember(pureMovieRows, pureSeriesRows) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(
            (pureMovieRows.flatMap { it.items } + pureSeriesRows.flatMap { it.items })
                .distinctBy { it.effectiveId }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Slim Unified Single-Line Sub-Tab + Orbital Roulette Strip (height = 36.dp on TV, zero bulky banners)
        val subTabsBarState = rememberPersistedLazyListState("cine_pro_h_subtabs")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isTv) 14.dp else 14.dp,
                    vertical = if (isTv) 2.dp else 6.dp
                )
                .height(if (isTv) 34.dp else 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LazyRow(
                state = subTabsBarState,
                modifier = Modifier.weight(1f).zuekoFocusRestorer().focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(CineProSubTab.entries, key = { "cine_tab_${it.name}" }) { tab ->
                    GlassFilterChip(
                        label = tab.label,
                        selected = activeSubTab == tab,
                        onClick = { onSelectSubTab(tab) }
                    )
                }
            }

            GlassButton(
                text = if (isTv) "Ruleta IA" else "Ruleta Orbital IA",
                icon = ZuekoIcons.SaturnOrb,
                accent = true,
                contentPadding = PaddingValues(
                    horizontal = if (isTv) 10.dp else 12.dp,
                    vertical = if (isTv) 5.dp else 7.dp
                ),
                onClick = onOpenOrbitalRoulette
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeSubTab) {
                CineProSubTab.SEMANA_ZUEKO -> {
                    SemanaZuekoSection(
                        semanaRows = pureSemanaRows,
                        weeklyPlanItems = weeklyPlanItems,
                        vodWatchlist = movieWatchlist + seriesWatchlist,
                        isTv = isTv,
                        onRefreshWeekly = onRefreshWeeklyCurated,
                        onOpenOrbitalRoulette = onOpenOrbitalRoulette,
                        onOpenVodItem = onOpenVodCatalogItem,
                        onPlayBestUrlAi = onPlayVodBestUrlAi,
                        onToggleMyList = onToggleVodMyList,
                        onAddToWeeklyPlan = onAddCardToWeeklyPlan
                    )
                }

                CineProSubTab.TOP_RANKINGS -> {
                    TopYearAndMonthSection(
                        currentYear = currentYear,
                        topYearMovies = pureTopYear,
                        topMonthMovies = pureTopMonth,
                        fallbackPool = allCatalogPool,
                        isTv = isTv,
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
                        extraCatalogPool = allCatalogPool,
                        isTv = isTv,
                        onOpenVodItem = onOpenVodCatalogItem,
                        onAddToWeeklyPlan = onAddCardToWeeklyPlan
                    )
                }

                CineProSubTab.RELEASES_UPCOMING -> {
                    ReleasesAndUpcomingSection(
                        recentReleases = pureTopYear.ifEmpty { allCatalogPool.take(28) },
                        upcomingReleases = upcomingReleases,
                        isTv = isTv,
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
                        catalogRows = pureMovieRows,
                        isLoadingCatalog = isLoadingMovieCatalog,
                        catalogSearchQuery = movieCatalogSearch,
                        onCatalogSearchChange = onMovieCatalogSearchChange,
                        catalogSearchResults = movieCatalogSearchResults,
                        onRefreshCatalog = onRefreshMovieCatalog,
                        onOpenCatalogItem = onOpenVodCatalogItem,
                        onGoToAddonSettings = onGoToAddonSettings,
                        watchlistItems = movieWatchlist,
                        categories = emptyList(),
                        selectedCategory = "",
                        movies = emptyList(),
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
                        catalogRows = pureSeriesRows,
                        isLoadingCatalog = isLoadingSeriesCatalog,
                        catalogSearchQuery = seriesCatalogSearch,
                        onCatalogSearchChange = onSeriesCatalogSearchChange,
                        catalogSearchResults = seriesCatalogSearchResults,
                        onRefreshCatalog = onRefreshSeriesCatalog,
                        onOpenCatalogItem = onOpenVodCatalogItem,
                        onGoToAddonSettings = onGoToAddonSettings,
                        watchlistItems = seriesWatchlist,
                        categories = emptyList(),
                        selectedCategory = "",
                        seriesGroups = emptyList(),
                        activeGroup = null,
                        episodes = emptyList(),
                        watchProgressMap = watchProgressMap,
                        onSelectCategory = onSelectSeriesCategory,
                        onOpenSeriesGroup = onOpenSeriesGroup,
                        onCloseSeriesGroup = onCloseSeriesGroup,
                        onPlayEpisode = onPlayM3uItem,
                        onToggleEpisodeWatched = onToggleEpisodeWatched,
                        isCategoryLocked = { isCategoryLocked(MediaType.SERIES, it) },
                        onPlayBestUrlAi = onPlayVodBestUrlAi,
                        onToggleMyList = onToggleVodMyList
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
                            allActiveM3uItems = emptyList(),
                            recentStreamKeys = recentStreamKeys,
                            movieCatalogRows = pureMovieRows,
                            seriesCatalogRows = pureSeriesRows,
                            vodWatchlist = movieWatchlist + seriesWatchlist,
                            onBack = { onOpenFolder(null) },
                            onPlayM3u = onPlayM3uItem,
                            onOpenM3uDetail = onOpenM3uDetail,
                            onToggleFavoriteM3u = onToggleFavoriteM3u,
                            onOpenVodItem = onOpenVodCatalogItem
                        )
                    } else {
                        val foldersGridState = rememberPersistedLazyGridState("cine_folders_3d_grid")
                        LazyVerticalGrid(
                            state = foldersGridState,
                            columns = GridCells.Fixed(if (isTv) 4 else 2),
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 12.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 12.dp),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = if (isTv) 24.dp else 92.dp),
                            modifier = Modifier.fillMaxSize().zuekoFocusRestorer().focusGroup()
                        ) {
                            items(smartFolders, key = { "cine_folder_${it.kind.name}" }) { summary ->
                                HolographicFolderCard(
                                    summary = summary,
                                    selected = false,
                                    compact = isTv,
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
    vodWatchlist: List<VodWatchlistEntity> = emptyList(),
    isTv: Boolean,
    onRefreshWeekly: () -> Unit,
    onOpenOrbitalRoulette: () -> Unit,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onPlayBestUrlAi: (VodCatalogCardItem) -> Unit = onOpenVodItem,
    onToggleMyList: (VodCatalogCardItem) -> Unit = {},
    onAddToWeeklyPlan: (VodCatalogCardItem) -> Unit
) {
    val focusStore = LocalNavigationFocusMemory.current
    val screenKey = NavigationScreenKeys.cinePro(CineProSubTab.SEMANA_ZUEKO)
    val focusRegistry = rememberScreenFocusRegistry(screenKey)
    val verticalState = rememberPersistedLazyListState("semana_zueko_v_main", focusStore)

    val weekTag = remember { CineCatalogCurator.currentIsoWeekTag() }
    val firstAvailableCard = remember(semanaRows) {
        semanaRows.firstNotNullOfOrNull { it.items.firstOrNull() }
    }
    var focusedSemanaCard by remember(firstAvailableCard?.effectiveId) {
        val lastId = focusStore?.getLastFocus(screenKey)?.itemId.orEmpty()
        val matched = if (lastId.isNotBlank()) {
            semanaRows.asSequence().flatMap { it.items.asSequence() }.firstOrNull { it.effectiveId == lastId }
        } else null
        mutableStateOf(matched ?: firstAvailableCard)
    }

    val heroTarget = focusedSemanaCard ?: firstAvailableCard
    val orderedSemanaRowKeys = remember(heroTarget != null, isTv, weeklyPlanItems.isNotEmpty(), semanaRows) {
        buildList {
            if (heroTarget != null) add("semana_dynamic_hero")
            if (!isTv) add("semana_slim_hdr")
            if (weeklyPlanItems.isNotEmpty()) add("weekly_plan_quick_row")
            semanaRows.forEach { r -> add("semana_row_${r.rowId}") }
        }
    }

    LaunchScreenFocusRestoration(
        screenKey = screenKey,
        registry = focusRegistry,
        store = focusStore,
        verticalListState = verticalState,
        verticalRowIndexResolver = { rKey -> orderedSemanaRowKeys.indexOf(rKey) }
    )

    CompositionLocalProvider(LocalScreenFocusRegistry provides focusRegistry) {
    LazyColumn(
        state = verticalState,
        modifier = Modifier
            .fillMaxSize()
            .zuekoFocusRestorer()
            .focusGroup(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 2.dp,
            bottom = if (isTv) 20.dp else 92.dp
        ),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 14.dp)
    ) {
        if (heroTarget != null) {
            item(key = "semana_dynamic_hero") {
                val inWatchlist = remember(heroTarget.effectiveId, vodWatchlist) {
                    val id = heroTarget.imdbId.ifBlank { heroTarget.effectiveId }
                    id.isNotBlank() && vodWatchlist.any { it.imdbId == id }
                }
                DynamicStremioHeroBanner(
                    focusedCard = heroTarget,
                    isInWatchlist = inWatchlist,
                    onPlayNow = onOpenVodItem,
                    onPlayBestUrlAi = onPlayBestUrlAi,
                    onToggleMyList = onToggleMyList
                )
            }
        }

        if (!isTv) {
            item(key = "semana_slim_hdr") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "📅 Semana Zueko ($weekTag) • Tendencias + ADN Cinéfilo",
                        color = ZuekoSky,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    GlassFilterChip(
                        label = "↻ Actualizar Semana",
                        selected = false,
                        onClick = onRefreshWeekly
                    )
                }
            }
        }

        if (weeklyPlanItems.isNotEmpty()) {
            item(key = "weekly_plan_quick_row") {
                val planCards = remember(weeklyPlanItems) {
                    weeklyPlanItems.map { plan ->
                        VodCatalogCardItem(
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
                    }
                }
                FluidWaveCatalogRow(
                    title = "⭐ Mi Plan de la Semana (${weeklyPlanItems.size})",
                    badge = "SEMANA $weekTag",
                    items = planCards,
                    rowIndex = 0,
                    isTv = isTv,
                    rowKey = "weekly_plan_quick_row",
                    onFocusedCard = { focusedSemanaCard = it },
                    onOpenCard = onOpenVodItem,
                    onSeeAll = onRefreshWeekly
                )
            }
        }

        itemsIndexed(semanaRows, key = { _, row -> "semana_row_${row.rowId}" }) { idx, row ->
            FluidWaveCatalogRow(
                title = row.title,
                badge = "SEMANA $weekTag",
                items = row.items,
                rowIndex = idx + 1,
                isTv = isTv,
                rowKey = "semana_row_${row.rowId}",
                onFocusedCard = { focusedSemanaCard = it },
                onOpenCard = onOpenVodItem,
                onSeeAll = if (idx == 0) onRefreshWeekly else null
            )
        }
    }
    }
}

@Composable
private fun TopYearAndMonthSection(
    currentYear: Int,
    topYearMovies: List<VodCatalogCardItem>,
    topMonthMovies: List<VodCatalogCardItem>,
    fallbackPool: List<VodCatalogCardItem>,
    isTv: Boolean,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onAddToWeeklyPlan: (VodCatalogCardItem) -> Unit
) {
    val focusStore = LocalNavigationFocusMemory.current
    val screenKey = NavigationScreenKeys.cinePro(CineProSubTab.TOP_RANKINGS)
    val focusRegistry = rememberScreenFocusRegistry(screenKey)

    // 0 = Top del Año, 1 = Top del Mes, 2 = Ambos combinados
    var rankingTab by remember {
        mutableStateOf(focusStore?.getIntState("cine_top_ranking_tab", 0) ?: 0)
    }
    LaunchedEffect(rankingTab) {
        focusStore?.setIntState("cine_top_ranking_tab", rankingTab)
    }
    val gridState = rememberPersistedLazyGridState("cine_top_grid_$rankingTab", focusStore)

    val activeRankedItems = remember(rankingTab, topYearMovies, topMonthMovies, fallbackPool) {
        val base = when (rankingTab) {
            0 -> (topYearMovies + fallbackPool).distinctBy { it.effectiveId }
            1 -> (topMonthMovies + fallbackPool).distinctBy { it.effectiveId }
            else -> (topYearMovies + topMonthMovies + fallbackPool).distinctBy { it.effectiveId }
        }
        base.take(42)
    }

    LaunchScreenFocusRestoration(
        screenKey = screenKey,
        registry = focusRegistry,
        store = focusStore,
        verticalGridState = gridState,
        gridItemIndexResolver = { itemId, fallback ->
            val found = activeRankedItems.indexOfFirst { it.effectiveId == itemId }
            if (found >= 0) found else fallback
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = if (isTv) 2.dp else 6.dp),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) 32.dp else 38.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GlassFilterChip(
                label = "🏆 Top del Año ($currentYear)",
                selected = rankingTab == 0,
                onClick = { rankingTab = 0 }
            )
            GlassFilterChip(
                label = "🔥 Top del Mes",
                selected = rankingTab == 1,
                onClick = { rankingTab = 1 }
            )
            GlassFilterChip(
                label = "✨ Ranking Completo",
                selected = rankingTab == 2,
                onClick = { rankingTab = 2 }
            )
        }

        val gridRowKey = "cine_top_grid_$rankingTab"
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(
                if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
            contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 92.dp),
            modifier = Modifier.fillMaxSize().zuekoFocusRestorer().focusGroup()
        ) {
            itemsIndexed(activeRankedItems, key = { _, it -> "top_grid_${rankingTab}_${it.effectiveId}" }) { index, item ->
                CinePosterActionCard(
                    item = item,
                    medalNumber = index + 1,
                    isCarouselItem = false,
                    modifier = Modifier.bindFocusMemoryItem(
                        registry = focusRegistry,
                        store = focusStore,
                        screenKey = screenKey,
                        rowKey = gridRowKey,
                        itemId = item.effectiveId,
                        itemIndex = index
                    ),
                    onClick = {
                        focusStore?.recordFocusedItem(screenKey, gridRowKey, item.effectiveId, index)
                        onOpenVodItem(item)
                    },
                    onAddWeekly = { onAddToWeeklyPlan(item) }
                )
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
    val focusStore = LocalNavigationFocusMemory.current
    val screenKey = NavigationScreenKeys.cinePro(CineProSubTab.INTERACTIVE_RANKING)
    val focusRegistry = rememberScreenFocusRegistry(screenKey)

    var minRating by remember {
        mutableDoubleStateOf(
            focusStore?.getStringState("cine_ir_min_rating", "0.0")?.toDoubleOrNull() ?: 0.0
        )
    }
    var selectedGenre by remember {
        mutableStateOf(focusStore?.getStringState("cine_ir_genre", "Todos") ?: "Todos")
    }
    var selectedYear by remember {
        mutableStateOf(focusStore?.getStringState("cine_ir_year", "Todos") ?: "Todos")
    }
    var selectedType by remember {
        mutableStateOf(focusStore?.getStringState("cine_ir_type", "Todos") ?: "Todos")
    }
    LaunchedEffect(minRating, selectedGenre, selectedYear, selectedType) {
        focusStore?.setStringState("cine_ir_min_rating", minRating.toString())
        focusStore?.setStringState("cine_ir_genre", selectedGenre)
        focusStore?.setStringState("cine_ir_year", selectedYear)
        focusStore?.setStringState("cine_ir_type", selectedType)
    }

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

    val filterRowState = rememberPersistedLazyListState("cine_ir_h_filters", focusStore)
    val gridKey = "cine_ir_grid_${minRating}_${selectedGenre}_${selectedYear}_$selectedType"
    val gridState = rememberPersistedLazyGridState(gridKey, focusStore)

    LaunchScreenFocusRestoration(
        screenKey = screenKey,
        registry = focusRegistry,
        store = focusStore,
        verticalGridState = gridState,
        gridItemIndexResolver = { itemId, fallback ->
            val found = ranked.indexOfFirst { it.effectiveId == itemId }
            if (found >= 0) found else fallback
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = if (isTv) 2.dp else 6.dp),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
    ) {
        // Slim Single-Line Interactive Filter Bar (height = 34.dp on TV)
        LazyRow(
            state = filterRowState,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) TvVisualDensitySpec.TV_FILTER_BAR_HEIGHT_DP.dp else 38.dp)
                .zuekoFocusRestorer()
                .focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(ratingOptions, key = { "rk_r_${it.first}" }) { (lbl, minVal) ->
                GlassFilterChip(
                    label = "★ $lbl",
                    selected = minRating == minVal,
                    onClick = { minRating = minVal }
                )
            }
            items(typeOptions, key = { "rk_t_$it" }) { tp ->
                GlassFilterChip(
                    label = tp,
                    selected = selectedType == tp,
                    onClick = { selectedType = tp }
                )
            }
            items(genreOptions, key = { "rk_g_$it" }) { g ->
                GlassFilterChip(
                    label = g,
                    selected = selectedGenre == g,
                    onClick = { selectedGenre = g }
                )
            }
            items(yearOptions, key = { "rk_y_$it" }) { y ->
                GlassFilterChip(
                    label = y,
                    selected = selectedYear == y,
                    onClick = { selectedYear = y }
                )
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(
                if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
            contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 96.dp),
            modifier = Modifier.fillMaxSize().zuekoFocusRestorer().focusGroup()
        ) {
            itemsIndexed(ranked, key = { _, item -> "ranked_${item.effectiveId}" }) { idx, item ->
                CinePosterActionCard(
                    item = item,
                    medalNumber = idx + 1,
                    isCarouselItem = false,
                    modifier = Modifier.bindFocusMemoryItem(
                        registry = focusRegistry,
                        store = focusStore,
                        screenKey = screenKey,
                        rowKey = gridKey,
                        itemId = item.effectiveId,
                        itemIndex = idx
                    ),
                    onClick = {
                        focusStore?.recordFocusedItem(screenKey, gridKey, item.effectiveId, idx)
                        onOpenVodItem(item)
                    },
                    onAddWeekly = null
                )
            }
        }
    }
}

@Composable
private fun BestRemakesSection(
    remakes: List<RemakeSpotlightItem>,
    extraCatalogPool: List<VodCatalogCardItem>,
    isTv: Boolean,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onAddToWeeklyPlan: (VodCatalogCardItem) -> Unit
) {
    val focusStore = LocalNavigationFocusMemory.current
    val screenKey = NavigationScreenKeys.cinePro(CineProSubTab.BEST_REMAKES)
    val focusRegistry = rememberScreenFocusRegistry(screenKey)
    val gridState = rememberPersistedLazyGridState("cine_remakes_grid", focusStore)

    // Combine curated Remakes spotlight with classic/high-rated catalog titles if needed so 3+ full rows populate richly
    val combinedCards = remember(remakes, extraCatalogPool) {
        val out = ArrayList<Pair<VodCatalogCardItem, String>>()
        val seen = HashSet<String>()
        for (r in remakes) {
            seen.add(r.vodCard.effectiveId)
            out.add(
                r.vodCard.copy(
                    rating = r.rating,
                    synopsis = "🪐 ${r.aiComparisonEs}"
                ) to "${r.originalYear}→${r.remakeYear}"
            )
        }
        if (out.size < 21) {
            for (extra in extraCatalogPool) {
                if (seen.add(extra.effectiveId)) {
                    out.add(extra to extra.year.take(4))
                    if (out.size >= 28) break
                }
            }
        }
        out
    }

    LaunchScreenFocusRestoration(
        screenKey = screenKey,
        registry = focusRegistry,
        store = focusStore,
        verticalGridState = gridState,
        gridItemIndexResolver = { itemId, fallback ->
            val found = combinedCards.indexOfFirst { it.first.effectiveId == itemId }
            if (found >= 0) found else fallback
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = if (isTv) 2.dp else 6.dp),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) 28.dp else 34.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "🎬 Los Mejores Remakes & Clásicos Reimaginados (Original ➔ Remake con nota IA)",
                color = ZuekoSky,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (isTv) 12.5.sp else 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val remakesRowKey = "cine_remakes_grid"
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(
                if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
            contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 96.dp),
            modifier = Modifier.fillMaxSize().zuekoFocusRestorer().focusGroup()
        ) {
            itemsIndexed(combinedCards, key = { _, it -> "remake_grid_${it.first.effectiveId}" }) { idx, (card, yearCompareBadge) ->
                TvAdaptiveCatalogPosterCard(
                    title = card.title,
                    previewItem = card,
                    posterUrl = card.posterUrl.ifBlank { card.backdropUrl },
                    badgeText = card.rating.takeIf { it.isNotBlank() }?.let { "★ $it" },
                    topStartBadgeText = yearCompareBadge.takeIf { it.isNotBlank() },
                    mobileSubtitle = yearCompareBadge.ifBlank { card.genre },
                    modifier = Modifier.bindFocusMemoryItem(
                        registry = focusRegistry,
                        store = focusStore,
                        screenKey = screenKey,
                        rowKey = remakesRowKey,
                        itemId = card.effectiveId,
                        itemIndex = idx
                    ),
                    onClick = {
                        focusStore?.recordFocusedItem(screenKey, remakesRowKey, card.effectiveId, idx)
                        onOpenVodItem(card)
                    }
                )
            }
        }
    }
}

@Composable
private fun ReleasesAndUpcomingSection(
    recentReleases: List<VodCatalogCardItem>,
    upcomingReleases: List<UpcomingReleaseItem>,
    isTv: Boolean,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onWatchTrailer: (youtubeId: String, title: String) -> Unit
) {
    val focusStore = LocalNavigationFocusMemory.current
    val screenKey = NavigationScreenKeys.cinePro(CineProSubTab.RELEASES_UPCOMING)
    val focusRegistry = rememberScreenFocusRegistry(screenKey)

    // 0 = Todos (Estrenos + Por Estrenar), 1 = Estrenos Recientes, 2 = Por Estrenar
    var filterMode by remember {
        mutableStateOf(focusStore?.getIntState("cine_rel_filter_mode", 0) ?: 0)
    }
    LaunchedEffect(filterMode) {
        focusStore?.setIntState("cine_rel_filter_mode", filterMode)
    }
    val gridKey = "cine_releases_grid_$filterMode"
    val gridState = rememberPersistedLazyGridState(gridKey, focusStore)
    val upcomingById = remember(upcomingReleases) { upcomingReleases.associateBy { it.id } }

    val gridEntries = remember(filterMode, recentReleases, upcomingReleases) {
        val upcomingCards = upcomingReleases.map { up ->
            val badge = if (up.daysRemaining <= 0) "¡Hoy!" else "Faltan ${up.daysRemaining}d"
            (up.vodCard ?: VodCatalogCardItem(
                id = up.id,
                imdbId = up.id.takeIf { it.startsWith("tt") }.orEmpty(),
                rawCatalogType = "upcoming",
                mediaType = MediaType.MOVIE,
                title = up.title,
                posterUrl = up.posterUrl,
                backdropUrl = up.backdropUrl,
                year = up.releaseDateDisplay,
                rating = badge,
                genre = up.genre,
                synopsis = up.synopsisEs
            )).copy(rating = badge)
        }
        when (filterMode) {
            1 -> recentReleases
            2 -> upcomingCards
            else -> (upcomingCards + recentReleases).distinctBy { it.effectiveId }
        }
    }

    LaunchScreenFocusRestoration(
        screenKey = screenKey,
        registry = focusRegistry,
        store = focusStore,
        verticalGridState = gridState,
        gridItemIndexResolver = { itemId, fallback ->
            val found = gridEntries.indexOfFirst { it.effectiveId == itemId }
            if (found >= 0) found else fallback
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = if (isTv) 2.dp else 6.dp),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) 32.dp else 38.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GlassFilterChip(
                label = "✨ Todos (${upcomingReleases.size + recentReleases.size})",
                selected = filterMode == 0,
                onClick = { filterMode = 0 }
            )
            GlassFilterChip(
                label = "⚡ Estrenos Recientes",
                selected = filterMode == 1,
                onClick = { filterMode = 1 }
            )
            GlassFilterChip(
                label = "⏳ Por Estrenar (Tráilers)",
                selected = filterMode == 2,
                onClick = { filterMode = 2 }
            )
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(
                if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
            contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 96.dp),
            modifier = Modifier.fillMaxSize().zuekoFocusRestorer().focusGroup()
        ) {
            itemsIndexed(gridEntries, key = { _, it -> "rel_up_grid_${filterMode}_${it.effectiveId}" }) { idx, card ->
                val upMatch = upcomingById[card.id]
                val badge = when {
                    card.rating.startsWith("Faltan") || card.rating == "¡Hoy!" -> card.rating
                    card.rating.isNotBlank() -> "★ ${card.rating}"
                    else -> card.year.takeIf { it.isNotBlank() }
                }
                TvAdaptiveCatalogPosterCard(
                    title = card.title,
                    previewItem = card,
                    posterUrl = card.posterUrl.ifBlank { card.backdropUrl },
                    badgeText = badge,
                    topStartBadgeText = if (upMatch != null) "TRÁILER" else card.year.take(4).takeIf { it.isNotBlank() },
                    mobileSubtitle = upMatch?.releaseDateDisplay ?: card.year.ifBlank { card.genre },
                    modifier = Modifier.bindFocusMemoryItem(
                        registry = focusRegistry,
                        store = focusStore,
                        screenKey = screenKey,
                        rowKey = gridKey,
                        itemId = card.effectiveId,
                        itemIndex = idx
                    ),
                    onClick = {
                        focusStore?.recordFocusedItem(screenKey, gridKey, card.effectiveId, idx)
                        if (upMatch != null) {
                            if (upMatch.vodCard != null) {
                                onOpenVodItem(upMatch.vodCard)
                            } else {
                                onWatchTrailer(upMatch.youtubeTrailerId, upMatch.title)
                            }
                        } else {
                            onOpenVodItem(card)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CinePosterActionCard(
    item: VodCatalogCardItem,
    medalNumber: Int?,
    isCarouselItem: Boolean = false,
    onClick: () -> Unit,
    onAddWeekly: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val badge = item.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
        ?: item.year.takeIf { it.isNotBlank() }
    TvAdaptiveCatalogPosterCard(
        title = item.title,
        previewItem = item,
        posterUrl = item.posterUrl.ifBlank { item.backdropUrl },
        badgeText = badge,
        medalNumber = medalNumber,
        topStartBadgeText = if (medalNumber == null) item.year.takeIf { it.isNotBlank() && item.rating.isNotBlank() }?.take(4) else null,
        mobileSubtitle = listOfNotNull(
            item.year.takeIf { it.isNotBlank() },
            if (onAddWeekly != null) "+ Lista Semanal" else null
        ).joinToString(" • ").ifBlank { item.mediaType.label },
        tvFixedWidth = if (isCarouselItem) TvVisualDensitySpec.TV_CAROUSEL_CARD_WIDTH_DP.dp else null,
        mobileFixedWidth = if (isCarouselItem) 132.dp else null,
        modifier = modifier,
        onClick = onClick
    )
}

