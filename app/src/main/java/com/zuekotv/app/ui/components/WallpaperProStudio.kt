package com.zuekotv.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.HomeVisualStyleMode
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.model.StyleWallpaperBinding
import com.zuekotv.app.data.model.StyleWallpaperSourceKind
import com.zuekotv.app.data.model.WallpaperFitMode
import com.zuekotv.app.data.model.WallpaperTransformConfig
import com.zuekotv.app.data.model.WallpaperVisualStyle
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.ui.theme.LocalIsTvDevice
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyberGlassElevated
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.ui.viewmodel.AppDestination
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private data class StarPoint(
    val xFrac: Float,
    val yFrac: Float,
    val radiusPx: Float,
    val alpha: Float,
    val tintKind: Int
)

private val DETERMINISTIC_STARFIELD: List<StarPoint> by lazy {
    val list = ArrayList<StarPoint>(96)
    var seed = 0x5A55454BL
    fun nextFloat(): Float {
        seed = (seed * 6364136223846793005L + 1442695040888963407L)
        return (((seed ushr 33) and 0xFFFFL).toFloat() / 65535f)
    }
    for (i in 0 until 96) {
        list.add(
            StarPoint(
                xFrac = nextFloat(),
                yFrac = nextFloat(),
                radiusPx = 1.0f + nextFloat() * 2.4f,
                alpha = 0.28f + nextFloat() * 0.68f,
                tintKind = i % 5
            )
        )
    }
    list
}

fun resolveActiveWallpaperVisualStyle(
    destination: AppDestination,
    homeStyleMode: HomeVisualStyleMode
): WallpaperVisualStyle {
    return when {
        destination == AppDestination.LIVE_TV -> WallpaperVisualStyle.M3U_NEON_SPHERES
        destination == AppDestination.HOME && homeStyleMode == HomeVisualStyleMode.ORBIT_ONLY ->
            WallpaperVisualStyle.ORBIT_INFINITE
        else -> WallpaperVisualStyle.FLUID_WAVES_SATURN
    }
}

fun resolveTransformScopeKey(
    settings: AppSettingsState,
    style: WallpaperVisualStyle
): String {
    val hasActiveCustomPhoto = settings.customWallpaperPath.isNotBlank() &&
        settings.presetWallpaper == PresetWallpaper.CUSTOM_IMAGE
    if (settings.useGlobalFixedWallpaper) {
        return "GLOBAL_${settings.presetWallpaper.name}"
    }
    val explicitMap = StyleWallpaperBinding.decodeMap(settings.perStyleWallpaperBindingsJson)
    if (!explicitMap.containsKey(style)) {
        return when {
            hasActiveCustomPhoto -> "GLOBAL_${PresetWallpaper.CUSTOM_IMAGE.name}"
            settings.presetWallpaper == PresetWallpaper.BUNDLED_IMAGE -> "GLOBAL_${PresetWallpaper.BUNDLED_IMAGE.name}"
            settings.presetWallpaper == PresetWallpaper.PURE_OLED -> "GLOBAL_${PresetWallpaper.PURE_OLED.name}"
            else -> "${style.name}_${StyleWallpaperSourceKind.STYLE_DEFAULT.name}"
        }
    }
    val binding = settings.resolveBindingForStyle(style)
    return "${style.name}_${binding.sourceKind.name}"
}

/**
 * Applies GPU-only 2D affine transformation (`Modifier.graphicsLayer`) with zero CPU/RenderEffect blur cost.
 */
fun Modifier.applyGpuWallpaperTransform(config: WallpaperTransformConfig): Modifier {
    val c = config.clamped()
    return this.graphicsLayer {
        val sx = c.zoom * (if (c.flipHorizontal) -1f else 1f)
        val sy = c.zoom * (if (c.flipVertical) -1f else 1f)
        scaleX = sx
        scaleY = sy
        translationX = c.offsetX * size.width * 0.45f
        translationY = c.offsetY * size.height * 0.45f
        rotationZ = c.rotationDegrees
    }
}

/**
 * Renders the 3 signature GPU default backgrounds (60 FPS Canvas, zero bitmap allocation):
 *  1. [WallpaperVisualStyle.ORBIT_INFINITE]: Deep cosmic nebula & orbital horizon (Image 1).
 *  2. [WallpaperVisualStyle.FLUID_WAVES_SATURN]: Space nebula with luminous ringed Saturn (Image 2).
 *  3. [WallpaperVisualStyle.M3U_NEON_SPHERES]: Dark starry sky with subtle neon HUD depth (Image 5).
 */
@Composable
fun StyleDefaultCosmicCanvas(
    style: WallpaperVisualStyle,
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    val drawStarParticles = GpuTvRenderPolicy.shouldRunBackgroundAnimationOrParticles(
        isTv = isTv,
        hasStaticWallpaper = false
    )

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val minDim = size.minDimension

                val orbitBgBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF040715), Color(0xFF0B1130), Color(0xFF170A2E), Color(0xFF040610)),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
                val orbitGlowA = Brush.radialGradient(
                    colors = listOf(Color(0x4438BDF8), Color(0x186366F1), Color.Transparent),
                    center = Offset(w * 0.52f, h * 0.34f),
                    radius = (minDim * 0.72f).coerceAtLeast(1f)
                )
                val orbitGlowB = Brush.radialGradient(
                    colors = listOf(Color(0x3CA855F7), Color(0x14EC4899), Color.Transparent),
                    center = Offset(w * 0.82f, h * 0.22f),
                    radius = (minDim * 0.52f).coerceAtLeast(1f)
                )

                val wavesBgBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF050816), Color(0xFF101332), Color(0xFF1A1034), Color(0xFF060915)),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
                val wavesGlowA = Brush.radialGradient(
                    colors = listOf(Color(0x38F59E0B), Color(0x1CA855F7), Color.Transparent),
                    center = Offset(w * 0.76f, h * 0.25f),
                    radius = (minDim * 0.62f).coerceAtLeast(1f)
                )
                val wavesGlowB = Brush.radialGradient(
                    colors = listOf(Color(0x2E22D3EE), Color.Transparent),
                    center = Offset(w * 0.22f, h * 0.68f),
                    radius = (minDim * 0.65f).coerceAtLeast(1f)
                )
                val sx = w * 0.77f
                val sy = h * 0.24f
                val planetR = (minDim * 0.115f).coerceAtLeast(1f)
                val ringOuterRx = planetR * 2.45f
                val ringOuterRy = planetR * 0.74f
                val ringInnerRx = planetR * 1.92f
                val ringInnerRy = planetR * 0.56f
                val saturnRingBrush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x9938BDF8),
                        Color(0xCCFBBF24),
                        Color(0xB3A855F7),
                        Color(0x8822D3EE)
                    ),
                    start = Offset(sx - ringOuterRx, sy),
                    end = Offset(sx + ringOuterRx, sy)
                )
                val saturnBodyBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFDE68A),
                        Color(0xFFD97706),
                        Color(0xFF4C1D95),
                        Color(0xFF0F172A)
                    ),
                    center = Offset(sx - planetR * 0.28f, sy - planetR * 0.26f),
                    radius = (planetR * 1.35f).coerceAtLeast(1f)
                )

                val m3uBgBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF02040B), Color(0xFF060B1D), Color(0xFF080518), Color(0xFF020308))
                )
                val m3uGlowBrush = Brush.radialGradient(
                    colors = listOf(Color(0x2822D3EE), Color(0x14A855F7), Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.48f),
                    radius = (minDim * 0.70f).coerceAtLeast(1f)
                )

                onDrawBehind {
                    when (style) {
                        WallpaperVisualStyle.ORBIT_INFINITE -> {
                            drawRect(brush = orbitBgBrush)
                            drawCircle(
                                brush = orbitGlowA,
                                center = Offset(w * 0.52f, h * 0.34f),
                                radius = minDim * 0.72f
                            )
                            drawCircle(
                                brush = orbitGlowB,
                                center = Offset(w * 0.82f, h * 0.22f),
                                radius = minDim * 0.52f
                            )
                        }

                        WallpaperVisualStyle.FLUID_WAVES_SATURN -> {
                            drawRect(brush = wavesBgBrush)
                            drawCircle(
                                brush = wavesGlowA,
                                center = Offset(w * 0.76f, h * 0.25f),
                                radius = minDim * 0.62f
                            )
                            drawCircle(
                                brush = wavesGlowB,
                                center = Offset(w * 0.22f, h * 0.68f),
                                radius = minDim * 0.65f
                            )
                            rotate(degrees = -19f, pivot = Offset(sx, sy)) {
                                drawOval(
                                    brush = saturnRingBrush,
                                    topLeft = Offset(sx - ringOuterRx, sy - ringOuterRy),
                                    size = Size(ringOuterRx * 2f, ringOuterRy * 2f),
                                    style = Stroke(width = (planetR * 0.22f).coerceAtLeast(3f))
                                )
                                drawOval(
                                    color = Color(0x77FDE68A),
                                    topLeft = Offset(sx - ringInnerRx, sy - ringInnerRy),
                                    size = Size(ringInnerRx * 2f, ringInnerRy * 2f),
                                    style = Stroke(width = (planetR * 0.09f).coerceAtLeast(1.5f))
                                )
                            }
                            drawCircle(
                                brush = saturnBodyBrush,
                                radius = planetR,
                                center = Offset(sx, sy)
                            )
                            drawCircle(
                                color = Color(0x5538BDF8),
                                radius = planetR * 1.03f,
                                center = Offset(sx, sy),
                                style = Stroke(width = 2f)
                            )
                        }

                        WallpaperVisualStyle.M3U_NEON_SPHERES -> {
                            drawRect(brush = m3uBgBrush)
                            drawCircle(
                                brush = m3uGlowBrush,
                                center = Offset(w * 0.50f, h * 0.48f),
                                radius = minDim * 0.70f
                            )
                        }
                    }

                    if (drawStarParticles) {
                        val starDensity = if (style == WallpaperVisualStyle.M3U_NEON_SPHERES) 96 else 72
                        for (i in 0 until starDensity) {
                            val sp = DETERMINISTIC_STARFIELD[i]
                            val starColor = when (sp.tintKind) {
                                0 -> Color.White.copy(alpha = sp.alpha)
                                1 -> Color(0xFF7DD3FC).copy(alpha = sp.alpha * 0.9f)
                                2 -> Color(0xFFD8B4FE).copy(alpha = sp.alpha * 0.85f)
                                3 -> Color(0xFFFDE68A).copy(alpha = sp.alpha * 0.8f)
                                else -> Color.White.copy(alpha = sp.alpha * 0.65f)
                            }
                            drawCircle(
                                color = starColor,
                                radius = sp.radiusPx,
                                center = Offset(sp.xFrac * w, sp.yFrac * h)
                            )
                        }
                    }
                }
            }
    )
}

/**
 * Single Unified Wallpaper Veil (`0%–85%`, default `15%`) & Optional Side Vignette (`false` by default):
 * - Controlled 100% by the user's `veilDarkness` (`veloAlpha`) and `sideVignette`.
 * - When `veloAlpha == 0%` and `sideVignette == false`, draws ZERO dark layers or gradients so the wallpaper
 *   renders at 100% original brightness and real colors (`alpha = 1.0f`).
 */
@Composable
fun WallpaperVeilAndVignetteOverlay(
    config: WallpaperTransformConfig,
    modifier: Modifier = Modifier
) {
    val c = config.clamped()
    val veloAlpha = c.veilDarkness.coerceIn(
        WallpaperTransformConfig.MIN_VEIL,
        WallpaperTransformConfig.MAX_VEIL
    )
    if (veloAlpha <= 0.001f && !c.sideVignette) {
        return
    }
    Box(modifier = modifier.fillMaxSize()) {
        if (veloAlpha > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = veloAlpha))
            )
        }
        if (c.sideVignette) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0x55000000),
                                Color.Transparent,
                                Color.Transparent,
                                Color(0x33000000)
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Dedicated D-Pad & Touch Studio pill button using explicit `focusable()` + [BringIntoViewRequester]
 * + D-Pad Center/Enter key handling + touch tap gesture so focus works 100% reliably across ALL
 * Android TV remotes (even AOSP boxes in Touch mode) without double-focus stops.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StudioFocusablePill(
    label: String,
    selected: Boolean = false,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val latestOnClick by rememberUpdatedState(onClick)
    var isFocused by remember { mutableStateOf(false) }

    val shape = RoundedCornerShape(14.dp)
    val bgBrush = when {
        isFocused -> Brush.linearGradient(listOf(ZuekoSky.copy(alpha = 0.95f), ZuekoViolet.copy(alpha = 0.95f)))
        selected -> Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.86f), ZuekoSky.copy(alpha = 0.84f)))
        else -> Brush.linearGradient(listOf(ZuekoCyberGlassElevated.copy(alpha = 0.86f), Color(0xD80A0E1E)))
    }
    val borderStroke = when {
        isFocused -> BorderStroke(2.6.dp, Brush.linearGradient(listOf(Color.White, ZuekoCyan, ZuekoViolet, Color.White)))
        selected -> BorderStroke(1.5.dp, Brush.linearGradient(listOf(ZuekoCyan, ZuekoViolet)))
        else -> BorderStroke(1.dp, Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.42f), ZuekoSky.copy(alpha = 0.42f))))
    }

    Row(
        modifier = modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .clip(shape)
            .background(bgBrush)
            .border(borderStroke, shape)
            .onFocusChanged { st ->
                val f = st.isFocused
                isFocused = f
                if (f) {
                    scope.launch { runCatching { bringIntoViewRequester.bringIntoView() } }
                }
            }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionCenter ||
                        event.key == Key.Enter ||
                        event.key == Key.NumPadEnter ||
                        event.key == Key.Spacebar)
                ) {
                    latestOnClick()
                    true
                } else {
                    false
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { latestOnClick() })
            }
            .focusable()
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            color = Color.White,
            fontWeight = if (isFocused || selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * v1.4.2 TV — Fullscreen Interactive Wallpaper Adjustment Studio (`Ajustes → Fondos` & Top Bar shortcut).
 * - Wrapped in fullscreen [Dialog] (`DialogProperties(usePlatformDefaultWidth = false)` + `Modifier.fillMaxSize()`)
 *   so D-Pad focus stays strictly inside the Studio modal on Android TV.
 * - Lower controls panel wrapped in `LazyColumn(Modifier.fillMaxWidth().heightIn(max = 240.dp))` and every
 *   row wrapped in `LazyRow` with explicit `focusable()` and [BringIntoViewRequester].
 * - Connects **Modo: Ajustar** (`WallpaperFitMode.FIT`) to `ContentScale.Fit` on `Modifier.fillMaxSize()` loaded via Coil `Size.ORIGINAL`.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WallpaperProStudioModal(
    settings: AppSettingsState,
    activeAppVisualStyle: WallpaperVisualStyle,
    onSetUseGlobalFixed: (Boolean) -> Unit,
    onSaveStyleBinding: (WallpaperVisualStyle, StyleWallpaperBinding) -> Unit,
    onSelectGlobalBundled: (BundledWallpaper) -> Unit,
    onPickCustomGalleryImage: (WallpaperVisualStyle?) -> Unit,
    onOpenQrUpload: () -> Unit,
    onSaveTransform: (String, WallpaperTransformConfig) -> Unit,
    onResetTransform: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isTv = LocalIsTvDevice.current
    val context = LocalContext.current

    var editingStyle by remember(activeAppVisualStyle) { mutableStateOf(activeAppVisualStyle) }
    var showUiWireframeGuide by remember { mutableStateOf(false) }
    var showBundledPicker by remember { mutableStateOf(false) }

    val scopeKey = remember(
        settings.useGlobalFixedWallpaper,
        settings.presetWallpaper,
        settings.customWallpaperPath,
        editingStyle,
        settings.perStyleWallpaperBindingsJson
    ) {
        resolveTransformScopeKey(settings, editingStyle)
    }
    val persistedTransform = remember(scopeKey, settings.wallpaperTransformsJson, settings.backgroundDim) {
        settings.resolveTransformForKey(scopeKey)
    }
    var liveTransform by remember(scopeKey, persistedTransform) {
        mutableStateOf(persistedTransform)
    }

    fun commitTransform(next: WallpaperTransformConfig) {
        val clamped = next.clamped()
        liveTransform = clamped
        onSaveTransform(scopeKey, clamped)
    }

    val currentStyleBinding = remember(editingStyle, settings.perStyleWallpaperBindingsJson) {
        settings.resolveBindingForStyle(editingStyle)
    }

    val previewSettings = remember(settings, editingStyle, liveTransform, scopeKey) {
        val updatedMap = WallpaperTransformConfig.decodeMap(settings.wallpaperTransformsJson).toMutableMap()
        updatedMap[scopeKey] = liveTransform
        settings.copy(
            wallpaperTransformsJson = WallpaperTransformConfig.encodeMap(updatedMap),
            backgroundDim = liveTransform.veilDarkness
        )
    }

    val overscanPad = 24.dp
    val initialFocusRequester = remember { FocusRequester() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        CompositionLocalProvider(LocalIsTvDevice provides isTv) {
            LaunchedEffect(showUiWireframeGuide) {
                if (!showUiWireframeGuide) {
                    delay(70L)
                    runCatching { initialFocusRequester.requestFocus() }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .then(
                        if (!isTv) {
                            Modifier.pointerInput(scopeKey) {
                                detectTransformGestures { _, pan, zoomChange, rotationChange ->
                                    val dx = (pan.x / size.width.coerceAtLeast(1)).coerceIn(-0.4f, 0.4f) * 1.6f
                                    val dy = (pan.y / size.height.coerceAtLeast(1)).coerceIn(-0.4f, 0.4f) * 1.6f
                                    val next = liveTransform.copy(
                                        zoom = (liveTransform.zoom * zoomChange).coerceIn(
                                            WallpaperTransformConfig.MIN_ZOOM,
                                            WallpaperTransformConfig.MAX_ZOOM
                                        ),
                                        offsetX = (liveTransform.offsetX + dx).coerceIn(-1f, 1f),
                                        offsetY = (liveTransform.offsetY + dy).coerceIn(-1f, 1f),
                                        rotationDegrees = liveTransform.rotationDegrees + rotationChange
                                    ).clamped()
                                    commitTransform(next)
                                }
                            }
                        } else Modifier
                    )
            ) {
                // 1. Live Size.ORIGINAL GPU Background Preview (ContentScale.Fit on fillMaxSize when Modo: Ajustar)
                CosmicBackgroundLayer(
                    settings = previewSettings,
                    activeVisualStyle = editingStyle,
                    modifier = Modifier.fillMaxSize()
                )

                // 2. Optional "👁️ Ver guía de interfaz" Wireframe Overlay
                if (showUiWireframeGuide) {
                    StudioUiWireframeGuideOverlay(
                        style = editingStyle,
                        onExitGuide = { showUiWireframeGuide = false }
                    )
                }

                // 3. Top Floating Quick Bar (24.dp safe overscan margin + "v1.4.4 TV" title)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = overscanPad, vertical = if (isTv) overscanPad else 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassPanel(shape = RoundedCornerShape(50), extraOpacityBoost = 0.45f) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "🎨 Estudio Pro de Fondos • v1.4.4 TV",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "• Modo: ${if (liveTransform.fitMode == WallpaperFitMode.FIT) "Ajustar" else "Cubrir"} • Zoom ${String.format(Locale.US, "%.2fx", liveTransform.zoom)} • Velo ${(liveTransform.veilDarkness * 100).roundToInt()}%",
                                color = ZuekoCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudioFocusablePill(
                            label = if (showUiWireframeGuide) "👁️ Ocultar guía UI" else "👁️ Ver guía de interfaz",
                            selected = showUiWireframeGuide,
                            onClick = { showUiWireframeGuide = !showUiWireframeGuide }
                        )
                        StudioFocusablePill(
                            label = "Listo",
                            icon = Icons.Default.Close,
                            selected = true,
                            onClick = onDismiss
                        )
                    }
                }

                // 4. Lower Controls Panel — LazyColumn(heightIn(max = 240.dp)) + LazyRow with focusable() & BringIntoViewRequester
                if (!showUiWireframeGuide) {
                    GlassPanel(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(start = overscanPad, end = overscanPad, bottom = if (isTv) overscanPad else 14.dp),
                        shape = RoundedCornerShape(24.dp),
                        extraOpacityBoost = 0.62f
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            // Row 1: Modo: Ajustar (ContentScale.Fit) / Modo: Cubrir + Zoom + Posición
                            item(key = "row_fit_zoom_pos") {
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusGroup(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    contentPadding = PaddingValues(horizontal = 2.dp)
                                ) {
                                    item(key = "fit_mode_ajustar") {
                                        StudioFocusablePill(
                                            label = "Modo: Ajustar",
                                            selected = liveTransform.fitMode == WallpaperFitMode.FIT,
                                            modifier = Modifier.focusRequester(initialFocusRequester),
                                            onClick = {
                                                commitTransform(liveTransform.copy(fitMode = WallpaperFitMode.FIT))
                                            }
                                        )
                                    }
                                    item(key = "fit_mode_cubrir") {
                                        StudioFocusablePill(
                                            label = "Modo: Cubrir",
                                            selected = liveTransform.fitMode == WallpaperFitMode.COVER,
                                            onClick = {
                                                commitTransform(liveTransform.copy(fitMode = WallpaperFitMode.COVER))
                                            }
                                        )
                                    }
                                    item(key = "zoom_minus") {
                                        StudioFocusablePill(
                                            label = "Zoom -",
                                            onClick = { commitTransform(liveTransform.nudgeZoom(-0.1f)) }
                                        )
                                    }
                                    item(key = "zoom_plus") {
                                        StudioFocusablePill(
                                            label = "Zoom + (${String.format(Locale.US, "%.1fx", liveTransform.zoom)})",
                                            selected = liveTransform.zoom != 1.0f,
                                            onClick = { commitTransform(liveTransform.nudgeZoom(+0.1f)) }
                                        )
                                    }
                                    item(key = "pos_left") {
                                        StudioFocusablePill(
                                            label = "← Izq",
                                            onClick = { commitTransform(liveTransform.nudgeOffset(-0.08f, 0f)) }
                                        )
                                    }
                                    item(key = "pos_right") {
                                        StudioFocusablePill(
                                            label = "Der →",
                                            onClick = { commitTransform(liveTransform.nudgeOffset(+0.08f, 0f)) }
                                        )
                                    }
                                    item(key = "pos_up") {
                                        StudioFocusablePill(
                                            label = "↑ Arriba",
                                            onClick = { commitTransform(liveTransform.nudgeOffset(0f, -0.08f)) }
                                        )
                                    }
                                    item(key = "pos_down") {
                                        StudioFocusablePill(
                                            label = "↓ Abajo",
                                            onClick = { commitTransform(liveTransform.nudgeOffset(0f, +0.08f)) }
                                        )
                                    }
                                }
                            }

                            // Row 2: Rotar, Voltear, Velo (0%–85%), Viñeta y Restablecer
                            item(key = "row_rot_flip_veil") {
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusGroup(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    contentPadding = PaddingValues(horizontal = 2.dp)
                                ) {
                                    item(key = "rot_90") {
                                        StudioFocusablePill(
                                            label = "⟳ Rotar 90°",
                                            selected = liveTransform.rotationDegrees != 0f,
                                            onClick = { commitTransform(liveTransform.rotate90()) }
                                        )
                                    }
                                    item(key = "rot_m5") {
                                        StudioFocusablePill(
                                            label = "-5°",
                                            onClick = { commitTransform(liveTransform.nudgeRotation(-5f)) }
                                        )
                                    }
                                    item(key = "rot_p5") {
                                        StudioFocusablePill(
                                            label = "+5° (${liveTransform.rotationDegrees.roundToInt()}°)",
                                            onClick = { commitTransform(liveTransform.nudgeRotation(+5f)) }
                                        )
                                    }
                                    item(key = "flip_h") {
                                        StudioFocusablePill(
                                            label = "⇄ Voltear H",
                                            selected = liveTransform.flipHorizontal,
                                            onClick = {
                                                commitTransform(liveTransform.copy(flipHorizontal = !liveTransform.flipHorizontal))
                                            }
                                        )
                                    }
                                    item(key = "flip_v") {
                                        StudioFocusablePill(
                                            label = "⇅ Voltear V",
                                            selected = liveTransform.flipVertical,
                                            onClick = {
                                                commitTransform(liveTransform.copy(flipVertical = !liveTransform.flipVertical))
                                            }
                                        )
                                    }
                                    item(key = "veil_zero") {
                                        val isFullBright = liveTransform.veilDarkness <= 0.001f && !liveTransform.sideVignette
                                        StudioFocusablePill(
                                            label = "☀️ Velo 0%",
                                            selected = isFullBright,
                                            onClick = {
                                                commitTransform(liveTransform.copy(veilDarkness = 0.0f, sideVignette = false))
                                            }
                                        )
                                    }
                                    item(key = "veil_minus") {
                                        StudioFocusablePill(
                                            label = "Velo -",
                                            onClick = {
                                                commitTransform(liveTransform.copy(veilDarkness = liveTransform.veilDarkness - 0.05f))
                                            }
                                        )
                                    }
                                    item(key = "veil_plus") {
                                        StudioFocusablePill(
                                            label = "Velo + (${(liveTransform.veilDarkness * 100).roundToInt()}%)",
                                            onClick = {
                                                commitTransform(liveTransform.copy(veilDarkness = liveTransform.veilDarkness + 0.05f))
                                            }
                                        )
                                    }
                                    item(key = "vignette_toggle") {
                                        StudioFocusablePill(
                                            label = if (liveTransform.sideVignette) "Viñeta: Sí" else "Viñeta: No",
                                            selected = liveTransform.sideVignette,
                                            onClick = {
                                                commitTransform(liveTransform.copy(sideVignette = !liveTransform.sideVignette))
                                            }
                                        )
                                    }
                                    item(key = "reset_transform") {
                                        StudioFocusablePill(
                                            label = "Restablecer",
                                            icon = Icons.Default.Refresh,
                                            onClick = {
                                                val def = WallpaperTransformConfig()
                                                liveTransform = def
                                                onResetTransform(scopeKey)
                                            }
                                        )
                                    }
                                }
                            }

                            // Row 3: Fuente de Fondo (Foto propia / Puente QR 25 MB / Galería WebP / Fondo Espacial)
                            item(key = "row_sources") {
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusGroup(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    contentPadding = PaddingValues(horizontal = 2.dp)
                                ) {
                                    item(key = "src_qr_upload") {
                                        StudioFocusablePill(
                                            label = "📱 Subir por Puente QR (Original 25 MB)",
                                            selected = settings.presetWallpaper == PresetWallpaper.CUSTOM_IMAGE &&
                                                settings.customWallpaperPath.isNotBlank(),
                                            onClick = onOpenQrUpload
                                        )
                                    }
                                    item(key = "src_custom_gallery") {
                                        StudioFocusablePill(
                                            label = "📸 Elegir Imagen Propia (Original)",
                                            selected = !settings.useGlobalFixedWallpaper &&
                                                currentStyleBinding.sourceKind == StyleWallpaperSourceKind.CUSTOM_IMAGE,
                                            onClick = {
                                                onPickCustomGalleryImage(if (settings.useGlobalFixedWallpaper) null else editingStyle)
                                            }
                                        )
                                    }
                                    if (settings.customWallpaperPath.isNotBlank()) {
                                        item(key = "src_last_custom") {
                                            StudioFocusablePill(
                                                label = "📌 Fijar mi foto subida en toda la TV",
                                                selected = settings.useGlobalFixedWallpaper &&
                                                    settings.presetWallpaper == PresetWallpaper.CUSTOM_IMAGE,
                                                onClick = { onSetUseGlobalFixed(true) }
                                            )
                                        }
                                    }
                                    item(key = "src_bundled_webp") {
                                        StudioFocusablePill(
                                            label = "🖼️ Galería WebP (45)",
                                            selected = showBundledPicker ||
                                                (!settings.useGlobalFixedWallpaper && currentStyleBinding.sourceKind == StyleWallpaperSourceKind.BUNDLED_WEBP),
                                            onClick = { showBundledPicker = !showBundledPicker }
                                        )
                                    }
                                    if (!settings.useGlobalFixedWallpaper) {
                                        item(key = "src_default") {
                                            StudioFocusablePill(
                                                label = "✨ ${editingStyle.defaultAtmosphereDesc}",
                                                selected = StyleWallpaperBinding.decodeMap(settings.perStyleWallpaperBindingsJson)[editingStyle]?.sourceKind ==
                                                    StyleWallpaperSourceKind.STYLE_DEFAULT,
                                                onClick = {
                                                    onSaveStyleBinding(
                                                        editingStyle,
                                                        currentStyleBinding.copy(sourceKind = StyleWallpaperSourceKind.STYLE_DEFAULT)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Row 4: Selector de Estilo vs Fondo Fijo Global
                            item(key = "row_styles") {
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusGroup(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    contentPadding = PaddingValues(horizontal = 2.dp)
                                ) {
                                    item(key = "toggle_global_fixed") {
                                        StudioFocusablePill(
                                            label = if (settings.useGlobalFixedWallpaper) "🔒 Fondo Fijo Toda la TV ✓" else "🔒 Usar Fondo Fijo Global",
                                            selected = settings.useGlobalFixedWallpaper,
                                            onClick = { onSetUseGlobalFixed(!settings.useGlobalFixedWallpaper) }
                                        )
                                    }
                                    items(WallpaperVisualStyle.entries, key = { "style_${it.name}" }) { st ->
                                        StudioFocusablePill(
                                            label = st.label,
                                            selected = !settings.useGlobalFixedWallpaper && editingStyle == st,
                                            onClick = {
                                                if (settings.useGlobalFixedWallpaper) onSetUseGlobalFixed(false)
                                                editingStyle = st
                                            }
                                        )
                                    }
                                }
                            }

                            // Optional Row 5: Bundled WebP Picker Row
                            if (showBundledPicker) {
                                item(key = "row_bundled_picker") {
                                    LazyRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusGroup(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                                    ) {
                                        items(BundledWallpaper.entries, key = { "wp_${it.name}" }) { wp ->
                                            val isChosen = if (settings.useGlobalFixedWallpaper) {
                                                settings.bundledWallpaper == wp && settings.presetWallpaper == PresetWallpaper.BUNDLED_IMAGE
                                            } else {
                                                currentStyleBinding.sourceKind == StyleWallpaperSourceKind.BUNDLED_WEBP &&
                                                    currentStyleBinding.bundledWallpaperName == wp.name
                                            }
                                            val wpBringIntoView = remember { BringIntoViewRequester() }
                                            val wpScope = rememberCoroutineScope()
                                            GlassFocusableCard(
                                                onClick = {
                                                    if (settings.useGlobalFixedWallpaper) {
                                                        onSelectGlobalBundled(wp)
                                                    } else {
                                                        onSaveStyleBinding(
                                                            editingStyle,
                                                            currentStyleBinding.copy(
                                                                sourceKind = StyleWallpaperSourceKind.BUNDLED_WEBP,
                                                                bundledWallpaperName = wp.name
                                                            )
                                                        )
                                                    }
                                                },
                                                selected = isChosen,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .size(width = 112.dp, height = 64.dp)
                                                    .bringIntoViewRequester(wpBringIntoView)
                                                    .onFocusChanged { st ->
                                                        if (st.isFocused || st.hasFocus) {
                                                            wpScope.launch { runCatching { wpBringIntoView.bringIntoView() } }
                                                        }
                                                    }
                                            ) {
                                                val thumbReq = remember(wp.resId, isTv) {
                                                    ImageRequest.Builder(context)
                                                        .data(wp.resId)
                                                        .size(240, 135)
                                                        .allowHardware(!isTv)
                                                        .build()
                                                }
                                                Box(modifier = Modifier.fillMaxSize()) {
                                                    AsyncImage(
                                                        model = thumbReq,
                                                        contentDescription = wp.label,
                                                        contentScale = ContentScale.Crop,
                                                        alpha = 1.0f,
                                                        colorFilter = null,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Text(
                                                        text = wp.label,
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .fillMaxWidth()
                                                            .background(Color.Black.copy(alpha = 0.6f))
                                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (!isTv) {
                                item(key = "row_mobile_slider") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Velo (0% = brillo 100%):", color = ZuekoTextSecondary, fontSize = 12.sp)
                                        Slider(
                                            value = liveTransform.veilDarkness,
                                            onValueChange = { v -> commitTransform(liveTransform.copy(veilDarkness = v)) },
                                            valueRange = WallpaperTransformConfig.MIN_VEIL..WallpaperTransformConfig.MAX_VEIL,
                                            colors = SliderDefaults.colors(thumbColor = ZuekoCyan, activeTrackColor = ZuekoSky),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "💡 Pellizca o arrastra el fondo con 2 dedos",
                                            color = ZuekoAmber,
                                            fontSize = 11.sp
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

@Composable
private fun StudioUiWireframeGuideOverlay(
    style: WallpaperVisualStyle,
    onExitGuide: () -> Unit
) {
    val guideBorder = ZuekoCyan.copy(alpha = 0.45f)
    val guideFill = Color(0x380B1022)

    Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        // Left Side Rail Wireframe
        Box(
            modifier = Modifier
                .padding(top = 54.dp)
                .width(72.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .background(guideFill)
                .border(1.dp, guideBorder, RoundedCornerShape(20.dp))
        )

        // Main Content Wireframe depending on active style
        Column(
            modifier = Modifier
                .padding(start = 90.dp, top = 58.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero / Orbit Guide
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (style == WallpaperVisualStyle.M3U_NEON_SPHERES) 68.dp else 185.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(guideFill)
                    .border(1.dp, guideBorder, RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when (style) {
                        WallpaperVisualStyle.ORBIT_INFINITE -> "🪐 Área de Carrusel Orbital 3D Infinito"
                        WallpaperVisualStyle.FLUID_WAVES_SATURN -> "🎬 Área de Hero Dinámico + Órbita"
                        WallpaperVisualStyle.M3U_NEON_SPHERES -> "🇨🇴 🌎 ⭐ Barra de Filtros 1-Toque TV en Vivo"
                    },
                    color = Color.White.copy(alpha = 0.72f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            // 3 Rows of Cards / Spheres Wireframe
            repeat(2) { rowIdx ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    repeat(4) {
                        val shape = if (style == WallpaperVisualStyle.M3U_NEON_SPHERES) CircleShape else RoundedCornerShape(20.dp)
                        Box(
                            modifier = Modifier
                                .then(
                                    if (style == WallpaperVisualStyle.M3U_NEON_SPHERES) Modifier.size(110.dp)
                                    else Modifier.weight(1f).height(105.dp)
                                )
                                .clip(shape)
                                .background(guideFill)
                                .border(1.dp, ZuekoViolet.copy(alpha = 0.45f), shape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (style == WallpaperVisualStyle.M3U_NEON_SPHERES) "Esfera ${rowIdx + 1}" else "Onda ${rowIdx + 1}",
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
