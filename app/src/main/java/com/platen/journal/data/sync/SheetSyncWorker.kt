package com.platen.journal.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.platen.journal.data.local.PlatenDatabase
import com.platen.journal.data.local.PreferencesRepository
import com.platen.journal.data.local.SyncStatus
import com.platen.journal.data.remote.SupabaseSyncManager
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class SheetSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val syncManager = SupabaseSyncManager()
        if (!syncManager.isConfigured) {
            return Result.success()
        }

        val db = PlatenDatabase.getInstance(applicationContext)
        val prefs = PreferencesRepository(applicationContext)
        val deviceId = prefs.ensureDeviceId()
        val todayEpochDay = LocalDate.now().toEpochDay()

        val pending = db.sheetDao().getPendingArchiveSheets(todayEpochDay)
        if (pending.isEmpty()) return Result.success()

        var anyFailed = false
        for (sheet in pending) {
            val res = syncManager.upsertSheet(deviceId, sheet)
            if (res.isSuccess) {
                db.sheetDao().updateSyncStatus(sheet.dateEpochDay, SyncStatus.SYNCED.name)
            } else {
                anyFailed = true
            }
        }

        if (!anyFailed) {
            prefs.setLastSync(System.currentTimeMillis())
        }

        return if (anyFailed) Result.retry() else Result.success()
    }

    companion object {
        private const val UNIQUE_SYNC_WORK = "platen_cloud_archive_sync"

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<SheetSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_SYNC_WORK,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
