package com.platen.journal.data.repository

import android.content.Context
import com.platen.journal.data.local.PaperTheme
import com.platen.journal.data.local.PlatenDatabase
import com.platen.journal.data.local.PreferencesRepository
import com.platen.journal.data.local.SheetEntity
import com.platen.journal.data.local.SyncStatus
import com.platen.journal.data.manuscript.MonthlyManuscript
import com.platen.journal.data.manuscript.MonthlyPdfGenerator
import com.platen.journal.data.sync.SheetSyncWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

class JournalRepository(private val context: Context) {

    private val db = PlatenDatabase.getInstance(context)
    private val dao = db.sheetDao()
    private val prefsRepo = PreferencesRepository(context)

    fun currentEpochDay(): Long = LocalDate.now().toEpochDay()

    fun observeSheet(epochDay: Long): Flow<SheetEntity?> = dao.observeSheet(epochDay)

    fun observeAllSheets(): Flow<List<SheetEntity>> = dao.observeAllSheets()

    suspend fun ensureTodaySheet(): SheetEntity {
        val today = currentEpochDay()
        val existing = dao.getSheet(today)
        if (existing != null) return existing

        val defaultTheme = prefsRepo.preferences.first().defaultTheme
        val fresh = SheetEntity(
            dateEpochDay = today,
            content = "",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING.name,
            themeMode = defaultTheme.name
        )
        dao.upsert(fresh)
        // A new day rolled over — trigger background cloud archive for previous pending sheets
        SheetSyncWorker.enqueue(context)
        return fresh
    }

    suspend fun saveSheetContent(epochDay: Long, content: String) {
        val existing = dao.getSheet(epochDay)
        val now = System.currentTimeMillis()
        val updated = existing?.copy(
            content = content,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING.name
        ) ?: SheetEntity(
            dateEpochDay = epochDay,
            content = content,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING.name,
            themeMode = PaperTheme.DAY.name
        )
        dao.upsert(updated)
    }

    suspend fun updateSheetTheme(epochDay: Long, theme: PaperTheme) {
        val existing = dao.getSheet(epochDay) ?: return
        dao.upsert(existing.copy(themeMode = theme.name, updatedAt = System.currentTimeMillis()))
    }

    suspend fun compileCurrentMonthPdf(): File {
        val ym = YearMonth.now()
        val sheets = dao.getSheetsInRange(ym.atDay(1).toEpochDay(), ym.atEndOfMonth().toEpochDay())
        return MonthlyPdfGenerator.generateForMonth(context, ym, sheets)
    }

    fun listMonthlyManuscripts(): List<MonthlyManuscript> = MonthlyPdfGenerator.listManuscripts(context)

    suspend fun exportAllAsPlainText(): String {
        val sheets = dao.getAllSheetsSnapshot()
        return buildString {
            for (sheet in sheets) {
                if (sheet.content.isBlank()) continue
                appendLine("=== ${LocalDate.ofEpochDay(sheet.dateEpochDay)} ===")
                appendLine(sheet.content)
                appendLine()
            }
        }
    }
}
