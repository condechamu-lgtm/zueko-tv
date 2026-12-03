package com.zuekotv.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.SeriesGroupSummary
import com.zuekotv.app.data.local.WatchProgressEntity
import com.zuekotv.app.data.model.StremioDetailedMeta
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary

@Composable
fun MoviesScreen(
    categories: List<String>,
    selectedCategory: String,
    movies: List<MediaItemEntity>,
    onSelectCategory: (String) -> Unit,
    onOpenMovieDetail: (MediaItemEntity) -> Unit,
    isCategoryLocked: (String) -> Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Películas (VOD + Plugins)",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Text(
            text = "${movies.size} títulos combinados desde tus listas M3U, Xtream y Plugins Stremio",
            fontSize = 12.sp,
            color = ZuekoTextSecondary
        )

        Spacer(Modifier.height(14.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 14.dp)
        ) {
            item {
                GlassFilterChip(
                    label = "Todos los géneros",
                    selected = selectedCategory.isEmpty(),
                    onClick = { onSelectCategory("") }
                )
            }
            items(categories, key = { it }) { cat ->
                val locked = isCategoryLocked(cat)
                GlassFilterChip(
                    label = cat,
                    leadingTextBadge = if (locked) "🔒" else null,
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) }
                )
            }
        }

        if (movies.isEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Aún no hay películas cargadas. Agrega una lista M3U/Xtream o un Plugin Stremio en 'Fuentes y Plugins'.",
                    color = ZuekoTextSecondary,
                    modifier = Modifier.padding(22.dp)
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 26.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(movies, key = { it.streamKey }) { movie ->
                    PosterGridCard(
                        title = movie.cleanTitle.ifBlank { movie.title },
                        posterUrl = movie.logoUrl,
                        badge = movie.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                            ?: movie.year.takeIf { it.isNotBlank() },
                        subtitle = movie.genre.ifBlank { movie.category },
                        onClick = { onOpenMovieDetail(movie) }
                    )
                }
            }
        }
    }
}

@Composable
fun SeriesScreen(
    categories: List<String>,
    selectedCategory: String,
    seriesGroups: List<SeriesGroupSummary>,
    activeGroup: SeriesGroupSummary?,
    episodes: List<MediaItemEntity>,
    stremioMeta: StremioDetailedMeta?,
    isLoadingDetail: Boolean,
    watchProgressMap: Map<String, WatchProgressEntity>,
    onSelectCategory: (String) -> Unit,
    onOpenSeriesGroup: (SeriesGroupSummary) -> Unit,
    onCloseSeriesGroup: () -> Unit,
    onPlayEpisode: (MediaItemEntity) -> Unit,
    onToggleEpisodeWatched: (MediaItemEntity, Boolean) -> Unit,
    onPlayStremioEpisode: (seriesTitle: String, poster: String, videoId: String, season: Int, ep: Int, epTitle: String) -> Unit,
    isCategoryLocked: (String) -> Boolean
) {
    if (activeGroup != null) {
        SeriesDetailView(
            group = activeGroup,
            localEpisodes = episodes,
            stremioMeta = stremioMeta,
            isLoading = isLoadingDetail,
            watchProgressMap = watchProgressMap,
            onBack = onCloseSeriesGroup,
            onPlayEpisode = onPlayEpisode,
            onToggleWatched = onToggleEpisodeWatched,
            onPlayStremioEpisode = onPlayStremioEpisode
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Series",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Text(
            text = "${seriesGroups.size} series agrupadas automáticamente por Serie → Temporada → Episodio",
            fontSize = 12.sp,
            color = ZuekoTextSecondary
        )

        Spacer(Modifier.height(14.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 14.dp)
        ) {
            item {
                GlassFilterChip(
                    label = "Todas",
                    selected = selectedCategory.isEmpty(),
                    onClick = { onSelectCategory("") }
                )
            }
            items(categories, key = { it }) { cat ->
                val locked = isCategoryLocked(cat)
                GlassFilterChip(
                    label = cat,
                    leadingTextBadge = if (locked) "🔒" else null,
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) }
                )
            }
        }

        if (seriesGroups.isEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Aún no hay series cargadas. El motor auto-detecta episodios S01E02, T1E2, 1x02, Xtream y Plugins Stremio.",
                    color = ZuekoTextSecondary,
                    modifier = Modifier.padding(22.dp)
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 26.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(seriesGroups, key = { it.representativeKey }) { grp ->
                    val badge = when {
                        grp.rating.isNotBlank() -> "★ ${grp.rating}"
                        grp.episodeCount > 1 -> "${grp.episodeCount} eps"
                        else -> "Serie"
                    }
                    PosterGridCard(
                        title = grp.seriesName,
                        posterUrl = grp.posterUrl,
                        badge = badge,
                        subtitle = grp.genre.ifBlank { grp.category },
                        onClick = { onOpenSeriesGroup(grp) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SeriesDetailView(
    group: SeriesGroupSummary,
    localEpisodes: List<MediaItemEntity>,
    stremioMeta: StremioDetailedMeta?,
    isLoading: Boolean,
    watchProgressMap: Map<String, WatchProgressEntity>,
    onBack: () -> Unit,
    onPlayEpisode: (MediaItemEntity) -> Unit,
    onToggleWatched: (MediaItemEntity, Boolean) -> Unit,
    onPlayStremioEpisode: (String, String, String, Int, Int, String) -> Unit
) {
    BackHandler(onBack = onBack)

    // Combine playable local/Xtream episodes or Stremio metadata episodes
    val playableLocal = remember(localEpisodes) {
        localEpisodes.filter { it.streamUrl.isNotBlank() }
    }
    val stremioEps = stremioMeta?.episodes.orEmpty()

    val seasons = remember(playableLocal, stremioEps) {
        if (playableLocal.isNotEmpty()) {
            playableLocal.map { it.seasonNumber.coerceAtLeast(1) }.distinct().sorted()
        } else {
            stremioEps.map { it.season.coerceAtLeast(1) }.distinct().sorted()
        }
    }

    var selectedSeason by remember(seasons) {
        mutableIntStateOf(seasons.firstOrNull() ?: 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassButton(
                text = "Series",
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                onClick = onBack
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.seriesName,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        group.category.takeIf { it.isNotBlank() },
                        group.genre.takeIf { it.isNotBlank() },
                        group.rating.takeIf { it.isNotBlank() }?.let { "★ $it" }
                    ).joinToString(" • "),
                    color = ZuekoCyan,
                    fontSize = 12.sp
                )
            }
        }

        val synopsis = stremioMeta?.description?.takeIf { it.isNotBlank() } ?: group.synopsis
        if (synopsis.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = synopsis,
                color = ZuekoTextSecondary,
                fontSize = 13.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(14.dp))

        // Season Tabs
        if (seasons.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(seasons, key = { it }) { sNum ->
                    GlassFilterChip(
                        label = "Temporada $sNum",
                        selected = selectedSeason == sNum,
                        onClick = { selectedSeason = sNum }
                    )
                }
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ZuekoCyan)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 26.dp)
        ) {
            if (playableLocal.isNotEmpty()) {
                val filtered = playableLocal.filter { it.seasonNumber.coerceAtLeast(1) == selectedSeason }
                items(filtered, key = { it.streamKey }) { ep ->
                    val wp = watchProgressMap[ep.streamKey]
                    val isWatched = wp?.isCompleted == true
                    val frac = if (wp != null && wp.durationMs > 0) {
                        (wp.positionMs.toFloat() / wp.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    GlassFocusableCard(
                        onClick = { onPlayEpisode(ep) },
                        focusScale = 1.02f,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ZuekoCyan)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "T${ep.seasonNumber.coerceAtLeast(1)} E${ep.episodeNumber.coerceAtLeast(1)} — ${ep.title}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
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
                                if (frac > 0.02f && !isWatched) {
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        color = ZuekoCyan,
                                        trackColor = Color.White.copy(alpha = 0.18f),
                                        modifier = Modifier.fillMaxWidth(0.55f).height(4.dp)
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
                            IconButton(onClick = { onToggleWatched(ep, !isWatched) }) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Marcar visto",
                                    tint = if (isWatched) ZuekoEmerald else ZuekoTextMuted
                                )
                            }
                        }
                    }
                }
            } else if (stremioEps.isNotEmpty()) {
                val filteredSt = stremioEps.filter { it.season.coerceAtLeast(1) == selectedSeason }
                items(filteredSt, key = { it.videoId }) { stEp ->
                    val key = "stremio_play_${stEp.videoId}_${stEp.season}_${stEp.episode}"
                    val isWatched = watchProgressMap[key]?.isCompleted == true

                    GlassFocusableCard(
                        onClick = {
                            onPlayStremioEpisode(
                                group.seriesName,
                                stEp.thumbnail ?: group.posterUrl,
                                stEp.videoId,
                                stEp.season,
                                stEp.episode,
                                stEp.title
                            )
                        },
                        focusScale = 1.02f,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ZuekoCyan)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "T${stEp.season} E${stEp.episode} — ${stEp.title}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                if (stEp.overview.isNotBlank()) {
                                    Text(
                                        text = stEp.overview,
                                        color = ZuekoTextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (isWatched) {
                                Text("✓ Visto", color = ZuekoEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            } else if (!isLoading) {
                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No se encontraron episodios reproducibles para esta serie.",
                            color = ZuekoTextSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterGridCard(
    title: String,
    posterUrl: String,
    badge: String?,
    subtitle: String,
    onClick: () -> Unit
) {
    GlassFocusableCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(215.dp)) {
                MediaArtwork(
                    imageUrl = posterUrl,
                    title = title,
                    modifier = Modifier.fillMaxSize()
                )
                if (!badge.isNullOrBlank()) {
                    GlassPanel(
                        shape = RoundedCornerShape(8.dp),
                        extraOpacityBoost = 0.45f,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = badge,
                            color = ZuekoAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = ZuekoSky,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
