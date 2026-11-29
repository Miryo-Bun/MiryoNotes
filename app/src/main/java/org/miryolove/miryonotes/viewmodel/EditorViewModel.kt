package org.miryolove.miryonotes.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.miryolove.miryonotes.data.NoteFormat
import org.miryolove.miryonotes.data.NoteRepository
import org.miryolove.miryonotes.data.db.NoteVersionEntity

data class EditorUiState(
    val noteId: Long = 0L,
    val title: String = "",
    val content: String = "",
    val format: NoteFormat = NoteFormat.TXT,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val savedAt: Long? = null,
    val isSaving: Boolean = false,
    val archived: Boolean = false,
    val loaded: Boolean = false,
    val missing: Boolean = false
)

class EditorViewModel(
    private val repository: NoteRepository,
    private val noteId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(EditorUiState(noteId = noteId))
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    val versions: StateFlow<List<NoteVersionEntity>> = repository.versions(noteId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var saveJob: Job? = null
    private var persistedTitle: String = ""
    private var persistedContent: String = ""

    init {
        viewModelScope.launch {
            repository.markOpened(noteId)
            val note = repository.getNote(noteId)
            if (note == null) {
                _state.value = _state.value.copy(loaded = true, missing = true)
            } else {
                persistedTitle = note.title
                persistedContent = note.content
                _state.value = EditorUiState(
                    noteId = note.id,
                    title = note.title,
                    content = note.content,
                    format = note.noteFormat,
                    createdAt = note.createdAt,
                    updatedAt = note.updatedAt,
                    savedAt = note.updatedAt,
                    isSaving = false,
                    archived = note.archived,
                    loaded = true,
                    missing = false
                )
            }
        }
    }

    fun onTitleChange(value: String) {
        val current = _state.value
        if (!current.loaded || current.missing) return
        _state.value = current.copy(title = value)
        scheduleSave()
    }

    fun onContentChange(value: String) {
        val current = _state.value
        if (!current.loaded || current.missing) return
        _state.value = current.copy(content = value)
        scheduleSave()
    }

    /**
     * Debounced autosave. Runs in [viewModelScope] — a suspend call is never made
     * from a non-suspend function.
     */
    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(AUTOSAVE_DELAY_MS)
            persist()
        }
    }

    private suspend fun persist() {
        val snapshot = _state.value
        if (!snapshot.loaded || snapshot.missing) return
        if (snapshot.title == persistedTitle && snapshot.content == persistedContent) {
            if (snapshot.isSaving) _state.value = snapshot.copy(isSaving = false)
            return
        }

        _state.value = snapshot.copy(isSaving = true)
        repository.saveNote(noteId, snapshot.title, snapshot.content)
        persistedTitle = snapshot.title
        persistedContent = snapshot.content

        val now = System.currentTimeMillis()
        _state.value = _state.value.copy(isSaving = false, savedAt = now, updatedAt = now)
    }

    /** Saves immediately (used when the app goes to background). */
    fun flush() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch { persist() }
    }

    /** Saves and then runs [onDone] — used by back navigation and destructive actions. */
    fun saveAndExit(onDone: () -> Unit) {
        saveJob?.cancel()
        viewModelScope.launch {
            persist()
            onDone()
        }
    }

    fun rename(title: String) {
        val current = _state.value
        if (!current.loaded || current.missing) return
        _state.value = current.copy(title = title)
        flush()
    }

    fun archive(onDone: () -> Unit) {
        saveJob?.cancel()
        viewModelScope.launch {
            persist()
            repository.setArchived(noteId, true)
            onDone()
        }
    }

    fun unarchive(onDone: () -> Unit) {
        saveJob?.cancel()
        viewModelScope.launch {
            persist()
            repository.setArchived(noteId, false)
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        saveJob?.cancel()
        viewModelScope.launch {
            repository.delete(noteId)
            onDone()
        }
    }

    fun restoreVersion(version: NoteVersionEntity) {
        val current = _state.value
        _state.value = current.copy(title = version.title, content = version.content)
        scheduleSave()
    }

    private companion object {
        const val AUTOSAVE_DELAY_MS = 600L
    }
}
