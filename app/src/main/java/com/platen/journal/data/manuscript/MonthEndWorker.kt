package com.platen.journal.data.manuscript

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.platen.journal.data.repository.JournalRepository
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * 100% offline background worker that runs periodically to:
 * 1. Save any previous day's script locally into Documents/TypeDay/.
 * 2. On the last day of the month (28, 29, 30, or 31), compile that month's
 *    transcripts into a single "Month YYYY.txt" file to save space.
 */
class MonthEndWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = JournalRepository(applicationContext)
        repo.archivePastDaysAndCompletedMonths(LocalDate.now())
        return Result.success()
    }

    companion object {
        private const val UNIQUE_MONTH_END_WORK = "platen_month_end_check"

        fun scheduleDailyCheck(context: Context) {
            val request = PeriodicWorkRequestBuilder<MonthEndWorker>(6, TimeUnit.HOURS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_MONTH_END_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
