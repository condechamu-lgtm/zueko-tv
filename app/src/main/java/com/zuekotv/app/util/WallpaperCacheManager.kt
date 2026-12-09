package com.zuekotv.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class CachedWallpaperPaths(
    val sharpPath: String,
    val blurredPath: String,
    val timestamp: Long
)

object WallpaperCacheManager {

    const val SHARP_FILENAME = "custom_wallpaper.jpg"
    const val BLUR_FILENAME = "custom_wallpaper_blur.jpg"
    const val CUSTOM_BACKGROUNDS_DIR = "custom_backgrounds"

    @Suppress("DEPRECATION")
    private fun webpFormat(): Bitmap.CompressFormat =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }

    fun getCustomBackgroundsDir(context: Context): File {
        val dir = File(context.filesDir, CUSTOM_BACKGROUNDS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun importToCustomBackgroundsGallery(context: Context, uri: Uri): CachedWallpaperPaths? =
        withContext(Dispatchers.IO) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            importToCustomBackgroundsGallery(context, bytes)
        }

    suspend fun importToCustomBackgroundsGallery(context: Context, bytes: ByteArray): CachedWallpaperPaths? =
        withContext(Dispatchers.Default) {
            if (bytes.isEmpty()) return@withContext null
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > 2560 || boundsOpts.outHeight / sampleSize > 1440) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return@withContext null

            val maxW = 1920f
            val maxH = 1080f
            val ratio = min(1f, min(maxW / rawBitmap.width.toFloat(), maxH / rawBitmap.height.toFloat()))
            val targetW = max(1, (rawBitmap.width * ratio).toInt())
            val targetH = max(1, (rawBitmap.height * ratio).toInt())
            val sharpBitmap = if (targetW != rawBitmap.width || targetH != rawBitmap.height) {
                Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true).also {
                    if (it !== rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            val ts = System.currentTimeMillis()
            val galleryDir = getCustomBackgroundsDir(context)
            val sharpGalleryFile = File(galleryDir, "custom_bg_${ts}.webp")
            val blurGalleryFile = File(context.filesDir, "custom_bg_${ts}_blur.jpg")

            val scaledW = max(120, sharpBitmap.width / 4)
            val scaledH = max(68, sharpBitmap.height / 4)
            val small = Bitmap.createScaledBitmap(sharpBitmap, scaledW, scaledH, true)
            val blurredBitmap = fastStackBlur(small, radius = 14)

            FileOutputStream(sharpGalleryFile).use { out ->
                sharpBitmap.compress(webpFormat(), 82, out)
            }
            FileOutputStream(blurGalleryFile).use { out ->
                blurredBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }

            // Also keep primary custom_wallpaper.jpg synced for backward compatibility
            runCatching {
                FileOutputStream(File(context.filesDir, SHARP_FILENAME)).use { out ->
                    sharpBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                FileOutputStream(File(context.filesDir, BLUR_FILENAME)).use { out ->
                    blurredBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
            }

            if (small !== blurredBitmap) small.recycle()
            sharpBitmap.recycle()
            blurredBitmap.recycle()

            CachedWallpaperPaths(
                sharpPath = sharpGalleryFile.absolutePath,
                blurredPath = blurGalleryFile.absolutePath,
                timestamp = ts
            )
        }

    suspend fun listCustomBackgroundsGallery(context: Context): List<File> =
        withContext(Dispatchers.IO) {
            val galleryDir = getCustomBackgroundsDir(context)
            val files = galleryDir.listFiles { file ->
                file.isFile && file.length() > 0L && (
                    file.name.endsWith(".webp", ignoreCase = true) ||
                        file.name.endsWith(".jpg", ignoreCase = true) ||
                        file.name.endsWith(".jpeg", ignoreCase = true) ||
                        file.name.endsWith(".png", ignoreCase = true)
                    )
            }?.sortedByDescending { it.lastModified() }.orEmpty().toMutableList()

            if (files.isEmpty()) {
                val legacy = File(context.filesDir, SHARP_FILENAME)
                if (legacy.exists() && legacy.length() > 0L) {
                    files.add(legacy)
                }
            }
            files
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
