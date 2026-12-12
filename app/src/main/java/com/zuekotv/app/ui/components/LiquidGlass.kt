package com.zuekotv.app.ui.components

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.zuekotv.app.data.model.BundledWallpaper
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.ui.theme.LocalDynamicAccentColor
import com.zuekotv.app.ui.theme.LocalEnableRealBlur
import com.zuekotv.app.ui.theme.LocalGlassOpacity
import com.zuekotv.app.ui.theme.ZuekoCyberGlass
import com.zuekotv.app.ui.theme.ZuekoCyberGlassElevated
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoSpaceDark
import com.zuekotv.app.ui.theme.ZuekoTextPrimary
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.File

private data class BackgroundVisualSpec(
    val preset: PresetWallpaper,
    val bundled: BundledWallpaper,
    val customPath: String,
    val customTimestamp: Long
)

/**
 * Renders the customizable background sharp by default (0% blur) with smooth 800ms Crossfade transitions:
 * - Animated cosmic presets (Nebulosa Espacial, Abismo Cuántico, Aurora Violeta, Negro Puro OLED)
 * - 30 Bundled WebP wallpapers (res/drawable-nodpi/)
 * - Custom gallery / QR uploaded wallpapers
 */
@Composable
fun CosmicBackgroundLayer(
    settings: AppSettingsState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blurFraction = settings.backgroundBlur.coerceIn(0f, 1f)

    val customBlurFile = remember(settings.customBlurredPath, settings.wallpaperTimestamp) {
        settings.customBlurredPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    val bundledBlurFile = remember(settings.bundledBlurredPath, settings.wallpaperTimestamp) {
        settings.bundledBlurredPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }

    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    val android12BlurMod = if (!isTv && blurFraction > 0.01f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur((blurFraction * 26f).dp)
    } else {
        Modifier
    }

    val isAnimatedPreset = settings.presetWallpaper == PresetWallpaper.COSMIC_NEBULA ||
        settings.presetWallpaper == PresetWallpaper.QUANTUM_ABYSS ||
        settings.presetWallpaper == PresetWallpaper.AURORA_VIOLET

    val drift = if (isAnimatedPreset && !isTv) {
        val infinite = rememberInfiniteTransition(label = "cosmic_drift")
        val anim by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "drift_phase"
        )
        anim
    } else {
        0f
    }

    val targetSpec = remember(
        settings.presetWallpaper,
        settings.bundledWallpaper,
        settings.customWallpaperPath,
        settings.wallpaperTimestamp
    ) {
        BackgroundVisualSpec(
            preset = settings.presetWallpaper,
            bundled = settings.bundledWallpaper,
            customPath = settings.customWallpaperPath,
            customTimestamp = if (settings.presetWallpaper == PresetWallpaper.CUSTOM_IMAGE) settings.wallpaperTimestamp else 0L
        )
    }

    Box(modifier = modifier.fillMaxSize().background(ZuekoSpaceDark)) {
        val renderBackgroundSpec: @Composable (BackgroundVisualSpec) -> Unit = { spec ->
            val sharpFile = remember(spec.customPath, spec.customTimestamp) {
                spec.customPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    spec.preset == PresetWallpaper.BUNDLED_IMAGE -> {
                        val bundled = spec.bundled
                        val bundledReq = remember(bundled.resId, isTv) {
                            ImageRequest.Builder(context)
                                .data(bundled.resId)
                                .size(if (isTv) 1280 else 1920, if (isTv) 720 else 1080)
                                .precision(coil.size.Precision.INEXACT)
                                .bitmapConfig(Bitmap.Config.RGB_565)
                                .allowRgb565(true)
                                .allowHardware(true)
                                .memoryCacheKey("wp_bundled_${bundled.name}_${if (isTv) "tv" else "mob"}")
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = bundledReq,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        if (!isTv && blurFraction > 0.01f && Build.VERSION.SDK_INT < Build.VERSION_CODES.S && bundledBlurFile != null) {
                            val bBlurReq = remember(bundledBlurFile.absolutePath, bundled.name) {
                                ImageRequest.Builder(context)
                                    .data(bundledBlurFile)
                                    .bitmapConfig(Bitmap.Config.RGB_565)
                                    .memoryCacheKey("wp_bundled_blur_${bundled.name}")
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = bBlurReq,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alpha = blurFraction,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    spec.preset == PresetWallpaper.CUSTOM_IMAGE && sharpFile != null -> {
                        val cacheStamp = remember(sharpFile.absolutePath, spec.customTimestamp) {
                            sharpFile.lastModified().takeIf { it > 0L } ?: spec.customTimestamp
                        }
                        val sharpReq = remember(sharpFile.absolutePath, cacheStamp, isTv) {
                            ImageRequest.Builder(context)
                                .data(sharpFile)
                                .size(if (isTv) 1280 else 1920, if (isTv) 720 else 1080)
                                .precision(coil.size.Precision.INEXACT)
                                .bitmapConfig(Bitmap.Config.RGB_565)
                                .allowRgb565(true)
                                .allowHardware(true)
                                .memoryCacheKey("wp_sharp_${cacheStamp}")
                                .diskCacheKey("wp_sharp_${cacheStamp}")
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = sharpReq,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        if (!isTv && blurFraction > 0.01f && Build.VERSION.SDK_INT < Build.VERSION_CODES.S && customBlurFile != null) {
                            val blurReq = remember(customBlurFile.absolutePath, spec.customTimestamp) {
                                ImageRequest.Builder(context)
                                    .data(customBlurFile)
                                    .bitmapConfig(Bitmap.Config.RGB_565)
                                    .memoryCacheKey("wp_blur_${spec.customTimestamp}")
                                    .diskCacheKey("wp_blur_${spec.customTimestamp}")
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = blurReq,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alpha = blurFraction,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    isTv -> {
                        // Ultralight Single-Pass Static Spatial Gradient on Android TV (0 bitmap RAM, 0 GPU radial overdraw)
                        val tvStaticBrush = remember(spec.preset) {
                            when (spec.preset) {
                                PresetWallpaper.PURE_OLED -> Brush.verticalGradient(
                                    listOf(Color(0xFF010206), Color(0xFF010206))
                                )
                                PresetWallpaper.QUANTUM_ABYSS -> Brush.linearGradient(
                                    listOf(Color(0xFF040611), Color(0xFF0A1730), Color(0xFF060916))
                                )
                                PresetWallpaper.AURORA_VIOLET -> Brush.linearGradient(
                                    listOf(Color(0xFF080517), Color(0xFF1A0D35), Color(0xFF071124))
                                )
                                else -> Brush.linearGradient(
                                    listOf(Color(0xFF050712), Color(0xFF0A1128), Color(0xFF130926))
                                )
                            }
                        }
                        Box(modifier = Modifier.fillMaxSize().background(tvStaticBrush))
                    }

                    else -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val shiftX = (drift - 0.5f) * size.width * 0.08f
                            val shiftY = (drift - 0.5f) * size.height * 0.08f
                            when (spec.preset) {
                                PresetWallpaper.PURE_OLED -> {
                                    drawRect(Color(0xFF010206))
                                }
                                PresetWallpaper.QUANTUM_ABYSS -> {
                                    drawRect(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF040611), Color(0xFF0A1730), Color(0xFF060916)),
                                            start = Offset.Zero,
                                            end = Offset(size.width, size.height)
                                        )
                                    )
                                    val c = Offset(size.width * 0.80f + shiftX, size.height * 0.24f - shiftY)
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color(0x4538BDF8), Color.Transparent),
                                            center = c,
                                            radius = size.minDimension * 0.62f
                                        ),
                                        center = c,
                                        radius = size.minDimension * 0.62f
                                    )
                                }
                                PresetWallpaper.AURORA_VIOLET -> {
                                    drawRect(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF080517), Color(0xFF1A0D35), Color(0xFF071124)),
                                            start = Offset.Zero,
                                            end = Offset(size.width, size.height)
                                        )
                                    )
                                    val c = Offset(size.width * 0.26f - shiftX, size.height * 0.26f + shiftY)
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color(0x52A855F7), Color.Transparent),
                                            center = c,
                                            radius = size.minDimension * 0.66f
                                        ),
                                        center = c,
                                        radius = size.minDimension * 0.66f
                                    )
                                }
                                else -> {
                                    drawRect(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF050712), Color(0xFF0A1128), Color(0xFF130926)),
                                            start = Offset.Zero,
                                            end = Offset(size.width, size.height)
                                        )
                                    )
                                    val c1 = Offset(size.width * 0.18f + shiftX, size.height * 0.22f + shiftY)
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color(0x3D38BDF8), Color.Transparent),
                                            center = c1,
                                            radius = size.minDimension * 0.56f
                                        ),
                                        center = c1,
                                        radius = size.minDimension * 0.56f
                                    )
                                    val c2 = Offset(size.width * 0.84f - shiftX, size.height * 0.76f - shiftY)
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color(0x42A855F7), Color.Transparent),
                                            center = c2,
                                            radius = size.minDimension * 0.60f
                                        ),
                                        center = c2,
                                        radius = size.minDimension * 0.60f
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize().then(android12BlurMod)) {
            if (isTv) {
                renderBackgroundSpec(targetSpec)
            } else {
                Crossfade(
                    targetState = targetSpec,
                    animationSpec = tween(durationMillis = 1200),
                    label = "wallpaper_crossfade"
                ) { spec ->
                    renderBackgroundSpec(spec)
                }
            }
        }

        // User-controlled dark scrim for crystal-clear TV readability (skipped if preset is already static dark gradient on TV with low dim)
        if (!isTv || targetSpec.preset == PresetWallpaper.BUNDLED_IMAGE || targetSpec.preset == PresetWallpaper.CUSTOM_IMAGE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF060812).copy(alpha = settings.backgroundDim))
            )
        }
    }
}

/**
 * Cyber-Orbital Liquid Glass container:
 * Lightweight `Color(0xCC0A0D18)` dark translucent panel with `1.dp` `#A855F7`/`#38BDF8` border
 * (zero heavy GPU shadows on Android TV for locked 60 FPS).
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    borderAlpha: Float = 0.36f,
    extraOpacityBoost: Float = 0.0f,
    content: @Composable BoxScope.() -> Unit
) {
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    val baseOpacity = if (isTv) {
        (0.80f + extraOpacityBoost * 0.5f).coerceIn(0.76f, 0.96f)
    } else {
        (LocalGlassOpacity.current + 0.36f + extraOpacityBoost).coerceIn(0.42f, 0.94f)
    }
    val accent = LocalDynamicAccentColor.current

    val glassBrush = remember(baseOpacity, accent, isTv) {
        if (isTv) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xCC0A0D18).copy(alpha = baseOpacity),
                    ZuekoCyberGlass.copy(alpha = baseOpacity)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    lerp(ZuekoCyberGlassElevated, accent, 0.06f).copy(alpha = (baseOpacity + 0.06f).coerceAtMost(0.96f)),
                    ZuekoCyberGlass.copy(alpha = baseOpacity)
                )
            )
        }
    }
    val borderBrush = remember(borderAlpha, accent) {
        Brush.linearGradient(
            colors = listOf(
                ZuekoViolet.copy(alpha = borderAlpha * 0.95f),
                ZuekoSky.copy(alpha = borderAlpha * 0.95f),
                accent.copy(alpha = borderAlpha * 0.65f)
            )
        )
    }

    val shadowMod = if (isTv) Modifier else Modifier.shadow(elevation = 8.dp, shape = shape, clip = false)

    Box(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .background(glassBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

/**
 * Interactive Cyber-Orbital Liquid Glass card supporting Mobile Touch + Android TV D-Pad Focus
 * with Neon Violet (`#A855F7`) + Sky Blue (`#38BDF8`) orbital focus ring & zero heavy GPU shadow on TV.
 */
@Composable
fun GlassFocusableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    selected: Boolean = false,
    focusScale: Float = 1.04f,
    onFocused: (() -> Unit)? = null,
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    var isFocused by remember { mutableStateOf(false) }
    val scaleMod = if (isTv) {
        Modifier
    } else {
        val scale by animateFloatAsState(
            targetValue = if (isFocused) focusScale else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "orbital_focus_scale"
        )
        Modifier.scale(scale)
    }
    val baseOpacity = if (isTv) 0.80f else (LocalGlassOpacity.current + 0.36f).coerceIn(0.42f, 0.90f)
    val accent = LocalDynamicAccentColor.current
    val latestOnFocused by rememberUpdatedState(onFocused)

    val bgBrush = remember(isFocused, selected, baseOpacity, accent) {
        when {
            isFocused -> Brush.linearGradient(
                listOf(
                    lerp(ZuekoCyberGlassElevated, ZuekoSky, 0.24f).copy(alpha = 0.95f),
                    lerp(ZuekoCyberGlass, ZuekoViolet, 0.28f).copy(alpha = 0.94f)
                )
            )
            selected -> Brush.linearGradient(
                listOf(
                    ZuekoViolet.copy(alpha = 0.30f),
                    ZuekoSky.copy(alpha = 0.26f)
                )
            )
            else -> Brush.linearGradient(
                listOf(
                    ZuekoCyberGlassElevated.copy(alpha = (baseOpacity + 0.05f).coerceAtMost(0.92f)),
                    Color(0xCC0A0D18).copy(alpha = baseOpacity)
                )
            )
        }
    }

    val borderWidth: Dp = when {
        isFocused -> 2.8.dp
        selected -> 1.8.dp
        else -> 1.dp
    }
    val borderBrush = remember(isFocused, selected, accent) {
        when {
            isFocused -> Brush.linearGradient(listOf(ZuekoSky, Color.White, ZuekoViolet, ZuekoSky))
            selected -> Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.95f), ZuekoSky.copy(alpha = 0.95f)))
            else -> Brush.linearGradient(
                listOf(
                    ZuekoViolet.copy(alpha = 0.30f),
                    ZuekoSky.copy(alpha = 0.26f),
                    Color.White.copy(alpha = 0.10f)
                )
            )
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val shadowMod = if (isTv) {
        Modifier
    } else {
        Modifier.shadow(
            elevation = if (isFocused) 16.dp else 5.dp,
            shape = shape,
            clip = false,
            ambientColor = if (isFocused) ZuekoViolet else Color.Black,
            spotColor = if (isFocused) ZuekoSky else Color.Black
        )
    }

    Box(
        modifier = modifier
            .zIndex(if (isFocused) 1f else 0f)
            .then(scaleMod)
            .then(shadowMod)
            .clip(shape)
            .background(bgBrush)
            .onFocusChanged { state ->
                val nowFocused = state.isFocused
                if (nowFocused && !isFocused) {
                    latestOnFocused?.invoke()
                }
                isFocused = nowFocused
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        content(isFocused)
        if (isFocused) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(width = 3.6.dp, color = ZuekoCyberGlass.copy(alpha = 0.55f), shape = shape)
                    .border(width = borderWidth, brush = borderBrush, shape = shape)
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(width = borderWidth, brush = borderBrush, shape = shape)
            )
        }
    }
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Boolean = false,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
) {
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    var isFocused by remember { mutableStateOf(false) }
    val scaleMod = if (isTv) {
        Modifier
    } else {
        val scale by animateFloatAsState(
            targetValue = if (isFocused && enabled) 1.04f else 1f,
            animationSpec = tween(110),
            label = "btn_scale"
        )
        Modifier.scale(scale)
    }
    val shape = RoundedCornerShape(14.dp)
    val baseOpacity = if (isTv) 0.82f else (LocalGlassOpacity.current + 0.42f).coerceIn(0.48f, 0.92f)
    val dynAccent = LocalDynamicAccentColor.current

    val bgBrush = when {
        !enabled -> Brush.linearGradient(listOf(Color(0x440A0D18), Color(0x440A0D18)))
        isFocused -> Brush.linearGradient(listOf(ZuekoSky.copy(alpha = 0.95f), ZuekoViolet.copy(alpha = 0.95f)))
        accent -> Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.86f), ZuekoSky.copy(alpha = 0.84f)))
        else -> Brush.linearGradient(
            listOf(
                ZuekoCyberGlassElevated.copy(alpha = baseOpacity),
                Color(0xCC0A0D18).copy(alpha = baseOpacity)
            )
        )
    }

    val borderStroke = when {
        isFocused -> BorderStroke(2.6.dp, Brush.linearGradient(listOf(Color.White, ZuekoSky, ZuekoViolet, Color.White)))
        accent -> BorderStroke(1.2.dp, Brush.linearGradient(listOf(ZuekoSky.copy(alpha = 0.85f), ZuekoViolet.copy(alpha = 0.85f))))
        else -> BorderStroke(1.dp, Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.34f), ZuekoSky.copy(alpha = 0.34f))))
    }

    val shadowMod = if (isTv) {
        Modifier
    } else {
        Modifier.shadow(
            elevation = if (isFocused) 14.dp else 4.dp,
            shape = shape,
            clip = false,
            ambientColor = if (isFocused) ZuekoViolet else Color.Black,
            spotColor = if (isFocused) dynAccent else Color.Black
        )
    }

    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = shape,
        color = Color.Transparent,
        border = borderStroke,
        modifier = modifier
            .zIndex(if (isFocused && enabled) 1f else 0f)
            .then(scaleMod)
            .then(shadowMod)
            .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
    ) {
        Row(
            modifier = Modifier
                .background(bgBrush)
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) ZuekoTextPrimary else ZuekoTextSecondary.copy(alpha = 0.5f),
                    modifier = Modifier.size(if (isTv) 16.dp else 18.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = if (enabled) ZuekoTextPrimary else ZuekoTextSecondary.copy(alpha = 0.5f),
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = if (isTv) 12.5.sp else 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact Cyber-Orbital icon button with neon ring border on D-Pad focus.
 */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    tint: Color = Color.White,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 36.dp,
    iconSize: Dp = 18.dp
) {
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    var isFocused by remember { mutableStateOf(false) }
    val scaleMod = if (isTv) {
        Modifier
    } else {
        val scale by animateFloatAsState(
            targetValue = if (isFocused) 1.12f else 1f,
            animationSpec = tween(130),
            label = "icon_btn_scale"
        )
        Modifier.scale(scale)
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .zIndex(if (isFocused) 1f else 0f)
            .size(buttonSize)
            .then(scaleMod)
            .clip(CircleShape)
            .background(
                if (isFocused) {
                    Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.45f), ZuekoSky.copy(alpha = 0.45f)))
                } else {
                    Brush.linearGradient(listOf(ZuekoCyberGlassElevated.copy(alpha = 0.72f), ZuekoCyberGlass.copy(alpha = 0.72f)))
                }
            )
            .border(
                width = if (isFocused) 2.4.dp else 1.dp,
                brush = if (isFocused) {
                    Brush.linearGradient(listOf(ZuekoSky, Color.White, ZuekoViolet))
                } else {
                    Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.35f), ZuekoSky.copy(alpha = 0.35f)))
                },
                shape = CircleShape
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isFocused) Color.White else tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlassFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingTextBadge: String? = null
) {
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    GlassFocusableCard(
        onClick = onClick,
        selected = selected,
        shape = RoundedCornerShape(50),
        focusScale = 1.06f,
        modifier = modifier
    ) { isFocused ->
        Row(
            modifier = Modifier.padding(
                horizontal = if (isTv) 11.dp else 14.dp,
                vertical = if (isTv) 4.dp else 7.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingTextBadge != null) {
                Text(
                    text = leadingTextBadge,
                    fontSize = if (isTv) 11.sp else 12.sp,
                    color = ZuekoSky,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = label,
                fontSize = if (isTv) 11.5.sp else 13.sp,
                fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium,
                color = if (selected || isFocused) Color.White else ZuekoTextSecondary,
                maxLines = 1
            )
        }
    }
}

/**
 * D-Pad & Touch friendly Slider card for Google TV / Android TV and Mobile.
 */
@Composable
fun GlassTvSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    stepsCount: Int = 25,
    formatValue: ((Float) -> String)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    var localValue by remember { mutableFloatStateOf(value.coerceIn(valueRange.start, valueRange.endInclusive)) }
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val dynAccent = LocalDynamicAccentColor.current

    LaunchedEffect(value) {
        val clamped = value.coerceIn(valueRange.start, valueRange.endInclusive)
        if (kotlin.math.abs(localValue - clamped) > 0.0005f) {
            localValue = clamped
        }
    }

    val shape = RoundedCornerShape(14.dp)
    val stepDelta = (valueRange.endInclusive - valueRange.start) / stepsCount.coerceAtLeast(5).toFloat()
    val displayText = formatValue?.invoke(localValue) ?: valueText

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (isFocused) lerp(ZuekoCyberGlassElevated, ZuekoViolet, 0.24f).copy(alpha = 0.82f)
                else ZuekoCyberGlass.copy(alpha = 0.65f)
            )
            .border(
                width = if (isFocused) 2.8.dp else 1.dp,
                brush = if (isFocused) {
                    Brush.linearGradient(listOf(ZuekoSky, Color.White, ZuekoViolet))
                } else {
                    Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.25f), ZuekoSky.copy(alpha = 0.25f)))
                },
                shape = shape
            )
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { ev ->
                when (ev.key) {
                    Key.DirectionLeft, Key.Minus -> {
                        if (ev.type == KeyEventType.KeyDown) {
                            val next = (localValue - stepDelta).coerceIn(valueRange.start, valueRange.endInclusive)
                            localValue = next
                            latestOnValueChange(next)
                        }
                        true
                    }
                    Key.DirectionRight, Key.Plus, Key.Equals -> {
                        if (ev.type == KeyEventType.KeyDown) {
                            val next = (localValue + stepDelta).coerceIn(valueRange.start, valueRange.endInclusive)
                            localValue = next
                            latestOnValueChange(next)
                        }
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    color = Color.White,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp
                )
                Text(
                    text = if (isFocused) "◀ $displayText ▶" else displayText,
                    color = if (isFocused) ZuekoSky else dynAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Slider(
                value = localValue.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = { next ->
                    localValue = next
                    latestOnValueChange(next)
                },
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = if (isFocused) Color.White else ZuekoSky,
                    activeTrackColor = if (isFocused) ZuekoViolet else ZuekoSky,
                    inactiveTrackColor = Color.White.copy(alpha = 0.20f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusProperties { canFocus = false }
            )
        }
    }
}

const val TV_TURBO_THUMB_MAX_WIDTH_PX = 180
const val TV_TURBO_THUMB_MAX_HEIGHT_PX = 270

fun resolveOptimalArtworkDimensions(
    isTvDevice: Boolean,
    requestedWidthPx: Int,
    requestedHeightPx: Int,
    isHeroBackdrop: Boolean = false
): Pair<Int, Int> {
    if (!isTvDevice) return requestedWidthPx to requestedHeightPx
    return if (isHeroBackdrop) {
        requestedWidthPx.coerceAtMost(480) to requestedHeightPx.coerceAtMost(270)
    } else {
        requestedWidthPx.coerceAtMost(TV_TURBO_THUMB_MAX_WIDTH_PX) to
            requestedHeightPx.coerceAtMost(TV_TURBO_THUMB_MAX_HEIGHT_PX)
    }
}

@Composable
fun MediaArtwork(
    imageUrl: String,
    title: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxWidthPx: Int = 300,
    maxHeightPx: Int = 450,
    isHeroBackdrop: Boolean = false
) {
    val context = LocalContext.current
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    val (targetW, targetH) = remember(isTv, maxWidthPx, maxHeightPx, isHeroBackdrop) {
        resolveOptimalArtworkDimensions(isTv, maxWidthPx, maxHeightPx, isHeroBackdrop)
    }
    val initials = remember(title) {
        title.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "TV" }
    }

    val useOpaqueRgb565 = contentScale == ContentScale.Crop
    val imageReq = remember(imageUrl, targetW, targetH, useOpaqueRgb565, isTv) {
        if (imageUrl.isNotBlank()) {
            ImageRequest.Builder(context)
                .data(imageUrl)
                .size(targetW, targetH)
                .precision(coil.size.Precision.INEXACT)
                .allowHardware(true)
                .allowRgb565(useOpaqueRgb565)
                .apply {
                    if (useOpaqueRgb565) {
                        bitmapConfig(Bitmap.Config.RGB_565)
                    }
                }
                .crossfade(false)
                .build()
        } else null
    }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(ZuekoCyberGlassElevated, Color(0xFF16102C))
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = ZuekoSky.copy(alpha = 0.70f),
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (isTv) 16.sp else 20.sp
        )
        if (imageReq != null) {
            AsyncImage(
                model = imageReq,
                contentDescription = title,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Applies Android 12+ RenderEffect hardware blur ONLY on mobile when an active modal is open (0 blur on Android TV for locked 60 FPS).
 */
@Composable
fun Modifier.optionalKeyPanelBlur(active: Boolean): Modifier {
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    val enabled = LocalEnableRealBlur.current
    return if (!isTv && active && enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(16.dp)
    } else {
        this
    }
}

@androidx.compose.runtime.Immutable
private data class IsolatedWallpaperSlice(
    val preset: PresetWallpaper,
    val bundled: BundledWallpaper,
    val bundledBlurredPath: String,
    val customWallpaperPath: String,
    val customBlurredPath: String,
    val wallpaperTimestamp: Long,
    val backgroundDim: Float,
    val backgroundBlur: Float
)

/**
 * Completely Isolated Dynamic Atmosphere Background Composable:
 * Collects ONLY wallpaper visual state via `distinctUntilChanged` in its own leaf scope so that
 * the 1-minute random wallpaper timer NEVER recomposes the Side Rail, TopStatusBar, grids, or D-Pad focus.
 */
@Composable
fun IsolatedAtmosphereBackground(
    settingsFlow: kotlinx.coroutines.flow.StateFlow<AppSettingsState>,
    modifier: Modifier = Modifier
) {
    val initial = remember(settingsFlow) {
        val s = settingsFlow.value
        IsolatedWallpaperSlice(
            preset = s.presetWallpaper,
            bundled = s.bundledWallpaper,
            bundledBlurredPath = s.bundledBlurredPath,
            customWallpaperPath = s.customWallpaperPath,
            customBlurredPath = s.customBlurredPath,
            wallpaperTimestamp = s.wallpaperTimestamp,
            backgroundDim = s.backgroundDim,
            backgroundBlur = s.backgroundBlur
        )
    }
    val sliceFlow = remember(settingsFlow) {
        settingsFlow.map { s ->
            IsolatedWallpaperSlice(
                preset = s.presetWallpaper,
                bundled = s.bundledWallpaper,
                bundledBlurredPath = s.bundledBlurredPath,
                customWallpaperPath = s.customWallpaperPath,
                customBlurredPath = s.customBlurredPath,
                wallpaperTimestamp = s.wallpaperTimestamp,
                backgroundDim = s.backgroundDim,
                backgroundBlur = s.backgroundBlur
            )
        }.distinctUntilChanged()
    }
    val slice by sliceFlow.collectAsStateWithLifecycle(initialValue = initial)
    val isolatedSettings = remember(slice) {
        AppSettingsState(
            isLoaded = true,
            presetWallpaper = slice.preset,
            bundledWallpaper = slice.bundled,
            bundledBlurredPath = slice.bundledBlurredPath,
            customWallpaperPath = slice.customWallpaperPath,
            customBlurredPath = slice.customBlurredPath,
            wallpaperTimestamp = slice.wallpaperTimestamp,
            backgroundDim = slice.backgroundDim,
            backgroundBlur = slice.backgroundBlur
        )
    }
    CosmicBackgroundLayer(settings = isolatedSettings, modifier = modifier)
}

/**
 * Rigid Exclusive Top Status Bar (`52.dp` fixed height at the top of `Column(Modifier.fillMaxSize())`):
 * - Left: Saturn Orb icon + 3D ZUEKO logo + current section label + direct Search / Zueko AI & Voice buttons.
 * - Right: Clean permanent Hora & Temperatura capsule (NEVER covered by any drawer, detail view, or animation).
 */
@Composable
fun TopStatusBar(
    sectionLabel: String,
    weatherInfo: com.zuekotv.app.data.model.WeatherInfo?,
    onOpenZuekoAiSearch: () -> Unit,
    onStartVoiceSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    var nowMs by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            val delayToNextMinute = (60_000L - (nowMs % 60_000L)).coerceIn(1_000L, 60_000L)
            kotlinx.coroutines.delay(delayToNextMinute)
        }
    }

    val is24Hour = android.text.format.DateFormat.is24HourFormat(context)
    val esLocale = remember { java.util.Locale("es", "ES") }

    val timeText = remember(nowMs / 60_000L, is24Hour) {
        val pattern = if (is24Hour) "HH:mm" else "h:mm a"
        java.text.SimpleDateFormat(pattern, esLocale).format(java.util.Date(nowMs))
    }

    val dateText = remember(nowMs / 60_000L) {
        val rawDay = java.text.SimpleDateFormat("EEE", esLocale).format(java.util.Date(nowMs))
            .replace(".", "")
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(esLocale) else it.toString() }
        val dayNum = java.text.SimpleDateFormat("d", esLocale).format(java.util.Date(nowMs))
        val rawMonth = java.text.SimpleDateFormat("MMM", esLocale).format(java.util.Date(nowMs))
            .replace(".", "")
            .trim()
            .lowercase(esLocale)
        "$rawDay, $dayNum $rawMonth"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(Color(0xE6070A14))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isTv) 18.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Saturn Icon + Logo + Current Section + Direct Search / Zueko AI Access
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Icon(
                    imageVector = ZuekoIcons.SaturnOrb,
                    contentDescription = "Saturno ZUEKO TV",
                    tint = ZuekoSky,
                    modifier = Modifier.size(22.dp)
                )

                Image(
                    painter = painterResource(id = com.zuekotv.app.R.drawable.zueko_logo),
                    contentDescription = "ZUEKO TV",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(28.dp)
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ZuekoViolet.copy(alpha = 0.22f))
                        .border(1.dp, ZuekoViolet.copy(alpha = 0.60f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = sectionLabel,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                GlassFocusableCard(
                    onClick = onOpenZuekoAiSearch,
                    shape = RoundedCornerShape(50),
                    focusScale = 1.04f
                ) { isFocused ->
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = ZuekoIcons.Sparkles,
                            contentDescription = "Buscar / Zueko AI",
                            tint = if (isFocused) Color.White else ZuekoSky,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isTv) "Buscar / Zueko AI" else "Zueko AI",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }

                GlassIconButton(
                    icon = ZuekoIcons.Microphone,
                    contentDescription = "Búsqueda por voz",
                    tint = ZuekoSky,
                    buttonSize = 32.dp,
                    iconSize = 16.dp,
                    onClick = onStartVoiceSearch
                )
            }

            Spacer(Modifier.width(8.dp))

            // Right: Permanent Clean Capsule of Live Time, Date & Temperature (NEVER occluded)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xDD0D1224))
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(listOf(ZuekoViolet.copy(alpha = 0.55f), ZuekoSky.copy(alpha = 0.65f))),
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = timeText,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "·",
                    color = ZuekoSky,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    text = dateText,
                    color = ZuekoTextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    softWrap = false
                )

                if (weatherInfo != null) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(14.dp)
                            .background(Color.White.copy(alpha = 0.22f))
                    )
                    val (wIcon, wTint) = when (weatherInfo.condition) {
                        com.zuekotv.app.data.model.WeatherConditionKind.SUN -> ZuekoIcons.WeatherSun to com.zuekotv.app.ui.theme.ZuekoAmber
                        com.zuekotv.app.data.model.WeatherConditionKind.NIGHT -> ZuekoIcons.WeatherNight to ZuekoViolet
                        com.zuekotv.app.data.model.WeatherConditionKind.CLOUD -> ZuekoIcons.WeatherCloud to ZuekoSky
                        com.zuekotv.app.data.model.WeatherConditionKind.RAIN -> ZuekoIcons.WeatherRain to com.zuekotv.app.ui.theme.ZuekoCyan
                        com.zuekotv.app.data.model.WeatherConditionKind.SNOW -> ZuekoIcons.WeatherSnow to Color.White
                    }
                    Icon(
                        imageVector = wIcon,
                        contentDescription = null,
                        tint = wTint,
                        modifier = Modifier.size(15.dp)
                    )
                    val tempCity = if (weatherInfo.city.isNotBlank() && isTv) {
                        "${weatherInfo.temperatureC}°C · ${weatherInfo.city}"
                    } else {
                        "${weatherInfo.temperatureC}°C"
                    }
                    Text(
                        text = tempCity,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Bottom 1.dp Cyber-Orbital neon divider
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ZuekoViolet.copy(alpha = 0.60f),
                            ZuekoSky.copy(alpha = 0.70f),
                            ZuekoViolet.copy(alpha = 0.40f)
                        )
                    )
                )
        )
    }
}
