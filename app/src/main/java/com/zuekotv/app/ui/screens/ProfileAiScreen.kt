package com.zuekotv.app.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.zuekotv.app.data.local.WeeklyPlanItemEntity
import com.zuekotv.app.data.model.AtmosphereWallpaperItem
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.model.RandomWallpaperInterval
import com.zuekotv.app.data.model.UserTasteSnapshot
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.WeeklyPriorityTier
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassFocusableCard
import com.zuekotv.app.ui.components.GlassIconButton
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.components.GlassTvSlider
import com.zuekotv.app.ui.components.MediaArtwork
import com.zuekotv.app.ui.components.ZuekoIcons
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyberGlass
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import java.io.File
import kotlin.math.roundToInt

/**
 * Tab 4: "Mi Perfil IA & Lista Semanal"
 * - Live Dynamic Atmosphere Banner + Android Photo Picker ("+ Subir foto desde galería") + QR upload + 1-min rotation controls.
 * - Visual "Mi ADN Cinéfilo" affinity profile (Top 5 genres, pace/tone, ideal duration, Movie vs. Series %, peak hours, mood selector, reset tastes).
 * - Orbital AI Roulette launcher (Saturn icon).
 * - "Mi Plan de la Semana" smart watchlist organized by priority (Ver Hoy, Esta Semana, Pendientes) with NEW EPISODE badge.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAiScreen(
    settings: AppSettingsState,
    tasteSnapshot: UserTasteSnapshot,
    weeklyPlanItems: List<WeeklyPlanItemEntity>,
    atmosphereCatalog: List<AtmosphereWallpaperItem>,
    onUploadGalleryPhoto: (Uri) -> Unit,
    onOpenQrBridge: () -> Unit,
    onToggleRandomWallpaper: (Boolean) -> Unit,
    onSelectRandomInterval: (RandomWallpaperInterval) -> Unit,
    onNextBackgroundNow: () -> Unit,
    onLockCurrentBackground: () -> Unit,
    onTogglePhotoInRotation: (String) -> Unit,
    onSelectSpecificAtmosphereItem: (AtmosphereWallpaperItem) -> Unit,
    onDeleteCustomGalleryPhoto: (String) -> Unit,
    onUpdateBackgroundDim: (Float) -> Unit,
    onSelectProfileMood: (String) -> Unit,
    onOpenOrbitalRoulette: () -> Unit,
    onResetTasteDna: () -> Unit,
    onCycleWeeklyPriority: (WeeklyPlanItemEntity) -> Unit,
    onRemoveWeeklyItem: (String) -> Unit,
    onRefreshWeeklyEpisodes: () -> Unit,
    onOpenVodItem: (VodCatalogCardItem) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedPriorityFilter by remember { mutableStateOf<WeeklyPriorityTier?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onUploadGalleryPhoto(uri)
    }

    val legacyPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) onUploadGalleryPhoto(uri)
    }

    val moods = listOf(
        "Equilibrado",
        "Adrenalina",
        "Suspenso Nocturno",
        "Risas & Ligero",
        "Épico Espacial",
        "En Familia"
    )

    val sortedWeekly = remember(weeklyPlanItems, selectedPriorityFilter) {
        weeklyPlanItems
            .filter { item ->
                selectedPriorityFilter == null || item.priorityTier == selectedPriorityFilter?.name
            }
            .sortedBy { item ->
                runCatching { WeeklyPriorityTier.valueOf(item.priorityTier).sortRank }.getOrDefault(1)
            }
    }

    val customPhotos = remember(atmosphereCatalog) {
        atmosphereCatalog.filter { it.isCustomPhoto }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Dynamic Atmosphere Profile Banner + Photo Picker + 1-Minute Rotation Controls
        item(key = "profile_atmosphere_banner") {
            val bannerShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(bannerShape)
                    .border(
                        width = 1.3.dp,
                        brush = Brush.linearGradient(listOf(ZuekoViolet, ZuekoSky)),
                        shape = bannerShape
                    )
            ) {
                // Live preview of active wallpaper inside Profile Banner
                val customFile = remember(settings.customWallpaperPath, settings.wallpaperTimestamp) {
                    settings.customWallpaperPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                }
                if (settings.presetWallpaper == PresetWallpaper.CUSTOM_IMAGE && customFile != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(customFile)
                            .bitmapConfig(Bitmap.Config.RGB_565)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(settings.bundledWallpaper.resId)
                            .bitmapConfig(Bitmap.Config.RGB_565)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ZuekoCyberGlass.copy(alpha = 0.72f),
                                    ZuekoCyberGlass.copy(alpha = 0.94f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(ZuekoViolet, ZuekoSky))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = ZuekoIcons.SaturnOrb,
                                contentDescription = "Mi Perfil IA",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mi Perfil IA • ADN Cinéfilo",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp
                            )
                            Text(
                                text = "${tasteSnapshot.paceAndTone} • Rotación de Ambiente: ${
                                    if (settings.randomWallpaperEnabled) settings.randomWallpaperInterval.label else "Fondo Fijo"
                                }",
                                color = ZuekoSky,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        GlassButton(
                            text = "🪐 Ruleta Orbital IA",
                            icon = ZuekoIcons.SaturnOrb,
                            accent = true,
                            onClick = onOpenOrbitalRoulette
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassButton(
                            text = "+ Subir foto desde galería",
                            icon = ZuekoIcons.PhotoGallery,
                            accent = true,
                            onClick = {
                                runCatching {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }.onFailure {
                                    runCatching { legacyPhotoLauncher.launch("image/*") }
                                        .onFailure { onShowToast("En Android TV usa 'Subir fotos por QR'") }
                                }
                            }
                        )
                        GlassButton(
                            text = "Subir fotos al TV (QR)",
                            icon = ZuekoIcons.QrCode,
                            onClick = onOpenQrBridge
                        )
                        GlassButton(
                            text = "Siguiente fondo ahora",
                            icon = Icons.Default.Refresh,
                            onClick = onNextBackgroundNow
                        )
                        GlassButton(
                            text = "Fijar fondo actual",
                            icon = ZuekoIcons.Pin,
                            onClick = onLockCurrentBackground
                        )
                    }

                    // Rotation Mode Chips (Aleatorio 1 min [Predeterminado], 3 min, 5 min, Fondo fijo)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GlassFilterChip(
                            label = "Aleatorio 1 min (Predeterminado)",
                            selected = settings.randomWallpaperEnabled && settings.randomWallpaperInterval == RandomWallpaperInterval.EVERY_1_MIN,
                            onClick = {
                                onToggleRandomWallpaper(true)
                                onSelectRandomInterval(RandomWallpaperInterval.EVERY_1_MIN)
                            }
                        )
                        GlassFilterChip(
                            label = "Cada 3 min",
                            selected = settings.randomWallpaperEnabled && settings.randomWallpaperInterval == RandomWallpaperInterval.EVERY_3_MIN,
                            onClick = {
                                onToggleRandomWallpaper(true)
                                onSelectRandomInterval(RandomWallpaperInterval.EVERY_3_MIN)
                            }
                        )
                        GlassFilterChip(
                            label = "Cada 5 min",
                            selected = settings.randomWallpaperEnabled && settings.randomWallpaperInterval == RandomWallpaperInterval.EVERY_5_MIN,
                            onClick = {
                                onToggleRandomWallpaper(true)
                                onSelectRandomInterval(RandomWallpaperInterval.EVERY_5_MIN)
                            }
                        )
                        GlassFilterChip(
                            label = "Fondo fijo",
                            selected = !settings.randomWallpaperEnabled,
                            onClick = { onLockCurrentBackground() }
                        )
                    }

                    GlassTvSlider(
                        label = "Oscurecimiento adaptable (Scrim Lectura Liquid Glass)",
                        valueText = "${(settings.backgroundDim * 100).roundToInt()}%",
                        value = settings.backgroundDim,
                        valueRange = 0.20f..0.90f,
                        onValueChange = onUpdateBackgroundDim,
                        formatValue = { "${(it * 100).roundToInt()}%" }
                    )

                    if (customPhotos.isNotEmpty()) {
                        Text(
                            text = "Tus Fotos Subidas (${customPhotos.size} en memoria interna persistente):",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(customPhotos, key = { it.key }) { item ->
                                Box(modifier = Modifier.width(125.dp).height(76.dp)) {
                                    GlassFocusableCard(
                                        onClick = { onSelectSpecificAtmosphereItem(item) },
                                        selected = item.isIncludedInRotation,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(File(item.customFilePath))
                                                .bitmapConfig(Bitmap.Config.RGB_565)
                                                .size(260, 150)
                                                .build(),
                                            contentDescription = item.label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        GlassIconButton(
                                            icon = if (item.isIncludedInRotation) ZuekoIcons.EyeVisible else ZuekoIcons.EyeHidden,
                                            contentDescription = "Incluir en rotación",
                                            tint = if (item.isIncludedInRotation) ZuekoEmerald else ZuekoTextSecondary,
                                            buttonSize = 24.dp,
                                            iconSize = 13.dp,
                                            onClick = { onTogglePhotoInRotation(item.key) }
                                        )
                                        GlassIconButton(
                                            icon = Icons.Default.Delete,
                                            contentDescription = "Borrar foto",
                                            tint = ZuekoRose,
                                            buttonSize = 24.dp,
                                            iconSize = 13.dp,
                                            onClick = { onDeleteCustomGalleryPhoto(item.customFilePath) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. "Mi ADN Cinéfilo" Vector & Mood Selector
        item(key = "taste_dna_panel") {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🧬 Mi ADN Cinéfilo (Motor ZuekoTasteEngine)",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "Aprende localmente de tus títulos completados (>80%), descartados (<15%) y valoraciones rápidas para personalizar Groq AI.",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        GlassButton(
                            text = "Reiniciar gustos",
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            onClick = onResetTasteDna
                        )
                    }

                    // Stats Pills
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DnaStatBadge("Completados (>80%)", "${tasteSnapshot.completedCount}", ZuekoEmerald)
                        DnaStatBadge("Me encantó ❤️", "${tasteSnapshot.lovedCount}", ZuekoSky)
                        DnaStatBadge("Abandonados (<15%)", "${tasteSnapshot.abandonedCount}", ZuekoAmber)
                        DnaStatBadge("Duración Ideal", "~${tasteSnapshot.idealDurationMinutes} min", ZuekoViolet)
                        DnaStatBadge("Horario Pico", tasteSnapshot.peakViewingSlot, ZuekoSky)
                    }

                    // Movie vs Series Affinity Bar
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "🎬 Películas ${tasteSnapshot.movieAffinityPercent}%",
                                color = ZuekoSky,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "📺 Series ${tasteSnapshot.seriesAffinityPercent}%",
                                color = ZuekoViolet,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (tasteSnapshot.movieAffinityPercent / 100f).coerceIn(0.1f, 0.9f) },
                            color = ZuekoSky,
                            trackColor = ZuekoViolet.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }

                    // Top 5 Genres Bars
                    if (tasteSnapshot.topGenres.isNotEmpty()) {
                        Text(
                            text = "Top 5 Géneros de tu Perfil:",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        tasteSnapshot.topGenres.take(5).forEach { g ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(g.genre, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${g.percentage}%", color = ZuekoSky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { (g.percentage / 100f).coerceIn(0.06f, 1f) },
                                    color = ZuekoViolet,
                                    trackColor = Color.White.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Mira películas/series o usa los botones 'Me encantó' en cualquier ficha para construir tu vector Top 5 de géneros.",
                            color = ZuekoTextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    // Mood Selector
                    Text(
                        text = "Estado de ánimo actual (enriquece recomendaciones IA y Ruleta):",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        moods.forEach { mood ->
                            GlassFilterChip(
                                label = mood,
                                selected = settings.activeProfileMood == mood,
                                onClick = { onSelectProfileMood(mood) }
                            )
                        }
                    }
                }
            }
        }

        // 3. "Mi Plan de la Semana" (Weekly Smart Watchlist)
        item(key = "weekly_plan_header") {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "📅 Mi Plan de la Semana (${weeklyPlanItems.size})",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "Organiza tus pendientes por prioridad y recibe avisos de nuevos episodios en series seguidas.",
                                color = ZuekoTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        GlassButton(
                            text = "Revisar Episodios",
                            icon = Icons.Default.Refresh,
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                            onClick = onRefreshWeeklyEpisodes
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GlassFilterChip(
                            label = "Todos (${weeklyPlanItems.size})",
                            selected = selectedPriorityFilter == null,
                            onClick = { selectedPriorityFilter = null }
                        )
                        WeeklyPriorityTier.entries.forEach { tier ->
                            val cnt = weeklyPlanItems.count { it.priorityTier == tier.name }
                            GlassFilterChip(
                                label = "${tier.label} ($cnt)",
                                selected = selectedPriorityFilter == tier,
                                onClick = { selectedPriorityFilter = tier }
                            )
                        }
                    }

                    if (sortedWeekly.isEmpty()) {
                        Text(
                            text = "Aún no tienes títulos en esta prioridad. Pulsa '+ A mi Lista Semanal' en cualquier película o serie de Inicio o Cine PRO.",
                            color = ZuekoTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        items(sortedWeekly, key = { "profile_wp_${it.itemKey}" }) { item ->
            val tier = runCatching { WeeklyPriorityTier.valueOf(item.priorityTier) }
                .getOrDefault(WeeklyPriorityTier.THIS_WEEK)
            val card = VodCatalogCardItem(
                id = item.imdbId.ifBlank { item.itemKey },
                imdbId = item.imdbId,
                rawCatalogType = item.rawType,
                mediaType = item.mediaType,
                title = item.title,
                posterUrl = item.posterUrl,
                backdropUrl = item.backdropUrl,
                year = item.year,
                rating = item.rating,
                genre = item.genres,
                sourceAddonId = item.sourceAddonId
            )

            GlassFocusableCard(
                onClick = { onOpenVodItem(card) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MediaArtwork(
                        imageUrl = item.posterUrl,
                        title = item.title,
                        modifier = Modifier
                            .width(64.dp)
                            .height(92.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when (tier) {
                                            WeeklyPriorityTier.WATCH_TODAY -> ZuekoEmerald.copy(alpha = 0.25f)
                                            WeeklyPriorityTier.THIS_WEEK -> ZuekoSky.copy(alpha = 0.25f)
                                            WeeklyPriorityTier.BACKLOG -> ZuekoViolet.copy(alpha = 0.25f)
                                        }
                                    )
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = tier.label,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (item.hasNewEpisodeBadge) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ZuekoEmerald)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "NUEVO EPISODIO",
                                        color = Color.Black,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                item.mediaType.label,
                                item.year.takeIf { it.isNotBlank() },
                                item.rating.takeIf { it.isNotBlank() }?.let { "★ $it" },
                                item.genres.takeIf { it.isNotBlank() }
                            ).joinToString(" • "),
                            color = ZuekoTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassButton(
                            text = "Prioridad",
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            onClick = { onCycleWeeklyPriority(item) }
                        )
                        GlassButton(
                            text = "Ver",
                            icon = Icons.Default.PlayArrow,
                            accent = true,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            onClick = { onOpenVodItem(card) }
                        )
                        GlassIconButton(
                            icon = Icons.Default.Delete,
                            contentDescription = "Quitar de Lista Semanal",
                            tint = ZuekoRose,
                            onClick = { onRemoveWeeklyItem(item.itemKey) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DnaStatBadge(label: String, value: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column {
            Text(label, color = ZuekoTextSecondary, fontSize = 10.sp)
            Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
    }
}
