package com.purepaper.writer.domain

/**
 * Smart text undo/redo stack with time-based & boundary-based coalescing so that
 * typing a sentence groups naturally instead of undoing one character at a time.
 */
class UndoRedoStack(
    private val maxStates: Int = 120,
    private val coalesceWindowMs: Long = 1200L,
) {
    data class TextSnapshot(
        val text: String,
        val cursor: Int,
        val timestamp: Long = System.currentTimeMillis(),
    )

    private val undoStack = ArrayDeque<TextSnapshot>()
    private val redoStack = ArrayDeque<TextSnapshot>()
    private var current: TextSnapshot = TextSnapshot("", 0, 0L)

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun reset(text: String, cursor: Int = text.length, timestamp: Long = System.currentTimeMillis()) {
        undoStack.clear()
        redoStack.clear()
        current = TextSnapshot(text, cursor.coerceIn(0, text.length), timestamp)
    }

    /**
     * Records a new text edit. Returns immediately if text did not change.
     */
    fun record(
        newText: String,
        newCursor: Int,
        timestamp: Long = System.currentTimeMillis(),
        forceBoundary: Boolean = false,
    ) {
        if (newText == current.text) {
            current = current.copy(cursor = newCursor.coerceIn(0, newText.length))
            return
        }

        val lengthDelta = kotlin.math.abs(newText.length - current.text.length)
        val shouldCoalesce = !forceBoundary &&
            undoStack.isNotEmpty() &&
            (timestamp - current.timestamp) <= coalesceWindowMs &&
            lengthDelta <= 2 &&
            !containsBoundaryBreak(current.text, newText)

        if (!shouldCoalesce) {
            undoStack.addLast(current)
            if (undoStack.size > maxStates) {
                undoStack.removeFirst()
            }
        }
        redoStack.clear()
        current = TextSnapshot(newText, newCursor.coerceIn(0, newText.length), timestamp)
    }

    fun undo(): TextSnapshot? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(current)
        current = undoStack.removeLast()
        return current
    }

    fun redo(): TextSnapshot? {
        if (redoStack.isEmpty()) return null
        undoStack.addLast(current)
        current = redoStack.removeLast()
        return current
    }

    private fun containsBoundaryBreak(oldText: String, newText: String): Boolean {
        if (newText.length == oldText.length + 1) {
            // Check if a newline was inserted
            val oldNl = oldText.count { it == '\n' }
            val newNl = newText.count { it == '\n' }
            if (newNl != oldNl) return true
        }
        return false
    }
}
