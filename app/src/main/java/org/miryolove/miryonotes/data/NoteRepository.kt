package org.miryolove.miryonotes.data

import kotlinx.coroutines.flow.Flow
import org.miryolove.miryonotes.data.db.NoteDao
import org.miryolove.miryonotes.data.db.NoteEntity
import org.miryolove.miryonotes.data.db.NoteVersionDao
import org.miryolove.miryonotes.data.db.NoteVersionEntity
import org.miryolove.miryonotes.util.FileNames

/**
 * Single source of truth for notes. Every mutation runs on the Room DAO's dispatcher
 * (Room suspend functions), so callers only need a coroutine scope.
 */
class NoteRepository(
    private val noteDao: NoteDao,
    private val versionDao: NoteVersionDao
) {

    val activeNotes: Flow<List<NoteEntity>> = noteDao.observeActive()
    val archivedNotes: Flow<List<NoteEntity>> = noteDao.observeArchived()
    val archivedCount: Flow<Int> = noteDao.observeArchivedCount()
    val recentlyOpened: Flow<List<NoteEntity>> = noteDao.observeRecentlyOpened()
    val recentlyModified: Flow<List<NoteEntity>> = noteDao.observeRecentlyModified()

    fun observeNote(id: Long): Flow<NoteEntity?> = noteDao.observeById(id)

    fun versions(id: Long): Flow<List<NoteVersionEntity>> = versionDao.observeForNote(id)

    suspend fun getNote(id: Long): NoteEntity? = noteDao.getById(id)

    suspend fun createNote(
        title: String = "",
        content: String = "",
        format: NoteFormat = NoteFormat.TXT
    ): Long {
        val now = System.currentTimeMillis()
        return noteDao.insert(
            NoteEntity(
                title = title,
                content = content,
                format = format.name,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun importNote(fileName: String, content: String, format: NoteFormat): Long {
        val title = FileNames.titleFromFileName(fileName)
        return createNote(title = title, content = content, format = format)
    }

    /**
     * Saves the current text. If the text actually changed, the previous revision is
     * stored first so it can be restored later from "История версий".
     */
    suspend fun saveNote(id: Long, title: String, content: String) {
        val current = noteDao.getById(id) ?: return
        if (current.title == title && current.content == content) return

        val hadText = current.title.isNotBlank() || current.content.isNotBlank()
        if (hadText) {
            val latest = versionDao.latestForNote(id)
            val alreadyStored = latest != null &&
                latest.title == current.title &&
                latest.content == current.content
            if (!alreadyStored) {
                versionDao.insert(
                    NoteVersionEntity(
                        noteId = id,
                        title = current.title,
                        content = current.content,
                        savedAt = current.updatedAt
                    )
                )
                versionDao.trim(id)
            }
        }

        noteDao.updateContent(id, title, content, System.currentTimeMillis())
    }

    suspend fun rename(id: Long, title: String) {
        noteDao.rename(id, title.trim(), System.currentTimeMillis())
    }

    suspend fun setArchived(id: Long, archived: Boolean) {
        noteDao.setArchived(id, archived, System.currentTimeMillis())
    }

    suspend fun markOpened(id: Long) {
        noteDao.touchOpened(id, System.currentTimeMillis())
    }

    suspend fun delete(id: Long) {
        noteDao.deleteById(id)
    }

    /** Restores a deleted note with its original id (used by the undo action). */
    suspend fun restore(note: NoteEntity) {
        noteDao.insert(note)
    }

    suspend fun clearVersions(id: Long) {
        versionDao.clearForNote(id)
    }
}
