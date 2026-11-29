package org.miryolove.miryonotes.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.miryolove.miryonotes.data.NoteRepository
import org.miryolove.miryonotes.data.db.NoteEntity

class ArchiveViewModel(private val repository: NoteRepository) : ViewModel() {

    val notes: StateFlow<List<NoteEntity>> = repository.archivedNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun restore(note: NoteEntity) {
        viewModelScope.launch { repository.setArchived(note.id, false) }
    }

    fun archive(note: NoteEntity) {
        viewModelScope.launch { repository.setArchived(note.id, true) }
    }

    fun delete(note: NoteEntity) {
        viewModelScope.launch { repository.delete(note.id) }
    }

    fun restoreDeleted(note: NoteEntity) {
        viewModelScope.launch { repository.restore(note) }
    }
}
