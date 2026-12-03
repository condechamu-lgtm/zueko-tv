package com.zuekotv.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextMuted
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.viewmodel.ChannelEpgNowNext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LiveTvScreen(
    categories: List<String>,
    selectedCategory: String,
    viewingDeadFolder: Boolean,
    deadChannelCount: Int,
    channels: List<MediaItemEntity>,
    epgMap: Map<String, ChannelEpgNowNext>,
    onSelectCategory: (String) -> Unit,
    onToggleDeadFolder: (Boolean) -> Unit,
    onPlayChannel: (MediaItemEntity) -> Unit,
    onPlayMultiview: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onSetDeadSignal: (String, Boolean) -> Unit,
    isCategoryLocked: (String) -> Boolean
) {
    val nowMs = remember(epgMap) { System.currentTimeMillis() }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (viewingDeadFolder) "Carpeta: Sin señal ($deadChannelCount)" else "TV en Vivo",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = if (viewingDeadFolder) {
                        "Canales ocultos o caídos — puedes restaurarlos en cualquier momento"
                    } else {
                        "${channels.size} canales • Guía EPG en vivo • Zapping rápido ↑↓"
                    },
                    fontSize = 12.sp,
                    color = ZuekoTextSecondary
                )
            }

            GlassButton(
                text = if (viewingDeadFolder) "Ver Canales Activos" else "Sin señal ($deadChannelCount)",
                icon = if (viewingDeadFolder) Icons.Default.Refresh else ZuekoIcons.SignalOff,
                accent = viewingDeadFolder,
                onClick = { onToggleDeadFolder(!viewingDeadFolder) }
            )
        }

        Spacer(Modifier.height(14.dp))

        // Category Filter Row
        if (!viewingDeadFolder) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                item {
                    GlassFilterChip(
                        label = "Todos",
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
        }

        // Channel List with Logo + Live EPG Progress Bar
        if (channels.isEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Text(
                    text = if (viewingDeadFolder) {
                        "No tienes canales marcados en la carpeta 'Sin señal'."
                    } else {
                        "No hay canales en vivo cargados aún. Ve a 'Fuentes y Plugins' o usa el botón QR para cargar tu lista M3U o Xtream."
                    },
                    color = ZuekoTextSecondary,
                    modifier = Modifier.padding(22.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(channels, key = { it.streamKey }) { channel ->
                    val epgKey = channel.epgChannelId.ifBlank { channel.cleanTitle }.lowercase()
                    val epgInfo = epgMap[epgKey] ?: epgMap[channel.title.lowercase()]

                    LiveChannelGlassRow(
                        channel = channel,
                        epg = epgInfo,
                        nowMs = nowMs,
                        timeFmt = timeFmt,
                        inDeadFolder = viewingDeadFolder,
                        onPlay = { onPlayChannel(channel) },
                        onMultiview = { onPlayMultiview(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                        onToggleDead = { onSetDeadSignal(channel.streamKey, !viewingDeadFolder) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveChannelGlassRow(
    channel: MediaItemEntity,
    epg: ChannelEpgNowNext?,
    nowMs: Long,
    timeFmt: SimpleDateFormat,
    inDeadFolder: Boolean,
    onPlay: () -> Unit,
    onMultiview: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleDead: () -> Unit
) {
    GlassFocusableCard(
        onClick = onPlay,
        focusScale = 1.02f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Channel Logo
            MediaArtwork(
                imageUrl = channel.logoUrl,
                title = channel.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
            )

            Spacer(Modifier.width(14.dp))

            // Title + EPG "Qué están dando ahora" + Progress Bar
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = channel.title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = channel.category,
                        color = ZuekoSky,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val currentProg = epg?.current
                if (currentProg != null) {
                    val rangeStr = "${timeFmt.format(Date(currentProg.startTimeMs))} - ${timeFmt.format(Date(currentProg.endTimeMs))}"
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Ahora ($rangeStr): ${currentProg.title}",
                        color = ZuekoEmerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { epg.progressFraction(nowMs) },
                        color = ZuekoCyan,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    epg.next?.let { nxt ->
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Sigue (${timeFmt.format(Date(nxt.startTimeMs))}): ${nxt.title}",
                            color = ZuekoTextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Transmisión en directo • Toca o pulsa OK para reproducir",
                        color = ZuekoTextMuted,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }

            // Quick Actions: Favorite, Multiview (2 channels), Move to "Sin señal" / Restore
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!inDeadFolder) {
                    IconButton(onClick = onMultiview) {
                        Icon(
                            imageVector = ZuekoIcons.Multiview,
                            contentDescription = "Multivista",
                            tint = ZuekoCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorito",
                        tint = if (channel.isFavorite) ZuekoRose else ZuekoTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onToggleDead) {
                    Icon(
                        imageVector = if (inDeadFolder) Icons.Default.Refresh else ZuekoIcons.SignalOff,
                        contentDescription = if (inDeadFolder) "Restaurar canal" else "Mover a Sin señal",
                        tint = if (inDeadFolder) ZuekoEmerald else ZuekoAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
