package com.platen.journal.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SheetEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PlatenDatabase : RoomDatabase() {
    abstract fun sheetDao(): SheetDao

    companion object {
        @Volatile
        private var INSTANCE: PlatenDatabase? = null

        fun getInstance(context: Context): PlatenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlatenDatabase::class.java,
                    "platen_journal.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
