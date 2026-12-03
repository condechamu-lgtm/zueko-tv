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
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        // Header with clean "Caídos (N)" / "Activos" button that never truncates
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (viewingDeadFolder) "Canales Caídos ($deadChannelCount)" else "TV en Vivo",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (viewingDeadFolder) {
                        "Ocultos por falla — toca ↻ para restaurar"
                    } else {
                        "${channels.size} canales • EPG en vivo • Zapping ↑↓"
                    },
                    fontSize = 12.sp,
                    color = ZuekoTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(10.dp))

            GlassButton(
                text = if (viewingDeadFolder) "Activos" else if (deadChannelCount > 0) "Caídos ($deadChannelCount)" else "Caídos",
                icon = if (viewingDeadFolder) Icons.Default.Refresh else ZuekoIcons.SignalOff,
                accent = viewingDeadFolder,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                onClick = { onToggleDeadFolder(!viewingDeadFolder) }
            )
        }

        Spacer(Modifier.height(14.dp))

        // Category Filter Row (100% of categories visible)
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

        // Channel List prioritizing readable Channel Name + compact right action icons
        if (channels.isEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Text(
                    text = if (viewingDeadFolder) {
                        "No tienes canales marcados como caídos."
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
        focusScale = 1.015f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Channel Logo
            MediaArtwork(
                imageUrl = channel.logoUrl,
                title = channel.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
            )

            Spacer(Modifier.width(10.dp))

            // Full-priority Real Channel Name + Category + Live EPG Progress Bar
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = channel.category,
                    color = ZuekoSky,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val currentProg = epg?.current
                if (currentProg != null) {
                    val rangeStr = "${timeFmt.format(Date(currentProg.startTimeMs))} - ${timeFmt.format(Date(currentProg.endTimeMs))}"
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Ahora ($rangeStr): ${currentProg.title}",
                        color = ZuekoEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { epg.progressFraction(nowMs) },
                        color = ZuekoCyan,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(50))
                    )
                } else {
                    Text(
                        text = "En directo",
                        color = ZuekoTextMuted,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            // Compact 3 Right Action Icons (Multiview, Favorite, Dead Signal) so they never crush the title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!inDeadFolder) {
                    IconButton(
                        onClick = onMultiview,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = ZuekoIcons.Multiview,
                            contentDescription = "Multivista",
                            tint = ZuekoCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorito",
                        tint = if (channel.isFavorite) ZuekoRose else ZuekoTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onToggleDead,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (inDeadFolder) Icons.Default.Refresh else ZuekoIcons.SignalOff,
                        contentDescription = if (inDeadFolder) "Restaurar canal" else "Mover a Caídos",
                        tint = if (inDeadFolder) ZuekoEmerald else ZuekoAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
