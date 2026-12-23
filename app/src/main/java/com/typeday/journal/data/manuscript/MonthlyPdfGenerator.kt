package com.typeday.journal.data.manuscript

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.typeday.journal.R
import com.typeday.journal.data.local.SheetEntity
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class MonthlyManuscript(
    val yearMonth: YearMonth,
    val file: File,
    val title: String
)

object MonthlyPdfGenerator {

    private const val PAGE_WIDTH = 595   // A4 @ 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 56f
    private const val MARGIN_TOP = 72f
    private const val MARGIN_BOTTOM = 68f

    fun manuscriptsDir(context: Context): File {
        return File(context.filesDir, "manuscripts").apply {
            if (!exists()) mkdirs()
        }
    }

    fun listManuscripts(context: Context): List<MonthlyManuscript> {
        val dir = manuscriptsDir(context)
        val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
        return dir.listFiles { file -> file.extension.equals("pdf", ignoreCase = true) }
            ?.mapNotNull { file ->
                val ym = runCatching { YearMonth.parse(file.nameWithoutExtension) }.getOrNull()
                    ?: return@mapNotNull null
                MonthlyManuscript(
                    yearMonth = ym,
                    file = file,
                    title = ym.format(formatter)
                )
            }
            ?.sortedByDescending { it.yearMonth }
            ?: emptyList()
    }

    fun generateForMonth(
        context: Context,
        yearMonth: YearMonth,
        sheets: List<SheetEntity>
    ): File {
        val nonEmpty = sheets.filter { it.content.isNotBlank() }
        val doc = PdfDocument()
        val typeface = ResourcesCompat.getFont(context, R.font.typewriter_mono) ?: Typeface.MONOSPACE

        val bgPaint = Paint().apply { color = Color.rgb(245, 241, 232) }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 11f
            color = Color.rgb(110, 105, 98)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 20f
            color = Color.rgb(34, 32, 30)
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 12f
            color = Color.rgb(92, 86, 78)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 11.5f
            color = Color.rgb(30, 29, 27)
        }

        val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
        val dayFormatter = DateTimeFormatter.ofPattern("EEE, MMM dd", Locale.getDefault())
        val maxLineWidth = PAGE_WIDTH - MARGIN_X * 2
        val lineHeight = 18f

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        // Cover header on page 1
        var y = MARGIN_TOP
        canvas.drawText("TYPEDAY FOLIO", MARGIN_X, y, headerPaint)
        y += 28f
        canvas.drawText(yearMonth.format(monthFormatter).uppercase(Locale.getDefault()), MARGIN_X, y, titlePaint)
        y += 36f

        fun newPage() {
            doc.finishPage(page)
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)
            y = MARGIN_TOP
            canvas.drawText("TYPEDAY · $pageNumber", MARGIN_X, PAGE_HEIGHT - 28f, headerPaint)
        }

        if (nonEmpty.isEmpty()) {
            canvas.drawText("No pages written this month.", MARGIN_X, y, bodyPaint)
        } else {
            for (sheet in nonEmpty) {
                if (y > PAGE_HEIGHT - MARGIN_BOTTOM - 48f) newPage()
                val dateLabel = LocalDate.ofEpochDay(sheet.dateEpochDay)
                    .format(dayFormatter)
                    .uppercase(Locale.getDefault())
                canvas.drawText(dateLabel, MARGIN_X, y, datePaint)
                y += 22f

                val wrappedLines = wrapTypewriterLines(sheet.content, bodyPaint, maxLineWidth)
                for (line in wrappedLines) {
                    if (y > PAGE_HEIGHT - MARGIN_BOTTOM) newPage()
                    drawInkedLine(canvas, line, MARGIN_X, y, bodyPaint, sheet.dateEpochDay)
                    y += lineHeight
                }
                y += 24f
            }
        }

        doc.finishPage(page)

        val outFile = File(manuscriptsDir(context), "${yearMonth}.pdf")
        FileOutputStream(outFile).use { fos ->
            doc.writeTo(fos)
        }
        doc.close()
        return outFile
    }

    private fun drawInkedLine(
        canvas: android.graphics.Canvas,
        line: String,
        startX: Float,
        baselineY: Float,
        paint: Paint,
        seedBase: Long
    ) {
        var x = startX
        val charAdvance = paint.measureText("M")
        for (i in line.indices) {
            val ch = line[i]
            if (ch != ' ') {
                val hash = abs((seedBase * 31L + i * 17L + ch.code * 13L).hashCode())
                val alpha = 195 + (hash % 61) // 195..255 subtle ink uncertainty
                val dy = ((hash % 7) - 3) * 0.14f
                paint.alpha = alpha
                canvas.drawText(ch.toString(), x, baselineY + dy, paint)
            }
            x += charAdvance
        }
        paint.alpha = 255
    }

    private fun wrapTypewriterLines(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        val charAdvance = paint.measureText("M").coerceAtLeast(6f)
        val maxChars = (maxWidth / charAdvance).toInt().coerceAtLeast(20)
        for (rawParagraph in text.split("\n")) {
            if (rawParagraph.isEmpty()) {
                result.add("")
                continue
            }
            var remaining = rawParagraph
            while (remaining.length > maxChars) {
                val slice = remaining.substring(0, maxChars)
                val breakAt = slice.lastIndexOf(' ').takeIf { it > maxChars / 3 } ?: maxChars
                result.add(remaining.substring(0, breakAt).trimEnd())
                remaining = remaining.substring(breakAt).trimStart()
            }
            result.add(remaining)
        }
        return result
    }
}
