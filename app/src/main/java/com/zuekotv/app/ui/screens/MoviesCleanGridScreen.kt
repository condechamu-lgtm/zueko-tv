package com.zuekotv.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.MoviesGridFilterChip
import com.zuekotv.app.data.model.RemakeSpotlightItem
import com.zuekotv.app.data.model.UpcomingReleaseItem
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.VodCatalogRow
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.util.ZuekoTasteEngine
import kotlinx.coroutines.delay

/**
 * Clean & Spacious "Películas" Screen (v1.2.1):
 * - Zero giant banners covering posters.
 * - Top: compact 1-line horizontal filter bar (Estrenos, Top del Año, Top del Mes, Remakes, Por Estrenar, Géneros).
 * - Below (85%+ of the screen): clean `LazyVerticalGrid` of full `2:3` posters (`ContentScale.Crop`, `RGB_565`)
 *   with generous spacing and Title + Year + Score (`★`) cleanly below each poster (zero text or buttons on top of artwork).
 * - Full Android TV D-Pad `FocusRequester` + `focusGroup()` support.
 */
@Composable
fun MoviesCleanGridScreen(
    movieCatalogRows: List<VodCatalogRow>,
    topYearMovies: List<VodCatalogCardItem>,
    topMonthMovies: List<VodCatalogCardItem>,
    bestRemakes: List<RemakeSpotlightItem>,
    upcomingReleases: List<UpcomingReleaseItem>,
    m3uMovies: List<MediaItemEntity>,
    isLoadingCatalog: Boolean,
    onRefreshCatalog: () -> Unit,
    onOpenVodCard: (VodCatalogCardItem) -> Unit,
    onOpenUpcomingTrailerOrSheet: (UpcomingReleaseItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    var activeFilter by rememberSaveable { mutableStateOf(MoviesGridFilterChip.RECENT_RELEASES) }
    val firstCardFocus = remember { FocusRequester() }

    val allCatalogCards = remember(movieCatalogRows, m3uMovies) {
        val out = LinkedHashMap<String, VodCatalogCardItem>()
        for (row in movieCatalogRows) {
            for (card in row.items) {
                if (card.mediaType == MediaType.MOVIE || card.rawCatalogType != "series") {
                    out.putIfAbsent(card.effectiveId, card)
                }
            }
        }
        for (m in m3uMovies) {
            val key = "m3u_${m.streamKey}"
            out.putIfAbsent(
                key,
                VodCatalogCardItem(
                    id = key,
                    imdbId = "",
                    rawCatalogType = "m3u_movie",
                    mediaType = MediaType.MOVIE,
                    title = m.cleanTitle.ifBlank { m.title },
                    posterUrl = m.logoUrl,
                    backdropUrl = m.backdropUrl,
                    year = m.year,
                    rating = m.rating,
                    genre = m.genre.ifBlank { m.category },
                    synopsis = m.synopsis,
                    sourceAddonName = "M3U"
                )
            )
        }
        out.values.toList()
    }

    val filteredItems = remember(
        activeFilter,
        allCatalogCards,
        topYearMovies,
        topMonthMovies,
        bestRemakes,
        upcomingReleases
    ) {
        when (activeFilter) {
            MoviesGridFilterChip.RECENT_RELEASES -> allCatalogCards
            MoviesGridFilterChip.TOP_YEAR -> topYearMovies.ifEmpty { allCatalogCards }
            MoviesGridFilterChip.TOP_MONTH -> topMonthMovies.ifEmpty { allCatalogCards }
            MoviesGridFilterChip.REMAKES -> bestRemakes.map {
                it.vodCard.copy(
                    year = "${it.originalYear} → ${it.remakeYear}",
                    rating = it.rating
                )
            }
            MoviesGridFilterChip.UPCOMING -> upcomingReleases.map { up ->
                up.vodCard ?: VodCatalogCardItem(
                    id = up.id,
                    imdbId = up.id.takeIf { it.startsWith("tt") }.orEmpty(),
                    rawCatalogType = "upcoming",
                    mediaType = MediaType.MOVIE,
                    title = up.title,
                    posterUrl = up.posterUrl,
                    backdropUrl = up.backdropUrl,
                    year = up.releaseDateDisplay,
                    rating = "Faltan ${up.daysRemaining}d",
                    genre = up.genre,
                    synopsis = up.synopsisEs
                )
            }
            else -> {
                val targetCanonical = ZuekoTasteEngine.normalizeGenre(activeFilter.genreToken)
                allCatalogCards.filter { card ->
                    val cardGenres = ZuekoTasteEngine.splitNormalizedGenres(card.genre)
                    cardGenres.any { it.equals(targetCanonical, ignoreCase = true) } ||
                        card.genre.contains(activeFilter.genreToken, ignoreCase = true) ||
                        card.genre.contains(activeFilter.label, ignoreCase = true)
                }.ifEmpty { allCatalogCards }
            }
        }
    }

    val upcomingById = remember(upcomingReleases) {
        upcomingReleases.associateBy { it.id }
    }

    LaunchedEffect(activeFilter, filteredItems.isNotEmpty()) {
        if (isTv && filteredItems.isNotEmpty()) {
            delay(80L)
            runCatching { firstCardFocus.requestFocus() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = if (isTv) 22.dp else 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Compact Single-Line Filter Bar (Zero giant banners)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LazyRow(
                modifier = Modifier
                    .weight(1f)
                    .focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(
                    items = MoviesGridFilterChip.entries,
                    key = { it.name },
                    contentType = { "movie_filter_chip" }
                ) { chip ->
                    GlassFilterChip(
                        label = chip.label,
                        selected = activeFilter == chip,
                        onClick = { activeFilter = chip }
                    )
                }
            }

            Text(
                text = "${filteredItems.size} títulos",
                color = ZuekoSky,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            GlassIconButton(
                icon = Icons.Default.Refresh,
                contentDescription = "Actualizar cartelera",
                tint = ZuekoSky,
                buttonSize = 36.dp,
                iconSize = 18.dp,
                onClick = onRefreshCatalog
            )
        }

        // 2. Clean & Spacious 2:3 Poster Grid (85%+ screen area, zero text/buttons overlapping posters)
        if (isLoadingCatalog && filteredItems.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = ZuekoSky, modifier = Modifier.size(26.dp), strokeWidth = 2.6.dp)
                    Text("Cargando catálogo de películas...", color = Color.White, fontSize = 14.sp)
                }
            }
        } else if (filteredItems.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                GlassPanel {
                    Text(
                        text = "No hay películas en esta categoría todavía. Pulsa Actualizar arriba o instala add-ons en Ajustes.",
                        color = ZuekoTextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = if (isTv) 156.dp else 124.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .focusGroup(),
                contentPadding = PaddingValues(top = 4.dp, bottom = if (isTv) 28.dp else 88.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTv) 20.dp else 16.dp)
            ) {
                itemsIndexed(
                    items = filteredItems,
                    key = { _, item -> "mov_grid_${activeFilter.name}_${item.effectiveId}" },
                    contentType = { _, _ -> "clean_movie_poster_card" }
                ) { index, card ->
                    CleanMoviePosterGridCard(
                        card = card,
                        isTv = isTv,
                        modifier = if (index == 0) Modifier.focusRequester(firstCardFocus) else Modifier,
                        onClick = {
                            val upcoming = upcomingById[card.id]
                            if (activeFilter == MoviesGridFilterChip.UPCOMING && upcoming != null) {
                                onOpenUpcomingTrailerOrSheet(upcoming)
                            } else {
                                onOpenVodCard(card)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanMoviePosterGridCard(
    card: VodCatalogCardItem,
    isTv: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassFocusableCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        focusScale = 1.04f,
        modifier = modifier.fillMaxWidth()
    ) { isFocused ->
        Column(modifier = Modifier.fillMaxWidth()) {
            // Full unobstructed 2:3 Poster (`ContentScale.Crop`, zero text or overlays on top of image)
            MediaArtwork(
                imageUrl = card.posterUrl.ifBlank { card.backdropUrl },
                title = card.title,
                contentScale = ContentScale.Crop,
                maxWidthPx = 280,
                maxHeightPx = 420,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            )

            // Clean legible metadata strictly BELOW the poster
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xDD080B15))
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = card.title,
                    color = Color.White,
                    fontWeight = if (isFocused) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = if (isTv) 13.5.sp else 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = card.year.ifBlank { "Cine" },
                        color = ZuekoTextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (card.rating.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        val scoreText = if (card.rating.startsWith("Faltan") || card.rating.startsWith("★")) {
                            card.rating
                        } else {
                            "★ ${card.rating}"
                        }
                        Text(
                            text = scoreText,
                            color = ZuekoAmber,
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
