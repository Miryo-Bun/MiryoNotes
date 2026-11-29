package org.miryolove.miryonotes.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.miryolove.miryonotes.AppGraph
import org.miryolove.miryonotes.data.ThemeMode
import org.miryolove.miryonotes.data.db.NoteEntity
import org.miryolove.miryonotes.ui.components.CreateNoteDialog
import org.miryolove.miryonotes.ui.components.EmptyState
import org.miryolove.miryonotes.ui.components.NoteCard
import org.miryolove.miryonotes.ui.components.SwipeableNoteRow
import org.miryolove.miryonotes.ui.viewModelFactory
import org.miryolove.miryonotes.util.IntentImporter
import org.miryolove.miryonotes.util.NoteText
import org.miryolove.miryonotes.util.PendingImportBus
import org.miryolove.miryonotes.viewmodel.NotesViewModel

@Composable
fun NotesScreen(
    onOpenNote: (Long) -> Unit,
    onOpenAbout: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    viewModel: NotesViewModel = viewModel(
        factory = viewModelFactory { NotesViewModel(AppGraph.repository, AppGraph.preferences) }
    )
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showCreateDialog by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val pending = withContext(Dispatchers.IO) { IntentImporter.read(context, uri) }
                if (pending != null) {
                    PendingImportBus.publish(pending)
                } else {
                    snackbarHostState.showSnackbar("Не удалось прочитать файл")
                }
            }
        }
    }

    fun archiveWithUndo(note: NoteEntity) {
        viewModel.archive(note)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Заметка перемещена в архив",
                actionLabel = "Отменить"
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.unarchive(note)
        }
    }

    fun deleteWithUndo(note: NoteEntity) {
        viewModel.delete(note)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Заметка удалена",
                actionLabel = "Отменить"
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.restoreDeleted(note)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MiryoNotes",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (query.isBlank()) NoteText.notesLabel(notes.size) else "Найдено: ${notes.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = {
                    importLauncher.launch(
                        arrayOf("text/plain", "text/markdown", "text/x-markdown", "application/octet-stream")
                    )
                }) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = "Импортировать файл")
                }
                IconButton(onClick = viewModel::cycleTheme) {
                    val (icon, description) = when (themeMode) {
                        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto to "Тема: как в системе"
                        ThemeMode.LIGHT -> Icons.Outlined.LightMode to "Тема: светлая"
                        ThemeMode.DARK -> Icons.Outlined.DarkMode to "Тема: тёмная"
                    }
                    Icon(icon, contentDescription = description)
                }
                IconButton(onClick = onOpenAbout) {
                    Icon(Icons.Outlined.Info, contentDescription = "О приложении")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Поиск") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Очистить поиск")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            if (notes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    EmptyState(
                        icon = Icons.AutoMirrored.Outlined.Notes,
                        title = if (query.isBlank()) "Пока нет заметок" else "Ничего не найдено",
                        description = if (query.isBlank()) {
                            "Нажмите «+», чтобы создать первую заметку."
                        } else {
                            "Попробуйте изменить запрос — поиск идёт по названию и тексту."
                        },
                        actionLabel = if (query.isBlank()) "Создать заметку" else null,
                        onAction = if (query.isBlank()) ({ showCreateDialog = true }) else null
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        SwipeableNoteRow(
                            onOpen = { onOpenNote(note.id) },
                            onArchive = { archiveWithUndo(note) },
                            onDelete = { deleteWithUndo(note) },
                            archiveIcon = Icons.Outlined.Archive
                        ) { openNote ->
                            NoteCard(note = note, onClick = openNote)
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Создать заметку")
        }
    }

    if (showCreateDialog) {
        CreateNoteDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { format ->
                showCreateDialog = false
                viewModel.createNote(format) { id -> onOpenNote(id) }
            }
        )
    }
}
