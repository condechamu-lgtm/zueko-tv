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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .focusGroup(),
        contentPadding = PaddingValues(
            start = if (isTv) 20.dp else 14.dp,
            end = if (isTv) 20.dp else 14.dp,
            top = 12.dp,
            bottom = if (isTv) 34.dp else 94.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Clean Action Strip below Rigid TopStatusBar (Time & Temp permanently live in TopStatusBar above)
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
                    fontSize = 12.5.sp,
                    color = dynAccent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 10.dp)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassButton(
                        text = "+ Añadir Lista M3U",
                        icon = Icons.Default.Add,
                        accent = true,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
                        onClick = onOpenAddM3uDialog,
                        modifier = Modifier.focusRequester(initialHomeFocus)
                    )
                    GlassButton(
                        text = "✨ ¿Qué ver hoy? (IA)",
                        icon = ZuekoIcons.Sparkles,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
                        onClick = onRefreshTodayForYou
                    )
                    GlassButton(
                        text = "Ruleta Orbital IA",
                        icon = ZuekoIcons.SaturnOrb,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
                        onClick = onOpenOrbitalRoulette
                    )
                    GlassButton(
                        text = "QR Celular",
                        icon = ZuekoIcons.QrCode,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                        onClick = onOpenQrMagic
                    )
                }
            }
        }

        // 2. Dynamic Cinematic Cyber-Orbital Hero Banner (Live title preview, 4K/LATINO/EN VIVO badges, instant play & dark scrim)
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

        // 3. Instant Global Search Bar + Voice Dictation + "Preguntar a IA" Semantic Search
        item(key = "home_search_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassPanel(shape = RoundedCornerShape(18.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                if (cineOnlyMode) "Busca por título o habla con el micrófono (ej. 'viajes en el tiempo')..."
                                else "Buscar películas, series, canales o dicta por voz...",
                                color = ZuekoTextMuted,
                                fontSize = 14.sp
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
                                    onClick = onStartVoiceDictation
                                )
                                if (searchQuery.isNotEmpty()) {
                                    GlassIconButton(
                                        icon = Icons.Default.Close,
                                        contentDescription = "Limpiar",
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassButton(
                            text = if (isAiSearching) "Consultando IA..." else "Preguntar a IA sobre \"$searchQuery\"",
                            icon = ZuekoIcons.Sparkles,
                            accent = true,
                            enabled = !isAiSearching,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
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
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = dynAccent, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Text(
                            text = "Buscando títulos exactos con IA y cruzándolos con tus catálogos...",
                            color = Color.White,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else if (aiSemanticResults.isNotEmpty() && searchQuery.trim().length >= 2) {
            item(key = "home_ai_results_hdr") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(ZuekoIcons.Sparkles, contentDescription = null, tint = dynAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Sugerencias inteligentes IA (${aiSemanticResults.size})",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                }
            }
            item(key = "home_ai_results_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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
                    fontSize = 17.sp,
                    color = Color.White
                )
            }
            if (totalHits == 0 && aiSemanticResults.isEmpty() && !isAiSearching) {
                item(key = "home_search_empty") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Sin coincidencias directas para \"$searchQuery\"${if (smartSearchReady) " — pulsa 'Preguntar a IA' arriba para buscar por descripción." else "."}",
                            color = ZuekoTextSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                if (vodCatalogSearchResults.isNotEmpty()) {
                    item(key = "home_search_vod_row") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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
                    Column(modifier = Modifier.padding(22.dp)) {
                        Text(
                            text = "¡Bienvenido a ZUEKO TV Cyber-Orbital!",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Explora estrenos, organiza tus canales en Carpetas Holográficas 3D, conecta complementos directos en Ajustes o envía tus listas M3U con 'QR Celular'.",
                            color = ZuekoTextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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

        // 5. "Continuar viendo" (Unified VOD Addons + VOD Series + Next Episode + M3U)
        if (continueWatching.isNotEmpty()) {
            item(key = "home_continue_hdr", contentType = "section_hdr") {
                Text(
                    text = "Continuar viendo",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Color.White
                )
            }
            item(key = "home_continue_row", contentType = "continue_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.focusGroup()
                ) {
                    items(
                        items = continueWatching,
                        key = { it.streamKey },
                        contentType = { "continue_card" }
                    ) { wp ->
                        ContinueWatchingCard(
                            wp = wp,
                            onResume = { onResumeProgress(wp) },
                            onDismiss = { onRemoveProgress(wp.streamKey) }
                        )
                    }
                }
            }
        }

        // 5-TODAY. Sección Dedicada "✨ ¿Qué ver hoy? (IA)" (Directly below "Continuar viendo")
        if (searchQuery.trim().length < 2) {
            item(key = "home_what_to_watch_today_section", contentType = "today_ai_section") {
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    borderAlpha = 0.55f,
                    extraOpacityBoost = 0.16f
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Text(
                                        text = "✨ ¿Qué ver hoy? (IA)",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp
                                    )
                                    if (isLoadingTodayForYou) {
                                        CircularProgressIndicator(
                                            color = ZuekoSky,
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    }
                                }
                                Text(
                                    text = timeOfDaySubtitle,
                                    color = ZuekoTextSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(Modifier.width(10.dp))

                            GlassButton(
                                text = "🔄 Dame otras opciones para hoy",
                                icon = Icons.Default.Refresh,
                                accent = true,
                                enabled = !isLoadingTodayForYou,
                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                                onClick = onRefreshTodayForYou
                            )
                        }

                        // 1-Tap Daily Mood Chips: Auto | Relajado | Acción | Suspenso | Corta < 95 min | En familia
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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

                        // 5 Concrete Daily Picks Cached Locally with Personalized Reason + Direct OK to ⚡ Mejor URL para TV (IA)
                        if (todayForYouPicks.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.focusGroup()
                            ) {
                                items(
                                    items = todayForYouPicks,
                                    key = { "today_pick_${it.key}" },
                                    contentType = { "today_pick_card" }
                                ) { pick ->
                                    GlassFocusableCard(
                                        onClick = { onOpenTodayForYouPick(pick) },
                                        shape = RoundedCornerShape(16.dp),
                                        focusScale = 1.035f,
                                        modifier = Modifier.width(if (isTv) 268.dp else 238.dp)
                                    ) { isFocused ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                MediaArtwork(
                                                    imageUrl = pick.posterUrl.ifBlank { pick.backdropUrl },
                                                    title = pick.title,
                                                    maxWidthPx = 220,
                                                    maxHeightPx = 330,
                                                    modifier = Modifier
                                                        .width(74.dp)
                                                        .height(108.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )

                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(ZuekoViolet.copy(alpha = 0.28f))
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                text = pick.sourceBadge,
                                                                color = Color.White,
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1
                                                            )
                                                        }
                                                        if (pick.rating.isNotBlank()) {
                                                            Text(
                                                                text = "★ ${pick.rating}",
                                                                color = ZuekoAmber,
                                                                fontSize = 10.5.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }

                                                    Text(
                                                        text = pick.title,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 13.5.sp,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )

                                                    Text(
                                                        text = pick.reasonTodayEs,
                                                        color = if (isFocused) Color.White else ZuekoSky,
                                                        fontSize = 11.sp,
                                                        lineHeight = 15.sp,
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (isFocused) ZuekoEmerald.copy(alpha = 0.28f)
                                                        else Color(0xAA080D1A)
                                                    )
                                                    .border(
                                                        width = 1.dp,
                                                        color = ZuekoEmerald.copy(alpha = if (isFocused) 0.85f else 0.42f),
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = ZuekoIcons.SaturnOrb,
                                                    contentDescription = null,
                                                    tint = ZuekoEmerald,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "OK → ⚡ Mejor URL para TV (IA)",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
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

        // 5A. "Mi Plan de la Semana" (Weekly Priority Watchlist with New Episode Badges)
        if (weeklyPlanItems.isNotEmpty() && searchQuery.trim().length < 2) {
            item(key = "home_weekly_plan_hdr") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = ZuekoIcons.SaturnOrb,
                            contentDescription = null,
                            tint = ZuekoEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Mi Plan de la Semana (${weeklyPlanItems.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                    }
                    GlassButton(
                        text = "Gestionar Plan",
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        onClick = { onNavigate(AppDestination.PROFILE_AI) }
                    )
                }
            }
            item(key = "home_weekly_plan_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(weeklyPlanItems, key = { "wplan_${it.itemKey}" }) { plan ->
                        val tierInfo = when (plan.priorityTier) {
                            "WATCH_TODAY", "TODAY" -> "⚡ VER HOY" to ZuekoEmerald
                            "THIS_WEEK" -> "📅 ESTA SEMANA" to ZuekoSky
                            else -> "⏳ PENDIENTE" to ZuekoViolet
                        }
                        GlassFocusableCard(
                            modifier = Modifier.width(if (isTv) 172.dp else 154.dp),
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
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (isTv) 216.dp else 192.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                ) {
                                    MediaArtwork(
                                        imageUrl = plan.posterUrl.ifBlank { plan.backdropUrl },
                                        title = plan.title,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xDD0A0D18))
                                            .border(1.dp, tierInfo.second.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = tierInfo.first,
                                            color = tierInfo.second,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    if (plan.hasNewEpisodeBadge) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .background(ZuekoAmber.copy(alpha = 0.92f))
                                                .padding(vertical = 3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "★ NUEVO EPISODIO",
                                                color = Color.Black,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = plan.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOfNotNull(
                                        plan.year.takeIf { it.isNotBlank() },
                                        plan.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                                    ).joinToString(" · ").ifBlank { "En tu Plan Semanal" },
                                    color = ZuekoTextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5B. Smart Personalized Row "Para ti hoy" (Based on "Continuar viendo" & Time of Day)
        if (forYouTodayItems.isNotEmpty() && searchQuery.trim().length < 2) {
            item(key = "home_for_you_today_hdr") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                            text = "Para ti hoy",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                    }
                    Text(
                        text = timeOfDaySubtitle,
                        color = ZuekoSky,
                        fontSize = 12.sp
                    )
                }
            }
            item(key = "home_for_you_today_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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

        // 6. Carpetas Holográficas 3D Quick Strip (M3U + Catálogos)
        if (smartFolders.isNotEmpty()) {
            item(key = "home_holo_folders_hdr") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(ZuekoIcons.FolderHolo, contentDescription = null, tint = ZuekoViolet, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Carpetas Inteligentes",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                    }
                    GlassButton(
                        text = "Explorar todas",
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        onClick = { onNavigate(AppDestination.CINE_PRO) }
                    )
                }
            }
            item(key = "home_holo_folders_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(smartFolders, key = { "home_fld_${it.kind.name}" }) { summary ->
                        HolographicFolderCard(
                            summary = summary,
                            selected = false,
                            compact = true,
                            onClick = { onOpenSmartFolder(summary.kind) },
                            modifier = Modifier.width(if (isTv) 196.dp else 178.dp)
                        )
                    }
                }
            }
        }

        // 7. "Mi Lista" (Saved Movies & Series for instant access)
        if (totalMyListCount > 0) {
            item(key = "home_mylist_hdr") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = dynAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Mi Lista ($totalMyListCount)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                }
            }
            item(key = "home_mylist_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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

        // 8. "Mis Complementos" Dedicated Hub Tiles Row
        if (catalogAddons.isNotEmpty()) {
            item(key = "home_addons_hub_hdr") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = ZuekoIcons.AddonPuzzle,
                        contentDescription = null,
                        tint = ZuekoViolet,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Mis Complementos (${catalogAddons.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                }
            }
            item(key = "home_addons_hub_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(catalogAddons, key = { "hub_tile_${it.id}" }) { addon ->
                        AddonQuickHubTile(
                            addon = addon,
                            onClick = { onOpenAddonHub(addon) }
                        )
                    }
                }
            }
        }

        // 9. Automatic Home Addon Catalog Rows (movie, series, tv — Ordered by User sortOrder, Live Reactive)
        if (homeAddonRows.isNotEmpty()) {
            items(homeAddonRows, key = { "home_row_${it.rowId}" }) { row ->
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
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ZuekoViolet.copy(alpha = 0.25f))
                                    .border(1.dp, ZuekoViolet.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "ADDON",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = row.title,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isTv) 18.sp else 17.sp,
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

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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
        item(key = "home_quick_access_hdr") {
            Text(
                text = "Accesos rápidos",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.White
            )
        }
        item(key = "home_quick_access_grid") {
            val tileWidth = if (isTv) 222.dp else 210.dp
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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

        // 11. Favorite Live Channels Row (when Live TV is enabled)
        if (!cineOnlyMode && liveFavorites.isNotEmpty()) {
            item(key = "home_live_fav_hdr") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = ZuekoRose, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Canales Favoritos (${liveFavorites.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                }
            }
            item(key = "home_live_fav_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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

@Composable
fun AddonQuickHubTile(
    addon: VodAddonEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val catCount = remember(addon.catalogSpecsJson) {
        VodCatalogAddonEngine.countBrowseableCatalogs(addon)
    }
    GlassFocusableCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.width(214.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MediaArtwork(
                imageUrl = addon.logoUrl,
                title = addon.name,
                maxWidthPx = 110,
                maxHeightPx = 110,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = addon.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$catCount catálogo(s) • Abrir",
                    color = ZuekoSky,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LiveClockWeatherGlassPill(
    weatherInfo: WeatherInfo?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            val delayToNextMinute = (60_000L - (nowMs % 60_000L)).coerceIn(1_000L, 60_000L)
            delay(delayToNextMinute)
        }
    }

    val is24Hour = DateFormat.is24HourFormat(context)
    val esLocale = remember { Locale("es", "ES") }

    val timeText = remember(nowMs / 60_000L, is24Hour) {
        val pattern = if (is24Hour) "HH:mm" else "h:mm a"
        SimpleDateFormat(pattern, esLocale).format(Date(nowMs))
    }

    val dateText = remember(nowMs / 60_000L) {
        val rawDay = SimpleDateFormat("EEE", esLocale).format(Date(nowMs))
            .replace(".", "")
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(esLocale) else it.toString() }
        val dayNum = SimpleDateFormat("d", esLocale).format(Date(nowMs))
        val rawMonth = SimpleDateFormat("MMM", esLocale).format(Date(nowMs))
            .replace(".", "")
            .trim()
            .lowercase(esLocale)
        "$rawDay, $dayNum $rawMonth"
    }

    GlassPanel(
        shape = RoundedCornerShape(16.dp),
        extraOpacityBoost = 0.14f,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = timeText,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "•",
                    color = ZuekoCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    text = dateText,
                    color = ZuekoTextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }

            if (weatherInfo != null) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(16.dp)
                        .background(Color.White.copy(alpha = 0.22f))
                )

                val (weatherIcon, weatherTint) = when (weatherInfo.condition) {
                    WeatherConditionKind.SUN -> ZuekoIcons.WeatherSun to ZuekoAmber
                    WeatherConditionKind.NIGHT -> ZuekoIcons.WeatherNight to ZuekoViolet
                    WeatherConditionKind.CLOUD -> ZuekoIcons.WeatherCloud to ZuekoSky
                    WeatherConditionKind.RAIN -> ZuekoIcons.WeatherRain to ZuekoCyan
                    WeatherConditionKind.SNOW -> ZuekoIcons.WeatherSnow to Color.White
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = weatherIcon,
                        contentDescription = null,
                        tint = weatherTint,
                        modifier = Modifier.size(16.dp)
                    )
                    val weatherLabel = if (weatherInfo.city.isNotBlank()) {
                        "${weatherInfo.temperatureC}°C · ${weatherInfo.city}"
                    } else {
                        "${weatherInfo.temperatureC}°C"
                    }
                    Text(
                        text = weatherLabel,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 145.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    wp: WatchProgressEntity,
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
            "Minuto ${formatDurationMs(wp.positionMs)}" +
                if (wp.durationMs > 0) " / ${formatDurationMs(wp.durationMs)}" else ""
        }
        if (wp.addonName.isNotBlank()) "$base • ${wp.addonName}" else base
    }

    GlassFocusableCard(
        onClick = onResume,
        modifier = Modifier.width(256.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                MediaArtwork(
                    imageUrl = wp.backdropUrl.ifBlank { wp.logoUrl },
                    title = wp.title,
                    maxWidthPx = 420,
                    maxHeightPx = 240,
                    modifier = Modifier.fillMaxSize()
                )
                if (wp.isNextUp) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ZuekoEmerald.copy(alpha = 0.92f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "SIGUIENTE",
                            color = Color(0xFF020617),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp
                        )
                    }
                }
                GlassIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Quitar",
                    onClick = onDismiss,
                    buttonSize = 30.dp,
                    iconSize = 15.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                )
                if (!wp.isNextUp) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = ZuekoCyan,
                        trackColor = Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(4.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = wp.seriesName.takeIf { it.isNotBlank() && wp.isNextUp } ?: wp.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = statusLine,
                    color = if (wp.isNextUp) ZuekoEmerald else ZuekoCyan,
                    fontSize = 12.sp,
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
    isTv: Boolean,
    onClick: () -> Unit
) {
    GlassFocusableCard(
        onClick = onClick,
        modifier = Modifier.width(if (isTv) 170.dp else 156.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTv) 216.dp else 200.dp)
            ) {
                MediaArtwork(
                    imageUrl = item.posterUrl,
                    title = item.title,
                    modifier = Modifier.fillMaxSize()
                )
                val badge = item.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                    ?: item.year.takeIf { it.isNotBlank() }
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            color = ZuekoAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isTv) 14.sp else 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.mediaType.label} • ${item.year.ifBlank { "Catálogo" }}",
                    color = ZuekoTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CompactVodCatalogCard(
    card: VodCatalogCardItem,
    isTv: Boolean,
    onClick: () -> Unit
) {
    val dynAccent = LocalDynamicAccentColor.current
    GlassFocusableCard(
        onClick = onClick,
        modifier = Modifier.width(if (isTv) 170.dp else 156.dp)
    ) {
        Column {
            MediaArtwork(
                imageUrl = card.posterUrl,
                title = card.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTv) 216.dp else 200.dp)
            )
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = card.title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isTv) 14.sp else 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (card.aiReason.isNotBlank()) {
                    Text(
                        text = card.aiReason,
                        color = dynAccent,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = listOfNotNull(
                            card.mediaType.label,
                            card.year.takeIf { it.isNotBlank() },
                            card.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                        ).joinToString(" • "),
                        color = dynAccent,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMediaCard(
    item: MediaItemEntity,
    isTv: Boolean = false,
    onClick: () -> Unit
) {
    GlassFocusableCard(
        onClick = onClick,
        modifier = Modifier.width(if (isTv) 170.dp else 156.dp)
    ) {
        Column {
            MediaArtwork(
                imageUrl = item.logoUrl,
                title = item.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTv) 210.dp else 195.dp)
            )
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.cleanTitle.ifBlank { item.title },
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isTv) 14.sp else 13.sp,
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
        }
    }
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
    GlassFocusableCard(
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, color = ZuekoTextSecondary, fontSize = 12.sp)
            }
        }
    }
}
