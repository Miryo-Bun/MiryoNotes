package org.miryolove.miryonotes

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.miryolove.miryonotes.data.NoteFormat
import org.miryolove.miryonotes.data.NoteRepository

class NoteRepositoryTest {

    private fun repository(
        noteDao: FakeNoteDao = FakeNoteDao(),
        versionDao: FakeVersionDao = FakeVersionDao()
    ) = NoteRepository(noteDao, versionDao)

    @Test
    fun createsNoteWithFormatAndTimestamps() = runTest {
        val dao = FakeNoteDao()
        val repo = repository(noteDao = dao)

        val id = repo.createNote(title = "План", content = "Текст", format = NoteFormat.MD)
        val note = repo.getNote(id)

        assertNotNull(note)
        assertEquals("План", note?.title)
        assertEquals(NoteFormat.MD, note?.noteFormat)
        assertTrue((note?.updatedAt ?: 0L) > 0L)
        assertEquals(1, dao.notes.value.size)
    }

    @Test
    fun savingChangedTextStoresPreviousVersionOnce() = runTest {
        val versionDao = FakeVersionDao()
        val repo = repository(versionDao = versionDao)

        val id = repo.createNote(title = "Заметка", content = "Первый текст", format = NoteFormat.TXT)
        repo.saveNote(id, "Заметка", "Второй текст")

        val note = repo.getNote(id)
        assertEquals("Второй текст", note?.content)

        val versions = versionDao.itemsFor(id)
        assertEquals(1, versions.size)
        assertEquals("Первый текст", versions.first().content)

        // Saving identical text must not create a duplicate revision.
        repo.saveNote(id, "Заметка", "Второй текст")
        assertEquals(1, versionDao.itemsFor(id).size)
    }

    @Test
    fun archivingHidesNoteFromActiveList() = runTest {
        val repo = repository()
        val id = repo.createNote(title = "Архивная", content = "текст", format = NoteFormat.TXT)

        repo.setArchived(id, true)
        assertTrue(repo.getNote(id)?.archived == true)

        repo.setArchived(id, false)
        assertTrue(repo.getNote(id)?.archived == false)
    }

    @Test
    fun deleteThenRestoreKeepsContentAndId() = runTest {
        val repo = repository()
        val id = repo.createNote(title = "Важное", content = "не потерять", format = NoteFormat.TXT)
        val copy = repo.getNote(id)!!

        repo.delete(id)
        assertEquals(null, repo.getNote(id))

        repo.restore(copy)
        val restored = repo.getNote(id)
        assertEquals(id, restored?.id)
        assertEquals("не потерять", restored?.content)
    }

    @Test
    fun importDerivesTitleFromFileName() = runTest {
        val repo = repository()
        val id = repo.importNote("Список покупок.md", "# Список", NoteFormat.MD)
        val note = repo.getNote(id)

        assertEquals("Список покупок", note?.title)
        assertEquals(NoteFormat.MD, note?.noteFormat)
    }
}
