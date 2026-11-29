package org.miryolove.miryonotes.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.miryolove.miryonotes.data.AppPreferences
import org.miryolove.miryonotes.data.NoteFormat
import org.miryolove.miryonotes.data.NoteRepository
import org.miryolove.miryonotes.data.ThemeMode
import org.miryolove.miryonotes.data.db.NoteEntity

class NotesViewModel(
    private val repository: NoteRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    private val query = MutableStateFlow("")
    val searchQuery: StateFlow<String> = query.asStateFlow()

    /** Notes filtered by the current search query (title + content, case-insensitive). */
    val notes: StateFlow<List<NoteEntity>> =
        combine(repository.activeNotes, query) { list, needle ->
            val value = needle.trim()
            if (value.isBlank()) {
                list
            } else {
                list.filter {
                    it.title.contains(value, ignoreCase = true) ||
                        it.content.contains(value, ignoreCase = true)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedCount: StateFlow<Int> =
        repository.archivedCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun cycleTheme() {
        preferences.setThemeMode(preferences.themeMode.value.next())
    }

    fun createNote(format: NoteFormat, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            onCreated(repository.createNote(format = format))
        }
    }

    fun archive(note: NoteEntity) {
        viewModelScope.launch { repository.setArchived(note.id, true) }
    }

    fun unarchive(note: NoteEntity) {
        viewModelScope.launch { repository.setArchived(note.id, false) }
    }

    fun delete(note: NoteEntity) {
        viewModelScope.launch { repository.delete(note.id) }
    }

    fun restoreDeleted(note: NoteEntity) {
        viewModelScope.launch { repository.restore(note) }
    }
}
