package com.zuekotv.app.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Cyber-Orbital Liquid Glass Core Palette (Inspired by Saturn & Neon)
val ZuekoCyan = Color(0xFF00F0FF)
val ZuekoSky = Color(0xFF38BDF8)
val ZuekoViolet = Color(0xFFA855F7)
val ZuekoDeepViolet = Color(0xFF7C3AED)
val ZuekoCyberGlass = Color(0xFF0A0D18)
val ZuekoCyberGlassElevated = Color(0xFF101528)
val ZuekoSpaceDark = Color(0xFF050711)
val ZuekoSurfaceDark = Color(0xFF0A0D18)
val ZuekoTextPrimary = Color(0xFFF8FAFC)
val ZuekoTextSecondary = Color(0xFFCBD5E1)
val ZuekoTextMuted = Color(0xFF94A3B8)
val ZuekoEmerald = Color(0xFF10B981)
val ZuekoAmber = Color(0xFFF59E0B)
val ZuekoRose = Color(0xFFF43F5E)

val LocalGlassOpacity = compositionLocalOf { 0.22f }
val LocalIsTvDevice = compositionLocalOf { false }
val LocalEnableRealBlur = compositionLocalOf { true }
val LocalDynamicAccentColor = compositionLocalOf { ZuekoSky }

/**
 * Lightweight local text drop-shadow for mobile over bright 0%-veil wallpapers.
 * On Android TV (`LocalIsTvDevice`), returns `null` via [rememberWallpaperReadableTextShadow] so zero
 * `BlurMaskFilter` / `setShadowLayer` blur rasterization ever runs on TV GPUs.
 */
val WallpaperReadableTextShadow = androidx.compose.ui.graphics.Shadow(
    color = Color(0xCC000000),
    offset = androidx.compose.ui.geometry.Offset(0f, 1.5f),
    blurRadius = 4.5f
)

@Composable
fun rememberWallpaperReadableTextShadow(): androidx.compose.ui.graphics.Shadow? {
    return if (LocalIsTvDevice.current) null else WallpaperReadableTextShadow
}

private val DarkPalette = darkColorScheme(
    primary = ZuekoSky,
    onPrimary = Color(0xFF020617),
    secondary = ZuekoViolet,
    onSecondary = Color.White,
    tertiary = ZuekoCyan,
    background = ZuekoSpaceDark,
    onBackground = ZuekoTextPrimary,
    surface = ZuekoCyberGlass,
    onSurface = ZuekoTextPrimary,
    surfaceVariant = ZuekoCyberGlassElevated,
    onSurfaceVariant = ZuekoTextSecondary,
    error = ZuekoRose
)

private val ZuekoTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        color = ZuekoTextPrimary
    ),
    headlineMedium = TextStyle(
        fontSize = 23.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp,
        color = ZuekoTextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        color = ZuekoTextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = ZuekoTextPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 22.sp,
        color = ZuekoTextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 19.sp,
        color = ZuekoTextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = ZuekoTextSecondary
    )
)

private val ZuekoTvTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 33.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        color = ZuekoTextPrimary
    ),
    headlineMedium = TextStyle(
        fontSize = 25.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp,
        color = ZuekoTextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold,
        color = ZuekoTextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
        color = ZuekoTextPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 23.sp,
        color = ZuekoTextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
        color = ZuekoTextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = ZuekoTextSecondary
    )
)

fun isRunningOnTv(context: Context): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    val isTelevisionUi = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    val hasLeanback = runCatching {
        context.packageManager.hasSystemFeature("android.software.leanback")
    }.getOrDefault(false)
    val hasNoTouchscreen = runCatching {
        !context.packageManager.hasSystemFeature("android.hardware.touchscreen")
    }.getOrDefault(false)
    return isTelevisionUi || hasLeanback || hasNoTouchscreen
}

@Composable
fun ZuekoTheme(
    glassOpacity: Float = 0.22f,
    enableRealBlur: Boolean = true,
    dynamicAccentColor: Color = ZuekoSky,
    deviceUiMode: com.zuekotv.app.data.model.DeviceUiMode = com.zuekotv.app.data.model.DeviceUiMode.UNSET,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val hardwareIsTv = remember(context) { isRunningOnTv(context) }
    val effectiveIsTv = when (deviceUiMode) {
        com.zuekotv.app.data.model.DeviceUiMode.TV -> true
        com.zuekotv.app.data.model.DeviceUiMode.MOBILE -> false
        com.zuekotv.app.data.model.DeviceUiMode.UNSET -> hardwareIsTv
    }

    val resolvedAccent = if (effectiveIsTv) {
        dynamicAccentColor
    } else {
        val anim by animateColorAsState(
            targetValue = dynamicAccentColor,
            animationSpec = tween(durationMillis = 600),
            label = "dynamic_accent_anim"
        )
        anim
    }

    CompositionLocalProvider(
        LocalGlassOpacity provides glassOpacity,
        LocalIsTvDevice provides effectiveIsTv,
        LocalEnableRealBlur provides (enableRealBlur && !effectiveIsTv),
        LocalDynamicAccentColor provides resolvedAccent
    ) {
        MaterialTheme(
            colorScheme = DarkPalette.copy(tertiary = resolvedAccent),
            typography = if (effectiveIsTv) ZuekoTvTypography else ZuekoTypography,
            content = content
        )
    }
}
