package com.purepaper.writer

import com.purepaper.writer.domain.UndoRedoStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoRedoStackTest {
    @Test
    fun coalescesRapidTypingAndSupportsUndoRedo() {
        val stack = UndoRedoStack(coalesceWindowMs = 1000L)
        stack.reset("", 0, timestamp = 0L)
        stack.record("你", 1, timestamp = 100L)
        stack.record("你好", 2, timestamp = 300L)
        stack.record("你好！", 3, timestamp = 500L)

        assertTrue(stack.canUndo)
        assertFalse(stack.canRedo)

        // All rapid keystrokes coalesced into a single undo step
        val undone = stack.undo()
        assertEquals("", undone?.text)
        assertNull(stack.undo())

        assertTrue(stack.canRedo)
        val redone = stack.redo()
        assertEquals("你好！", redone?.text)
    }

    @Test
    fun separatesStepsAfterTimeGapOrNewline() {
        val stack = UndoRedoStack(coalesceWindowMs = 500L)
        stack.reset("A", 1, timestamp = 0L)
        stack.record("AB", 2, timestamp = 100L)
        stack.record("AB\n", 3, timestamp = 200L)
        stack.record("AB\nC", 4, timestamp = 2000L)

        assertEquals("AB\n", stack.undo()?.text)
        assertEquals("AB", stack.undo()?.text)
        assertEquals("A", stack.undo()?.text)
    }
}
