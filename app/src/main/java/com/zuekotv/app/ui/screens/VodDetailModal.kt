package com.zuekotv.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.VodAddonStream
import com.zuekotv.app.data.model.VodDetailedMeta
import com.zuekotv.app.data.model.VodEpisodeInfo
import com.zuekotv.app.data.model.VodStreamFilterChip
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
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
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoSpaceDark
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.util.DynamicAccentExtractor
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VodDetailScreenModal(
    meta: VodDetailedMeta?,
    isLoadingMeta: Boolean,
    selectedEpisode: VodEpisodeInfo?,
    streams: List<VodAddonStream>,
    isLoadingStreams: Boolean,
    installedAddonCount: Int,
    isInWatchlist: Boolean,
    isGroqReady: Boolean,
    isStreamAssistantReady: Boolean,
    isAskingStreamAssistant: Boolean,
    aiStreamExplanation: String,
    dynamicAccentEnabled: Boolean = true,
    watchProgressMap: Map<String, WatchProgressEntity>,
    onSelectEpisode: (VodEpisodeInfo) -> Unit,
    onPlayStream: (VodAddonStream, forceFromStart: Boolean) -> Unit,
    onResumeQuick: (forceFromStart: Boolean) -> Unit,
    onToggleWatchlist: () -> Unit,
    onOpenWhatIsItAboutAi: () -> Unit,
    onAskAiBestStream: () -> Unit,
    onToggleEpisodeWatched: (VodEpisodeInfo, Boolean) -> Unit,
    onRefreshStreams: () -> Unit,
    onGoToAddonSettings: () -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val isTv = LocalIsTvDevice.current
    val config = LocalConfiguration.current
    val isWide = isTv || config.screenWidthDp >= 680
    val baseThemeAccent = LocalDynamicAccentColor.current

    var posterExtractedAccent by remember(meta?.imdbId) { mutableStateOf<Color?>(null) }
    var selectedStreamFilter by remember(meta?.imdbId, selectedEpisode?.episodeId) {
        mutableStateOf(VodStreamFilterChip.ALL)
    }

    LaunchedEffect(meta?.posterUrl, dynamicAccentEnabled) {
        if (dynamicAccentEnabled && !meta?.posterUrl.isNullOrBlank()) {
            posterExtractedAccent = DynamicAccentExtractor.extractForPosterUrl(context, meta!!.posterUrl)
        } else {
            posterExtractedAccent = null
        }
    }

    val animatedModalAccent by animateColorAsState(
        targetValue = if (dynamicAccentEnabled) (posterExtractedAccent ?: baseThemeAccent) else ZuekoCyan,
        animationSpec = tween(550),
        label = "poster_accent_anim"
    )

    val primaryFocusRequester = remember { FocusRequester() }

    LaunchedEffect(meta?.imdbId, isLoadingMeta) {
        if (!isLoadingMeta && meta != null && isTv) {
            delay(70L)
            runCatching { primaryFocusRequester.requestFocus() }
        }
    }

    CompositionLocalProvider(LocalDynamicAccentColor provides animatedModalAccent) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ZuekoSpaceDark)
        ) {
            val backdropUrl = meta?.backdropUrl?.ifBlank { meta.posterUrl }.orEmpty()
            if (backdropUrl.isNotBlank()) {
                val bgReq = remember(backdropUrl) {
                    ImageRequest.Builder(context)
                        .data(backdropUrl)
                        .size(640, 360)
                        .precision(Precision.INEXACT)
                        .crossfade(false)
                        .build()
                }
                val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.blur(22.dp)
                } else Modifier

                AsyncImage(
                    model = bgReq,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.42f,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurMod)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xCC050816),
                                Color(0xE6050816),
                                Color(0xFA050816)
                            )
                        )
                    )
            )

            if (isLoadingMeta && meta == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = animatedModalAccent)
                        Spacer(Modifier.height(12.dp))
                        Text("Cargando ficha completa...", color = Color.White, fontSize = 14.sp)
                    }
                }
                return@Box
            }

            val detail = meta ?: return@Box

            val activeProgressKey = if (detail.mediaType == MediaType.SERIES) {
                selectedEpisode?.episodeId.orEmpty()
            } else {
                detail.imdbId
            }
            val activeWp = watchProgressMap[activeProgressKey]
            val hasResumablePos = activeWp != null && !activeWp.isCompleted && activeWp.positionMs > 5_000L

            val seasons = remember(detail.episodes) {
                detail.episodes.map { it.season }.distinct().sorted()
            }
            var activeSeason by remember(seasons, selectedEpisode?.season) {
                mutableIntStateOf(selectedEpisode?.season ?: seasons.firstOrNull() ?: 1)
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. Top Navigation Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        GlassButton(
                            text = "Volver",
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            onClick = onDismiss,
                            modifier = if (!hasResumablePos) Modifier.focusRequester(primaryFocusRequester) else Modifier
                        )

                        Text(
                            text = if (detail.imdbId.startsWith("tt")) "IMDb ${detail.imdbId}" else "ID ${detail.imdbId}",
                            color = ZuekoTextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 2. Hero Poster + Metadata + Auto-Translated Synopsis + "¿De qué trata? (IA)"
                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth(), extraOpacityBoost = 0.20f) {
                        if (isWide) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                MediaArtwork(
                                    imageUrl = detail.posterUrl,
                                    title = detail.title,
                                    modifier = Modifier
                                        .width(155.dp)
                                        .height(230.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                VodHeroInfoColumn(
                                    detail = detail,
                                    selectedEpisode = selectedEpisode,
                                    activeWp = activeWp,
                                    hasResumablePos = hasResumablePos,
                                    hasPlayableStream = streams.any { !it.requiresExternalApp } || !activeWp?.streamUrl.isNullOrBlank(),
                                    isInWatchlist = isInWatchlist,
                                    isGroqReady = isGroqReady,
                                    primaryFocusRequester = primaryFocusRequester,
                                    onResumeQuick = onResumeQuick,
                                    onToggleWatchlist = onToggleWatchlist,
                                    onOpenWhatIsItAboutAi = onOpenWhatIsItAboutAi,
                                    onOpenTrailer = { ytId ->
                                        openYoutubeTrailer(context, ytId, onShowToast)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    MediaArtwork(
                                        imageUrl = detail.posterUrl,
                                        title = detail.title,
                                        modifier = Modifier
                                            .width(115.dp)
                                            .height(172.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = detail.title,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 20.sp,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = listOfNotNull(
                                                detail.year.takeIf { it.isNotBlank() },
                                                detail.rating.takeIf { it.isNotBlank() }?.let { "★ $it" },
                                                detail.genres.takeIf { it.isNotBlank() }
                                            ).joinToString(" • "),
                                            color = animatedModalAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                VodHeroInfoColumn(
                                    detail = detail,
                                    selectedEpisode = selectedEpisode,
                                    activeWp = activeWp,
                                    hasResumablePos = hasResumablePos,
                                    hasPlayableStream = streams.any { !it.requiresExternalApp } || !activeWp?.streamUrl.isNullOrBlank(),
                                    isInWatchlist = isInWatchlist,
                                    isGroqReady = isGroqReady,
                                    primaryFocusRequester = primaryFocusRequester,
                                    showTitleAndMeta = false,
                                    onResumeQuick = onResumeQuick,
                                    onToggleWatchlist = onToggleWatchlist,
                                    onOpenWhatIsItAboutAi = onOpenWhatIsItAboutAi,
                                    onOpenTrailer = { ytId ->
                                        openYoutubeTrailer(context, ytId, onShowToast)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // 3. Series Season & Episode Selector
                if (detail.mediaType == MediaType.SERIES && seasons.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Temporadas y Capítulos",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(seasons, key = { it }) { sNum ->
                                    GlassFilterChip(
                                        label = "Temporada $sNum",
                                        selected = activeSeason == sNum,
                                        onClick = {
                                            activeSeason = sNum
                                            detail.episodes.firstOrNull { it.season == sNum }?.let(onSelectEpisode)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    val seasonEpisodes = detail.episodes.filter { it.season == activeSeason }
                    items(seasonEpisodes, key = { it.episodeId }) { ep ->
                        val epWp = watchProgressMap[ep.episodeId]
                        val isWatched = epWp?.isCompleted == true
                        val isSel = selectedEpisode?.episodeId == ep.episodeId
                        val progressFrac = if (epWp != null && epWp.durationMs > 0L && !isWatched) {
                            (epWp.positionMs.toFloat() / epWp.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        GlassFocusableCard(
                            onClick = { onSelectEpisode(ep) },
                            selected = isSel,
                            focusScale = 1.015f,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (ep.thumbnailUrl.isNotBlank()) {
                                    MediaArtwork(
                                        imageUrl = ep.thumbnailUrl,
                                        title = ep.title,
                                        maxWidthPx = 280,
                                        maxHeightPx = 160,
                                        modifier = Modifier
                                            .width(96.dp)
                                            .height(56.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(Modifier.width(12.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = if (isSel) animatedModalAccent else ZuekoSky,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "S${ep.season}E${ep.episode} — ${ep.title}",
                                        color = if (isSel) animatedModalAccent else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ep.synopsis.isNotBlank()) {
                                        Text(
                                            text = ep.synopsis,
                                            color = ZuekoTextSecondary,
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (progressFrac > 0.02f) {
                                        Spacer(Modifier.height(5.dp))
                                        LinearProgressIndicator(
                                            progress = { progressFrac },
                                            color = animatedModalAccent,
                                            trackColor = Color.White.copy(alpha = 0.18f),
                                            modifier = Modifier
                                                .fillMaxWidth(0.60f)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(50))
                                        )
                                    }
                                }

                                if (isWatched) {
                                    Text(
                                        text = "✓ Visto",
                                        color = ZuekoEmerald,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                                GlassIconButton(
                                    icon = Icons.Default.Check,
                                    contentDescription = "Marcar visto",
                                    tint = if (isWatched) ZuekoEmerald else ZuekoTextMuted,
                                    onClick = { onToggleEpisodeWatched(ep, !isWatched) }
                                )
                            }
                        }
                    }
                }

                // 4. Available VOD Add-on Streams Header + Smart Stream Assistant ("Elegir mejor para mi TV (IA)")
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val targetSubtitle = if (detail.mediaType == MediaType.SERIES && selectedEpisode != null) {
                                "Fuentes disponibles — S${selectedEpisode.season}E${selectedEpisode.episode}: ${selectedEpisode.title}"
                            } else {
                                "Fuentes disponibles (${streams.size})"
                            }
                            Text(
                                text = targetSubtitle,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Consultando tus Extensiones VOD compatibles en paralelo",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isStreamAssistantReady && streams.size >= 2 && !isLoadingStreams) {
                                GlassButton(
                                    text = if (isAskingStreamAssistant) "Analizando..." else "Elegir mejor para mi TV (IA)",
                                    icon = ZuekoIcons.Sparkles,
                                    accent = true,
                                    enabled = !isAskingStreamAssistant,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    onClick = onAskAiBestStream
                                )
                            }
                            GlassIconButton(
                                icon = Icons.Default.Refresh,
                                contentDescription = "Actualizar fuentes",
                                tint = animatedModalAccent,
                                onClick = onRefreshStreams
                            )
                        }
                    }
                }

                if (aiStreamExplanation.isNotBlank()) {
                    item {
                        GlassPanel(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            extraOpacityBoost = 0.28f
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(ZuekoIcons.Sparkles, contentDescription = null, tint = ZuekoEmerald, modifier = Modifier.size(18.dp))
                                Text(
                                    text = aiStreamExplanation,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // 5. Streams List / Empty Add-ons Onboarding
                when {
                    installedAddonCount == 0 -> {
                        item {
                            GlassPanel(modifier = Modifier.fillMaxWidth(), extraOpacityBoost = 0.24f) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Aún no tienes Extensiones VOD (Add-ons) de fuentes instaladas",
                                        color = animatedModalAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "Para reproducir películas y series del catálogo, agrega tus add-ons compatibles (manifest.json) en Ajustes → Extensiones VOD o envíalos desde tu teléfono con QR Celular.",
                                        color = ZuekoTextSecondary,
                                        fontSize = 13.sp
                                    )
                                    GlassButton(
                                        text = "Ir a Ajustes → Extensiones VOD",
                                        icon = Icons.Default.Settings,
                                        accent = true,
                                        onClick = onGoToAddonSettings
                                    )
                                }
                            }
                        }
                    }

                    isLoadingStreams && streams.isEmpty() -> {
                        item(key = "streams_loading_initial") {
                            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = animatedModalAccent, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                    Text("Consultando enlaces HTTP directos en tus complementos activos...", color = Color.White, fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    streams.isEmpty() -> {
                        item(key = "streams_empty") {
                            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "No se encontraron enlaces directos HTTP para este título en los complementos activos.",
                                        color = ZuekoTextSecondary,
                                        fontSize = 13.sp
                                    )
                                    GlassButton(
                                        text = "Gestionar Complementos (Addons)",
                                        icon = Icons.Default.Settings,
                                        onClick = onGoToAddonSettings
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        if (isLoadingStreams) {
                            item(key = "streams_progressive_banner") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                ) {
                                    CircularProgressIndicator(color = animatedModalAccent, modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = "Recibiendo fuentes en paralelo (${streams.size} listas para reproducir)...",
                                        color = ZuekoSky,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        item(key = "streams_filter_chips") {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VodStreamFilterChip.entries.forEach { chip ->
                                    GlassFilterChip(
                                        label = chip.label,
                                        selected = selectedStreamFilter == chip,
                                        onClick = { selectedStreamFilter = chip }
                                    )
                                }
                            }
                        }

                        val filteredStreams = streams.filter { s ->
                            when (selectedStreamFilter) {
                                VodStreamFilterChip.ALL -> true
                                VodStreamFilterChip.LATIN_ESP -> {
                                    s.languageBadge.contains("Latino", ignoreCase = true) ||
                                        s.languageBadge.contains("Español", ignoreCase = true) ||
                                        s.languageBadge.contains("Castellano", ignoreCase = true) ||
                                        s.languageBadge.contains("Dual", ignoreCase = true)
                                }
                                VodStreamFilterChip.Q_1080P -> s.qualityBadge == "1080p"
                                VodStreamFilterChip.Q_4K -> s.qualityBadge == "4K"
                                VodStreamFilterChip.DIRECT -> !s.isTorrent && !s.requiresExternalApp
                            }
                        }

                        if (filteredStreams.isEmpty()) {
                            item(key = "streams_filter_empty") {
                                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Ninguna fuente coincide con el filtro '${selectedStreamFilter.label}'. Elige 'Todos' para ver las ${streams.size} fuentes.",
                                        color = ZuekoTextSecondary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            }
                        } else {
                            items(
                                items = filteredStreams,
                                key = { "${it.addonName}_${it.directUrl}_${it.externalOrMagnetUri}_${it.ytId}_${it.fileIdx}_${it.title.hashCode()}" }
                            ) { stream ->
                                val extUri = stream.externalOrMagnetUri.ifBlank { stream.directUrl }
                                VodStreamSourceCard(
                                    stream = stream,
                                    hasResumablePos = hasResumablePos,
                                    onPlay = {
                                        when {
                                            stream.isYouTube && stream.ytId.isNotBlank() -> {
                                                openYoutubeTrailer(context, stream.ytId, onShowToast)
                                            }
                                            stream.requiresExternalApp -> {
                                                openExternalStreamUri(context, extUri, onShowToast)
                                            }
                                            else -> {
                                                onPlayStream(stream, false)
                                            }
                                        }
                                    },
                                    onOpenExternalApp = if (extUri.isNotBlank()) {
                                        { openExternalStreamUri(context, extUri, onShowToast) }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VodHeroInfoColumn(
    detail: VodDetailedMeta,
    selectedEpisode: VodEpisodeInfo?,
    activeWp: WatchProgressEntity?,
    hasResumablePos: Boolean,
    hasPlayableStream: Boolean,
    isInWatchlist: Boolean,
    isGroqReady: Boolean,
    primaryFocusRequester: FocusRequester,
    showTitleAndMeta: Boolean = true,
    onResumeQuick: (forceFromStart: Boolean) -> Unit,
    onToggleWatchlist: () -> Unit,
    onOpenWhatIsItAboutAi: () -> Unit,
    onOpenTrailer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dynAccent = LocalDynamicAccentColor.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showTitleAndMeta) {
            Text(
                text = detail.title,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(
                    detail.year.takeIf { it.isNotBlank() },
                    detail.rating.takeIf { it.isNotBlank() }?.let { "★ $it" },
                    detail.genres.takeIf { it.isNotBlank() }
                ).joinToString(" • "),
                color = dynAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (detail.synopsis.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = detail.synopsis,
                    color = ZuekoTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
                if (detail.isSynopsisAiTranslated) {
                    Text(
                        text = "✨ Sinopsis traducida al español con IA",
                        color = dynAccent.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (hasResumablePos && activeWp != null) {
            val frac = if (activeWp.durationMs > 0L) {
                (activeWp.positionMs.toFloat() / activeWp.durationMs.toFloat()).coerceIn(0.03f, 0.98f)
            } else 0.35f
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val epPrefix = if (detail.mediaType == MediaType.SERIES && selectedEpisode != null) {
                    "S${selectedEpisode.season}E${selectedEpisode.episode} • "
                } else ""
                val addonTag = activeWp.addonName.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                Text(
                    text = "${epPrefix}En progreso: ${formatDurationMs(activeWp.positionMs)}" +
                        (if (activeWp.durationMs > 0L) " / ${formatDurationMs(activeWp.durationMs)}" else "") +
                        addonTag,
                    color = ZuekoEmerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                LinearProgressIndicator(
                    progress = { frac },
                    color = dynAccent,
                    trackColor = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (hasResumablePos && activeWp != null && hasPlayableStream) {
                GlassButton(
                    text = "Continuar (${formatDurationMs(activeWp.positionMs)})",
                    icon = Icons.Default.PlayArrow,
                    accent = true,
                    modifier = Modifier.focusRequester(primaryFocusRequester),
                    onClick = { onResumeQuick(false) }
                )
                GlassButton(
                    text = "Desde el inicio",
                    icon = Icons.Default.Refresh,
                    onClick = { onResumeQuick(true) }
                )
            }

            GlassButton(
                text = if (isInWatchlist) "✓ En Mi Lista" else "+ Mi Lista",
                icon = if (isInWatchlist) Icons.Default.Check else Icons.Default.Add,
                accent = isInWatchlist && !hasResumablePos,
                onClick = onToggleWatchlist
            )

            // "Resumen IA sin spoilers" right beside "Ver Tráiler"
            GlassButton(
                text = "Resumen IA sin spoilers",
                icon = ZuekoIcons.Sparkles,
                onClick = onOpenWhatIsItAboutAi
            )

            if (detail.youtubeTrailerId.isNotBlank()) {
                GlassButton(
                    text = "Ver Tráiler",
                    icon = Icons.Default.PlayArrow,
                    onClick = { onOpenTrailer(detail.youtubeTrailerId) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VodStreamSourceCard(
    stream: VodAddonStream,
    hasResumablePos: Boolean,
    onPlay: () -> Unit,
    onOpenExternalApp: (() -> Unit)? = null
) {
    val dynAccent = LocalDynamicAccentColor.current
    val friendlyLangBadge = when (stream.languageBadge) {
        "Latino" -> "Español Latino"
        "Castellano" -> "Castellano"
        "Español" -> "Español Latino"
        "Sub Español" -> "Subtitulado"
        else -> stream.languageBadge
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GlassFocusableCard(
            onClick = onPlay,
            selected = stream.isAiRecommended,
            focusScale = 1.015f,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f)
        ) { isFocused ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (stream.isAiRecommended) {
                            BadgePill(
                                text = "✨ Mejor para tu TV (IA)",
                                bg = dynAccent.copy(alpha = 0.34f),
                                fg = Color.White
                            )
                        } else if (stream.isRecommendedForTv) {
                            BadgePill(
                                text = "★ Recomendado TV",
                                bg = ZuekoEmerald.copy(alpha = 0.28f),
                                fg = ZuekoEmerald
                            )
                        }
                        BadgePill(text = stream.addonName, bg = ZuekoViolet.copy(alpha = 0.30f), fg = Color.White)
                        BadgePill(
                            text = friendlyLangBadge,
                            bg = ZuekoSky.copy(alpha = 0.24f),
                            fg = ZuekoSky
                        )
                        BadgePill(
                            text = stream.qualityBadge,
                            bg = if (stream.qualityBadge == "4K") ZuekoAmber.copy(alpha = 0.26f) else dynAccent.copy(alpha = 0.22f),
                            fg = if (stream.qualityBadge == "4K") ZuekoAmber else dynAccent
                        )
                        BadgePill(
                            text = when {
                                stream.isYouTube -> "YouTube"
                                stream.isTorrent -> "Torrent"
                                stream.requiresExternalApp -> "Web Externa"
                                else -> "HTTP Directo"
                            },
                            bg = if (stream.isTorrent) Color(0xFF0EA5E9).copy(alpha = 0.24f) else ZuekoEmerald.copy(alpha = 0.22f),
                            fg = if (stream.isTorrent) ZuekoSky else ZuekoEmerald
                        )
                        if (stream.sizeLabel.isNotBlank()) {
                            BadgePill(
                                text = stream.sizeLabel,
                                bg = Color.White.copy(alpha = 0.12f),
                                fg = Color.White
                            )
                        }
                        if (stream.seeders != null) {
                            BadgePill(
                                text = "👤 ${stream.seeders}",
                                bg = if (stream.seeders >= 10) ZuekoEmerald.copy(alpha = 0.22f) else ZuekoAmber.copy(alpha = 0.22f),
                                fg = if (stream.seeders >= 10) ZuekoEmerald else ZuekoAmber
                            )
                        }
                    }
                    Text(
                        text = stream.title,
                        color = if (isFocused) Color.White else ZuekoTextSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(10.dp))

                Icon(
                    imageVector = if (stream.requiresExternalApp) ZuekoIcons.ExternalPlayer else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = if (stream.requiresExternalApp) ZuekoAmber else if (hasResumablePos) ZuekoEmerald else dynAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (onOpenExternalApp != null && !stream.requiresExternalApp) {
            GlassIconButton(
                icon = ZuekoIcons.ExternalPlayer,
                contentDescription = "App externa",
                tint = ZuekoTextSecondary,
                buttonSize = 40.dp,
                iconSize = 18.dp,
                onClick = onOpenExternalApp
            )
        }
    }
}

@Composable
private fun BadgePill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = fg,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

private fun openYoutubeTrailer(context: android.content.Context, ytId: String, onToast: (String) -> Unit) {
    val cleanId = ytId.trim()
    if (cleanId.isBlank()) return
    val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$cleanId")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$cleanId")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(appIntent) }
        .recoverCatching { context.startActivity(webIntent) }
        .onFailure { onToast("No se encontró reproductor de YouTube o navegador en este dispositivo") }
}

private fun openExternalStreamUri(context: android.content.Context, uriStr: String, onToast: (String) -> Unit) {
    if (uriStr.isBlank()) return
    val intent = Intent(Intent.ACTION_VIEW).apply {
        if (uriStr.startsWith("magnet:", ignoreCase = true)) {
            data = Uri.parse(uriStr)
        } else {
            setDataAndType(Uri.parse(uriStr), "video/*")
        }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
        .recoverCatching {
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
        .onFailure {
            onToast("No hay una app externa compatible instalada para abrir este enlace")
        }
}
