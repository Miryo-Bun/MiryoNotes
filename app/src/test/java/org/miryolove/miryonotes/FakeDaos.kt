package org.miryolove.miryonotes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.miryolove.miryonotes.data.db.NoteDao
import org.miryolove.miryonotes.data.db.NoteEntity
import org.miryolove.miryonotes.data.db.NoteVersionDao
import org.miryolove.miryonotes.data.db.NoteVersionEntity

class FakeNoteDao : NoteDao {

    val notes = MutableStateFlow<List<NoteEntity>>(emptyList())
    private var nextId = 1L

    override fun observeActive(): Flow<List<NoteEntity>> =
        notes.map { list -> list.filter { !it.archived }.sortedByDescending { it.updatedAt } }

    override fun observeArchived(): Flow<List<NoteEntity>> =
        notes.map { list -> list.filter { it.archived }.sortedByDescending { it.updatedAt } }

    override fun observeRecentlyOpened(): Flow<List<NoteEntity>> =
        notes.map { list ->
            list.filter { !it.archived && it.lastOpenedAt != null }
                .sortedByDescending { it.lastOpenedAt }
        }

    override fun observeRecentlyModified(): Flow<List<NoteEntity>> =
        notes.map { list -> list.sortedByDescending { it.updatedAt } }

    override fun observeArchivedCount(): Flow<Int> =
        notes.map { list -> list.count { it.archived } }

    override fun observeById(id: Long): Flow<NoteEntity?> =
        notes.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getById(id: Long): NoteEntity? = notes.value.firstOrNull { it.id == id }

    override suspend fun insert(note: NoteEntity): Long {
        val id = if (note.id != 0L) note.id else nextId++
        if (note.id == 0L) nextId = maxOf(nextId, id + 1)
        notes.value = notes.value + note.copy(id = id)
        return id
    }

    override suspend fun update(note: NoteEntity) {
        notes.value = notes.value.map { if (it.id == note.id) note else it }
    }

    override suspend fun updateContent(id: Long, title: String, content: String, now: Long) {
        notes.value = notes.value.map {
            if (it.id == id) it.copy(title = title, content = content, updatedAt = now) else it
        }
    }

    override suspend fun rename(id: Long, title: String, now: Long) {
        notes.value = notes.value.map {
            if (it.id == id) it.copy(title = title, updatedAt = now) else it
        }
    }

    override suspend fun setArchived(id: Long, archived: Boolean, now: Long) {
        notes.value = notes.value.map {
            if (it.id == id) it.copy(archived = archived, updatedAt = now) else it
        }
    }

    override suspend fun touchOpened(id: Long, now: Long) {
        notes.value = notes.value.map {
            if (it.id == id) it.copy(lastOpenedAt = now) else it
        }
    }

    override suspend fun deleteById(id: Long) {
        notes.value = notes.value.filterNot { it.id == id }
    }
}

class FakeVersionDao : NoteVersionDao {

    private val versions = MutableStateFlow<List<NoteVersionEntity>>(emptyList())
    private var nextId = 1L

    fun itemsFor(noteId: Long): List<NoteVersionEntity> =
        versions.value.filter { it.noteId == noteId }.sortedByDescending { it.savedAt }

    override fun observeForNote(noteId: Long): Flow<List<NoteVersionEntity>> =
        versions.map { list -> list.filter { it.noteId == noteId }.sortedByDescending { it.savedAt } }

    override suspend fun latestForNote(noteId: Long): NoteVersionEntity? =
        versions.value.filter { it.noteId == noteId }.maxByOrNull { it.savedAt }

    override suspend fun insert(version: NoteVersionEntity): Long {
        val id = nextId++
        versions.value = versions.value + version.copy(id = id)
        return id
    }

    override suspend fun trim(noteId: Long) {
        val keep = itemsFor(noteId).take(30)
        versions.value = versions.value.filter { it.noteId != noteId } + keep
    }

    override suspend fun clearForNote(noteId: Long) {
        versions.value = versions.value.filterNot { it.noteId == noteId }
    }
}
