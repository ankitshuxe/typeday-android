package com.platen.journal.data.manuscript

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.platen.journal.MainActivity
import com.platen.journal.data.local.PlatenDatabase
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

class MonthEndWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val today = LocalDate.now()
        val currentMonth = YearMonth.from(today)
        val isLastDayOfMonth = today.dayOfMonth == currentMonth.lengthOfMonth()

        if (!isLastDayOfMonth) {
            return Result.success()
        }

        val db = PlatenDatabase.getInstance(applicationContext)
        val startEpoch = currentMonth.atDay(1).toEpochDay()
        val endEpoch = currentMonth.atEndOfMonth().toEpochDay()
        val sheets = db.sheetDao().getSheetsInRange(startEpoch, endEpoch)

        MonthlyPdfGenerator.generateForMonth(applicationContext, currentMonth, sheets)
        postManuscriptNotification(currentMonth)

        return Result.success()
    }

    private fun postManuscriptNotification(yearMonth: YearMonth) {
        val channelId = "platen_monthly_manuscript"
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            channelId,
            "Monthly Manuscripts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "End-of-month compiled typewriter booklet notifications"
        }
        nm.createNotificationChannel(channel)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val monthName = yearMonth.format(DateTimeFormatter.ofPattern("MMMM", Locale.getDefault()))
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_archive", true)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            yearMonth.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle("Your $monthName manuscript is ready")
            .setContentText("Every page you typed this month has been bound into a PDF folio.")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(yearMonth.hashCode(), notification)
    }

    companion object {
        private const val UNIQUE_MONTH_END_WORK = "platen_month_end_check"

        fun scheduleDailyCheck(context: Context) {
            val request = PeriodicWorkRequestBuilder<MonthEndWorker>(12, TimeUnit.HOURS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_MONTH_END_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
