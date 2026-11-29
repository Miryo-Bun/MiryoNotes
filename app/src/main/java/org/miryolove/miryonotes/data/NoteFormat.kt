package org.miryolove.miryonotes.data

/**
 * Supported note formats. The format only affects the file extension, the MIME type
 * used for export/share, and the badge shown in the UI. Markdown is stored as plain text.
 */
enum class NoteFormat(
    val label: String,
    val extension: String,
    val mimeType: String
) {
    TXT("TXT", "txt", "text/plain"),
    MD("MD", "md", "text/markdown");

    companion object {
        fun fromExtension(extension: String?): NoteFormat {
            val ext = extension?.trim()?.trimStart('.')?.lowercase().orEmpty()
            return if (ext == "md" || ext == "markdown" || ext == "mdown" || ext == "mkd") MD else TXT
        }

        fun fromFileName(fileName: String?): NoteFormat {
            val name = fileName?.trim().orEmpty()
            val dot = name.lastIndexOf('.')
            return if (dot <= 0 || dot == name.lastIndex) TXT else fromExtension(name.substring(dot + 1))
        }

        fun fromMimeType(mimeType: String?): NoteFormat {
            val mime = mimeType?.lowercase().orEmpty()
            return if (mime.contains("markdown")) MD else TXT
        }

        fun fromStored(value: String?): NoteFormat =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: TXT
    }
}
