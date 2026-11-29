package org.miryolove.miryonotes.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import org.miryolove.miryonotes.AppGraph
import org.miryolove.miryonotes.ui.components.ImportDialog
import org.miryolove.miryonotes.ui.components.MiryoBottomBar
import org.miryolove.miryonotes.ui.screens.AboutScreen
import org.miryolove.miryonotes.ui.screens.ArchiveScreen
import org.miryolove.miryonotes.ui.screens.EditorScreen
import org.miryolove.miryonotes.ui.screens.HistoryScreen
import org.miryolove.miryonotes.ui.screens.NotesScreen
import org.miryolove.miryonotes.util.PendingImportBus

/**
 * Root composable: navigation graph, bottom bar, snackbar host and the import dialog.
 * MainActivity renders exactly this component inside MiryoNotesTheme.
 */
@Composable
fun MiryoNotesApp() {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val pendingImport by PendingImportBus.pending.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (Routes.isTopLevel(currentRoute)) {
                MiryoBottomBar(currentRoute = currentRoute) { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.NOTES,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.NOTES) {
                NotesScreen(
                    onOpenNote = { noteId -> navController.navigate(Routes.editor(noteId)) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    snackbarHostState = snackbarHostState
                )
            }
            composable(Routes.ARCHIVE) {
                ArchiveScreen(
                    onOpenNote = { noteId -> navController.navigate(Routes.editor(noteId)) },
                    snackbarHostState = snackbarHostState
                )
            }
            composable(Routes.HISTORY) {
                HistoryScreen(
                    onOpenNote = { noteId -> navController.navigate(Routes.editor(noteId)) }
                )
            }
            composable(Routes.ABOUT) {
                AboutScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = Routes.EDITOR_PATTERN,
                arguments = listOf(navArgument("noteId") { type = NavType.LongType })
            ) { entry ->
                EditorScreen(
                    noteId = entry.arguments?.getLong("noteId") ?: 0L,
                    onBack = { navController.popBackStack() },
                    onMessage = { message ->
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    }
                )
            }
        }
    }

    pendingImport?.let { pending ->
        ImportDialog(
            pending = pending,
            onConfirm = {
                scope.launch {
                    val id = AppGraph.repository.importNote(
                        fileName = pending.fileName,
                        content = pending.content,
                        format = pending.format
                    )
                    PendingImportBus.clear()
                    navController.navigate(Routes.editor(id))
                }
            },
            onDismiss = { PendingImportBus.clear() }
        )
    }
}
