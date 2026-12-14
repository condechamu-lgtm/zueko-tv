package com.zuekotv.app.ui.screens

import android.text.format.DateFormat
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.R
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.local.VodWatchlistEntity
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow
import com.zuekotv.app.data.model.WeatherConditionKind
import com.zuekotv.app.data.model.WeatherInfo
import com.zuekotv.app.data.stremio.VodCatalogAddonEngine
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.player.formatDurationMs
import com.zuekotv.app.ui.theme.LocalDynamicAccentColor
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.ui.viewmodel.AppDestination
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.zuekotv.app.data.model.HeroShowcaseItem
import com.zuekotv.app.data.model.SmartFolderKind
import com.zuekotv.app.data.model.SmartFolderSummary
import com.zuekotv.app.data.model.TodayForYouMood
import com.zuekotv.app.data.model.TodayForYouPick
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.navigation.LaunchScreenFocusRestoration
import com.zuekotv.app.ui.navigation.LocalNavigationFocusMemory
import com.zuekotv.app.ui.navigation.LocalScreenFocusRegistry
import com.zuekotv.app.ui.navigation.NavigationScreenKeys
import com.zuekotv.app.ui.navigation.RegisterRowListState
import com.zuekotv.app.ui.navigation.bindFocusMemoryItem
import com.zuekotv.app.ui.navigation.rememberPersistedLazyListState
import com.zuekotv.app.ui.navigation.rememberScreenFocusRegistry
import com.zuekotv.app.ui.navigation.zuekoFocusRestorer
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    cineOnlyMode: Boolean,
    smartSearchReady: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchResults: List<MediaItemEntity>,
    vodCatalogSearchResults: List<VodCatalogCardItem>,
    aiSemanticResults: List<VodCatalogCardItem>,
    isAiSearching: Boolean,
    onAskAiSemanticSearch: () -> Unit,
    onStartVoiceDictation: () -> Unit,
    heroItems: List<HeroShowcaseItem>,
    forYouTodayItems: List<VodCatalogCardItem>,
    todayForYouMood: TodayForYouMood = TodayForYouMood.AUTO,
    todayForYouPicks: List<TodayForYouPick> = emptyList(),
    isLoadingTodayForYou: Boolean = false,
    onSelectTodayForYouMood: (TodayForYouMood) -> Unit = {},
    onRefreshTodayForYou: () -> Unit = {},
    onOpenTodayForYouPick: (TodayForYouPick) -> Unit = {},
    smartFolders: List<SmartFolderSummary>,
    onPlayHero: (HeroShowcaseItem) -> Unit,
    onHeroDetailOrAi: (HeroShowcaseItem) -> Unit,
    onOpenSmartFolder: (SmartFolderKind) -> Unit,
    catalogAddons: List<VodAddonEntity>,
    homeAddonRows: List<VodCatalogRow>,
    extraOrbitCatalogRows: List<VodCatalogRow> = emptyList(),
    onOpenAddonHub: (VodAddonEntity) -> Unit,
    homeCatalogSlots: List<com.zuekotv.app.data.model.HomeCatalogSlot> = emptyList(),
    homeCatalogRowStates: Map<String, com.zuekotv.app.data.model.HomeCatalogRowState> = emptyMap(),
    onRequestHomeCatalogRow: (String) -> Unit = {},
    onReleaseHomeCatalogRow: (String) -> Unit = {},
    onOpenHomeCatalogSeeAll: (String) -> Unit = {},
    continueWatching: List<WatchProgressEntity>,
    vodWatchlist: List<VodWatchlistEntity>,
    weeklyPlanItems: List<com.zuekotv.app.data.local.WeeklyPlanItemEntity> = emptyList(),
    favorites: List<MediaItemEntity>,
    liveCount: Int,
    movieCount: Int,
    seriesCount: Int,
    sourceCount: Int,
    weatherInfo: WeatherInfo?,
    onNavigate: (AppDestination) -> Unit,
    onPlayItem: (MediaItemEntity) -> Unit,
    onOpenDetail: (MediaItemEntity) -> Unit,
    onOpenVodCatalogItem: (VodCatalogCardItem) -> Unit,
    onResumeProgress: (WatchProgressEntity) -> Unit,
    onRemoveProgress: (String) -> Unit,
    onOpenQrMagic: () -> Unit,
    onOpenWhatToWatchAi: () -> Unit,
    onOpenOrbitalRoulette: () -> Unit = onOpenWhatToWatchAi,
    onOpenAddM3uDialog: () -> Unit = { onNavigate(AppDestination.SOURCES) },
    onLoadDemoCatalog: () -> Unit,
    visualStyleMode: com.zuekotv.app.data.model.HomeVisualStyleMode =
        com.zuekotv.app.data.model.HomeVisualStyleMode.HYBRID_ORBIT_WAVES,
    onSelectVisualStyleMode: (com.zuekotv.app.data.model.HomeVisualStyleMode) -> Unit = {},
    onPlayVodBestUrlAi: (VodCatalogCardItem) -> Unit = { onOpenVodCatalogItem(it) },
    onToggleVodMyList: (VodCatalogCardItem) -> Unit = {}
) {
    val isTv = LocalIsTvDevice.current
    val dynAccent = LocalDynamicAccentColor.current
    val headerSubtitle = "Cine • Series • Stremio PRO"
    val pureHeroItems = remember(heroItems) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioHeroItems(heroItems)
    }
    val pureForYouTodayItems = remember(forYouTodayItems) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(forYouTodayItems)
    }
    val pureTodayPicks = remember(todayForYouPicks) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioTodayPicks(todayForYouPicks)
    }
    val pureVodSearch = remember(vodCatalogSearchResults) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(vodCatalogSearchResults)
    }
    val pureAiSearch = remember(aiSemanticResults) {
        com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(aiSemanticResults)
    }
    val showOrbitSection = visualStyleMode != com.zuekotv.app.data.model.HomeVisualStyleMode.WAVES_ONLY
    val showWaveRows = visualStyleMode != com.zuekotv.app.data.model.HomeVisualStyleMode.ORBIT_ONLY

    // Pre-warm initial Stremio addon catalog slots so the orbit immediately spans custom addon titles too
    LaunchedEffect(showOrbitSection, homeCatalogSlots.size) {
        if (showOrbitSection && homeCatalogSlots.isNotEmpty()) {
            homeCatalogSlots.take(3).forEach { slot ->
                onRequestHomeCatalogRow(slot.key)
            }
        }
    }

    // v1.4.3 True Infinite Orbit: feed the ENTIRE loaded Stremio catalog (50–250+ titles, ZERO .take caps!)
    val orbitalPlanetCandidates = remember(
        pureHeroItems,
        pureForYouTodayItems,
        homeAddonRows,
        homeCatalogRowStates,
        extraOrbitCatalogRows
    ) {
        com.zuekotv.app.ui.components.OrbitalCarouselMath.buildFullCatalogOrbitPool(
            pureHeroItems.mapNotNull { it.vodCard },
            pureForYouTodayItems,
            homeAddonRows.flatMap { it.items },
            homeCatalogRowStates.values.flatMap { it.items },
            extraOrbitCatalogRows.flatMap { it.items }
        )
    }
    val focusStore = LocalNavigationFocusMemory.current
    val screenKey = NavigationScreenKeys.HOME
    val focusRegistry = rememberScreenFocusRegistry(screenKey)
    val mainListState = rememberPersistedLazyListState("home_v_main", focusStore)
    val topMoodsListState = rememberPersistedLazyListState("home_h_top_moods", focusStore)

    var focusedStremioCard by remember {
        val lastId = focusStore?.getLastFocus(screenKey)?.itemId.orEmpty()
        val matched = if (lastId.isNotBlank()) {
            orbitalPlanetCandidates.firstOrNull { it.effectiveId == lastId }
        } else null
        mutableStateOf<VodCatalogCardItem?>(matched ?: orbitalPlanetCandidates.firstOrNull())
    }
    LaunchedEffect(orbitalPlanetCandidates.firstOrNull()?.effectiveId) {
        if (focusedStremioCard == null && orbitalPlanetCandidates.isNotEmpty()) {
            val lastId = focusStore?.getLastFocus(screenKey)?.itemId.orEmpty()
            focusedStremioCard = orbitalPlanetCandidates.firstOrNull { it.effectiveId == lastId }
                ?: orbitalPlanetCandidates.first()
        }
    }
    val totalMyListCount = vodWatchlist.size
    val initialHomeFocus = remember { FocusRequester() }
    var globalSearchTab by remember {
        val savedName = focusStore?.getStringState(
            "home_global_search_tab",
            com.zuekotv.app.data.model.GlobalSearchSourceTab.STREMIO_CINE_SERIES.name
        ).orEmpty()
        val parsed = com.zuekotv.app.data.model.GlobalSearchSourceTab.entries.firstOrNull { it.name == savedName }
            ?: com.zuekotv.app.data.model.GlobalSearchSourceTab.STREMIO_CINE_SERIES
        mutableStateOf(parsed)
    }
    LaunchedEffect(globalSearchTab) {
        focusStore?.setStringState("home_global_search_tab", globalSearchTab.name)
    }

    var selectedHeroIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(pureHeroItems.size, isTv) {
        if (!isTv && pureHeroItems.size > 1) {
            while (true) {
                delay(11_000L)
                selectedHeroIndex = (selectedHeroIndex + 1) % pureHeroItems.size
            }
        }
    }

    val timeOfDaySubtitle = remember {
        val cal = Calendar.getInstance()
        val hr = cal.get(Calendar.HOUR_OF_DAY)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val weekend = dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
        val slot = when {
            hr in 6..11 -> "esta mañana"
            hr in 12..18 -> "esta tarde"
            hr in 19..23 -> "esta noche"
            else -> "esta trasnoche"
        }
        "5 títulos de Stremio sugeridos para $slot${if (weekend) " de fin de semana" else ""} cruzando tu ADN Cinéfilo"
    }

    var tvSearchExpanded by remember {
        mutableStateOf(focusStore?.getBooleanState("home_tv_search_expanded", false) ?: false)
    }
    LaunchedEffect(tvSearchExpanded) {
        focusStore?.setBooleanState("home_tv_search_expanded", tvSearchExpanded)
    }

    val orderedHomeRowKeys = remember(
        searchQuery,
        focusedStremioCard != null,
        orbitalPlanetCandidates.isNotEmpty(),
        showOrbitSection,
        isTv,
        tvSearchExpanded,
        globalSearchTab,
        cineOnlyMode,
        isAiSearching,
        pureAiSearch.isNotEmpty(),
        pureVodSearch.isNotEmpty(),
        searchResults.size,
        sourceCount,
        liveCount,
        movieCount,
        seriesCount,
        continueWatching.isNotEmpty(),
        catalogAddons.isNotEmpty(),
        pureTodayPicks.isNotEmpty(),
        isLoadingTodayForYou,
        weeklyPlanItems.isNotEmpty(),
        showWaveRows,
        pureForYouTodayItems.isNotEmpty(),
        totalMyListCount,
        homeCatalogSlots
    ) {
        buildList {
            add("home_header")
            if (searchQuery.trim().length < 2 && (focusedStremioCard != null || orbitalPlanetCandidates.isNotEmpty())) {
                add("home_dynamic_stremio_hero")
            }
            if (showOrbitSection && orbitalPlanetCandidates.isNotEmpty() && searchQuery.trim().length < 2) {
                add("home_infinite_orbital_planets")
            }
            if (!isTv || tvSearchExpanded || searchQuery.isNotBlank()) {
                add("home_search_bar")
            }
            if (searchQuery.trim().length >= 2) {
                val filteredM3uCount = if (cineOnlyMode) {
                    searchResults.count { it.mediaType != MediaType.LIVE }
                } else {
                    searchResults.size
                }
                add("home_search_tabs_bar")
                if (globalSearchTab == com.zuekotv.app.data.model.GlobalSearchSourceTab.STREMIO_CINE_SERIES || cineOnlyMode) {
                    if (isAiSearching) add("home_ai_searching")
                    else if (pureAiSearch.isNotEmpty()) add("home_ai_results_section")
                    if (pureVodSearch.isEmpty() && pureAiSearch.isEmpty() && !isAiSearching) add("home_search_stremio_empty")
                    else if (pureVodSearch.isNotEmpty()) add("home_search_vod_row")
                } else {
                    if (filteredM3uCount == 0) add("home_search_m3u_empty")
                    else add("home_search_m3u_row")
                }
            }
            if (sourceCount == 0 && liveCount == 0 && movieCount == 0 && seriesCount == 0 && continueWatching.isEmpty() && catalogAddons.isEmpty()) {
                add("home_onboarding")
            }
            if (continueWatching.isNotEmpty()) {
                add("home_continue_section")
            }
            if (searchQuery.trim().length < 2 && (pureTodayPicks.isNotEmpty() || isLoadingTodayForYou)) {
                add("home_what_to_watch_today_section")
            }
            if (weeklyPlanItems.isNotEmpty() && searchQuery.trim().length < 2) {
                add("home_weekly_plan_section")
            }
            if (showWaveRows && pureForYouTodayItems.isNotEmpty() && searchQuery.trim().length < 2) {
                add("home_for_you_today_section")
            }
            if (showWaveRows && totalMyListCount > 0) {
                add("home_mylist_section")
            }
            if (showWaveRows && homeCatalogSlots.isNotEmpty()) {
                homeCatalogSlots.forEach { slot -> add("home_row_${slot.key}") }
            }
            if (catalogAddons.isNotEmpty()) {
                add("home_addons_hub_section")
            }
            add("home_quick_access_section")
        }
    }

    LaunchScreenFocusRestoration(
        screenKey = screenKey,
        registry = focusRegistry,
        store = focusStore,
        verticalListState = mainListState,
        verticalRowIndexResolver = { rKey -> orderedHomeRowKeys.indexOf(rKey) }
    )

    CompositionLocalProvider(LocalScreenFocusRegistry provides focusRegistry) {
    LazyColumn(
        state = mainListState,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .zuekoFocusRestorer()
            .focusGroup(),
        contentPadding = PaddingValues(
            start = if (isTv) 18.dp else 14.dp,
            end = if (isTv) 24.dp else 14.dp,
            top = if (isTv) TvVisualDensitySpec.TV_FILTER_BAR_VERTICAL_PAD_DP.dp else 10.dp,
            bottom = if (isTv) 24.dp else 94.dp
        ),
        verticalArrangement = Arrangement.spacedBy(
            if (isTv) TvVisualDensitySpec.TV_CATEGORY_ROW_SPACING_DP.dp else 16.dp
        )
    ) {
        // 1. Single-Line Filter, Visual Style Mode Selector (🪐 Híbrido / 🌌 Órbita / 🌊 Ondas) & Quick-Actions Strip
        item(key = "home_header", contentType = "home_action_bar") {
            if (isTv) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(TvVisualDensitySpec.TV_FILTER_BAR_HEIGHT_DP.dp)
                        .focusGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    com.zuekotv.app.ui.components.VisualStyleModeSelectorStrip(
                        activeMode = visualStyleMode,
                        onSelectMode = onSelectVisualStyleMode
                    )

                    LazyRow(
                        state = topMoodsListState,
                        modifier = Modifier
                            .weight(1f)
                            .zuekoFocusRestorer()
                            .focusGroup(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(
                            items = TodayForYouMood.entries,
                            key = { "tv_top_mood_${it.name}" },
                            contentType = { "tv_top_mood_chip" }
                        ) { mood ->
                            val chipLabel = if (mood == TodayForYouMood.AUTO) "✨ Hoy: ${mood.label}" else mood.label
                            GlassFilterChip(
                                label = chipLabel,
                                selected = todayForYouMood == mood,
                                onClick = { onSelectTodayForYouMood(mood) },
                                modifier = if (mood == TodayForYouMood.AUTO) {
                                    Modifier.focusRequester(initialHomeFocus)
                                } else {
                                    Modifier
                                }
                            )
                        }
                        item(key = "tv_top_refresh_today") {
                            GlassFilterChip(
                                label = if (isLoadingTodayForYou) "⏳ IA..." else "🔄 Otras",
                                selected = false,
                                onClick = onRefreshTodayForYou
                            )
                        }
                    }

                    GlassFilterChip(
                        label = "🪐 Ruleta IA",
                        selected = false,
                        onClick = onOpenOrbitalRoulette
                    )
                    if (!cineOnlyMode) {
                        GlassFilterChip(
                            label = "📡 Listas M3U",
                            selected = false,
                            onClick = { onNavigate(AppDestination.LIVE_TV) }
                        )
                    }
                    GlassFilterChip(
                        label = "📱 QR",
                        selected = false,
                        onClick = onOpenQrMagic
                    )
                    GlassIconButton(
                        icon = Icons.Default.Search,
                        contentDescription = "Teclado de búsqueda",
                        tint = if (tvSearchExpanded || searchQuery.isNotBlank()) ZuekoEmerald else ZuekoSky,
                        buttonSize = 28.dp,
                        iconSize = 14.dp,
                        onClick = {
                            tvSearchExpanded = !tvSearchExpanded
                            if (!tvSearchExpanded && searchQuery.isNotBlank()) onSearchQueryChange("")
                        }
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusGroup(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = headerSubtitle,
                            fontSize = 12.5.sp,
                            color = dynAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        com.zuekotv.app.ui.components.VisualStyleModeSelectorStrip(
                            activeMode = visualStyleMode,
                            onSelectMode = onSelectVisualStyleMode
                        )
                    }

                    val btnPad = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GlassButton(
                            text = "✨ ¿Qué ver hoy? (IA)",
                            icon = ZuekoIcons.Sparkles,
                            accent = true,
                            contentPadding = btnPad,
                            onClick = onRefreshTodayForYou,
                            modifier = Modifier.focusRequester(initialHomeFocus)
                        )
                        GlassButton(
                            text = "Ruleta Orbital IA",
                            icon = ZuekoIcons.SaturnOrb,
                            contentPadding = btnPad,
                            onClick = onOpenOrbitalRoulette
                        )
                        GlassButton(
                            text = "Listas M3U",
                            icon = ZuekoIcons.Playlists,
                            contentPadding = btnPad,
                            onClick = { onNavigate(AppDestination.LIVE_TV) }
                        )
                        GlassButton(
                            text = "QR Celular",
                            icon = ZuekoIcons.QrCode,
                            contentPadding = btnPad,
                            onClick = onOpenQrMagic
                        )
                    }
                }
            }
        }

        // 2A. Dynamic Stremio Hero Banner (Fixed 140.dp TV height, updates live on D-Pad focus without layout shift)
        if (searchQuery.trim().length < 2 && (focusedStremioCard != null || orbitalPlanetCandidates.isNotEmpty())) {
            item(key = "home_dynamic_stremio_hero", contentType = "dynamic_hero") {
                val activeCard = focusedStremioCard ?: orbitalPlanetCandidates.firstOrNull()
                val inMyList = remember(activeCard?.effectiveId, vodWatchlist) {
                    val k = activeCard?.imdbId?.ifBlank { activeCard.effectiveId }.orEmpty()
                    k.isNotBlank() && vodWatchlist.any { it.imdbId == k }
                }
                com.zuekotv.app.ui.components.DynamicStremioHeroBanner(
                    focusedCard = activeCard,
                    isInWatchlist = inMyList,
                    onPlayNow = { onOpenVodCatalogItem(it) },
                    onPlayBestUrlAi = { onPlayVodBestUrlAi(it) },
                    onToggleMyList = { onToggleVodMyList(it) }
                )
            }
        }

        // 2B. Image 1 — Infinite 3D Orbital Planet Carousel (fixed height, rotates over all 50-250+ catalog items)
        if (showOrbitSection && orbitalPlanetCandidates.isNotEmpty() && searchQuery.trim().length < 2) {
            item(key = "home_infinite_orbital_planets", contentType = "orbital_carousel") {
                val fixedOrbitHeight = if (visualStyleMode == com.zuekotv.app.data.model.HomeVisualStyleMode.ORBIT_ONLY) {
                    276.dp
                } else {
                    218.dp
                }
                com.zuekotv.app.ui.components.InfiniteOrbitalPlanetCarousel(
                    items = orbitalPlanetCandidates,
                    onFocusedItemChanged = { focusedStremioCard = it },
                    onOpenItem = { onOpenVodCatalogItem(it) },
                    carouselHeight = fixedOrbitHeight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(fixedOrbitHeight)
                )
            }
        }

        // 3. Global Search Bar with Strict Two-Tab Split (Stremio Cine/Series vs. Listas M3U)
        if (!isTv || tvSearchExpanded || searchQuery.isNotBlank()) {
            item(key = "home_search_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassPanel(shape = RoundedCornerShape(16.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    "Buscar en Stremio Cine/Series o en Listas M3U...",
                                    color = ZuekoTextMuted,
                                    fontSize = 13.sp
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = dynAccent)
                            },
                            trailingIcon = {
                                Row(
                                    modifier = Modifier.padding(end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    GlassIconButton(
                                        icon = ZuekoIcons.Microphone,
                                        contentDescription = "Dictar búsqueda por voz",
                                        tint = dynAccent,
                                        buttonSize = 30.dp,
                                        iconSize = 15.dp,
                                        onClick = onStartVoiceDictation
                                    )
                                    if (searchQuery.isNotEmpty()) {
                                        GlassIconButton(
                                            icon = Icons.Default.Close,
                                            contentDescription = "Limpiar",
                                            buttonSize = 30.dp,
                                            iconSize = 15.dp,
                                            onClick = { onSearchQueryChange("") }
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

                    if (smartSearchReady && searchQuery.trim().length >= 3) {
                        GlassButton(
                            text = if (isAiSearching) "Consultando IA..." else "Preguntar a IA sobre \"$searchQuery\"",
                            icon = ZuekoIcons.Sparkles,
                            accent = true,
                            enabled = !isAiSearching,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            onClick = onAskAiSemanticSearch
                        )
                    }
                }
            }
        }

        // 3B. Global Search Results Strictly Divided into Two Separate Tabs: Stremio Cine/Series | Listas M3U
        if (searchQuery.trim().length >= 2) {
            val filteredM3u = if (cineOnlyMode) {
                searchResults.filter { it.mediaType != MediaType.LIVE }
            } else {
                searchResults
            }
            val stremioTotal = pureVodSearch.size + pureAiSearch.size
            val m3uTotal = filteredM3u.size

            item(key = "home_search_tabs_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassFilterChip(
                        label = "🎬 Stremio Cine/Series ($stremioTotal)",
                        selected = globalSearchTab == com.zuekotv.app.data.model.GlobalSearchSourceTab.STREMIO_CINE_SERIES,
                        onClick = {
                            globalSearchTab = com.zuekotv.app.data.model.GlobalSearchSourceTab.STREMIO_CINE_SERIES
                        }
                    )
                    if (!cineOnlyMode) {
                        GlassFilterChip(
                            label = "📡 Listas M3U ($m3uTotal)",
                            selected = globalSearchTab == com.zuekotv.app.data.model.GlobalSearchSourceTab.M3U_LISTS,
                            onClick = {
                                globalSearchTab = com.zuekotv.app.data.model.GlobalSearchSourceTab.M3U_LISTS
                            }
                        )
                    }
                }
            }

            if (globalSearchTab == com.zuekotv.app.data.model.GlobalSearchSourceTab.STREMIO_CINE_SERIES || cineOnlyMode) {
                if (isAiSearching) {
                    item(key = "home_ai_searching") {
                        GlassPanel(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                com.zuekotv.app.ui.components.SaturnOrbitLoader(size = 24.dp, primaryColor = dynAccent)
                                Text(
                                    text = "Buscando títulos exactos con IA en catálogos Stremio...",
                                    color = Color.White,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                } else if (pureAiSearch.isNotEmpty()) {
                    item(key = "home_ai_results_section") {
                        val aiRowKey = "home_ai_results_section"
                        val aiRowState = rememberPersistedLazyListState("home_h_search_ai", focusStore)
                        RegisterRowListState(focusRegistry, aiRowKey, aiRowState)
                        Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 3.dp else 8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(vertical = 1.dp)
                            ) {
                                Icon(ZuekoIcons.Sparkles, contentDescription = null, tint = dynAccent, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "Sugerencias inteligentes IA · Stremio (${pureAiSearch.size})",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (isTv) 13.sp else 16.sp,
                                    color = Color.White
                                )
                            }
                            LazyRow(
                                state = aiRowState,
                                horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                modifier = Modifier.zuekoFocusRestorer().focusGroup()
                            ) {
                                itemsIndexed(pureAiSearch, key = { _, it -> "ai_${it.mediaType}_${it.primaryMetaId}" }) { idx, card ->
                                    CompactVodCatalogCard(
                                        card = card,
                                        isTv = isTv,
                                        modifier = Modifier.bindFocusMemoryItem(
                                            registry = focusRegistry,
                                            store = focusStore,
                                            screenKey = screenKey,
                                            rowKey = aiRowKey,
                                            itemId = card.effectiveId,
                                            itemIndex = idx
                                        ),
                                        onClick = {
                                            focusStore?.recordFocusedItem(screenKey, aiRowKey, card.effectiveId, idx)
                                            onOpenVodCatalogItem(card)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (pureVodSearch.isEmpty() && pureAiSearch.isEmpty() && !isAiSearching) {
                    item(key = "home_search_stremio_empty") {
                        GlassPanel(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Sin resultados en Stremio Cine/Series para \"$searchQuery\". Cambia a la pestaña 'Listas M3U' o pulsa 'Preguntar a IA'.",
                                color = ZuekoTextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else if (pureVodSearch.isNotEmpty()) {
                    item(key = "home_search_vod_row") {
                        val vodSearchRowKey = "home_search_vod_row"
                        val vodSearchState = rememberPersistedLazyListState("home_h_search_vod", focusStore)
                        RegisterRowListState(focusRegistry, vodSearchRowKey, vodSearchState)
                        LazyRow(
                            state = vodSearchState,
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            modifier = Modifier.zuekoFocusRestorer().focusGroup()
                        ) {
                            itemsIndexed(pureVodSearch, key = { _, it -> "cat_${it.mediaType}_${it.primaryMetaId}" }) { idx, card ->
                                CompactVodCatalogCard(
                                    card = card,
                                    isTv = isTv,
                                    modifier = Modifier.bindFocusMemoryItem(
                                        registry = focusRegistry,
                                        store = focusStore,
                                        screenKey = screenKey,
                                        rowKey = vodSearchRowKey,
                                        itemId = card.effectiveId,
                                        itemIndex = idx
                                    ),
                                    onClick = {
                                        focusStore?.recordFocusedItem(screenKey, vodSearchRowKey, card.effectiveId, idx)
                                        onOpenVodCatalogItem(card)
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                if (filteredM3u.isEmpty()) {
                    item(key = "home_search_m3u_empty") {
                        GlassPanel(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Sin coincidencias en tus Listas M3U para \"$searchQuery\".",
                                color = ZuekoTextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    item(key = "home_search_m3u_row") {
                        val m3uSearchRowKey = "home_search_m3u_row"
                        val m3uSearchState = rememberPersistedLazyListState("home_h_search_m3u", focusStore)
                        RegisterRowListState(focusRegistry, m3uSearchRowKey, m3uSearchState)
                        LazyRow(
                            state = m3uSearchState,
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            modifier = Modifier.zuekoFocusRestorer().focusGroup()
                        ) {
                            itemsIndexed(filteredM3u, key = { _, it -> it.streamKey }) { idx, item ->
                                CompactMediaCard(
                                    item = item,
                                    isTv = isTv,
                                    modifier = Modifier.bindFocusMemoryItem(
                                        registry = focusRegistry,
                                        store = focusStore,
                                        screenKey = screenKey,
                                        rowKey = m3uSearchRowKey,
                                        itemId = item.streamKey,
                                        itemIndex = idx
                                    ),
                                    onClick = {
                                        focusStore?.recordFocusedItem(screenKey, m3uSearchRowKey, item.streamKey, idx)
                                        if (item.streamUrl.isBlank()) onOpenDetail(item) else onPlayItem(item)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Empty State Onboarding if no playlists or add-ons added yet
        if (sourceCount == 0 && liveCount == 0 && movieCount == 0 && seriesCount == 0 && continueWatching.isEmpty() && catalogAddons.isEmpty()) {
            item(key = "home_onboarding") {
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    extraOpacityBoost = 0.10f
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "¡Bienvenido a ZUEKO TV Cyber-Orbital!",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Explora estrenos, organiza tus canales en Carpetas Holográficas 3D, conecta complementos en Ajustes o envía tus listas M3U con 'QR Celular'.",
                            color = ZuekoTextSecondary,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassButton(
                                text = "Cine & Rankings PRO",
                                icon = ZuekoIcons.CompassExplore,
                                accent = true,
                                onClick = { onNavigate(AppDestination.CINE_PRO) }
                            )
                            GlassButton(
                                text = "Añadir Lista M3U",
                                icon = ZuekoIcons.Playlists,
                                onClick = onOpenAddM3uDialog
                            )
                            GlassButton(
                                text = "QR Celular",
                                icon = ZuekoIcons.QrCode,
                                onClick = onOpenQrMagic
                            )
                            if (!cineOnlyMode) {
                                GlassButton(
                                    text = "Cargar Canales Abiertos Demo",
                                    icon = Icons.Default.PlayArrow,
                                    onClick = onLoadDemoCatalog
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. "Continuar viendo" (Fixed 144.dp row height on TV for zero scroll jitter)
        if (continueWatching.isNotEmpty()) {
            item(key = "home_continue_section", contentType = "continue_row") {
                val continueRowKey = "home_continue_section"
                val continueRowState = rememberPersistedLazyListState("home_h_continue", focusStore)
                RegisterRowListState(focusRegistry, continueRowKey, continueRowState)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isTv) Modifier.height(144.dp) else Modifier),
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
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Continuar viendo",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isTv) TvVisualDensitySpec.TV_CATEGORY_TITLE_SP.sp else 17.sp,
                            lineHeight = if (isTv) 14.sp else 20.sp,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    LazyRow(
                        state = continueRowState,
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = if (isTv) 0.dp else 2.dp),
                        modifier = Modifier.zuekoFocusRestorer().focusGroup()
                    ) {
                        itemsIndexed(
                            items = continueWatching,
                            key = { _, it -> it.streamKey },
                            contentType = { _, _ -> "continue_card" }
                        ) { idx, wp ->
                            ContinueWatchingCard(
                                wp = wp,
                                isTv = isTv,
                                modifier = Modifier.bindFocusMemoryItem(
                                    registry = focusRegistry,
                                    store = focusStore,
                                    screenKey = screenKey,
                                    rowKey = continueRowKey,
                                    itemId = wp.streamKey,
                                    itemIndex = idx
                                ),
                                onResume = {
                                    focusStore?.recordFocusedItem(screenKey, continueRowKey, wp.streamKey, idx)
                                    onResumeProgress(wp)
                                },
                                onDismiss = { onRemoveProgress(wp.streamKey) }
                            )
                        }
                    }
                }
            }
        }

        // 5-TODAY. Sección Dedicada "✨ ¿Qué ver hoy? (IA)" (Pinned 144.dp total height on TV across loading & populated states)
        if (searchQuery.trim().length < 2 && (pureTodayPicks.isNotEmpty() || isLoadingTodayForYou)) {
            item(key = "home_what_to_watch_today_section", contentType = "today_ai_section") {
                val todayRowKey = "home_what_to_watch_today_section"
                val todayRowState = rememberPersistedLazyListState("home_h_today_ai", focusStore)
                RegisterRowListState(focusRegistry, todayRowKey, todayRowState)
                if (isTv) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp),
                        verticalArrangement = Arrangement.spacedBy(TvVisualDensitySpec.TV_CATEGORY_HEADER_GAP_DP.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(TvVisualDensitySpec.TV_CATEGORY_HEADER_HEIGHT_DP.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = ZuekoIcons.SaturnOrb,
                                    contentDescription = null,
                                    tint = ZuekoSky,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "✨ ¿Qué ver hoy? (IA) · ${todayForYouMood.label}",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = TvVisualDensitySpec.TV_CATEGORY_TITLE_SP.sp,
                                    lineHeight = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isLoadingTodayForYou) {
                                    com.zuekotv.app.ui.components.SaturnOrbitLoader(size = 15.dp)
                                }
                            }

                            TvSlimInlineHeaderPill(
                                label = "🔄 Otras opciones",
                                onClick = onRefreshTodayForYou
                            )
                        }

                        if (pureTodayPicks.isNotEmpty()) {
                            LazyRow(
                                state = todayRowState,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(123.dp)
                                    .zuekoFocusRestorer()
                                    .focusGroup()
                            ) {
                                itemsIndexed(
                                    items = pureTodayPicks,
                                    key = { _, it -> "today_pick_${it.key}" },
                                    contentType = { _, _ -> "today_pick_card" }
                                ) { idx, pick ->
                                    TvAdaptiveCatalogPosterCard(
                                        title = pick.title,
                                        posterUrl = pick.posterUrl.ifBlank { pick.backdropUrl },
                                        topStartBadgeText = pick.sourceBadge,
                                        badgeText = pick.rating.takeIf { it.isNotBlank() }?.let { "★ $it" },
                                        bottomScrimText = pick.reasonTodayEs,
                                        tvFixedWidth = 112.dp,
                                        modifier = Modifier.bindFocusMemoryItem(
                                            registry = focusRegistry,
                                            store = focusStore,
                                            screenKey = screenKey,
                                            rowKey = todayRowKey,
                                            itemId = pick.key,
                                            itemIndex = idx
                                        ),
                                        onClick = {
                                            focusStore?.recordFocusedItem(screenKey, todayRowKey, pick.key, idx)
                                            onOpenTodayForYouPick(pick)
                                        }
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(123.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "Analizando catálogo Stremio para hoy...",
                                    color = ZuekoTextSecondary,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }
                    }
                } else {
                    GlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        borderAlpha = 0.50f,
                        extraOpacityBoost = 0.14f
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = ZuekoIcons.SaturnOrb,
                                            contentDescription = null,
                                            tint = ZuekoSky,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "✨ ¿Qué ver hoy? (IA)",
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp
                                        )
                                        if (isLoadingTodayForYou) {
                                            com.zuekotv.app.ui.components.SaturnOrbitLoader(size = 18.dp)
                                        }
                                    }
                                    Text(
                                        text = timeOfDaySubtitle,
                                        color = ZuekoTextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(Modifier.width(8.dp))

                                GlassButton(
                                    text = "🔄 Otras opciones",
                                    icon = Icons.Default.Refresh,
                                    accent = true,
                                    enabled = !isLoadingTodayForYou,
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                                    onClick = onRefreshTodayForYou
                                )
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.focusGroup()
                            ) {
                                items(
                                    items = TodayForYouMood.entries,
                                    key = { "today_mood_${it.name}" },
                                    contentType = { "today_mood_chip" }
                                ) { mood ->
                                    GlassFilterChip(
                                        label = mood.label,
                                        selected = todayForYouMood == mood,
                                        onClick = { onSelectTodayForYouMood(mood) }
                                    )
                                }
                            }

                            if (pureTodayPicks.isNotEmpty()) {
                                LazyRow(
                                    state = todayRowState,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                                    modifier = Modifier.zuekoFocusRestorer().focusGroup()
                                ) {
                                    itemsIndexed(
                                        items = pureTodayPicks,
                                        key = { _, it -> "today_pick_${it.key}" },
                                        contentType = { _, _ -> "today_pick_card" }
                                    ) { idx, pick ->
                                        GlassFocusableCard(
                                            onClick = {
                                                focusStore?.recordFocusedItem(screenKey, todayRowKey, pick.key, idx)
                                                onOpenTodayForYouPick(pick)
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            focusScale = 1.05f,
                                            modifier = Modifier
                                                .bindFocusMemoryItem(
                                                    registry = focusRegistry,
                                                    store = focusStore,
                                                    screenKey = screenKey,
                                                    rowKey = todayRowKey,
                                                    itemId = pick.key,
                                                    itemIndex = idx
                                                )
                                                .width(236.dp)
                                        ) { isFocused ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(9.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                MediaArtwork(
                                                    imageUrl = pick.posterUrl.ifBlank { pick.backdropUrl },
                                                    title = pick.title,
                                                    maxWidthPx = 180,
                                                    maxHeightPx = 270,
                                                    modifier = Modifier
                                                        .width(72.dp)
                                                        .height(106.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                )

                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Text(
                                                            text = pick.sourceBadge,
                                                            color = ZuekoViolet,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            maxLines = 1
                                                        )
                                                        if (pick.rating.isNotBlank()) {
                                                            Text(
                                                                text = "★ ${pick.rating}",
                                                                color = ZuekoAmber,
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }

                                                    Text(
                                                        text = pick.title,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 13.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )

                                                    Text(
                                                        text = pick.reasonTodayEs,
                                                        color = if (isFocused) Color.White else ZuekoSky,
                                                        fontSize = 10.5.sp,
                                                        lineHeight = 14.sp,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )

                                                    Text(
                                                        text = "OK → ⚡ Mejor URL TV (IA)",
                                                        color = ZuekoEmerald,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 9.5.sp,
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
                }
            }
        }

        // 5A. "Mi Plan de la Semana" (Fixed 144.dp TV row height)
        if (weeklyPlanItems.isNotEmpty() && searchQuery.trim().length < 2) {
            item(key = "home_weekly_plan_section", contentType = "weekly_plan_row") {
                val weeklyRowKey = "home_weekly_plan_section"
                val weeklyRowState = rememberPersistedLazyListState("home_h_weekly_plan", focusStore)
                RegisterRowListState(focusRegistry, weeklyRowKey, weeklyRowState)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isTv) Modifier.height(144.dp) else Modifier),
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = ZuekoIcons.SaturnOrb,
                                contentDescription = null,
                                tint = ZuekoEmerald,
                                modifier = Modifier.size(if (isTv) 14.dp else 18.dp)
                            )
                            Text(
                                text = "Mi Plan de la Semana (${weeklyPlanItems.size})",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isTv) TvVisualDensitySpec.TV_CATEGORY_TITLE_SP.sp else 17.sp,
                                lineHeight = if (isTv) 14.sp else 20.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                        if (isTv) {
                            TvSlimInlineHeaderPill(
                                label = "Gestionar Plan",
                                accentColor = ZuekoEmerald,
                                onClick = { onNavigate(AppDestination.PROFILE_AI) }
                            )
                        } else {
                            GlassFilterChip(
                                label = "Gestionar Plan",
                                selected = false,
                                onClick = { onNavigate(AppDestination.PROFILE_AI) }
                            )
                        }
                    }
                    LazyRow(
                        state = weeklyRowState,
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = if (isTv) 0.dp else 2.dp),
                        modifier = Modifier.zuekoFocusRestorer().focusGroup()
                    ) {
                        itemsIndexed(weeklyPlanItems, key = { _, it -> "wplan_${it.itemKey}" }, contentType = { _, _ -> "weekly_plan_card" }) { idx, plan ->
                            val planCardId = plan.imdbId.ifBlank { plan.itemKey }
                            val tierLabel = when (plan.priorityTier) {
                                "WATCH_TODAY", "TODAY" -> "VER HOY"
                                "THIS_WEEK" -> "SEMANA"
                                else -> "PENDIENTE"
                            }
                            TvAdaptiveCatalogPosterCard(
                                title = plan.title,
                                posterUrl = plan.posterUrl.ifBlank { plan.backdropUrl },
                                badgeText = plan.rating.takeIf { it.isNotBlank() }?.let { "★ $it" } ?: plan.year.takeIf { it.isNotBlank() },
                                topStartBadgeText = tierLabel,
                                showNewEpisodeRibbon = plan.hasNewEpisodeBadge,
                                mobileSubtitle = listOfNotNull(
                                    plan.year.takeIf { it.isNotBlank() },
                                    plan.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                                ).joinToString(" · ").ifBlank { "En tu Plan Semanal" },
                                tvFixedWidth = TvVisualDensitySpec.TV_CAROUSEL_CARD_WIDTH_DP.dp,
                                mobileFixedWidth = 134.dp,
                                modifier = Modifier.bindFocusMemoryItem(
                                    registry = focusRegistry,
                                    store = focusStore,
                                    screenKey = screenKey,
                                    rowKey = weeklyRowKey,
                                    itemId = planCardId,
                                    itemIndex = idx
                                ),
                                onClick = {
                                    focusStore?.recordFocusedItem(screenKey, weeklyRowKey, planCardId, idx)
                                    onOpenVodCatalogItem(
                                        VodCatalogCardItem(
                                            id = planCardId,
                                            imdbId = plan.imdbId.takeIf { it.startsWith("tt") }.orEmpty(),
                                            rawCatalogType = plan.rawType.ifBlank {
                                                if (plan.mediaType == MediaType.SERIES) "series" else "movie"
                                            },
                                            mediaType = plan.mediaType,
                                            title = plan.title,
                                            posterUrl = plan.posterUrl,
                                            backdropUrl = plan.backdropUrl,
                                            year = plan.year,
                                            rating = plan.rating,
                                            genre = plan.genres,
                                            sourceAddonId = plan.sourceAddonId
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // 5B. Smart Personalized Row "Para ti hoy" (100% Pure Stremio Fluid Wave Row, fixed height)
        if (showWaveRows && pureForYouTodayItems.isNotEmpty() && searchQuery.trim().length < 2) {
            item(key = "home_for_you_today_section", contentType = "fluid_wave_row") {
                com.zuekotv.app.ui.components.FluidWaveCatalogRow(
                    title = "Para ti hoy",
                    badge = "ADN IA",
                    items = pureForYouTodayItems,
                    rowIndex = 0,
                    isTv = isTv,
                    rowKey = "home_for_you_today_section",
                    onFocusedCard = { focusedStremioCard = it },
                    onOpenCard = { onOpenVodCatalogItem(it) }
                )
            }
        }

        // 7. "Mi Lista" (100% Pure Stremio Watchlist, fixed 144.dp TV row height)
        if (showWaveRows && totalMyListCount > 0) {
            item(key = "home_mylist_section", contentType = "watchlist_row") {
                val myListRowKey = "home_mylist_section"
                val myListRowState = rememberPersistedLazyListState("home_h_mylist", focusStore)
                RegisterRowListState(focusRegistry, myListRowKey, myListRowState)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isTv) Modifier.height(144.dp) else Modifier),
                    verticalArrangement = Arrangement.spacedBy(
                        if (isTv) TvVisualDensitySpec.TV_CATEGORY_HEADER_GAP_DP.dp else 8.dp
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isTv) Modifier.height(TvVisualDensitySpec.TV_CATEGORY_HEADER_HEIGHT_DP.dp)
                                else Modifier.padding(vertical = 1.dp)
                            )
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = dynAccent, modifier = Modifier.size(if (isTv) 14.dp else 18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Mi Lista ($totalMyListCount)",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isTv) TvVisualDensitySpec.TV_CATEGORY_TITLE_SP.sp else 17.sp,
                            lineHeight = if (isTv) 14.sp else 20.sp,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    LazyRow(
                        state = myListRowState,
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = if (isTv) 0.dp else 2.dp),
                        modifier = Modifier.zuekoFocusRestorer().focusGroup()
                    ) {
                        itemsIndexed(vodWatchlist, key = { _, it -> "wl_${it.imdbId}" }, contentType = { _, _ -> "watchlist_card" }) { idx, wl ->
                            VodWatchlistHomeCard(
                                item = wl,
                                isTv = isTv,
                                modifier = Modifier.bindFocusMemoryItem(
                                    registry = focusRegistry,
                                    store = focusStore,
                                    screenKey = screenKey,
                                    rowKey = myListRowKey,
                                    itemId = wl.imdbId,
                                    itemIndex = idx
                                ),
                                onClick = {
                                    focusStore?.recordFocusedItem(screenKey, myListRowKey, wl.imdbId, idx)
                                    onOpenVodCatalogItem(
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

        // 8. v1.4.3: ALL catalogs of ALL active add-ons (pinned height + GPU graphicsLayer scaling = zero row jitter on D-Pad Down)
        if (showWaveRows && homeCatalogSlots.isNotEmpty()) {
            items(
                items = homeCatalogSlots,
                key = { "home_row_${it.key}" },
                contentType = { "home_addon_catalog_row" }
            ) { slot ->
                val slotRowKey = "home_row_${slot.key}"
                val slotListState = rememberPersistedLazyListState("home_h_slot_${slot.key}", focusStore)
                RegisterRowListState(focusRegistry, slotRowKey, slotListState)
                val rowState = homeCatalogRowStates[slot.key]
                LaunchedEffect(slot.key) {
                    onRequestHomeCatalogRow(slot.key)
                }
                DisposableEffect(slot.key) {
                    onDispose { onReleaseHomeCatalogRow(slot.key) }
                }
                val rowItems = rowState?.items.orEmpty()
                val showEmptyNotice = rowItems.isEmpty() && rowState?.failed == true && !rowState.isLoading
                val fixedCatalogRowHeight = if (isTv) 144.dp else 166.dp
                val fixedCatalogBodyHeight = if (isTv) 122.dp else 138.dp

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(fixedCatalogRowHeight),
                    verticalArrangement = Arrangement.spacedBy(
                        if (isTv) TvVisualDensitySpec.TV_CATEGORY_HEADER_GAP_DP.dp else 8.dp
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isTv) TvVisualDensitySpec.TV_CATEGORY_HEADER_HEIGHT_DP.dp else 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0x99070B18))
                                    .border(1.dp, ZuekoViolet.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "STREMIO",
                                    color = Color.White,
                                    fontSize = 8.5.sp,
                                    lineHeight = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = slot.title,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isTv) TvVisualDensitySpec.TV_CATEGORY_TITLE_SP.sp else 16.sp,
                                lineHeight = if (isTv) 14.sp else 19.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = androidx.compose.material3.LocalTextStyle.current.copy(
                                    shadow = com.zuekotv.app.ui.theme.rememberWallpaperReadableTextShadow()
                                )
                            )
                        }
                        val seeAllItemId = "see_all_${slot.key}"
                        if (isTv) {
                            TvSlimInlineHeaderPill(
                                label = "Ver todo",
                                modifier = Modifier.bindFocusMemoryItem(
                                    registry = focusRegistry,
                                    store = focusStore,
                                    screenKey = screenKey,
                                    rowKey = slotRowKey,
                                    itemId = seeAllItemId,
                                    itemIndex = -1
                                ),
                                onClick = {
                                    focusStore?.recordFocusedItem(screenKey, slotRowKey, seeAllItemId, -1)
                                    onOpenHomeCatalogSeeAll(slot.key)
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
                                    rowKey = slotRowKey,
                                    itemId = seeAllItemId,
                                    itemIndex = -1
                                ),
                                onClick = {
                                    focusStore?.recordFocusedItem(screenKey, slotRowKey, seeAllItemId, -1)
                                    onOpenHomeCatalogSeeAll(slot.key)
                                }
                            )
                        }
                    }

                    if (showEmptyNotice) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(fixedCatalogBodyHeight),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "Este catálogo no devolvió títulos por ahora. Usa \"Ver todo\" para explorarlo.",
                                color = ZuekoTextMuted,
                                fontSize = if (isTv) 11.sp else 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    } else {
                        // Index-based keys + a SINGLE card call site: the focused placeholder is reused in place by the
                        // real card when the page arrives, so D-Pad focus never gets lost while a row is loading.
                        val displayCount = if (rowItems.isNotEmpty()) rowItems.size else HOME_ROW_PLACEHOLDER_COUNT
                        val rowPaletteSeed = remember(slot.key) { kotlin.math.abs(slot.key.hashCode()) % 4 }
                        LazyRow(
                            state = slotListState,
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = if (isTv) 2.dp else 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(fixedCatalogBodyHeight)
                                .zuekoFocusRestorer()
                                .focusGroup()
                        ) {
                            items(
                                count = displayCount,
                                key = { idx -> "${slot.key}_$idx" },
                                contentType = { "home_catalog_card" }
                            ) { idx ->
                                val card = rowItems.getOrNull(idx) ?: HomeRowPlaceholderCard
                                val cardTrackId = if (card !== HomeRowPlaceholderCard && card.effectiveId.isNotBlank()) {
                                    card.effectiveId
                                } else {
                                    "${slot.key}_slot_$idx"
                                }
                                com.zuekotv.app.ui.components.FluidWaveCatalogCard(
                                    card = card,
                                    paletteIndex = rowPaletteSeed + idx,
                                    isTv = isTv,
                                    modifier = Modifier.bindFocusMemoryItem(
                                        registry = focusRegistry,
                                        store = focusStore,
                                        screenKey = screenKey,
                                        rowKey = slotRowKey,
                                        itemId = cardTrackId,
                                        itemIndex = idx
                                    ),
                                    onFocused = { focusedCard ->
                                        if (focusedCard !== HomeRowPlaceholderCard) {
                                            focusedStremioCard = focusedCard
                                        }
                                    },
                                    onClick = {
                                        if (card !== HomeRowPlaceholderCard) {
                                            focusStore?.recordFocusedItem(screenKey, slotRowKey, cardTrackId, idx)
                                            onOpenVodCatalogItem(card)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 9. "Mis Complementos" Dedicated Hub Tiles Row (Fixed 70.dp TV height)
        if (catalogAddons.isNotEmpty()) {
            item(key = "home_addons_hub_section", contentType = "addons_hub_row") {
                val addonsRowKey = "home_addons_hub_section"
                val addonsRowState = rememberPersistedLazyListState("home_h_addons_hub", focusStore)
                RegisterRowListState(focusRegistry, addonsRowKey, addonsRowState)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isTv) Modifier.height(70.dp) else Modifier),
                    verticalArrangement = Arrangement.spacedBy(
                        if (isTv) TvVisualDensitySpec.TV_CATEGORY_HEADER_GAP_DP.dp else 8.dp
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isTv) Modifier.height(TvVisualDensitySpec.TV_CATEGORY_HEADER_HEIGHT_DP.dp)
                                else Modifier.padding(vertical = 1.dp)
                            )
                    ) {
                        Icon(
                            imageVector = ZuekoIcons.AddonPuzzle,
                            contentDescription = null,
                            tint = ZuekoViolet,
                            modifier = Modifier.size(if (isTv) 14.dp else 18.dp)
                        )
                        Text(
                            text = "Mis Complementos (${catalogAddons.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isTv) TvVisualDensitySpec.TV_CATEGORY_TITLE_SP.sp else 17.sp,
                            lineHeight = if (isTv) 14.sp else 20.sp,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    LazyRow(
                        state = addonsRowState,
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = if (isTv) 0.dp else 2.dp),
                        modifier = Modifier.zuekoFocusRestorer().focusGroup()
                    ) {
                        itemsIndexed(catalogAddons, key = { _, it -> "hub_tile_${it.id}" }, contentType = { _, _ -> "addon_hub_tile" }) { idx, addon ->
                            val tileId = "addon_tile_${addon.id}"
                            AddonQuickHubTile(
                                addon = addon,
                                modifier = Modifier.bindFocusMemoryItem(
                                    registry = focusRegistry,
                                    store = focusStore,
                                    screenKey = screenKey,
                                    rowKey = addonsRowKey,
                                    itemId = tileId,
                                    itemIndex = idx
                                ),
                                onClick = {
                                    focusStore?.recordFocusedItem(screenKey, addonsRowKey, tileId, idx)
                                    onOpenAddonHub(addon)
                                }
                            )
                        }
                    }
                }
            }
        }

        // 10. Quick Access Strip (Pure Stremio Sections + Single Dedicated Shortcut Card to Exclusive "Listas M3U")
        item(key = "home_quick_access_section") {
            Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 4.dp else 10.dp)) {
                Text(
                    text = "Accesos rápidos",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (isTv) TvVisualDensitySpec.TV_CATEGORY_TITLE_SP.sp else 17.sp,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 1.dp)
                )
                val tileWidth = if (isTv) 210.dp else 220.dp
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp)
                ) {
                    QuickAccessGlassTile(
                        title = "Películas PRO",
                        subtitle = "Catálogos Stremio puros",
                        accentColor = ZuekoSky,
                        icon = ZuekoIcons.Movie,
                        onClick = { onNavigate(AppDestination.MOVIES) },
                        modifier = Modifier.width(tileWidth)
                    )
                    QuickAccessGlassTile(
                        title = "Series",
                        subtitle = "Temporadas y Estrenos Stremio",
                        accentColor = ZuekoViolet,
                        icon = ZuekoIcons.Series,
                        onClick = { onNavigate(AppDestination.SERIES) },
                        modifier = Modifier.width(tileWidth)
                    )
                    if (!cineOnlyMode) {
                        QuickAccessGlassTile(
                            title = "Listas M3U",
                            subtitle = if (sourceCount > 0) "$sourceCount listas · Casilla exclusiva M3U" else "TV en Vivo, VOD M3U y EPG",
                            accentColor = ZuekoCyan,
                            icon = ZuekoIcons.Playlists,
                            onClick = { onNavigate(AppDestination.LIVE_TV) },
                            modifier = Modifier.width(tileWidth)
                        )
                    }
                }
            }
        }
    }
    } // CompositionLocalProvider(LocalScreenFocusRegistry)
}

@Composable
fun AddonQuickHubTile(
    addon: VodAddonEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    val catCount = remember(addon.catalogSpecsJson) {
        VodCatalogAddonEngine.countBrowseableCatalogs(addon)
    }
    GlassFocusableCard(
        onClick = onClick,
        shape = RoundedCornerShape(if (isTv) 12.dp else 16.dp),
        focusScale = 1.05f,
        modifier = modifier.width(if (isTv) 186.dp else 210.dp)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (isTv) 10.dp else 13.dp,
                vertical = if (isTv) 7.dp else 11.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MediaArtwork(
                imageUrl = addon.logoUrl,
                title = addon.name,
                maxWidthPx = 96,
                maxHeightPx = 96,
                modifier = Modifier
                    .size(if (isTv) 32.dp else 40.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = addon.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isTv) 12.sp else 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$catCount catálogo(s) • Abrir",
                    color = ZuekoSky,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    wp: WatchProgressEntity,
    isTv: Boolean,
    onResume: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fraction = when {
        wp.isNextUp -> 0.0f
        wp.durationMs > 0 -> (wp.positionMs.toFloat() / wp.durationMs.toFloat()).coerceIn(0.03f, 0.98f)
        else -> 0.35f
    }

    val statusLine = remember(wp.isNextUp, wp.seasonNumber, wp.episodeNumber, wp.positionMs, wp.durationMs, wp.addonName) {
        val base = if (wp.isNextUp && wp.seasonNumber > 0) {
            "Siguiente: S${wp.seasonNumber}E${wp.episodeNumber}"
        } else {
            "Min ${formatDurationMs(wp.positionMs)}" +
                if (wp.durationMs > 0) " / ${formatDurationMs(wp.durationMs)}" else ""
        }
        if (wp.addonName.isNotBlank()) "$base • ${wp.addonName}" else base
    }

    if (isTv) {
        val displayTitle = wp.seriesName.takeIf { it.isNotBlank() && wp.isNextUp } ?: wp.title
        GlassFocusableCard(
            onClick = onResume,
            shape = RoundedCornerShape(8.dp),
            focusScale = TvVisualDensitySpec.TV_FOCUS_SCALE,
            modifier = modifier.width(126.dp)
        ) { isFocused ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(TvVisualDensitySpec.TV_POSTER_HEIGHT_DP.dp)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                ) {
                    MediaArtwork(
                        imageUrl = wp.backdropUrl.ifBlank { wp.logoUrl },
                        title = displayTitle,
                        maxWidthPx = 220,
                        maxHeightPx = 180,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(3.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (wp.isNextUp) ZuekoEmerald.copy(alpha = 0.92f) else Color(0xDD060913))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (wp.isNextUp && wp.seasonNumber > 0) {
                                "S${wp.seasonNumber}E${wp.episodeNumber}"
                            } else if (wp.isNextUp) {
                                "SIGUIENTE"
                            } else {
                                formatDurationMs(wp.positionMs)
                            },
                            color = if (wp.isNextUp) Color(0xFF020617) else ZuekoCyan,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 8.5.sp,
                            maxLines = 1
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Quitar",
                        onClick = onDismiss,
                        buttonSize = 20.dp,
                        iconSize = 11.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                    )
                    if (!wp.isNextUp) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            color = ZuekoCyan,
                            trackColor = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(TvVisualDensitySpec.TV_TITLE_ROW_HEIGHT_DP.dp)
                        .background(Color(0xE6080B15))
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = displayTitle,
                        color = Color.White,
                        fontWeight = if (isFocused) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        return
    }

    GlassFocusableCard(
        onClick = onResume,
        shape = RoundedCornerShape(16.dp),
        focusScale = 1.05f,
        modifier = modifier.width(248.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(124.dp)) {
                MediaArtwork(
                    imageUrl = wp.backdropUrl.ifBlank { wp.logoUrl },
                    title = wp.title,
                    maxWidthPx = 360,
                    maxHeightPx = 210,
                    modifier = Modifier.fillMaxSize()
                )
                if (wp.isNextUp) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ZuekoEmerald.copy(alpha = 0.92f))
                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = "SIGUIENTE",
                            color = Color(0xFF020617),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 8.5.sp
                        )
                    }
                }
                GlassIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Quitar",
                    onClick = onDismiss,
                    buttonSize = 28.dp,
                    iconSize = 14.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                )
                if (!wp.isNextUp) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = ZuekoCyan,
                        trackColor = Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.5.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)
            ) {
                Text(
                    text = wp.seriesName.takeIf { it.isNotBlank() && wp.isNextUp } ?: wp.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusLine,
                    color = if (wp.isNextUp) ZuekoEmerald else ZuekoCyan,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VodWatchlistHomeCard(
    item: VodWatchlistEntity,
    @Suppress("UNUSED_PARAMETER") isTv: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badge = item.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
        ?: item.year.takeIf { it.isNotBlank() }
    TvAdaptiveCatalogPosterCard(
        title = item.title,
        posterUrl = item.posterUrl.ifBlank { item.backdropUrl },
        badgeText = badge,
        mobileSubtitle = "${item.mediaType.label} • ${item.year.ifBlank { "Catálogo" }}",
        tvFixedWidth = TvVisualDensitySpec.TV_CAROUSEL_CARD_WIDTH_DP.dp,
        mobileFixedWidth = 136.dp,
        modifier = modifier,
        onClick = onClick
    )
}

private const val HOME_ROW_PLACEHOLDER_COUNT = 8

/** Lightweight non-network placeholder (blank poster -> no Coil request) shown while an Inicio row loads. */
private val HomeRowPlaceholderCard = VodCatalogCardItem(
    id = "",
    mediaType = com.zuekotv.app.data.model.MediaType.MOVIE,
    title = "Cargando…",
    posterUrl = ""
)

@Composable
private fun CompactVodCatalogCard(
    card: VodCatalogCardItem,
    @Suppress("UNUSED_PARAMETER") isTv: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badge = card.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
        ?: card.year.takeIf { it.isNotBlank() }
    TvAdaptiveCatalogPosterCard(
        title = card.title,
        previewItem = card,
        posterUrl = card.posterUrl.ifBlank { card.backdropUrl },
        badgeText = badge,
        topStartBadgeText = card.year.takeIf { it.isNotBlank() && card.rating.isNotBlank() }?.take(4),
        mobileSubtitle = card.aiReason.ifBlank {
            listOfNotNull(
                card.mediaType.label,
                card.year.takeIf { it.isNotBlank() },
                card.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
            ).joinToString(" • ")
        },
        tvFixedWidth = TvVisualDensitySpec.TV_CAROUSEL_CARD_WIDTH_DP.dp,
        mobileFixedWidth = 136.dp,
        modifier = modifier,
        onClick = onClick
    )
}

@Composable
private fun CompactMediaCard(
    item: MediaItemEntity,
    @Suppress("UNUSED_PARAMETER") isTv: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TvAdaptiveCatalogPosterCard(
        title = item.cleanTitle.ifBlank { item.title },
        posterUrl = item.logoUrl,
        badgeText = if (item.mediaType == MediaType.LIVE) "● VIVO" else item.year.takeIf { it.isNotBlank() },
        mobileSubtitle = "${item.mediaType.label} • ${item.category}",
        tvFixedWidth = TvVisualDensitySpec.TV_CAROUSEL_CARD_WIDTH_DP.dp,
        mobileFixedWidth = 136.dp,
        modifier = modifier,
        onClick = onClick
    )
}

@Composable
private fun QuickAccessGlassTile(
    title: String,
    subtitle: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    GlassFocusableCard(
        onClick = onClick,
        focusScale = 1.05f,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(if (isTv) 10.dp else 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(if (isTv) 32.dp else 40.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(if (isTv) 20.dp else 25.dp))
            }
            Spacer(Modifier.width(9.dp))
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = if (isTv) 12.5.sp else 14.5.sp, maxLines = 1)
                Text(subtitle, color = ZuekoTextSecondary, fontSize = if (isTv) 10.5.sp else 11.5.sp, maxLines = 1)
            }
        }
    }
}

