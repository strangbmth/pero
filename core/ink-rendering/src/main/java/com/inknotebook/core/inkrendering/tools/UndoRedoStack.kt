package com.inknotebook.core.inkrendering.tools

import com.inknotebook.core.data.model.PageEmbed
import com.inknotebook.core.data.model.StoredStroke

data class PageHistorySnapshot(
    val strokes: List<StoredStroke>,
    val embeds: List<PageEmbed>
)

/**
 * Bounded per-page Undo/Redo stack storing reversible snapshots of strokes and embeds.
 */
class UndoRedoStack(
    private val maxHistorySize: Int = 50
) {
    private data class Entry(
        val before: PageHistorySnapshot,
        val after: PageHistorySnapshot
    )

    private val undoEntries = ArrayDeque<Entry>()
    private val redoEntries = ArrayDeque<Entry>()

    val canUndo: Boolean get() = undoEntries.isNotEmpty()
    val canRedo: Boolean get() = redoEntries.isNotEmpty()

    fun record(before: PageHistorySnapshot, after: PageHistorySnapshot) {
        if (before == after) return
        if (undoEntries.size >= maxHistorySize) {
            undoEntries.removeFirst()
        }
        undoEntries.addLast(Entry(before, after))
        redoEntries.clear()
    }

    fun undo(): PageHistorySnapshot? {
        val entry = undoEntries.removeLastOrNull() ?: return null
        redoEntries.addLast(entry)
        return entry.before
    }

    fun redo(): PageHistorySnapshot? {
        val entry = redoEntries.removeLastOrNull() ?: return null
        undoEntries.addLast(entry)
        return entry.after
    }

    fun clear() {
        undoEntries.clear()
        redoEntries.clear()
    }
}
