package com.zuekotv.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.model.DeviceHealthTelemetry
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
import com.zuekotv.app.ui.theme.ZuekoCyberGlass
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoSpaceDark
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.util.BestUrlSelectorEngine
import com.zuekotv.app.util.DynamicAccentExtractor
import kotlinx.coroutines.delay

/**
 * Movie & Series Detail Sheet (v1.2.1 Zero-Overlap Two-Column Architecture):
 * Rendered strictly inside the content zone BELOW `TopStatusBar` (`52.dp`) so Time & Temperature are NEVER covered.
 * - Top Fixed Two-Column Row:
 *   1. Left Column (58% width — `weight(0.58f)`): Description / Synopsis drawer with compact poster, title, year,
 *      duration, rating, director, cast, genre, quick actions, and Season/Episode selector if series.
 *   2. Right Column (42% width — `weight(0.42f)`, constant fixed height): Fixed Stable Drawer
 *      `"⚡ Mejor URL para TV (IA)"` with Saturn icon (`ZuekoIcons.SaturnOrb`), live Anti-RAM/Anti-Cache telemetry,
 *      `#1 Mejor URL para TV` 1-line summary, and 1-click `OK` focused `"▶ Reproducir ahora"` button.
 * - Bottom Zone: D-Pad navigable list of all available URLs/torrents with hybrid badges (`DIRECTO`, `TORRENT ⚡`,
 *   `DEBRID ⚡`, `M3U`, `👤 seeders`, `GB`, `4K/1080p/720p`, `Español Latino/Dual/Sub`).
 */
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
    isInWeeklyPlan: Boolean = false,
    currentTasteFeedback: String = "",
    isGroqReady: Boolean,
    isStreamAssistantReady: Boolean,
    isAskingStreamAssistant: Boolean,
    aiStreamExplanation: String,
    dynamicAccentEnabled: Boolean = true,
    watchProgressMap: Map<String, WatchProgressEntity>,
    onSelectEpisode: (VodEpisodeInfo) -> Unit,
    onPlayStream: (VodAddonStream, forceFromStart: Boolean) -> Unit,
    onResumeQuick: (forceFromStart: Boolean) -> Unit,
    onPlayBestUrlForTvAi: () -> Unit = {},
    onAddToWeeklyPlan: () -> Unit = {},
    onRateTasteFeedback: (String) -> Unit = {},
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

    val deviceHealth = remember(meta?.imdbId, streams.size) {
        BestUrlSelectorEngine.readDeviceHealthTelemetry(context)
    }

    LaunchedEffect(meta?.posterUrl, dynamicAccentEnabled, isTv) {
        if (!isTv && dynamicAccentEnabled && !meta?.posterUrl.isNullOrBlank()) {
            posterExtractedAccent = DynamicAccentExtractor.extractForPosterUrl(context, meta!!.posterUrl)
        } else {
            posterExtractedAccent = null
        }
    }

    val targetModalAccent = if (dynamicAccentEnabled) (posterExtractedAccent ?: baseThemeAccent) else ZuekoCyan
    val animatedModalAccent = if (isTv) {
        targetModalAccent
    } else {
        val anim by animateColorAsState(
            targetValue = targetModalAccent,
            animationSpec = tween(450),
            label = "poster_accent_anim"
        )
        anim
    }

    val primaryPlayFocusRequester = remember { FocusRequester() }
    val backButtonFocusRequester = remember { FocusRequester() }

    val playableStreams = remember(streams) {
        streams.filter { !it.requiresExternalApp }
    }

    val bestSelection = remember(streams, isTv, deviceHealth) {
        val aiIdx = streams.indexOfFirst { it.isAiRecommended }
        val baseResult = BestUrlSelectorEngine.selectBestVodStreamForTv(
            streams = streams,
            isTvDevice = isTv,
            health = deviceHealth
        )
        if (aiIdx >= 0 && baseResult != null) {
            val aiWinner = streams[aiIdx]
            baseResult.copy(
                bestIndex = aiIdx,
                isAiVerified = true,
                summaryLineEs = BestUrlSelectorEngine.buildCompactDrawerSummaryEs(aiWinner, null, deviceHealth)
            )
        } else {
            baseResult
        }
    }

    LaunchedEffect(meta?.imdbId, isLoadingMeta, playableStreams.isNotEmpty()) {
        if (!isLoadingMeta && meta != null && isTv) {
            delay(75L)
            if (playableStreams.isNotEmpty()) {
                runCatching { primaryPlayFocusRequester.requestFocus() }
            } else {
                runCatching { backButtonFocusRequester.requestFocus() }
            }
        }
    }

    CompositionLocalProvider(LocalDynamicAccentColor provides animatedModalAccent) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ZuekoSpaceDark)
        ) {
            // Skip full-screen alpha backdrop layer on Android TV (zero dynamic alpha layers, pure 60 FPS dark gradient)
            val backdropUrl = meta?.backdropUrl?.ifBlank { meta.posterUrl }.orEmpty()
            if (!isTv && backdropUrl.isNotBlank()) {
                val bgReq = remember(backdropUrl) {
                    ImageRequest.Builder(context)
                        .data(backdropUrl)
                        .size(640, 360)
                        .precision(Precision.INEXACT)
                        .bitmapConfig(android.graphics.Bitmap.Config.RGB_565)
                        .allowRgb565(true)
                        .allowHardware(true)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = bgReq,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.28f,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xD9050816),
                                Color(0xEE050816),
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
                        Text("Cargando ficha cinematográfica...", color = Color.White, fontSize = 14.sp)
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
            val seasonEpisodes = remember(detail.episodes, activeSeason) {
                detail.episodes.filter { it.season == activeSeason }
            }

            val fixedTopDrawerHeight: Dp = if (detail.mediaType == MediaType.SERIES && seasons.isNotEmpty()) {
                308.dp
            } else {
                268.dp
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .focusGroup(),
                contentPadding = PaddingValues(
                    start = if (isTv) 20.dp else 14.dp,
                    end = if (isTv) 20.dp else 14.dp,
                    top = 10.dp,
                    bottom = 36.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. TWO FIXED COLUMNS BELOW TOPSTATUSBAR (58% Left Description | 42% Right Fixed Best URL AI Drawer)
                item(key = "vod_two_column_fixed_header", contentType = "two_col_header") {
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // LEFT COLUMN (58% width): Description / Synopsis + Compact Poster + Season/Episode Selector
                            LeftDescriptionSynopsisDrawer(
                                detail = detail,
                                seasons = seasons,
                                activeSeason = activeSeason,
                                seasonEpisodes = seasonEpisodes,
                                selectedEpisode = selectedEpisode,
                                watchProgressMap = watchProgressMap,
                                isInWatchlist = isInWatchlist,
                                isInWeeklyPlan = isInWeeklyPlan,
                                currentTasteFeedback = currentTasteFeedback,
                                backButtonFocusRequester = backButtonFocusRequester,
                                onDismiss = onDismiss,
                                onSelectSeason = { sNum ->
                                    activeSeason = sNum
                                    detail.episodes.firstOrNull { it.season == sNum }?.let(onSelectEpisode)
                                },
                                onSelectEpisode = onSelectEpisode,
                                onToggleEpisodeWatched = onToggleEpisodeWatched,
                                onOpenTrailer = {
                                    openYoutubeTrailerOrSearch(
                                        context,
                                        detail.youtubeTrailerId,
                                        detail.title,
                                        detail.year,
                                        onShowToast
                                    )
                                },
                                onOpenWhatIsItAboutAi = onOpenWhatIsItAboutAi,
                                onAddToWeeklyPlan = onAddToWeeklyPlan,
                                onToggleWatchlist = onToggleWatchlist,
                                onRateTasteFeedback = onRateTasteFeedback,
                                fixedHeight = fixedTopDrawerHeight,
                                modifier = Modifier.weight(0.58f)
                            )

                            // RIGHT COLUMN (42% width, CONSTANT FIXED HEIGHT): "⚡ Mejor URL para TV (IA)" Saturn Drawer
                            RightFixedBestUrlAiDrawer(
                                streams = streams,
                                isLoadingStreams = isLoadingStreams,
                                installedAddonCount = installedAddonCount,
                                bestSelection = bestSelection,
                                aiStreamExplanation = aiStreamExplanation,
                                isAskingStreamAssistant = isAskingStreamAssistant,
                                deviceHealth = deviceHealth,
                                hasResumablePos = hasResumablePos,
                                activeWp = activeWp,
                                primaryPlayFocusRequester = primaryPlayFocusRequester,
                                onPlayBestNow = onPlayBestUrlForTvAi,
                                onResumeQuick = onResumeQuick,
                                onReevaluateAi = onAskAiBestStream,
                                onGoToAddonSettings = onGoToAddonSettings,
                                fixedHeight = fixedTopDrawerHeight,
                                modifier = Modifier.weight(0.42f)
                            )
                        }
                    } else {
                        // Mobile Portrait Fallback: Clean vertical stack of the two fixed-role drawers
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LeftDescriptionSynopsisDrawer(
                                detail = detail,
                                seasons = seasons,
                                activeSeason = activeSeason,
                                seasonEpisodes = seasonEpisodes,
                                selectedEpisode = selectedEpisode,
                                watchProgressMap = watchProgressMap,
                                isInWatchlist = isInWatchlist,
                                isInWeeklyPlan = isInWeeklyPlan,
                                currentTasteFeedback = currentTasteFeedback,
                                backButtonFocusRequester = backButtonFocusRequester,
                                onDismiss = onDismiss,
                                onSelectSeason = { sNum ->
                                    activeSeason = sNum
                                    detail.episodes.firstOrNull { it.season == sNum }?.let(onSelectEpisode)
                                },
                                onSelectEpisode = onSelectEpisode,
                                onToggleEpisodeWatched = onToggleEpisodeWatched,
                                onOpenTrailer = {
                                    openYoutubeTrailerOrSearch(
                                        context,
                                        detail.youtubeTrailerId,
                                        detail.title,
                                        detail.year,
                                        onShowToast
                                    )
                                },
                                onOpenWhatIsItAboutAi = onOpenWhatIsItAboutAi,
                                onAddToWeeklyPlan = onAddToWeeklyPlan,
                                onToggleWatchlist = onToggleWatchlist,
                                onRateTasteFeedback = onRateTasteFeedback,
                                fixedHeight = null,
                                modifier = Modifier.fillMaxWidth()
                            )

                            RightFixedBestUrlAiDrawer(
                                streams = streams,
                                isLoadingStreams = isLoadingStreams,
                                installedAddonCount = installedAddonCount,
                                bestSelection = bestSelection,
                                aiStreamExplanation = aiStreamExplanation,
                                isAskingStreamAssistant = isAskingStreamAssistant,
                                deviceHealth = deviceHealth,
                                hasResumablePos = hasResumablePos,
                                activeWp = activeWp,
                                primaryPlayFocusRequester = primaryPlayFocusRequester,
                                onPlayBestNow = onPlayBestUrlForTvAi,
                                onResumeQuick = onResumeQuick,
                                onReevaluateAi = onAskAiBestStream,
                                onGoToAddonSettings = onGoToAddonSettings,
                                fixedHeight = 236.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 2. BOTTOM ZONE (Below Both Fixed Columns): D-Pad Navigable List of All Available URLs / Torrents
                item(key = "vod_streams_bottom_hdr", contentType = "streams_hdr") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val targetSubtitle = if (detail.mediaType == MediaType.SERIES && selectedEpisode != null) {
                                "Todas las Fuentes — S${selectedEpisode.season}E${selectedEpisode.episode}: ${selectedEpisode.title} (${streams.size})"
                            } else {
                                "Todas las Fuentes y Torrents disponibles (${streams.size})"
                            }
                            Text(
                                text = targetSubtitle,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.focusGroup()
                            ) {
                                items(
                                    items = VodStreamFilterChip.entries,
                                    key = { it.name },
                                    contentType = { "stream_filter_chip" }
                                ) { chip ->
                                    GlassFilterChip(
                                        label = chip.label,
                                        selected = selectedStreamFilter == chip,
                                        onClick = { selectedStreamFilter = chip }
                                    )
                                }
                            }
                            GlassIconButton(
                                icon = Icons.Default.Refresh,
                                contentDescription = "Actualizar fuentes",
                                tint = animatedModalAccent,
                                buttonSize = 34.dp,
                                iconSize = 17.dp,
                                onClick = onRefreshStreams
                            )
                        }
                    }
                }

                when {
                    installedAddonCount == 0 -> {
                        item(key = "streams_no_addons", contentType = "empty_state") {
                            GlassPanel(modifier = Modifier.fillMaxWidth(), extraOpacityBoost = 0.22f) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Instala Complementos Stremio (HTTP Directo, Debrid o Torrents)",
                                            color = animatedModalAccent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Conecta NoTorrent, LAT-ADD, Torrentio, Comet o MediaFusion en Ajustes o por Puente QR.",
                                            color = ZuekoTextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    GlassButton(
                                        text = "Ir a Complementos",
                                        icon = Icons.Default.Settings,
                                        accent = true,
                                        onClick = onGoToAddonSettings
                                    )
                                }
                            }
                        }
                    }

                    isLoadingStreams && streams.isEmpty() -> {
                        item(key = "streams_loading_initial", contentType = "loading_state") {
                            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = animatedModalAccent,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.4.dp
                                    )
                                    Text(
                                        text = "Consultando flujos HTTP Directos, Debrid y Torrents en paralelo (timeout 4s)...",
                                        color = Color.White,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    streams.isEmpty() -> {
                        item(key = "streams_empty", contentType = "empty_state") {
                            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "No se encontraron enlaces para este título en los complementos activos.",
                                        color = ZuekoTextSecondary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    GlassButton(
                                        text = "Complementos",
                                        icon = Icons.Default.Settings,
                                        onClick = onGoToAddonSettings
                                    )
                                }
                            }
                        }
                    }

                    else -> {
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
                                VodStreamFilterChip.TORRENT -> s.isTorrent
                            }
                        }

                        if (filteredStreams.isEmpty()) {
                            item(key = "streams_filter_empty", contentType = "empty_state") {
                                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Ninguna fuente coincide con '${selectedStreamFilter.label}'. Elige 'Todos' (${streams.size}).",
                                        color = ZuekoTextSecondary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            val winnerStream = bestSelection?.bestIndex?.let { streams.getOrNull(it) }
                            items(
                                items = filteredStreams,
                                key = { "${it.addonName}_${it.directUrl}_${it.externalOrMagnetUri}_${it.ytId}_${it.fileIdx}_${it.title.hashCode()}" },
                                contentType = { "vod_stream_row" }
                            ) { stream ->
                                val extUri = stream.externalOrMagnetUri.ifBlank { stream.directUrl }
                                val isTopWinner = stream == winnerStream || stream.isAiRecommended
                                val isOversized = BestUrlSelectorEngine.isTorrentOversizedForTv(stream, deviceHealth)
                                VodStreamSourceCard(
                                    stream = stream,
                                    isTopWinner = isTopWinner,
                                    isOversizedWarning = isOversized,
                                    hasResumablePos = hasResumablePos,
                                    onPlay = {
                                        when {
                                            stream.isYouTube && stream.ytId.isNotBlank() -> {
                                                openYoutubeTrailerOrSearch(context, stream.ytId, detail.title, detail.year, onShowToast)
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
private fun LeftDescriptionSynopsisDrawer(
    detail: VodDetailedMeta,
    seasons: List<Int>,
    activeSeason: Int,
    seasonEpisodes: List<VodEpisodeInfo>,
    selectedEpisode: VodEpisodeInfo?,
    watchProgressMap: Map<String, WatchProgressEntity>,
    isInWatchlist: Boolean,
    isInWeeklyPlan: Boolean,
    currentTasteFeedback: String,
    backButtonFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSelectSeason: (Int) -> Unit,
    onSelectEpisode: (VodEpisodeInfo) -> Unit,
    onToggleEpisodeWatched: (VodEpisodeInfo, Boolean) -> Unit,
    onOpenTrailer: () -> Unit,
    onOpenWhatIsItAboutAi: () -> Unit,
    onAddToWeeklyPlan: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onRateTasteFeedback: (String) -> Unit,
    fixedHeight: Dp?,
    modifier: Modifier = Modifier
) {
    val dynAccent = LocalDynamicAccentColor.current
    val heightMod = if (fixedHeight != null) Modifier.height(fixedHeight) else Modifier

    GlassPanel(
        modifier = modifier.then(heightMod),
        shape = RoundedCornerShape(20.dp),
        extraOpacityBoost = 0.22f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top section: Compact Poster + Title + Metadata + Credits + Synopsis
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = fixedHeight != null),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassButton(
                        text = "Volver",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = onDismiss,
                        modifier = Modifier
                            .width(104.dp)
                            .focusRequester(backButtonFocusRequester)
                    )
                    MediaArtwork(
                        imageUrl = detail.posterUrl,
                        title = detail.title,
                        maxWidthPx = 220,
                        maxHeightPx = 330,
                        modifier = Modifier
                            .width(104.dp)
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = detail.title,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = listOfNotNull(
                            detail.year.takeIf { it.isNotBlank() },
                            detail.runtime.takeIf { it.isNotBlank() },
                            detail.ageCertification.takeIf { it.isNotBlank() },
                            detail.rating.takeIf { it.isNotBlank() }?.let { "★ $it" },
                            detail.genres.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        color = dynAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (detail.director.isNotBlank() || detail.cast.isNotBlank()) {
                        val creditsLine = buildString {
                            if (detail.director.isNotBlank()) append("Dir: ").append(detail.director)
                            if (detail.director.isNotBlank() && detail.cast.isNotBlank()) append(" • ")
                            if (detail.cast.isNotBlank()) append("Reparto: ").append(detail.cast)
                        }
                        Text(
                            text = creditsLine,
                            color = ZuekoSky,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = detail.synopsis.ifBlank { "Sinopsis disponible en tu catálogo activo." },
                        color = ZuekoTextSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 17.5.sp,
                        maxLines = if (detail.mediaType == MediaType.SERIES) 3 else 4,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Compact quick actions inside Left Description Drawer
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GlassFilterChip(
                            label = "🎬 Tráiler",
                            selected = false,
                            onClick = onOpenTrailer
                        )
                        GlassFilterChip(
                            label = "✨ Análisis IA",
                            selected = false,
                            onClick = onOpenWhatIsItAboutAi
                        )
                        GlassFilterChip(
                            label = if (isInWeeklyPlan) "✓ Plan Semanal" else "+ Lista Semanal",
                            selected = isInWeeklyPlan,
                            onClick = onAddToWeeklyPlan
                        )
                        GlassFilterChip(
                            label = if (isInWatchlist) "✓ Mi Lista" else "+ Mi Lista",
                            selected = isInWatchlist,
                            onClick = onToggleWatchlist
                        )
                        GlassFilterChip(
                            label = "❤️",
                            selected = currentTasteFeedback == "LOVED",
                            onClick = { onRateTasteFeedback("LOVED") }
                        )
                        GlassFilterChip(
                            label = "✕",
                            selected = currentTasteFeedback == "NOT_FOR_ME",
                            onClick = { onRateTasteFeedback("NOT_FOR_ME") }
                        )
                    }
                }
            }

            // Inline Series Season & Episode Selector inside Left Column when Series
            if (detail.mediaType == MediaType.SERIES && seasons.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.focusGroup()
                    ) {
                        items(seasons, key = { "season_$it" }) { sNum ->
                            GlassFilterChip(
                                label = "T$sNum",
                                selected = activeSeason == sNum,
                                onClick = { onSelectSeason(sNum) }
                            )
                        }
                        items(seasonEpisodes, key = { "ep_${it.episodeId}" }) { ep ->
                            val epWp = watchProgressMap[ep.episodeId]
                            val watched = epWp?.isCompleted == true
                            val isSel = selectedEpisode?.episodeId == ep.episodeId
                            val label = buildString {
                                if (watched) append("✓ ")
                                append("E${ep.episode}: ${ep.title.take(18)}")
                            }
                            GlassFilterChip(
                                label = label,
                                selected = isSel,
                                onClick = { onSelectEpisode(ep) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Right Column (42% width, CONSTANT FIXED HEIGHT):
 * Fixed Stable Drawer `"⚡ Mejor URL para TV (IA)"` with Saturn icon (`ZuekoIcons.SaturnOrb`).
 * Never shrinks, never expands, and never invades `TopStatusBar`.
 */
@Composable
private fun RightFixedBestUrlAiDrawer(
    streams: List<VodAddonStream>,
    isLoadingStreams: Boolean,
    installedAddonCount: Int,
    bestSelection: com.zuekotv.app.data.model.BestUrlSelectionResult?,
    aiStreamExplanation: String,
    isAskingStreamAssistant: Boolean,
    deviceHealth: DeviceHealthTelemetry,
    hasResumablePos: Boolean,
    activeWp: WatchProgressEntity?,
    primaryPlayFocusRequester: FocusRequester,
    onPlayBestNow: () -> Unit,
    onResumeQuick: (forceFromStart: Boolean) -> Unit,
    onReevaluateAi: () -> Unit,
    onGoToAddonSettings: () -> Unit,
    fixedHeight: Dp,
    modifier: Modifier = Modifier
) {
    val winnerStream = remember(streams, bestSelection) {
        bestSelection?.bestIndex?.let { streams.getOrNull(it) }
    }

    GlassPanel(
        modifier = modifier.height(fixedHeight),
        shape = RoundedCornerShape(20.dp),
        borderAlpha = 0.62f,
        extraOpacityBoost = 0.28f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(15.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Header with Saturn Icon + Title + Live TV Anti-RAM/Disk Pill
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = ZuekoIcons.SaturnOrb,
                            contentDescription = "Saturno IA",
                            tint = ZuekoEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "⚡ Mejor URL para TV (IA)",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ZuekoEmerald.copy(alpha = 0.18f))
                            .border(1.dp, ZuekoEmerald.copy(alpha = 0.65f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "RAM ${deviceHealth.availRamMb} MB",
                            color = ZuekoEmerald,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = "Filtro Anti-RAM / Anti-Caché • Disco libre: ${deviceHealth.freeDiskMb} MB",
                    color = ZuekoSky,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 2. Constant-Slot #1 Winner Card (Never resizes the parent drawer)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xCC070B16))
                    .border(1.dp, ZuekoSky.copy(alpha = 0.36f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                when {
                    installedAddonCount == 0 -> {
                        Text(
                            text = "Sin complementos activos. Conecta un add-on HTTP o Torrent en Ajustes.",
                            color = ZuekoTextSecondary,
                            fontSize = 12.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    isLoadingStreams && winnerStream == null -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = ZuekoEmerald,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.2.dp
                            )
                            Text(
                                text = "Evaluando latencia HTTP y descartando archivos pesados...",
                                color = Color.White,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    winnerStream != null -> {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BadgePill(
                                    text = "#1 ${winnerStream.sourceKindBadge}",
                                    bg = ZuekoEmerald.copy(alpha = 0.30f),
                                    fg = ZuekoEmerald
                                )
                                BadgePill(
                                    text = winnerStream.addonName,
                                    bg = ZuekoViolet.copy(alpha = 0.30f),
                                    fg = Color.White
                                )
                                if (winnerStream.sizeLabel.isNotBlank()) {
                                    BadgePill(
                                        text = winnerStream.sizeLabel,
                                        bg = Color.White.copy(alpha = 0.12f),
                                        fg = Color.White
                                    )
                                }
                            }

                            val summaryText = aiStreamExplanation.takeIf { it.isNotBlank() }
                                ?: bestSelection?.summaryLineEs?.takeIf { it.isNotBlank() }
                                ?: "1080p Español Latino · Seguro para RAM del TV"

                            Text(
                                text = summaryText,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    else -> {
                        Text(
                            text = "Sin enlaces verificados aún para este título.",
                            color = ZuekoTextSecondary,
                            fontSize = 12.sp,
                            maxLines = 2
                        )
                    }
                }
            }

            // 3. Primary 1-Click "Reproducir ahora" CTA (Focused on OK) + Resume / Re-analyze
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (installedAddonCount == 0) {
                    GlassButton(
                        text = "Configurar Complementos",
                        icon = Icons.Default.Settings,
                        accent = true,
                        onClick = onGoToAddonSettings,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val playLabel = when {
                            isAskingStreamAssistant -> "Analizando IA..."
                            hasResumablePos && activeWp != null ->
                                "Reproducir ahora (${formatDurationMs(activeWp.positionMs)})"
                            else -> "Reproducir ahora"
                        }
                        GlassButton(
                            text = playLabel,
                            icon = Icons.Default.PlayArrow,
                            accent = true,
                            enabled = winnerStream != null && !isAskingStreamAssistant,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            onClick = onPlayBestNow,
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(primaryPlayFocusRequester)
                        )

                        if (hasResumablePos) {
                            GlassIconButton(
                                icon = Icons.Default.Refresh,
                                contentDescription = "Desde el inicio",
                                tint = ZuekoSky,
                                buttonSize = 36.dp,
                                iconSize = 17.dp,
                                onClick = { onResumeQuick(true) }
                            )
                        }

                        if (streams.size > 1) {
                            GlassIconButton(
                                icon = ZuekoIcons.SaturnOrb,
                                contentDescription = "Re-analizar con Groq IA",
                                tint = ZuekoEmerald,
                                buttonSize = 36.dp,
                                iconSize = 17.dp,
                                onClick = onReevaluateAi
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
private fun VodStreamSourceCard(
    stream: VodAddonStream,
    isTopWinner: Boolean,
    isOversizedWarning: Boolean,
    hasResumablePos: Boolean,
    onPlay: () -> Unit,
    onOpenExternalApp: (() -> Unit)? = null
) {
    val dynAccent = LocalDynamicAccentColor.current
    val friendlyLangBadge = when (stream.languageBadge) {
        "Latino" -> "Español Latino"
        "Castellano" -> "Castellano"
        "Español" -> "Español Latino"
        "Dual / Multi" -> "Dual"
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
            selected = isTopWinner,
            focusScale = 1.015f,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f)
        ) { isFocused ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isTopWinner) {
                            BadgePill(
                                text = "🪐 #1 Mejor URL TV (IA)",
                                bg = ZuekoEmerald.copy(alpha = 0.34f),
                                fg = Color.White
                            )
                        } else if (stream.isRecommendedForTv && !isOversizedWarning) {
                            BadgePill(
                                text = "★ Seguro TV",
                                bg = ZuekoEmerald.copy(alpha = 0.22f),
                                fg = ZuekoEmerald
                            )
                        }
                        if (isOversizedWarning) {
                            BadgePill(
                                text = "⚠ Pesado para RAM/Caché TV",
                                bg = ZuekoAmber.copy(alpha = 0.26f),
                                fg = ZuekoAmber
                            )
                        }
                        BadgePill(
                            text = if (stream.requiresExternalApp) "EXTERNO" else stream.sourceKindBadge,
                            bg = when {
                                stream.isDebrid -> ZuekoAmber.copy(alpha = 0.28f)
                                stream.isTorrent -> ZuekoSky.copy(alpha = 0.26f)
                                else -> ZuekoEmerald.copy(alpha = 0.24f)
                            },
                            fg = when {
                                stream.isDebrid -> ZuekoAmber
                                stream.isTorrent -> ZuekoSky
                                else -> ZuekoEmerald
                            }
                        )
                        BadgePill(text = stream.addonName, bg = ZuekoViolet.copy(alpha = 0.30f), fg = Color.White)
                        if (friendlyLangBadge.isNotBlank()) {
                            BadgePill(
                                text = friendlyLangBadge,
                                bg = ZuekoSky.copy(alpha = 0.22f),
                                fg = ZuekoSky
                            )
                        }
                        if (stream.qualityBadge.isNotBlank()) {
                            BadgePill(
                                text = stream.qualityBadge,
                                bg = if (stream.qualityBadge == "4K") ZuekoAmber.copy(alpha = 0.26f) else dynAccent.copy(alpha = 0.22f),
                                fg = if (stream.qualityBadge == "4K") ZuekoAmber else dynAccent
                            )
                        }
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
                        fontSize = 12.5.sp,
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
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        if (onOpenExternalApp != null && !stream.requiresExternalApp) {
            GlassIconButton(
                icon = ZuekoIcons.ExternalPlayer,
                contentDescription = "App externa",
                tint = ZuekoTextSecondary,
                buttonSize = 38.dp,
                iconSize = 17.dp,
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

private fun openYoutubeTrailerOrSearch(
    context: android.content.Context,
    ytId: String,
    title: String,
    year: String,
    onToast: (String) -> Unit
) {
    val cleanId = ytId.trim()
    if (cleanId.isNotBlank()) {
        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$cleanId")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$cleanId")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(appIntent) }
            .recoverCatching { context.startActivity(webIntent) }
            .onFailure { onToast("No se encontró reproductor de YouTube o navegador en este dispositivo") }
    } else {
        val query = Uri.encode("$title $year trailer oficial español".trim())
        val searchIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$query")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(searchIntent) }
            .onFailure { onToast("No se encontró YouTube o navegador en este dispositivo") }
    }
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
