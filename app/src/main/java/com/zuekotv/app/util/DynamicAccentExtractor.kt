package com.zuekotv.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import com.zuekotv.app.data.model.PresetWallpaper
import com.zuekotv.app.data.prefs.AppSettingsState
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoSky
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object DynamicAccentExtractor {

    private val colorCache = LruCache<String, Int>(64)

    suspend fun extractForBackground(
        context: Context,
        settings: AppSettingsState
    ): Color = withContext(Dispatchers.Default) {
        if (!settings.dynamicAccentEnabled) return@withContext ZuekoCyan

        when (settings.presetWallpaper) {
            PresetWallpaper.COSMIC_NEBULA, PresetWallpaper.PURE_OLED -> ZuekoCyan
            PresetWallpaper.QUANTUM_ABYSS -> ZuekoSky
            PresetWallpaper.AURORA_VIOLET -> Color(0xFFC084FC)
            PresetWallpaper.BUNDLED_IMAGE -> {
                val cacheKey = "bundled_${settings.bundledWallpaper.name}"
                colorCache.get(cacheKey)?.let { return@withContext Color(it) }
                val bmp = decodeSmallDrawable(context, settings.bundledWallpaper.resId)
                    ?: return@withContext ZuekoCyan
                val argb = extractVibrantNeonArgb(bmp)
                bmp.recycle()
                colorCache.put(cacheKey, argb)
                Color(argb)
            }
            PresetWallpaper.CUSTOM_IMAGE -> {
                val path = settings.customWallpaperPath
                if (path.isBlank() || !File(path).exists()) return@withContext ZuekoCyan
                val cacheKey = "custom_${settings.wallpaperTimestamp}_$path"
                colorCache.get(cacheKey)?.let { return@withContext Color(it) }
                val bmp = decodeSmallFile(path) ?: return@withContext ZuekoCyan
                val argb = extractVibrantNeonArgb(bmp)
                bmp.recycle()
                colorCache.put(cacheKey, argb)
                Color(argb)
            }
        }
    }

    suspend fun extractForPosterUrl(
        context: Context,
        posterUrl: String
    ): Color? = withContext(Dispatchers.IO) {
        val url = posterUrl.trim()
        if (url.isBlank()) return@withContext null
        val cacheKey = "poster_$url"
        colorCache.get(cacheKey)?.let { return@withContext Color(it) }

        runCatching {
            val req = ImageRequest.Builder(context)
                .data(url)
                .size(96, 144)
                .precision(Precision.INEXACT)
                .allowHardware(false)
                .build()
            val result = context.imageLoader.execute(req)
            val bmp = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                ?: return@withContext null
            val argb = extractVibrantNeonArgb(bmp)
            colorCache.put(cacheKey, argb)
            Color(argb)
        }.getOrNull()
    }

    private fun decodeSmallDrawable(context: Context, resId: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, 96, 64)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeResource(context.resources, resId, opts)
    }.getOrNull()

    private fun decodeSmallFile(path: String): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, 96, 64)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeFile(path, opts)
    }.getOrNull()

    private fun computeInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun extractVibrantNeonArgb(bitmap: Bitmap): Int {
        val fallback = ZuekoCyan.toArgb()
        val palette = runCatching {
            Palette.from(bitmap)
                .maximumColorCount(14)
                .clearFilters()
                .generate()
        }.getOrNull() ?: return fallback

        val raw = palette.getLightVibrantColor(0)
            .takeIf { it != 0 }
            ?: palette.getVibrantColor(0).takeIf { it != 0 }
            ?: palette.getDominantColor(0).takeIf { it != 0 }
            ?: return fallback

        return ensureReadableNeonAccent(raw)
    }

    fun ensureReadableNeonAccent(rawArgb: Int): Int {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(rawArgb, hsv)
        // Ensure lively saturation and bright value so D-Pad focus rings & Liquid Glass borders always pop on dark UI
        hsv[1] = hsv[1].coerceIn(0.50f, 0.90f)
        hsv[2] = hsv[2].coerceIn(0.82f, 1.0f)
        return android.graphics.Color.HSVToColor(255, hsv)
    }
}
