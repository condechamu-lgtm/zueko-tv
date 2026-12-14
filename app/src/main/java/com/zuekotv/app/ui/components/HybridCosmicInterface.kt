package com.zuekotv.app.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import com.zuekotv.app.ui.navigation.bindFocusMemoryItem
import com.zuekotv.app.ui.navigation.zuekoFocusRestorer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.zuekotv.app.R
import com.zuekotv.app.data.live.MultiBlockChannel
import com.zuekotv.app.data.model.HomeVisualStyleMode
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoRose
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.ui.viewmodel.AppDestination
import com.zuekotv.app.util.StremioM3uSeparationGuard
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// ==============================================================================================
// 1. PURE-KOTLIN 3D ORBITAL CAROUSEL MATH (Image 1 — Infinite Spin & GPU Depth Projection)
// ==============================================================================================

@Immutable
data class OrbitalPlanetDepthSpec(
    val normX: Float,       // -1..+1 horizontal position on ellipse
    val normY: Float,       // -1..+1 vertical depth on tilted ellipse (+1 = front)
    val scale: Float,       // 0.50..1.14
    val alpha: Float,       // 0.34..1.00
    val zIndex: Float,      // 0..100 (front planet always on top)
    val isFront: Boolean
)

object OrbitalCarouselMath {

    /**
     * Infinite modular index wrap for positive and negative orbital rotation steps:
     * `(centerIndex + delta).mod(totalSize)`.
     */
    fun advanceOrbitIndex(centerIndex: Int, delta: Int, totalSize: Int): Int {
        if (totalSize <= 0) return 0
        return (centerIndex + delta).mod(totalSize)
    }

    fun wrapIndex(step: Int, count: Int): Int =
        advanceOrbitIndex(centerIndex = step, delta = 0, totalSize = count)

    /**
     * Merges all loaded Stremio catalog lists into a single deduplicated orbit pool (50–250+ items)
     * with ZERO `.take(...)` truncation while preserving strict Stremio vs. M3U separation.
     */
    fun buildFullCatalogOrbitPool(vararg catalogLists: List<VodCatalogCardItem>): List<VodCatalogCardItem> {
        val merged = ArrayList<VodCatalogCardItem>()
        val seenIds = HashSet<String>()
        for (list in catalogLists) {
            for (card in list) {
                val id = card.effectiveId
                if (id.isNotBlank() && card.title.isNotBlank() && seenIds.add(id)) {
                    merged.add(card)
                }
            }
        }
        return StremioM3uSeparationGuard.enforcePureStremioCards(merged)
    }

    /**
     * Shortest signed angular distance in slots (`-half..+half`) around a ring of [visibleRingSlots].
     */
    fun computePlanetDepth(
        slotOffsetFromFront: Float,
        visibleRingSlots: Int = 7
    ): OrbitalPlanetDepthSpec {
        val safeSlots = visibleRingSlots.coerceAtLeast(3)
        // Angle 0 = front-most center (`cos = +1`, `sin = 0`), sweeping around full 2*PI ellipse
        val angleRad = (slotOffsetFromFront / safeSlots.toFloat()) * (2.0 * PI)
        val nx = sin(angleRad).toFloat()
        val depthCos = cos(angleRad).toFloat() // +1 front, -1 far back
        val normalizedDepth = ((depthCos + 1f) * 0.5f).coerceIn(0f, 1f)

        val scale = 0.52f + normalizedDepth * 0.60f
        val alpha = (0.32f + normalizedDepth * 0.68f).coerceIn(0.25f, 1f)
        val zIdx = 10f + normalizedDepth * 90f
        return OrbitalPlanetDepthSpec(
            normX = nx,
            normY = depthCos,
            scale = scale,
            alpha = alpha,
            zIndex = zIdx,
            isFront = abs(slotOffsetFromFront) < 0.35f
        )
    }
}

// ==============================================================================================
// 2. IMAGE 1 — INFINITE 3D ORBITAL PLANET CAROUSEL (60 FPS GPU Canvas + graphicsLayer, Full Catalog)
// ==============================================================================================

@Composable
fun InfiniteOrbitalPlanetCarousel(
    items: List<VodCatalogCardItem>,
    onFocusedItemChanged: (VodCatalogCardItem) -> Unit,
    onOpenItem: (VodCatalogCardItem) -> Unit,
    modifier: Modifier = Modifier,
    carouselHeight: Dp = 236.dp,
    orbitStorageKey: String = "home_orbit",
    rowFocusKey: String = "home_infinite_orbital_planets"
) {
    val isTv = LocalIsTvDevice.current
    val focusStore = com.zuekotv.app.ui.navigation.LocalNavigationFocusMemory.current
    val focusRegistry = com.zuekotv.app.ui.navigation.LocalScreenFocusRegistry.current
    val screenKey = focusRegistry?.screenKey.orEmpty()
    val orbitFocusRequester = remember { FocusRequester() }

    val pureItems = remember(items) {
        OrbitalCarouselMath.buildFullCatalogOrbitPool(items)
    }
    if (pureItems.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().height(carouselHeight))
        return
    }

    var rawStep by remember(orbitStorageKey) {
        mutableIntStateOf(focusStore?.getOrbitStep(orbitStorageKey, 0) ?: 0)
    }
    var orbitFocused by remember { mutableStateOf(false) }

    LaunchedEffect(orbitStorageKey, rawStep) {
        focusStore?.setOrbitStep(orbitStorageKey, rawStep)
    }

    if (focusRegistry != null) {
        androidx.compose.runtime.DisposableEffect(focusRegistry, rowFocusKey, orbitFocusRequester) {
            focusRegistry.registerItem(rowFocusKey, "orbit_carousel", orbitFocusRequester)
            onDispose {
                focusRegistry.unregisterItem(rowFocusKey, "orbit_carousel", orbitFocusRequester)
            }
        }
    }

    val animatedStep by animateFloatAsState(
        targetValue = rawStep.toFloat(),
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "infinite_orbital_step"
    )

    val frontIndex = OrbitalCarouselMath.advanceOrbitIndex(rawStep, 0, pureItems.size)
    val frontCard = pureItems[frontIndex]

    LaunchedEffect(frontCard.effectiveId, orbitFocused) {
        if (orbitFocused) {
            onFocusedItemChanged(frontCard)
            if (screenKey.isNotBlank()) {
                focusStore?.recordFocusedItem(screenKey, rowFocusKey, "orbit_carousel", frontIndex)
            }
        }
    }

    val visibleCount = minOf(pureItems.size, 7).coerceAtLeast(1)
    val halfSpan = visibleCount / 2

    var dragAccum by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(carouselHeight)
            .focusRequester(orbitFocusRequester)
            .onFocusChanged { st ->
                orbitFocused = st.isFocused
                if (orbitFocused) {
                    onFocusedItemChanged(frontCard)
                    if (screenKey.isNotBlank()) {
                        focusStore?.recordFocusedItem(screenKey, rowFocusKey, "orbit_carousel", frontIndex)
                    }
                }
            }
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.DirectionLeft -> {
                        rawStep -= 1
                        true
                    }
                    Key.DirectionRight -> {
                        rawStep += 1
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (screenKey.isNotBlank()) {
                            focusStore?.recordFocusedItem(screenKey, rowFocusKey, "orbit_carousel", frontIndex)
                        }
                        onOpenItem(frontCard)
                        true
                    }
                    else -> false
                }
            }
            .pointerInput(pureItems.size) {
                detectHorizontalDragGestures(
                    onDragEnd = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                        if (dragAccum > 64f) {
                            rawStep -= 1
                            dragAccum = 0f
                        } else if (dragAccum < -64f) {
                            rawStep += 1
                            dragAccum = 0f
                        }
                    }
                )
            }
            .focusable(),
        contentAlignment = Alignment.Center
    ) {
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(320f)
        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(180f)
        val rx = maxW * 0.37f
        val ry = maxH * 0.25f

        // 1. Luminous Elliptical Orbital Rings in GPU Canvas (Image 1 aesthetic)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.48f

            // Outer & inner tilted orbital tracks
            rotate(degrees = -5f, pivot = Offset(cx, cy)) {
                drawOval(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            ZuekoCyan.copy(alpha = if (orbitFocused) 0.72f else 0.48f),
                            ZuekoViolet.copy(alpha = 0.55f),
                            ZuekoAmber.copy(alpha = 0.40f),
                            ZuekoSky.copy(alpha = 0.58f),
                            ZuekoCyan.copy(alpha = if (orbitFocused) 0.72f else 0.48f)
                        ),
                        center = Offset(cx, cy)
                    ),
                    topLeft = Offset(cx - rx * 1.05f, cy - ry * 1.06f),
                    size = Size(rx * 2.10f, ry * 2.12f),
                    style = Stroke(width = if (orbitFocused) 2.6f else 1.8f)
                )

                drawOval(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            ZuekoViolet.copy(alpha = 0.34f),
                            ZuekoCyan.copy(alpha = 0.22f),
                            ZuekoAmber.copy(alpha = 0.30f)
                        )
                    ),
                    topLeft = Offset(cx - rx * 0.84f, cy - ry * 0.78f),
                    size = Size(rx * 1.68f, ry * 1.56f),
                    style = Stroke(width = 1.2f)
                )
            }

            // Center front spotlight glow beneath the active planet
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (orbitFocused) ZuekoCyan else ZuekoViolet).copy(alpha = 0.30f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy + ry * 0.86f),
                    radius = minOf(rx, ry) * 1.15f
                ),
                center = Offset(cx, cy + ry * 0.86f),
                radius = minOf(rx, ry) * 1.15f
            )
        }

        // 2. Orbiting Planet Spheres along the 3D GPU Ellipse (sliding window over entire 50-200+ item catalog)
        val basePlanetSizeDp = 114.dp
        val fractionalDelta = animatedStep - rawStep.toFloat()

        for (slot in -halfSpan..halfSpan) {
            if (visibleCount == 1 && slot != 0) continue
            val itemIdx = OrbitalCarouselMath.advanceOrbitIndex(rawStep, slot, pureItems.size)
            val card = pureItems[itemIdx]
            val effectiveOffset = slot.toFloat() - fractionalDelta
            val depth = OrbitalCarouselMath.computePlanetDepth(
                slotOffsetFromFront = effectiveOffset,
                visibleRingSlots = visibleCount.coerceAtLeast(5)
            )
            val offsetXPx = (depth.normX * rx).roundToInt()
            val offsetYPx = (depth.normY * ry * 0.82f).roundToInt()
            val accentRing = when (itemIdx.mod(4)) {
                0 -> ZuekoCyan
                1 -> ZuekoViolet
                2 -> ZuekoAmber
                else -> ZuekoSky
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset { IntOffset(offsetXPx, offsetYPx) }
                    .zIndex(depth.zIndex)
                    .graphicsLayer {
                        scaleX = depth.scale
                        scaleY = depth.scale
                        alpha = depth.alpha
                    }
                    .then(
                        if (!isTv) {
                            Modifier.pointerInput(slot, card.effectiveId) {
                                detectTapGestures(
                                    onTap = {
                                        if (slot == 0) {
                                            onOpenItem(card)
                                        } else {
                                            rawStep += slot
                                        }
                                    }
                                )
                            }
                        } else {
                            // Zero inner focus nodes on Android TV so D-Pad Up/Down never bounces or double-focuses
                            Modifier
                        }
                    )
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(basePlanetSizeDp + 24.dp)
                ) {
                    // Tilted Saturn-like luminous ring around the front active planet
                    if (depth.isFront) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val pcx = size.width * 0.5f
                            val pcy = size.height * 0.5f
                            rotate(degrees = -18f, pivot = Offset(pcx, pcy)) {
                                drawOval(
                                    brush = Brush.horizontalGradient(
                                        listOf(ZuekoCyan, ZuekoAmber, ZuekoViolet, ZuekoCyan)
                                    ),
                                    topLeft = Offset(4f, pcy - size.height * 0.19f),
                                    size = Size(size.width - 8f, size.height * 0.38f),
                                    style = Stroke(width = if (orbitFocused) 3.4f else 2.2f)
                                )
                            }
                        }
                    }

                    // Circular Clipped Planet Sphere with Neon Atmospheric Rim
                    Box(
                        modifier = Modifier
                            .size(basePlanetSizeDp)
                            .clip(CircleShape)
                            .border(
                                width = if (isTv) 2.dp else if (depth.isFront && orbitFocused) 3.dp else 1.8.dp,
                                brush = if (isTv) {
                                    SolidColor(if (depth.isFront && orbitFocused) ZuekoCyan else accentRing)
                                } else {
                                    Brush.linearGradient(
                                        listOf(
                                            if (depth.isFront && orbitFocused) Color.White else accentRing,
                                            accentRing.copy(alpha = 0.7f),
                                            ZuekoViolet
                                        )
                                    )
                                },
                                shape = CircleShape
                            )
                    ) {
                        MediaArtwork(
                            imageUrl = card.posterUrl.ifBlank { card.backdropUrl },
                            title = card.title,
                            contentScale = ContentScale.Crop,
                            maxWidthPx = 280,
                            maxHeightPx = 280,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Atmospheric spherical shading rim
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Transparent,
                                            Color(0x99040714)
                                        )
                                    )
                                )
                        )
                    }
                }

                // Clean Title + Match/Rating Badge beneath Planet (crisp local text shadow for 0% veil legibility)
                Text(
                    text = card.title,
                    color = if (depth.isFront) Color.White else Color.White.copy(alpha = 0.88f),
                    fontWeight = if (depth.isFront) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = if (depth.isFront) 12.5.sp else 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    style = androidx.compose.material3.LocalTextStyle.current.copy(
                        shadow = com.zuekotv.app.ui.theme.rememberWallpaperReadableTextShadow()
                    ),
                    modifier = Modifier.width(138.dp)
                )

                if (depth.isFront) {
                    val matchPct = remember(card.effectiveId) {
                        91 + (abs(card.effectiveId.hashCode()) % 8)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xD9090F22))
                            .border(1.dp, accentRing.copy(alpha = 0.75f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${matchPct}% COINCIDENCIA",
                            color = ZuekoEmerald,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp
                        )
                        if (card.rating.isNotBlank()) {
                            Text(
                                text = "★ ${card.rating}",
                                color = ZuekoAmber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
        }

        // Subtle Left/Right Orbital Spin Hints + Full Catalog Counter in compact local crystal pill
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 8.dp, top = 2.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x80070B18))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = "◀ Órbita Infinita (${frontIndex + 1}/${pureItems.size}) ▶",
                color = if (orbitFocused) ZuekoCyan else Color.White.copy(alpha = 0.88f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                style = androidx.compose.material3.LocalTextStyle.current.copy(
                    shadow = com.zuekotv.app.ui.theme.rememberWallpaperReadableTextShadow()
                )
            )
        }
    }
}

// ==============================================================================================
// 3. IMAGE 2 — FLUID WAVE CARDS (`GenericShape`) & 3-ROW CATALOGS + VISUAL STYLE SELECTOR
// ==============================================================================================

/**
 * Curved S-Wave Card Container (`GenericShape`) replicating Image 2's organic fluid wave cards at 60 FPS.
 */
val FluidWaveCardShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val r = minOf(w, h) * 0.16f
    val waveAmp = h * 0.055f

    moveTo(0f, r + waveAmp)
    quadraticTo(0f, waveAmp, r, waveAmp * 0.4f)
    cubicTo(
        w * 0.34f, -waveAmp * 0.6f,
        w * 0.66f, waveAmp * 1.4f,
        w - r, waveAmp * 0.3f
    )
    quadraticTo(w, 0f, w, r)
    lineTo(w, h - r - waveAmp)
    quadraticTo(w, h - waveAmp, w - r, h - waveAmp * 0.4f)
    cubicTo(
        w * 0.66f, h + waveAmp * 0.5f,
        w * 0.34f, h - waveAmp * 1.3f,
        r, h - waveAmp * 0.2f
    )
    quadraticTo(0f, h, 0f, h - r)
    close()
}

private val WAVE_NEON_PALETTES: List<Pair<Color, Color>> = listOf(
    ZuekoCyan to ZuekoSky,
    ZuekoViolet to Color(0xFFEC4899),
    ZuekoAmber to Color(0xFFFB923C),
    ZuekoEmerald to ZuekoCyan
)

@Composable
fun FluidWaveCatalogCard(
    card: VodCatalogCardItem,
    paletteIndex: Int,
    isTv: Boolean,
    onFocused: ((VodCatalogCardItem) -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val scaleMod = if (isTv) {
        Modifier
    } else {
        val scale by animateFloatAsState(
            targetValue = if (focused) 1.05f else 1.0f,
            animationSpec = tween(durationMillis = 140),
            label = "wave_card_scale"
        )
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }
    val (neonA, neonB) = WAVE_NEON_PALETTES[paletteIndex.mod(WAVE_NEON_PALETTES.size)]
    val cardW = if (isTv) 186.dp else 208.dp
    val cardH = if (isTv) 114.dp else 128.dp

    Box(
        modifier = modifier
            .width(cardW)
            .height(cardH)
            .zIndex(if (focused) 2f else 0f)
            .then(scaleMod)
            .onFocusChanged { st ->
                val now = st.isFocused
                focused = now
                if (now && card.title.isNotBlank()) {
                    onFocused?.invoke(card)
                }
            }
            .clip(FluidWaveCardShape)
            .background(Color(0xFF0B1022))
            .border(
                width = 2.dp,
                brush = if (isTv) {
                    SolidColor(if (focused) ZuekoCyan else neonA.copy(alpha = 0.65f))
                } else {
                    Brush.linearGradient(
                        colors = if (focused) listOf(Color.White, neonA, neonB)
                        else listOf(neonA.copy(alpha = 0.72f), neonB.copy(alpha = 0.50f))
                    )
                },
                shape = FluidWaveCardShape
            )
            // Single clickable focus target with indication = null (no redundant .focusable() or Material ripple on TV)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        if (card.title.isNotBlank()) {
            MediaArtwork(
                imageUrl = card.backdropUrl.ifBlank { card.posterUrl },
                title = card.title,
                contentScale = ContentScale.Crop,
                maxWidthPx = 360,
                maxHeightPx = 220,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Clean Dark Gradient Scrim at Bottom + Flowing Neon Wave Accent Line
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x55060916),
                            Color(0xEA050814)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = card.title.ifBlank { "Cargando catálogo..." },
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (isTv) 12.sp else 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val matchPct = remember(card.effectiveId) {
                    90 + (abs(card.effectiveId.hashCode()) % 9)
                }
                if (card.title.isNotBlank()) {
                    Text(
                        text = "${matchPct}% Match",
                        color = neonA,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp
                    )
                }
                if (card.year.isNotBlank()) {
                    Text(
                        text = card.year,
                        color = ZuekoTextSecondary,
                        fontSize = 9.5.sp
                    )
                }
                if (card.rating.isNotBlank()) {
                    Text(
                        text = "★ ${card.rating}",
                        color = ZuekoAmber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun FluidWaveCatalogRow(
    title: String,
    badge: String = "STREMIO",
    items: List<VodCatalogCardItem>,
    rowIndex: Int,
    isTv: Boolean,
    onFocusedCard: ((VodCatalogCardItem) -> Unit)? = null,
    onOpenCard: (VodCatalogCardItem) -> Unit,
    onSeeAll: (() -> Unit)? = null,
    rowKey: String = "fluid_wave_${title}_$rowIndex",
    modifier: Modifier = Modifier
) {
    val focusStore = com.zuekotv.app.ui.navigation.LocalNavigationFocusMemory.current
    val focusRegistry = com.zuekotv.app.ui.navigation.LocalScreenFocusRegistry.current
    val textShadow = com.zuekotv.app.ui.theme.rememberWallpaperReadableTextShadow()
    val screenKey = focusRegistry?.screenKey.orEmpty()
    val rowListState = com.zuekotv.app.ui.navigation.rememberPersistedLazyListState(
        listKey = "wave_h_${screenKey}_$rowKey",
        store = focusStore
    )
    com.zuekotv.app.ui.navigation.RegisterRowListState(focusRegistry, rowKey, rowListState)

    val (accentA, accentB) = WAVE_NEON_PALETTES[rowIndex.mod(WAVE_NEON_PALETTES.size)]
    val fixedRowHeight = if (isTv) 150.dp else 170.dp
    val fixedHeaderHeight = if (isTv) 22.dp else 26.dp
    val fixedTrackHeight = if (isTv) 122.dp else 138.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(fixedRowHeight),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(fixedHeaderHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x99070B18))
                        .border(1.dp, accentA.copy(alpha = 0.78f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp
                    )
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (isTv) 14.sp else 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = androidx.compose.material3.LocalTextStyle.current.copy(
                        shadow = textShadow
                    )
                )
            }

            if (onSeeAll != null) {
                GlassFilterChip(
                    label = "Ver todo",
                    selected = false,
                    modifier = Modifier.bindFocusMemoryItem(
                        registry = focusRegistry,
                        store = focusStore,
                        screenKey = screenKey,
                        rowKey = rowKey,
                        itemId = "see_all_$rowKey",
                        itemIndex = -1
                    ),
                    onClick = {
                        if (screenKey.isNotBlank()) {
                            focusStore?.recordFocusedItem(screenKey, rowKey, "see_all_$rowKey", -1)
                        }
                        onSeeAll()
                    }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(fixedTrackHeight)
        ) {
            // Subtle flowing wave ribbon behind the cards
            Canvas(
                modifier = Modifier.fillMaxSize()
            ) {
                val path = Path().apply {
                    moveTo(0f, size.height * 0.58f)
                    cubicTo(
                        size.width * 0.28f, size.height * 0.18f,
                        size.width * 0.68f, size.height * 0.92f,
                        size.width, size.height * 0.42f
                    )
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(
                        listOf(accentA.copy(alpha = 0.30f), accentB.copy(alpha = 0.36f), Color.Transparent)
                    ),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                )
            }

            LazyRow(
                state = rowListState,
                horizontalArrangement = Arrangement.spacedBy(if (isTv) 12.dp else 14.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .zuekoFocusRestorer()
                    .focusGroup()
            ) {
                itemsIndexed(
                    items = items,
                    key = { idx, c -> "${title}_${c.effectiveId.ifBlank { "slot" }}_$idx" },
                    contentType = { _, _ -> "fluid_wave_card" }
                ) { idx, card ->
                    val cardId = card.effectiveId
                    FluidWaveCatalogCard(
                        card = card,
                        paletteIndex = rowIndex + idx,
                        isTv = isTv,
                        onFocused = onFocusedCard,
                        onClick = {
                            if (screenKey.isNotBlank() && cardId.isNotBlank()) {
                                focusStore?.recordFocusedItem(screenKey, rowKey, cardId, idx)
                            }
                            onOpenCard(card)
                        },
                        modifier = Modifier.bindFocusMemoryItem(
                            registry = focusRegistry,
                            store = focusStore,
                            screenKey = screenKey,
                            rowKey = rowKey,
                            itemId = cardId,
                            itemIndex = idx
                        )
                    )
                }
            }
        }
    }
}

/**
 * Discreet Visual Style Selector pill bar:
 *  - 🪐 Modo Híbrido (Defecto: Órbita + Ondas)
 *  - 🌌 Solo Órbita Infinita
 *  - 🌊 Solo Ondas 3 Filas
 */
@Composable
fun VisualStyleModeSelectorStrip(
    activeMode: HomeVisualStyleMode,
    onSelectMode: (HomeVisualStyleMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.focusGroup(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        HomeVisualStyleMode.entries.forEach { mode ->
            GlassFilterChip(
                label = mode.shortLabel,
                selected = activeMode == mode,
                onClick = { onSelectMode(mode) }
            )
        }
    }
}

// ==============================================================================================
// 4. DYNAMIC STREMIO HERO BANNER (Fixed Height, Zero Vertical Layout Shift on D-Pad Focus)
// ==============================================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DynamicStremioHeroBanner(
    focusedCard: VodCatalogCardItem?,
    isInWatchlist: Boolean,
    onPlayNow: (VodCatalogCardItem) -> Unit,
    onPlayBestUrlAi: (VodCatalogCardItem) -> Unit,
    onToggleMyList: (VodCatalogCardItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    val heroHeight = if (isTv) 140.dp else 178.dp
    val card = focusedCard
    if (card == null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(heroHeight)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0x99080C1C))
                .border(1.dp, ZuekoCyan.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
        )
        return
    }

    val matchPct = remember(card.effectiveId) {
        92 + (abs(card.effectiveId.hashCode()) % 7)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xCC080C1C))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(ZuekoCyan.copy(alpha = 0.55f), ZuekoViolet.copy(alpha = 0.55f), ZuekoAmber.copy(alpha = 0.35f))
                ),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        // Right-aligned scene backdrop
        MediaArtwork(
            imageUrl = card.backdropUrl.ifBlank { card.posterUrl },
            title = card.title,
            contentScale = ContentScale.Crop,
            maxWidthPx = 640,
            maxHeightPx = 360,
            isHeroBackdrop = true,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.62f)
                .fillMaxHeight()
        )

        // Cinematic horizontal + vertical vignette blend
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xF5060916),
                            Color(0xE0080D1F),
                            Color(0x80080D1F),
                            Color(0x28080D1F)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.76f)
                .padding(horizontal = 18.dp, vertical = if (isTv) 11.dp else 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ZuekoEmerald.copy(alpha = 0.22f))
                            .border(1.dp, ZuekoEmerald.copy(alpha = 0.75f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "🧬 $matchPct% IA MATCH",
                            color = ZuekoEmerald,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.5.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ZuekoCyan.copy(alpha = 0.20f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (card.mediaType == MediaType.SERIES) "SERIE • 4K HDR" else "PELÍCULA • 4K HDR",
                            color = ZuekoCyan,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.5.sp
                        )
                    }
                    if (card.year.isNotBlank()) {
                        Text(text = card.year, color = ZuekoTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    if (card.rating.isNotBlank()) {
                        Text(text = "★ ${card.rating}", color = ZuekoAmber, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }

                Text(
                    text = card.title,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (isTv) 19.5.sp else 22.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Always present so vertical layout never shifts when moving between titles with/without synopsis
                Text(
                    text = card.synopsis.ifBlank { card.genre }.ifBlank { "Catálogo Stremio • Apertura instantánea" },
                    color = ZuekoTextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = if (isTv) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Pill Buttons: Reproducir | ⚡ Mejor URL IA | + Mi Lista (single fixed Row on TV, FlowRow on Mobile)
            if (isTv) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassButton(
                        text = "Reproducir",
                        icon = Icons.Default.PlayArrow,
                        accent = true,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp),
                        onClick = { onPlayNow(card) }
                    )
                    GlassButton(
                        text = "⚡ Mejor URL IA",
                        icon = ZuekoIcons.SaturnOrb,
                        accent = true,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp),
                        onClick = { onPlayBestUrlAi(card) }
                    )
                    GlassButton(
                        text = if (isInWatchlist) "✓ En Mi Lista" else "+ Mi Lista",
                        accent = isInWatchlist,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp),
                        onClick = { onToggleMyList(card) }
                    )
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassButton(
                        text = "Reproducir",
                        icon = Icons.Default.PlayArrow,
                        accent = true,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp),
                        onClick = { onPlayNow(card) }
                    )
                    GlassButton(
                        text = "⚡ Mejor URL IA",
                        icon = ZuekoIcons.SaturnOrb,
                        accent = true,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp),
                        onClick = { onPlayBestUrlAi(card) }
                    )
                    GlassButton(
                        text = if (isInWatchlist) "✓ En Mi Lista" else "+ Mi Lista",
                        accent = isInWatchlist,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp),
                        onClick = { onToggleMyList(card) }
                    )
                }
            }
        }
    }
}

// ==============================================================================================
// 5. IMAGE 3 — COSMIC MULTI-TONE VECTOR NAV ICONS + FLOATING RIGHT-EDGE "RULETA / Girar 🪐" TAB
// ==============================================================================================

enum class CosmicSideNavGlyph {
    SEARCH_ORBIT,
    PORTAL_HOME,
    RINGED_REEL_MOVIES,
    STACKED_SERIES,
    ORBITAL_ANTENNA_LIVE,
    CONSTELLATION_CUBE_ADDONS,
    GLOWING_SATURN_AI,
    ORBITAL_GEAR_SETTINGS
}

/**
 * Multi-tone neon purple (`#A855F7`), sky blue (`#38BDF8`) & gold sparkle (`#FBBF24`) vector icons
 * matching Image 3's left dark crystal navigation rail.
 */
@Composable
fun CosmicNavIconCanvas(
    glyph: CosmicSideNavGlyph,
    highlighted: Boolean,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val strokeW = (minOf(w, h) * 0.095f).coerceAtLeast(1.8f)
        val neonBrush = Brush.linearGradient(
            colors = if (highlighted) {
                listOf(Color.White, ZuekoCyan, ZuekoViolet)
            } else {
                listOf(ZuekoSky, ZuekoViolet)
            }
        )
        val gold = if (highlighted) Color(0xFFFDE68A) else ZuekoAmber

        when (glyph) {
            CosmicSideNavGlyph.SEARCH_ORBIT -> {
                val r = w * 0.27f
                drawCircle(brush = neonBrush, radius = r, center = Offset(cx - w * 0.06f, cy - h * 0.06f), style = Stroke(strokeW))
                drawLine(
                    brush = neonBrush,
                    start = Offset(cx + r * 0.55f, cy + r * 0.55f),
                    end = Offset(w * 0.84f, h * 0.84f),
                    strokeWidth = strokeW * 1.2f,
                    cap = StrokeCap.Round
                )
                rotate(-24f, Offset(cx - w * 0.06f, cy - h * 0.06f)) {
                    drawOval(
                        color = gold.copy(alpha = 0.85f),
                        topLeft = Offset(w * 0.08f, cy - h * 0.16f),
                        size = Size(w * 0.72f, h * 0.22f),
                        style = Stroke(strokeW * 0.65f)
                    )
                }
            }

            CosmicSideNavGlyph.PORTAL_HOME -> {
                val roof = Path().apply {
                    moveTo(w * 0.15f, h * 0.48f)
                    lineTo(cx, h * 0.16f)
                    lineTo(w * 0.85f, h * 0.48f)
                }
                drawPath(roof, brush = neonBrush, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val walls = Path().apply {
                    moveTo(w * 0.25f, h * 0.46f)
                    lineTo(w * 0.25f, h * 0.84f)
                    lineTo(w * 0.75f, h * 0.84f)
                    lineTo(w * 0.75f, h * 0.46f)
                }
                drawPath(walls, brush = neonBrush, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(color = gold, radius = w * 0.10f, center = Offset(cx, h * 0.63f))
            }

            CosmicSideNavGlyph.RINGED_REEL_MOVIES -> {
                val r = w * 0.32f
                drawCircle(brush = neonBrush, radius = r, center = Offset(cx, cy), style = Stroke(strokeW))
                drawCircle(color = gold, radius = w * 0.07f, center = Offset(cx, cy))
                drawCircle(color = ZuekoSky, radius = w * 0.05f, center = Offset(cx, cy - r * 0.55f))
                drawCircle(color = ZuekoViolet, radius = w * 0.05f, center = Offset(cx, cy + r * 0.55f))
                rotate(-20f, Offset(cx, cy)) {
                    drawOval(
                        color = gold.copy(alpha = 0.85f),
                        topLeft = Offset(w * 0.05f, cy - h * 0.13f),
                        size = Size(w * 0.90f, h * 0.26f),
                        style = Stroke(strokeW * 0.7f)
                    )
                }
            }

            CosmicSideNavGlyph.STACKED_SERIES -> {
                drawRoundRect(
                    color = ZuekoViolet.copy(alpha = 0.75f),
                    topLeft = Offset(w * 0.22f, h * 0.16f),
                    size = Size(w * 0.64f, h * 0.44f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                    style = Stroke(strokeW * 0.85f)
                )
                drawRoundRect(
                    brush = neonBrush,
                    topLeft = Offset(w * 0.12f, h * 0.34f),
                    size = Size(w * 0.66f, h * 0.48f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                    style = Stroke(strokeW)
                )
                drawCircle(color = gold, radius = w * 0.07f, center = Offset(w * 0.45f, h * 0.58f))
            }

            CosmicSideNavGlyph.ORBITAL_ANTENNA_LIVE -> {
                drawLine(neonBrush, Offset(cx, h * 0.42f), Offset(w * 0.30f, h * 0.86f), strokeW, StrokeCap.Round)
                drawLine(neonBrush, Offset(cx, h * 0.42f), Offset(w * 0.70f, h * 0.86f), strokeW, StrokeCap.Round)
                drawCircle(color = gold, radius = w * 0.10f, center = Offset(cx, h * 0.36f))
                drawArc(
                    brush = neonBrush,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.16f, h * 0.12f),
                    size = Size(w * 0.68f, h * 0.52f),
                    style = Stroke(strokeW * 0.85f, cap = StrokeCap.Round)
                )
            }

            CosmicSideNavGlyph.CONSTELLATION_CUBE_ADDONS -> {
                val cube = Path().apply {
                    moveTo(cx, h * 0.14f)
                    lineTo(w * 0.84f, h * 0.32f)
                    lineTo(w * 0.84f, h * 0.68f)
                    lineTo(cx, h * 0.86f)
                    lineTo(w * 0.16f, h * 0.68f)
                    lineTo(w * 0.16f, h * 0.32f)
                    close()
                }
                drawPath(cube, brush = neonBrush, style = Stroke(strokeW, join = StrokeJoin.Round))
                drawLine(neonBrush, Offset(cx, h * 0.14f), Offset(cx, h * 0.50f), strokeW * 0.8f)
                drawCircle(color = gold, radius = w * 0.075f, center = Offset(cx, h * 0.50f))
            }

            CosmicSideNavGlyph.GLOWING_SATURN_AI -> {
                drawCircle(
                    brush = Brush.linearGradient(listOf(gold, ZuekoSky, ZuekoViolet)),
                    radius = w * 0.25f,
                    center = Offset(cx, cy)
                )
                rotate(-22f, Offset(cx, cy)) {
                    drawOval(
                        brush = Brush.horizontalGradient(listOf(ZuekoCyan, gold, ZuekoViolet)),
                        topLeft = Offset(w * 0.05f, cy - h * 0.16f),
                        size = Size(w * 0.90f, h * 0.32f),
                        style = Stroke(strokeW)
                    )
                }
            }

            CosmicSideNavGlyph.ORBITAL_GEAR_SETTINGS -> {
                val r = w * 0.24f
                drawCircle(brush = neonBrush, radius = r, center = Offset(cx, cy), style = Stroke(strokeW))
                drawCircle(color = gold, radius = w * 0.08f, center = Offset(cx, cy))
                for (deg in 0 until 360 step 60) {
                    val rad = deg * PI / 180.0
                    val x1 = cx + (r * 1.05f * cos(rad)).toFloat()
                    val y1 = cy + (r * 1.05f * sin(rad)).toFloat()
                    val x2 = cx + (r * 1.48f * cos(rad)).toFloat()
                    val y2 = cy + (r * 1.48f * sin(rad)).toFloat()
                    drawLine(neonBrush, Offset(x1, y1), Offset(x2, y2), strokeW, StrokeCap.Round)
                }
            }
        }

        // Tiny gold cosmic sparkle star at top-right
        drawCircle(color = gold, radius = w * 0.048f, center = Offset(w * 0.86f, h * 0.16f))
    }
}

/**
 * Compact horizontal floating `"RULETA / Girar"` tab anchored on the middle-right edge:
 * - Translucent dark crystal pill (`RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)`) with neon purple/cyan border.
 * - `R.drawable.ic_ruleta_wheel` on the left protruding slightly with smooth GPU rotation (`graphicsLayer`).
 * - `"RULETA"` in bold white on top and `"Girar"` in sky blue (`ZuekoSky`) below (no vertical box, no emoji).
 */
@Composable
fun FloatingRouletteEdgeTab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    var focused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val tabShape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
    val idleAngle = if (isTv) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "roulette_edge_idle_spin")
        val idleAngleState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 24_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "roulette_edge_wheel_angle"
        )
        idleAngleState.value
    }

    Box(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .then(
                if (isTv) {
                    Modifier
                } else {
                    Modifier.graphicsLayer {
                        val s = if (focused) 1.06f else 1.0f
                        scaleX = s
                        scaleY = s
                    }
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        // Horizontal Dark Crystal Pill with Neon Purple / Cyan Border (constant 2.dp solid neon on TV)
        Box(
            modifier = Modifier
                .padding(start = 18.dp)
                .clip(tabShape)
                .background(
                    if (isTv) {
                        SolidColor(if (focused) Color(0xF0142544) else Color(0xDC0C1126))
                    } else {
                        Brush.horizontalGradient(
                            colors = if (focused) {
                                listOf(Color(0xEB18133E), Color(0xEB0C1E38))
                            } else {
                                listOf(Color(0xD60C1126), Color(0xDF130E2E))
                            }
                        )
                    }
                )
                .border(
                    width = 2.dp,
                    brush = if (isTv) {
                        SolidColor(if (focused) ZuekoCyan else ZuekoViolet.copy(alpha = 0.72f))
                    } else {
                        Brush.horizontalGradient(
                            if (focused) listOf(ZuekoCyan, ZuekoSky, ZuekoViolet)
                            else listOf(ZuekoViolet, ZuekoCyan)
                        )
                    },
                    shape = tabShape
                )
                .padding(start = 42.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "RULETA",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = 0.7.sp,
                    maxLines = 1
                )
                Text(
                    text = "Girar",
                    color = ZuekoSky,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }

        // Protruding Left Wheel Asset (`ic_ruleta_wheel.webp`) — static 0f idle on Android TV (zero background 60 FPS loop)
        Image(
            painter = painterResource(id = R.drawable.ic_ruleta_wheel),
            contentDescription = "Ruleta Orbital",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(56.dp)
                .then(
                    if (isTv) {
                        Modifier
                    } else {
                        Modifier.graphicsLayer {
                            rotationZ = idleAngle
                        }
                    }
                )
        )
    }
}

// ==============================================================================================
// 6. IMAGE 4 — CONTEXTUAL ORBITAL ROULETTE ENGINE & 12-SECTOR WHEEL MODAL (~1.2s at 60 FPS)
// ==============================================================================================

enum class RouletteScreenContext(val badgeTitle: String, val subtitle: String) {
    HOME("Inicio • Stremio + ADN Cinéfilo", "Gira entre catálogos Stremio y tu ADN Cinéfilo"),
    MOVIES("Películas • Solo Cine Stremio", "Gira exclusivamente entre películas"),
    SERIES("Series • Solo Series Stremio", "Gira exclusivamente entre series"),
    LIVE_M3U("TV en Vivo • Zapping Sorpresa M3U", "Zapping Sorpresa entre canales activos")
}

@Immutable
data class ContextualRouletteWinner(
    val id: String,
    val title: String,
    val posterUrl: String,
    val badge: String,
    val aiReason: String,
    val isLiveChannel: Boolean,
    val vodCard: VodCatalogCardItem? = null,
    val liveChannel: MultiBlockChannel? = null
)

object ContextualRouletteEngine {

    fun resolveContextForDestination(destination: AppDestination): RouletteScreenContext {
        return when (destination) {
            AppDestination.LIVE_TV, AppDestination.SOURCES -> RouletteScreenContext.LIVE_M3U
            AppDestination.MOVIES -> RouletteScreenContext.MOVIES
            AppDestination.SERIES -> RouletteScreenContext.SERIES
            else -> RouletteScreenContext.HOME
        }
    }

    /**
     * Builds the strictly isolated candidate pool for the active screen context (100% unit-testable).
     */
    fun buildContextualCandidates(
        context: RouletteScreenContext,
        stremioCards: List<VodCatalogCardItem>,
        liveChannels: List<MultiBlockChannel>
    ): List<ContextualRouletteWinner> {
        if (context == RouletteScreenContext.LIVE_M3U) {
            return liveChannels
                .filter { it.isAlive }
                .map { ch ->
                    val cc = ch.countryCode.takeIf { it.isNotBlank() }?.let { " [$it]" }.orEmpty()
                    ContextualRouletteWinner(
                        id = ch.key,
                        title = ch.name,
                        posterUrl = ch.logoUrl,
                        badge = "${ch.block.emoji} ${ch.genre.label}$cc • ${ch.activeSignalsCount} señal(es)",
                        aiReason = "Zapping Sorpresa IA: señal en vivo activa verificada en ${ch.block.title}.",
                        isLiveChannel = true,
                        liveChannel = ch
                    )
                }
        }

        val pureStremio = StremioM3uSeparationGuard.enforcePureStremioCards(stremioCards)
        val filtered = when (context) {
            RouletteScreenContext.MOVIES -> pureStremio.filter { it.mediaType == MediaType.MOVIE }
            RouletteScreenContext.SERIES -> pureStremio.filter { it.mediaType == MediaType.SERIES }
            else -> pureStremio
        }
        return filtered.distinctBy { it.effectiveId }.map { card ->
            val matchPct = 90 + (abs(card.effectiveId.hashCode()) % 9)
            ContextualRouletteWinner(
                id = card.effectiveId,
                title = card.title,
                posterUrl = card.posterUrl.ifBlank { card.backdropUrl },
                badge = "${if (card.mediaType == MediaType.SERIES) "SERIE" else "PELÍCULA"} • $matchPct% ADN IA",
                aiReason = when (context) {
                    RouletteScreenContext.MOVIES -> "Película seleccionada por Zueko AI cruzando afinidad y valoración ${card.rating.ifBlank { "HD" }}."
                    RouletteScreenContext.SERIES -> "Serie destacada por Zueko AI ideal para maratón en Stremio."
                    else -> "Selección Orbital IA ($matchPct% coincidencia con tu ADN Cinéfilo)."
                },
                isLiveChannel = false,
                vodCard = card
            )
        }
    }

    fun pickWinner(
        candidates: List<ContextualRouletteWinner>,
        randomSeedIndex: Int
    ): ContextualRouletteWinner? {
        if (candidates.isEmpty()) return null
        val idx = OrbitalCarouselMath.wrapIndex(randomSeedIndex, candidates.size)
        return candidates[idx]
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContextualOrbitalRouletteModal(
    context: RouletteScreenContext,
    candidates: List<ContextualRouletteWinner>,
    onPlayWinner: (ContextualRouletteWinner) -> Unit,
    onViewDetails: (ContextualRouletteWinner) -> Unit,
    onDismiss: () -> Unit
) {
    val isTv = LocalIsTvDevice.current
    var spinCount by remember { mutableIntStateOf(1) }
    var targetAngle by remember { mutableFloatStateOf(1440f + 135f) }
    var winner by remember(context, candidates.size) {
        mutableStateOf(
            ContextualRouletteEngine.pickWinner(
                candidates = candidates,
                randomSeedIndex = (System.currentTimeMillis() % 997L).toInt()
            )
        )
    }

    val wheelRotation by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = tween(
            durationMillis = 1200,
            easing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)
        ),
        label = "roulette_1200ms_spin"
    )
    val isSpinning = abs(wheelRotation - targetAngle) > 4f
    val playFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isSpinning, winner?.id) {
        if (!isSpinning && winner != null && isTv) {
            kotlinx.coroutines.delay(60L)
            runCatching { playFocusRequester.requestFocus() }
        }
    }

    fun triggerSpin() {
        spinCount += 1
        val nextSeed = ((System.currentTimeMillis() + spinCount * 37L) % 10_000L).toInt()
        winner = ContextualRouletteEngine.pickWinner(candidates, nextSeed)
        targetAngle += 1080f + (nextSeed % 360).toFloat()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassPanel(
            modifier = Modifier
                .fillMaxWidth(if (isTv) 0.84f else 0.95f)
                .padding(16.dp),
            shape = RoundedCornerShape(28.dp),
            extraOpacityBoost = 0.62f
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header: RULETA ORBITAL + Zueko AI badge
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
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(listOf(ZuekoViolet, ZuekoCyan))
                                )
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "RULETA ORBITAL",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xDD111833))
                                .border(1.dp, ZuekoAmber.copy(alpha = 0.75f), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "🪐 Zueko AI • ${context.badgeTitle}",
                                color = ZuekoAmber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    GlassIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Cerrar Ruleta",
                        onClick = onDismiss
                    )
                }

                // Body: Transparent `ic_ruleta_wheel` spinning at 60 FPS + fixed RULETA ORBITAL / GIRAR buttons below + Winner Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Large `ic_ruleta_wheel.webp` spinning cleanly + fixed "RULETA ORBITAL" and "GIRAR" buttons underneath
                    var orbitBtnFocused by remember { mutableStateOf(false) }
                    var spinBtnFocused by remember { mutableStateOf(false) }
                    val orbitBtnInteraction = remember { MutableInteractionSource() }
                    val spinBtnInteraction = remember { MutableInteractionSource() }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_ruleta_wheel),
                            contentDescription = "Ruleta Orbital",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(if (isTv) 232.dp else 192.dp)
                                .graphicsLayer {
                                    rotationZ = wheelRotation
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { triggerSpin() }
                        )

                        // Fixed "RULETA ORBITAL" Neon Pill Button (never spins upside-down; 1.0f static scale & 2.dp solid neon on TV)
                        Box(
                            modifier = Modifier
                                .onFocusChanged { orbitBtnFocused = it.isFocused }
                                .then(
                                    if (isTv) {
                                        Modifier
                                    } else {
                                        Modifier.graphicsLayer {
                                            val s = if (orbitBtnFocused) 1.05f else 1.0f
                                            scaleX = s
                                            scaleY = s
                                        }
                                    }
                                )
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isTv) {
                                        SolidColor(if (orbitBtnFocused) Color(0xF0122E4D) else Color(0xEB0E2038))
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xEB0E273F), Color(0xEB22143D))
                                        )
                                    }
                                )
                                .border(
                                    width = 2.dp,
                                    brush = if (isTv) {
                                        SolidColor(if (orbitBtnFocused) ZuekoCyan else ZuekoViolet.copy(alpha = 0.65f))
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(ZuekoCyan, Color(0xFFE879F9))
                                        )
                                    },
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable(
                                    interactionSource = orbitBtnInteraction,
                                    indication = null
                                ) { triggerSpin() }
                                .padding(horizontal = 18.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "RULETA ORBITAL",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp,
                                letterSpacing = 0.6.sp,
                                maxLines = 1
                            )
                        }

                        // Fixed "GIRAR" Lower Button directly below RULETA ORBITAL (1.0f static scale & 2.dp solid neon on TV)
                        val girarShape = RoundedCornerShape(
                            topStart = 6.dp,
                            topEnd = 6.dp,
                            bottomStart = 14.dp,
                            bottomEnd = 14.dp
                        )
                        Box(
                            modifier = Modifier
                                .onFocusChanged { spinBtnFocused = it.isFocused }
                                .then(
                                    if (isTv) {
                                        Modifier
                                    } else {
                                        Modifier.graphicsLayer {
                                            val s = if (spinBtnFocused) 1.06f else 1.0f
                                            scaleX = s
                                            scaleY = s
                                        }
                                    }
                                )
                                .clip(girarShape)
                                .background(
                                    if (isTv) {
                                        SolidColor(if (spinBtnFocused) Color(0xF0153152) else Color(0xE60E213C))
                                    } else {
                                        Brush.horizontalGradient(
                                            if (spinBtnFocused) listOf(Color(0xF0153152), Color(0xF02B1650))
                                            else listOf(Color(0xE60E213C), Color(0xE61F133A))
                                        )
                                    }
                                )
                                .border(
                                    width = 2.dp,
                                    brush = if (isTv) {
                                        SolidColor(if (spinBtnFocused) ZuekoCyan else ZuekoSky.copy(alpha = 0.58f))
                                    } else {
                                        Brush.horizontalGradient(listOf(ZuekoSky, ZuekoViolet))
                                    },
                                    shape = girarShape
                                )
                                .clickable(
                                    interactionSource = spinBtnInteraction,
                                    indication = null
                                ) { triggerSpin() }
                                .padding(horizontal = 22.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "GIRAR",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // Right: Winner Card + AI Reason + Action Buttons
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val currentWinner = winner
                        if (candidates.isEmpty() || currentWinner == null) {
                            Text(
                                text = "Cargando títulos activos para girar la Ruleta Orbital...",
                                color = ZuekoTextSecondary,
                                fontSize = 14.sp
                            )
                        } else if (isSpinning) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SaturnOrbitLoader(size = 34.dp)
                                Column {
                                    Text(
                                        text = "Girando órbita cósmica...",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = context.subtitle,
                                        color = ZuekoCyan,
                                        fontSize = 12.5.sp
                                    )
                                }
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MediaArtwork(
                                    imageUrl = currentWinner.posterUrl,
                                    title = currentWinner.title,
                                    modifier = Modifier
                                        .size(
                                            width = if (currentWinner.isLiveChannel) 96.dp else 94.dp,
                                            height = if (currentWinner.isLiveChannel) 96.dp else 136.dp
                                        )
                                        .clip(if (currentWinner.isLiveChannel) CircleShape else RoundedCornerShape(14.dp))
                                        .border(
                                            1.6.dp,
                                            ZuekoCyan,
                                            if (currentWinner.isLiveChannel) CircleShape else RoundedCornerShape(14.dp)
                                        )
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = currentWinner.badge,
                                        color = ZuekoEmerald,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = currentWinner.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 19.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = currentWinner.aiReason,
                                        color = ZuekoSky,
                                        fontSize = 12.5.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GlassButton(
                                    text = if (currentWinner.isLiveChannel) "Reproducir Canal" else "Reproducir",
                                    icon = Icons.Default.PlayArrow,
                                    accent = true,
                                    modifier = Modifier.focusRequester(playFocusRequester),
                                    onClick = { onPlayWinner(currentWinner) }
                                )
                                GlassButton(
                                    text = "Girar otra vez",
                                    icon = Icons.Default.Refresh,
                                    onClick = { triggerSpin() }
                                )
                                if (!currentWinner.isLiveChannel) {
                                    GlassButton(
                                        text = "Ver ficha",
                                        onClick = { onViewDetails(currentWinner) }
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
