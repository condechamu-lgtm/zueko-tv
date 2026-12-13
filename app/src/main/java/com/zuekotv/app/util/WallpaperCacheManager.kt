package com.zuekotv.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CachedWallpaperPaths(
    val sharpPath: String,
    val blurredPath: String,
    val timestamp: Long
)

data class ExifOrientationTransform(
    val rotationDegrees: Float,
    val flipHorizontal: Boolean,
    val flipVertical: Boolean
) {
    val isIdentity: Boolean
        get() = rotationDegrees == 0f && !flipHorizontal && !flipVertical

    val swapsDimensions: Boolean
        get() {
            val norm = ((rotationDegrees.roundToInt() % 360) + 360) % 360
            return norm == 90 || norm == 270
        }
}

object WallpaperCacheManager {

    const val SHARP_FILENAME = "custom_wallpaper.jpg"
    const val BLUR_FILENAME = "custom_wallpaper_blur.jpg"
    const val WALLPAPERS_DIR = "wallpapers"
    const val CUSTOM_BACKGROUNDS_DIR = "custom_backgrounds"
    const val MAX_4K_DIMENSION_PX = 3840
    const val PRO_ENCODE_QUALITY = 95

    fun computeExifTransform(exifOrientation: Int): ExifOrientationTransform {
        return when (exifOrientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL ->
                ExifOrientationTransform(0f, flipHorizontal = true, flipVertical = false)
            ExifInterface.ORIENTATION_ROTATE_180 ->
                ExifOrientationTransform(180f, flipHorizontal = false, flipVertical = false)
            ExifInterface.ORIENTATION_FLIP_VERTICAL ->
                ExifOrientationTransform(0f, flipHorizontal = false, flipVertical = true)
            ExifInterface.ORIENTATION_TRANSPOSE ->
                ExifOrientationTransform(90f, flipHorizontal = true, flipVertical = false)
            ExifInterface.ORIENTATION_ROTATE_90 ->
                ExifOrientationTransform(90f, flipHorizontal = false, flipVertical = false)
            ExifInterface.ORIENTATION_TRANSVERSE ->
                ExifOrientationTransform(270f, flipHorizontal = true, flipVertical = false)
            ExifInterface.ORIENTATION_ROTATE_270 ->
                ExifOrientationTransform(270f, flipHorizontal = false, flipVertical = false)
            else ->
                ExifOrientationTransform(0f, flipHorizontal = false, flipVertical = false)
        }
    }

    fun compute4kTargetDimensions(
        srcWidth: Int,
        srcHeight: Int,
        maxDimensionPx: Int = MAX_4K_DIMENSION_PX
    ): Pair<Int, Int> {
        val safeW = max(1, srcWidth)
        val safeH = max(1, srcHeight)
        val safeCap = max(1, maxDimensionPx)
        val longest = max(safeW, safeH)
        if (longest <= safeCap) return safeW to safeH
        val ratio = safeCap.toFloat() / longest.toFloat()
        val outW = max(1, (safeW * ratio).roundToInt())
        val outH = max(1, (safeH * ratio).roundToInt())
        return outW to outH
    }

    fun detectOriginalImageExtension(bytes: ByteArray): String? {
        if (bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
        ) {
            return "jpg"
        }
        if (bytes.size >= 8 &&
            (bytes[0].toInt() and 0xFF) == 0x89 &&
            bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'N'.code.toByte() &&
            bytes[3] == 'G'.code.toByte()
        ) {
            return "png"
        }
        if (bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() &&
            bytes[11] == 'P'.code.toByte()
        ) {
            return "webp"
        }
        if (bytes.size >= 6 &&
            bytes[0] == 'G'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte()
        ) {
            return "gif"
        }
        return null
    }

    fun getWallpapersDir(context: Context): File {
        val dir = File(context.filesDir, WALLPAPERS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getCustomBackgroundsDir(context: Context): File {
        val dir = File(context.filesDir, CUSTOM_BACKGROUNDS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Writes the exact original image bytes verbatim into `filesDir/wallpapers/` without
     * recompressing, rescaling, or cropping. Coil decodes at `Size.ORIGINAL` with native EXIF handling.
     */
    fun saveOriginalWallpaperBytesToDir(
        wallpapersDir: File,
        bytes: ByteArray,
        timestampMs: Long,
        extensionHint: String? = null
    ): File {
        if (!wallpapersDir.exists()) wallpapersDir.mkdirs()
        val ext = detectOriginalImageExtension(bytes)
            ?: extensionHint?.trim()?.trimStart('.')?.lowercase()?.takeIf { it.isNotBlank() }
            ?: "jpg"
        val outFile = File(wallpapersDir, "wallpaper_${timestampMs}.$ext")
        FileOutputStream(outFile).use { out ->
            out.write(bytes)
            out.flush()
        }
        return outFile
    }

    suspend fun importToCustomBackgroundsGallery(context: Context, uri: Uri): CachedWallpaperPaths? =
        withContext(Dispatchers.IO) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            importToCustomBackgroundsGallery(context, bytes)
        }

    suspend fun importToCustomBackgroundsGallery(context: Context, bytes: ByteArray): CachedWallpaperPaths? =
        withContext(Dispatchers.IO) {
            if (bytes.isEmpty()) return@withContext null
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

            val ts = System.currentTimeMillis()
            val wallpapersDir = getWallpapersDir(context)
            val sharpWallpaperFile = saveOriginalWallpaperBytesToDir(
                wallpapersDir = wallpapersDir,
                bytes = bytes,
                timestampMs = ts
            )
            val blurGalleryFile = File(context.filesDir, "wallpaper_${ts}_blur.jpg")

            // Lightweight optional blur fallback only (original sharp file is NEVER recompressed or cropped)
            runCatching {
                var thumbSample = 1
                while (max(boundsOpts.outWidth, boundsOpts.outHeight) / thumbSample > 640) {
                    thumbSample *= 2
                }
                val thumbOpts = BitmapFactory.Options().apply {
                    inSampleSize = thumbSample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val thumbBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, thumbOpts)
                if (thumbBitmap != null) {
                    val scaledW = max(120, thumbBitmap.width / 2)
                    val scaledH = max(68, thumbBitmap.height / 2)
                    val small = Bitmap.createScaledBitmap(thumbBitmap, scaledW, scaledH, true)
                    val blurredBitmap = fastStackBlur(small, radius = 14)
                    FileOutputStream(blurGalleryFile).use { out ->
                        blurredBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                    FileOutputStream(File(context.filesDir, BLUR_FILENAME)).use { out ->
                        blurredBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                    if (small !== thumbBitmap) thumbBitmap.recycle()
                    if (small !== blurredBitmap) small.recycle()
                    blurredBitmap.recycle()
                }
            }

            CachedWallpaperPaths(
                sharpPath = sharpWallpaperFile.absolutePath,
                blurredPath = if (blurGalleryFile.exists()) blurGalleryFile.absolutePath else sharpWallpaperFile.absolutePath,
                timestamp = ts
            )
        }

    suspend fun listCustomBackgroundsGallery(context: Context): List<File> =
        withContext(Dispatchers.IO) {
            val isImageFile: (File) -> Boolean = { file ->
                file.isFile && file.length() > 0L && (
                    file.name.endsWith(".webp", ignoreCase = true) ||
                        file.name.endsWith(".jpg", ignoreCase = true) ||
                        file.name.endsWith(".jpeg", ignoreCase = true) ||
                        file.name.endsWith(".png", ignoreCase = true) ||
                        file.name.endsWith(".gif", ignoreCase = true)
                    )
            }
            val combined = ArrayList<File>()
            combined.addAll(getWallpapersDir(context).listFiles(isImageFile).orEmpty())
            combined.addAll(getCustomBackgroundsDir(context).listFiles(isImageFile).orEmpty())

            val sorted = combined
                .distinctBy { it.absolutePath }
                .sortedByDescending { it.lastModified() }
                .toMutableList()

            if (sorted.isEmpty()) {
                val legacy = File(context.filesDir, SHARP_FILENAME)
                if (legacy.exists() && legacy.length() > 0L) {
                    sorted.add(legacy)
                }
            }
            sorted
        }

    suspend fun deleteFromCustomBackgroundsGallery(context: Context, filePath: String): Boolean =
        withContext(Dispatchers.IO) {
            val target = File(filePath)
            val stem = target.nameWithoutExtension
            runCatching { File(context.filesDir, "${stem}_blur.jpg").delete() }
            runCatching { target.delete() }.getOrDefault(false)
        }

    suspend fun importFromUri(context: Context, uri: Uri): CachedWallpaperPaths? =
        importToCustomBackgroundsGallery(context, uri)

    suspend fun importFromBytes(context: Context, bytes: ByteArray): CachedWallpaperPaths? =
        importToCustomBackgroundsGallery(context, bytes)

    suspend fun prepareBundledBlur(context: Context, resId: Int, keyName: String): String? =
        withContext(Dispatchers.Default) {
            val outFile = File(context.filesDir, "bundled_blur_${keyName.lowercase()}.jpg")
            if (outFile.exists() && outFile.length() > 0L) {
                return@withContext outFile.absolutePath
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sample = 1
            while (bounds.outWidth / sample > 480 || bounds.outHeight / sample > 480) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeResource(context.resources, resId, opts)
                ?: return@withContext null
            val smallW = max(120, decoded.width / 2)
            val smallH = max(68, decoded.height / 2)
            val small = Bitmap.createScaledBitmap(decoded, smallW, smallH, true)
            val blurred = fastStackBlur(small, radius = 14)

            FileOutputStream(outFile).use { out ->
                blurred.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            if (small !== decoded) decoded.recycle()
            if (small !== blurred) small.recycle()
            blurred.recycle()
            outFile.absolutePath
        }

    suspend fun removeCustomWallpaperFiles(context: Context) = withContext(Dispatchers.IO) {
        runCatching { File(context.filesDir, SHARP_FILENAME).delete() }
        runCatching { File(context.filesDir, BLUR_FILENAME).delete() }
        runCatching {
            getWallpapersDir(context).listFiles()?.forEach { it.delete() }
        }
        runCatching {
            getCustomBackgroundsDir(context).listFiles()?.forEach { it.delete() }
        }
    }

    private fun fastStackBlur(sentBitmap: Bitmap, radius: Int): Bitmap {
        val bitmap = sentBitmap.copy(Bitmap.Config.ARGB_8888, true)
        if (radius < 1) return bitmap

        val w = bitmap.width
        val h = bitmap.height
        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)

        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1

        val r = IntArray(wh)
        val g = IntArray(wh)
        val b = IntArray(wh)
        var rsum: Int
        var gsum: Int
        var bsum: Int
        var x: Int
        var y: Int
        var i: Int
        var p: Int
        var yp: Int
        var yi: Int
        var yw: Int
        val vmin = IntArray(max(w, h))

        var divsum = (div + 1) shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum)
        for (idx in 0 until 256 * divsum) {
            dv[idx] = idx / divsum
        }

        yi = 0
        yw = 0

        val stack = Array(div) { IntArray(3) }
        var stackpointer: Int
        var stackstart: Int
        var sir: IntArray
        var rbs: Int
        val r1 = radius + 1
        var routsum: Int
        var goutsum: Int
        var boutsum: Int
        var rinsum: Int
        var ginsum: Int
        var binsum: Int

        y = 0
        while (y < h) {
            bsum = 0; gsum = 0; rsum = 0
            boutsum = 0; goutsum = 0; routsum = 0
            binsum = 0; ginsum = 0; rinsum = 0
            i = -radius
            while (i <= radius) {
                p = pix[yi + min(wm, max(i, 0))]
                sir = stack[i + radius]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                rbs = r1 - abs(i)
                rsum += sir[0] * rbs
                gsum += sir[1] * rbs
                bsum += sir[2] * rbs
                if (i > 0) {
                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                } else {
                    routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                }
                i++
            }
            stackpointer = radius

            x = 0
            while (x < w) {
                r[yi] = dv[rsum]
                g[yi] = dv[gsum]
                b[yi] = dv[bsum]

                rsum -= routsum; gsum -= goutsum; bsum -= boutsum

                stackstart = stackpointer - radius + div
                sir = stack[stackstart % div]

                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]

                if (y == 0) vmin[x] = min(x + radius + 1, wm)
                p = pix[yw + vmin[x]]

                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff

                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum

                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer % div]

                routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2]

                yi++
                x++
            }
            yw += w
            y++
        }

        x = 0
        while (x < w) {
            bsum = 0; gsum = 0; rsum = 0
            boutsum = 0; goutsum = 0; routsum = 0
            binsum = 0; ginsum = 0; rinsum = 0
            yp = -radius * w
            i = -radius
            while (i <= radius) {
                yi = max(0, yp) + x
                sir = stack[i + radius]
                sir[0] = r[yi]; sir[1] = g[yi]; sir[2] = b[yi]
                rbs = r1 - abs(i)
                rsum += r[yi] * rbs
                gsum += g[yi] * rbs
                bsum += b[yi] * rbs
                if (i > 0) {
                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                } else {
                    routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                }
                if (i < hm) yp += w
                i++
            }
            yi = x
            stackpointer = radius
            y = 0
            while (y < h) {
                pix[yi] = (-0x1000000 and pix[yi]) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]

                rsum -= routsum; gsum -= goutsum; bsum -= boutsum

                stackstart = stackpointer - radius + div
                sir = stack[stackstart % div]

                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]

                if (x == 0) vmin[y] = min(y + r1, hm) * w
                p = x + vmin[y]

                sir[0] = r[p]; sir[1] = g[p]; sir[2] = b[p]

                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum

                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer]

                routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2]

                yi += w
                y++
            }
            x++
        }

        bitmap.setPixels(pix, 0, w, 0, 0, w, h)
        return bitmap
    }
}
