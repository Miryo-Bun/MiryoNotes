package org.miryolove.miryonotes.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import org.miryolove.miryonotes.data.NoteRepository
import org.miryolove.miryonotes.data.db.NoteEntity

class HistoryViewModel(repository: NoteRepository) : ViewModel() {

    val recentlyOpened: StateFlow<List<NoteEntity>> = repository.recentlyOpened
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentlyModified: StateFlow<List<NoteEntity>> = repository.recentlyModified
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
