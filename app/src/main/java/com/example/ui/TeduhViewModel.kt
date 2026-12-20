package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AmbientSound
import com.example.data.Note
import com.example.data.NoteColor
import com.example.data.NoteFilter
import com.example.data.NoteTemplate
import com.example.data.NoteType
import com.example.data.SortMode
import com.example.data.SupabaseUser
import com.example.data.SyncStatus
import android.util.Log
import com.example.data.UserPrefs
import com.example.data.ai.AiAction
import com.example.data.ai.AiPanelState
import com.example.data.ai.NoteAiService
import com.example.data.audio.AmbientSoundEngine
import com.example.data.crypto.BiometricKeyStore
import com.example.data.crypto.NoteCrypto
import com.example.data.local.AttachmentStore
import com.example.data.repository.NoteRepository
import com.example.reminder.NoteReminder
import com.example.reminder.ReminderScheduler
import com.example.util.FormatKind
import com.example.util.MarkdownUtils
import com.example.util.Templates
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface ActiveDialog {
    data object NewFolder : ActiveDialog
    data class AddFolderForNote(val noteId: String) : ActiveDialog
    data class RenameFolder(val oldName: String) : ActiveDialog
    data class ConfirmDeleteFolder(val name: String) : ActiveDialog
    data object MoveSelectedToFolder : ActiveDialog
    data class ReminderPicker(val noteId: String, val noteTitle: String, val currentTriggerMs: Long?) : ActiveDialog
    data class LockNote(val noteId: String) : ActiveDialog
    data class UnlockNote(val noteId: String) : ActiveDialog
    data class ConfirmDeleteForever(val noteId: String, val title: String) : ActiveDialog
    data object ConfirmEmptyTrash : ActiveDialog
    data object ConfirmDeleteSelectedForever : ActiveDialog
    data object ConfirmLogout : ActiveDialog
}

sealed interface ActiveSheet {
    data object Settings : ActiveSheet
    data object Sound : ActiveSheet
    data object Templates : ActiveSheet
    data object ColorPicker : ActiveSheet
    data object NoteMore : ActiveSheet
    data object AiAssistant : ActiveSheet
}

sealed interface UiEvent {
    data class Toast(val message: String) : UiEvent
    data class OpenOAuthBrowser(val uri: Uri) : UiEvent
    data class ShareText(val title: String, val text: String) : UiEvent
    data class CopyText(val text: String) : UiEvent
    data class RequestExportSingle(val filename: String, val mimeType: String, val content: String) : UiEvent
    data class RequestExportAll(val filename: String, val content: String) : UiEvent
    data object RequestImportAll : UiEvent
}

data class NoteListItem(
    val note: Note,
    val displayTitle: String,
    val snippet: String,
    val timeText: String,
    val reminderAtMs: Long? = null
)

data class NoteListGroup(
    val header: String?,
    val items: List<NoteListItem>
)

data class EditorInputState(
    val noteId: String? = null,
    val title: String = "",
    val body: TextFieldValue = TextFieldValue(""),
    val titleRevision: Int = 0,
    val bodyRevision: Int = 0,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
)

data class TeduhUiState(
    val showLoginGate: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authError: String = "",
    val user: SupabaseUser? = null,
    val isLocalMode: Boolean = false,
    val prefs: UserPrefs = UserPrefs(),
    val filter: NoteFilter = NoteFilter.All,
    val searchQuery: String = "",
    val selectedNoteId: String? = null,
    val selectedIds: Set<String> = emptySet(),
    val isEditorOpenOnCompact: Boolean = false,
    val isPreviewMode: Boolean = false,
    val isFocusMode: Boolean = false,
    val isSyncing: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
    val activeSound: AmbientSound = AmbientSound.OFF,
    val activeDialog: ActiveDialog? = null,
    val activeSheet: ActiveSheet? = null,
    val unlockedIds: Set<String> = emptySet(),
    val reminders: Map<String, NoteReminder> = emptyMap(),
    val allNotes: List<Note> = emptyList(),
    val visibleCount: Int = 0,
    val groupedNotes: List<NoteListGroup> = emptyList(),
    val folderList: List<String> = emptyList(),
    val allTags: List<String> = emptyList(),
    val totalActiveCount: Int = 0,
    val pinnedCount: Int = 0,
    val lockedCount: Int = 0,
    val trashCount: Int = 0,
    val folderCounts: Map<String, Int> = emptyMap(),
    val isBiometricAvailable: Boolean = false,
    val isBiometricEnabled: Boolean = true,
    val needsBiometricEnroll: Boolean = false,
    val biometricStatusText: String = "Siap dipakai untuk membuka catatan terkunci"
) {
    val selectedNote: Note? get() = allNotes.firstOrNull { it.id == selectedNoteId }
    val isSelectedNoteLockedClosed: Boolean
        get() = selectedNote?.let { it.isLocked && it.id !in unlockedIds } ?: false
}

private data class ListQuery(
    val filter: NoteFilter,
    val searchQuery: String,
    val sortBy: SortMode,
    val reminders: Map<String, NoteReminder>
)

private data class DerivedNotesData(
    val allNotes: List<Note> = emptyList(),
    val visibleCount: Int = 0,
    val groupedNotes: List<NoteListGroup> = emptyList(),
    val folderList: List<String> = emptyList(),
    val allTags: List<String> = emptyList(),
    val totalActiveCount: Int = 0,
    val pinnedCount: Int = 0,
    val lockedCount: Int = 0,
    val trashCount: Int = 0,
    val folderCounts: Map<String, Int> = emptyMap()
)

private data class LocalSessionState(
    val showLoginGate: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authError: String = "",
    val user: SupabaseUser? = null,
    val isLocalMode: Boolean = false,
    val prefs: UserPrefs = UserPrefs(),
    val filter: NoteFilter = NoteFilter.All,
    val searchQuery: String = "",
    val selectedNoteId: String? = null,
    val selectedIds: Set<String> = emptySet(),
    val isEditorOpenOnCompact: Boolean = false,
    val isPreviewMode: Boolean = false,
    val isFocusMode: Boolean = false,
    val isSyncing: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
    val activeSound: AmbientSound = AmbientSound.OFF,
    val activeDialog: ActiveDialog? = null,
    val activeSheet: ActiveSheet? = null,
    val unlockedIds: Set<String> = emptySet(),
    val reminders: Map<String, NoteReminder> = emptyMap(),
    val isBiometricAvailable: Boolean = false,
    val isBiometricEnabled: Boolean = true,
    val needsBiometricEnroll: Boolean = false,
    val biometricStatusText: String = "Memeriksa sensor…"
)

class TeduhViewModel(
    private val repository: NoteRepository,
    private val soundEngine: AmbientSoundEngine,
    private val bioStore: BiometricKeyStore? = null,
    private val aiService: NoteAiService = NoteAiService()
) : ViewModel() {

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val localState = MutableStateFlow(initLocalState())
    private val _editorState = MutableStateFlow(EditorInputState())
    val editorState: StateFlow<EditorInputState> = _editorState.asStateFlow()

    private val _aiState = MutableStateFlow<AiPanelState>(AiPanelState.Hidden)
    val aiState: StateFlow<AiPanelState> = _aiState.asStateFlow()

    private val unlockedKeys = mutableMapOf<String, NoteCrypto.UnlockedKey>()

    private var saveJob: Job? = null
    private var cloudPushJob: Job? = null
    private var sealJob: Job? = null
    private var settingsPushJob: Job? = null
    private var aiJob: Job? = null

    // Plain mutable snapshots keep typing 100% synchronous without StateFlow round-trips
    @Volatile
    private var latestTitle: String = ""
    @Volatile
    private var latestBody: TextFieldValue = TextFieldValue("")
    private var titleRev: Int = 0
    private var bodyRev: Int = 0

    // Undo/redo history (up to 120 snapshots with typing burst coalescing)
    private var histNoteId: String? = null
    private val histStack = mutableListOf<String>()
    private var histIndex = 0
    private var histTimestamp = 0L
    private var histLastDelta = 0 // +1 insert, -1 delete, 0 other
    private val maxHistory = 120

    private var lastSyncAtMs = 0L
    private var pendingOpenNoteId: String? = null
    private var authBusyResetJob: Job? = null
    private var isExchangingAuth: Boolean = false
    private var lastHandledAuthCode: String? = null

    private val listQueryFlow = localState
        .map { ListQuery(it.filter, it.searchQuery, it.prefs.sortBy, it.reminders) }
        .distinctUntilChanged()

    private val derivedNotesFlow: StateFlow<DerivedNotesData> = combine(
        repository.notesFlow,
        repository.foldersFlow,
        listQueryFlow
    ) { notes, dbFolders, q ->
        val active = ArrayList<Note>(notes.size)
        var pinnedCnt = 0
        var lockedCnt = 0
        var trashCnt = 0
        val folderCnts = HashMap<String, Int>()
        val folderSet = HashSet<String>(dbFolders.size + 8)
        folderSet.addAll(dbFolders)
        val tagSet = HashSet<String>()

        for (n in notes) {
            if (n.isTrashed) {
                trashCnt++
            } else {
                active.add(n)
                if (n.pinned) pinnedCnt++
                if (n.isLocked) lockedCnt++
                if (n.folder.isNotBlank()) {
                    folderSet.add(n.folder)
                    folderCnts[n.folder] = (folderCnts[n.folder] ?: 0) + 1
                }
                for (t in n.tags) tagSet.add(t)
            }
        }

        val folders = folderSet.sortedWith(String.CASE_INSENSITIVE_ORDER)
        val tags = tagSet.sortedWith(String.CASE_INSENSITIVE_ORDER)
        val visible = filterAndSort(notes, q.filter, q.searchQuery, q.sortBy)
        val dateCtx = MarkdownUtils.DateContext()
        val grouped = buildGroups(visible, q.filter, q.sortBy, q.reminders, dateCtx)

        DerivedNotesData(
            allNotes = notes,
            visibleCount = visible.size,
            groupedNotes = grouped,
            folderList = folders,
            allTags = tags,
            totalActiveCount = active.size,
            pinnedCount = pinnedCnt,
            lockedCount = lockedCnt,
            trashCount = trashCnt,
            folderCounts = folderCnts
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DerivedNotesData()
        )

    val uiState: StateFlow<TeduhUiState> = combine(
        derivedNotesFlow,
        localState
    ) { d, s ->
        val validSelectedId = s.selectedNoteId?.takeIf { id -> d.allNotes.any { it.id == id } }
        TeduhUiState(
            showLoginGate = s.showLoginGate,
            isAuthBusy = s.isAuthBusy,
            authError = s.authError,
            user = s.user,
            isLocalMode = s.isLocalMode,
            prefs = s.prefs,
            filter = s.filter,
            searchQuery = s.searchQuery,
            selectedNoteId = validSelectedId,
            selectedIds = s.selectedIds.filterTo(HashSet()) { id -> d.allNotes.any { it.id == id } },
            isEditorOpenOnCompact = s.isEditorOpenOnCompact && validSelectedId != null,
            isPreviewMode = s.isPreviewMode,
            isFocusMode = s.isFocusMode,
            isSyncing = s.isSyncing,
            syncStatus = s.syncStatus,
            activeSound = s.activeSound,
            activeDialog = s.activeDialog,
            activeSheet = s.activeSheet,
            unlockedIds = s.unlockedIds,
            reminders = s.reminders,
            allNotes = d.allNotes,
            visibleCount = d.visibleCount,
            groupedNotes = d.groupedNotes,
            folderList = d.folderList,
            allTags = d.allTags,
            totalActiveCount = d.totalActiveCount,
            pinnedCount = d.pinnedCount,
            lockedCount = d.lockedCount,
            trashCount = d.trashCount,
            folderCounts = d.folderCounts,
            isBiometricAvailable = s.isBiometricAvailable,
            isBiometricEnabled = s.isBiometricEnabled,
            needsBiometricEnroll = s.needsBiometricEnroll,
            biometricStatusText = s.biometricStatusText
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TeduhUiState(prefs = repository.loadUserPrefs())
    )

    fun currentEditorBodyText(): String = latestBody.text
    fun currentEditorBodyValue(): TextFieldValue = latestBody

    private fun initLocalState(): LocalSessionState {
        val prefs = repository.loadUserPrefs()
        val session = repository.loadSession()
        val now = System.currentTimeMillis()
        val reminders = repository.loadReminders().filterValues { it.triggerAtMs > now - 3_600_000L }
        soundEngine.setVolume(prefs.soundVolume)
        return LocalSessionState(
            showLoginGate = session == null,
            user = session?.user,
            isLocalMode = false,
            prefs = prefs,
            syncStatus = if (session != null) SyncStatus.SYNCING else SyncStatus.LOCAL,
            reminders = reminders,
            isBiometricAvailable = bioStore?.isBiometricAvailable() ?: false,
            isBiometricEnabled = bioStore?.isBiometricEnabled() ?: false,
            needsBiometricEnroll = bioStore?.needsBiometricEnroll() ?: false,
            biometricStatusText = bioStore?.biometricStatusLabel() ?: "Biometrik belum tersedia di perangkat ini"
        )
    }

    init {
        viewModelScope.launch {
            derivedNotesFlow.collect { data ->
                val pending = pendingOpenNoteId
                if (pending != null && data.allNotes.any { it.id == pending }) {
                    pendingOpenNoteId = null
                    openNote(pending)
                }
            }
        }
        viewModelScope.launch {
            val session = repository.loadSession()
            if (session != null) {
                syncNow()
            } else {
                localState.update { it.copy(syncStatus = SyncStatus.LOCAL) }
            }
        }
    }

    fun openNoteWhenReady(noteId: String) {
        if (derivedNotesFlow.value.allNotes.any { it.id == noteId }) {
            openNote(noteId)
        } else {
            pendingOpenNoteId = noteId
        }
    }

    /* ---------------- Auth & Sync ---------------- */

    fun startGoogleSignIn() {
        if (isExchangingAuth) return
        authBusyResetJob?.cancel()
        localState.update { it.copy(isAuthBusy = true, authError = "") }
        runCatching { repository.startGoogleOAuth() }
            .onSuccess { pkce ->
                _events.tryEmit(UiEvent.OpenOAuthBrowser(pkce.authUrl))
                // Reset busy after short delay only if user dismisses browser without redirect
                authBusyResetJob = viewModelScope.launch {
                    delay(3500L)
                    if (!isExchangingAuth) {
                        localState.update { it.copy(isAuthBusy = false) }
                    }
                }
            }
            .onFailure { err ->
                localState.update {
                    it.copy(
                        isAuthBusy = false,
                        authError = err.message ?: "Gagal membuka halaman Google."
                    )
                }
            }
    }

    fun onOAuthBrowserLaunchFailed(message: String) {
        authBusyResetJob?.cancel()
        isExchangingAuth = false
        localState.update { it.copy(isAuthBusy = false, authError = message) }
    }

    private fun parseFragmentParams(uri: Uri): Map<String, String> {
        val raw = uri.fragment.orEmpty()
        if (raw.isBlank()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (pair in raw.split('&')) {
            val eq = pair.indexOf('=')
            if (eq <= 0) continue
            val k = runCatching { java.net.URLDecoder.decode(pair.substring(0, eq), "UTF-8") }.getOrDefault("")
            val v = runCatching { java.net.URLDecoder.decode(pair.substring(eq + 1), "UTF-8") }.getOrDefault("")
            if (k.isNotBlank()) out[k] = v
        }
        return out
    }

    fun handleOAuthCallback(uri: Uri) {
        authBusyResetJob?.cancel()
        val fragment = parseFragmentParams(uri)
        val err = uri.getQueryParameter("error_description")
            ?: fragment["error_description"]
            ?: uri.getQueryParameter("error")
            ?: fragment["error"]
        if (!err.isNullOrBlank()) {
            isExchangingAuth = false
            localState.update {
                it.copy(isAuthBusy = false, showLoginGate = true, authError = "Login dibatalkan: $err")
            }
            return
        }
        val code = uri.getQueryParameter("code") ?: fragment["code"]
        if (!code.isNullOrBlank()) {
            if (code == lastHandledAuthCode) return
            lastHandledAuthCode = code
            val previousUserId = localState.value.user?.id
            isExchangingAuth = true
            localState.update { it.copy(isAuthBusy = true, authError = "") }
            viewModelScope.launch {
                repository.completeGoogleOAuth(code)
                    .onSuccess { session ->
                        isExchangingAuth = false
                        onAccountSignedIn(session.user, accountChanged = previousUserId != session.user.id)
                    }
                    .onFailure { e ->
                        isExchangingAuth = false
                        lastHandledAuthCode = null
                        localState.update {
                            it.copy(
                                isAuthBusy = false,
                                showLoginGate = true,
                                authError = e.message ?: "Gagal menyelesaikan login Google."
                            )
                        }
                    }
            }
            return
        }
        val accessToken = fragment["access_token"]
        val refreshToken = fragment["refresh_token"]
        if (!accessToken.isNullOrBlank() && !refreshToken.isNullOrBlank()) {
            val expiresIn = fragment["expires_in"]?.toLongOrNull() ?: 3600L
            val expiresAt = (System.currentTimeMillis() / 1000L) + expiresIn
            val previousUserId = localState.value.user?.id
            isExchangingAuth = true
            localState.update { it.copy(isAuthBusy = true, authError = "") }
            viewModelScope.launch {
                repository.completeGoogleOAuthWithTokens(accessToken, refreshToken, expiresAt)
                    .onSuccess { session ->
                        isExchangingAuth = false
                        onAccountSignedIn(session.user, accountChanged = previousUserId != session.user.id)
                    }
                    .onFailure { e ->
                        isExchangingAuth = false
                        localState.update {
                            it.copy(
                                isAuthBusy = false,
                                showLoginGate = true,
                                authError = e.message ?: "Gagal memverifikasi akun Google."
                            )
                        }
                    }
            }
            return
        }
        isExchangingAuth = false
        localState.update {
            it.copy(
                isAuthBusy = false,
                showLoginGate = true,
                authError = "Kode login tidak ditemukan. Silakan coba masuk lagi."
            )
        }
    }

    private fun onAccountSignedIn(user: SupabaseUser, accountChanged: Boolean) {
        if (accountChanged) {
            cancelAllBackgroundJobs()
            unlockedKeys.clear()
            histNoteId = null
            histStack.clear()
            histIndex = 0
            lastSyncAtMs = 0L
            _aiState.value = AiPanelState.Hidden
            latestTitle = ""
            latestBody = TextFieldValue("")
            titleRev++
            bodyRev++
            _editorState.value = EditorInputState(
                noteId = null,
                title = "",
                body = latestBody,
                titleRevision = titleRev,
                bodyRevision = bodyRev,
                canUndo = false,
                canRedo = false
            )
        }
        val freshPrefs = repository.loadUserPrefs()
        val freshReminders = repository.loadReminders()
        soundEngine.setVolume(freshPrefs.soundVolume)
        localState.update {
            it.copy(
                showLoginGate = false,
                isAuthBusy = false,
                authError = "",
                user = user,
                isLocalMode = false,
                prefs = freshPrefs,
                reminders = freshReminders,
                filter = if (accountChanged) NoteFilter.All else it.filter,
                searchQuery = if (accountChanged) "" else it.searchQuery,
                selectedNoteId = if (accountChanged) null else it.selectedNoteId,
                selectedIds = if (accountChanged) emptySet() else it.selectedIds,
                isEditorOpenOnCompact = if (accountChanged) false else it.isEditorOpenOnCompact,
                isPreviewMode = false,
                isFocusMode = false,
                unlockedIds = if (accountChanged) emptySet() else it.unlockedIds,
                syncStatus = SyncStatus.SYNCING,
                isSyncing = false
            )
        }
        toast("Berhasil masuk sebagai ${user.displayName}")
        syncNow()
    }

    fun openLoginFromApp() {
        closeSheet()
        localState.update { it.copy(showLoginGate = true, authError = "") }
    }

    fun syncNow(silent: Boolean = false) {
        if (repository.loadSession() == null) {
            localState.update { it.copy(syncStatus = SyncStatus.LOCAL, isSyncing = false) }
            return
        }
        if (localState.value.isSyncing) return
        viewModelScope.launch {
            lastSyncAtMs = System.currentTimeMillis()
            localState.update { it.copy(syncStatus = SyncStatus.SYNCING, isSyncing = !silent) }
            repository.purgeExpiredTrashAndSeedIfNeeded()
            repository.syncWithCloud()
                .onSuccess { remotePrefs ->
                    if (remotePrefs != null) {
                        soundEngine.setVolume(remotePrefs.soundVolume)
                        localState.update { it.copy(prefs = remotePrefs, syncStatus = SyncStatus.SAVED, isSyncing = false) }
                    } else {
                        localState.update { it.copy(syncStatus = SyncStatus.SAVED, isSyncing = false) }
                    }
                }
                .onFailure { err ->
                    Log.w("TeduhSync", "Sync failed", err)
                    localState.update { it.copy(syncStatus = SyncStatus.ERROR, isSyncing = false) }
                    if (!silent) {
                        val msg = when {
                            err is com.example.data.remote.SupabaseRestClient.UnauthorizedException ->
                                "Sesi berakhir. Silakan keluar lalu masuk kembali."
                            err is java.io.IOException ->
                                "Koneksi internet terputus. Data tetap aman di perangkat."
                            !err.message.isNullOrBlank() ->
                                "${err.message}. Data tetap aman di perangkat."
                            else ->
                                "Gagal menyinkronkan ke Supabase. Data tetap aman di perangkat."
                        }
                        toast(msg)
                    }
                }
        }
    }

    fun syncOnForeground() {
        if (!hasSession()) return
        if (System.currentTimeMillis() - lastSyncAtMs >= AUTO_SYNC_COOLDOWN_MS) {
            syncNow(silent = true)
        }
    }

    fun syncOnReconnect() {
        if (!hasSession()) return
        if (System.currentTimeMillis() - lastSyncAtMs >= 5_000L) {
            syncNow(silent = true)
        }
    }

    fun confirmLogout() {
        viewModelScope.launch {
            dismissDialog()
            // Flush current user's pending edit synchronously BEFORE wiping local DB & session
            flushPendingSaveSuspend()
            cancelAllBackgroundJobs()
            stopAmbientSound()
            repository.signOut()
            unlockedKeys.clear()
            histNoteId = null
            histStack.clear()
            histIndex = 0
            lastSyncAtMs = 0L
            lastHandledAuthCode = null
            isExchangingAuth = false
            authBusyResetJob?.cancel()
            repository.isLocalModeChosen = false
            _aiState.value = AiPanelState.Hidden
            latestTitle = ""
            latestBody = TextFieldValue("")
            titleRev++
            bodyRev++
            _editorState.value = EditorInputState(
                noteId = null,
                title = "",
                body = latestBody,
                titleRevision = titleRev,
                bodyRevision = bodyRev,
                canUndo = false,
                canRedo = false
            )
            localState.update {
                it.copy(
                    user = null,
                    isLocalMode = false,
                    showLoginGate = true,
                    prefs = UserPrefs(),
                    filter = NoteFilter.All,
                    searchQuery = "",
                    unlockedIds = emptySet(),
                    reminders = emptyMap(),
                    selectedNoteId = null,
                    selectedIds = emptySet(),
                    isEditorOpenOnCompact = false,
                    isPreviewMode = false,
                    isFocusMode = false,
                    isSyncing = false,
                    syncStatus = SyncStatus.LOCAL,
                    authError = ""
                )
            }
            toast("Berhasil keluar")
        }
    }

    private fun cancelAllBackgroundJobs() {
        saveJob?.cancel(); saveJob = null
        cloudPushJob?.cancel(); cloudPushJob = null
        sealJob?.cancel(); sealJob = null
        settingsPushJob?.cancel(); settingsPushJob = null
        aiJob?.cancel(); aiJob = null
    }

    /* ---------------- Navigation & Filters ---------------- */

    fun selectFilter(filter: NoteFilter) {
        localState.update { it.copy(filter = filter, isEditorOpenOnCompact = false, selectedIds = emptySet()) }
    }

    fun updateSearchQuery(query: String) {
        localState.update { it.copy(searchQuery = query) }
    }

    fun updateSort(sort: SortMode) {
        val next = localState.value.prefs.copy(sortBy = sort)
        repository.saveUserPrefs(next)
        localState.update { it.copy(prefs = next) }
        scheduleSettingsPush(next)
    }

    fun closeEditorToList() {
        flushPendingSave()
        localState.update { it.copy(isEditorOpenOnCompact = false, isFocusMode = false) }
    }

    /* ---------------- Note CRUD ---------------- */

    fun createNewNote(template: NoteTemplate? = null) {
        val f = localState.value.filter
        val folder = if (f is NoteFilter.Folder) f.name else ""
        val tags = if (f is NoteFilter.Tag) listOf(f.name) else emptyList()
        val now = System.currentTimeMillis()
        val note = Note(
            id = UUID.randomUUID().toString(),
            title = template?.titleProvider?.invoke().orEmpty(),
            body = template?.body.orEmpty(),
            folder = folder,
            tags = tags,
            color = NoteColor.NONE,
            type = template?.type ?: NoteType.MD,
            pinned = false,
            created = now,
            updated = now
        )
        val nextFilter = if (f is NoteFilter.Trash || f is NoteFilter.Locked || f is NoteFilter.Pinned) {
            NoteFilter.All
        } else f

        viewModelScope.launch {
            repository.saveNoteLocal(note)
            resetHistory(note.id, note.body)
            _aiState.value = AiPanelState.Hidden
            latestTitle = note.title
            latestBody = TextFieldValue(note.body, TextRange(note.body.length))
            titleRev++
            bodyRev++
            _editorState.value = EditorInputState(
                noteId = note.id,
                title = latestTitle,
                body = latestBody,
                titleRevision = titleRev,
                bodyRevision = bodyRev,
                canUndo = false,
                canRedo = false
            )
            localState.update {
                it.copy(
                    filter = nextFilter,
                    selectedNoteId = note.id,
                    isEditorOpenOnCompact = true,
                    isPreviewMode = false,
                    isFocusMode = false
                )
            }
            scheduleCloudPush(note)
        }
    }

    fun openNote(noteId: String, startEditing: Boolean = false) {
        val prevId = localState.value.selectedNoteId
        if (prevId != null && prevId != noteId) {
            flushPendingSave()
            // Auto-relock previous locked note on exit (matches HTML app)
            if (unlockedKeys.remove(prevId) != null) {
                localState.update { it.copy(unlockedIds = it.unlockedIds - prevId) }
            }
        }
        val note = derivedNotesFlow.value.allNotes.firstOrNull { it.id == noteId } ?: return
        val isUnlocked = unlockedKeys[noteId]
        val bodyText = if (note.isLocked) isUnlocked?.body.orEmpty() else note.body
        val openInPreview = !startEditing && (note.isLocked || bodyText.isNotBlank())
        resetHistory(note.id, bodyText)
        _aiState.value = AiPanelState.Hidden
        latestTitle = note.title
        latestBody = TextFieldValue(bodyText, TextRange(bodyText.length))
        titleRev++
        bodyRev++
        _editorState.value = EditorInputState(
            noteId = note.id,
            title = latestTitle,
            body = latestBody,
            titleRevision = titleRev,
            bodyRevision = bodyRev,
            canUndo = false,
            canRedo = false
        )
        localState.update {
            it.copy(
                selectedNoteId = note.id,
                isEditorOpenOnCompact = true,
                isPreviewMode = openInPreview,
                isFocusMode = false
            )
        }
    }

    /** Called on every title keystroke: updates local snapshot & schedules debounced save with zero StateFlow churn. */
    fun onTitleChanged(newTitle: String) {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        val sanitized = newTitle.take(200)
        if (sanitized == latestTitle) return
        latestTitle = sanitized
        scheduleSave(note.copy(title = sanitized, updated = System.currentTimeMillis()))
    }

    /** Called on every body keystroke: zero StateFlow emission, zero widget IPC, debounced Room/cloud writes. */
    fun onBodyChanged(newValue: TextFieldValue, pushToEditor: Boolean = false) {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        val closed = note.isLocked && note.id !in unlockedKeys
        if (closed) return

        val oldVal = latestBody
        val textChanged = newValue.text != oldVal.text
        latestBody = newValue

        if (pushToEditor) {
            bodyRev++
            _editorState.update {
                it.copy(
                    noteId = note.id,
                    body = newValue,
                    bodyRevision = bodyRev
                )
            }
        }
        if (!textChanged) return

        recordHistory(note.id, newValue.text, newValue.text.length - oldVal.text.length)

        if (note.isLocked) {
            val uk = unlockedKeys[note.id] ?: return
            unlockedKeys[note.id] = uk.copy(body = newValue.text)
            sealJob?.cancel()
            val noteId = note.id
            sealJob = viewModelScope.launch {
                delay(900L)
                val current = derivedNotesFlow.value.allNotes.firstOrNull { it.id == noteId } ?: return@launch
                val key = unlockedKeys[noteId] ?: return@launch
                val newLock = withContext(Dispatchers.Default) {
                    NoteCrypto.seal(key.keyBytes, key.salt, key.body)
                }
                val sealedNote = current.copy(title = latestTitle, lock = newLock, body = "", updated = System.currentTimeMillis())
                repository.saveNoteLocal(sealedNote, notifyWidget = false)
                scheduleCloudPush(sealedNote)
            }
        } else {
            scheduleSave(note.copy(title = latestTitle, body = newValue.text, updated = System.currentTimeMillis()))
        }
    }

    fun toggleTaskCheckbox(lineIndex: Int, checked: Boolean) {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        val currentText = latestBody.text
        val nextText = MarkdownUtils.toggleTaskLine(currentText, lineIndex, checked)
        val nextVal = TextFieldValue(nextText, TextRange(nextText.length))
        onBodyChanged(nextVal, pushToEditor = true)
    }

    fun applyMarkdownFormat(kind: FormatKind) {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        if (localState.value.isPreviewMode) {
            localState.update { it.copy(isPreviewMode = false) }
        }
        val formatted = MarkdownUtils.applyFormat(latestBody, kind)
        histTimestamp = 0L
        onBodyChanged(formatted, pushToEditor = true)
    }

    fun insertMarkdownLink(label: String, url: String) {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        if (localState.value.isPreviewMode) {
            localState.update { it.copy(isPreviewMode = false) }
        }
        val linked = MarkdownUtils.buildMarkdownLink(latestBody, label, url)
        histTimestamp = 0L
        onBodyChanged(linked, pushToEditor = true)
    }

    fun insertAtCursor(snippet: String) {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        val cur = latestBody
        val s = cur.selection.min.coerceIn(0, cur.text.length)
        val e = cur.selection.max.coerceIn(0, cur.text.length)
        val newText = cur.text.substring(0, s) + snippet + cur.text.substring(e)
        onBodyChanged(TextFieldValue(newText, TextRange(s + snippet.length)), pushToEditor = true)
    }

    fun insertDictatedText(targetNoteId: String?, rawSpoken: String) {
        val spoken = rawSpoken.trim()
        if (spoken.isEmpty()) return
        val note = selectedNoteFast() ?: return
        if (targetNoteId != null && note.id != targetNoteId) return
        if (note.isTrashed) return
        val cur = latestBody
        val s = cur.selection.min.coerceIn(0, cur.text.length)
        val e = cur.selection.max.coerceIn(0, cur.text.length)
        val leadingSpace = if (s > 0 && !cur.text[s - 1].isWhitespace()) " " else ""
        val trailingSpace = if (e < cur.text.length && !cur.text[e].isWhitespace()) " " else ""
        val snippet = leadingSpace + spoken + trailingSpace
        val newText = cur.text.substring(0, s) + snippet + cur.text.substring(e)
        val newCursor = s + leadingSpace.length + spoken.length
        onBodyChanged(TextFieldValue(newText, TextRange(newCursor)), pushToEditor = true)
    }

    fun insertHtml5Skeleton() {
        val cur = latestBody.text
        if (cur.isBlank() || cur.length < 40) {
            onBodyChanged(
                TextFieldValue(Templates.HTML5_SKELETON, TextRange(Templates.HTML5_SKELETON.length)),
                pushToEditor = true
            )
        } else {
            insertAtCursor(Templates.HTML5_SKELETON)
        }
    }

    fun saveAndPreview() {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        viewModelScope.launch {
            flushPendingSaveSuspend()
            val hasBody = latestBody.text.isNotBlank()
            bodyRev++
            titleRev++
            _editorState.update {
                it.copy(
                    noteId = note.id,
                    title = latestTitle,
                    body = latestBody,
                    titleRevision = titleRev,
                    bodyRevision = bodyRev
                )
            }
            localState.update { it.copy(isPreviewMode = hasBody) }
            toast("Catatan tersimpan")
        }
    }

    fun togglePreviewMode() {
        localState.update { it.copy(isPreviewMode = !it.isPreviewMode) }
    }

    fun toggleFocusMode() {
        localState.update { it.copy(isFocusMode = !it.isFocusMode) }
    }

    fun togglePin() {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        val updated = note.copy(pinned = !note.pinned, updated = System.currentTimeMillis())
        persistImmediate(updated)
    }

    fun setNoteColor(color: NoteColor) {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        closeSheet()
        val updated = note.copy(color = color, updated = System.currentTimeMillis())
        persistImmediate(updated)
    }

    fun setNoteFolder(folder: String) {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        val updated = note.copy(folder = folder, updated = System.currentTimeMillis())
        persistImmediate(updated)
    }

    fun addTagsToSelected(raw: String): Boolean {
        val note = selectedNoteFast() ?: return false
        if (note.isTrashed) return false
        val incoming = MarkdownUtils.sanitizeTagList(raw)
        if (incoming.isEmpty()) return false
        val merged = note.tags.toMutableList()
        var hitLimit = false
        for (t in incoming) {
            if (t in merged) continue
            if (merged.size >= 12) {
                hitLimit = true
                break
            }
            merged.add(t)
        }
        if (hitLimit) toast("Maksimal 12 tag per catatan")
        if (merged != note.tags) {
            persistImmediate(note.copy(tags = merged, updated = System.currentTimeMillis()))
        }
        return true
    }

    fun removeTagFromSelected(tag: String) {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        persistImmediate(note.copy(tags = note.tags.filterNot { it == tag }, updated = System.currentTimeMillis()))
    }

    fun createFolder(rawName: String, assignNoteId: String? = null) {
        val name = rawName.trim().take(40)
        if (name.isEmpty()) return
        dismissDialog()
        viewModelScope.launch {
            repository.ensureFolderLocal(name)
            if (assignNoteId != null) {
                val note = uiState.value.allNotes.firstOrNull { it.id == assignNoteId }
                if (note != null && !note.isTrashed) {
                    persistImmediate(note.copy(folder = name, updated = System.currentTimeMillis()))
                }
            }
            toast("Folder \"$name\" dibuat")
        }
    }

    fun renameFolder(oldName: String, rawNewName: String) {
        val newName = rawNewName.trim().take(40)
        if (newName.isEmpty() || newName == oldName) {
            dismissDialog()
            return
        }
        dismissDialog()
        viewModelScope.launch {
            val ok = repository.renameFolder(oldName, newName)
            if (ok) {
                localState.update { s ->
                    val nextFilter = if (s.filter is NoteFilter.Folder && s.filter.name == oldName) {
                        NoteFilter.Folder(newName)
                    } else s.filter
                    s.copy(filter = nextFilter)
                }
                toast("Folder diubah ke \"$newName\"")
            }
        }
    }

    fun deleteFolder(name: String) {
        dismissDialog()
        viewModelScope.launch {
            repository.deleteFolder(name)
            localState.update { s ->
                val nextFilter = if (s.filter is NoteFilter.Folder && s.filter.name == name) {
                    NoteFilter.All
                } else s.filter
                s.copy(filter = nextFilter)
            }
            toast("Folder \"$name\" dihapus")
        }
    }

    /* ---------------- Swipe & Multi-select Batch Actions ---------------- */

    fun togglePinById(noteId: String) {
        val note = derivedNotesFlow.value.allNotes.firstOrNull { it.id == noteId } ?: return
        if (note.isTrashed) return
        val updated = note.copy(pinned = !note.pinned, updated = System.currentTimeMillis())
        persistImmediate(updated)
        toast(if (updated.pinned) "Catatan disematkan" else "Sematkan dilepas")
    }

    fun trashNoteById(noteId: String) {
        val note = derivedNotesFlow.value.allNotes.firstOrNull { it.id == noteId } ?: return
        val updated = note.copy(trashed = System.currentTimeMillis())
        viewModelScope.launch {
            repository.saveNoteLocal(updated)
            scheduleCloudPush(updated)
            unlockedKeys.remove(noteId)
            localState.update {
                it.copy(
                    selectedNoteId = if (it.selectedNoteId == noteId) null else it.selectedNoteId,
                    isEditorOpenOnCompact = if (it.selectedNoteId == noteId) false else it.isEditorOpenOnCompact,
                    unlockedIds = it.unlockedIds - noteId,
                    selectedIds = it.selectedIds - noteId
                )
            }
            toast("Dipindahkan ke Sampah")
        }
    }

    fun restoreNoteById(noteId: String) {
        val note = derivedNotesFlow.value.allNotes.firstOrNull { it.id == noteId } ?: return
        val updated = note.copy(trashed = 0L, updated = System.currentTimeMillis())
        viewModelScope.launch {
            repository.saveNoteLocal(updated)
            scheduleCloudPush(updated)
            localState.update {
                it.copy(
                    selectedNoteId = if (it.selectedNoteId == noteId) null else it.selectedNoteId,
                    selectedIds = it.selectedIds - noteId
                )
            }
            toast("Catatan dipulihkan")
        }
    }

    fun toggleSelectNote(noteId: String) {
        localState.update { s ->
            val next = if (noteId in s.selectedIds) s.selectedIds - noteId else s.selectedIds + noteId
            s.copy(selectedIds = next)
        }
    }

    fun selectAllVisible() {
        val ids = derivedNotesFlow.value.groupedNotes.flatMap { g -> g.items.map { it.note.id } }.toSet()
        localState.update { it.copy(selectedIds = ids) }
    }

    fun clearSelection() {
        localState.update { it.copy(selectedIds = emptySet()) }
    }

    fun pinSelectedNotes() {
        val ids = localState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        val allPinned = ids.all { id -> derivedNotesFlow.value.allNotes.firstOrNull { it.id == id }?.pinned == true }
        val target = !allPinned
        viewModelScope.launch {
            repository.setPinnedBatch(ids, target)
            localState.update { it.copy(selectedIds = emptySet()) }
            if (hasSession()) syncNow(silent = true)
            toast(if (target) "${ids.size} catatan disematkan" else "Sematkan dilepas")
        }
    }

    fun moveSelectedToFolder(folder: String) {
        dismissDialog()
        val ids = localState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.moveFolderBatch(ids, folder)
            localState.update { it.copy(selectedIds = emptySet()) }
            if (hasSession()) syncNow(silent = true)
            toast(if (folder.isBlank()) "Folder dikosongkan" else "${ids.size} catatan dipindah ke \"$folder\"")
        }
    }

    fun trashSelectedNotes() {
        val ids = localState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repository.setTrashedBatch(ids, now)
            ids.forEach { unlockedKeys.remove(it) }
            localState.update { s ->
                s.copy(
                    selectedIds = emptySet(),
                    selectedNoteId = if (s.selectedNoteId in ids) null else s.selectedNoteId,
                    unlockedIds = s.unlockedIds - ids.toSet()
                )
            }
            if (hasSession()) syncNow(silent = true)
            toast("${ids.size} catatan dipindahkan ke Sampah")
        }
    }

    fun restoreSelectedNotes() {
        val ids = localState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.setTrashedBatch(ids, 0L)
            localState.update { it.copy(selectedIds = emptySet()) }
            if (hasSession()) syncNow(silent = true)
            toast("${ids.size} catatan dipulihkan")
        }
    }

    fun deleteSelectedForever(context: Context) {
        dismissDialog()
        val ids = localState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { id ->
                repository.deleteNoteForever(id)
                bioStore?.clearNoteSecurity(id)
                ReminderScheduler.cancel(context, id)
                repository.removeReminder(id)
                unlockedKeys.remove(id)
            }
            localState.update { s ->
                val idSet = ids.toSet()
                s.copy(
                    selectedIds = emptySet(),
                    selectedNoteId = if (s.selectedNoteId in idSet) null else s.selectedNoteId,
                    unlockedIds = s.unlockedIds - idSet,
                    reminders = s.reminders - idSet
                )
            }
            toast("${ids.size} catatan dihapus permanen")
        }
    }

    /* ---------------- Image Attachments & Reminders ---------------- */

    fun importImageAttachment(context: Context, uri: Uri) {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed || (note.isLocked && note.id !in unlockedKeys)) return
        viewModelScope.launch {
            AttachmentStore.importFromUri(context, uri)
                .onSuccess { filename ->
                    if (localState.value.isPreviewMode) {
                        localState.update { it.copy(isPreviewMode = false) }
                    }
                    val snippet = "\n![Gambar](${AttachmentStore.SCHEME_PREFIX}$filename)\n"
                    insertAtCursor(snippet)
                    toast("Gambar ditambahkan")
                }
                .onFailure {
                    toast("Gagal menambahkan gambar.")
                }
        }
    }

    fun setReminder(context: Context, noteId: String, triggerAtMs: Long) {
        dismissDialog()
        val note = derivedNotesFlow.value.allNotes.firstOrNull { it.id == noteId } ?: return
        val reminder = NoteReminder(
            noteId = noteId,
            title = MarkdownUtils.cardTitle(note),
            triggerAtMs = triggerAtMs
        )
        ReminderScheduler.schedule(context, reminder)
        repository.saveReminder(reminder)
        localState.update { it.copy(reminders = it.reminders + (noteId to reminder)) }
        toast("Pengingat diatur")
    }

    fun clearReminder(context: Context, noteId: String) {
        dismissDialog()
        ReminderScheduler.cancel(context, noteId)
        repository.removeReminder(noteId)
        localState.update { it.copy(reminders = it.reminders - noteId) }
        toast("Pengingat dihapus")
    }

    fun toggleNoteType() {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        closeSheet()
        val nextType = if (note.type == NoteType.HTML) NoteType.MD else NoteType.HTML
        persistImmediate(note.copy(type = nextType, updated = System.currentTimeMillis()))
        localState.update { it.copy(isPreviewMode = false) }
        toast(if (nextType == NoteType.HTML) "Mode HTML5 aktif" else "Mode Markdown aktif")
    }

    fun duplicateSelectedNote() {
        val note = selectedNoteFast() ?: return
        closeSheet()
        if (note.isLocked) {
            toast("Catatan terkunci tidak bisa diduplikat.")
            return
        }
        val now = System.currentTimeMillis()
        val copy = note.copy(
            id = UUID.randomUUID().toString(),
            title = "${note.title.ifBlank { "Tanpa judul" }} (salinan)",
            pinned = false,
            created = now,
            updated = now
        )
        viewModelScope.launch {
            repository.saveNoteLocal(copy)
            scheduleCloudPush(copy)
            openNote(copy.id, startEditing = true)
            toast("Catatan diduplikat")
        }
    }

    fun trashSelectedNote() {
        val note = selectedNoteFast() ?: return
        closeSheet()
        val updated = note.copy(trashed = System.currentTimeMillis())
        viewModelScope.launch {
            repository.saveNoteLocal(updated)
            scheduleCloudPush(updated)
            unlockedKeys.remove(note.id)
            localState.update {
                it.copy(
                    selectedNoteId = null,
                    isEditorOpenOnCompact = false,
                    isFocusMode = false,
                    unlockedIds = it.unlockedIds - note.id
                )
            }
            toast("Dipindahkan ke Sampah")
        }
    }

    fun restoreSelectedNote() {
        val note = selectedNoteFast() ?: return
        closeSheet()
        val updated = note.copy(trashed = 0L, updated = System.currentTimeMillis())
        viewModelScope.launch {
            repository.saveNoteLocal(updated)
            scheduleCloudPush(updated)
            localState.update { it.copy(selectedNoteId = null, isEditorOpenOnCompact = false) }
            toast("Catatan dipulihkan")
        }
    }

    fun deleteForever(noteId: String, context: Context? = null) {
        dismissDialog()
        viewModelScope.launch {
            repository.deleteNoteForever(noteId)
            bioStore?.clearNoteSecurity(noteId)
            if (context != null) ReminderScheduler.cancel(context, noteId)
            repository.removeReminder(noteId)
            unlockedKeys.remove(noteId)
            localState.update {
                it.copy(
                    selectedNoteId = if (it.selectedNoteId == noteId) null else it.selectedNoteId,
                    isEditorOpenOnCompact = if (it.selectedNoteId == noteId) false else it.isEditorOpenOnCompact,
                    unlockedIds = it.unlockedIds - noteId,
                    reminders = it.reminders - noteId
                )
            }
            toast("Catatan dihapus permanen")
        }
    }

    fun emptyTrash() {
        dismissDialog()
        viewModelScope.launch {
            val trashed = uiState.value.allNotes.filter { it.isTrashed }
            trashed.forEach { repository.deleteNoteForever(it.id) }
            localState.update {
                it.copy(
                    selectedNoteId = if (trashed.any { t -> t.id == it.selectedNoteId }) null else it.selectedNoteId,
                    isEditorOpenOnCompact = false
                )
            }
            toast("Sampah dikosongkan")
        }
    }

    /* ---------------- PIN Encryption ---------------- */

    fun lockNote(noteId: String, pin: String, hint: String = "") {
        val note = derivedNotesFlow.value.allNotes.firstOrNull { it.id == noteId } ?: return
        dismissDialog()
        viewModelScope.launch {
            val plaintext = latestBody.text.ifEmpty { note.body }
            val (lock, unlocked) = withContext(Dispatchers.Default) {
                NoteCrypto.lockNew(pin, plaintext)
            }
            unlockedKeys[noteId] = unlocked
            bioStore?.savePinHint(noteId, hint)
            bioStore?.saveWrappedNoteKey(noteId, unlocked.keyBytes, unlocked.salt)
            val updated = note.copy(lock = lock, body = "", updated = System.currentTimeMillis())
            repository.saveNoteLocal(updated)
            scheduleCloudPush(updated)
            latestBody = TextFieldValue(plaintext)
            bodyRev++
            _editorState.update { it.copy(noteId = noteId, body = latestBody, bodyRevision = bodyRev) }
            localState.update { it.copy(unlockedIds = it.unlockedIds + noteId) }
            val bioActive = bioStore?.let { it.isBiometricEnabled() && it.isBiometricAvailable() } == true
            toast(if (bioActive) "Catatan terkunci · Sidik jari siap dipakai" else "Catatan terkunci")
        }
    }

    fun unlockNote(noteId: String, pin: String, onError: (String) -> Unit) {
        val note = derivedNotesFlow.value.allNotes.firstOrNull { it.id == noteId } ?: return
        val lock = note.lock ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                runCatching { NoteCrypto.unlock(pin, lock) }
            }
            result.onSuccess { unlocked ->
                unlockedKeys[noteId] = unlocked
                bioStore?.saveWrappedNoteKey(noteId, unlocked.keyBytes, unlocked.salt)
                dismissDialog()
                resetHistory(noteId, unlocked.body)
                latestBody = TextFieldValue(unlocked.body, TextRange(unlocked.body.length))
                bodyRev++
                _editorState.update {
                    it.copy(
                        noteId = noteId,
                        body = latestBody,
                        bodyRevision = bodyRev,
                        canUndo = false,
                        canRedo = false
                    )
                }
                localState.update { it.copy(unlockedIds = it.unlockedIds + noteId) }
            }.onFailure {
                onError("PIN salah.")
            }
        }
    }

    fun unlockNoteWithBiometric(noteId: String, keyBytes: ByteArray, salt: ByteArray) {
        val note = derivedNotesFlow.value.allNotes.firstOrNull { it.id == noteId } ?: return
        val lock = note.lock ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                runCatching { NoteCrypto.unlockWithKey(keyBytes, salt, lock) }
            }
            result.onSuccess { unlocked ->
                unlockedKeys[noteId] = unlocked
                dismissDialog()
                resetHistory(noteId, unlocked.body)
                latestBody = TextFieldValue(unlocked.body, TextRange(unlocked.body.length))
                bodyRev++
                _editorState.update {
                    it.copy(
                        noteId = noteId,
                        body = latestBody,
                        bodyRevision = bodyRev,
                        canUndo = false,
                        canRedo = false
                    )
                }
                localState.update { it.copy(unlockedIds = it.unlockedIds + noteId) }
            }.onFailure {
                toast("Gagal membuka dengan sidik jari. Gunakan PIN.")
            }
        }
    }

    fun canBiometricUnlock(noteId: String): Boolean =
        bioStore?.let { it.isBiometricEnabled() && it.isBiometricAvailable() && it.hasWrappedKey(noteId) } ?: false

    fun refreshBiometricStatus() {
        val store = bioStore ?: return
        localState.update {
            it.copy(
                isBiometricAvailable = store.isBiometricAvailable(),
                isBiometricEnabled = store.isBiometricEnabled(),
                needsBiometricEnroll = store.needsBiometricEnroll(),
                biometricStatusText = store.biometricStatusLabel()
            )
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        val store = bioStore ?: return
        if (enabled && !store.isBiometricAvailable()) {
            toast(store.biometricStatusLabel())
            refreshBiometricStatus()
            return
        }
        store.setBiometricEnabled(enabled)
        localState.update { it.copy(isBiometricEnabled = enabled) }
        toast(if (enabled) "Sidik jari diaktifkan" else "Sidik jari dinonaktifkan")
    }

    fun getPinHint(noteId: String): String =
        bioStore?.getPinHint(noteId).orEmpty()

    fun relockSelectedNote() {
        val note = selectedNoteFast() ?: return
        closeSheet()
        flushPendingSave()
        unlockedKeys.remove(note.id)
        latestBody = TextFieldValue("")
        bodyRev++
        _editorState.update { it.copy(noteId = note.id, body = latestBody, bodyRevision = bodyRev, canUndo = false, canRedo = false) }
        localState.update {
            it.copy(
                unlockedIds = it.unlockedIds - note.id,
                isPreviewMode = true
            )
        }
        toast("Catatan dikunci kembali")
    }

    fun removeLockFromSelected() {
        val note = selectedNoteFast() ?: return
        val uk = unlockedKeys[note.id] ?: return
        closeSheet()
        unlockedKeys.remove(note.id)
        bioStore?.clearNoteSecurity(note.id)
        val updated = note.copy(body = uk.body, lock = null, updated = System.currentTimeMillis())
        localState.update { it.copy(unlockedIds = it.unlockedIds - note.id) }
        persistImmediate(updated)
        toast("Kunci dilepas")
    }

    /* ---------------- Undo / Redo ---------------- */

    fun undo() = moveHistory(-1)
    fun redo() = moveHistory(1)

    private fun resetHistory(noteId: String, initialText: String) {
        histNoteId = noteId
        histStack.clear()
        histStack.add(initialText)
        histIndex = 0
        histTimestamp = 0L
        histLastDelta = 0
    }

    private fun recordHistory(noteId: String, value: String, deltaLen: Int) {
        if (histNoteId != noteId) {
            resetHistory(noteId, value)
            updateHistoryFlags()
            return
        }
        if (histStack.getOrNull(histIndex) == value) return
        val kind = when {
            deltaLen == 1 -> 1
            deltaLen == -1 -> -1
            else -> 0
        }
        val now = System.currentTimeMillis()
        val canMerge = kind != 0 && kind == histLastDelta &&
            (now - histTimestamp) < 900L &&
            histIndex == histStack.lastIndex &&
            histIndex > 0
        if (canMerge) {
            histStack[histIndex] = value
        } else {
            while (histStack.lastIndex > histIndex) histStack.removeAt(histStack.lastIndex)
            histStack.add(value)
            histIndex++
            if (histStack.size > maxHistory) {
                histStack.removeAt(0)
                histIndex--
            }
        }
        histLastDelta = kind
        histTimestamp = now
        updateHistoryFlags()
    }

    private fun moveHistory(dir: Int) {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed || histNoteId != note.id) return
        val nextIdx = histIndex + dir
        if (nextIdx !in histStack.indices) return
        histIndex = nextIdx
        histLastDelta = 0
        histTimestamp = 0L
        val target = histStack[nextIdx]
        val nextVal = TextFieldValue(target, TextRange(target.length))
        latestBody = nextVal
        bodyRev++
        _editorState.update { it.copy(noteId = note.id, body = nextVal, bodyRevision = bodyRev) }
        updateHistoryFlags()

        if (note.isLocked) {
            unlockedKeys[note.id]?.let { uk ->
                unlockedKeys[note.id] = uk.copy(body = target)
                sealJob?.cancel()
                sealJob = viewModelScope.launch {
                    delay(900L)
                    val newLock = withContext(Dispatchers.Default) {
                        NoteCrypto.seal(uk.keyBytes, uk.salt, target)
                    }
                    val sealed = note.copy(title = latestTitle, lock = newLock, body = "", updated = System.currentTimeMillis())
                    repository.saveNoteLocal(sealed, notifyWidget = false)
                    scheduleCloudPush(sealed)
                }
            }
        } else {
            scheduleSave(note.copy(title = latestTitle, body = target, updated = System.currentTimeMillis()))
        }
    }

    private fun updateHistoryFlags() {
        val undo = histNoteId != null && histIndex > 0
        val redo = histNoteId != null && histIndex < histStack.lastIndex
        val cur = _editorState.value
        if (cur.canUndo != undo || cur.canRedo != redo) {
            _editorState.value = cur.copy(canUndo = undo, canRedo = redo)
        }
    }

    /* ---------------- Share / Copy / Backup ---------------- */

    private fun exportTextOf(note: Note): String {
        val body = if (note.isLocked) unlockedKeys[note.id]?.body.orEmpty() else note.body
        return if (note.type == NoteType.HTML) {
            body
        } else {
            val head = if (note.title.isNotBlank()) "# ${note.title}\n\n" else ""
            "$head$body\n"
        }
    }

    fun copySelectedNote() {
        val note = selectedNoteFast() ?: return
        if (note.isLocked && note.id !in unlockedKeys) return
        _events.tryEmit(UiEvent.CopyText(exportTextOf(note)))
        toast("Disalin ke papan klip")
    }

    fun shareSelectedNote() {
        val note = selectedNoteFast() ?: return
        if (note.isLocked && note.id !in unlockedKeys) return
        _events.tryEmit(UiEvent.ShareText(note.title.ifBlank { "Catatan" }, exportTextOf(note)))
    }

    fun requestExportSelectedNote() {
        val note = selectedNoteFast() ?: return
        closeSheet()
        if (note.isLocked && note.id !in unlockedKeys) {
            toast("Buka kunci catatan dulu.")
            return
        }
        val ext = if (note.type == NoteType.HTML) "html" else "md"
        val mime = if (note.type == NoteType.HTML) "text/html" else "text/markdown"
        _events.tryEmit(
            UiEvent.RequestExportSingle(
                filename = MarkdownUtils.safeFilename(note.title, ext),
                mimeType = mime,
                content = exportTextOf(note)
            )
        )
    }

    fun requestExportAll() {
        closeSheet()
        viewModelScope.launch {
            val json = repository.exportBackupJson()
            _events.tryEmit(UiEvent.RequestExportAll("cadangan-teduh.json", json))
        }
    }

    fun requestImportAll() {
        closeSheet()
        _events.tryEmit(UiEvent.RequestImportAll)
    }

    fun importBackupText(jsonText: String) {
        viewModelScope.launch {
            repository.importBackupJson(jsonText)
                .onSuccess { count ->
                    toast("$count catatan diimpor")
                    if (hasSession()) syncNow()
                }
                .onFailure {
                    toast("Berkas cadangan tidak dikenali.")
                }
        }
    }

    fun onExportCompleted(success: Boolean) {
        toast(if (success) "Berkas berhasil disimpan" else "Gagal menyimpan berkas")
    }

    /* ---------------- Preferences & Ambient Sound ---------------- */

    fun savePrefs(newPrefs: UserPrefs) {
        val clamped = newPrefs.copy(
            fontSize = newPrefs.fontSize.coerceIn(14, 24),
            soundVolume = newPrefs.soundVolume.coerceIn(0f, 1f)
        )
        repository.saveUserPrefs(clamped)
        soundEngine.setVolume(clamped.soundVolume)
        localState.update { it.copy(prefs = clamped, activeSheet = null) }
        scheduleSettingsPush(clamped)
        toast("Pengaturan disimpan")
    }

    fun setAmbientSound(sound: AmbientSound) {
        soundEngine.play(sound)
        localState.update { it.copy(activeSound = sound) }
    }

    fun stopAmbientSound() {
        soundEngine.stop()
        if (localState.value.activeSound != AmbientSound.OFF) {
            localState.update { it.copy(activeSound = AmbientSound.OFF) }
        }
    }

    override fun onCleared() {
        soundEngine.stop()
        super.onCleared()
    }

    fun cycleAmbientSound() {
        val next = when (localState.value.activeSound) {
            AmbientSound.OFF -> AmbientSound.RAIN
            AmbientSound.RAIN -> AmbientSound.WAVES
            AmbientSound.WAVES -> AmbientSound.WIND
            AmbientSound.WIND -> AmbientSound.OFF
        }
        setAmbientSound(next)
    }

    fun setAmbientVolume(volume: Float, persistRemote: Boolean = false) {
        val clamped = volume.coerceIn(0f, 1f)
        soundEngine.setVolume(clamped)
        val next = localState.value.prefs.copy(soundVolume = clamped)
        repository.saveUserPrefs(next)
        localState.update { it.copy(prefs = next) }
        if (persistRemote) scheduleSettingsPush(next)
    }

    /* ---------------- AI Assistant (Firebase AI Logic) ---------------- */

    fun runAiAction(action: AiAction) {
        val note = selectedNoteFast() ?: return
        if (note.isLocked && note.id !in unlockedKeys) {
            toast("Buka kunci catatan dulu.")
            return
        }
        val text = latestBody.text.trim()
        if (text.length < 8) {
            toast("Tulis sedikit lebih banyak dulu.")
            return
        }
        closeSheet()
        aiJob?.cancel()
        _aiState.value = AiPanelState.Loading(action)
        aiJob = viewModelScope.launch {
            try {
                if (action == AiAction.SUGGEST_TITLE_TAGS) {
                    val suggestion = aiService.suggestTitleAndTags(text)
                    val summary = buildString {
                        append("Judul: ").append(suggestion.title.ifBlank { "-" })
                        append("\nTag: ").append(suggestion.tags.joinToString(", ").ifBlank { "-" })
                    }
                    _aiState.value = AiPanelState.Success(action, summary, suggestion)
                } else {
                    val result = aiService.streamTextAction(action, text) { partial ->
                        _aiState.value = AiPanelState.Streaming(action, partial)
                    }
                    _aiState.value = if (result.isNotBlank()) {
                        AiPanelState.Success(action, result)
                    } else {
                        AiPanelState.Error(action, "Respons AI kosong. Coba lagi.")
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("TeduhViewModel", "AI request timed out", e)
                _aiState.value = AiPanelState.Error(action, "Waktu permintaan habis. Coba lagi sebentar.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TeduhViewModel", "AI request failed", e)
                _aiState.value = AiPanelState.Error(
                    action,
                    e.localizedMessage ?: "AI belum bisa dihubungi sekarang."
                )
            }
        }
    }

    fun applyAiResult() {
        val currentAi = _aiState.value as? AiPanelState.Success ?: return
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        when (currentAi.action) {
            AiAction.SUGGEST_TITLE_TAGS -> {
                val sug = currentAi.suggestion ?: return
                val nextTitle = if (sug.title.isNotBlank()) sug.title else note.title
                val nextTags = (note.tags + sug.tags).distinct().take(12)
                val updated = note.copy(title = nextTitle, tags = nextTags, updated = System.currentTimeMillis())
                latestTitle = nextTitle
                titleRev++
                _editorState.update { it.copy(noteId = note.id, title = nextTitle, titleRevision = titleRev) }
                _aiState.value = AiPanelState.Hidden
                persistImmediate(updated)
                toast("Judul & tag diterapkan")
            }
            AiAction.PROOFREAD -> {
                onBodyChanged(TextFieldValue(currentAi.text, TextRange(currentAi.text.length)), pushToEditor = true)
                _aiState.value = AiPanelState.Hidden
                toast("Tulisan diperbarui")
            }
            AiAction.SUMMARIZE -> {
                val quoted = currentAi.text.lines()
                    .filter { it.isNotBlank() }
                    .joinToString("\n") { line ->
                        "> ${line.removePrefix("- ").let { if (line.startsWith("- ")) "• $it" else it }}"
                    }
                val merged = "> **Ringkasan**\n$quoted\n\n${latestBody.text}"
                onBodyChanged(TextFieldValue(merged, TextRange(merged.length)), pushToEditor = true)
                _aiState.value = AiPanelState.Hidden
                toast("Ringkasan ditambahkan")
            }
            AiAction.EXTRACT_TASKS -> {
                val base = latestBody.text.trimEnd()
                val merged = "$base\n\n## Tindak lanjut\n${currentAi.text}\n"
                onBodyChanged(TextFieldValue(merged, TextRange(merged.length)), pushToEditor = true)
                _aiState.value = AiPanelState.Hidden
                toast("Daftar tugas ditambahkan")
            }
        }
    }

    fun copyAiResult() {
        val currentAi = _aiState.value as? AiPanelState.Success ?: return
        _events.tryEmit(UiEvent.CopyText(currentAi.text))
        toast("Hasil AI disalin")
    }

    fun dismissAiPanel() {
        aiJob?.cancel()
        _aiState.value = AiPanelState.Hidden
    }

    /* ---------------- Sheets & Dialogs ---------------- */

    fun openSheet(sheet: ActiveSheet) = localState.update { it.copy(activeSheet = sheet) }
    fun closeSheet() = localState.update { it.copy(activeSheet = null) }
    fun openDialog(dialog: ActiveDialog) {
        localState.update { it.copy(activeDialog = dialog, activeSheet = null) }
    }
    fun dismissDialog() = localState.update { it.copy(activeDialog = null) }

    fun toast(msg: String) {
        _events.tryEmit(UiEvent.Toast(msg))
    }

    /* ---------------- Persistence Helpers ---------------- */

    private fun selectedNoteFast(): Note? {
        val id = localState.value.selectedNoteId ?: return null
        return derivedNotesFlow.value.allNotes.firstOrNull { it.id == id }
    }

    private fun setSyncStatusIfChanged(status: SyncStatus) {
        if (localState.value.syncStatus != status) {
            localState.update { it.copy(syncStatus = status) }
        }
    }

    private fun hasSession(): Boolean = repository.loadSession() != null

    private fun scheduleSave(note: Note) {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(900L)
            // Keep typing completely decoupled from AppWidgetManager IPC & UI-wide recomposition
            repository.saveNoteLocal(note, notifyWidget = false)
            scheduleCloudPush(note)
        }
    }

    private fun persistImmediate(note: Note) {
        viewModelScope.launch {
            repository.saveNoteLocal(note, notifyWidget = true)
            scheduleCloudPush(note)
        }
    }

    private fun scheduleCloudPush(note: Note) {
        if (!hasSession()) {
            setSyncStatusIfChanged(SyncStatus.LOCAL)
            return
        }
        cloudPushJob?.cancel()
        cloudPushJob = viewModelScope.launch {
            delay(2500L)
            setSyncStatusIfChanged(SyncStatus.SAVING)
            val status = repository.pushNoteToCloud(note)
            setSyncStatusIfChanged(status)
        }
    }

    private fun scheduleSettingsPush(prefs: UserPrefs) {
        if (!hasSession()) return
        settingsPushJob?.cancel()
        settingsPushJob = viewModelScope.launch {
            delay(600L)
            repository.pushSettingsToCloud(prefs)
        }
    }

    fun flushPendingSave() {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        saveJob?.cancel()
        sealJob?.cancel()
        val title = latestTitle
        val bodyText = latestBody.text
        viewModelScope.launch {
            flushPendingSaveInternal(note, title, bodyText)
        }
    }

    private suspend fun flushPendingSaveSuspend() {
        val note = selectedNoteFast() ?: return
        if (note.isTrashed) return
        saveJob?.cancel()
        sealJob?.cancel()
        flushPendingSaveInternal(note, latestTitle, latestBody.text)
    }

    private suspend fun flushPendingSaveInternal(note: Note, title: String, bodyText: String) {
        if (note.isLocked) {
            val uk = unlockedKeys[note.id] ?: return
            val lock = withContext(Dispatchers.Default) {
                NoteCrypto.seal(uk.keyBytes, uk.salt, bodyText)
            }
            val updated = note.copy(title = title, lock = lock, body = "", updated = System.currentTimeMillis())
            repository.saveNoteLocal(updated, notifyWidget = true)
            if (hasSession()) {
                val status = repository.pushNoteToCloud(updated)
                setSyncStatusIfChanged(status)
            }
        } else if (note.title != title || note.body != bodyText) {
            val updated = note.copy(title = title, body = bodyText, updated = System.currentTimeMillis())
            repository.saveNoteLocal(updated, notifyWidget = true)
            if (hasSession()) {
                val status = repository.pushNoteToCloud(updated)
                setSyncStatusIfChanged(status)
            }
        } else {
            repository.notifyWidgetRefresh()
        }
    }

    /* ---------------- Filtering & Grouping ---------------- */

    private fun filterAndSort(
        notes: List<Note>,
        filter: NoteFilter,
        query: String,
        sort: SortMode
    ): List<Note> {
        val q = query.trim()
        val hasQuery = q.isNotEmpty()
        val filtered = ArrayList<Note>(notes.size)
        for (n in notes) {
            val trashMatch = if (filter is NoteFilter.Trash) n.isTrashed else !n.isTrashed
            if (!trashMatch) continue
            val filterMatch = when (filter) {
                NoteFilter.All, NoteFilter.Trash -> true
                NoteFilter.Pinned -> n.pinned
                NoteFilter.Locked -> n.isLocked
                is NoteFilter.Folder -> n.folder == filter.name
                is NoteFilter.Tag -> filter.name in n.tags
            }
            if (!filterMatch) continue
            if (hasQuery && !matchesQuery(n, q)) continue
            filtered.add(n)
        }
        val comparator = Comparator<Note> { a, b ->
            if (filter !is NoteFilter.Trash) {
                val pinCmp = b.pinned.compareTo(a.pinned)
                if (pinCmp != 0) return@Comparator pinCmp
            }
            when (sort) {
                SortMode.TTL -> a.title.compareTo(b.title, ignoreCase = true)
                SortMode.CRE -> b.created.compareTo(a.created)
                SortMode.UPD -> b.updated.compareTo(a.updated)
            }
        }
        filtered.sortWith(comparator)
        return filtered
    }

    private fun matchesQuery(note: Note, query: String): Boolean {
        if (note.title.contains(query, ignoreCase = true)) return true
        if (!note.isLocked && note.body.contains(query, ignoreCase = true)) return true
        for (t in note.tags) {
            if (t.contains(query, ignoreCase = true)) return true
        }
        return false
    }

    private fun buildGroups(
        notes: List<Note>,
        filter: NoteFilter,
        sort: SortMode,
        reminders: Map<String, NoteReminder>,
        dateCtx: MarkdownUtils.DateContext
    ): List<NoteListGroup> {
        if (notes.isEmpty()) return emptyList()
        if (sort == SortMode.TTL) {
            val items = notes.map { n ->
                NoteListItem(
                    note = n,
                    displayTitle = MarkdownUtils.cardTitle(n),
                    snippet = MarkdownUtils.cardSnippet(n),
                    timeText = dateCtx.listTime(n.updated),
                    reminderAtMs = reminders[n.id]?.triggerAtMs
                )
            }
            return listOf(NoteListGroup(header = null, items = items))
        }

        val groups = mutableListOf<NoteListGroup>()
        var currentHeader: String? = null
        var bucket = mutableListOf<NoteListItem>()

        for (note in notes) {
            val ts = if (sort == SortMode.CRE) note.created else note.updated
            val label = dateCtx.groupLabel(note, ts, filter)
            if (label != currentHeader) {
                if (bucket.isNotEmpty()) {
                    groups.add(NoteListGroup(currentHeader, bucket))
                    bucket = mutableListOf()
                }
                currentHeader = label
            }
            bucket.add(
                NoteListItem(
                    note = note,
                    displayTitle = MarkdownUtils.cardTitle(note),
                    snippet = MarkdownUtils.cardSnippet(note),
                    timeText = dateCtx.listTime(ts),
                    reminderAtMs = reminders[note.id]?.triggerAtMs
                )
            )
        }
        if (bucket.isNotEmpty()) groups.add(NoteListGroup(currentHeader, bucket))
        return groups
    }

    class Factory(
        private val repository: NoteRepository,
        private val soundEngine: AmbientSoundEngine,
        private val bioStore: BiometricKeyStore? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TeduhViewModel(repository, soundEngine, bioStore) as T
        }
    }

    companion object {
        private const val AUTO_SYNC_COOLDOWN_MS = 30_000L
    }
}
