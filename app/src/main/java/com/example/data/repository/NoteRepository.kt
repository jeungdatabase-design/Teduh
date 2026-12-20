package com.example.data.repository

import com.example.data.AuthSession
import com.example.data.Note
import com.example.data.NoteColor
import com.example.data.NoteLock
import com.example.data.NoteType
import com.example.data.SyncStatus
import com.example.data.UserPrefs
import com.example.data.local.DeletedNoteEntity
import com.example.data.local.FolderEntity
import com.example.data.local.NoteEntity
import com.example.data.local.PrefsStore
import com.example.data.local.TeduhDao
import com.example.data.remote.SupabaseAuthClient
import com.example.data.remote.SupabaseRestClient
import com.example.util.Templates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Local-first repository backed by Room SQLite with automatic bidirectional sync to Supabase
 * when the user signs in via Google OAuth. Also works 100% offline/locally before sign-in.
 */
class NoteRepository(
    private val dao: TeduhDao,
    private val prefsStore: PrefsStore,
    private val authClient: SupabaseAuthClient,
    private val restClient: SupabaseRestClient,
    private val onNotesChanged: () -> Unit = {}
) {
    private val sessionMutex = Mutex()
    private val syncMutex = Mutex()
    private val folderIdCache = ConcurrentHashMap<String, String>()
    private val knownLocalFolders = ConcurrentHashMap.newKeySet<String>()

    val notesFlow: Flow<List<Note>> = dao.observeAllNotes()
        .map { list -> list.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val foldersFlow: Flow<List<String>> = dao.observeAllFolders()
        .map { list ->
            val names = list.map { it.name }
            knownLocalFolders.addAll(names)
            names
        }
        .flowOn(Dispatchers.Default)

    fun loadUserPrefs(): UserPrefs = prefsStore.loadUserPrefs()
    fun saveUserPrefs(prefs: UserPrefs) = prefsStore.saveUserPrefs(prefs)
    fun loadSession(): AuthSession? = prefsStore.loadSession()
    var isLocalModeChosen: Boolean
        get() = prefsStore.isLocalModeChosen
        set(value) {
            prefsStore.isLocalModeChosen = value
        }

    fun loadReminders() = prefsStore.loadReminders()
    fun saveReminder(reminder: com.example.reminder.NoteReminder) = prefsStore.saveReminder(reminder)
    fun removeReminder(noteId: String) = prefsStore.removeReminder(noteId)

    fun startGoogleOAuth() = authClient.createGoogleOAuthRequest().also {
        prefsStore.savePendingPkceVerifier(it.verifier)
    }

    suspend fun completeGoogleOAuth(code: String): Result<AuthSession> {
        val verifier = prefsStore.consumePendingPkceVerifier()
            ?: return Result.failure(IllegalStateException("Sesi login kedaluwarsa. Silakan ketuk Masuk dengan Google lagi."))
        val result = authClient.exchangePkceCode(code, verifier)
        result.onSuccess { session ->
            prepareLocalStoreForUser(session)
        }
        return result
    }

    suspend fun completeGoogleOAuthWithTokens(
        accessToken: String,
        refreshToken: String,
        expiresAtEpochSec: Long
    ): Result<AuthSession> {
        prefsStore.consumePendingPkceVerifier()
        val result = authClient.fetchUserSession(accessToken, refreshToken, expiresAtEpochSec)
        result.onSuccess { session ->
            prepareLocalStoreForUser(session)
        }
        return result
    }

    private suspend fun prepareLocalStoreForUser(session: AuthSession) {
        val previousOwner = prefsStore.lastUserId
        if (previousOwner != session.user.id) {
            clearAllLocalAccountData(resetUiPrefs = true)
        }
        prefsStore.saveSession(session)
        prefsStore.lastUserId = session.user.id
        prefsStore.isLocalModeChosen = false
    }

    suspend fun clearAllLocalAccountData(resetUiPrefs: Boolean = true) = withContext(Dispatchers.IO) {
        dao.clearAllNotes()
        dao.clearAllFolders()
        dao.clearAllPendingDeletes()
        folderIdCache.clear()
        knownLocalFolders.clear()
        if (resetUiPrefs) {
            prefsStore.resetAccountUiState()
        } else {
            prefsStore.isSeeded = false
            prefsStore.clearReminders()
        }
        onNotesChanged()
    }

    suspend fun signOut() {
        val session = prefsStore.loadSession()
        if (session != null) {
            runCatching { authClient.signOut(session.accessToken) }
        }
        prefsStore.clearSession()
        prefsStore.lastUserId = null
        clearAllLocalAccountData(resetUiPrefs = true)
    }

    suspend fun purgeExpiredTrashAndSeedIfNeeded(): Boolean = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - 30L * 86_400_000L
        val expiredIds = dao.getExpiredTrashedIds(cutoff)
        if (expiredIds.isNotEmpty()) {
            dao.recordPendingDeletes(expiredIds.map { DeletedNoteEntity(it) })
            dao.deleteNotesByIds(expiredIds)
        }

        val currentNotes = dao.getAllNotes()
        if (currentNotes.isEmpty() && !prefsStore.isSeeded) {
            seedStarterNotes()
            return@withContext true
        }
        false
    }

    private suspend fun seedStarterNotes() {
        val starters = Templates.createSeedNotes()
        val hasSession = prefsStore.loadSession() != null
        dao.upsertFolder(FolderEntity(name = "Jurnal"))
        dao.upsertNotes(starters.map { NoteEntity.fromDomain(it, pendingSync = hasSession) })
        prefsStore.isSeeded = true
    }

    suspend fun saveNoteLocal(note: Note, notifyWidget: Boolean = true) = withContext(Dispatchers.IO) {
        val hasSession = prefsStore.loadSession() != null
        if (note.folder.isNotBlank()) {
            ensureFolderLocal(note.folder)
        }
        dao.upsertNote(NoteEntity.fromDomain(note, pendingSync = hasSession))
        if (notifyWidget) onNotesChanged()
    }

    fun notifyWidgetRefresh() = onNotesChanged()

    suspend fun ensureFolderLocal(name: String) = withContext(Dispatchers.IO) {
        val trimmed = name.trim().take(40)
        if (trimmed.isEmpty()) return@withContext
        if (knownLocalFolders.add(trimmed)) {
            dao.insertFolderIgnore(FolderEntity(name = trimmed))
        }
    }

    suspend fun renameFolder(oldName: String, rawNewName: String): Boolean = withContext(Dispatchers.IO) {
        val newName = rawNewName.trim().take(40)
        if (newName.isEmpty() || newName == oldName) return@withContext false
        val hasSession = prefsStore.loadSession() != null
        val now = System.currentTimeMillis()
        val remoteId = folderIdCache.remove(oldName)
            ?: dao.getAllFolders().firstOrNull { it.name == oldName }?.remoteId
        dao.deleteFolderByName(oldName)
        dao.upsertFolder(FolderEntity(name = newName, remoteId = remoteId))
        dao.renameFolderInNotes(oldName, newName, now, pendingSync = hasSession)
        knownLocalFolders.remove(oldName)
        knownLocalFolders.add(newName)
        if (remoteId != null) {
            folderIdCache[newName] = remoteId
            if (hasSession) {
                runCatching {
                    val session = getValidSession() ?: return@runCatching
                    restClient.renameFolder(session.accessToken, remoteId, newName)
                }
            }
        }
        onNotesChanged()
        true
    }

    suspend fun deleteFolder(name: String) = withContext(Dispatchers.IO) {
        val hasSession = prefsStore.loadSession() != null
        val now = System.currentTimeMillis()
        val remoteId = folderIdCache.remove(name)
            ?: dao.getAllFolders().firstOrNull { it.name == name }?.remoteId
        dao.clearFolderInNotes(name, now, pendingSync = hasSession)
        dao.deleteFolderByName(name)
        knownLocalFolders.remove(name)
        if (hasSession && remoteId != null) {
            runCatching {
                val session = getValidSession() ?: return@runCatching
                restClient.deleteFolder(session.accessToken, remoteId)
            }
        }
        onNotesChanged()
    }

    suspend fun setPinnedBatch(ids: List<String>, pinned: Boolean) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        val hasSession = prefsStore.loadSession() != null
        dao.updatePinnedForIds(ids, pinned, System.currentTimeMillis(), pendingSync = hasSession)
        onNotesChanged()
    }

    suspend fun moveFolderBatch(ids: List<String>, folder: String) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        val trimmed = folder.trim().take(40)
        if (trimmed.isNotBlank()) ensureFolderLocal(trimmed)
        val hasSession = prefsStore.loadSession() != null
        dao.moveFolderForIds(ids, trimmed, System.currentTimeMillis(), pendingSync = hasSession)
        onNotesChanged()
    }

    suspend fun setTrashedBatch(ids: List<String>, trashedAt: Long) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        val hasSession = prefsStore.loadSession() != null
        dao.setTrashedForIds(ids, trashedAt, System.currentTimeMillis(), pendingSync = hasSession)
        onNotesChanged()
    }

    suspend fun deleteNoteForever(noteId: String) = withContext(Dispatchers.IO) {
        dao.deleteNoteById(noteId)
        val hasSession = prefsStore.loadSession() != null
        if (hasSession) {
            dao.recordPendingDelete(DeletedNoteEntity(noteId))
            runCatching {
                val session = getValidSession() ?: return@runCatching
                restClient.deleteNote(session.accessToken, noteId)
                dao.clearPendingDelete(noteId)
            }
        }
        onNotesChanged()
    }

    suspend fun pushNoteToCloud(note: Note): SyncStatus = withContext(Dispatchers.IO) {
        val session = getValidSession() ?: return@withContext SyncStatus.LOCAL
        try {
            val folderId = if (note.folder.isNotBlank()) ensureRemoteFolderId(session.accessToken, session.user.id, note.folder) else null
            restClient.upsertNote(session.accessToken, session.user.id, note, folderId)
            dao.markNoteSynced(note.id, note.updated)
            SyncStatus.SAVED
        } catch (e: SupabaseRestClient.UnauthorizedException) {
            val refreshed = refreshAccessToken()
            if (refreshed != null) {
                try {
                    val folderId = if (note.folder.isNotBlank()) ensureRemoteFolderId(refreshed.accessToken, refreshed.user.id, note.folder) else null
                    restClient.upsertNote(refreshed.accessToken, refreshed.user.id, note, folderId)
                    dao.markNoteSynced(note.id, note.updated)
                    SyncStatus.SAVED
                } catch (_: Exception) {
                    SyncStatus.ERROR
                }
            } else {
                SyncStatus.ERROR
            }
        } catch (_: Exception) {
            SyncStatus.ERROR
        }
    }

    suspend fun pushSettingsToCloud(prefs: UserPrefs) = withContext(Dispatchers.IO) {
        val session = getValidSession() ?: return@withContext
        runCatching {
            restClient.upsertSettings(session.accessToken, session.user.id, prefs, prefsStore.isSeeded)
        }
    }

    suspend fun syncWithCloud(): Result<UserPrefs?> = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val session = getValidSession() ?: return@runCatching null
                try {
                    syncWithCloudOnce(session)
                } catch (e: SupabaseRestClient.UnauthorizedException) {
                    val refreshed = refreshAccessToken() ?: throw e
                    syncWithCloudOnce(refreshed)
                }
            }
        }
    }

    private suspend fun syncWithCloudOnce(session: AuthSession): UserPrefs? {
        val syncUserId = session.user.id
        fun isStillSameUser(): Boolean = prefsStore.loadSession()?.user?.id == syncUserId

        if (!isStillSameUser()) return null

        // 1. Push any pending local deletions
        for (del in dao.getPendingDeletes()) {
            if (!isStillSameUser()) return null
            try {
                restClient.deleteNote(session.accessToken, del.id)
                dao.clearPendingDelete(del.id)
            } catch (e: SupabaseRestClient.UnauthorizedException) {
                throw e
            } catch (_: Exception) {
                // Keep pending delete for next sync
            }
        }

        // 2. Refresh folders in a single batch write
        val remoteFolders = restClient.fetchFolders(session.accessToken)
        if (!isStillSameUser()) return null
        folderIdCache.clear()
        val namesById = mutableMapOf<String, String>()
        val remoteFolderNames = HashSet<String>(remoteFolders.size)
        val remoteFolderEntities = remoteFolders.map { f ->
            folderIdCache[f.name] = f.id
            namesById[f.id] = f.name
            remoteFolderNames.add(f.name)
            knownLocalFolders.add(f.name)
            FolderEntity(name = f.name, remoteId = f.id)
        }
        if (remoteFolderEntities.isNotEmpty()) {
            dao.upsertFolders(remoteFolderEntities)
        }

        // 3. Push any local folders that are referenced by pending notes or created locally
        val localFolders = dao.getAllFolders()
        val createdFolderEntities = mutableListOf<FolderEntity>()
        for (lf in localFolders) {
            if (!isStillSameUser()) return null
            if (!folderIdCache.containsKey(lf.name)) {
                val created = restClient.ensureFolder(session.accessToken, session.user.id, lf.name)
                folderIdCache[created.name] = created.id
                namesById[created.id] = created.name
                remoteFolderNames.add(created.name)
                knownLocalFolders.add(created.name)
                createdFolderEntities.add(FolderEntity(name = created.name, remoteId = created.id))
            }
        }
        if (createdFolderEntities.isNotEmpty()) {
            dao.upsertFolders(createdFolderEntities)
        }

        // 4. Push any locally pending notes belonging to this user
        val pendingNotes = dao.getPendingSyncNotes()
        for (pn in pendingNotes) {
            if (!isStillSameUser()) return null
            val domain = pn.toDomain()
            val fId = if (domain.folder.isNotBlank()) ensureRemoteFolderId(session.accessToken, session.user.id, domain.folder) else null
            restClient.upsertNote(session.accessToken, session.user.id, domain, fId)
            dao.markNoteSynced(domain.id, domain.updated)
        }

        // 5. Pull remote notes, merge by updated timestamp, and prune stale synced notes removed remotely
        val remoteNotes = restClient.fetchAllNotes(session.accessToken, namesById)
        if (!isStillSameUser()) return null
        val remoteIds = remoteNotes.mapTo(HashSet(remoteNotes.size)) { it.id }
        val localNotes = dao.getAllNotes()
        val localById = localNotes.associateBy { it.id }
        val toUpsert = mutableListOf<NoteEntity>()
        for (rn in remoteNotes) {
            val local = localById[rn.id]
            if (local == null || (!local.pendingSync && rn.updated >= local.updated)) {
                toUpsert.add(NoteEntity.fromDomain(rn, pendingSync = false))
            }
        }
        val toDeleteIds = localNotes
            .filter { !it.pendingSync && it.id !in remoteIds }
            .map { it.id }
        var localChanged = false
        if (toUpsert.isNotEmpty()) {
            dao.upsertNotes(toUpsert)
            localChanged = true
        }
        if (toDeleteIds.isNotEmpty()) {
            dao.deleteNotesByIds(toDeleteIds)
            localChanged = true
        }

        // Remove stale local folders not present in the active account's remote set
        val staleFolders = dao.getAllFolders()
            .map { it.name }
            .filter { it !in remoteFolderNames }
        if (staleFolders.isNotEmpty()) {
            dao.deleteFoldersByNames(staleFolders)
            staleFolders.forEach { knownLocalFolders.remove(it) }
            localChanged = true
        }

        if (localChanged) {
            onNotesChanged()
        }

        // 6. Pull settings
        val remoteSettings = restClient.fetchSettings(session.accessToken)
        if (!isStillSameUser()) return null
        if (remoteSettings != null) {
            prefsStore.saveUserPrefs(remoteSettings.prefs)
            if (remoteSettings.seeded) prefsStore.isSeeded = true
        }

        // 7. Seed only if cloud & local both empty and never seeded for this user
        val allAfter = dao.getAllNotes()
        if (allAfter.isEmpty() && !prefsStore.isSeeded && remoteSettings?.seeded != true) {
            seedStarterNotes()
            restClient.upsertSettings(session.accessToken, session.user.id, prefsStore.loadUserPrefs(), true)
            for (sn in dao.getPendingSyncNotes()) {
                if (!isStillSameUser()) return null
                val d = sn.toDomain()
                val fId = if (d.folder.isNotBlank()) ensureRemoteFolderId(session.accessToken, session.user.id, d.folder) else null
                restClient.upsertNote(session.accessToken, session.user.id, d, fId)
                dao.markNoteSynced(d.id, d.updated)
            }
        }

        return remoteSettings?.prefs
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val activeUnlocked = dao.getAllNotes()
            .map { it.toDomain() }
            .filter { !it.isTrashed && !it.isLocked }
        val notesArr = JSONArray()
        for (n in activeUnlocked) {
            val tagsArr = JSONArray()
            n.tags.forEach { tagsArr.put(it) }
            notesArr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("title", n.title)
                    .put("body", n.body)
                    .put("folder", n.folder)
                    .put("tags", tagsArr)
                    .put("color", n.color.key)
                    .put("type", n.type.key)
                    .put("pinned", n.pinned)
                    .put("created", n.created)
                    .put("updated", n.updated)
                    .put("trashed", n.trashed)
                    .put("lock", JSONObject.NULL)
            )
        }
        JSONObject()
            .put("app", "teduh")
            .put("version", 1)
            .put("exported", SupabaseRestClient.formatIso(System.currentTimeMillis()))
            .put("notes", notesArr)
            .toString(2)
    }

    suspend fun importBackupJson(jsonText: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = jsonText.trim()
            val arr = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val root = JSONObject(trimmed)
                root.optJSONArray("notes") ?: throw IllegalArgumentException("Berkas cadangan tidak dikenali.")
            }
            val existingIds = dao.getAllNotes().mapTo(HashSet()) { it.id }
            val hasSession = prefsStore.loadSession() != null
            val notesToInsert = mutableListOf<NoteEntity>()
            val foldersToInsert = linkedSetOf<String>()
            val limit = minOf(arr.length(), 500)
            for (i in 0 until limit) {
                val o = arr.optJSONObject(i) ?: continue
                val rawId = o.optString("id", "")
                val id = if (UUID_REGEX.matches(rawId) && rawId !in existingIds) rawId else UUID.randomUUID().toString()
                existingIds.add(id)

                val tags = mutableListOf<String>()
                val tArr = o.optJSONArray("tags")
                if (tArr != null) {
                    for (j in 0 until minOf(tArr.length(), 12)) {
                        val tag = tArr.optString(j).trim().take(24)
                        if (tag.isNotEmpty() && tag !in tags) tags.add(tag)
                    }
                }

                val lockObj = o.optJSONObject("lock")
                val lock = lockObj?.let {
                    val s = it.optString("s")
                    val iv = it.optString("iv")
                    val ct = it.optString("ct")
                    if (s.isNotEmpty() && iv.isNotEmpty() && ct.isNotEmpty()) NoteLock(s, iv, ct) else null
                }

                val now = System.currentTimeMillis()
                val folder = o.optString("folder", "").trim().take(40)
                val note = Note(
                    id = id,
                    title = o.optString("title", "").take(200),
                    body = o.optString("body", "").take(200_000),
                    folder = folder,
                    tags = tags,
                    color = NoteColor.fromKey(o.optString("color", "none")),
                    type = NoteType.fromKey(o.optString("type", "md")),
                    pinned = o.optBoolean("pinned", false),
                    created = o.optLong("created", now).takeIf { it > 0L } ?: now,
                    updated = o.optLong("updated", now).takeIf { it > 0L } ?: now,
                    trashed = o.optLong("trashed", 0L),
                    lock = lock
                )
                if (folder.isNotBlank() && knownLocalFolders.add(folder)) {
                    foldersToInsert.add(folder)
                }
                notesToInsert.add(NoteEntity.fromDomain(note, pendingSync = hasSession))
            }
            if (foldersToInsert.isNotEmpty()) {
                dao.upsertFolders(foldersToInsert.map { FolderEntity(name = it) })
            }
            if (notesToInsert.isNotEmpty()) {
                dao.upsertNotes(notesToInsert)
            }
            notesToInsert.size
        }
    }

    private suspend fun ensureRemoteFolderId(accessToken: String, userId: String, name: String): String {
        folderIdCache[name]?.let { return it }
        val remote = restClient.ensureFolder(accessToken, userId, name)
        folderIdCache[remote.name] = remote.id
        dao.upsertFolder(FolderEntity(name = remote.name, remoteId = remote.id))
        return remote.id
    }

    private suspend fun getValidSession(): AuthSession? = sessionMutex.withLock {
        val current = prefsStore.loadSession() ?: return null
        val nowSec = System.currentTimeMillis() / 1000L
        if (current.expiresAtEpochSec > nowSec + 60L) {
            return current
        }
        return refreshAccessTokenLocked(current)
    }

    private suspend fun refreshAccessToken(): AuthSession? = sessionMutex.withLock {
        val current = prefsStore.loadSession() ?: return null
        return refreshAccessTokenLocked(current)
    }

    private suspend fun refreshAccessTokenLocked(current: AuthSession): AuthSession? {
        val res = authClient.refreshSession(current.refreshToken)
        return res.getOrNull()?.also { prefsStore.saveSession(it) }
    }

    companion object {
        private val UUID_REGEX = Regex(
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
            RegexOption.IGNORE_CASE
        )
    }
}
