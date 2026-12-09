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
 * Features instant playback CTA, spoiler-free AI summary trigger, quality/language/live badges,
 * and a multi-stop dark scrim (`#0A0D18`) ensuring 100% crisp readability over any custom wallpaper.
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
    val bannerHeight = if (isTv) 288.dp else 258.dp
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(bannerHeight)
            .shadow(18.dp, shape, clip = false, ambientColor = ZuekoViolet, spotColor = ZuekoSky)
            .clip(shape)
            .background(ZuekoCyberGlass)
            .border(
                width = 1.3.dp,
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
        AnimatedContent(
            targetState = hero,
            transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(260)) },
            label = "cyber_hero_crossfade"
        ) { item ->
            Box(modifier = Modifier.fillMaxSize()) {
                val artUrl = item.backdropUrl.ifBlank { item.posterUrl }
                if (artUrl.isNotBlank()) {
                    MediaArtwork(
                        imageUrl = artUrl,
                        title = item.title,
                        contentScale = ContentScale.Crop,
                        maxWidthPx = 960,
                        maxHeightPx = 540,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Multi-stop dark Cyber-Orbital scrim for crystal-clear contrast over any background
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ZuekoCyberGlass.copy(alpha = 0.96f),
                                    ZuekoCyberGlass.copy(alpha = 0.82f),
                                    ZuekoCyberGlass.copy(alpha = 0.38f)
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isTv) 26.dp else 18.dp, vertical = if (isTv) 22.dp else 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Badges Row (4K / LATINO / EN VIVO + Hero Switcher Dots)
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

            // Bottom Title + Clean Synopsis + Primary Play & AI Summary CTAs
            Column(
                modifier = Modifier.fillMaxWidth(if (isTv) 0.76f else 0.96f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = hero.title,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (isTv) 28.sp else 22.sp,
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
                    fontSize = if (isTv) 14.sp else 12.sp,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(2.dp))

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
                    if (items.size > 1) {
                        GlassButton(
                            text = "Siguiente destaque",
                            icon = ZuekoIcons.FastForward,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            onClick = { onSelectIndex((safeIdx + 1) % items.size) }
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
    var isFocused by remember { mutableStateOf(false) }
    val pulse = rememberInfiniteTransition(label = "saturn_orb_pulse")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_glow"
    )

    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .scale(if (isFocused) 1.08f else 1f)
            .shadow(
                elevation = if (isFocused) 22.dp else 14.dp,
                shape = shape,
                clip = false,
                ambientColor = ZuekoViolet,
                spotColor = ZuekoSky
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
                width = if (isFocused) 2.6.dp else 1.5.dp,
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
                                .border(1.4.dp, Brush.linearGradient(listOf(ZuekoViolet, ZuekoSky)), CircleShape),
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

                    if (matchedM3uItems.isNotEmpty()) {
                        item(key = "ai_m3u_hdr") {
                            Text(
                                text = "En tus listas M3U (${matchedM3uItems.size})",
                                color = ZuekoEmerald,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                        item(key = "ai_m3u_row") {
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

                    if (matchedVodItems.isNotEmpty()) {
                        item(key = "ai_vod_hdr") {
                            Text(
                                text = "Catálogo y Complementos (${matchedVodItems.size})",
                                color = ZuekoViolet,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                        item(key = "ai_vod_row") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(matchedVodItems, key = { "z_ai_${it.primaryMetaId}" }) { card ->
                                    GlassFocusableCard(
                                        onClick = { onOpenVodItem(card) },
                                        modifier = Modifier.width(142.dp)
                                    ) {
                                        Column {
                                            MediaArtwork(
                                                imageUrl = card.posterUrl,
                                                title = card.title,
                                                maxWidthPx = 280,
                                                maxHeightPx = 420,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(185.dp)
                                            )
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text(
                                                    text = card.title,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = card.aiReason.ifBlank { card.year.ifBlank { card.mediaType.label } },
                                                    color = ZuekoTextSecondary,
                                                    fontSize = 10.sp,
                                                    maxLines = 2,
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
