package org.miryolove.miryonotes.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.miryolove.miryonotes.data.NoteFormat

/** A file handed to MiryoNotes by another app (ACTION_VIEW). */
data class PendingImport(
    val fileName: String,
    val format: NoteFormat,
    val content: String
)

/**
 * One-slot mailbox between MainActivity (which receives intents) and the Compose UI
 * (which asks the user whether to import the file).
 */
object PendingImportBus {

    private val _pending = MutableStateFlow<PendingImport?>(null)
    val pending: StateFlow<PendingImport?> = _pending.asStateFlow()

    fun publish(value: PendingImport) {
        _pending.value = value
    }

    fun clear() {
        _pending.value = null
    }
}
