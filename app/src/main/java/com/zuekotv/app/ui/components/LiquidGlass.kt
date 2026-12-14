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
import androidx.compose.ui.graphics.SolidColor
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
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoCyberGlass
import com.zuekotv.app.ui.theme.ZuekoCyberGlassElevated
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoSpaceDark
import com.zuekotv.app.ui.theme.ZuekoTextPrimary
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.ui.theme.rememberWallpaperReadableTextShadow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.File

/**
 * v1.4.6 Android TV Deep GPU Anti-Vibration Rendering Policy:
 *  1. Zero `Modifier.blur` / `RenderEffect` / `BlurMaskFilter` on Android TV (`isTv`) — replaced by flat semi-transparent `Color.Black.copy(alpha = 0.65f)`.
 *  2. Zero background `Canvas` / star / particle loops on Android TV or whenever a static wallpaper is active.
 *  3. Locked `scale = 1.0f` on Android TV focus (`zero` sub-pixel scaling) + constant integer `2.dp` solid bright neon border (`ZuekoCyan`).
 */
object GpuTvRenderPolicy {
    const val TV_MODAL_SCRIM_ALPHA: Float = 0.65f
    const val TV_STATIC_FOCUS_SCALE: Float = 1.0f
    const val TV_FIXED_BORDER_DP: Int = 2

    fun shouldApplyRealtimeBlur(
        isTv: Boolean,
        active: Boolean,
        enableRealBlur: Boolean,
        sdkInt: Int
    ): Boolean {
        if (isTv) return false
        return active && enableRealBlur && sdkInt >= Build.VERSION_CODES.S
    }

    fun resolveTvModalBackdropScrimColor(isTv: Boolean, modalActive: Boolean): Color {
        return if (isTv && modalActive) {
            Color.Black.copy(alpha = TV_MODAL_SCRIM_ALPHA)
        } else {
            Color.Transparent
        }
    }

    fun resolveTvBackgroundBlurReplacementScrimAlpha(isTv: Boolean, blurFraction: Float): Float {
        if (!isTv || blurFraction <= 0.01f) return 0f
        return (blurFraction.coerceIn(0f, 1f) * TV_MODAL_SCRIM_ALPHA).coerceIn(0f, TV_MODAL_SCRIM_ALPHA)
    }

    fun shouldRunBackgroundAnimationOrParticles(
        isTv: Boolean,
        hasStaticWallpaper: Boolean
    ): Boolean {
        if (isTv || hasStaticWallpaper) return false
        return true
    }

    fun resolveFocusScale(
        isTv: Boolean,
        isFocused: Boolean,
        mobileFocusScale: Float
    ): Float {
        if (isTv || !isFocused) return TV_STATIC_FOCUS_SCALE
        return mobileFocusScale
    }

    fun resolveFocusBorderWidthDp(
        @Suppress("UNUSED_PARAMETER") isTv: Boolean,
        @Suppress("UNUSED_PARAMETER") isFocused: Boolean
    ): Int = TV_FIXED_BORDER_DP
}

internal data class BackgroundVisualSpec(
    val useStyleDefaultCanvas: Boolean,
    val activeStyle: com.zuekotv.app.data.model.WallpaperVisualStyle,
    val preset: PresetWallpaper,
    val bundled: BundledWallpaper,
    val customPath: String,
    val customTimestamp: Long
)

/**
 * Computes safe native screen pixel decode dimensions (`screenWidthPx x screenHeightPx`) for wallpapers
 * so photos and bundled WebPs render crisp on 1080p/4K TVs without overflowing TV Box RAM or GL texture limits.
 */
internal fun computeWallpaperScreenDecodePx(
    rawWidthPx: Int,
    rawHeightPx: Int,
    isTv: Boolean
): Pair<Int, Int> {
    return if (isTv) {
        val w = maxOf(rawWidthPx, rawHeightPx).coerceIn(1280, 3840)
        val h = minOf(rawWidthPx, rawHeightPx).coerceIn(720, 2160)
        w to h
    } else {
        val w = rawWidthPx.coerceIn(720, 3840)
        val h = rawHeightPx.coerceIn(720, 3840)
        w to h
    }
}

/**
 * Resolves the effective root wallpaper for both Android TV and Mobile:
 * - Custom photos (`PresetWallpaper.CUSTOM_IMAGE`), Bundled WebP Gallery items (`PresetWallpaper.BUNDLED_IMAGE`),
 *   and `PURE_OLED` render directly unless `activeVisualStyle` has an explicit per-style binding overriding them.
 * - `PresetWallpaper.COSMIC_NEBULA` (default TV preset) renders the 60 FPS per-style cosmic/Saturn canvas.
 */
internal fun resolveEffectiveBackgroundVisualSpec(
    settings: AppSettingsState,
    activeVisualStyle: com.zuekotv.app.data.model.WallpaperVisualStyle
): BackgroundVisualSpec {
    val hasActiveCustomPhoto = settings.customWallpaperPath.isNotBlank() &&
        settings.presetWallpaper == PresetWallpaper.CUSTOM_IMAGE

    fun buildFromGlobalPreset(): BackgroundVisualSpec {
        return when {
            hasActiveCustomPhoto -> BackgroundVisualSpec(
                useStyleDefaultCanvas = false,
                activeStyle = activeVisualStyle,
                preset = PresetWallpaper.CUSTOM_IMAGE,
                bundled = settings.bundledWallpaper,
                customPath = settings.customWallpaperPath,
                customTimestamp = settings.wallpaperTimestamp
            )
            settings.presetWallpaper == PresetWallpaper.BUNDLED_IMAGE -> BackgroundVisualSpec(
                useStyleDefaultCanvas = false,
                activeStyle = activeVisualStyle,
                preset = PresetWallpaper.BUNDLED_IMAGE,
                bundled = settings.bundledWallpaper,
                customPath = "",
                customTimestamp = settings.wallpaperTimestamp
            )
            settings.presetWallpaper == PresetWallpaper.PURE_OLED -> BackgroundVisualSpec(
                useStyleDefaultCanvas = false,
                activeStyle = activeVisualStyle,
                preset = PresetWallpaper.PURE_OLED,
                bundled = settings.bundledWallpaper,
                customPath = "",
                customTimestamp = settings.wallpaperTimestamp
            )
            else -> BackgroundVisualSpec(
                useStyleDefaultCanvas = true,
                activeStyle = activeVisualStyle,
                preset = PresetWallpaper.COSMIC_NEBULA,
                bundled = settings.bundledWallpaper,
                customPath = "",
                customTimestamp = 0L
            )
        }
    }

    if (settings.useGlobalFixedWallpaper) {
        return buildFromGlobalPreset()
    }

    val explicitMap = com.zuekotv.app.data.model.StyleWallpaperBinding.decodeMap(settings.perStyleWallpaperBindingsJson)
    val hasExplicitBindingForStyle = explicitMap.containsKey(activeVisualStyle)
    if (!hasExplicitBindingForStyle) {
        return buildFromGlobalPreset()
    }

    val styleBinding = explicitMap[activeVisualStyle]
        ?: com.zuekotv.app.data.model.StyleWallpaperBinding()

    return when (styleBinding.sourceKind) {
        com.zuekotv.app.data.model.StyleWallpaperSourceKind.CUSTOM_IMAGE -> {
            val resolvedPath = styleBinding.customImagePath.ifBlank { settings.customWallpaperPath }
            BackgroundVisualSpec(
                useStyleDefaultCanvas = resolvedPath.isBlank(),
                activeStyle = activeVisualStyle,
                preset = if (resolvedPath.isNotBlank()) PresetWallpaper.CUSTOM_IMAGE else PresetWallpaper.COSMIC_NEBULA,
                bundled = settings.bundledWallpaper,
                customPath = resolvedPath,
                customTimestamp = settings.wallpaperTimestamp
            )
        }

        com.zuekotv.app.data.model.StyleWallpaperSourceKind.BUNDLED_WEBP -> {
            val chosen = runCatching {
                BundledWallpaper.valueOf(styleBinding.bundledWallpaperName)
            }.getOrDefault(settings.bundledWallpaper)
            BackgroundVisualSpec(
                useStyleDefaultCanvas = false,
                activeStyle = activeVisualStyle,
                preset = PresetWallpaper.BUNDLED_IMAGE,
                bundled = chosen,
                customPath = "",
                customTimestamp = settings.wallpaperTimestamp
            )
        }

        com.zuekotv.app.data.model.StyleWallpaperSourceKind.STYLE_DEFAULT -> {
            BackgroundVisualSpec(
                useStyleDefaultCanvas = true,
                activeStyle = activeVisualStyle,
                preset = PresetWallpaper.COSMIC_NEBULA,
                bundled = settings.bundledWallpaper,
                customPath = "",
                customTimestamp = 0L
            )
        }
    }
}

/**
 * v1.4.3 PRO — Unified Root Background for Android TV (`isTv`) & Mobile:
 * - Placed at base layer (`zIndex(0f)`) so transparent UI containers never occlude it.
 * - Decoded via Coil to exact TV screen resolution (`screenWidthPx x screenHeightPx`) with `Precision.INEXACT`
 *   and `timestamp` cache-busting (sharp full-screen quality without saturating TV Box RAM / GL texture limits).
 * - Applies `ContentScale.Fit` in `Modo: Ajustar` and `ContentScale.Crop` in `Modo: Cubrir`.
 */
@Composable
fun CosmicBackgroundLayer(
    settings: AppSettingsState,
    activeVisualStyle: com.zuekotv.app.data.model.WallpaperVisualStyle =
        com.zuekotv.app.data.model.WallpaperVisualStyle.FLUID_WAVES_SATURN,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blurFraction = settings.backgroundBlur.coerceIn(0f, 1f)
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current

    val (decodeWidthPx, decodeHeightPx) = remember(context, isTv) {
        val dm = context.resources.displayMetrics
        computeWallpaperScreenDecodePx(dm.widthPixels, dm.heightPixels, isTv)
    }

    val scopeKey = remember(
        settings.useGlobalFixedWallpaper,
        settings.presetWallpaper,
        settings.bundledWallpaper,
        settings.customWallpaperPath,
        activeVisualStyle,
        settings.perStyleWallpaperBindingsJson
    ) {
        resolveTransformScopeKey(settings, activeVisualStyle)
    }
    val transformConfig = remember(scopeKey, settings.wallpaperTransformsJson, settings.backgroundDim) {
        settings.resolveTransformForKey(scopeKey)
    }

    val android12BlurMod = if (
        GpuTvRenderPolicy.shouldApplyRealtimeBlur(
            isTv = isTv,
            active = blurFraction > 0.01f,
            enableRealBlur = true,
            sdkInt = Build.VERSION.SDK_INT
        )
    ) {
        Modifier.blur((blurFraction * 26f).dp)
    } else {
        Modifier
    }
    val tvFlatBlurReplacementAlpha = GpuTvRenderPolicy.resolveTvBackgroundBlurReplacementScrimAlpha(
        isTv = isTv,
        blurFraction = blurFraction
    )

    val targetSpec = remember(
        settings.useGlobalFixedWallpaper,
        activeVisualStyle,
        settings.perStyleWallpaperBindingsJson,
        settings.presetWallpaper,
        settings.bundledWallpaper,
        settings.customWallpaperPath,
        settings.wallpaperTimestamp
    ) {
        resolveEffectiveBackgroundVisualSpec(settings, activeVisualStyle)
    }

    val contentScale = if (transformConfig.fitMode == com.zuekotv.app.data.model.WallpaperFitMode.FIT) {
        ContentScale.Fit
    } else {
        ContentScale.Crop
    }

    Box(modifier = modifier.fillMaxSize().background(ZuekoSpaceDark)) {
        val renderBackgroundSpec: @Composable (BackgroundVisualSpec) -> Unit = { spec ->
            val sharpFile = remember(spec.customPath, spec.customTimestamp) {
                spec.customPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(0f)
                    .applyGpuWallpaperTransform(transformConfig)
            ) {
                when {
                    spec.preset == PresetWallpaper.CUSTOM_IMAGE && sharpFile != null -> {
                        val cacheStamp = remember(sharpFile.absolutePath, spec.customTimestamp, decodeWidthPx, decodeHeightPx) {
                            "${spec.customTimestamp}_${sharpFile.lastModified()}_${sharpFile.length()}_${decodeWidthPx}x${decodeHeightPx}"
                        }
                        val sharpReq = remember(sharpFile.absolutePath, cacheStamp, isTv) {
                            ImageRequest.Builder(context)
                                .data(sharpFile)
                                .size(decodeWidthPx, decodeHeightPx)
                                .precision(coil.size.Precision.INEXACT)
                                .bitmapConfig(Bitmap.Config.ARGB_8888)
                                .allowRgb565(false)
                                .allowHardware(!isTv)
                                .setParameter("wallpaper_ts", cacheStamp)
                                .memoryCacheKey("wp_scr_${sharpFile.absolutePath}_$cacheStamp")
                                .diskCacheKey("wp_scr_${sharpFile.absolutePath}_$cacheStamp")
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = sharpReq,
                            contentDescription = null,
                            contentScale = contentScale,
                            alpha = 1.0f,
                            colorFilter = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(0f)
                        )
                    }

                    spec.useStyleDefaultCanvas -> {
                        StyleDefaultCosmicCanvas(
                            style = spec.activeStyle,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(0f)
                        )
                    }

                    spec.preset == PresetWallpaper.BUNDLED_IMAGE -> {
                        val bundled = spec.bundled
                        val bundledStamp = remember(bundled.name, spec.customTimestamp, decodeWidthPx, decodeHeightPx) {
                            "${bundled.name}_${spec.customTimestamp}_${decodeWidthPx}x${decodeHeightPx}"
                        }
                        val bundledReq = remember(bundled.resId, bundledStamp, isTv) {
                            ImageRequest.Builder(context)
                                .data(bundled.resId)
                                .size(decodeWidthPx, decodeHeightPx)
                                .precision(coil.size.Precision.INEXACT)
                                .bitmapConfig(Bitmap.Config.ARGB_8888)
                                .allowRgb565(false)
                                .allowHardware(!isTv)
                                .setParameter("wallpaper_ts", bundledStamp)
                                .memoryCacheKey("wp_bundled_scr_$bundledStamp")
                                .diskCacheKey("wp_bundled_scr_$bundledStamp")
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = bundledReq,
                            contentDescription = null,
                            contentScale = contentScale,
                            alpha = 1.0f,
                            colorFilter = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(0f)
                        )
                    }

                    spec.preset == PresetWallpaper.PURE_OLED -> {
                        Box(modifier = Modifier.fillMaxSize().zIndex(0f).background(Color(0xFF010206)))
                    }

                    else -> {
                        StyleDefaultCosmicCanvas(
                            style = spec.activeStyle,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(0f)
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize().zIndex(0f).then(android12BlurMod)) {
            if (isTv) {
                renderBackgroundSpec(targetSpec)
            } else {
                Crossfade(
                    targetState = targetSpec,
                    animationSpec = tween(durationMillis = 700),
                    label = "wallpaper_crossfade"
                ) { spec ->
                    renderBackgroundSpec(spec)
                }
            }
        }

        // On Android TV, replace any requested backgroundBlur with a flat semi-transparent black overlay (0 RenderEffect)
        if (tvFlatBlurReplacementAlpha > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(0.5f)
                    .background(Color.Black.copy(alpha = tvFlatBlurReplacementAlpha))
            )
        }

        WallpaperVeilAndVignetteOverlay(
            config = transformConfig,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f)
        )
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
            SolidColor(Color(0xFF0A0D18).copy(alpha = baseOpacity))
        } else {
            Brush.linearGradient(
                colors = listOf(
                    lerp(ZuekoCyberGlassElevated, accent, 0.06f).copy(alpha = (baseOpacity + 0.06f).coerceAtMost(0.96f)),
                    ZuekoCyberGlass.copy(alpha = baseOpacity)
                )
            )
        }
    }
    val borderBrush = remember(borderAlpha, accent, isTv) {
        if (isTv) {
            SolidColor(ZuekoSky.copy(alpha = (borderAlpha * 0.95f).coerceIn(0.18f, 0.95f)))
        } else {
            Brush.linearGradient(
                colors = listOf(
                    ZuekoViolet.copy(alpha = borderAlpha * 0.95f),
                    ZuekoSky.copy(alpha = borderAlpha * 0.95f),
                    accent.copy(alpha = borderAlpha * 0.65f)
                )
            )
        }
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
 * Interactive Cyber-Orbital Liquid Glass card supporting Mobile Touch + Android TV D-Pad Focus:
 * - On Android TV (`isTv`): `scale = 1.0f` strictly fixed, zero GPU shadow/blur, and constant `2.dp` solid bright neon border (`ZuekoCyan`).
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
            targetValue = GpuTvRenderPolicy.resolveFocusScale(isTv = false, isFocused = isFocused, mobileFocusScale = focusScale),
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

    val bgBrush = remember(isFocused, selected, baseOpacity, accent, isTv) {
        if (isTv) {
            when {
                isFocused -> SolidColor(Color(0xEE11223E))
                selected -> SolidColor(Color(0xD8171534))
                else -> SolidColor(Color(0xCC0A0D18))
            }
        } else {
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
    }

    // Constant integer 2.dp border width across unfocused, selected, and focused states (solid bright neon on TV)
    val borderBrush = remember(isFocused, selected, accent, isTv) {
        if (isTv) {
            when {
                isFocused -> SolidColor(ZuekoCyan)
                selected -> SolidColor(ZuekoSky)
                else -> SolidColor(ZuekoViolet.copy(alpha = 0.32f))
            }
        } else {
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
            .border(width = GpuTvRenderPolicy.TV_FIXED_BORDER_DP.dp, brush = borderBrush, shape = shape)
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
    val interactionSource = remember { MutableInteractionSource() }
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
    val baseOpacity = if (isTv) 0.84f else (LocalGlassOpacity.current + 0.42f).coerceIn(0.48f, 0.92f)
    val dynAccent = LocalDynamicAccentColor.current

    val bgBrush = if (isTv) {
        when {
            !enabled -> SolidColor(Color(0x440A0D18))
            isFocused -> SolidColor(Color(0xF212385E))
            accent -> SolidColor(Color(0xE0361A64))
            else -> SolidColor(Color(0xD60B1020))
        }
    } else {
        when {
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
    }

    // Constant integer 2.dp border across all states (solid bright neon on Android TV)
    val borderBrush = if (isTv) {
        when {
            !enabled -> SolidColor(Color.White.copy(alpha = 0.14f))
            isFocused -> SolidColor(ZuekoCyan)
            accent -> SolidColor(ZuekoSky.copy(alpha = 0.85f))
            else -> SolidColor(ZuekoViolet.copy(alpha = 0.36f))
        }
    } else {
        when {
            !enabled -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.10f)))
            isFocused -> Brush.linearGradient(listOf(Color.White, ZuekoSky, ZuekoViolet, Color.White))
            accent -> Brush.linearGradient(listOf(ZuekoSky.copy(alpha = 0.85f), ZuekoViolet.copy(alpha = 0.85f)))
            else -> Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.34f), ZuekoSky.copy(alpha = 0.34f)))
        }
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

    Row(
        modifier = modifier
            .zIndex(if (isFocused && enabled) 1f else 0f)
            .then(scaleMod)
            .then(shadowMod)
            .clip(shape)
            .background(bgBrush)
            .border(width = GpuTvRenderPolicy.TV_FIXED_BORDER_DP.dp, brush = borderBrush, shape = shape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = { if (enabled) onClick() }
            )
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
            fontWeight = FontWeight.SemiBold, // Constant weight normal & focused
            fontSize = if (isTv) 12.5.sp else 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Compact Cyber-Orbital icon button with constant integer 2.dp solid neon ring border on D-Pad focus & 1.0f static scale on TV.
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
                if (isTv) {
                    if (isFocused) SolidColor(Color(0xEA123458)) else SolidColor(Color(0xCC0C1120))
                } else if (isFocused) {
                    Brush.linearGradient(listOf(ZuekoViolet.copy(alpha = 0.45f), ZuekoSky.copy(alpha = 0.45f)))
                } else {
                    Brush.linearGradient(listOf(ZuekoCyberGlassElevated.copy(alpha = 0.72f), ZuekoCyberGlass.copy(alpha = 0.72f)))
                }
            )
            .border(
                width = GpuTvRenderPolicy.TV_FIXED_BORDER_DP.dp,
                brush = if (isTv) {
                    if (isFocused) SolidColor(ZuekoCyan) else SolidColor(ZuekoSky.copy(alpha = 0.36f))
                } else if (isFocused) {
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
    val textShadow = rememberWallpaperReadableTextShadow()
    GlassFocusableCard(
        onClick = onClick,
        selected = selected,
        shape = RoundedCornerShape(50),
        focusScale = 1.04f,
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
                fontWeight = FontWeight.SemiBold, // Constant weight normal, selected, and focused
                color = if (selected || isFocused) Color.White else ZuekoTextPrimary,
                maxLines = 1,
                style = androidx.compose.material3.LocalTextStyle.current.copy(
                    shadow = textShadow
                )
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
                width = 2.dp,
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
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "◀ $displayText ▶",
                    color = if (isFocused) ZuekoSky else dynAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1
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
    return if (
        GpuTvRenderPolicy.shouldApplyRealtimeBlur(
            isTv = isTv,
            active = active,
            enableRealBlur = enabled,
            sdkInt = Build.VERSION.SDK_INT
        )
    ) {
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
    val backgroundBlur: Float,
    val useGlobalFixedWallpaper: Boolean,
    val perStyleWallpaperBindingsJson: String,
    val wallpaperTransformsJson: String
)

/**
 * Completely Isolated Dynamic Atmosphere Background Composable:
 * Collects ONLY wallpaper visual state via `distinctUntilChanged` in its own leaf scope so that
 * the 1-minute random wallpaper timer NEVER recomposes the Side Rail, TopStatusBar, grids, or D-Pad focus.
 */
@Composable
fun IsolatedAtmosphereBackground(
    settingsFlow: kotlinx.coroutines.flow.StateFlow<AppSettingsState>,
    activeVisualStyle: com.zuekotv.app.data.model.WallpaperVisualStyle =
        com.zuekotv.app.data.model.WallpaperVisualStyle.FLUID_WAVES_SATURN,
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
            backgroundBlur = s.backgroundBlur,
            useGlobalFixedWallpaper = s.useGlobalFixedWallpaper,
            perStyleWallpaperBindingsJson = s.perStyleWallpaperBindingsJson,
            wallpaperTransformsJson = s.wallpaperTransformsJson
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
                backgroundBlur = s.backgroundBlur,
                useGlobalFixedWallpaper = s.useGlobalFixedWallpaper,
                perStyleWallpaperBindingsJson = s.perStyleWallpaperBindingsJson,
                wallpaperTransformsJson = s.wallpaperTransformsJson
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
            backgroundBlur = slice.backgroundBlur,
            useGlobalFixedWallpaper = slice.useGlobalFixedWallpaper,
            perStyleWallpaperBindingsJson = slice.perStyleWallpaperBindingsJson,
            wallpaperTransformsJson = slice.wallpaperTransformsJson
        )
    }
    CosmicBackgroundLayer(
        settings = isolatedSettings,
        activeVisualStyle = activeVisualStyle,
        modifier = modifier
    )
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
    currentDestination: com.zuekotv.app.ui.viewmodel.AppDestination? = null,
    onNavigateTab: ((com.zuekotv.app.ui.viewmodel.AppDestination) -> Unit)? = null,
    onOpenZuekoAiCenter: () -> Unit = onOpenZuekoAiSearch,
    onOpenWallpaperStudio: (() -> Unit)? = null,
    isKidsProfile: Boolean = false,
    onToggleProfileQuick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isTv = com.zuekotv.app.ui.theme.LocalIsTvDevice.current
    val textShadow = rememberWallpaperReadableTextShadow()

    val topTabs = remember {
        listOf(
            "INICIO" to com.zuekotv.app.ui.viewmodel.AppDestination.HOME,
            "PELÍCULAS" to com.zuekotv.app.ui.viewmodel.AppDestination.MOVIES,
            "SERIES" to com.zuekotv.app.ui.viewmodel.AppDestination.SERIES,
            "TV EN VIVO" to com.zuekotv.app.ui.viewmodel.AppDestination.LIVE_TV,
            "AJUSTES" to com.zuekotv.app.ui.viewmodel.AppDestination.SETTINGS
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isTv) 54.dp else 52.dp)
            .background(Color.Transparent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isTv) 24.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Left: Official ZUEKO TV Logo (100% Untouched) + Horizontal Navigation Tabs in compact crystal pills
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x52060A16))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Image(
                        painter = painterResource(id = com.zuekotv.app.R.drawable.zueko_logo),
                        contentDescription = "ZUEKO TV",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(if (isTv) 30.dp else 27.dp)
                    )
                }

                if (isTv && onNavigateTab != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        topTabs.forEach { (tabLabel, dest) ->
                            val isActive = currentDestination == dest ||
                                (dest == com.zuekotv.app.ui.viewmodel.AppDestination.SERIES &&
                                    currentDestination == com.zuekotv.app.ui.viewmodel.AppDestination.CINE_PRO)
                            GlassFocusableCard(
                                onClick = { onNavigateTab(dest) },
                                selected = isActive,
                                shape = RoundedCornerShape(50),
                                focusScale = 1.0f
                            ) { focused ->
                                Text(
                                    text = tabLabel,
                                    color = if (isActive || focused) Color.White else com.zuekotv.app.ui.theme.ZuekoTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(
                                        shadow = textShadow
                                    ),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x88080D1C))
                            .border(1.dp, com.zuekotv.app.ui.theme.ZuekoViolet.copy(alpha = 0.65f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = sectionLabel,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = androidx.compose.material3.LocalTextStyle.current.copy(
                                shadow = textShadow
                            )
                        )
                    }
                }
            }

            // 2. Center: Pill Search Bar + Voice Mic
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 8.dp)
            ) {
                GlassFocusableCard(
                    onClick = onOpenZuekoAiSearch,
                    shape = RoundedCornerShape(50),
                    focusScale = if (isTv) 1.0f else 1.03f
                ) { isFocused ->
                    Row(
                        modifier = Modifier.padding(horizontal = if (isTv) 14.dp else 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = ZuekoIcons.Sparkles,
                            contentDescription = "Buscar",
                            tint = if (isFocused) Color.White else ZuekoSky,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isTv) "Buscar películas, series, canales o trama..." else "Buscar...",
                            color = if (isFocused) Color.White else com.zuekotv.app.ui.theme.ZuekoTextPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = androidx.compose.material3.LocalTextStyle.current.copy(
                                shadow = textShadow
                            )
                        )
                    }
                }

                GlassIconButton(
                    icon = ZuekoIcons.Microphone,
                    contentDescription = "Búsqueda por voz",
                    tint = ZuekoSky,
                    buttonSize = 30.dp,
                    iconSize = 15.dp,
                    onClick = onStartVoiceSearch
                )
            }

            // 3. Right: Quick `IA` Chip + Wallpaper Studio + Profile + Isolated Live Clock & Weather
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Quick `IA` Chip -> Opens unified Centro Zueko AI in 1 click
                GlassFocusableCard(
                    onClick = onOpenZuekoAiCenter,
                    shape = RoundedCornerShape(50),
                    focusScale = 1.04f
                ) { isFocused ->
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        com.zuekotv.app.ui.theme.ZuekoViolet.copy(alpha = if (isFocused) 0.85f else 0.48f),
                                        com.zuekotv.app.ui.theme.ZuekoCyan.copy(alpha = if (isFocused) 0.85f else 0.42f)
                                    )
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "🪐 IA",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp
                        )
                    }
                }

                if (onOpenWallpaperStudio != null) {
                    GlassFocusableCard(
                        onClick = onOpenWallpaperStudio,
                        shape = RoundedCornerShape(50),
                        focusScale = 1.04f
                    ) {
                        Text(
                            text = "🎨",
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (onToggleProfileQuick != null) {
                    GlassFocusableCard(
                        onClick = onToggleProfileQuick,
                        selected = isKidsProfile,
                        shape = RoundedCornerShape(50),
                        focusScale = 1.04f
                    ) {
                        Text(
                            text = if (isKidsProfile) "🧸 Niños" else "👤",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                IsolatedLiveClockAndWeatherPill(weatherInfo = weatherInfo)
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
                            com.zuekotv.app.ui.theme.ZuekoViolet.copy(alpha = 0.60f),
                            ZuekoSky.copy(alpha = 0.70f),
                            com.zuekotv.app.ui.theme.ZuekoViolet.copy(alpha = 0.40f)
                        )
                    )
                )
        )
    }
}
