package org.miryolove.miryonotes.util

/**
 * A link as it is shown in the reading view: [displayStart]/[displayEnd] address the visible
 * characters, while [sourceStart]/[sourceEnd] address the original note text (which may contain
 * Markdown syntax such as `[label](url)`).
 */
data class PresentedLink(
    val displayStart: Int,
    val displayEnd: Int,
    val sourceStart: Int,
    val sourceEnd: Int,
    /** Text the reader sees. */
    val label: String,
    /** What the "Адрес" field is pre-filled with. */
    val address: String,
    /** Intent-ready target (https://..., mailto:..., tel:...). */
    val target: String,
    val kind: LinkKind,
    val markdown: Boolean,
    val originalText: String,
    val link: DetectedLink
)

/** Visible text plus links, both expressed in visible-text coordinates. */
data class LinkPresentation(
    val text: String,
    val links: List<PresentedLink>
)

/**
 * Converts note text into the reading view.
 *
 * Only Markdown inline links are collapsed to their label; plain links keep every character they
 * have in the note. The note file itself is never changed by this class.
 */
object LinkPresenter {

    fun present(note: String): LinkPresentation {
        val detected = LinkDetector.detect(note)
        if (detected.isEmpty()) return LinkPresentation(note, emptyList())

        val builder = StringBuilder(note.length)
        val shown = ArrayList<PresentedLink>(detected.size)
        var sourceCursor = 0

        for (link in detected) {
            if (link.start < sourceCursor) continue
            val prefix = note.substring(sourceCursor, link.start)
            builder.append(prefix)

            val label = if (link.markdown) {
                link.label?.takeIf { it.isNotBlank() } ?: link.text
            } else {
                link.text
            }
            val displayStart = builder.length
            builder.append(label)
            val displayEnd = builder.length

            shown.add(
                PresentedLink(
                    displayStart = displayStart,
                    displayEnd = displayEnd,
                    sourceStart = link.start,
                    sourceEnd = link.end,
                    label = label,
                    address = if (link.markdown) link.target else link.text,
                    target = link.target,
                    kind = link.kind,
                    markdown = link.markdown,
                    originalText = link.text,
                    link = link
                )
            )
            sourceCursor = link.end
        }
        builder.append(note.substring(sourceCursor))
        return LinkPresentation(builder.toString(), shown)
    }
}

/**
 * Builds the new note text after the user edits a link in the dialog.
 * The rest of the note is untouched — only [PresentedLink.sourceStart]..[sourceEnd] is replaced.
 */
object LinkEditing {

    fun snippet(original: PresentedLink, labelInput: String, addressInput: String): String {
        val address = addressInput.trim()
        val label = labelInput.trim()
        val labelUnchanged = label.isEmpty() || label == original.label
        return when {
            label.isEmpty() || label == address -> address
            // A plain link whose label was not edited stays plain: only the URL changes.
            !original.markdown && labelUnchanged -> address
            else -> "[${escapeLabel(label)}](${wrapAddress(address)})"
        }
    }

    fun escapeLabel(label: String): String = label
        .replace("[", "(")
        .replace("]", ")")
        .replace("\n", " ")
        .replace("\r", " ")

    fun wrapAddress(address: String): String =
        if (address.any { it.isWhitespace() || it == '(' || it == ')' || it == '<' || it == '>' }) {
            "<$address>"
        } else {
            address
        }

    /** Validation shared by the dialog and the tests. */
    fun validate(address: String): String? {
        val value = address.trim()
        return when {
            value.isEmpty() -> "Адрес ссылки не может быть пустым"
            value.contains('\n') || value.contains('\r') -> "Адрес должен быть одной строкой"
            else -> null
        }
    }
}
