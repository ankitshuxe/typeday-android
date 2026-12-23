package com.typeday.journal.data.repository

import android.content.Context
import com.typeday.journal.data.archive.CompiledMonth
import com.typeday.journal.data.archive.LocalTranscriptArchive
import com.typeday.journal.data.local.PaperTheme
import com.typeday.journal.data.local.TypeDayDatabase
import com.typeday.journal.data.local.PreferencesRepository
import com.typeday.journal.data.local.SheetEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

class JournalRepository(private val context: Context) {

    private val db = TypeDayDatabase.getInstance(context)
    private val dao = db.sheetDao()
    private val prefsRepo = PreferencesRepository(context)

    suspend fun currentJournalDate(): LocalDate {
        val dayStartHour = prefsRepo.preferences.first().dayStartHour.coerceIn(0, 5)
        return LocalDateTime.now().minusHours(dayStartHour.toLong()).toLocalDate()
    }

    suspend fun currentEpochDay(): Long = currentJournalDate().toEpochDay()

    fun observeSheet(epochDay: Long): Flow<SheetEntity?> = dao.observeSheet(epochDay)

    suspend fun getSheet(epochDay: Long): SheetEntity? = dao.getSheet(epochDay)

    fun observeAllSheets(): Flow<List<SheetEntity>> = dao.observeAllSheets()

    suspend fun ensureTodaySheet(): SheetEntity {
        val today = currentJournalDate()
        val todayEpoch = today.toEpochDay()

        // Archive any previous days' scripts to Documents/TypeDay/ and compile any completed past months
        archivePastDaysAndCompletedMonths(today)

        val existing = dao.getSheet(todayEpoch)
        if (existing != null) return existing

        val defaultTheme = prefsRepo.preferences.first().defaultTheme
        val fresh = SheetEntity(
            dateEpochDay = todayEpoch,
            content = "",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            archivedToFolder = false,
            themeMode = defaultTheme.name
        )
        dao.upsert(fresh)
        return fresh
    }

    suspend fun archivePastDaysAndCompletedMonths(todayOverride: LocalDate? = null) {
        val today = todayOverride ?: currentJournalDate()
        val todayEpoch = today.toEpochDay()
        val unarchived = dao.getUnarchivedPastSheets(todayEpoch)
        for (past in unarchived) {
            LocalTranscriptArchive.saveDailyTranscript(context, past)
            dao.markArchivedToFolder(past.dateEpochDay)
        }

        // Catch-up: compile any past months that have non-blank sheets and haven't been compiled yet
        val currentMonth = YearMonth.from(today)
        val allSheets = dao.getAllSheetsSnapshot()
        val pastMonthsWithContent = allSheets
            .filter { it.content.isNotBlank() }
            .map { YearMonth.from(LocalDate.ofEpochDay(it.dateEpochDay)) }
            .filter { it.isBefore(currentMonth) }
            .distinct()

        for (ym in pastMonthsWithContent) {
            if (!LocalTranscriptArchive.hasCompiledMonth(context, ym)) {
                val monthSheets = dao.getSheetsInRange(ym.atDay(1).toEpochDay(), ym.atEndOfMonth().toEpochDay())
                LocalTranscriptArchive.compileMonth(context, ym, monthSheets)
            }
        }

        // On the last day of the month (28, 29, 30, or 31), compile the current month automatically
        if (today.dayOfMonth == currentMonth.lengthOfMonth() && !LocalTranscriptArchive.hasCompiledMonth(context, currentMonth)) {
            val monthSheets = dao.getSheetsInRange(currentMonth.atDay(1).toEpochDay(), currentMonth.atEndOfMonth().toEpochDay())
            if (monthSheets.any { it.content.isNotBlank() }) {
                LocalTranscriptArchive.compileMonth(context, currentMonth, monthSheets)
            }
        }
    }

    suspend fun saveSheetContent(epochDay: Long, content: String) {
        val existing = dao.getSheet(epochDay)
        val now = System.currentTimeMillis()
        val updated = existing?.copy(
            content = content,
            updatedAt = now,
            archivedToFolder = false
        ) ?: SheetEntity(
            dateEpochDay = epochDay,
            content = content,
            createdAt = now,
            updatedAt = now,
            archivedToFolder = false,
            themeMode = PaperTheme.DAY.name
        )
        dao.upsert(updated)
    }

    suspend fun updateSheetTheme(epochDay: Long, theme: PaperTheme) {
        val existing = dao.getSheet(epochDay) ?: return
        dao.upsert(existing.copy(themeMode = theme.name, updatedAt = System.currentTimeMillis()))
    }

    suspend fun compileCurrentMonthTranscripts(): File {
        val ym = YearMonth.now()
        val sheets = dao.getSheetsInRange(ym.atDay(1).toEpochDay(), ym.atEndOfMonth().toEpochDay())
        return LocalTranscriptArchive.compileMonth(context, ym, sheets)
    }

    fun listCompiledMonths(): List<CompiledMonth> = LocalTranscriptArchive.listCompiledMonths(context)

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
