package com.zuekotv.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.HeroShowcaseItem
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.SmartFolderKind
import com.zuekotv.app.data.model.SmartFolderSummary
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoCyberGlass
import com.zuekotv.app.ui.theme.ZuekoCyberGlassElevated
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet

/**
 * Dynamic Cinematic Hero Banner for HomeScreen:
 * Compact panoramic height on Android TV (`122.dp`) so multiple catalog rows remain visible below it,
 * with instant playback CTA, spoiler-free AI summary trigger, quality/language/live badges, and dark scrim.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CyberHeroBanner(
    items: List<HeroShowcaseItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onPlayHero: (HeroShowcaseItem) -> Unit,
    onOpenAiSummaryOrDetail: (HeroShowcaseItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val isTv = LocalIsTvDevice.current
    val safeIdx = selectedIndex.coerceIn(0, items.lastIndex)
    val hero = items[safeIdx]
    val bannerHeight = if (isTv) 122.dp else 244.dp
    val shape = RoundedCornerShape(if (isTv) 16.dp else 24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(bannerHeight)
            .then(
                if (!isTv) {
                    Modifier.shadow(16.dp, shape, clip = false, ambientColor = ZuekoViolet, spotColor = ZuekoSky)
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(ZuekoCyberGlass)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        ZuekoViolet.copy(alpha = 0.72f),
                        ZuekoSky.copy(alpha = 0.72f),
                        ZuekoViolet.copy(alpha = 0.35f)
                    )
                ),
                shape = shape
            )
    ) {
        val renderHeroBackdrop: @Composable (HeroShowcaseItem) -> Unit = { item ->
            Box(modifier = Modifier.fillMaxSize()) {
                val artUrl = item.backdropUrl.ifBlank { item.posterUrl }
                if (artUrl.isNotBlank()) {
                    MediaArtwork(
                        imageUrl = artUrl,
                        title = item.title,
                        contentScale = ContentScale.Crop,
                        maxWidthPx = if (isTv) 480 else 960,
                        maxHeightPx = if (isTv) 270 else 540,
                        isHeroBackdrop = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ZuekoCyberGlass.copy(alpha = 0.96f),
                                    ZuekoCyberGlass.copy(alpha = 0.84f),
                                    ZuekoCyberGlass.copy(alpha = 0.42f)
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    ZuekoCyberGlass.copy(alpha = 0.55f),
                                    ZuekoCyberGlass.copy(alpha = 0.96f)
                                )
                            )
                        )
                )
            }
        }

        if (isTv) {
            renderHeroBackdrop(hero)
        } else {
            AnimatedContent(
                targetState = hero,
                transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(260)) },
                label = "cyber_hero_crossfade"
            ) { item ->
                renderHeroBackdrop(item)
            }
        }

        if (isTv) {
            // Compact Panoramic Android TV Layout (122.dp total height)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hero.mediaType == MediaType.LIVE) {
                            CyberNeonBadge(text = "● EN VIVO", color = ZuekoEmerald)
                        } else {
                            CyberNeonBadge(
                                text = if (hero.mediaType == MediaType.SERIES) "SERIE" else "CINE",
                                color = ZuekoViolet
                            )
                        }
                        if (hero.qualityBadge.isNotBlank()) {
                            CyberNeonBadge(text = hero.qualityBadge.uppercase(), color = ZuekoSky)
                        }
                        if (hero.languageBadge.isNotBlank()) {
                            CyberNeonBadge(text = hero.languageBadge.uppercase(), color = ZuekoCyan)
                        }
                        if (hero.extraBadge.isNotBlank()) {
                            CyberNeonBadge(text = hero.extraBadge, color = ZuekoAmber)
                        }
                    }

                    Text(
                        text = hero.title,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = hero.synopsis.ifBlank {
                            when (hero.mediaType) {
                                MediaType.LIVE -> "Transmisión directa lista para reproducción instantánea en alta definición."
                                else -> "Disponible para reproducción instantánea con selección inteligente de idioma y calidad."
                            }
                        },
                        color = ZuekoTextSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (items.size > 1) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items.take(6).forEachIndexed { idx, _ ->
                                val active = idx == safeIdx
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (active) 18.dp else 6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (active) Brush.horizontalGradient(listOf(ZuekoViolet, ZuekoSky))
                                            else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.28f)))
                                        )
                                        .clickable { onSelectIndex(idx) }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassButton(
                            text = if (hero.mediaType == MediaType.LIVE) "Ver en Vivo" else "Reproducir ahora",
                            icon = Icons.Default.PlayArrow,
                            accent = true,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            onClick = { onPlayHero(hero) }
                        )
                        GlassButton(
                            text = if (hero.vodCard != null) "Resumen IA / Fuentes" else "Detalles e IA",
                            icon = ZuekoIcons.Sparkles,
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                            onClick = { onOpenAiSummaryOrDetail(hero) }
                        )
                        if (items.size > 1) {
                            GlassIconButton(
                                icon = ZuekoIcons.FastForward,
                                contentDescription = "Siguiente destaque",
                                tint = ZuekoSky,
                                buttonSize = 30.dp,
                                iconSize = 15.dp,
                                onClick = { onSelectIndex((safeIdx + 1) % items.size) }
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (hero.mediaType == MediaType.LIVE) {
                            CyberNeonBadge(text = "● EN VIVO", color = ZuekoEmerald)
                        } else {
                            CyberNeonBadge(
                                text = if (hero.mediaType == MediaType.SERIES) "SERIE" else "CINE",
                                color = ZuekoViolet
                            )
                        }
                        if (hero.qualityBadge.isNotBlank()) {
                            CyberNeonBadge(text = hero.qualityBadge.uppercase(), color = ZuekoSky)
                        }
                        if (hero.languageBadge.isNotBlank()) {
                            CyberNeonBadge(text = hero.languageBadge.uppercase(), color = ZuekoCyan)
                        }
                        if (hero.extraBadge.isNotBlank()) {
                            CyberNeonBadge(text = hero.extraBadge, color = ZuekoAmber)
                        }
                    }

                    if (items.size > 1) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items.take(6).forEachIndexed { idx, _ ->
                                val active = idx == safeIdx
                                Box(
                                    modifier = Modifier
                                        .height(7.dp)
                                        .width(if (active) 22.dp else 7.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (active) Brush.horizontalGradient(listOf(ZuekoViolet, ZuekoSky))
                                            else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.28f)))
                                        )
                                        .clickable { onSelectIndex(idx) }
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(0.96f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = hero.title,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = hero.synopsis.ifBlank {
                            when (hero.mediaType) {
                                MediaType.LIVE -> "Transmisión directa lista para reproducción instantánea en alta definición."
                                else -> "Disponible para reproducción instantánea con selección inteligente de idioma y calidad."
                            }
                        },
                        color = ZuekoTextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassButton(
                            text = if (hero.mediaType == MediaType.LIVE) "Ver en Vivo ahora" else "Reproducir ahora",
                            icon = Icons.Default.PlayArrow,
                            accent = true,
                            onClick = { onPlayHero(hero) }
                        )
                        GlassButton(
                            text = if (hero.vodCard != null) "Resumen IA / Fuentes" else "Detalles e IA",
                            icon = ZuekoIcons.Sparkles,
                            onClick = { onOpenAiSummaryOrDetail(hero) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CyberNeonBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(ZuekoCyberGlass.copy(alpha = 0.85f))
            .border(1.dp, color.copy(alpha = 0.78f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

/**
 * Maps each SmartFolderKind to its signature neon hue and custom luminous vector icon.
 */
fun smartFolderVisuals(kind: SmartFolderKind): Pair<ImageVector, Color> {
    return when (kind) {
        SmartFolderKind.FAVORITES -> Icons.Default.Favorite to ZuekoRose
        SmartFolderKind.RECENTS -> ZuekoIcons.SleepTimer to ZuekoCyan
        SmartFolderKind.SPORTS -> ZuekoIcons.SportsTrophy to ZuekoEmerald
        SmartFolderKind.MOVIES_SERIES -> ZuekoIcons.Movie to ZuekoViolet
        SmartFolderKind.KIDS -> ZuekoIcons.KidsStar to ZuekoAmber
        SmartFolderKind.NEWS -> ZuekoIcons.NewsGlobe to ZuekoSky
        SmartFolderKind.MUSIC -> ZuekoIcons.MusicNote to Color(0xFFEC4899)
        SmartFolderKind.ALL_LISTS -> ZuekoIcons.FolderHolo to ZuekoSky
    }
}

/**
 * 3D Holographic Smart Folder Card with glowing themed icon, real-time channel/title counter,
 * and neon signal/connection health status bar.
 */
@Composable
fun HolographicFolderCard(
    summary: SmartFolderSummary,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val (icon, neonColor) = remember(summary.kind) { smartFolderVisuals(summary.kind) }

    GlassFocusableCard(
        onClick = onClick,
        selected = selected,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) { isFocused ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            neonColor.copy(alpha = if (selected || isFocused) 0.24f else 0.10f),
                            ZuekoCyberGlass.copy(alpha = 0.35f)
                        )
                    )
                )
                .padding(horizontal = if (compact) 14.dp else 16.dp, vertical = if (compact) 12.dp else 15.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 34.dp else 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(neonColor.copy(alpha = 0.20f))
                        .border(1.dp, neonColor.copy(alpha = 0.70f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = summary.kind.label,
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 18.dp else 21.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ZuekoCyberGlassElevated.copy(alpha = 0.90f))
                        .border(1.dp, neonColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${summary.totalCount}",
                        color = neonColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = summary.kind.label,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (compact) 14.sp else 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compact) {
                    Text(
                        text = summary.kind.subtitle,
                        color = ZuekoTextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Real-time connection & active signal bar
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                LinearProgressIndicator(
                    progress = { summary.activeHealthFraction.coerceIn(0.08f, 1f) },
                    color = neonColor,
                    trackColor = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = summary.statusText,
                        color = if (summary.totalCount > 0) ZuekoEmerald else ZuekoTextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Text(
                        text = "${(summary.activeHealthFraction * 100).toInt()}%",
                        color = ZuekoTextMuted,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

/**
 * Floating Orbital "Zueko AI" Button with glowing ringed Saturn icon accessible across the entire app.
 */
@Composable
fun ZuekoAiOrbitalFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    var isFocused by remember { mutableStateOf(false) }
    val glowAlpha = if (isTv) {
        0.85f
    } else {
        val pulse = rememberInfiniteTransition(label = "saturn_orb_pulse")
        val animGlow by pulse.animateFloat(
            initialValue = 0.55f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_glow"
        )
        animGlow
    }

    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .then(
                if (isTv) {
                    Modifier
                } else {
                    Modifier
                        .scale(if (isFocused) 1.08f else 1f)
                        .shadow(
                            elevation = if (isFocused) 22.dp else 14.dp,
                            shape = shape,
                            clip = false,
                            ambientColor = ZuekoViolet,
                            spotColor = ZuekoSky
                        )
                }
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        ZuekoCyberGlassElevated.copy(alpha = 0.94f),
                        Color(0xFF1B1038).copy(alpha = 0.94f)
                    )
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        ZuekoViolet.copy(alpha = glowAlpha),
                        ZuekoSky.copy(alpha = glowAlpha),
                        Color.White.copy(alpha = if (isFocused) 0.95f else 0.50f)
                    )
                ),
                shape = shape
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 11.dp)
    ) {
        Icon(
            imageVector = ZuekoIcons.SaturnOrb,
            contentDescription = "Zueko AI",
            tint = ZuekoSky,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = "Zueko AI",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp
        )
    }
}

/**
 * Transverse "Zueko AI" Orbital Assistant Modal (Voice + Natural Language Text across M3U & Addons).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZuekoAiAssistantDialog(
    query: String,
    onQueryChange: (String) -> Unit,
    isLoading: Boolean,
    answerText: String,
    matchedM3uItems: List<MediaItemEntity>,
    matchedVodItems: List<VodCatalogCardItem>,
    isCleaningM3u: Boolean,
    onAskQuery: (String) -> Unit,
    onStartVoiceInput: () -> Unit,
    onAutoCleanM3uWithAi: () -> Unit,
    onPlayM3uItem: (MediaItemEntity) -> Unit,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onDismiss: () -> Unit
) {
    val quickPrompts = remember {
        listOf(
            "Ponme una película de acción en español latino",
            "¿Qué canales de deportes tengo?",
            "Recomiéndame una serie corta de suspenso",
            "Canales de noticias en vivo"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassPanel(
            extraOpacityBoost = 0.50f,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp)
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(ZuekoViolet.copy(alpha = 0.35f), ZuekoSky.copy(alpha = 0.35f))
                                    )
                                )
                                .border(1.dp, Brush.linearGradient(listOf(ZuekoViolet, ZuekoSky)), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(ZuekoIcons.SaturnOrb, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Column {
                            Text(
                                text = "Asistente Orbital Zueko AI",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp
                            )
                            Text(
                                text = "Busca con voz o texto natural cruzando tus listas M3U y complementos",
                                color = ZuekoSky,
                                fontSize = 12.sp
                            )
                        }
                    }

                    GlassIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        onClick = onDismiss
                    )
                }

                // Voice + Text Input Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                "Ej: 'Película de ciencia ficción en latino' o '¿Qué deportes tengo?'",
                                color = ZuekoTextMuted,
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ZuekoSky,
                            unfocusedBorderColor = ZuekoViolet.copy(alpha = 0.40f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = ZuekoSky
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )

                    GlassIconButton(
                        icon = ZuekoIcons.Microphone,
                        contentDescription = "Hablar con Zueko AI",
                        tint = ZuekoSky,
                        buttonSize = 46.dp,
                        iconSize = 21.dp,
                        onClick = onStartVoiceInput
                    )

                    GlassButton(
                        text = if (isLoading) "Pensando..." else "Consultar",
                        icon = Icons.Default.Search,
                        accent = true,
                        enabled = !isLoading && query.trim().length >= 2,
                        onClick = { onAskQuery(query) }
                    )
                }

                // Quick Prompt Chips + 1-Tap AI M3U Auto-Cleaner
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPrompts.forEach { prompt ->
                        GlassFilterChip(
                            label = prompt,
                            selected = query == prompt,
                            onClick = {
                                onQueryChange(prompt)
                                onAskQuery(prompt)
                            }
                        )
                    }
                    GlassButton(
                        text = if (isCleaningM3u) "Organizando M3U..." else "✨ Limpiar y Organizar M3U con IA",
                        icon = Icons.Default.Refresh,
                        enabled = !isCleaningM3u,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        onClick = onAutoCleanM3uWithAi
                    )
                }

                // Results Area
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isLoading) {
                        item(key = "ai_loading") {
                            Row(
                                modifier = Modifier.padding(vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = ZuekoSky, modifier = Modifier.size(24.dp))
                                Text(
                                    text = "Zueko AI está explorando tus canales M3U y catálogos activos...",
                                    color = Color.White,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    if (answerText.isNotBlank()) {
                        item(key = "ai_answer") {
                            GlassPanel(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = answerText,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    val pureVodMatches = com.zuekotv.app.util.StremioM3uSeparationGuard.enforcePureStremioCards(matchedVodItems)
                    if (pureVodMatches.isNotEmpty() || matchedM3uItems.isNotEmpty()) {
                        item(key = "ai_split_tabs") {
                            var activeAiTab by remember(pureVodMatches.isEmpty(), matchedM3uItems.isNotEmpty()) {
                                mutableStateOf(
                                    if (pureVodMatches.isEmpty() && matchedM3uItems.isNotEmpty()) {
                                        com.zuekotv.app.data.model.GlobalSearchSourceTab.M3U_LISTS
                                    } else {
                                        com.zuekotv.app.data.model.GlobalSearchSourceTab.STREMIO_CINE_SERIES
                                    }
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassFilterChip(
                                        label = "🎬 Stremio Cine/Series (${pureVodMatches.size})",
                                        selected = activeAiTab == com.zuekotv.app.data.model.GlobalSearchSourceTab.STREMIO_CINE_SERIES,
                                        onClick = { activeAiTab = com.zuekotv.app.data.model.GlobalSearchSourceTab.STREMIO_CINE_SERIES }
                                    )
                                    GlassFilterChip(
                                        label = "📡 Listas M3U (${matchedM3uItems.size})",
                                        selected = activeAiTab == com.zuekotv.app.data.model.GlobalSearchSourceTab.M3U_LISTS,
                                        onClick = { activeAiTab = com.zuekotv.app.data.model.GlobalSearchSourceTab.M3U_LISTS }
                                    )
                                }

                                if (activeAiTab == com.zuekotv.app.data.model.GlobalSearchSourceTab.STREMIO_CINE_SERIES) {
                                    if (pureVodMatches.isEmpty()) {
                                        Text(
                                            text = "Sin resultados en Stremio Cine/Series para esta consulta.",
                                            color = ZuekoTextSecondary,
                                            fontSize = 12.5.sp
                                        )
                                    } else {
                                        val isTvDialog = LocalIsTvDevice.current
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(pureVodMatches, key = { "z_ai_${it.primaryMetaId}" }) { card ->
                                                val badge = card.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                                                    ?: card.year.takeIf { it.isNotBlank() }
                                                TvAdaptiveCatalogPosterCard(
                                                    title = card.title,
                                                    posterUrl = card.posterUrl.ifBlank { card.backdropUrl },
                                                    badgeText = badge,
                                                    mobileSubtitle = card.aiReason.ifBlank { card.year.ifBlank { card.mediaType.label } },
                                                    tvFixedWidth = if (isTvDialog) 98.dp else null,
                                                    mobileFixedWidth = 134.dp,
                                                    onClick = { onOpenVodItem(card) }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    if (matchedM3uItems.isEmpty()) {
                                        Text(
                                            text = "Sin resultados en tus Listas M3U para esta consulta.",
                                            color = ZuekoTextSecondary,
                                            fontSize = 12.5.sp
                                        )
                                    } else {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            items(matchedM3uItems, key = { it.streamKey }) { ch ->
                                                GlassFocusableCard(
                                                    onClick = { onPlayM3uItem(ch) },
                                                    modifier = Modifier.width(185.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        MediaArtwork(
                                                            imageUrl = ch.logoUrl,
                                                            title = ch.cleanTitle.ifBlank { ch.title },
                                                            contentScale = ContentScale.Fit,
                                                            maxWidthPx = 120,
                                                            maxHeightPx = 120,
                                                            modifier = Modifier
                                                                .size(40.dp)
                                                                .clip(RoundedCornerShape(10.dp))
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = ch.cleanTitle.ifBlank { ch.title },
                                                                color = Color.White,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = ch.category,
                                                                color = ZuekoSky,
                                                                fontSize = 10.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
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
            }
        }
    }
}

/**
 * Deterministic Android TV 1080p (`960 × 540 dp`) Visual Density Specification:
 * Guarantees that at least 3 complete rows are simultaneously visible without scrolling across
 * Películas PRO, Series, Listas M3U, Inicio, Rankings, Remakes, Estrenos, Por Estrenar, Add-on Hubs, and Folders.
 */
object TvVisualDensitySpec {
    const val TV_VIEWPORT_HEIGHT_DP = 540
    const val TOP_STATUS_BAR_HEIGHT_DP = 52
    const val TV_FILTER_BAR_HEIGHT_DP = 34
    const val TV_FILTER_BAR_VERTICAL_PAD_DP = 3
    const val TV_GRID_COLUMNS = 7 // 7..8 columns on Android TV
    const val MOBILE_GRID_COLUMNS = 3
    const val TV_GRID_SPACING_DP = 8
    const val TV_POSTER_HEIGHT_DP = 103 // Strictly inside 102.dp .. 110.dp window
    const val TV_TITLE_ROW_HEIGHT_DP = 18 // 11.sp single-line title
    const val TV_CARD_TOTAL_HEIGHT_DP = TV_POSTER_HEIGHT_DP + TV_TITLE_ROW_HEIGHT_DP // 121.dp <= 138.dp
    const val TV_CAROUSEL_CARD_WIDTH_DP = 96 // Fits 7..8 cards across a row with 8.dp spacing
    const val TV_CATEGORY_TITLE_SP = 13
    const val TV_CATEGORY_HEADER_HEIGHT_DP = 17 // 13.sp single-line header
    const val TV_CATEGORY_HEADER_GAP_DP = 2
    const val TV_CATEGORY_ROW_SPACING_DP = 5
    const val TV_FOCUS_SCALE = 1.0f

    fun availableHeightBelowTopBarDp(): Int = TV_VIEWPORT_HEIGHT_DP - TOP_STATUS_BAR_HEIGHT_DP // 488 dp

    fun heightOfThreeCompleteGridRowsDp(): Int =
        (3 * TV_CARD_TOTAL_HEIGHT_DP) + (2 * TV_GRID_SPACING_DP) // 3 * 121 + 16 = 379 dp

    fun visibleCompleteGridRowsOnTv(extraHeaderHeightDp: Int = 0): Int {
        val usable = availableHeightBelowTopBarDp() -
            TV_FILTER_BAR_HEIGHT_DP -
            (TV_FILTER_BAR_VERTICAL_PAD_DP * 2) -
            extraHeaderHeightDp
        if (usable <= 0) return 0
        return (usable + TV_GRID_SPACING_DP) / (TV_CARD_TOTAL_HEIGHT_DP + TV_GRID_SPACING_DP)
    }

    fun visibleCompleteM3uGridRowsOnTv(): Int {
        // Listas M3U uses a single 34.dp unified filter & action bar on Android TV + 5.dp gap
        return visibleCompleteGridRowsOnTv(extraHeaderHeightDp = 5)
    }

    fun singleCategoryRowHeightDp(): Int =
        TV_CATEGORY_HEADER_HEIGHT_DP + TV_CATEGORY_HEADER_GAP_DP + TV_CARD_TOTAL_HEIGHT_DP // 17 + 2 + 121 = 140 dp

    fun heightOfThreeCompleteCategoryCarouselRowsDp(): Int {
        val singleRow = singleCategoryRowHeightDp()
        return (3 * singleRow) + (2 * TV_CATEGORY_ROW_SPACING_DP) // 3 * 140 + 10 = 430 dp
    }

    fun visibleCompleteCategoryCarouselRowsOnTv(extraHeaderHeightDp: Int = 0): Int {
        val usable = availableHeightBelowTopBarDp() - extraHeaderHeightDp
        if (usable <= 0) return 0
        val singleRow = singleCategoryRowHeightDp()
        return (usable + TV_CATEGORY_ROW_SPACING_DP) / (singleRow + TV_CATEGORY_ROW_SPACING_DP)
    }

    fun visibleCompleteHomeRowsOnTv(): Int {
        // Inicio on Android TV uses a single 34.dp quick-action/mood bar + 3.dp top pad + 5.dp gap = 42.dp
        val chromeAboveRows = TV_FILTER_BAR_HEIGHT_DP + TV_FILTER_BAR_VERTICAL_PAD_DP + TV_CATEGORY_ROW_SPACING_DP
        return visibleCompleteCategoryCarouselRowsOnTv(extraHeaderHeightDp = chromeAboveRows)
    }
}

/**
 * Ultra-slim `17.dp` D-Pad focusable inline action pill for Android TV row headers
 * ("Ver todo", "🔄 Otras opciones", "Gestionar Plan") with constant `2.dp` solid neon focus border and `1.0f` static scale.
 */
@Composable
fun TvSlimInlineHeaderPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accentColor: Color = ZuekoSky
) {
    val isTv = LocalIsTvDevice.current
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = RoundedCornerShape(50)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(TvVisualDensitySpec.TV_CATEGORY_HEADER_HEIGHT_DP.dp)
            .clip(shape)
            .background(
                if (isTv) {
                    when {
                        isFocused -> Color(0xEA123458)
                        selected -> Color(0xD61A1638)
                        else -> Color(0xCC0A0D18)
                    }
                } else {
                    when {
                        isFocused -> Color(0xEA123458)
                        selected -> accentColor.copy(alpha = 0.28f)
                        else -> ZuekoCyberGlassElevated.copy(alpha = 0.78f)
                    }
                }
            )
            .border(
                width = 2.dp,
                color = if (isFocused) ZuekoCyan else if (selected) accentColor else accentColor.copy(alpha = 0.45f),
                shape = shape
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 8.dp)
    ) {
        Text(
            text = label,
            color = if (isFocused || selected) Color.White else accentColor,
            fontSize = 9.5.sp,
            lineHeight = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

/**
 * Surgical Android TV / Mobile Adaptive Poster Card:
 * - On Android TV (`isTvDevice`):
 *   - Poster height = `103.dp` (`102..110.dp`), `8.dp` rounded corners.
 *   - Discreet corner badge (`badgeText`) for rating/year/live + optional top-start medal (`#1..#N` or `topStartBadgeText`).
 *   - Optional discreet bottom scrim (`bottomScrimText`) or progress bar (`progressFraction`) inside the `103.dp` artwork.
 *   - Exactly 1 line of title (`11.sp`, `maxLines = 1`, `TextOverflow.Ellipsis`), total card height = `121.dp` (`<= 138.dp`).
 *   - Neon `#A855F7`/`#38BDF8` focus ring & `zIndex(1f)` (never clips neighbors).
 * - On Mobile:
 *   - Comfortable 3-column standard height (`172.dp` poster + title + optional 1-line subtitle).
 */
@Composable
fun TvAdaptiveCatalogPosterCard(
    title: String,
    posterUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeColor: Color = ZuekoAmber,
    topStartBadgeText: String? = null,
    medalNumber: Int? = null,
    showNewEpisodeRibbon: Boolean = false,
    bottomScrimText: String? = null,
    progressFraction: Float? = null,
    artworkContentScale: ContentScale = ContentScale.Crop,
    artworkPaddingDp: Dp = 0.dp,
    mobileSubtitle: String = "",
    tvFixedWidth: Dp? = null,
    mobileFixedWidth: Dp? = null,
    tvPosterHeight: Dp = TvVisualDensitySpec.TV_POSTER_HEIGHT_DP.dp,
    mobilePosterHeight: Dp = 172.dp,
    /** v1.3.0: catalog metadata for the 1.0s D-Pad focus preview strip (TV only, null = disabled). */
    previewItem: com.zuekotv.app.data.model.VodCatalogCardItem? = null
) {
    val isTv = LocalIsTvDevice.current
    val cardShape = RoundedCornerShape(if (isTv) 8.dp else 14.dp)
    val posterTopShape = RoundedCornerShape(
        topStart = if (isTv) 8.dp else 14.dp,
        topEnd = if (isTv) 8.dp else 14.dp
    )
    val widthMod = when {
        isTv && tvFixedWidth != null -> Modifier.width(tvFixedWidth)
        !isTv && mobileFixedWidth != null -> Modifier.width(mobileFixedWidth)
        else -> Modifier.fillMaxWidth()
    }

    GlassFocusableCard(
        onClick = onClick,
        shape = cardShape,
        focusScale = TvVisualDensitySpec.TV_FOCUS_SCALE,
        modifier = modifier.then(widthMod)
    ) { isFocused ->
        if (isTv && previewItem != null) {
            com.zuekotv.app.ui.components.ReportFocusPreview(previewItem, isFocused)
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTv) tvPosterHeight else mobilePosterHeight)
                    .clip(posterTopShape)
                    .background(Color(0xFF0A0F1E))
            ) {
                MediaArtwork(
                    imageUrl = posterUrl,
                    title = title,
                    contentScale = artworkContentScale,
                    maxWidthPx = if (isTv) 180 else 280,
                    maxHeightPx = if (isTv) 270 else 420,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (artworkPaddingDp > 0.dp) Modifier.padding(artworkPaddingDp) else Modifier)
                )

                if (medalNumber != null) {
                    val medalBrush = when (medalNumber) {
                        1 -> Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFFDE047)))
                        2 -> Brush.linearGradient(listOf(Color(0xFF94A3B8), Color(0xFFE2E8F0)))
                        3 -> Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFFBBF24)))
                        else -> Brush.linearGradient(listOf(ZuekoViolet, ZuekoSky))
                    }
                    val medalTextColor = if (medalNumber in 1..3) Color.Black else Color.White
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(if (isTv) 3.dp else 5.dp)
                            .clip(RoundedCornerShape(if (isTv) 5.dp else 8.dp))
                            .background(medalBrush)
                            .padding(
                                horizontal = if (isTv) 5.dp else 7.dp,
                                vertical = if (isTv) 1.dp else 2.dp
                            )
                    ) {
                        Text(
                            text = "#$medalNumber",
                            color = medalTextColor,
                            fontSize = if (isTv) 10.sp else 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                } else if (!topStartBadgeText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(if (isTv) 3.dp else 5.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xDD080B16))
                            .border(1.dp, ZuekoSky.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = topStartBadgeText,
                            color = ZuekoSky,
                            fontSize = if (isTv) 8.5.sp else 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                if (!badgeText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(if (isTv) 3.dp else 5.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xD9060913))
                            .padding(
                                horizontal = if (isTv) 4.dp else 6.dp,
                                vertical = 1.dp
                            )
                    ) {
                        Text(
                            text = badgeText,
                            color = badgeColor,
                            fontSize = if (isTv) 8.5.sp else 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                if (showNewEpisodeRibbon) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(ZuekoEmerald.copy(alpha = 0.92f))
                            .padding(vertical = if (isTv) 1.dp else 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "★ NUEVO EP",
                            color = Color.Black,
                            fontSize = if (isTv) 8.5.sp else 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                } else if (!bottomScrimText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color(0xDF050812))
                            .padding(
                                horizontal = 4.dp,
                                vertical = if (progressFraction != null) 4.dp else 2.dp
                            )
                    ) {
                        Text(
                            text = bottomScrimText,
                            color = if (isFocused) Color.White else ZuekoSky,
                            fontSize = if (isTv) 8.5.sp else 9.5.sp,
                            lineHeight = if (isTv) 10.sp else 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (progressFraction != null) {
                    LinearProgressIndicator(
                        progress = { progressFraction.coerceIn(0.02f, 1f) },
                        color = ZuekoCyan,
                        trackColor = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
            }

            if (isTv) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(TvVisualDensitySpec.TV_TITLE_ROW_HEIGHT_DP.dp)
                        .background(Color(0xE6080B15))
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xE0080B15))
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (mobileSubtitle.isNotBlank()) {
                        Text(
                            text = mobileSubtitle,
                            color = ZuekoTextSecondary,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

