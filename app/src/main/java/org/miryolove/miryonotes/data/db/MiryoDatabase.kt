package org.miryolove.miryonotes.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [NoteEntity::class, NoteVersionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MiryoDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao

    abstract fun versionDao(): NoteVersionDao

    companion object {
        private const val DB_NAME = "miryonotes.db"

        @Volatile
        private var instance: MiryoDatabase? = null

        fun get(context: Context): MiryoDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MiryoDatabase::class.java,
                    DB_NAME
                )
                    // Schema is unchanged (version 1): no destructive migration and no data loss.
                    .build()
                    .also { instance = it }
            }

        /**
         * Test-only helper: closes and forgets the cached instance and removes the database file,
         * so every UI test starts from a clean state instead of a database left by a previous test.
         */
        fun resetForTests(context: Context) {
            synchronized(this) {
                instance?.close()
                instance = null
                context.applicationContext.deleteDatabase(DB_NAME)
            }
        }
    }
}
