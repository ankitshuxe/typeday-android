package com.platen.journal.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [SheetEntity::class],
    version = 2,
    exportSchema = false
)
abstract class PlatenDatabase : RoomDatabase() {
    abstract fun sheetDao(): SheetDao

    companion object {
        @Volatile
        private var INSTANCE: PlatenDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sheets_new (
                        dateEpochDay INTEGER NOT NULL PRIMARY KEY,
                        content TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        archivedToFolder INTEGER NOT NULL,
                        themeMode TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO sheets_new (dateEpochDay, content, createdAt, updatedAt, archivedToFolder, themeMode)
                    SELECT dateEpochDay, content, createdAt, updatedAt, 0, themeMode FROM sheets
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE sheets")
                db.execSQL("ALTER TABLE sheets_new RENAME TO sheets")
            }
        }

        fun getInstance(context: Context): PlatenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlatenDatabase::class.java,
                    "platen_journal.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
        }
    }
}
