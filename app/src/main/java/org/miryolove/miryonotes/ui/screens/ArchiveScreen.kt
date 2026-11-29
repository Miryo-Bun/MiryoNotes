package org.miryolove.miryonotes.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.miryolove.miryonotes.AppGraph
import org.miryolove.miryonotes.data.db.NoteEntity
import org.miryolove.miryonotes.ui.components.EmptyState
import org.miryolove.miryonotes.ui.components.NoteCard
import org.miryolove.miryonotes.ui.components.SwipeableNoteRow
import org.miryolove.miryonotes.ui.viewModelFactory
import org.miryolove.miryonotes.util.NoteText
import org.miryolove.miryonotes.viewmodel.ArchiveViewModel

@Composable
fun ArchiveScreen(
    onOpenNote: (Long) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    viewModel: ArchiveViewModel = viewModel(
        factory = viewModelFactory { ArchiveViewModel(AppGraph.repository) }
    )
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    fun restoreWithUndo(note: NoteEntity) {
        viewModel.restore(note)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Заметка восстановлена",
                actionLabel = "Отменить"
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.archive(note)
        }
    }

    fun deleteWithUndo(note: NoteEntity) {
        viewModel.delete(note)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Заметка удалена из архива",
                actionLabel = "Отменить"
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.restoreDeleted(note)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
            Text(
                text = "Архив",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = NoteText.notesLabel(notes.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (notes.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Archive,
                title = "Архив пуст",
                description = "Смахните заметку влево в списке и выберите «Архив»."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notes, key = { it.id }) { note ->
                    SwipeableNoteRow(
                        onOpen = { onOpenNote(note.id) },
                        onArchive = { restoreWithUndo(note) },
                        onDelete = { deleteWithUndo(note) },
                        archiveLabel = "Вернуть",
                        deleteLabel = "Удалить",
                        archiveIcon = Icons.Outlined.Unarchive
                    ) { openNote ->
                        NoteCard(note = note, onClick = openNote)
                    }
                }
            }
        }
    }
}
