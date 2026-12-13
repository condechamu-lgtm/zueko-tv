package com.zuekotv.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.zuekotv.app.data.live.IptvCountryFilter
import com.zuekotv.app.data.live.IptvGenreFilter
import com.zuekotv.app.data.live.MultiBlockChannel
import com.zuekotv.app.data.live.ZuekoMultiBlockIptvEngine
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.SaturnOrbitLoader
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet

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

    var focusedChannel by remember {
        mutableStateOf<MultiBlockChannel?>(null)
    }
    var focusedRowPool by remember {
        mutableStateOf<List<MultiBlockChannel>>(emptyList())
    }

    val activeFocused = remember(focusedChannel, filteredColombia, filteredLatam, filteredPremium) {
        val currentKey = focusedChannel?.key
        val allVisible = filteredColombia + filteredLatam + filteredPremium
        allVisible.firstOrNull { it.key == currentKey }
            ?: filteredColombia.firstOrNull()
            ?: filteredLatam.firstOrNull()
            ?: filteredPremium.firstOrNull()
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 10.dp)
    ) {
        // 1. 1-Tap Country Filter Strip + Smart Signal Doctor Actions
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().focusGroup()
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
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().focusGroup()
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
            FocusedSphereQuickDeck(
                channel = ch,
                isRefreshing = isRefreshing || isProbingHealth,
                onPlaySignal = { sigIdx -> onPlayChannelSignal(ch, sigIdx, pool) },
                onToggleFavorite = { onToggleFavoriteChannel(ch) }
            )
        }

        // 4. 3 Horizontal Rows of Glowing Neon Spheres (Image 5 Exclusive Layout)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 14.dp),
            contentPadding = PaddingValues(bottom = if (isTv) 18.dp else 84.dp)
        ) {
            if (filteredColombia.isNotEmpty()) {
                item(key = "neon_spheres_row_colombia") {
                    NeonSphereChannelRow(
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
                MediaArtwork(
                    imageUrl = channel.logoUrl,
                    title = channel.name,
                    contentScale = ContentScale.Crop,
                    maxWidthPx = 140,
                    maxHeightPx = 140,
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
                    text = "▶ Reproducir",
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
                    text = if (channel.isFavorite) "★ Favorito" else "☆ Favorito",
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
                horizontalArrangement = Arrangement.spacedBy(if (isTv) 16.dp else 18.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.focusGroup()
            ) {
                itemsIndexed(
                    items = channels,
                    key = { idx, ch -> "${ch.key}_$idx" }
                ) { idx, ch ->
                    var isFocused by remember { mutableStateOf(false) }
                    val isExpanded = isFocused || ch.key == activeFocusedKey
                    val scale by animateFloatAsState(
                        targetValue = if (isFocused) 1.18f else if (ch.key == activeFocusedKey) 1.07f else 1.0f,
                        animationSpec = tween(durationMillis = 160),
                        label = "neon_sphere_scale"
                    )
                    val rimA = if (idx % 2 == 0) primaryNeon else secondaryNeon
                    val rimB = if (idx % 2 == 0) secondaryNeon else ZuekoViolet

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .width(baseSize + 20.dp)
                            .zIndex(if (isFocused) 20f else 1f)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .onFocusChanged { st ->
                                isFocused = st.isFocused
                                if (st.isFocused) {
                                    onChannelFocused(ch)
                                }
                            }
                            .focusable()
                            .clickable {
                                onChannelFocused(ch)
                                onChannelClicked(ch)
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(baseSize + 14.dp)
                        ) {
                            // Outer double HUD neon ring when focused/expanded
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension * 0.48f
                                drawCircle(
                                    brush = Brush.sweepGradient(
                                        listOf(rimA, rimB, Color.White.copy(alpha = if (isExpanded) 0.9f else 0.3f), rimA)
                                    ),
                                    radius = r,
                                    style = Stroke(width = if (isFocused) 3.4f else 1.5f)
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

                            // Inner circular glass channel sphere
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
                                        width = if (isFocused) 2.2.dp else 1.2.dp,
                                        brush = Brush.linearGradient(listOf(rimA, rimB)),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                MediaArtwork(
                                    imageUrl = ch.logoUrl,
                                    title = ch.name,
                                    contentScale = ContentScale.Crop,
                                    maxWidthPx = 220,
                                    maxHeightPx = 220,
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
