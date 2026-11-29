package org.miryolove.miryonotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.miryolove.miryonotes.util.FileNames
import org.miryolove.miryonotes.util.NoteText

class NoteTextTest {

    @Test
    fun displayTitleFallsBackToPlaceholder() {
        assertEquals(FileNames.UNTITLED, NoteText.displayTitle("   "))
        assertEquals("Покупки", NoteText.displayTitle("  Покупки "))
    }

    @Test
    fun snippetCollapsesWhitespaceAndTruncates() {
        assertEquals("первая строка вторая строка", NoteText.snippet("первая строка\n\n  вторая строка"))
        val long = "а".repeat(200)
        val snippet = NoteText.snippet(long, 50)
        assertTrue(snippet.endsWith("…"))
        assertEquals(51, snippet.length)
    }

    @Test
    fun countsWords() {
        assertEquals(3, NoteText.wordCount("привет   мир\nтест"))
        assertEquals(0, NoteText.wordCount("   "))
    }

    @Test
    fun russianPlurals() {
        assertEquals("1 слово", NoteText.wordsLabel(1))
        assertEquals("2 слова", NoteText.wordsLabel(2))
        assertEquals("5 слов", NoteText.wordsLabel(5))
        assertEquals("11 слов", NoteText.wordsLabel(11))
        assertEquals("21 слово", NoteText.wordsLabel(21))

        assertEquals("1 заметка", NoteText.notesLabel(1))
        assertEquals("3 заметки", NoteText.notesLabel(3))
        assertEquals("11 заметок", NoteText.notesLabel(11))
    }
}
