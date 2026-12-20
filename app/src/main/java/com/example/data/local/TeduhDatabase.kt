package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [NoteEntity::class, FolderEntity::class, DeletedNoteEntity::class],
    version = 2,
    exportSchema = false
)
abstract class TeduhDatabase : RoomDatabase() {
    abstract fun teduhDao(): TeduhDao

    companion object {
        @Volatile
        private var instance: TeduhDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notes_updated ON notes(updated)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notes_pendingSync ON notes(pendingSync)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notes_trashed ON notes(trashed)")
            }
        }

        fun getInstance(context: Context): TeduhDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TeduhDatabase::class.java,
                    "teduh_notes.db"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
