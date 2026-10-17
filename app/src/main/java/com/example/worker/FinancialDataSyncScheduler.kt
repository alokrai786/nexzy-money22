package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Scheduler for periodic and on-demand synchronization of Indian financial data, tax slabs,
 * government notifications, and interest rates using Jetpack WorkManager.
 *
 * NOTE ON WORKMANAGER INEXACT SCHEDULING:
 * Android WorkManager periodic execution is inexact by design. The Android OS may defer or coalesce
 * scheduled executions during Doze mode, app standby buckets, or low-battery conditions to optimize
 * system health and battery life. NexzyMoney schedules a 24-hour interval with a 2-hour flex window
 * under connected network and healthy battery constraints.
 */
object FinancialDataSyncScheduler {

    private const val TAG = "FinancialSyncScheduler"
    const val UNIQUE_PERIODIC_WORK_NAME = "FinancialDataDailySync"
    const val UNIQUE_IMMEDIATE_WORK_NAME = "FinancialDataImmediateSync"
    const val TAG_FINANCIAL_SYNC = "financial_data_sync_tag"

    /**
     * Builds battery-friendly and data-conserving constraints.
     * Requires network connectivity and ensures work does not execute when the device battery is critically low.
     */
    fun createSyncConstraints(requireUnmetered: Boolean = false): Constraints {
        return Constraints.Builder()
            .setRequiredNetworkType(if (requireUnmetered) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .setRequiresStorageNotLow(true)
            .build()
    }

    /**
     * Schedules the daily 24-hour periodic sync with a 2-hour flex interval.
     * Uses ExistingPeriodicWorkPolicy.KEEP to prevent resetting already scheduled intervals.
     */
    fun scheduleDailySync(
        context: Context,
        requireUnmeteredOnly: Boolean = false
    ) {
        val constraints = createSyncConstraints(requireUnmetered = requireUnmeteredOnly)

        val periodicWorkRequest = PeriodicWorkRequestBuilder<FinancialDataSyncWorker>(
            repeatInterval = 24,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
            flexTimeInterval = 2,
            flexTimeIntervalUnit = TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                15,
                TimeUnit.MINUTES
            )
            .addTag(TAG_FINANCIAL_SYNC)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicWorkRequest
        )

        Log.i(TAG, "Scheduled daily financial data sync (24h period, 2h flex). Note: Execution is inexact per Android battery policies.")
    }

    /**
     * Enqueues an immediate background WorkManager task for synchronization.
     */
    fun triggerImmediateSync(
        context: Context,
        requireUnmeteredOnly: Boolean = false
    ): UUID {
        val constraints = createSyncConstraints(requireUnmetered = requireUnmeteredOnly)

        val oneTimeWorkRequest = OneTimeWorkRequestBuilder<FinancialDataSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                1,
                TimeUnit.MINUTES
            )
            .addTag(TAG_FINANCIAL_SYNC)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            oneTimeWorkRequest
        )

        Log.i(TAG, "Enqueued immediate financial data sync work (ID: ${oneTimeWorkRequest.id})")
        return oneTimeWorkRequest.id
    }

    /**
     * Directly executes synchronization and suspends until actual verification and database update completes.
     * This ensures manual user synchronization reports success ONLY after actual execution finishes.
     */
    suspend fun performDirectSync(
        context: Context,
        customManifest: FinancialUpdateManifest? = null
    ): SyncResult {
        return FinancialDataSyncWorker.executeSync(context, customManifest)
    }

    /**
     * Observes the periodic sync work status as a reactive Flow.
     */
    fun observeDailySyncWorkInfo(context: Context): Flow<List<WorkInfo>> {
        return WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkFlow(UNIQUE_PERIODIC_WORK_NAME)
    }

    /**
     * Observes the immediate sync work status as a reactive Flow.
     */
    fun observeImmediateSyncWorkInfo(context: Context, workId: UUID): Flow<WorkInfo?> {
        return WorkManager.getInstance(context)
            .getWorkInfoByIdFlow(workId)
    }

    /**
     * Cancels scheduled financial sync tasks if needed.
     */
    fun cancelSync(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
        Log.i(TAG, "Cancelled daily financial data sync work.")
    }
}
