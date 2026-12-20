package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.Note
import com.example.data.NoteColor
import com.example.data.NoteLock
import com.example.data.NoteType
import org.json.JSONArray
import org.json.JSONObject

@Entity(
    tableName = "notes",
    indices = [
        Index(value = ["updated"]),
        Index(value = ["pendingSync"]),
        Index(value = ["trashed"])
    ]
)
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val folder: String,
    val tagsJson: String,
    val color: String,
    val type: String,
    val pinned: Boolean,
    val created: Long,
    val updated: Long,
    val trashed: Long,
    val lockJson: String?,
    val pendingSync: Boolean = false
) {
    fun toDomain(): Note {
        val tags: List<String> = if (tagsJson.isEmpty() || tagsJson == "[]") {
            emptyList()
        } else {
            val list = mutableListOf<String>()
            try {
                val arr = JSONArray(tagsJson)
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotEmpty()) list.add(item)
                }
            } catch (_: Exception) {
            }
            list
        }
        val lock = lockJson?.let {
            try {
                val obj = JSONObject(it)
                val s = obj.optString("s")
                val iv = obj.optString("iv")
                val ct = obj.optString("ct")
                if (s.isNotEmpty() && iv.isNotEmpty() && ct.isNotEmpty()) NoteLock(s, iv, ct) else null
            } catch (_: Exception) {
                null
            }
        }
        return Note(
            id = id,
            title = title,
            body = body,
            folder = folder,
            tags = tags,
            color = NoteColor.fromKey(color),
            type = NoteType.fromKey(type),
            pinned = pinned,
            created = created,
            updated = updated,
            trashed = trashed,
            lock = lock
        )
    }

    companion object {
        fun fromDomain(note: Note, pendingSync: Boolean = false): NoteEntity {
            val tagsArr = JSONArray()
            note.tags.take(12).forEach { tagsArr.put(it) }
            val lockStr = note.lock?.let {
                JSONObject()
                    .put("s", it.s)
                    .put("iv", it.iv)
                    .put("ct", it.ct)
                    .toString()
            }
            return NoteEntity(
                id = note.id,
                title = note.title.take(200),
                body = note.body.take(200_000),
                folder = note.folder.take(40),
                tagsJson = tagsArr.toString(),
                color = note.color.key,
                type = note.type.key,
                pinned = note.pinned,
                created = note.created,
                updated = note.updated,
                trashed = note.trashed,
                lockJson = lockStr,
                pendingSync = pendingSync
            )
        }
    }
}

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val name: String,
    val remoteId: String? = null
)

@Entity(tableName = "deleted_notes")
data class DeletedNoteEntity(
    @PrimaryKey val id: String,
    val deletedAt: Long = System.currentTimeMillis()
)
