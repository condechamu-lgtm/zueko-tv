package com.zuekotv.app.ui.screens

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.data.live.ColombiaChannel
import com.zuekotv.app.data.live.ColombiaFolder
import com.zuekotv.app.data.live.ColombiaTvEngine
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * v1.3.0 — "🇨🇴 TV Colombia (En Vivo)" pane, rendered ONLY inside the exclusive "Listas M3U" box.
 *
 * Folder chips (Nacionales, Noticias, Regionales, Deportes, Música, Otros) + "Actualizar señales" +
 * "Solo señales activas", then a light grid of ONE card per channel showing its number of backup signals.
 * Uses the same 103.dp TV poster cards as the rest of Listas M3U, so 3+ complete rows stay visible on TV.
 */
@Composable
fun ColombiaLivePane(
    channels: List<ColombiaChannel>,
    selectedFolder: ColombiaFolder?,
    onlyActive: Boolean,
    isRefreshing: Boolean,
    isProbing: Boolean,
    updatedAtMs: Long,
    searchQuery: String,
    onSelectFolder: (ColombiaFolder?) -> Unit,
    onRefresh: () -> Unit,
    onToggleOnlyActive: () -> Unit,
    onPlay: (ColombiaChannel) -> Unit
) {
    val isTv = LocalIsTvDevice.current
    val counts = remember(channels) { ColombiaTvEngine.folderCounts(channels) }
    val visible = remember(channels, selectedFolder, onlyActive, searchQuery) {
        val base = ColombiaTvEngine.filterChannels(channels, selectedFolder, onlyActive)
        val q = searchQuery.trim()
        if (q.length < 2) base else base.filter { it.name.contains(q, ignoreCase = true) }
    }
    val updatedLabel = remember(updatedAtMs) {
        if (updatedAtMs <= 0L) "Copia integrada"
        else "Actualizado " + SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(updatedAtMs))
    }
    val gridState = rememberLazyGridState()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (isTv) 5.dp else 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) TvVisualDensitySpec.TV_FILTER_BAR_HEIGHT_DP.dp else 38.dp)
                .focusGroup(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f).focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "co_all") {
                    GlassFilterChip(
                        label = "🇨🇴 Todos (${channels.size})",
                        selected = selectedFolder == null,
                        onClick = { onSelectFolder(null) }
                    )
                }
                items(ColombiaFolder.entries, key = { "co_fld_${it.name}" }) { folder ->
                    val n = counts[folder] ?: 0
                    if (n > 0 || selectedFolder == folder) {
                        GlassFilterChip(
                            label = "${folder.emoji} ${folder.label} ($n)",
                            selected = selectedFolder == folder,
                            onClick = { onSelectFolder(if (selectedFolder == folder) null else folder) }
                        )
                    }
                }
                item(key = "co_refresh") {
                    GlassFilterChip(
                        label = if (isRefreshing) "↻ Actualizando…" else "↻ Actualizar señales",
                        selected = isRefreshing,
                        onClick = { if (!isRefreshing) onRefresh() }
                    )
                }
                item(key = "co_active") {
                    GlassFilterChip(
                        label = if (isProbing) "📡 Verificando…" else "✅ Solo señales activas",
                        selected = onlyActive,
                        onClick = onToggleOnlyActive
                    )
                }
            }
            if (isRefreshing || isProbing) {
                CircularProgressIndicator(
                    color = ZuekoSky,
                    strokeWidth = 2.dp,
                    modifier = Modifier.padding(horizontal = 6.dp).size(14.dp)
                )
            }
            Text(
                text = updatedLabel,
                color = ZuekoTextSecondary,
                fontSize = if (isTv) 10.sp else 10.5.sp,
                maxLines = 1,
                modifier = Modifier.padding(start = 6.dp, end = 4.dp)
            )
        }

        if (visible.isEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text(
                    text = when {
                        isRefreshing && channels.isEmpty() -> "Cargando señales de TV Colombia…"
                        searchQuery.isNotBlank() -> "Ningún canal de TV Colombia coincide con \"$searchQuery\"."
                        onlyActive -> "No hay canales con señal activa en esta carpeta. Desactiva \"Solo señales activas\" o pulsa \"Actualizar señales\"."
                        else -> "Sin canales en esta carpeta todavía. Pulsa \"Actualizar señales\"."
                    },
                    color = ZuekoTextSecondary,
                    modifier = Modifier.padding(18.dp)
                )
            }
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(
                    if (isTv) TvVisualDensitySpec.TV_GRID_COLUMNS else TvVisualDensitySpec.MOBILE_GRID_COLUMNS
                ),
                horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 12.dp),
                contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 3.dp, bottom = if (isTv) 20.dp else 88.dp),
                modifier = Modifier.weight(1f).fillMaxSize()
            ) {
                itemsIndexed(visible, key = { _, ch -> ch.key }) { idx, ch ->
                    val alive = ch.isAlive
                    val nSignals = ch.signals.size
                    TvAdaptiveCatalogPosterCard(
                        title = ch.name,
                        posterUrl = ch.logoUrl,
                        topStartBadgeText = "#${"%03d".format(idx + 1)}",
                        badgeText = when {
                            !alive -> "✖ SIN SEÑAL"
                            nSignals > 1 -> "● $nSignals SEÑALES"
                            else -> "● VIVO"
                        },
                        badgeColor = if (alive) ZuekoEmerald else ZuekoRose,
                        bottomScrimText = listOfNotNull(
                            "${ch.folder.emoji} ${ch.folder.label}",
                            ch.bestQualityLabel.takeIf { it.isNotBlank() }
                        ).joinToString(" · "),
                        artworkContentScale = ContentScale.Fit,
                        artworkPaddingDp = 12.dp,
                        mobileSubtitle = "${ch.folder.label} • $nSignals ${if (nSignals == 1) "señal" else "señales"}",
                        onClick = { onPlay(ch) }
                    )
                }
            }
        }
    }
}
