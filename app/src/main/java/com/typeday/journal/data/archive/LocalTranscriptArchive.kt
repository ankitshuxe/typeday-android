package com.typeday.journal.data.archive

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.typeday.journal.data.local.SheetEntity
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CompiledMonth(
    val yearMonth: YearMonth,
    val file: File,
    val title: String
)

/**
 * Manages 100% offline local file archiving in the user-visible Documents/TypeDay/ folder
 * and automatic end-of-month compilation into a single "Month YYYY.txt" file.
 */
object LocalTranscriptArchive {

    private const val FOLDER_NAME = "TypeDay"

    fun compiledMonthsDir(context: Context): File {
        return File(context.filesDir, "compiled_months").apply {
            if (!exists()) mkdirs()
        }
    }

    fun listCompiledMonths(context: Context): List<CompiledMonth> {
        val dir = compiledMonthsDir(context)
        val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
        return dir.listFiles { file -> file.extension.equals("txt", ignoreCase = true) }
            ?.mapNotNull { file ->
                val ym = runCatching { YearMonth.parse(file.nameWithoutExtension) }.getOrNull()
                    ?: return@mapNotNull null
                CompiledMonth(
                    yearMonth = ym,
                    file = file,
                    title = ym.format(formatter)
                )
            }
            ?.sortedByDescending { it.yearMonth }
            ?: emptyList()
    }

    fun hasCompiledMonth(context: Context, yearMonth: YearMonth): Boolean {
        return File(compiledMonthsDir(context), "${yearMonth}.txt").exists()
    }

    fun saveDailyTranscript(context: Context, sheet: SheetEntity) {
        if (sheet.content.isBlank()) return
        val date = LocalDate.ofEpochDay(sheet.dateEpochDay)
        val fileName = "$date.txt"
        val header = date.format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy", Locale.getDefault()))
            .uppercase(Locale.getDefault())
        val body = buildString {
            appendLine(header)
            appendLine("-".repeat(header.length))
            appendLine()
            appendLine(sheet.content)
        }
        writeTextToPublicFolder(context, fileName, body)
    }

    fun compileMonth(
        context: Context,
        yearMonth: YearMonth,
        sheets: List<SheetEntity>
    ): File {
        val nonEmpty = sheets.filter { it.content.isNotBlank() }.sortedBy { it.dateEpochDay }
        val monthTitle = yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
        val compiledFileName = "$monthTitle.txt"

        val body = buildString {
            appendLine("TYPEDAY — ${monthTitle.uppercase(Locale.getDefault())}")
            appendLine("=".repeat(40))
            appendLine()
            if (nonEmpty.isEmpty()) {
                appendLine("No entries recorded this month.")
            } else {
                val dayFmt = DateTimeFormatter.ofPattern("EEE, MMM dd", Locale.getDefault())
                for (sheet in nonEmpty) {
                    val date = LocalDate.ofEpochDay(sheet.dateEpochDay)
                    appendLine("=== ${date.format(dayFmt).uppercase(Locale.getDefault())} ===")
                    appendLine(sheet.content)
                    appendLine()
                }
            }
        }

        // Write compiled "Month YYYY.txt" to user-visible Documents/TypeDay/
        writeTextToPublicFolder(context, compiledFileName, body)

        // Remove individual daily YYYY-MM-*.txt files for this month to save space
        deleteDailyFilesForMonth(context, yearMonth)

        // Mirror inside app filesDir for instant FolioArchive listing & FileProvider sharing
        val internalFile = File(compiledMonthsDir(context), "${yearMonth}.txt")
        internalFile.writeText(body)
        return internalFile
    }

    private fun writeTextToPublicFolder(context: Context, fileName: String, content: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val relativePath = "${Environment.DIRECTORY_DOCUMENTS}/$FOLDER_NAME/"

            // Remove existing file with same name so we overwrite cleanly without "(1)" duplicates
            val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
            val selectionArgs = arrayOf(relativePath, fileName)
            runCatching {
                resolver.query(collection, arrayOf(MediaStore.MediaColumns._ID), selection, selectionArgs, null)
                    ?.use { cursor ->
                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(0)
                            val uri = ContentUris.withAppendedId(collection, id)
                            resolver.delete(uri, null, null)
                        }
                    }
            }

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val uri = resolver.insert(collection, values) ?: return
            runCatching {
                resolver.openOutputStream(uri)?.use { os ->
                    os.write(content.toByteArray(Charsets.UTF_8))
                }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
        } else {
            val dir = legacyPublicDir(context)
            runCatching {
                File(dir, fileName).writeText(content)
            }
        }
    }

    private fun deleteDailyFilesForMonth(context: Context, yearMonth: YearMonth) {
        val prefix = "$yearMonth-" // e.g., "2026-11-"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val relativePath = "${Environment.DIRECTORY_DOCUMENTS}/$FOLDER_NAME/"
            val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
            val selectionArgs = arrayOf(relativePath, "$prefix%.txt")
            runCatching {
                resolver.query(collection, arrayOf(MediaStore.MediaColumns._ID), selection, selectionArgs, null)
                    ?.use { cursor ->
                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(0)
                            val uri = ContentUris.withAppendedId(collection, id)
                            resolver.delete(uri, null, null)
                        }
                    }
            }
        } else {
            val dir = legacyPublicDir(context)
            dir.listFiles { file ->
                file.name.startsWith(prefix) && file.extension.equals("txt", ignoreCase = true)
            }?.forEach { it.delete() }
        }
    }

    @Suppress("DEPRECATION")
    private fun legacyPublicDir(context: Context): File {
        val publicDocs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val target = File(publicDocs, FOLDER_NAME)
        if (target.exists() || target.mkdirs()) {
            return target
        }
        return File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), FOLDER_NAME).apply {
            if (!exists()) mkdirs()
        }
    }
}
