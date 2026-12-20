package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TeduhDao {
    @Query("SELECT * FROM notes ORDER BY updated DESC")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAllNotes(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE pendingSync = 1")
    suspend fun getPendingSyncNotes(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotes(notes: List<NoteEntity>)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: String)

    @Query("SELECT id FROM notes WHERE trashed > 0 AND trashed < :cutoffMillis")
    suspend fun getExpiredTrashedIds(cutoffMillis: Long): List<String>

    @Query("DELETE FROM notes WHERE id IN (:ids)")
    suspend fun deleteNotesByIds(ids: List<String>)

    @Query("UPDATE notes SET pendingSync = 0 WHERE id = :id AND updated = :updated")
    suspend fun markNoteSynced(id: String, updated: Long)

    @Query("SELECT * FROM folders ORDER BY name COLLATE NOCASE ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders")
    suspend fun getAllFolders(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFolderIgnore(folder: FolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: FolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolders(folders: List<FolderEntity>)

    @Query("DELETE FROM folders WHERE name = :name")
    suspend fun deleteFolderByName(name: String)

    @Query("UPDATE notes SET folder = :newName, updated = :updated, pendingSync = :pendingSync WHERE folder = :oldName")
    suspend fun renameFolderInNotes(oldName: String, newName: String, updated: Long, pendingSync: Boolean)

    @Query("UPDATE notes SET folder = '', updated = :updated, pendingSync = :pendingSync WHERE folder = :name")
    suspend fun clearFolderInNotes(name: String, updated: Long, pendingSync: Boolean)

    @Query("UPDATE notes SET pinned = :pinned, updated = :updated, pendingSync = :pendingSync WHERE id IN (:ids)")
    suspend fun updatePinnedForIds(ids: List<String>, pinned: Boolean, updated: Long, pendingSync: Boolean)

    @Query("UPDATE notes SET folder = :folder, updated = :updated, pendingSync = :pendingSync WHERE id IN (:ids)")
    suspend fun moveFolderForIds(ids: List<String>, folder: String, updated: Long, pendingSync: Boolean)

    @Query("UPDATE notes SET trashed = :trashed, updated = :updated, pendingSync = :pendingSync WHERE id IN (:ids)")
    suspend fun setTrashedForIds(ids: List<String>, trashed: Long, updated: Long, pendingSync: Boolean)

    @Query("SELECT * FROM deleted_notes")
    suspend fun getPendingDeletes(): List<DeletedNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordPendingDelete(entity: DeletedNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordPendingDeletes(entities: List<DeletedNoteEntity>)

    @Query("DELETE FROM deleted_notes WHERE id = :id")
    suspend fun clearPendingDelete(id: String)

    @Query("DELETE FROM notes")
    suspend fun clearAllNotes()

    @Query("DELETE FROM folders")
    suspend fun clearAllFolders()

    @Query("DELETE FROM deleted_notes")
    suspend fun clearAllPendingDeletes()

    @Query("DELETE FROM folders WHERE name IN (:names)")
    suspend fun deleteFoldersByNames(names: List<String>)
}
