package org.miryolove.miryonotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.miryolove.miryonotes.data.NoteFormat
import org.miryolove.miryonotes.util.FileNames

class NoteFormatTest {

    @Test
    fun detectsFormatByFileName() {
        assertEquals(NoteFormat.TXT, NoteFormat.fromFileName("список.txt"))
        assertEquals(NoteFormat.MD, NoteFormat.fromFileName("README.md"))
        assertEquals(NoteFormat.MD, NoteFormat.fromFileName("Заметка.MD"))
        assertEquals(NoteFormat.MD, NoteFormat.fromFileName("notes.markdown"))
        assertEquals(NoteFormat.TXT, NoteFormat.fromFileName("без-расширения"))
        assertEquals(NoteFormat.TXT, NoteFormat.fromFileName(""))
        assertEquals(NoteFormat.TXT, NoteFormat.fromFileName(null))
    }

    @Test
    fun detectsFormatByMimeType() {
        assertEquals(NoteFormat.MD, NoteFormat.fromMimeType("text/markdown"))
        assertEquals(NoteFormat.MD, NoteFormat.fromMimeType("text/x-markdown"))
        assertEquals(NoteFormat.TXT, NoteFormat.fromMimeType("text/plain"))
        assertEquals(NoteFormat.TXT, NoteFormat.fromMimeType(null))
    }

    @Test
    fun buildsSafeFileNames() {
        assertEquals("Моя заметка.md", FileNames.fileName("Моя заметка", NoteFormat.MD))
        assertEquals("Заметка.txt", FileNames.fileName("   ", NoteFormat.TXT))

        val sanitized = FileNames.sanitizeTitle("план/встречи: 2026*?")
        assertFalse(sanitized.contains("/"))
        assertFalse(sanitized.contains(":"))
        assertFalse(sanitized.contains("*"))
        assertFalse(sanitized.contains("?"))
        assertEquals("план встречи 2026", sanitized)
    }

    @Test
    fun derivesTitleFromFileName() {
        assertEquals("Заметка", FileNames.titleFromFileName("Заметка.md"))
        assertEquals("План", FileNames.titleFromFileName("/storage/emulated/0/Documents/План.txt"))
        assertEquals(FileNames.IMPORTED, FileNames.titleFromFileName(".txt"))
        assertEquals(FileNames.IMPORTED, FileNames.titleFromFileName(""))
    }
}
