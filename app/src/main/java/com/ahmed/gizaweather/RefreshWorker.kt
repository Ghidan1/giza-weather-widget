package com.ahmed.gizaweather

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ahmed.gizaweather.data.WeatherRepository
import java.util.concurrent.TimeUnit

/** Fetches the weather in the background and refreshes every widget. */
class RefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = WeatherRepository(applicationContext)
        val fresh = repo.fetch()
        if (fresh != null) {
            WeatherWidgetProvider.updateAllWidgets(applicationContext)
            return Result.success()
        }
        // Keep the cached reading; retry on the next periodic run.
        return Result.retry()
    }

    companion object {
        const val PERIODIC_NAME = "giza_weather_periodic_refresh"
        const val ONE_TIME_NAME = "giza_weather_one_time_refresh"

        /** Hourly refresh, only when there is a network connection. */
        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<RefreshWorker>(60, TimeUnit.MINUTES)
                .setConstraints(
                    androidx.work.Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        /** Immediate refresh (widget tap / app pull). */
        fun refreshNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<RefreshWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ONE_TIME_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
