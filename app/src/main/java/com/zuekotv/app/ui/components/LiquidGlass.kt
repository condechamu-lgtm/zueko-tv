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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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

    val android12BlurMod = if (blurFraction > 0.01f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur((blurFraction * 26f).dp)
    } else {
        Modifier
    }

    val isAnimatedPreset = settings.presetWallpaper == PresetWallpaper.COSMIC_NEBULA ||
        settings.presetWallpaper == PresetWallpaper.QUANTUM_ABYSS ||
        settings.presetWallpaper == PresetWallpaper.AURORA_VIOLET

    val drift = if (isAnimatedPreset) {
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
        Box(modifier = Modifier.fillMaxSize().then(android12BlurMod)) {
            Crossfade(
                targetState = targetSpec,
                animationSpec = tween(durationMillis = 1200),
                label = "wallpaper_crossfade"
            ) { spec ->
                val sharpFile = remember(spec.customPath, spec.customTimestamp) {
                    spec.customPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        spec.preset == PresetWallpaper.BUNDLED_IMAGE -> {
                            val bundled = spec.bundled
                            val bundledReq = remember(bundled.resId) {
                                ImageRequest.Builder(context)
                                    .data(bundled.resId)
                                    .bitmapConfig(Bitmap.Config.RGB_565)
                                    .memoryCacheKey("wp_bundled_${bundled.name}")
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = bundledReq,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (blurFraction > 0.01f && Build.VERSION.SDK_INT < Build.VERSION_CODES.S && bundledBlurFile != null) {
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
                            val sharpReq = remember(sharpFile.absolutePath, cacheStamp) {
                                ImageRequest.Builder(context)
                                    .data(sharpFile)
                                    .bitmapConfig(Bitmap.Config.RGB_565)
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

                            if (blurFraction > 0.01f && Build.VERSION.SDK_INT < Build.VERSION_CODES.S && customBlurFile != null) {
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
        }

        // User-controlled dark scrim for crystal-clear TV readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF060812).copy(alpha = settings.backgroundDim))
        )
    }
}

/**
 * Cyber-Orbital Liquid Glass container:
 * Translucent `#0A0D18` dark liquid crystal with fine neon purple (`#A855F7`) & sky blue (`#38BDF8`) border.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    borderAlpha: Float = 0.34f,
    extraOpacityBoost: Float = 0.0f,
    content: @Composable BoxScope.() -> Unit
) {
    val baseOpacity = (LocalGlassOpacity.current + 0.36f + extraOpacityBoost).coerceIn(0.42f, 0.94f)
    val accent = LocalDynamicAccentColor.current

    val glassBrush = remember(baseOpacity, accent) {
        Brush.linearGradient(
            colors = listOf(
                lerp(ZuekoCyberGlassElevated, accent, 0.06f).copy(alpha = (baseOpacity + 0.06f).coerceAtMost(0.96f)),
                ZuekoCyberGlass.copy(alpha = baseOpacity)
            )
        )
    }
    val borderBrush = remember(borderAlpha, accent) {
        Brush.linearGradient(
            colors = listOf(
                ZuekoViolet.copy(alpha = borderAlpha * 0.92f),
                ZuekoSky.copy(alpha = borderAlpha * 0.95f),
                accent.copy(alpha = borderAlpha * 0.65f)
            )
        )
    }

    Box(
        modifier = modifier
            .shadow(elevation = 10.dp, shape = shape, clip = false)
            .clip(shape)
            .background(glassBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

/**
 * Interactive Cyber-Orbital Liquid Glass card supporting Mobile Touch + Android TV D-Pad Focus
 * with Neon Violet (`#A855F7`) + Sky Blue (`#38BDF8`) orbital focus ring & spring micro-animation.
 */
@Composable
fun GlassFocusableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    selected: Boolean = false,
    focusScale: Float = 1.045f,
    onFocused: (() -> Unit)? = null,
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "orbital_focus_scale"
    )
    val baseOpacity = (LocalGlassOpacity.current + 0.36f).coerceIn(0.42f, 0.90f)
    val accent = LocalDynamicAccentColor.current
    val latestOnFocused by rememberUpdatedState(onFocused)

    val bgBrush = remember(isFocused, selected, baseOpacity, accent) {
        when {
            isFocused -> Brush.linearGradient(
                listOf(
                    lerp(ZuekoCyberGlassElevated, ZuekoSky, 0.24f).copy(alpha = 0.94f),
                    lerp(ZuekoCyberGlass, ZuekoViolet, 0.28f).copy(alpha = 0.92f)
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
                    ZuekoCyberGlassElevated.copy(alpha = (baseOpacity + 0.06f).coerceAtMost(0.92f)),
                    ZuekoCyberGlass.copy(alpha = baseOpacity)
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
                    ZuekoViolet.copy(alpha = 0.28f),
                    ZuekoSky.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.10f)
                )
            )
        }
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (isFocused) 20.dp else 6.dp,
                shape = shape,
                clip = false,
                ambientColor = if (isFocused) ZuekoViolet else Color.Black,
                spotColor = if (isFocused) ZuekoSky else Color.Black
            )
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
                    .border(width = 4.2.dp, color = ZuekoCyberGlass.copy(alpha = 0.55f), shape = shape)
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
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && enabled) 1.05f else 1f,
        animationSpec = tween(140),
        label = "btn_scale"
    )
    val shape = RoundedCornerShape(14.dp)
    val baseOpacity = (LocalGlassOpacity.current + 0.42f).coerceIn(0.48f, 0.92f)
    val dynAccent = LocalDynamicAccentColor.current

    val bgBrush = when {
        !enabled -> Brush.linearGradient(listOf(Color(0x440A0D18), Color(0x440A0D18)))
        isFocused -> Brush.linearGradient(listOf(ZuekoSky.copy(alpha = 0.95f), ZuekoViolet.copy(alpha = 0.95f)))
        accent -> Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.86f), ZuekoSky.copy(alpha = 0.84f)))
        else -> Brush.linearGradient(
            listOf(
                ZuekoCyberGlassElevated.copy(alpha = baseOpacity),
                ZuekoCyberGlass.copy(alpha = baseOpacity)
            )
        )
    }

    val borderStroke = when {
        isFocused -> BorderStroke(2.6.dp, Brush.linearGradient(listOf(Color.White, ZuekoSky, ZuekoViolet, Color.White)))
        accent -> BorderStroke(1.2.dp, Brush.linearGradient(listOf(ZuekoSky.copy(alpha = 0.85f), ZuekoViolet.copy(alpha = 0.85f))))
        else -> BorderStroke(1.dp, Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.34f), ZuekoSky.copy(alpha = 0.34f))))
    }

    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = shape,
        color = Color.Transparent,
        border = borderStroke,
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (isFocused) 16.dp else 4.dp,
                shape = shape,
                clip = false,
                ambientColor = if (isFocused) ZuekoViolet else Color.Black,
                spotColor = if (isFocused) dynAccent else Color.Black
            )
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
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = if (enabled) ZuekoTextPrimary else ZuekoTextSecondary.copy(alpha = 0.5f),
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 14.sp,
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
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.12f else 1f,
        animationSpec = tween(130),
        label = "icon_btn_scale"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(buttonSize)
            .scale(scale)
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
    GlassFocusableCard(
        onClick = onClick,
        selected = selected,
        shape = RoundedCornerShape(50),
        focusScale = 1.06f,
        modifier = modifier
    ) { isFocused ->
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingTextBadge != null) {
                Text(
                    text = leadingTextBadge,
                    fontSize = 12.sp,
                    color = ZuekoSky,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                fontSize = 13.sp,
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

@Composable
fun MediaArtwork(
    imageUrl: String,
    title: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxWidthPx: Int = 300,
    maxHeightPx: Int = 450
) {
    val context = LocalContext.current
    val initials = remember(title) {
        title.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "TV" }
    }

    val useOpaqueRgb565 = contentScale == ContentScale.Crop
    val imageReq = remember(imageUrl, maxWidthPx, maxHeightPx, useOpaqueRgb565) {
        if (imageUrl.isNotBlank()) {
            ImageRequest.Builder(context)
                .data(imageUrl)
                .size(maxWidthPx, maxHeightPx)
                .precision(coil.size.Precision.INEXACT)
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
            fontSize = 20.sp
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
 * Applies Android 12+ RenderEffect hardware blur ONLY on key background layers when an active modal is open (60 FPS).
 */
@Composable
fun Modifier.optionalKeyPanelBlur(active: Boolean): Modifier {
    val enabled = LocalEnableRealBlur.current
    return if (active && enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(16.dp)
    } else {
        this
    }
}
