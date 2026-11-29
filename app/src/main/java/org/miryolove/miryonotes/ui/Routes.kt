package org.miryolove.miryonotes.ui

object Routes {
    const val NOTES = "notes"
    const val ARCHIVE = "archive"
    const val HISTORY = "history"
    const val ABOUT = "about"
    const val EDITOR_PATTERN = "editor/{noteId}"

    fun editor(noteId: Long): String = "editor/$noteId"

    fun isTopLevel(route: String?): Boolean =
        route == NOTES || route == ARCHIVE || route == HISTORY
}
