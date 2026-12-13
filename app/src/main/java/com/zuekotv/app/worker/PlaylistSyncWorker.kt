package com.zuekotv.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.zuekotv.app.ZuekoApplication
import kotlinx.coroutines.flow.firstOrNull
import java.util.concurrent.TimeUnit

class PlaylistSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            val app = applicationContext as? ZuekoApplication
            val repo = app?.repository ?: return Result.success()
            repo.syncDueSources(onStartup = false)
            runCatching {
                val extUrls = repo.settingsRepo.settingsFlow.firstOrNull()
                    ?.externalPremiumM3uUrls.orEmpty()
                repo.multiBlockIptvRepo.refreshAllBlocks(externalPremiumUrls = extUrls)
            }
            Result.success()
        }.getOrDefault(Result.retry())
    }

    companion object {
        private const val WORK_NAME = "zueko_tv_periodic_playlist_epg_sync"

        fun schedule(context: Context, intervalHours: Int) {
            if (intervalHours <= 0) {
                WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
                return
            }
            val safeHours = intervalHours.coerceAtLeast(12).toLong()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<PlaylistSyncWorker>(safeHours, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
