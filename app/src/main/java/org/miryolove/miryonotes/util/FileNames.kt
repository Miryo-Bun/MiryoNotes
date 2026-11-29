package org.miryolove.miryonotes.util

import org.miryolove.miryonotes.data.NoteFormat

/** Pure helpers for turning note titles into safe file names. Unit-tested. */
object FileNames {

    const val UNTITLED = "Без названия"
    const val IMPORTED = "Импортированная заметка"
    const val FALLBACK_FILE_NAME = "Заметка"

    private val invalidChars = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]")
    private val whitespace = Regex("\\s+")

    fun sanitizeTitle(title: String): String =
        title.replace(invalidChars, " ")
            .replace(whitespace, " ")
            .trim()
            .trim('.')
            .take(60)
            .trim()

    fun titleFromFileName(fileName: String): String {
        val name = fileName.substringAfterLast('/').substringAfterLast('\\')
        val dot = name.lastIndexOf('.')
        val base = when {
            dot > 0 -> name.substring(0, dot)
            dot == 0 -> ""
            else -> name
        }
        return base.trim().ifBlank { IMPORTED }
    }

    fun fileName(title: String, format: NoteFormat): String {
        val base = sanitizeTitle(title).ifBlank { FALLBACK_FILE_NAME }
        return "$base.${format.extension}"
    }
}
