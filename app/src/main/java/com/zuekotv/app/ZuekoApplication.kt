package com.zuekotv.app

import android.app.ActivityManager
import android.app.Application
import android.content.Context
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
        com.zuekotv.app.util.CrashDiagnosticsLogger.install(this)
        repository = ZuekoRepository(this)
        PlaylistSyncWorker.schedule(this, intervalHours = 12)
    }

    override fun newImageLoader(): ImageLoader {
        val turboTv = isTvOrLowRamDevice(this)
        return ImageLoader.Builder(this)
            .okHttpClient { repository.httpClient }
            .allowHardware(true)
            .allowRgb565(true)
            .crossfade(!turboTv)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (turboTv) 0.15 else 0.18)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("zueko_image_cache"))
                    .maxSizeBytes(40L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .build()
    }

    companion object {
        fun isLeanbackTvDevice(context: Context): Boolean {
            val hasLeanback = runCatching {
                context.packageManager.hasSystemFeature("android.software.leanback")
            }.getOrDefault(false)
            val uiModeTv = runCatching {
                val um = context.getSystemService(Context.UI_MODE_SERVICE) as? android.app.UiModeManager
                um?.currentModeType == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
            }.getOrDefault(false)
            return hasLeanback || uiModeTv
        }

        fun isTvOrLowRamDevice(context: Context): Boolean {
            if (isLeanbackTvDevice(context)) return true
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val lowRam = am?.isLowRamDevice == true
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val under3Gb = memInfo.totalMem in 1L..(3100L * 1024L * 1024L)
            return lowRam || under3Gb
        }
    }
}
