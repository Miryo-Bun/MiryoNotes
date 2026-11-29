package org.miryolove.miryonotes.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteVersionDao {

    @Query("SELECT * FROM note_versions WHERE noteId = :noteId ORDER BY savedAt DESC LIMIT 30")
    fun observeForNote(noteId: Long): Flow<List<NoteVersionEntity>>

    @Query("SELECT * FROM note_versions WHERE noteId = :noteId ORDER BY savedAt DESC LIMIT 1")
    suspend fun latestForNote(noteId: Long): NoteVersionEntity?

    @Insert
    suspend fun insert(version: NoteVersionEntity): Long

    /** Keeps only the newest [keep] revisions of a note (see the LIMIT in the query). */
    @Query(
        "DELETE FROM note_versions WHERE noteId = :noteId AND id NOT IN " +
            "(SELECT id FROM note_versions WHERE noteId = :noteId ORDER BY savedAt DESC LIMIT 30)"
    )
    suspend fun trim(noteId: Long)

    @Query("DELETE FROM note_versions WHERE noteId = :noteId")
    suspend fun clearForNote(noteId: Long)
}
