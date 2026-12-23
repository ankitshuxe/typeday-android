package com.typeday.journal.ui.typewriter

data class WrappedLine(
    val text: String,
    val startIndexInSource: Int
)

data class TypewriterDocumentLayout(
    val lines: List<WrappedLine>,
    val cursorLine: Int,
    val cursorCol: Int,
    val maxCols: Int
) {
    val isNearMargin: Boolean get() = cursorCol >= (maxCols - 6).coerceAtLeast(1)
    val isAtMargin: Boolean get() = cursorCol >= (maxCols - 1).coerceAtLeast(1)
}

object TypewriterLayoutEngine {

    fun layout(text: String, selectionIndex: Int, maxCols: Int): TypewriterDocumentLayout {
        val safeCols = maxCols.coerceAtLeast(16)
        val clampedCursor = selectionIndex.coerceIn(0, text.length)
        val lines = mutableListOf<WrappedLine>()

        var idx = 0
        val paragraphs = text.split("\n")
        for (pIndex in paragraphs.indices) {
            val paragraph = paragraphs[pIndex]
            if (paragraph.isEmpty()) {
                lines.add(WrappedLine("", idx))
            } else {
                var offset = 0
                while (offset < paragraph.length) {
                    val remaining = paragraph.length - offset
                    if (remaining <= safeCols) {
                        lines.add(WrappedLine(paragraph.substring(offset), idx + offset))
                        offset = paragraph.length
                    } else {
                        val slice = paragraph.substring(offset, offset + safeCols)
                        val spaceBreak = slice.lastIndexOf(' ')
                        val take = if (spaceBreak > safeCols / 3) spaceBreak + 1 else safeCols
                        lines.add(WrappedLine(paragraph.substring(offset, offset + take), idx + offset))
                        offset += take
                    }
                }
            }
            idx += paragraph.length
            if (pIndex < paragraphs.lastIndex) {
                idx += 1 // account for '\n'
            }
        }

        if (lines.isEmpty()) {
            lines.add(WrappedLine("", 0))
        }

        var cursorLine = lines.lastIndex
        var cursorCol = lines.last().text.length
        for (i in lines.indices) {
            val line = lines[i]
            val lineEnd = line.startIndexInSource + line.text.length
            val isSoftWrapped = i + 1 < lines.size && lines[i + 1].startIndexInSource == lineEnd
            val matchesLine = if (isSoftWrapped) {
                clampedCursor >= line.startIndexInSource && clampedCursor < lineEnd
            } else {
                clampedCursor >= line.startIndexInSource && clampedCursor <= lineEnd
            }
            if (matchesLine) {
                cursorLine = i
                cursorCol = (clampedCursor - line.startIndexInSource).coerceIn(0, safeCols)
                break
            }
        }

        return TypewriterDocumentLayout(
            lines = lines,
            cursorLine = cursorLine,
            cursorCol = cursorCol,
            maxCols = safeCols
        )
    }
}
