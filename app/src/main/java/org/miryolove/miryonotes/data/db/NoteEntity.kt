package org.miryolove.miryonotes.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.miryolove.miryonotes.data.NoteFormat

@Entity(
    tableName = "notes",
    indices = [
        Index(value = ["archived"]),
        Index(value = ["updatedAt"])
    ]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val content: String = "",
    val format: String = NoteFormat.TXT.name,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val lastOpenedAt: Long? = null,
    val archived: Boolean = false
) {
    val noteFormat: NoteFormat
        get() = NoteFormat.fromStored(format)
}
