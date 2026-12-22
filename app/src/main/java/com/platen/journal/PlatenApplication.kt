package com.platen.journal

import android.app.Application
import com.platen.journal.data.manuscript.MonthEndWorker

class PlatenApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        MonthEndWorker.scheduleDailyCheck(this)
    }
}
