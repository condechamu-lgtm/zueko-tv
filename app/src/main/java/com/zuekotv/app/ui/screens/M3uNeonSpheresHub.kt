package com.zuekotv.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.zuekotv.app.data.live.IptvCountryFilter
import com.zuekotv.app.data.live.IptvGenreFilter
import com.zuekotv.app.data.live.MultiBlockChannel
import com.zuekotv.app.data.live.ZuekoMultiBlockIptvEngine
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.SeriesGroupSummary
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.model.M3uExclusiveSubFilter
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.ui.viewmodel.ChannelEpgNowNext
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.SaturnOrbitLoader
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import androidx.compose.runtime.LaunchedEffect
import com.zuekotv.app.ui.navigation.LaunchScreenFocusRestoration
import com.zuekotv.app.ui.navigation.LocalNavigationFocusMemory
import com.zuekotv.app.ui.navigation.NavigationScreenKeys
import com.zuekotv.app.ui.navigation.RegisterRowListState
import com.zuekotv.app.ui.navigation.ScreenFocusRegistry
import com.zuekotv.app.ui.navigation.bindFocusMemoryItem
import com.zuekotv.app.ui.navigation.rememberPersistedLazyListState
import com.zuekotv.app.ui.navigation.rememberScreenFocusRegistry
import com.zuekotv.app.ui.navigation.zuekoFocusRestorer
import com.zuekotv.app.ui.theme.ZuekoViolet
import kotlinx.coroutines.launch

/**
 * v1.4.0 PRO — Image 5 EXCLUSIVE 3-Row Neon Spheres Interface for "Listas M3U (TV en Vivo)".
 *
 *  - Fila 1: 🇨🇴 TV Colombia
 *  - Fila 2: 🌎 TV Latina
 *  - Fila 3: ⭐ TV Premium / Personalizada
 *
 * Strictly isolated from Stremio catalogs. Supports 1-tap Country + Genre combinable filters,
 * Smart Signal Doctor ("Solo señales activas" + 6h dead-URL cache), and expanded focused sphere
 * quick action buttons: ▶ Reproducir | Señal 1 / 2 / 3 | ★ Favorito.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun M3uNeonSpheresHub(
    colombiaChannels: List<MultiBlockChannel>,
    latamChannels: List<MultiBlockChannel>,
    premiumChannels: List<MultiBlockChannel>,
    selectedCountry: IptvCountryFilter,
    selectedGenre: IptvGenreFilter,
    onlyActiveSignals: Boolean,
    isRefreshing: Boolean,
    isProbingHealth: Boolean,
    searchQuery: String,
    onSelectCountry: (IptvCountryFilter) -> Unit,
    onSelectGenre: (IptvGenreFilter) -> Unit,
    onToggleOnlyActive: (Boolean) -> Unit,
    onManualRefreshAll: () -> Unit,
    onRunSmartSignalDoctor: () -> Unit,
    onPlayChannelSignal: (MultiBlockChannel, Int, List<MultiBlockChannel>) -> Unit,
    onToggleFavoriteChannel: (MultiBlockChannel) -> Unit,
    onOpenAddExternalPremiumM3u: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current

    val filteredColombia = remember(colombiaChannels, selectedCountry, selectedGenre, onlyActiveSignals, searchQuery) {
        // Fila 1 is exclusively Colombia unless user explicitly picked another non-CO country filter
        val countryForCoRow = if (selectedCountry == IptvCountryFilter.ALL || selectedCountry == IptvCountryFilter.CO) {
            IptvCountryFilter.ALL
        } else {
            selectedCountry
        }
        ZuekoMultiBlockIptvEngine.filterChannels(
            channels = colombiaChannels,
            country = countryForCoRow,
            genre = selectedGenre,
            onlyActive = onlyActiveSignals,
            searchQuery = searchQuery
        )
    }

    val filteredLatam = remember(latamChannels, selectedCountry, selectedGenre, onlyActiveSignals, searchQuery) {
        ZuekoMultiBlockIptvEngine.filterChannels(
            channels = latamChannels,
            country = selectedCountry,
            genre = selectedGenre,
            onlyActive = onlyActiveSignals,
            searchQuery = searchQuery
        )
    }

    val filteredPremium = remember(premiumChannels, selectedCountry, selectedGenre, onlyActiveSignals, searchQuery) {
        ZuekoMultiBlockIptvEngine.filterChannels(
            channels = premiumChannels,
            country = selectedCountry,
            genre = selectedGenre,
            onlyActive = onlyActiveSignals,
            searchQuery = searchQuery
        )
    }

    val focusStore = LocalNavigationFocusMemory.current
    val screenKey = NavigationScreenKeys.M3U_MULTIBLOCK_HUB
    val focusRegistry = rememberScreenFocusRegistry(screenKey)
    val countryRowState = rememberPersistedLazyListState("m3u_hub_h_countries", focusStore)
    val genreRowState = rememberPersistedLazyListState("m3u_hub_h_genres", focusStore)
    val hubVerticalState = rememberPersistedLazyListState("m3u_hub_v_main", focusStore)

    var focusedChannel by remember {
        val savedId = focusStore?.getLastFocus(screenKey)?.itemId.orEmpty()
        val initial = if (savedId.isNotBlank()) {
            (filteredColombia + filteredLatam + filteredPremium).firstOrNull { it.key == savedId }
        } else null
        mutableStateOf<MultiBlockChannel?>(initial)
    }
    var focusedRowPool by remember {
        mutableStateOf<List<MultiBlockChannel>>(emptyList())
    }

    val activeFocused = remember(focusedChannel, filteredColombia, filteredLatam, filteredPremium) {
        val savedId = focusStore?.getLastFocus(screenKey)?.itemId.orEmpty()
        val currentKey = focusedChannel?.key ?: savedId.takeIf { it.isNotBlank() }
        val allVisible = filteredColombia + filteredLatam + filteredPremium
        allVisible.firstOrNull { it.key == currentKey }
            ?: filteredColombia.firstOrNull()
            ?: filteredLatam.firstOrNull()
            ?: filteredPremium.firstOrNull()
    }

    val orderedHubRowKeys = remember(
        filteredColombia.isNotEmpty(),
        filteredLatam.isNotEmpty(),
        filteredPremium.isNotEmpty()
    ) {
        buildList {
            if (filteredColombia.isNotEmpty()) add("neon_spheres_row_colombia")
            if (filteredLatam.isNotEmpty()) add("neon_spheres_row_latam")
            if (filteredPremium.isNotEmpty()) add("neon_spheres_row_premium")
        }
    }

    LaunchScreenFocusRestoration(
        screenKey = screenKey,
        registry = focusRegistry,
        store = focusStore,
        verticalListState = hubVerticalState,
        verticalRowIndexResolver = { rKey -> orderedHubRowKeys.indexOf(rKey) }
    )

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
    ) {
        // 1. 1-Tap Country Filter Strip + Smart Signal Doctor Actions
        LazyRow(
            state = countryRowState,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().zuekoFocusRestorer().focusGroup()
        ) {
            items(IptvCountryFilter.entries, key = { "cc_${it.name}" }) { cc ->
                GlassFilterChip(
                    label = cc.chipLabel,
                    selected = selectedCountry == cc,
                    onClick = { onSelectCountry(cc) }
                )
            }
            item(key = "only_active_toggle") {
                GlassFilterChip(
                    label = if (onlyActiveSignals) "🟢 Solo señales activas ✓" else "🟢 Solo señales activas",
                    selected = onlyActiveSignals,
                    onClick = { onToggleOnlyActive(!onlyActiveSignals) }
                )
            }
            item(key = "signal_doctor_probe") {
                GlassFilterChip(
                    label = if (isProbingHealth) "🩺 Verificando..." else "🩺 Smart Signal Doctor",
                    selected = isProbingHealth,
                    onClick = onRunSmartSignalDoctor
                )
            }
            item(key = "manual_refresh_12h") {
                GlassFilterChip(
                    label = if (isRefreshing) "↻ Actualizando..." else "↻ Actualizar (12h)",
                    selected = isRefreshing,
                    onClick = onManualRefreshAll
                )
            }
        }

        // 2. 1-Tap Combinable Genre Filter Strip
        LazyRow(
            state = genreRowState,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().zuekoFocusRestorer().focusGroup()
        ) {
            items(IptvGenreFilter.entries, key = { "gn_${it.name}" }) { gn ->
                GlassFilterChip(
                    label = gn.label,
                    selected = selectedGenre == gn,
                    onClick = { onSelectGenre(gn) }
                )
            }
            item(key = "link_ext_premium") {
                GlassFilterChip(
                    label = "⭐ + Vincular URL Premium M3U",
                    selected = false,
                    onClick = onOpenAddExternalPremiumM3u
                )
            }
        }

        // 3. Expanded Center Dock for Currently Focused Neon Sphere (▶ Reproducir | Señal 1/2/3 | ★ Favorito)
        activeFocused?.let { ch ->
            val pool = focusedRowPool.ifEmpty {
                when (ch.block) {
                    com.zuekotv.app.data.live.IptvLiveBlock.COLOMBIA -> filteredColombia
                    com.zuekotv.app.data.live.IptvLiveBlock.LATAM -> filteredLatam
                    com.zuekotv.app.data.live.IptvLiveBlock.PREMIUM_CUSTOM -> filteredPremium
                }
            }
            val chRowKey = when (ch.block) {
                com.zuekotv.app.data.live.IptvLiveBlock.COLOMBIA -> "neon_spheres_row_colombia"
                com.zuekotv.app.data.live.IptvLiveBlock.LATAM -> "neon_spheres_row_latam"
                com.zuekotv.app.data.live.IptvLiveBlock.PREMIUM_CUSTOM -> "neon_spheres_row_premium"
            }
            val chIdx = pool.indexOfFirst { it.key == ch.key }
            FocusedSphereQuickDeck(
                channel = ch,
                isRefreshing = isRefreshing || isProbingHealth,
                onPlaySignal = { sigIdx ->
                    focusStore?.recordFocusedItem(screenKey, chRowKey, ch.key, chIdx)
                    onPlayChannelSignal(ch, sigIdx, pool)
                },
                onToggleFavorite = { onToggleFavoriteChannel(ch) }
            )
        }

        // 4. 3 Horizontal Rows of Glowing Neon Spheres (Image 5 Exclusive Layout)
        LazyColumn(
            state = hubVerticalState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .zuekoFocusRestorer()
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 14.dp),
            contentPadding = PaddingValues(bottom = if (isTv) 18.dp else 84.dp)
        ) {
            if (filteredColombia.isNotEmpty()) {
                item(key = "neon_spheres_row_colombia") {
                    NeonSphereChannelRow(
                        rowKey = "neon_spheres_row_colombia",
                        screenKey = screenKey,
                        focusRegistry = focusRegistry,
                        rowTitle = "🇨🇴 TV Colombia (${filteredColombia.size})",
                        primaryNeon = ZuekoCyan,
                        secondaryNeon = ZuekoAmber,
                        channels = filteredColombia,
                        activeFocusedKey = activeFocused?.key.orEmpty(),
                        onChannelFocused = { ch ->
                            focusedChannel = ch
                            focusedRowPool = filteredColombia
                        },
                        onChannelClicked = { ch ->
                            onPlayChannelSignal(ch, 0, filteredColombia)
                        }
                    )
                }
            }

            if (filteredLatam.isNotEmpty()) {
                item(key = "neon_spheres_row_latam") {
                    NeonSphereChannelRow(
                        rowKey = "neon_spheres_row_latam",
                        screenKey = screenKey,
                        focusRegistry = focusRegistry,
                        rowTitle = "🌎 TV Latina (${filteredLatam.size})",
                        primaryNeon = ZuekoViolet,
                        secondaryNeon = ZuekoSky,
                        channels = filteredLatam,
                        activeFocusedKey = activeFocused?.key.orEmpty(),
                        onChannelFocused = { ch ->
                            focusedChannel = ch
                            focusedRowPool = filteredLatam
                        },
                        onChannelClicked = { ch ->
                            onPlayChannelSignal(ch, 0, filteredLatam)
                        }
                    )
                }
            }

            if (filteredPremium.isNotEmpty()) {
                item(key = "neon_spheres_row_premium") {
                    NeonSphereChannelRow(
                        rowKey = "neon_spheres_row_premium",
                        screenKey = screenKey,
                        focusRegistry = focusRegistry,
                        rowTitle = "⭐ TV Premium / Personalizada (${filteredPremium.size})",
                        primaryNeon = ZuekoAmber,
                        secondaryNeon = ZuekoEmerald,
                        channels = filteredPremium,
                        activeFocusedKey = activeFocused?.key.orEmpty(),
                        onChannelFocused = { ch ->
                            focusedChannel = ch
                            focusedRowPool = filteredPremium
                        },
                        onChannelClicked = { ch ->
                            onPlayChannelSignal(ch, 0, filteredPremium)
                        }
                    )
                }
            }

            if (filteredColombia.isEmpty() && filteredLatam.isEmpty() && filteredPremium.isEmpty()) {
                item(key = "neon_spheres_empty") {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (isRefreshing) {
                                SaturnOrbitLoader(size = 28.dp)
                            }
                            Text(
                                text = if (isRefreshing) {
                                    "Sincronizando señales de TV Colombia, TV Latina y TV Premium..."
                                } else {
                                    "No hay canales que coincidan con el filtro seleccionado. Prueba '🌎 Todos' o pulsa '↻ Actualizar'."
                                },
                                color = ZuekoTextSecondary,
                                fontSize = 13.sp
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
private fun FocusedSphereQuickDeck(
    channel: MultiBlockChannel,
    isRefreshing: Boolean,
    onPlaySignal: (Int) -> Unit,
    onToggleFavorite: () -> Unit
) {
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        extraOpacityBoost = 0.24f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .border(2.dp, Brush.linearGradient(listOf(ZuekoCyan, ZuekoViolet, ZuekoAmber)), CircleShape)
            ) {
                M3uNeonSphereAsyncImage(
                    imageUrl = channel.logoUrl,
                    title = channel.name,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = channel.name,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (channel.bestQualityLabel.isNotBlank()) {
                        Text(
                            text = channel.bestQualityLabel,
                            color = ZuekoEmerald,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp
                        )
                    }
                    if (isRefreshing) {
                        SaturnOrbitLoader(size = 16.dp)
                    }
                }
                val ccTag = channel.countryCode.takeIf { it.isNotBlank() }?.let { "$it • " }.orEmpty()
                Text(
                    text = "${channel.block.badgeLabel} • $ccTag${channel.genre.label} • ${channel.activeSignalsCount}/${channel.signals.size} señales activas",
                    color = ZuekoSky,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlassButton(
                    text = "Reproducir",
                    icon = Icons.Default.PlayArrow,
                    accent = true,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    onClick = { onPlaySignal(0) }
                )

                channel.signals.take(3).forEachIndexed { idx, sig ->
                    GlassFilterChip(
                        label = if (sig.isDead) "Señal ${idx + 1} (6h off)" else "Señal ${idx + 1}",
                        selected = idx == 0 && !sig.isDead,
                        onClick = { onPlaySignal(idx) }
                    )
                }

                GlassButton(
                    text = "Favorito",
                    icon = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    accent = channel.isFavorite,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                    onClick = onToggleFavorite
                )
            }
        }
    }
}

@Composable
private fun NeonSphereChannelRow(
    rowKey: String,
    screenKey: String,
    focusRegistry: ScreenFocusRegistry,
    rowTitle: String,
    primaryNeon: Color,
    secondaryNeon: Color,
    channels: List<MultiBlockChannel>,
    activeFocusedKey: String,
    onChannelFocused: (MultiBlockChannel) -> Unit,
    onChannelClicked: (MultiBlockChannel) -> Unit
) {
    val isTv = LocalIsTvDevice.current
    val baseSize = if (isTv) 96.dp else 104.dp
    val focusStore = LocalNavigationFocusMemory.current
    val rowListState = rememberPersistedLazyListState("m3u_hub_h_$rowKey", focusStore)
    RegisterRowListState(focusRegistry, rowKey, rowListState)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = rowTitle,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (isTv) 13.5.sp else 15.sp,
            modifier = Modifier.padding(start = 6.dp)
        )

        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle glowing orbital HUD connector line behind the neon spheres (Image 5)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(baseSize + 18.dp)
            ) {
                val y = size.height * 0.46f
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            primaryNeon.copy(alpha = 0.34f),
                            secondaryNeon.copy(alpha = 0.34f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2f
                )
            }

            LazyRow(
                state = rowListState,
                horizontalArrangement = Arrangement.spacedBy(if (isTv) 16.dp else 18.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGroup()
            ) {
                itemsIndexed(
                    items = channels,
                    key = { idx, ch -> "${ch.key}_$idx" },
                    contentType = { _, _ -> "m3u_sphere" }
                ) { idx, ch ->
                    var isFocused by remember { mutableStateOf(false) }
                    val interactionSource = remember { MutableInteractionSource() }
                    val isExpanded = isFocused || ch.key == activeFocusedKey
                    val scaleMod = if (isTv) {
                        Modifier
                    } else {
                        val scale by animateFloatAsState(
                            targetValue = if (isFocused) 1.18f else if (ch.key == activeFocusedKey) 1.07f else 1.0f,
                            animationSpec = tween(durationMillis = 160),
                            label = "neon_sphere_scale"
                        )
                        Modifier.graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                    }
                    val rimA = if (idx % 2 == 0) primaryNeon else secondaryNeon
                    val rimB = if (idx % 2 == 0) secondaryNeon else ZuekoViolet

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .width(baseSize + 20.dp)
                            .zIndex(if (isFocused) 20f else 1f)
                            .then(scaleMod)
                            .bindFocusMemoryItem(
                                registry = focusRegistry,
                                store = focusStore,
                                screenKey = screenKey,
                                rowKey = rowKey,
                                itemId = ch.key,
                                itemIndex = idx
                            )
                            .onFocusChanged { st ->
                                val f = st.isFocused
                                isFocused = f
                                if (f) {
                                    onChannelFocused(ch)
                                }
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                focusStore?.recordFocusedItem(screenKey, rowKey, ch.key, idx)
                                onChannelFocused(ch)
                                onChannelClicked(ch)
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(baseSize + 14.dp)
                        ) {
                            // Outer HUD neon ring (constant 2.dp stroke on Android TV — zero thickness oscillation)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension * 0.48f
                                val strokePx = if (isTv) 2.dp.toPx() else if (isFocused) 3.4f else 1.5f
                                if (isTv) {
                                    drawCircle(
                                        color = if (isFocused) ZuekoCyan else rimA.copy(alpha = 0.42f),
                                        radius = r,
                                        style = Stroke(width = strokePx)
                                    )
                                } else {
                                    drawCircle(
                                        brush = Brush.sweepGradient(
                                            listOf(rimA, rimB, Color.White.copy(alpha = if (isExpanded) 0.9f else 0.3f), rimA)
                                        ),
                                        radius = r,
                                        style = Stroke(width = strokePx)
                                    )
                                    if (isFocused) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(rimA.copy(alpha = 0.28f), Color.Transparent)
                                            ),
                                            radius = r * 1.12f
                                        )
                                    }
                                }
                            }

                            // Inner circular glass channel sphere (constant 2.dp solid neon border on Android TV)
                            Box(
                                modifier = Modifier
                                    .size(baseSize - 4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(Color(0xFF151E3D), Color(0xFF070B1A))
                                        )
                                    )
                                    .border(
                                        width = 2.dp,
                                        brush = if (isTv) {
                                            SolidColor(if (isFocused) ZuekoCyan else rimA.copy(alpha = 0.58f))
                                        } else {
                                            Brush.linearGradient(listOf(rimA, rimB))
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                M3uNeonSphereAsyncImage(
                                    imageUrl = ch.logoUrl,
                                    title = ch.name,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Glassy inner rim highlight
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Transparent,
                                                    rimA.copy(alpha = 0.24f)
                                                )
                                            )
                                        )
                                )
                            }

                            // Multi-signal & favorite mini-indicator badges
                            if (ch.signals.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xE6080E22))
                                        .border(1.dp, rimA, RoundedCornerShape(50))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "${ch.signals.size}x",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 8.5.sp
                                    )
                                }
                            }
                            if (ch.isFavorite) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .clip(CircleShape)
                                        .background(Color(0xE6080E22))
                                        .padding(3.dp)
                                ) {
                                    Text("★", color = ZuekoAmber, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        Text(
                            text = ch.name,
                            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.88f),
                            fontWeight = if (isFocused) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================================
// v1.4.2 PRO — UNIFIED NEON SPHERES & REAL `group-title` FOLDERS FOR ALL USER-ADDED M3U TABS
// (TV en Vivo, Películas M3U, Series M3U & Favoritos M3U — ZERO rectangular grids in M3U)
// ============================================================================================

@Immutable
data class M3uNeonSphereEntry(
    val key: String,
    val title: String,
    val folderName: String,
    val artworkUrl: String,
    val badgeText: String,
    val subtitleText: String,
    val isFavorite: Boolean = false,
    val mediaItem: MediaItemEntity? = null,
    val seriesGroup: SeriesGroupSummary? = null,
    val playlistId: Long = mediaItem?.sourceId ?: seriesGroup?.sourceId ?: 0L,
    val playlistName: String = "",
    val rawGroupTitle: String = folderName,
    val folderToken: String = com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine.buildIsolatedFolderToken(
        playlistId = mediaItem?.sourceId ?: seriesGroup?.sourceId ?: 0L,
        rawGroupTitle = folderName
    )
) {
    val id: String get() = key
}

@Immutable
data class M3uNeonFolderRow(
    val folderName: String,
    val items: List<M3uNeonSphereEntry>,
    val paletteIndex: Int,
    val playlistId: Long = items.firstOrNull()?.playlistId ?: 0L,
    val rawGroupTitle: String = items.firstOrNull()?.rawGroupTitle ?: folderName,
    val folderToken: String = items.firstOrNull()?.folderToken
        ?: com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine.buildIsolatedFolderToken(0L, folderName),
    val totalItemCount: Int = items.size
) {
    val hasMoreItems: Boolean get() = totalItemCount > items.size
    val hiddenMoreCount: Int get() = (totalItemCount - items.size).coerceAtLeast(0)
    val groupName: String get() = "m3u_sphere_folder_$folderToken"
}

@Immutable
data class M3uGroupedTabSnapshot(
    val subFilter: M3uExclusiveSubFilter = M3uExclusiveSubFilter.LIVE_TV,
    val viewingDeadFolder: Boolean = false,
    val tabStorageKey: String = "",
    val folderMemoryScopeKey: String = "",
    val totalEntriesCount: Int = 0,
    val searchQuery: String = "",
    val selectedFolder: String = M3uFolderGroupingEngine.ALL_FOLDERS_CHIP,
    val folderChips: List<Pair<String, Int>> = emptyList(),
    val folderRows: List<M3uNeonFolderRow> = emptyList()
)

object M3uFolderGroupingEngine {
    const val ALL_FOLDERS_CHIP = "Todas"
    const val MAX_ROW_ITEMS_IN_ALL_VIEW = 35

    fun preserveFolderName(rawGroupTitle: String): String {
        val trimmed = rawGroupTitle.trim()
        return if (trimmed.isNotEmpty()) trimmed else "General"
    }

    fun shouldHideDefaultPublicIptvRows(
        subFilter: M3uExclusiveSubFilter,
        userM3uSourceCount: Int,
        userLiveChannelCount: Int,
        viewingDeadFolder: Boolean = false
    ): Boolean {
        if (viewingDeadFolder) return true
        return when (subFilter) {
            M3uExclusiveSubFilter.MOVIES_M3U,
            M3uExclusiveSubFilter.SERIES_M3U,
            M3uExclusiveSubFilter.FAVORITES_M3U -> true
            M3uExclusiveSubFilter.LIVE_TV -> userM3uSourceCount > 0 || userLiveChannelCount > 0
            M3uExclusiveSubFilter.TV_COLOMBIA -> false
        }
    }

    private fun resolveUniquePlaylistPrefixMap(
        distinctIds: Set<Long>,
        playlistNamesById: Map<Long, String>
    ): Map<Long, String> {
        if (distinctIds.size <= 1) {
            return distinctIds.associateWith { id -> playlistNamesById[id]?.trim().orEmpty() }
        }
        val rawNames = distinctIds.associateWith { id ->
            playlistNamesById[id]?.trim()?.takeIf { it.isNotBlank() } ?: "Lista #$id"
        }
        val countsByLower = rawNames.values.groupingBy { it.lowercase() }.eachCount()
        return rawNames.mapValues { (id, label) ->
            if ((countsByLower[label.lowercase()] ?: 0) > 1) "$label (#$id)" else label
        }
    }

    fun fromMediaItems(
        items: List<MediaItemEntity>,
        epgMap: Map<String, ChannelEpgNowNext> = emptyMap(),
        playlistNamesById: Map<Long, String> = emptyMap()
    ): List<M3uNeonSphereEntry> {
        val distinctIds = items.asSequence().map { it.sourceId }.toSet()
        val multiPlaylistView = distinctIds.size > 1
        val prefixById = resolveUniquePlaylistPrefixMap(distinctIds, playlistNamesById)
        val seenKeys = HashSet<String>(items.size * 2 + 4)
        val out = ArrayList<M3uNeonSphereEntry>(items.size)
        for (item in items) {
            val clean = item.cleanTitle.ifBlank { item.title }
            val rawGroup = preserveFolderName(item.category)
            val plName = prefixById[item.sourceId].orEmpty()
            val folderDisplay = com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine.formatIsolatedFolderDisplayTitle(
                rawGroupTitle = rawGroup,
                playlistName = plName,
                multiPlaylistView = multiPlaylistView
            )
            val folderToken = com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine.buildIsolatedFolderToken(
                playlistId = item.sourceId,
                rawGroupTitle = rawGroup
            )
            val badge = when (item.mediaType) {
                MediaType.LIVE -> "EN VIVO"
                MediaType.MOVIE -> item.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                    ?: item.year.takeIf { it.isNotBlank() }
                    ?: "VOD"
                MediaType.SERIES -> "T${item.seasonNumber.coerceAtLeast(1)}E${item.episodeNumber.coerceAtLeast(1)}"
            }
            val sub = when (item.mediaType) {
                MediaType.LIVE -> {
                    val epgKey = item.epgChannelId.ifBlank { clean }.lowercase()
                    val epgProg = (epgMap[epgKey] ?: epgMap[item.title.lowercase()])?.current?.title
                    epgProg?.takeIf { it.isNotBlank() } ?: folderDisplay
                }
                else -> listOfNotNull(
                    folderDisplay,
                    item.year.takeIf { it.isNotBlank() },
                    item.genre.takeIf { it.isNotBlank() && !it.equals(rawGroup, ignoreCase = true) }
                ).joinToString(" • ")
            }
            val baseKey = item.streamKey.ifBlank { "m3u_${item.sourceId}_${out.size}" }
            val uniqueKey = if (seenKeys.add(baseKey)) baseKey else {
                val dup = "${baseKey}_dup_${out.size}"
                seenKeys.add(dup)
                dup
            }
            out.add(
                M3uNeonSphereEntry(
                    key = uniqueKey,
                    title = clean,
                    folderName = folderDisplay,
                    artworkUrl = item.logoUrl,
                    badgeText = badge,
                    subtitleText = sub,
                    isFavorite = item.isFavorite,
                    mediaItem = item,
                    seriesGroup = null,
                    playlistId = item.sourceId,
                    playlistName = plName,
                    rawGroupTitle = rawGroup,
                    folderToken = folderToken
                )
            )
        }
        return out
    }

    fun fromSeriesGroups(
        groups: List<SeriesGroupSummary>,
        playlistNamesById: Map<Long, String> = emptyMap()
    ): List<M3uNeonSphereEntry> {
        val distinctIds = groups.asSequence().map { it.sourceId }.toSet()
        val multiPlaylistView = distinctIds.size > 1
        val prefixById = resolveUniquePlaylistPrefixMap(distinctIds, playlistNamesById)
        val seenKeys = HashSet<String>(groups.size * 2 + 4)
        val out = ArrayList<M3uNeonSphereEntry>(groups.size)
        for (grp in groups) {
            val rawGroup = preserveFolderName(grp.category)
            val plName = prefixById[grp.sourceId].orEmpty()
            val folderDisplay = com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine.formatIsolatedFolderDisplayTitle(
                rawGroupTitle = rawGroup,
                playlistName = plName,
                multiPlaylistView = multiPlaylistView
            )
            val folderToken = com.zuekotv.app.data.m3u.M3uPlaylistIsolationEngine.buildIsolatedFolderToken(
                playlistId = grp.sourceId,
                rawGroupTitle = rawGroup
            )
            val badge = when {
                grp.rating.isNotBlank() -> "★ ${grp.rating}"
                grp.episodeCount > 1 -> "${grp.episodeCount} eps"
                else -> "SERIE"
            }
            val sub = listOfNotNull(
                folderDisplay,
                "${grp.episodeCount} episodios",
                grp.genre.takeIf { it.isNotBlank() && !it.equals(rawGroup, ignoreCase = true) }
            ).joinToString(" • ")
            val baseKey = "series_${grp.sourceId}_${grp.representativeKey}_${grp.seriesName}"
            val uniqueKey = if (seenKeys.add(baseKey)) baseKey else {
                val dup = "${baseKey}_dup_${out.size}"
                seenKeys.add(dup)
                dup
            }
            out.add(
                M3uNeonSphereEntry(
                    key = uniqueKey,
                    title = grp.seriesName,
                    folderName = folderDisplay,
                    artworkUrl = grp.posterUrl,
                    badgeText = badge,
                    subtitleText = sub,
                    isFavorite = false,
                    mediaItem = null,
                    seriesGroup = grp,
                    playlistId = grp.sourceId,
                    playlistName = plName,
                    rawGroupTitle = rawGroup,
                    folderToken = folderToken
                )
            )
        }
        return out
    }

    /**
     * Generates dynamic horizontal Folder Chips starting with `"Todas"` followed by each isolated
     * `(playlistId, group-title)` folder in natural playlist order with its item count.
     */
    fun buildDynamicFolderChips(entries: List<M3uNeonSphereEntry>): List<Pair<String, Int>> {
        if (entries.isEmpty()) return listOf(ALL_FOLDERS_CHIP to 0)
        val countsByToken = LinkedHashMap<String, Pair<String, Int>>()
        for (entry in entries) {
            val folder = preserveFolderName(entry.folderName)
            val prev = countsByToken[entry.folderToken]
            countsByToken[entry.folderToken] = folder to ((prev?.second ?: 0) + 1)
        }
        val chips = ArrayList<Pair<String, Int>>(countsByToken.size + 1)
        chips.add(ALL_FOLDERS_CHIP to entries.size)
        for ((_, pair) in countsByToken) {
            chips.add(pair)
        }
        return chips
    }

    /**
     * Filters by search query and active `group-title` chip, returning horizontal Neon Sphere rows
     * strictly grouped by isolated `(playlistId, group-title)` `folderToken`.
     * In `"Todas"` view, caps each horizontal row at the first [MAX_ROW_ITEMS_IN_ALL_VIEW] (35) items
     * while preserving `totalItemCount` for the trailing `"Ver todos en esta carpeta"` sphere.
     */
    fun buildFolderRows(
        entries: List<M3uNeonSphereEntry>,
        selectedFolder: String,
        searchQuery: String,
        capInAllFoldersView: Boolean = true
    ): List<M3uNeonFolderRow> {
        val q = searchQuery.trim()
        val searched = if (q.length < 2) {
            entries
        } else {
            entries.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.folderName.contains(q, ignoreCase = true) ||
                    it.rawGroupTitle.contains(q, ignoreCase = true) ||
                    it.subtitleText.contains(q, ignoreCase = true)
            }
        }
        val isAllFoldersView = selectedFolder.isBlank() || selectedFolder == ALL_FOLDERS_CHIP
        val filtered = if (isAllFoldersView) {
            searched
        } else {
            searched.filter { it.folderName == selectedFolder || it.rawGroupTitle == selectedFolder }
        }
        if (filtered.isEmpty()) return emptyList()

        val grouped = LinkedHashMap<String, ArrayList<M3uNeonSphereEntry>>()
        for (entry in filtered) {
            grouped.getOrPut(entry.folderToken) { ArrayList() }.add(entry)
        }
        val rows = ArrayList<M3uNeonFolderRow>(grouped.size)
        var idx = 0
        for ((token, list) in grouped) {
            val sample = list.first()
            val fullSize = list.size
            val visibleItems: List<M3uNeonSphereEntry> = if (
                isAllFoldersView &&
                capInAllFoldersView &&
                fullSize > MAX_ROW_ITEMS_IN_ALL_VIEW
            ) {
                ArrayList(list.subList(0, MAX_ROW_ITEMS_IN_ALL_VIEW))
            } else {
                list
            }
            rows.add(
                M3uNeonFolderRow(
                    folderName = sample.folderName,
                    items = visibleItems,
                    paletteIndex = idx++,
                    playlistId = sample.playlistId,
                    rawGroupTitle = sample.rawGroupTitle,
                    folderToken = token,
                    totalItemCount = fullSize
                )
            )
        }
        return rows
    }

    /**
     * Pure worker-thread builder executed on `Dispatchers.Default` inside `MainViewModel`
     * so all `group-title` chip extraction, search filtering, and 35-item row slicing happen off the Main Thread.
     */
    fun buildPreGroupedTabSnapshot(
        subFilter: M3uExclusiveSubFilter,
        viewingDeadFolder: Boolean,
        tabStorageKey: String,
        folderMemoryScopeKey: String,
        entries: List<M3uNeonSphereEntry>,
        requestedSelectedFolder: String,
        searchQuery: String
    ): M3uGroupedTabSnapshot {
        if (entries.isEmpty()) {
            return M3uGroupedTabSnapshot(
                subFilter = subFilter,
                viewingDeadFolder = viewingDeadFolder,
                tabStorageKey = tabStorageKey,
                folderMemoryScopeKey = folderMemoryScopeKey,
                totalEntriesCount = 0,
                searchQuery = searchQuery,
                selectedFolder = ALL_FOLDERS_CHIP,
                folderChips = listOf(ALL_FOLDERS_CHIP to 0),
                folderRows = emptyList()
            )
        }
        val chips = buildDynamicFolderChips(entries)
        val safeFolder = if (requestedSelectedFolder.isBlank() || requestedSelectedFolder == ALL_FOLDERS_CHIP) {
            ALL_FOLDERS_CHIP
        } else if (chips.any { it.first == requestedSelectedFolder }) {
            requestedSelectedFolder
        } else {
            ALL_FOLDERS_CHIP
        }
        val rows = buildFolderRows(
            entries = entries,
            selectedFolder = safeFolder,
            searchQuery = searchQuery,
            capInAllFoldersView = true
        )
        return M3uGroupedTabSnapshot(
            subFilter = subFilter,
            viewingDeadFolder = viewingDeadFolder,
            tabStorageKey = tabStorageKey,
            folderMemoryScopeKey = folderMemoryScopeKey,
            totalEntriesCount = entries.size,
            searchQuery = searchQuery,
            selectedFolder = safeFolder,
            folderChips = chips,
            folderRows = rows
        )
    }
}

private val FOLDER_NEON_PALETTES: List<Pair<Color, Color>> = listOf(
    ZuekoCyan to ZuekoSky,
    ZuekoViolet to ZuekoCyan,
    ZuekoAmber to ZuekoViolet,
    ZuekoEmerald to ZuekoCyan,
    ZuekoSky to ZuekoAmber,
    ZuekoRose to ZuekoViolet
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun M3uAddedListNeonSpheresView(
    entries: List<M3uNeonSphereEntry> = emptyList(),
    searchQuery: String,
    emptyMessage: String,
    inDeadFolder: Boolean = false,
    preGroupedSnapshot: M3uGroupedTabSnapshot? = null,
    onSelectFolderExternal: ((String) -> Unit)? = null,
    onAddM3uList: (() -> Unit)? = null,
    onOpenPlaylistManager: (() -> Unit)? = null,
    onPrimaryAction: (M3uNeonSphereEntry) -> Unit,
    onViewDetails: ((MediaItemEntity) -> Unit)? = null,
    onToggleFavorite: ((MediaItemEntity) -> Unit)? = null,
    onToggleDeadSignal: ((MediaItemEntity) -> Unit)? = null,
    tabStorageKey: String = "screen_m3u_added_default",
    folderMemoryScopeKey: String = tabStorageKey,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    val focusStore = LocalNavigationFocusMemory.current
    val focusRegistry = rememberScreenFocusRegistry(tabStorageKey)

    val usePreGrouped = preGroupedSnapshot != null &&
        preGroupedSnapshot.folderMemoryScopeKey == folderMemoryScopeKey

    var localSelectedFolder by remember(folderMemoryScopeKey) {
        mutableStateOf(
            focusStore?.getSelectedM3uFolder(folderMemoryScopeKey)
                ?: M3uFolderGroupingEngine.ALL_FOLDERS_CHIP
        )
    }

    val folderChips = if (usePreGrouped) {
        preGroupedSnapshot!!.folderChips
    } else {
        remember(entries) {
            M3uFolderGroupingEngine.buildDynamicFolderChips(entries)
        }
    }

    val safeSelectedFolder = if (usePreGrouped) {
        preGroupedSnapshot!!.selectedFolder
    } else {
        remember(localSelectedFolder, folderChips, folderMemoryScopeKey) {
            if (focusStore != null) {
                focusStore.resolveActiveM3uFolder(folderMemoryScopeKey, folderChips)
            } else {
                if (folderChips.any { it.first == localSelectedFolder }) localSelectedFolder
                else M3uFolderGroupingEngine.ALL_FOLDERS_CHIP
            }
        }
    }

    val selectM3uFolder: (String) -> Unit = { nextFolder ->
        val clean = nextFolder.ifBlank { M3uFolderGroupingEngine.ALL_FOLDERS_CHIP }
        localSelectedFolder = clean
        focusStore?.setSelectedM3uFolder(folderMemoryScopeKey, clean)
        onSelectFolderExternal?.invoke(clean)
    }

    val folderRows = if (usePreGrouped) {
        preGroupedSnapshot!!.folderRows
    } else {
        remember(entries, safeSelectedFolder, searchQuery) {
            M3uFolderGroupingEngine.buildFolderRows(
                entries = entries,
                selectedFolder = safeSelectedFolder,
                searchQuery = searchQuery,
                capInAllFoldersView = true
            )
        }
    }

    val totalAvailableCount = if (usePreGrouped) {
        preGroupedSnapshot!!.totalEntriesCount
    } else {
        entries.size
    }

    val firstEntry = remember(folderRows) {
        folderRows.firstOrNull()?.items?.firstOrNull()
    }
    var focusedEntry by remember(tabStorageKey, safeSelectedFolder) {
        val lastId = focusStore?.getLastFocus(tabStorageKey)?.itemId.orEmpty()
        val matched = if (lastId.isNotBlank()) {
            folderRows.asSequence().flatMap { it.items.asSequence() }.firstOrNull { it.key == lastId }
        } else null
        mutableStateOf(matched ?: firstEntry)
    }
    LaunchedEffect(folderRows) {
        val curKey = focusedEntry?.key
        val stillPresent = curKey != null && folderRows.any { r -> r.items.any { it.key == curKey } }
        if (!stillPresent) {
            val lastId = focusStore?.getLastFocus(tabStorageKey)?.itemId.orEmpty()
            val matched = if (lastId.isNotBlank()) {
                folderRows.asSequence().flatMap { it.items.asSequence() }.firstOrNull { it.key == lastId }
            } else null
            focusedEntry = matched ?: folderRows.firstOrNull()?.items?.firstOrNull()
        }
    }
    val activeFocused = focusedEntry ?: firstEntry

    val folderChipsListState = rememberPersistedLazyListState(
        listKey = "m3u_added_chips_$tabStorageKey",
        store = focusStore
    )
    val folderVerticalListState = rememberPersistedLazyListState(
        listKey = "m3u_added_v_${tabStorageKey}_$safeSelectedFolder",
        store = focusStore
    )

    LaunchScreenFocusRestoration(
        screenKey = tabStorageKey,
        registry = focusRegistry,
        store = focusStore,
        verticalListState = folderVerticalListState,
        verticalRowIndexResolver = { rKey ->
            folderRows.indexOfFirst { it.groupName == rKey }
        }
    )

    if (totalAvailableCount == 0) {
        GlassPanel(
            shape = RoundedCornerShape(22.dp),
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = emptyMessage,
                    color = ZuekoTextSecondary,
                    fontSize = 13.5.sp,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onOpenPlaylistManager != null && !inDeadFolder) {
                        GlassButton(
                            text = "Activar Listas",
                            icon = ZuekoIcons.Playlists,
                            onClick = onOpenPlaylistManager
                        )
                    }
                    if (onAddM3uList != null && !inDeadFolder) {
                        GlassButton(
                            text = "Añadir Lista M3U",
                            icon = Icons.Default.Add,
                            accent = true,
                            onClick = onAddM3uList
                        )
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 9.dp)
    ) {
        // 1. Dynamic Real `group-title` Folder Chips Bar ("Todas" + exact playlist group-title folders)
        LazyRow(
            state = folderChipsListState,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .focusGroup()
        ) {
            items(
                items = folderChips,
                key = { (folder, _) -> "m3u_grp_chip_$folder" },
                contentType = { "m3u_folder_chip" }
            ) { (folder, count) ->
                val label = if (folder == M3uFolderGroupingEngine.ALL_FOLDERS_CHIP) {
                    "📁 Todas ($count)"
                } else {
                    "📁 $folder ($count)"
                }
                GlassFilterChip(
                    label = label,
                    selected = safeSelectedFolder == folder,
                    onClick = { selectM3uFolder(folder) }
                )
            }
        }

        // 2. Focused Neon Sphere Quick Action Deck (fixed height on TV so vertical list never shifts)
        if (activeFocused != null) {
            val item = activeFocused.mediaItem
            val grp = activeFocused.seriesGroup
            val activeRowKey = "m3u_sphere_folder_${activeFocused.folderToken}"
            val recordActiveFocusBeforeOpen: () -> Unit = {
                val matchingRow = folderRows.firstOrNull { it.folderToken == activeFocused.folderToken }
                val itemIdx = matchingRow?.items?.indexOfFirst { it.key == activeFocused.key } ?: -1
                focusStore?.recordFocusedItem(tabStorageKey, activeRowKey, activeFocused.key, itemIdx)
            }
            GlassPanel(
                shape = RoundedCornerShape(22.dp),
                extraOpacityBoost = 0.24f,
                modifier = if (isTv) {
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                } else {
                    Modifier.fillMaxWidth()
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = if (isTv) 7.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isTv) 48.dp else 54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A1026))
                            .border(
                                width = 2.dp,
                                brush = Brush.sweepGradient(listOf(ZuekoCyan, ZuekoViolet, ZuekoAmber, ZuekoCyan)),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        M3uNeonSphereAsyncImage(
                            imageUrl = activeFocused.artworkUrl,
                            title = activeFocused.title,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = activeFocused.title,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isTv) 15.5.sp else 17.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(ZuekoCyan.copy(alpha = 0.16f))
                                    .border(1.dp, ZuekoCyan.copy(alpha = 0.55f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "📁 ${activeFocused.folderName}",
                                    color = ZuekoCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = activeFocused.subtitleText,
                            color = ZuekoTextSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GlassButton(
                            text = if (grp != null) "Ver episodios (${grp.episodeCount})" else "Reproducir",
                            icon = Icons.Default.PlayArrow,
                            accent = true,
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp),
                            onClick = {
                                recordActiveFocusBeforeOpen()
                                onPrimaryAction(activeFocused)
                            }
                        )
                        if (item != null && item.mediaType == MediaType.MOVIE && onViewDetails != null) {
                            GlassButton(
                                text = "Ver ficha",
                                icon = Icons.Default.Info,
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                                onClick = {
                                    recordActiveFocusBeforeOpen()
                                    onViewDetails(item)
                                }
                            )
                        }
                        if (item != null && onToggleFavorite != null) {
                            GlassButton(
                                text = if (item.isFavorite) "Favorito ✓" else "Favorito",
                                icon = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                accent = item.isFavorite,
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                                onClick = { onToggleFavorite(item) }
                            )
                        }
                        if (item != null && item.mediaType == MediaType.LIVE && onToggleDeadSignal != null) {
                            GlassButton(
                                text = if (inDeadFolder) "Restaurar" else "Caído",
                                icon = if (inDeadFolder) Icons.Default.Refresh else ZuekoIcons.SignalOff,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                onClick = { onToggleDeadSignal(item) }
                            )
                        }
                    }
                }
            }
        }

        // 3. Folder-Grouped Horizontal Rows of Neon Spheres (D-Pad always scrolls down smoothly)
        if (folderRows.isEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Sin resultados en \"$safeSelectedFolder\" para \"$searchQuery\".",
                    color = ZuekoTextSecondary,
                    modifier = Modifier.padding(18.dp)
                )
            }
        } else {
            LazyColumn(
                state = folderVerticalListState,
                modifier = Modifier
                    .fillMaxSize()
                    .zuekoFocusRestorer(),
                verticalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 14.dp),
                contentPadding = PaddingValues(bottom = if (isTv) 28.dp else 88.dp)
            ) {
                items(
                    items = folderRows,
                    key = { row -> row.groupName },
                    contentType = { "m3u_row" }
                ) { row ->
                    val folderRowKey = row.groupName
                    val (primaryNeon, secondaryNeon) = FOLDER_NEON_PALETTES[row.paletteIndex % FOLDER_NEON_PALETTES.size]
                    M3uUserFolderNeonSpheresRow(
                        rowKey = folderRowKey,
                        screenKey = tabStorageKey,
                        focusRegistry = focusRegistry,
                        folderName = row.folderName,
                        items = row.items,
                        totalItemCount = row.totalItemCount,
                        hasMoreItems = row.hasMoreItems,
                        primaryNeon = primaryNeon,
                        secondaryNeon = secondaryNeon,
                        activeFocusedKey = activeFocused?.key.orEmpty(),
                        onSelectFolderOnly = {
                            selectM3uFolder(
                                if (safeSelectedFolder == row.folderName) {
                                    M3uFolderGroupingEngine.ALL_FOLDERS_CHIP
                                } else {
                                    row.folderName
                                }
                            )
                        },
                        onEntryFocused = { focusedEntry = it },
                        onEntryClicked = { entry ->
                            focusedEntry = entry
                            onPrimaryAction(entry)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun M3uUserFolderNeonSpheresRow(
    rowKey: String,
    screenKey: String,
    focusRegistry: ScreenFocusRegistry,
    folderName: String,
    items: List<M3uNeonSphereEntry>,
    totalItemCount: Int = items.size,
    hasMoreItems: Boolean = false,
    primaryNeon: Color,
    secondaryNeon: Color,
    activeFocusedKey: String,
    onSelectFolderOnly: () -> Unit,
    onEntryFocused: (M3uNeonSphereEntry) -> Unit,
    onEntryClicked: (M3uNeonSphereEntry) -> Unit
) {
    val isTv = LocalIsTvDevice.current
    val baseSize = if (isTv) 86.dp else 94.dp
    val focusStore = LocalNavigationFocusMemory.current
    val rowListState = rememberPersistedLazyListState(
        listKey = "m3u_folder_h_${screenKey}_$rowKey",
        store = focusStore
    )
    RegisterRowListState(focusRegistry, rowKey, rowListState)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(primaryNeon)
            )
            Text(
                text = folderName,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (isTv) 14.5.sp else 15.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (hasMoreItems) "(${items.size}/$totalItemCount)" else "($totalItemCount)",
                color = primaryNeon,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                modifier = if (isTv) {
                    Modifier.focusProperties { canFocus = false }
                } else {
                    Modifier.clickable { onSelectFolderOnly() }
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) 130.dp else 142.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val y = size.height * 0.44f
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            primaryNeon.copy(alpha = 0.34f),
                            secondaryNeon.copy(alpha = 0.34f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2f
                )
            }

            LazyRow(
                state = rowListState,
                horizontalArrangement = Arrangement.spacedBy(if (isTv) 16.dp else 18.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGroup()
            ) {
                itemsIndexed(
                    items = items,
                    key = { _, entry -> entry.id },
                    contentType = { _, _ -> "m3u_sphere" }
                ) { idx, entry ->
                    var isFocused by remember { mutableStateOf(false) }
                    val interactionSource = remember { MutableInteractionSource() }
                    val isExpanded = isFocused || entry.key == activeFocusedKey
                    val scaleMod = if (isTv) {
                        Modifier
                    } else {
                        val scale by animateFloatAsState(
                            targetValue = if (isFocused) 1.18f else if (entry.key == activeFocusedKey) 1.07f else 1.0f,
                            animationSpec = tween(durationMillis = 150),
                            label = "m3u_user_sphere_scale"
                        )
                        Modifier.graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                    }
                    val rimA = if (idx % 2 == 0) primaryNeon else secondaryNeon
                    val rimB = if (idx % 2 == 0) secondaryNeon else ZuekoViolet

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .width(baseSize + 22.dp)
                            .zIndex(if (isFocused) 20f else 1f)
                            .then(scaleMod)
                            .bindFocusMemoryItem(
                                registry = focusRegistry,
                                store = focusStore,
                                screenKey = screenKey,
                                rowKey = rowKey,
                                itemId = entry.key,
                                itemIndex = idx
                            )
                            .onFocusChanged { st ->
                                val f = st.isFocused
                                isFocused = f
                                if (f) {
                                    onEntryFocused(entry)
                                }
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                focusStore?.recordFocusedItem(screenKey, rowKey, entry.key, idx)
                                onEntryFocused(entry)
                                onEntryClicked(entry)
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(baseSize + 14.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension * 0.48f
                                val strokePx = if (isTv) 2.dp.toPx() else if (isFocused) 3.4f else 1.5f
                                if (isTv) {
                                    drawCircle(
                                        color = if (isFocused) ZuekoCyan else rimA.copy(alpha = 0.42f),
                                        radius = r,
                                        style = Stroke(width = strokePx)
                                    )
                                } else {
                                    drawCircle(
                                        brush = Brush.sweepGradient(
                                            listOf(rimA, rimB, Color.White.copy(alpha = if (isExpanded) 0.92f else 0.3f), rimA)
                                        ),
                                        radius = r,
                                        style = Stroke(width = strokePx)
                                    )
                                    if (isFocused) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(rimA.copy(alpha = 0.30f), Color.Transparent)
                                            ),
                                            radius = r * 1.12f
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(baseSize - 4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(Color(0xFF151E3D), Color(0xFF070B1A))
                                        )
                                    )
                                    .border(
                                        width = 2.dp,
                                        brush = if (isTv) {
                                            SolidColor(if (isFocused) ZuekoCyan else rimA.copy(alpha = 0.58f))
                                        } else {
                                            Brush.linearGradient(listOf(rimA, rimB))
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                M3uNeonSphereAsyncImage(
                                    imageUrl = entry.artworkUrl,
                                    title = entry.title,
                                    modifier = Modifier.fillMaxSize()
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Transparent,
                                                    rimA.copy(alpha = 0.24f)
                                                )
                                            )
                                        )
                                )
                            }

                            if (entry.badgeText.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xE6080E22))
                                        .border(1.dp, rimA, RoundedCornerShape(50))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = entry.badgeText,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 8.sp,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (entry.isFavorite) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .clip(CircleShape)
                                        .background(Color(0xE6080E22))
                                        .padding(3.dp)
                                ) {
                                    Text("★", color = ZuekoAmber, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        Text(
                            text = entry.title,
                            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.88f),
                            fontWeight = if (isTv) FontWeight.SemiBold else if (isFocused) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Final Neon Sphere in `"Todas"` view when folder has > 35 elements: "Ver todos en esta carpeta"
                if (hasMoreItems) {
                    val remainingCount = (totalItemCount - items.size).coerceAtLeast(1)
                    item(
                        key = "ver_todos_$rowKey",
                        contentType = "m3u_sphere"
                    ) {
                        M3uSeeAllInFolderNeonSphere(
                            remainingCount = remainingCount,
                            totalCount = totalItemCount,
                            primaryNeon = primaryNeon,
                            secondaryNeon = secondaryNeon,
                            baseSize = baseSize,
                            onClick = onSelectFolderOnly
                        )
                    }
                }
            }
        }
    }
}

/**
 * Trailing Neon Sphere rendered at index 35 in `"Todas"` view so the user can open all items of that `group-title` folder.
 */
@Composable
private fun M3uSeeAllInFolderNeonSphere(
    remainingCount: Int,
    totalCount: Int,
    primaryNeon: Color,
    secondaryNeon: Color,
    baseSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val isTv = LocalIsTvDevice.current
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .width(baseSize + 26.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(baseSize + 14.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.48f
                val strokePx = if (isTv) 2.dp.toPx() else if (isFocused) 3.4f else 1.8f
                drawCircle(
                    color = if (isFocused) ZuekoCyan else primaryNeon.copy(alpha = 0.60f),
                    radius = r,
                    style = Stroke(width = strokePx)
                )
            }
            Box(
                modifier = Modifier
                    .size(baseSize - 4.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF1F2752), Color(0xFF0A0F24))
                        )
                    )
                    .border(
                        width = 2.dp,
                        brush = SolidColor(if (isFocused) ZuekoCyan else secondaryNeon.copy(alpha = 0.80f)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "+$remainingCount",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        maxLines = 1
                    )
                    Text(
                        text = "de $totalCount",
                        color = ZuekoCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        maxLines = 1
                    )
                }
            }
        }
        Text(
            text = "Ver todos en esta carpeta",
            color = if (isFocused) ZuekoCyan else Color.White.copy(alpha = 0.92f),
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Dedicated low-RAM Coil AsyncImage for M3U Neon Spheres:
 * strictly enforces `size(180, 180)`, `crossfade(false)`, `allowHardware(true)`, and `diskCachePolicy(CachePolicy.ENABLED)`
 * to eliminate OOM crashes and texture thrashing on Android TV Boxes.
 */
@Composable
fun M3uNeonSphereAsyncImage(
    imageUrl: String,
    title: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val trimmed = imageUrl.trim()
    val initials = remember(title) {
        title.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() && it[0].isLetterOrDigit() }
            .take(2)
            .joinToString("") { it.take(1).uppercase() }
            .ifEmpty { "TV" }
    }
    var loadFailed by remember(trimmed) { mutableStateOf(false) }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (trimmed.isEmpty() || loadFailed) {
            Text(
                text = initials,
                color = Color.White.copy(alpha = 0.90f),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                maxLines = 1
            )
        } else {
            val request = remember(context, trimmed) {
                ImageRequest.Builder(context)
                    .data(trimmed)
                    .size(180, 180)
                    .crossfade(false)
                    .allowHardware(true)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Neon Spheres Series Episodes Browser inside `Series M3U` (seasons + circular episode spheres).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun M3uSeriesEpisodesNeonSpheresView(
    group: SeriesGroupSummary,
    localEpisodes: List<MediaItemEntity>,
    watchProgressMap: Map<String, WatchProgressEntity>,
    onBack: () -> Unit,
    onPlayEpisode: (MediaItemEntity) -> Unit,
    onToggleWatched: (MediaItemEntity, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)
    val isTv = LocalIsTvDevice.current
    val focusStore = LocalNavigationFocusMemory.current
    val screenKey = NavigationScreenKeys.m3uSeriesEpisodes(group.seriesName)
    val focusRegistry = rememberScreenFocusRegistry(screenKey)

    val playableEpisodes = remember(localEpisodes) {
        localEpisodes.filter { it.streamUrl.isNotBlank() }
    }
    val seasons = remember(playableEpisodes) {
        playableEpisodes.map { it.seasonNumber.coerceAtLeast(1) }.distinct().sorted()
    }
    var selectedSeason by remember(screenKey, seasons) {
        val resolved = focusStore?.resolveSelectedSeriesSeason(screenKey, seasons)
            ?: (seasons.firstOrNull() ?: 1)
        mutableIntStateOf(resolved)
    }

    val seasonRows = remember(playableEpisodes, selectedSeason, seasons, watchProgressMap) {
        val targetSeasons = if (seasons.size <= 3) seasons else listOf(selectedSeason)
        targetSeasons.mapIndexed { idx, sNum ->
            val eps = playableEpisodes.filter { it.seasonNumber.coerceAtLeast(1) == sNum }
            val entries = eps.map { ep ->
                val isWatched = watchProgressMap[ep.streamKey]?.isCompleted == true
                val epLabel = "T${ep.seasonNumber.coerceAtLeast(1)}E${ep.episodeNumber.coerceAtLeast(1)}"
                M3uNeonSphereEntry(
                    key = ep.streamKey,
                    title = "$epLabel • ${ep.title}",
                    folderName = "Temporada $sNum",
                    artworkUrl = ep.logoUrl.ifBlank { group.posterUrl },
                    badgeText = if (isWatched) "✓ VISTO" else epLabel,
                    subtitleText = "${group.seriesName} • Temporada $sNum Episodio ${ep.episodeNumber.coerceAtLeast(1)}",
                    isFavorite = ep.isFavorite,
                    mediaItem = ep
                )
            }
            M3uNeonFolderRow(
                folderName = "Temporada $sNum",
                items = entries,
                paletteIndex = idx
            )
        }.filter { it.items.isNotEmpty() }
    }

    val firstEpEntry = remember(seasonRows) { seasonRows.firstOrNull()?.items?.firstOrNull() }
    var focusedEpEntry by remember(screenKey, selectedSeason) {
        val lastId = focusStore?.getLastFocus(screenKey)?.itemId.orEmpty()
        val matched = if (lastId.isNotBlank()) {
            seasonRows.asSequence().flatMap { it.items.asSequence() }.firstOrNull { it.key == lastId }
        } else null
        mutableStateOf(matched ?: firstEpEntry)
    }
    LaunchedEffect(seasonRows) {
        val curKey = focusedEpEntry?.key
        val stillPresent = curKey != null && seasonRows.any { r -> r.items.any { it.key == curKey } }
        if (!stillPresent) {
            val lastId = focusStore?.getLastFocus(screenKey)?.itemId.orEmpty()
            val matched = if (lastId.isNotBlank()) {
                seasonRows.asSequence().flatMap { it.items.asSequence() }.firstOrNull { it.key == lastId }
            } else null
            focusedEpEntry = matched ?: seasonRows.firstOrNull()?.items?.firstOrNull()
        }
    }
    val activeEp = focusedEpEntry ?: firstEpEntry

    val seasonChipsState = rememberPersistedLazyListState("m3u_ep_seasons_$screenKey", focusStore)
    val seasonVerticalState = rememberPersistedLazyListState("m3u_ep_v_${screenKey}_$selectedSeason", focusStore)

    LaunchScreenFocusRestoration(
        screenKey = screenKey,
        registry = focusRegistry,
        store = focusStore,
        verticalListState = seasonVerticalState,
        verticalRowIndexResolver = { rKey ->
            seasonRows.indexOfFirst { "m3u_ep_row_${it.folderName}" == rKey }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            GlassButton(
                text = "Series M3U",
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                onClick = onBack
            )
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
                    text = "📁 ${M3uFolderGroupingEngine.preserveFolderName(group.category)} • ${playableEpisodes.size} episodios",
                    color = ZuekoCyan,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (activeEp?.mediaItem != null) {
                val epItem = activeEp.mediaItem
                val watched = watchProgressMap[epItem.streamKey]?.isCompleted == true
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassButton(
                        text = "Reproducir",
                        icon = Icons.Default.PlayArrow,
                        accent = true,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        onClick = {
                            val epRowKey = "m3u_ep_row_${activeEp.folderName}"
                            val epIdx = seasonRows.firstOrNull { it.folderName == activeEp.folderName }
                                ?.items?.indexOfFirst { it.key == activeEp.key } ?: -1
                            focusStore?.recordFocusedItem(screenKey, epRowKey, activeEp.key, epIdx)
                            onPlayEpisode(epItem)
                        }
                    )
                    GlassButton(
                        text = if (watched) "Visto ✓" else "Marcar visto",
                        icon = Icons.Default.Check,
                        accent = watched,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        onClick = { onToggleWatched(epItem, !watched) }
                    )
                }
            }
        }

        if (seasons.size > 1) {
            LazyRow(
                state = seasonChipsState,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGroup()
            ) {
                items(
                    items = seasons,
                    key = { "m3u_ep_season_$it" },
                    contentType = { "m3u_season_chip" }
                ) { sNum ->
                    GlassFilterChip(
                        label = "Temporada $sNum",
                        selected = selectedSeason == sNum,
                        onClick = {
                            selectedSeason = sNum
                            focusStore?.setSelectedSeriesSeason(screenKey, sNum)
                        }
                    )
                }
            }
        }

        if (seasonRows.isEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No se encontraron episodios reproducibles para esta serie.",
                    color = ZuekoTextSecondary,
                    modifier = Modifier.padding(18.dp)
                )
            }
        } else {
            LazyColumn(
                state = seasonVerticalState,
                modifier = Modifier
                    .fillMaxSize()
                    .zuekoFocusRestorer(),
                verticalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 14.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                items(
                    items = seasonRows,
                    key = { "m3u_ep_row_${it.folderName}" },
                    contentType = { "m3u_row" }
                ) { row ->
                    val epRowKey = "m3u_ep_row_${row.folderName}"
                    val (primaryNeon, secondaryNeon) = FOLDER_NEON_PALETTES[row.paletteIndex % FOLDER_NEON_PALETTES.size]
                    M3uUserFolderNeonSpheresRow(
                        rowKey = epRowKey,
                        screenKey = screenKey,
                        focusRegistry = focusRegistry,
                        folderName = row.folderName,
                        items = row.items,
                        primaryNeon = primaryNeon,
                        secondaryNeon = secondaryNeon,
                        activeFocusedKey = activeEp?.key.orEmpty(),
                        onSelectFolderOnly = {},
                        onEntryFocused = { focusedEpEntry = it },
                        onEntryClicked = { entry ->
                            focusedEpEntry = entry
                            entry.mediaItem?.let(onPlayEpisode)
                        }
                    )
                }
            }
        }
    }
}

