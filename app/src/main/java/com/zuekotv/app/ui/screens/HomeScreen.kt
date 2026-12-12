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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.zuekotv.app.data.model.HeroShowcaseItem
import com.zuekotv.app.data.model.SmartFolderKind
import com.zuekotv.app.data.model.SmartFolderSummary
import com.zuekotv.app.data.model.TodayForYouMood
import com.zuekotv.app.data.model.TodayForYouPick
import com.zuekotv.app.ui.components.GlassFilterChip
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
    onOpenAddonHub: (VodAddonEntity) -> Unit,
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
    onLoadDemoCatalog: () -> Unit
) {
    val isTv = LocalIsTvDevice.current
    val dynAccent = LocalDynamicAccentColor.current
    val headerSubtitle = if (cineOnlyMode) "Cine • Series • VOD" else "IPTV • VOD • Series (M3U)"
    val vodFavoritesM3u = remember(favorites) { favorites.filter { it.mediaType != MediaType.LIVE } }
    val liveFavorites = remember(favorites) { favorites.filter { it.mediaType == MediaType.LIVE } }
    val totalMyListCount = vodWatchlist.size + vodFavoritesM3u.size
    val initialHomeFocus = remember { FocusRequester() }

    var selectedHeroIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(heroItems.size) {
        if (heroItems.size > 1) {
            while (true) {
                delay(11_000L)
                selectedHeroIndex = (selectedHeroIndex + 1) % heroItems.size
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
        "5 títulos sugeridos para $slot${if (weekend) " de fin de semana" else ""} cruzando tu ADN Cinéfilo y catálogos activos"
    }

    var tvSearchExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .focusGroup(),
        contentPadding = PaddingValues(
            start = if (isTv) 14.dp else 14.dp,
            end = if (isTv) 14.dp else 14.dp,
            top = if (isTv) 4.dp else 10.dp,
            bottom = if (isTv) 24.dp else 94.dp
        ),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 16.dp)
    ) {
        // 1. Clean Slim Action Strip below Rigid TopStatusBar
        item(key = "home_header", contentType = "home_action_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = headerSubtitle,
                    fontSize = if (isTv) 11.5.sp else 12.5.sp,
                    color = dynAccent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 8.dp)
                )

                val btnPad = if (isTv) {
                    PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                } else {
                    PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassButton(
                        text = "+ Añadir Lista M3U",
                        icon = Icons.Default.Add,
                        accent = true,
                        contentPadding = btnPad,
                        onClick = onOpenAddM3uDialog,
                        modifier = Modifier.focusRequester(initialHomeFocus)
                    )
                    GlassButton(
                        text = "✨ ¿Qué ver hoy? (IA)",
                        icon = ZuekoIcons.Sparkles,
                        contentPadding = btnPad,
                        onClick = onRefreshTodayForYou
                    )
                    GlassButton(
                        text = "Ruleta Orbital IA",
                        icon = ZuekoIcons.SaturnOrb,
                        contentPadding = btnPad,
                        onClick = onOpenOrbitalRoulette
                    )
                    GlassButton(
                        text = "QR Celular",
                        icon = ZuekoIcons.QrCode,
                        contentPadding = btnPad,
                        onClick = onOpenQrMagic
                    )
                    if (isTv) {
                        GlassIconButton(
                            icon = Icons.Default.Search,
                            contentDescription = "Teclado de búsqueda",
                            tint = if (tvSearchExpanded || searchQuery.isNotBlank()) ZuekoEmerald else ZuekoSky,
                            buttonSize = 28.dp,
                            iconSize = 15.dp,
                            onClick = {
                                tvSearchExpanded = !tvSearchExpanded
                                if (!tvSearchExpanded && searchQuery.isNotBlank()) onSearchQueryChange("")
                            }
                        )
                    }
                }
            }
        }

        // 2. Dynamic Cinematic Cyber-Orbital Hero Banner (Compact 122.dp on TV)
        if (heroItems.isNotEmpty() && searchQuery.trim().length < 2) {
            item(key = "home_cyber_hero_banner") {
                CyberHeroBanner(
                    items = heroItems,
                    selectedIndex = selectedHeroIndex,
                    onSelectIndex = { selectedHeroIndex = it },
                    onPlayHero = onPlayHero,
                    onOpenAiSummaryOrDetail = onHeroDetailOrAi
                )
            }
        }

        // 3. Global Search Bar (Always visible on Mobile; expandable on TV so it never wastes 64.dp of vertical rows)
        if (!isTv || tvSearchExpanded || searchQuery.isNotBlank()) {
            item(key = "home_search_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassPanel(shape = RoundedCornerShape(16.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    if (cineOnlyMode) "Busca por título o habla con el micrófono..."
                                    else "Buscar películas, series, canales o dicta por voz...",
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

        // 3A. Semantic AI Search Results Row
        if (isAiSearching) {
            item(key = "home_ai_searching") {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = dynAccent, modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                        Text(
                            text = "Buscando títulos exactos con IA y cruzándolos con tus catálogos...",
                            color = Color.White,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        } else if (aiSemanticResults.isNotEmpty() && searchQuery.trim().length >= 2) {
            item(key = "home_ai_results_section") {
                Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 3.dp else 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 1.dp)
                    ) {
                        Icon(ZuekoIcons.Sparkles, contentDescription = null, tint = dynAccent, modifier = Modifier.size(15.dp))
                        Text(
                            text = "Sugerencias inteligentes IA (${aiSemanticResults.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isTv) 13.sp else 16.sp,
                            color = Color.White
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        items(aiSemanticResults, key = { "ai_${it.mediaType}_${it.primaryMetaId}" }) { card ->
                            CompactVodCatalogCard(
                                card = card,
                                isTv = isTv,
                                onClick = { onOpenVodCatalogItem(card) }
                            )
                        }
                    }
                }
            }
        }

        // 3B. Instant Search Results (VOD Catalog + M3U)
        if (searchQuery.trim().length >= 2) {
            val filteredM3u = if (cineOnlyMode) {
                searchResults.filter { it.mediaType != MediaType.LIVE }
            } else {
                searchResults
            }
            val totalHits = vodCatalogSearchResults.size + filteredM3u.size

            item(key = "home_search_hits_hdr") {
                Text(
                    text = "Resultados directos para \"$searchQuery\" ($totalHits)",
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isTv) 13.sp else 16.sp,
                    color = Color.White
                )
            }
            if (totalHits == 0 && aiSemanticResults.isEmpty() && !isAiSearching) {
                item(key = "home_search_empty") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Sin coincidencias directas para \"$searchQuery\"${if (smartSearchReady) " — pulsa 'Preguntar a IA' arriba para buscar por descripción." else "."}",
                            color = ZuekoTextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                if (vodCatalogSearchResults.isNotEmpty()) {
                    item(key = "home_search_vod_row") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            items(vodCatalogSearchResults, key = { "cat_${it.mediaType}_${it.primaryMetaId}" }) { card ->
                                CompactVodCatalogCard(
                                    card = card,
                                    isTv = isTv,
                                    onClick = { onOpenVodCatalogItem(card) }
                                )
                            }
                        }
                    }
                }
                if (filteredM3u.isNotEmpty()) {
                    item(key = "home_search_m3u_row") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            items(filteredM3u, key = { it.streamKey }) { item ->
                                CompactMediaCard(
                                    item = item,
                                    isTv = isTv,
                                    onClick = {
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
                                text = "+ Añadir Lista M3U",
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

        // 5. "Continuar viendo" (Compact 13.sp header + compact card height on TV)
        if (continueWatching.isNotEmpty()) {
            item(key = "home_continue_section", contentType = "continue_row") {
                Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 3.dp else 8.dp)) {
                    Text(
                        text = "Continuar viendo",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (isTv) 13.sp else 17.sp,
                        color = Color.White,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        modifier = Modifier.focusGroup()
                    ) {
                        items(
                            items = continueWatching,
                            key = { it.streamKey },
                            contentType = { "continue_card" }
                        ) { wp ->
                            ContinueWatchingCard(
                                wp = wp,
                                isTv = isTv,
                                onResume = { onResumeProgress(wp) },
                                onDismiss = { onRemoveProgress(wp.streamKey) }
                            )
                        }
                    }
                }
            }
        }

        // 5-TODAY. Sección Dedicada "✨ ¿Qué ver hoy? (IA)" (Compact TV density directly below "Continuar viendo")
        if (searchQuery.trim().length < 2) {
            item(key = "home_what_to_watch_today_section", contentType = "today_ai_section") {
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(if (isTv) 14.dp else 20.dp),
                    borderAlpha = 0.50f,
                    extraOpacityBoost = 0.14f
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isTv) 10.dp else 14.dp,
                                vertical = if (isTv) 6.dp else 12.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(if (isTv) 5.dp else 10.dp)
                    ) {
                        if (isTv) {
                            // Single-line compact TV header + mood chips + refresh button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = ZuekoIcons.SaturnOrb,
                                    contentDescription = null,
                                    tint = ZuekoSky,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "✨ ¿Qué ver hoy? (IA)",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                                if (isLoadingTodayForYou) {
                                    CircularProgressIndicator(
                                        color = ZuekoSky,
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 1.8.dp
                                    )
                                }

                                LazyRow(
                                    modifier = Modifier.weight(1f).focusGroup(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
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

                                GlassFilterChip(
                                    label = "🔄 Dame otras opciones para hoy",
                                    selected = false,
                                    onClick = onRefreshTodayForYou
                                )
                            }
                        } else {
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
                                            CircularProgressIndicator(
                                                color = ZuekoSky,
                                                modifier = Modifier.size(15.dp),
                                                strokeWidth = 2.dp
                                            )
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
                                    text = "🔄 Dame otras opciones para hoy",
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
                        }

                        if (todayForYouPicks.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                                modifier = Modifier.focusGroup()
                            ) {
                                items(
                                    items = todayForYouPicks,
                                    key = { "today_pick_${it.key}" },
                                    contentType = { "today_pick_card" }
                                ) { pick ->
                                    GlassFocusableCard(
                                        onClick = { onOpenTodayForYouPick(pick) },
                                        shape = RoundedCornerShape(if (isTv) 10.dp else 14.dp),
                                        focusScale = 1.05f,
                                        modifier = Modifier.width(if (isTv) 224.dp else 236.dp)
                                    ) { isFocused ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(if (isTv) 6.dp else 9.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            MediaArtwork(
                                                imageUrl = pick.posterUrl.ifBlank { pick.backdropUrl },
                                                title = pick.title,
                                                maxWidthPx = 200,
                                                maxHeightPx = 300,
                                                modifier = Modifier
                                                    .width(if (isTv) 64.dp else 72.dp)
                                                    .height(if (isTv) 94.dp else 106.dp)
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
                                                    fontSize = if (isTv) 11.5.sp else 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )

                                                Text(
                                                    text = pick.reasonTodayEs,
                                                    color = if (isFocused) Color.White else ZuekoSky,
                                                    fontSize = if (isTv) 9.5.sp else 10.5.sp,
                                                    lineHeight = if (isTv) 12.sp else 14.sp,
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

        // 5A. "Mi Plan de la Semana" (13.sp header + <=105.dp posters on TV)
        if (weeklyPlanItems.isNotEmpty() && searchQuery.trim().length < 2) {
            item(key = "home_weekly_plan_section") {
                Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 3.dp else 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = ZuekoIcons.SaturnOrb,
                                contentDescription = null,
                                tint = ZuekoEmerald,
                                modifier = Modifier.size(if (isTv) 15.dp else 18.dp)
                            )
                            Text(
                                text = "Mi Plan de la Semana (${weeklyPlanItems.size})",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isTv) 13.sp else 17.sp,
                                color = Color.White
                            )
                        }
                        GlassFilterChip(
                            label = "Gestionar Plan",
                            selected = false,
                            onClick = { onNavigate(AppDestination.PROFILE_AI) }
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        items(weeklyPlanItems, key = { "wplan_${it.itemKey}" }) { plan ->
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
                                onClick = {
                                    onOpenVodCatalogItem(
                                        VodCatalogCardItem(
                                            id = plan.imdbId.ifBlank { plan.itemKey },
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

        // 5B. Smart Personalized Row "Para ti hoy" (13.sp header + <=105.dp posters on TV)
        if (forYouTodayItems.isNotEmpty() && searchQuery.trim().length < 2) {
            item(key = "home_for_you_today_section") {
                Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 3.dp else 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 1.dp)
                    ) {
                        Icon(
                            imageVector = ZuekoIcons.SaturnOrb,
                            contentDescription = null,
                            tint = ZuekoSky,
                            modifier = Modifier.size(if (isTv) 15.dp else 18.dp)
                        )
                        Text(
                            text = "Para ti hoy",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isTv) 13.sp else 17.sp,
                            color = Color.White
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        items(forYouTodayItems, key = { "fyt_${it.mediaType}_${it.primaryMetaId}" }) { card ->
                            CompactVodCatalogCard(
                                card = card,
                                isTv = isTv,
                                onClick = { onOpenVodCatalogItem(card) }
                            )
                        }
                    }
                }
            }
        }

        // 6. Carpetas Holográficas 3D Quick Strip
        if (smartFolders.isNotEmpty()) {
            item(key = "home_holo_folders_section") {
                Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 3.dp else 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(ZuekoIcons.FolderHolo, contentDescription = null, tint = ZuekoViolet, modifier = Modifier.size(if (isTv) 15.dp else 18.dp))
                            Text(
                                text = "Carpetas Inteligentes",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isTv) 13.sp else 17.sp,
                                color = Color.White
                            )
                        }
                        GlassFilterChip(
                            label = "Explorar todas",
                            selected = false,
                            onClick = { onNavigate(AppDestination.CINE_PRO) }
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        items(smartFolders, key = { "home_fld_${it.kind.name}" }) { summary ->
                            HolographicFolderCard(
                                summary = summary,
                                selected = false,
                                compact = true,
                                onClick = { onOpenSmartFolder(summary.kind) },
                                modifier = Modifier.width(if (isTv) 168.dp else 178.dp)
                            )
                        }
                    }
                }
            }
        }

        // 7. "Mi Lista" (13.sp header + <=105.dp posters on TV)
        if (totalMyListCount > 0) {
            item(key = "home_mylist_section") {
                Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 3.dp else 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 1.dp)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = dynAccent, modifier = Modifier.size(if (isTv) 15.dp else 18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Mi Lista ($totalMyListCount)",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isTv) 13.sp else 17.sp,
                            color = Color.White
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        items(vodWatchlist, key = { "wl_${it.imdbId}" }) { wl ->
                            VodWatchlistHomeCard(
                                item = wl,
                                isTv = isTv,
                                onClick = {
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
                        items(vodFavoritesM3u, key = { "m3u_${it.streamKey}" }) { fav ->
                            CompactMediaCard(
                                item = fav,
                                isTv = isTv,
                                onClick = {
                                    if (fav.streamUrl.isBlank()) onOpenDetail(fav) else onPlayItem(fav)
                                }
                            )
                        }
                    }
                }
            }
        }

        // 8. "Mis Complementos" Dedicated Hub Tiles Row
        if (catalogAddons.isNotEmpty()) {
            item(key = "home_addons_hub_section") {
                Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 3.dp else 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 1.dp)
                    ) {
                        Icon(
                            imageVector = ZuekoIcons.AddonPuzzle,
                            contentDescription = null,
                            tint = ZuekoViolet,
                            modifier = Modifier.size(if (isTv) 15.dp else 18.dp)
                        )
                        Text(
                            text = "Mis Complementos (${catalogAddons.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isTv) 13.sp else 17.sp,
                            color = Color.White
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        items(catalogAddons, key = { "hub_tile_${it.id}" }) { addon ->
                            AddonQuickHubTile(
                                addon = addon,
                                onClick = { onOpenAddonHub(addon) }
                            )
                        }
                    }
                }
            }
        }

        // 9. Automatic Home Addon Catalog Rows (13.sp header + <=105.dp posters -> 3+ category rows visible at once!)
        if (homeAddonRows.isNotEmpty()) {
            items(homeAddonRows, key = { "home_row_${it.rowId}" }) { row ->
                val matchingAddon = remember(row.addonId, catalogAddons) {
                    catalogAddons.firstOrNull { it.id == row.addonId }
                }
                Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 3.dp else 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 1.dp),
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
                                    .background(ZuekoViolet.copy(alpha = 0.25f))
                                    .border(0.8.dp, ZuekoViolet.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "ADDON",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = row.title,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isTv) 13.sp else 16.sp,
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
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        items(row.items, key = { "${row.rowId}_${it.primaryMetaId}" }) { item ->
                            CompactVodCatalogCard(
                                card = item,
                                isTv = isTv,
                                onClick = { onOpenVodCatalogItem(item) }
                            )
                        }
                    }
                }
            }
        }

        // 10. Quick Access Hero Cards
        item(key = "home_quick_access_section") {
            Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 4.dp else 10.dp)) {
                Text(
                    text = "Accesos rápidos",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (isTv) 13.sp else 17.sp,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 1.dp)
                )
                val tileWidth = if (isTv) 196.dp else 210.dp
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp)
                ) {
                    if (!cineOnlyMode) {
                        QuickAccessGlassTile(
                            title = "TV en Vivo",
                            subtitle = "$liveCount canales activos",
                            accentColor = ZuekoCyan,
                            icon = ZuekoIcons.LiveTv,
                            onClick = { onNavigate(AppDestination.LIVE_TV) },
                            modifier = Modifier.width(tileWidth)
                        )
                    }
                    QuickAccessGlassTile(
                        title = "Películas (VOD)",
                        subtitle = if (movieCount > 0) "Catálogo + $movieCount M3U" else "Estrenos y Tendencias",
                        accentColor = ZuekoSky,
                        icon = ZuekoIcons.Movie,
                        onClick = { onNavigate(AppDestination.MOVIES) },
                        modifier = Modifier.width(tileWidth)
                    )
                    QuickAccessGlassTile(
                        title = "Series",
                        subtitle = if (seriesCount > 0) "Catálogo + $seriesCount M3U" else "Temporadas y Estrenos",
                        accentColor = ZuekoViolet,
                        icon = ZuekoIcons.Series,
                        onClick = { onNavigate(AppDestination.SERIES) },
                        modifier = Modifier.width(tileWidth)
                    )
                    QuickAccessGlassTile(
                        title = "Listas M3U",
                        subtitle = "$sourceCount guardadas",
                        accentColor = ZuekoCyan,
                        icon = ZuekoIcons.Playlists,
                        onClick = { onNavigate(AppDestination.SOURCES) },
                        modifier = Modifier.width(tileWidth)
                    )
                }
            }
        }

        // 11. Favorite Live Channels Row
        if (!cineOnlyMode && liveFavorites.isNotEmpty()) {
            item(key = "home_live_fav_section") {
                Column(verticalArrangement = Arrangement.spacedBy(if (isTv) 3.dp else 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 1.dp)
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = ZuekoRose, modifier = Modifier.size(if (isTv) 15.dp else 18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Canales Favoritos (${liveFavorites.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isTv) 13.sp else 17.sp,
                            color = Color.White
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        items(liveFavorites, key = { it.streamKey }) { fav ->
                            CompactMediaCard(
                                item = fav,
                                isTv = isTv,
                                onClick = { onPlayItem(fav) }
                            )
                        }
                    }
                }
            }
        }
    }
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
    onDismiss: () -> Unit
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

    GlassFocusableCard(
        onClick = onResume,
        shape = RoundedCornerShape(if (isTv) 10.dp else 16.dp),
        focusScale = 1.05f,
        modifier = Modifier.width(if (isTv) 184.dp else 248.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(if (isTv) 82.dp else 124.dp)) {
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
                    buttonSize = if (isTv) 22.dp else 28.dp,
                    iconSize = if (isTv) 12.dp else 14.dp,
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
                modifier = Modifier.padding(
                    horizontal = if (isTv) 7.dp else 11.dp,
                    vertical = if (isTv) 4.dp else 9.dp
                )
            ) {
                Text(
                    text = wp.seriesName.takeIf { it.isNotBlank() && wp.isNextUp } ?: wp.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isTv) 11.sp else 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusLine,
                    color = if (wp.isNextUp) ZuekoEmerald else ZuekoCyan,
                    fontSize = if (isTv) 9.5.sp else 11.5.sp,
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
    onClick: () -> Unit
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
        onClick = onClick
    )
}

@Composable
private fun CompactVodCatalogCard(
    card: VodCatalogCardItem,
    @Suppress("UNUSED_PARAMETER") isTv: Boolean,
    onClick: () -> Unit
) {
    val badge = card.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
        ?: card.year.takeIf { it.isNotBlank() }
    TvAdaptiveCatalogPosterCard(
        title = card.title,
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
        onClick = onClick
    )
}

@Composable
private fun CompactMediaCard(
    item: MediaItemEntity,
    @Suppress("UNUSED_PARAMETER") isTv: Boolean = false,
    onClick: () -> Unit
) {
    TvAdaptiveCatalogPosterCard(
        title = item.cleanTitle.ifBlank { item.title },
        posterUrl = item.logoUrl,
        badgeText = if (item.mediaType == MediaType.LIVE) "● VIVO" else item.year.takeIf { it.isNotBlank() },
        mobileSubtitle = "${item.mediaType.label} • ${item.category}",
        tvFixedWidth = TvVisualDensitySpec.TV_CAROUSEL_CARD_WIDTH_DP.dp,
        mobileFixedWidth = 136.dp,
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

