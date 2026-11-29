package org.miryolove.miryonotes.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.miryolove.miryonotes.data.NoteFormat

/** Reads a document handed to us through ACTION_VIEW without touching the original. */
object IntentImporter {

    private const val MAX_CHARS = 1_000_000

    fun read(context: Context, uri: Uri?): PendingImport? {
        if (uri == null) return null
        val name = displayName(context, uri) ?: uri.lastPathSegment ?: "Заметка.txt"
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader().use { it.readText() }
            }
        }.getOrNull() ?: return null

        val safeText = if (text.length > MAX_CHARS) text.take(MAX_CHARS) else text
        return PendingImport(
            fileName = name,
            format = NoteFormat.fromFileName(name),
            content = safeText
        )
    }

    private fun displayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
    }.getOrNull()
}
