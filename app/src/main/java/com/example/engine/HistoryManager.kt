package com.example.engine

data class HistoryEntry(
    val id: Int,
    val label: String,
    val timestamp: Long = System.currentTimeMillis(),
    val document: StudioDocument,
)

class HistoryManager(private val maxEntries: Int = 35) {
    private val entries = mutableListOf<HistoryEntry>()
    private var cursor = -1
    private var nextId = 1

    val canUndo: Boolean get() = cursor > 0
    val canRedo: Boolean get() = cursor in 0 until (entries.size - 1)
    val currentIndex: Int get() = cursor
    val timeline: List<HistoryEntry> get() = entries.toList()

    fun reset(initial: StudioDocument, label: String = "Open Project") {
        entries.clear()
        nextId = 1
        entries.add(HistoryEntry(id = nextId++, label = label, document = initial))
        cursor = 0
    }

    fun push(document: StudioDocument, label: String) {
        if (cursor < entries.lastIndex) {
            entries.subList(cursor + 1, entries.size).clear()
        }
        entries.add(HistoryEntry(id = nextId++, label = label, document = document))
        if (entries.size > maxEntries) {
            entries.removeAt(0)
        } else {
            cursor++
        }
        cursor = entries.lastIndex
    }

    fun undo(): StudioDocument? {
        if (!canUndo) return null
        cursor--
        return entries[cursor].document
    }

    fun redo(): StudioDocument? {
        if (!canRedo) return null
        cursor++
        return entries[cursor].document
    }

    fun jumpTo(index: Int): StudioDocument? {
        if (index !in entries.indices) return null
        cursor = index
        return entries[cursor].document
    }
}
