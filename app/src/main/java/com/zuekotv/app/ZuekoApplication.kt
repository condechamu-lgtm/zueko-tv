package com.zuekotv.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.zuekotv.app.data.repository.ZuekoRepository
import com.zuekotv.app.worker.PlaylistSyncWorker

class ZuekoApplication : Application(), ImageLoaderFactory {

    lateinit var repository: ZuekoRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = ZuekoRepository(this)
        PlaylistSyncWorker.schedule(this, intervalHours = 12)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { repository.httpClient }
            .allowRgb565(true)
            .crossfade(true)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("zueko_image_cache"))
                    .maxSizeBytes(120L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .build()
    }
}
