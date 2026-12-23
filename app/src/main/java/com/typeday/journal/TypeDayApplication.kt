package com.typeday.journal

import android.app.Application
import com.typeday.journal.data.manuscript.MonthEndWorker

class TypeDayApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        MonthEndWorker.scheduleDailyCheck(this)
    }
}
