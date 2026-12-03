package com.zuekotv.app.ui.components

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.ui.theme.LocalEnableRealBlur
import com.zuekotv.app.ui.theme.LocalGlassOpacity
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoSpaceDark
import com.zuekotv.app.ui.theme.ZuekoTextPrimary
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import java.io.File

/**
 * Renders the customizable background sharp by default (0% blur) with instant timestamp refresh
 * and smooth 0%..100% backgroundBlur control.
 */
@Composable
fun CosmicBackgroundLayer(
    settings: AppSettingsState,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val blurFraction = settings.backgroundBlur.coerceIn(0f, 1f)

    val sharpFile = remember(settings.customWallpaperPath, settings.wallpaperTimestamp) {
        settings.customWallpaperPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    val blurFile = remember(settings.customBlurredPath, settings.wallpaperTimestamp) {
        settings.customBlurredPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }

    val android12BlurMod = if (blurFraction > 0.01f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur((blurFraction * 26f).dp)
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxSize().background(ZuekoSpaceDark)) {
        Box(modifier = Modifier.fillMaxSize().then(android12BlurMod)) {
            if (settings.presetWallpaper == PresetWallpaper.CUSTOM_IMAGE && sharpFile != null) {
                val sharpReq = remember(sharpFile.absolutePath, settings.wallpaperTimestamp) {
                    coil.request.ImageRequest.Builder(context)
                        .data(sharpFile)
                        .memoryCacheKey("wp_sharp_${settings.wallpaperTimestamp}")
                        .diskCacheKey("wp_sharp_${settings.wallpaperTimestamp}")
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = sharpReq,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // On Android < 12, cross-fade pre-blurred image when user moves blur slider > 0%
                if (blurFraction > 0.01f && Build.VERSION.SDK_INT < Build.VERSION_CODES.S && blurFile != null) {
                    val blurReq = remember(blurFile.absolutePath, settings.wallpaperTimestamp) {
                        coil.request.ImageRequest.Builder(context)
                            .data(blurFile)
                            .memoryCacheKey("wp_blur_${settings.wallpaperTimestamp}")
                            .diskCacheKey("wp_blur_${settings.wallpaperTimestamp}")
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
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    when (settings.presetWallpaper) {
                        PresetWallpaper.PURE_OLED -> {
                            drawRect(Color(0xFF010206))
                        }
                        PresetWallpaper.QUANTUM_ABYSS -> {
                            drawRect(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF020617), Color(0xFF0B1E38), Color(0xFF04091A)),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                )
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x4000F0FF), Color.Transparent),
                                    center = Offset(size.width * 0.82f, size.height * 0.22f),
                                    radius = size.minDimension * 0.6f
                                ),
                                center = Offset(size.width * 0.82f, size.height * 0.22f),
                                radius = size.minDimension * 0.6f
                            )
                        }
                        PresetWallpaper.AURORA_VIOLET -> {
                            drawRect(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF0A051D), Color(0xFF1E103C), Color(0xFF061228)),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                )
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x4DA855F7), Color.Transparent),
                                    center = Offset(size.width * 0.25f, size.height * 0.25f),
                                    radius = size.minDimension * 0.65f
                                ),
                                center = Offset(size.width * 0.25f, size.height * 0.25f),
                                radius = size.minDimension * 0.65f
                            )
                        }
                        else -> {
                            drawRect(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF040714), Color(0xFF0D1533), Color(0xFF150B2E)),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                )
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x3600F0FF), Color.Transparent),
                                    center = Offset(size.width * 0.18f, size.height * 0.2f),
                                    radius = size.minDimension * 0.55f
                                ),
                                center = Offset(size.width * 0.18f, size.height * 0.2f),
                                radius = size.minDimension * 0.55f
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x38A855F7), Color.Transparent),
                                    center = Offset(size.width * 0.85f, size.height * 0.78f),
                                    radius = size.minDimension * 0.6f
                                ),
                                center = Offset(size.width * 0.85f, size.height * 0.78f),
                                radius = size.minDimension * 0.6f
                            )
                        }
                    }
                }
            }
        }

        // User-controlled dark scrim for crystal-clear TV readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = settings.backgroundDim))
        )
    }
}

/**
 * Static Liquid Glass container (non-interactive panel).
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderAlpha: Float = 0.22f,
    extraOpacityBoost: Float = 0.0f,
    content: @Composable BoxScope.() -> Unit
) {
    val baseOpacity = (LocalGlassOpacity.current + extraOpacityBoost).coerceIn(0.06f, 0.88f)
    val glassBrush = remember(baseOpacity) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF1E293B).copy(alpha = (baseOpacity + 0.12f).coerceAtMost(0.92f)),
                Color(0xFF0F172A).copy(alpha = baseOpacity)
            )
        )
    }
    val borderBrush = remember(borderAlpha) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = borderAlpha),
                ZuekoSky.copy(alpha = borderAlpha * 0.55f),
                Color.White.copy(alpha = borderAlpha * 0.35f)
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
 * Interactive Liquid Glass card supporting BOTH Mobile Touch and Android TV D-Pad Focus
 * with sharp glowing border + subtle 1.045x scale animation.
 */
@Composable
fun GlassFocusableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    selected: Boolean = false,
    focusScale: Float = 1.045f,
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusScale else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "dpad_focus_scale"
    )
    val baseOpacity = LocalGlassOpacity.current

    val bgBrush = remember(isFocused, selected, baseOpacity) {
        when {
            isFocused -> Brush.linearGradient(
                listOf(
                    Color(0xFF1E3A5F).copy(alpha = (baseOpacity + 0.32f).coerceAtMost(0.92f)),
                    Color(0xFF2E1065).copy(alpha = (baseOpacity + 0.25f).coerceAtMost(0.90f))
                )
            )
            selected -> Brush.linearGradient(
                listOf(
                    ZuekoSky.copy(alpha = 0.28f),
                    ZuekoViolet.copy(alpha = 0.22f)
                )
            )
            else -> Brush.linearGradient(
                listOf(
                    Color(0xFF1E293B).copy(alpha = (baseOpacity + 0.10f).coerceAtMost(0.85f)),
                    Color(0xFF0F172A).copy(alpha = baseOpacity)
                )
            )
        }
    }

    val borderWidth: Dp = if (isFocused) 2.dp else 1.dp
    val borderBrush = remember(isFocused, selected) {
        when {
            isFocused -> Brush.linearGradient(listOf(ZuekoCyan, ZuekoViolet))
            selected -> Brush.linearGradient(listOf(ZuekoSky.copy(alpha = 0.85f), ZuekoViolet.copy(alpha = 0.65f)))
            else -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.08f)))
        }
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(elevation = if (isFocused) 16.dp else 6.dp, shape = shape, clip = false)
            .clip(shape)
            .background(bgBrush)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
            .onFocusChanged { state -> isFocused = state.isFocused }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        content(isFocused)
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
    val baseOpacity = LocalGlassOpacity.current

    val bgBrush = when {
        !enabled -> Brush.linearGradient(listOf(Color(0x331E293B), Color(0x330F172A)))
        isFocused -> Brush.linearGradient(listOf(ZuekoSky.copy(alpha = 0.55f), ZuekoViolet.copy(alpha = 0.55f)))
        accent -> Brush.linearGradient(listOf(Color(0xCC0284C7), Color(0xCC7C3AED)))
        else -> Brush.linearGradient(
            listOf(
                Color(0xFF1E293B).copy(alpha = (baseOpacity + 0.18f).coerceAtMost(0.85f)),
                Color(0xFF0F172A).copy(alpha = (baseOpacity + 0.10f).coerceAtMost(0.80f))
            )
        )
    }

    val borderStroke = when {
        isFocused -> BorderStroke(2.dp, Brush.linearGradient(listOf(ZuekoCyan, Color.White)))
        accent -> BorderStroke(1.dp, Color.White.copy(alpha = 0.38f))
        else -> BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    }

    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = shape,
        color = Color.Transparent,
        border = borderStroke,
        modifier = modifier
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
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
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
                    color = ZuekoCyan,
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

@Composable
fun MediaArtwork(
    imageUrl: String,
    title: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val initials = remember(title) {
        title.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "TV" }
    }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(Color(0xFF1E293B), Color(0xFF1E1B4B))
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = ZuekoSky.copy(alpha = 0.65f),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp
        )
        if (imageUrl.isNotBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Applies Android 12+ RenderEffect hardware blur ONLY on key background layers when modal is open.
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
