package org.miryolove.miryonotes.ui.screens

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.miryolove.miryonotes.ui.components.LinkVisualTransformation
import org.miryolove.miryonotes.ui.components.LinkEditSheet
import org.miryolove.miryonotes.ui.components.LinkifiedText
import org.miryolove.miryonotes.ui.theme.LocalLinkColor
import org.miryolove.miryonotes.util.LinkActions
import org.miryolove.miryonotes.util.LinkEditing
import org.miryolove.miryonotes.util.PresentedLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.miryolove.miryonotes.AppGraph
import org.miryolove.miryonotes.data.NoteFormat
import org.miryolove.miryonotes.ui.components.EmptyState
import org.miryolove.miryonotes.ui.components.FormatBadge
import org.miryolove.miryonotes.ui.components.VersionHistoryDialog
import org.miryolove.miryonotes.ui.viewModelFactory
import org.miryolove.miryonotes.util.Dates
import org.miryolove.miryonotes.util.FileNames
import org.miryolove.miryonotes.util.NoteFiles
import org.miryolove.miryonotes.util.NoteText
import androidx.compose.material.icons.automirrored.outlined.Notes
import org.miryolove.miryonotes.viewmodel.EditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    noteId: Long,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: EditorViewModel = viewModel(
        key = "editor-$noteId",
        factory = viewModelFactory { EditorViewModel(AppGraph.repository, noteId) }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val versions by viewModel.versions.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var menuExpanded by remember { mutableStateOf(false) }
    var previewMode by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val linkColor = LocalLinkColor.current
    val linkTransformation = remember(linkColor) { LinkVisualTransformation(linkColor) }
    var showVersions by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var renameValue by remember { mutableStateOf("") }
    var linkBeingEdited by remember { mutableStateOf<PresentedLink?>(null) }

    BackHandler { viewModel.saveAndExit(onDone = onBack) }
    // The link editor is a panel over the note, so Back closes the panel and keeps the note open.
    BackHandler(enabled = linkBeingEdited != null) { linkBeingEdited = null }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.flush()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            val payload = viewModel.state.value.content
            scope.launch {
                val ok = withContext(Dispatchers.IO) { NoteFiles.writeText(context, uri, payload) }
                onMessage(if (ok) "Заметка экспортирована" else "Не удалось сохранить файл")
            }
        }
    }

    fun exportAs(format: NoteFormat) {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = format.mimeType
            putExtra(Intent.EXTRA_TITLE, FileNames.fileName(state.title, format))
        }
        exportLauncher.launch(intent)
    }

    Box(modifier = modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FormatBadge(label = state.format.label)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.savedAt != null) Dates.short(state.savedAt!!) else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.saveAndExit(onDone = onBack) }) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        previewMode = !previewMode
                        if (previewMode) keyboard?.hide()
                    }) {
                        Icon(
                            imageVector = if (previewMode) Icons.Outlined.Edit else Icons.Outlined.Visibility,
                            contentDescription = if (previewMode) "Редактирование" else "Просмотр"
                        )
                    }
                    IconButton(onClick = {
                        NoteFiles.share(context, state.title, state.content, state.format)
                    }) {
                        Icon(Icons.Outlined.Share, contentDescription = "Поделиться")
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Действия")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Переименовать") },
                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                onClick = {
                                    renameValue = state.title
                                    showRename = true
                                    menuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Экспорт в TXT") },
                                leadingIcon = { Icon(Icons.Outlined.FileDownload, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    exportAs(NoteFormat.TXT)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Экспорт в MD") },
                                leadingIcon = { Icon(Icons.Outlined.FileDownload, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    exportAs(NoteFormat.MD)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("История версий") },
                                leadingIcon = { Icon(Icons.Outlined.History, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    showVersions = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Свойства заметки") },
                                leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    showInfo = true
                                }
                            )
                            HorizontalDivider()
                            if (state.archived) {
                                DropdownMenuItem(
                                    text = { Text("Вернуть из архива") },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Unarchive, contentDescription = null)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.unarchive {
                                            onBack()
                                            onMessage("Заметка возвращена из архива")
                                        }
                                    }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Архивировать") },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Archive, contentDescription = null)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.archive {
                                            onBack()
                                            onMessage("Заметка перемещена в архив")
                                        }
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        when {
            !state.loaded -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.missing -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    EmptyState(
                        icon = Icons.AutoMirrored.Outlined.Notes,
                        title = "Заметка не найдена",
                        description = "Возможно, она была удалена.",
                        actionLabel = "К списку заметок",
                        onAction = onBack
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .imePadding()
                ) {
                    if (previewMode) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                        ) {
                            if (state.title.isNotBlank()) {
                                Text(
                                    text = state.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(top = 10.dp, bottom = 10.dp)
                                )
                            }
                            if (state.content.isBlank()) {
                                Text(
                                    text = "Пустая заметка",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            } else {
                                LinkifiedText(
                                    text = state.content,
                                    onOpen = { link ->
                                        if (!LinkActions.open(context, link.link)) {
                                            onMessage("Не удалось открыть ссылку")
                                        }
                                    },
                                    onEdit = { link -> linkBeingEdited = link },
                                    onCopy = { link ->
                                        LinkActions.copy(context, link.link)
                                        onMessage("Ссылка скопирована")
                                    },
                                    onShare = { link -> LinkActions.share(context, link.link) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp)
                                )
                            }
                        }
                    } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                    ) {
                        TextField(
                            value = state.title,
                            onValueChange = viewModel::onTitleChange,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    text = "Заголовок",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                )
                            },
                            textStyle = MaterialTheme.typography.headlineMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                cursorColor = MaterialTheme.colorScheme.primary
                            )
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        TextField(
                            value = state.content,
                            onValueChange = viewModel::onContentChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 320.dp),
                            visualTransformation = linkTransformation,
                            placeholder = {
                                Text(
                                    text = if (state.format == NoteFormat.MD) {
                                        "Текст заметки. Поддерживается обычный Markdown."
                                    } else {
                                        "Текст заметки"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                cursorColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (state.isSaving) "Сохранение…" else "Сохранено",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.isSaving) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${NoteText.charCount(state.content)} симв. · " +
                                NoteText.wordsLabel(NoteText.wordCount(state.content)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

        // Link editor sits above the note but inside the same window: the note stays visible
        // behind the scrim, and the system Back button closes the editor first.
        val editedLink = linkBeingEdited
        if (editedLink != null) {
            LinkEditSheet(
                link = editedLink,
                onDismiss = { linkBeingEdited = null },
                onSave = { label, address ->
                    val content = viewModel.state.value.content
                    val valid = editedLink.sourceStart >= 0 &&
                        editedLink.sourceEnd <= content.length &&
                        editedLink.sourceStart <= editedLink.sourceEnd
                    if (valid) {
                        val snippet = LinkEditing.snippet(editedLink, label, address)
                        viewModel.onContentChange(
                            content.replaceRange(editedLink.sourceStart, editedLink.sourceEnd, snippet)
                        )
                        onMessage("Ссылка обновлена")
                    }
                    linkBeingEdited = null
                }
            )
        }
    }

    if (showVersions) {
        VersionHistoryDialog(
            versions = versions,
            onRestore = { version ->
                viewModel.restoreVersion(version)
                showVersions = false
                onMessage("Версия восстановлена")
            },
            onDismiss = { showVersions = false }
        )
    }

    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Переименовать заметку") },
            text = {
                OutlinedTextField(
                    value = renameValue,
                    onValueChange = { renameValue = it },
                    singleLine = true,
                    placeholder = { Text("Заголовок") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.rename(renameValue.trim())
                    showRename = false
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("Отмена") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Удалить заметку?") },
            text = { Text("Заметка и её история версий будут удалены с устройства.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.delete(onDone = onBack)
                }) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Отмена") }
            }
        )
    }

    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text("Свойства заметки") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoRow("Формат", state.format.label + " · ." + state.format.extension)
                    InfoRow("Создана", Dates.full(state.createdAt))
                    InfoRow("Изменена", Dates.full(state.updatedAt))
                    InfoRow("Размер", "${NoteText.charCount(state.content)} символов")
                    InfoRow("Версий в истории", versions.size.toString())
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text("Закрыть") }
            }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(140.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
