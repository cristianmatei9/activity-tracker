package com.example.activitytracker.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object SyncScheduler {

    private const val PERIODIC_SYNC = "periodic_activity_sync"
    private const val MANUAL_SYNC = "manual_activity_sync"

    private val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun schedulePeriodicSync(context: Context) {

        val request =
            PeriodicWorkRequestBuilder<ActivitySyncWorker>(
                15,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                PERIODIC_SYNC,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
    }

    fun syncNow(context: Context) {

        val request =
            OneTimeWorkRequestBuilder<ActivitySyncWorker>()
                .setConstraints(constraints)
                .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                MANUAL_SYNC,
                ExistingWorkPolicy.KEEP,
                request
            )
    }

    fun cancelSync(context: Context) {

        val manager = WorkManager.getInstance(context)

        manager.cancelUniqueWork(PERIODIC_SYNC)
        manager.cancelUniqueWork(MANUAL_SYNC)
    }
}