package org.miryolove.miryonotes.util

/** Pure text helpers used by the list and the editor. Unit-tested. */
object NoteText {

    private val whitespace = Regex("\\s+")

    fun displayTitle(title: String): String = title.trim().ifBlank { FileNames.UNTITLED }

    fun snippet(content: String, maxLength: Int = 160): String {
        val flat = content.replace(whitespace, " ").trim()
        if (flat.length <= maxLength) return flat
        return flat.take(maxLength).trimEnd() + "…"
    }

    fun wordCount(content: String): Int =
        content.split(whitespace).count { it.isNotBlank() }

    fun charCount(content: String): Int = content.length

    fun wordsLabel(count: Int): String = when {
        count % 10 == 1 && count % 100 != 11 -> "$count слово"
        count % 10 in 2..4 && (count % 100 < 12 || count % 100 > 14) -> "$count слова"
        else -> "$count слов"
    }

    fun notesLabel(count: Int): String = when {
        count % 10 == 1 && count % 100 != 11 -> "$count заметка"
        count % 10 in 2..4 && (count % 100 < 12 || count % 100 > 14) -> "$count заметки"
        else -> "$count заметок"
    }
}
