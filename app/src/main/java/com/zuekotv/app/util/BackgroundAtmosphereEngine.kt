package com.zuekotv.app.util

import android.content.Context
import android.graphics.Bitmap
import coil.Coil
import coil.request.ImageRequest
import com.zuekotv.app.data.model.AtmosphereWallpaperItem
import com.zuekotv.app.data.model.BundledWallpaper
import java.io.File
import kotlin.random.Random

/**
 * Global Dynamic Atmosphere Engine for ZUEKO TV v1.2.0:
 * - Combines all 45 bundled WebP wallpapers (30 gallery + 15 new pack) and persistent custom photos
 *   from Gallery / QR Bridge (`filesDir/custom_backgrounds/`).
 * - Guarantees a non-repeating Fisher-Yates shuffle deck: every enabled photo is displayed once
 *   before reshuffling, and across deck boundaries the last displayed image is NEVER repeated back-to-back.
 * - Supports 5-second ahead background Coil preloading (`RGB_565`) for zero-lag 1200ms Crossfade transitions.
 */
object BackgroundAtmosphereEngine {

    const val PRELOAD_LEAD_TIME_MS = 5_000L
    const val CROSSFADE_DURATION_MS = 1_200

    fun bundledKey(wallpaper: BundledWallpaper): String = "bundled:${wallpaper.name}"

    fun customKey(filePath: String): String = "custom:${File(filePath).name}"

    fun buildCatalog(
        customPhotoPaths: List<String>,
        excludedKeys: Set<String> = emptySet()
    ): List<AtmosphereWallpaperItem> {
        val list = ArrayList<AtmosphereWallpaperItem>(BundledWallpaper.entries.size + customPhotoPaths.size)

        customPhotoPaths.forEachIndexed { idx, path ->
            if (path.isNotBlank()) {
                val key = customKey(path)
                list.add(
                    AtmosphereWallpaperItem(
                        key = key,
                        label = "Mi Foto ${idx + 1}",
                        bundled = null,
                        customFilePath = path,
                        isIncludedInRotation = key !in excludedKeys
                    )
                )
            }
        }

        BundledWallpaper.entries.forEach { wp ->
            val key = bundledKey(wp)
            list.add(
                AtmosphereWallpaperItem(
                    key = key,
                    label = wp.label,
                    bundled = wp,
                    customFilePath = "",
                    isIncludedInRotation = key !in excludedKeys
                )
            )
        }
        return list
    }

    fun buildActiveRotationPool(
        customPhotoPaths: List<String>,
        excludedKeys: Set<String> = emptySet()
    ): List<AtmosphereWallpaperItem> {
        val catalog = buildCatalog(customPhotoPaths, excludedKeys)
        val enabled = catalog.filter { it.isIncludedInRotation }
        return enabled.ifEmpty { catalog }
    }

    fun preloadWallpaper(context: Context, item: AtmosphereWallpaperItem?) {
        if (item == null) return
        val loader = Coil.imageLoader(context)
        val builder = ImageRequest.Builder(context)
            .size(coil.size.Size.ORIGINAL)
            .precision(coil.size.Precision.EXACT)
            .bitmapConfig(Bitmap.Config.ARGB_8888)
            .allowRgb565(false)
            .allowHardware(true)
            .crossfade(false)

        val request = when {
            item.isCustomPhoto -> {
                val file = File(item.customFilePath)
                if (!file.exists()) return
                val stamp = file.lastModified()
                builder
                    .data(file)
                    .memoryCacheKey("wp_sharp_orig_${file.name}_$stamp")
                    .diskCacheKey("wp_sharp_orig_${file.name}_$stamp")
                    .build()
            }
            item.bundled != null -> {
                builder
                    .data(item.bundled.resId)
                    .memoryCacheKey("wp_bundled_orig_${item.bundled.name}")
                    .build()
            }
            else -> return
        }
        loader.enqueue(request)
    }

    /**
     * Non-repeating shuffle deck:
     * - Cycles through every item in [pool] once without duplicates.
     * - When exhausted, reshuffles [pool] and ensures `newDeck.first() != lastEmitted` whenever `pool.size >= 2`.
     * - Supports `peekNext()` so Coil can preload the exact upcoming wallpaper 5 seconds before rotation.
     */
    class NonRepeatingShuffleDeck<T>(
        initialPool: List<T>,
        private val keySelector: (T) -> String,
        private val random: Random = Random.Default
    ) {
        private var pool: List<T> = initialPool.distinctBy(keySelector)
        private val queue: ArrayDeque<T> = ArrayDeque()
        private var currentItem: T? = null

        init {
            refillQueue()
        }

        @Synchronized
        fun updatePool(newPool: List<T>) {
            val distinct = newPool.distinctBy(keySelector)
            val oldKeys = pool.map(keySelector).toSet()
            val newKeys = distinct.map(keySelector).toSet()
            pool = distinct
            if (distinct.isEmpty()) {
                queue.clear()
                currentItem = null
                return
            }
            if (oldKeys != newKeys) {
                val allowed = distinct.associateBy(keySelector)
                val retained = queue.mapNotNull { allowed[keySelector(it)] }
                queue.clear()
                queue.addAll(retained)
                val existingKeys = queue.map(keySelector).toMutableSet()
                currentItem?.let { existingKeys.add(keySelector(it)) }
                val newlyAdded = distinct.filter { keySelector(it) !in existingKeys }.shuffled(random)
                newlyAdded.forEach { queue.addFirst(it) }
                if (queue.isEmpty()) {
                    refillQueue()
                }
            }
        }

        @Synchronized
        fun current(): T? = currentItem

        @Synchronized
        fun peekNext(): T? {
            if (pool.isEmpty()) return null
            if (queue.isEmpty()) {
                refillQueue()
            }
            return queue.firstOrNull()
        }

        @Synchronized
        fun next(): T? {
            if (pool.isEmpty()) return null
            if (queue.isEmpty()) {
                refillQueue()
            }
            val nextVal = queue.removeFirstOrNull()
            currentItem = nextVal
            if (queue.isEmpty()) {
                refillQueue()
            }
            return nextVal
        }

        @Synchronized
        fun setCurrent(item: T) {
            currentItem = item
            val k = keySelector(item)
            val idx = queue.indexOfFirst { keySelector(it) == k }
            if (idx >= 0) {
                val copy = queue.toMutableList()
                copy.removeAt(idx)
                queue.clear()
                queue.addAll(copy)
            }
            if (queue.isEmpty() && pool.isNotEmpty()) {
                refillQueue()
            }
        }

        private fun refillQueue() {
            queue.clear()
            if (pool.isEmpty()) return
            if (pool.size == 1) {
                queue.addLast(pool.first())
                return
            }
            val shuffled = pool.shuffled(random).toMutableList()
            val lastKey = currentItem?.let(keySelector)
            if (lastKey != null && keySelector(shuffled.first()) == lastKey) {
                val swapIdx = (1 until shuffled.size).random(random)
                val tmp = shuffled[0]
                shuffled[0] = shuffled[swapIdx]
                shuffled[swapIdx] = tmp
            }
            shuffled.forEach { queue.addLast(it) }
        }
    }
}
