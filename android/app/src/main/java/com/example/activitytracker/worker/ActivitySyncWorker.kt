package com.example.activitytracker.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.activitytracker.repository.ActivityRepository
import com.example.activitytracker.services.NotificationService
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

class ActivitySyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {

        val repository = ActivityRepository(
            applicationContext
        )

        return try {

            if (repository.restoreSession() == null) {
                return Result.success()
            }

            val activities = repository.syncActivities()

            NotificationService(applicationContext)
                .showNotification(
                    "Synchronization completed",
                    "${activities.size} activities synchronized"
                )

            Result.success()

        } catch (e: CancellationException) {
            throw e

        } catch (e: IOException) {
            Result.retry()

        } catch (e: HttpException) {

            if (e.code() >= 500) {
                Result.retry()
            } else {
                Result.failure()
            }

        } catch (e: Exception) {
            Result.failure()
        }
    }
}