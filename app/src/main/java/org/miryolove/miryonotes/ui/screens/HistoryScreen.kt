package org.miryolove.miryonotes.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.miryolove.miryonotes.AppGraph
import org.miryolove.miryonotes.ui.components.EmptyState
import org.miryolove.miryonotes.ui.components.NoteCard
import org.miryolove.miryonotes.ui.components.SectionHeader
import org.miryolove.miryonotes.ui.viewModelFactory
import org.miryolove.miryonotes.viewmodel.HistoryViewModel

@Composable
fun HistoryScreen(
    onOpenNote: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = viewModel(
        factory = viewModelFactory { HistoryViewModel(AppGraph.repository) }
    )
) {
    val opened by viewModel.recentlyOpened.collectAsStateWithLifecycle()
    val modified by viewModel.recentlyModified.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
            Text(
                text = "История",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Недавние заметки и правки",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (opened.isEmpty() && modified.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.History,
                title = "История пуста",
                description = "Здесь появятся заметки, которые вы открывали и изменяли."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (opened.isNotEmpty()) {
                    item(key = "header-opened") {
                        SectionHeader(title = "Недавно открытые", count = opened.size)
                    }
                    items(opened, key = { "opened-${it.id}" }) { note ->
                        NoteCard(note = note, onClick = { onOpenNote(note.id) })
                    }
                }
                if (modified.isNotEmpty()) {
                    item(key = "header-modified") {
                        SectionHeader(title = "Недавно изменённые", count = modified.size)
                    }
                    items(modified, key = { "modified-${it.id}" }) { note ->
                        NoteCard(note = note, onClick = { onOpenNote(note.id) })
                    }
                }
            }
        }
    }
}
