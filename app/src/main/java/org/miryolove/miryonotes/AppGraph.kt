package org.miryolove.miryonotes

import android.content.Context
import org.miryolove.miryonotes.data.AppPreferences
import org.miryolove.miryonotes.data.NoteRepository
import org.miryolove.miryonotes.data.db.MiryoDatabase

/**
 * Minimal manual dependency container. Keeps the project free of DI frameworks while
 * still giving every screen one shared repository and preferences instance.
 */
object AppGraph {

    @Volatile
    private var repositoryRef: NoteRepository? = null

    @Volatile
    private var preferencesRef: AppPreferences? = null

    val repository: NoteRepository
        get() = repositoryRef ?: error("AppGraph.init() was not called")

    val preferences: AppPreferences
        get() = preferencesRef ?: error("AppGraph.init() was not called")

    @Synchronized
    fun init(context: Context) {
        if (repositoryRef != null && preferencesRef != null) return
        val appContext = context.applicationContext
        val database = MiryoDatabase.get(appContext)
        repositoryRef = NoteRepository(database.noteDao(), database.versionDao())
        preferencesRef = AppPreferences(appContext)
    }

    /** Test-only helper: rebuilds the graph on top of a freshly reset database. */
    fun resetForTests(context: Context) {
        synchronized(this) {
            repositoryRef = null
            preferencesRef = null
        }
        init(context)
    }
}
