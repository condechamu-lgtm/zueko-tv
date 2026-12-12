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
                modifier = Modifier.weight(1f),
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
                        isTv = isTv,
                        onRefreshWeekly = onRefreshWeeklyCurated,
                        onOpenOrbitalRoulette = onOpenOrbitalRoulette,
                        onOpenVodItem = onOpenVodCatalogItem,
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
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(if (isTv) 4 else 2),
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 12.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 12.dp),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = if (isTv) 24.dp else 92.dp),
                            modifier = Modifier.fillMaxSize()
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
    isTv: Boolean,
    onRefreshWeekly: () -> Unit,
    onOpenOrbitalRoulette: () -> Unit,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onAddToWeeklyPlan: (VodCatalogCardItem) -> Unit
) {
    val weekTag = remember { CineCatalogCurator.currentIsoWeekTag() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 2.dp,
            bottom = if (isTv) 20.dp else 92.dp
        ),
        verticalArrangement = Arrangement.spacedBy(
            if (isTv) TvVisualDensitySpec.TV_CATEGORY_ROW_SPACING_DP.dp else 14.dp
        )
    ) {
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
                                else Modifier.padding(vertical = 1.dp)
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "⭐ Mi Plan de la Semana (${weeklyPlanItems.size})",
                            color = ZuekoSky,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isTv) TvVisualDensitySpec.TV_CATEGORY_TITLE_SP.sp else 15.sp,
                            lineHeight = if (isTv) 14.sp else 18.sp,
                            maxLines = 1
                        )
                        if (isTv) {
                            TvSlimInlineHeaderPill(
                                label = "↻ Semana $weekTag",
                                onClick = onRefreshWeekly
                            )
                        }
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = if (isTv) 0.dp else 2.dp)
                    ) {
                        items(weeklyPlanItems, key = { "wp_cine_${it.itemKey}" }) { plan ->
                            val tierLabel = runCatching { WeeklyPriorityTier.valueOf(plan.priorityTier).label }
                                .getOrDefault("Semana")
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
                            TvAdaptiveCatalogPosterCard(
                                title = plan.title,
                                posterUrl = plan.posterUrl.ifBlank { plan.backdropUrl },
                                badgeText = plan.rating.takeIf { it.isNotBlank() }?.let { "★ $it" } ?: plan.year.takeIf { it.isNotBlank() },
                                topStartBadgeText = tierLabel,
                                showNewEpisodeRibbon = plan.hasNewEpisodeBadge,
                                mobileSubtitle = tierLabel,
                                tvFixedWidth = TvVisualDensitySpec.TV_CAROUSEL_CARD_WIDTH_DP.dp,
                                mobileFixedWidth = 132.dp,
                                onClick = { onOpenVodItem(card) }
                            )
                        }
                    }
                }
            }
        }

        itemsIndexed(semanaRows, key = { _, row -> "semana_row_${row.rowId}" }) { idx, row ->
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
                            else Modifier.padding(vertical = 1.dp)
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = row.title,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (isTv) TvVisualDensitySpec.TV_CATEGORY_TITLE_SP.sp else 15.sp,
                        lineHeight = if (isTv) 14.sp else 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isTv && weeklyPlanItems.isEmpty() && idx == 0) {
                        TvSlimInlineHeaderPill(
                            label = "↻ Semana $weekTag",
                            onClick = onRefreshWeekly
                        )
                    }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = if (isTv) 0.dp else 2.dp)
                ) {
                    items(row.items, key = { "${row.rowId}_${it.effectiveId}" }) { item ->
                        CinePosterActionCard(
                            item = item,
                            medalNumber = null,
                            isCarouselItem = true,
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
    fallbackPool: List<VodCatalogCardItem>,
    isTv: Boolean,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onAddToWeeklyPlan: (VodCatalogCardItem) -> Unit
) {
    // 0 = Top del Año, 1 = Top del Mes, 2 = Ambos combinados
    var rankingTab by remember { mutableStateOf(0) }
    val activeRankedItems = remember(rankingTab, topYearMovies, topMonthMovies, fallbackPool) {
        val base = when (rankingTab) {
            0 -> (topYearMovies + fallbackPool).distinctBy { it.effectiveId }
            1 -> (topMonthMovies + fallbackPool).distinctBy { it.effectiveId }
            else -> (topYearMovies + topMonthMovies + fallbackPool).distinctBy { it.effectiveId }
        }
        base.take(42)
    }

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

        LazyVerticalGrid(
            columns = GridCells.Fixed(
                if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
            contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 92.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(activeRankedItems, key = { _, it -> "top_grid_${rankingTab}_${it.effectiveId}" }) { index, item ->
                CinePosterActionCard(
                    item = item,
                    medalNumber = index + 1,
                    isCarouselItem = false,
                    onClick = { onOpenVodItem(item) },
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = if (isTv) 2.dp else 6.dp),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
    ) {
        // Slim Single-Line Interactive Filter Bar (height = 34.dp on TV)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) TvVisualDensitySpec.TV_FILTER_BAR_HEIGHT_DP.dp else 38.dp),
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
            columns = GridCells.Fixed(
                if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
            contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 96.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(ranked, key = { _, item -> "ranked_${item.effectiveId}" }) { idx, item ->
                CinePosterActionCard(
                    item = item,
                    medalNumber = idx + 1,
                    isCarouselItem = false,
                    onClick = { onOpenVodItem(item) },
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

        LazyVerticalGrid(
            columns = GridCells.Fixed(
                if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
            contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 96.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(combinedCards, key = { "remake_grid_${it.first.effectiveId}" }) { (card, yearCompareBadge) ->
                TvAdaptiveCatalogPosterCard(
                    title = card.title,
                    previewItem = card,
                    posterUrl = card.posterUrl.ifBlank { card.backdropUrl },
                    badgeText = card.rating.takeIf { it.isNotBlank() }?.let { "★ $it" },
                    topStartBadgeText = yearCompareBadge.takeIf { it.isNotBlank() },
                    mobileSubtitle = yearCompareBadge.ifBlank { card.genre },
                    onClick = { onOpenVodItem(card) }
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
    // 0 = Todos (Estrenos + Por Estrenar), 1 = Estrenos Recientes, 2 = Por Estrenar
    var filterMode by remember { mutableStateOf(0) }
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
            columns = GridCells.Fixed(
                if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
            contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 96.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(gridEntries, key = { "rel_up_grid_${filterMode}_${it.effectiveId}" }) { card ->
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
                    onClick = {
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
    onAddWeekly: (() -> Unit)?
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
        onClick = onClick
    )
}

