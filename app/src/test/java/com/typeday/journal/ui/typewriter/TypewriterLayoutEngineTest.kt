package com.typeday.journal.ui.typewriter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TypewriterLayoutEngineTest {

    @Test
    fun emptyText_placesCursorAtOrigin() {
        val layout = TypewriterLayoutEngine.layout("", 0, 30)
        assertEquals(1, layout.lines.size)
        assertEquals("", layout.lines[0].text)
        assertEquals(0, layout.cursorLine)
        assertEquals(0, layout.cursorCol)
        assertFalse(layout.isNearMargin)
        assertFalse(layout.isAtMargin)
    }

    @Test
    fun newlineParagraphs_trackCursorOnEmptyTrailingLine() {
        val text = "Hello\n"
        val layout = TypewriterLayoutEngine.layout(text, text.length, 30)
        assertEquals(2, layout.lines.size)
        assertEquals("Hello", layout.lines[0].text)
        assertEquals("", layout.lines[1].text)
        assertEquals(1, layout.cursorLine)
        assertEquals(0, layout.cursorCol)
    }

    @Test
    fun softWrappedLine_cursorAtStartOfSecondLineStaysOnSecondLine() {
        val text = "The quick brown fox jumps over"
        val layoutAtEnd = TypewriterLayoutEngine.layout(text, text.length, 20)
        assertEquals(2, layoutAtEnd.lines.size)
        assertEquals(1, layoutAtEnd.cursorLine)

        val secondLineStart = layoutAtEnd.lines[1].startIndexInSource
        val layoutAtWrapStart = TypewriterLayoutEngine.layout(text, secondLineStart, 20)
        assertEquals(1, layoutAtWrapStart.cursorLine)
        assertEquals(0, layoutAtWrapStart.cursorCol)
    }

    @Test
    fun marginFlags_activateNearAndAtMargin() {
        val near = TypewriterLayoutEngine.layout("a".repeat(24), 24, 30)
        assertTrue(near.isNearMargin)
        assertFalse(near.isAtMargin)

        val atLimit = TypewriterLayoutEngine.layout("a".repeat(29), 29, 30)
        assertTrue(atLimit.isNearMargin)
        assertTrue(atLimit.isAtMargin)
    }
}
