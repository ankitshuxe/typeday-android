package com.typeday.journal.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SheetDao {

    @Query("SELECT * FROM sheets WHERE dateEpochDay = :epochDay LIMIT 1")
    fun observeSheet(epochDay: Long): Flow<SheetEntity?>

    @Query("SELECT * FROM sheets WHERE dateEpochDay = :epochDay LIMIT 1")
    suspend fun getSheet(epochDay: Long): SheetEntity?

    @Query("SELECT * FROM sheets ORDER BY dateEpochDay DESC")
    fun observeAllSheets(): Flow<List<SheetEntity>>

    @Query("SELECT * FROM sheets WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY dateEpochDay ASC")
    suspend fun getSheetsInRange(startEpochDay: Long, endEpochDay: Long): List<SheetEntity>

    @Query("SELECT * FROM sheets WHERE archivedToFolder = 0 AND dateEpochDay < :todayEpochDay ORDER BY dateEpochDay ASC")
    suspend fun getUnarchivedPastSheets(todayEpochDay: Long): List<SheetEntity>

    @Query("SELECT * FROM sheets ORDER BY dateEpochDay DESC")
    suspend fun getAllSheetsSnapshot(): List<SheetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(sheet: SheetEntity)

    @Query("UPDATE sheets SET archivedToFolder = 1 WHERE dateEpochDay = :epochDay")
    suspend fun markArchivedToFolder(epochDay: Long)
}
