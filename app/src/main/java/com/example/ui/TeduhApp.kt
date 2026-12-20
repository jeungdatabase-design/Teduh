package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.TeduhApplication
import com.example.data.NoteFilter
import com.example.reminder.ReminderScheduler
import com.example.ui.components.EditorPane
import com.example.ui.components.LoginScreen
import com.example.ui.components.NoteListPane
import com.example.ui.components.SidebarContent
import com.example.ui.components.TeduhDialogs
import com.example.ui.components.TeduhSheets
import com.example.ui.theme.LocalTeduhColors
import com.example.ui.theme.TeduhTheme
import kotlinx.coroutines.launch

@Composable
fun TeduhApp(viewModel: TeduhViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Pending SAF export buffer
    var pendingExportContent by remember { mutableStateOf<String?>(null) }

    val exportMdLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val data = pendingExportContent
        pendingExportContent = null
        if (uri != null && data != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(data.toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            viewModel.onExportCompleted(ok)
        }
    }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val data = pendingExportContent
        pendingExportContent = null
        if (uri != null && data != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(data.toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            viewModel.onExportCompleted(ok)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val data = pendingExportContent
        pendingExportContent = null
        if (uri != null && data != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(data.toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            viewModel.onExportCompleted(ok)
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            if (content != null) {
                viewModel.importBackupText(content)
            } else {
                viewModel.toast("Gagal membaca berkas cadangan.")
            }
        }
    }

    // Dedicated main-thread-safe voice dictation controller with partial-text preservation & fallback
    val canDictateHere = state.selectedNote != null &&
        !state.selectedNote!!.isTrashed &&
        !state.isSelectedNoteLockedClosed &&
        !state.isPreviewMode
    val dictation = rememberDictationController(
        currentNoteId = state.selectedNoteId,
        canDictateHere = canDictateHere,
        onCommitText = { noteId, text -> viewModel.insertDictatedText(noteId, text) },
        onToast = viewModel::toast
    )

    // Cancel active in-app dictation whenever the user leaves the editable note or switches mode
    LaunchedEffect(state.selectedNoteId, state.isPreviewMode, state.isSelectedNoteLockedClosed) {
        if (dictation.isListening) {
            dictation.cancel()
        }
    }

    fun openBiometricSystemSettings() {
        val enrollIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(
                    Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    BiometricManager.Authenticators.BIOMETRIC_STRONG
                )
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
        runCatching { context.startActivity(enrollIntent) }.onFailure {
            runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
                .onFailure { viewModel.toast("Buka Setelan HP → Keamanan untuk mendaftarkan sidik jari.") }
        }
    }

    // Zero-permission Photo Picker for Markdown image attachments
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importImageAttachment(context, uri)
        }
    }

    // Pending reminder waiting for POST_NOTIFICATIONS runtime permission on API 33+
    var pendingReminder by remember { mutableStateOf<Pair<String, Long>?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingReminder
        pendingReminder = null
        if (granted && pending != null) {
            viewModel.setReminder(context, pending.first, pending.second)
        } else if (!granted) {
            viewModel.toast("Izin notifikasi ditolak. Pengingat tidak dapat ditampilkan.")
        }
    }

    fun scheduleReminderWithPermission(noteId: String, triggerAtMs: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingReminder = noteId to triggerAtMs
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        viewModel.setReminder(context, noteId, triggerAtMs)
    }

    fun triggerBiometricUnlock(noteId: String) {
        val activity = context as? FragmentActivity
        val app = context.applicationContext as? TeduhApplication
        if (activity == null || app == null) {
            viewModel.toast("Sidik jari tidak tersedia.")
            return
        }
        app.biometricKeyStore.promptUnlockNoteKey(
            activity = activity,
            noteId = noteId,
            onSuccess = { keyBytes, salt ->
                viewModel.unlockNoteWithBiometric(noteId, keyBytes, salt)
            },
            onError = { err ->
                viewModel.toast(err)
            }
        )
    }

    // Foreground & reconnect auto-sync observers
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnHostStop by rememberUpdatedState(dictation::onHostStop)
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                viewModel.refreshBiometricStatus()
                viewModel.syncOnForeground()
            } else if (event == Lifecycle.Event.ON_STOP) {
                latestOnHostStop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(context, viewModel) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                viewModel.syncOnReconnect()
            }
        }
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(req, callback) }
        onDispose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }

    fun copyToClipboard(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Teduh", text))
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Toast -> {
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(event.message)
                    }
                }
                is UiEvent.OpenOAuthBrowser -> {
                    val intent = Intent(Intent.ACTION_VIEW, event.uri).apply {
                        addCategory(Intent.CATEGORY_BROWSABLE)
                        if (context !is android.app.Activity) {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }
                    runCatching { context.startActivity(intent) }.onFailure {
                        viewModel.onOAuthBrowserLaunchFailed("Tidak ada peramban yang tersedia di perangkat ini.")
                    }
                }
                is UiEvent.CopyText -> copyToClipboard(event.text)
                is UiEvent.ShareText -> {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, event.title)
                        putExtra(Intent.EXTRA_TEXT, event.text)
                    }
                    context.startActivity(Intent.createChooser(send, "Bagikan catatan"))
                }
                is UiEvent.RequestExportSingle -> {
                    pendingExportContent = event.content
                    if (event.mimeType == "text/html") {
                        exportHtmlLauncher.launch(event.filename)
                    } else {
                        exportMdLauncher.launch(event.filename)
                    }
                }
                is UiEvent.RequestExportAll -> {
                    pendingExportContent = event.content
                    exportJsonLauncher.launch(event.filename)
                }
                UiEvent.RequestImportAll -> {
                    importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            }
        }
    }

    TeduhTheme(
        themeMode = state.prefs.theme,
        hue = state.prefs.hue,
        noteFont = state.prefs.font,
        noteFontSizeSp = state.prefs.fontSize
    ) {
        val palette = LocalTeduhColors.current.palette

        Box(modifier = Modifier.fillMaxSize().background(palette.bg)) {
            if (state.showLoginGate) {
                LoginScreen(
                    isBusy = state.isAuthBusy,
                    errorMessage = state.authError,
                    onGoogleSignIn = viewModel::startGoogleSignIn
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isExpanded = maxWidth >= 840.dp
                    val drawerState = rememberDrawerState(DrawerValue.Closed)

                    if (isExpanded) {
                        // Canonical 3-pane workspace for tablets & foldables
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (!state.isFocusMode) {
                                SidebarContent(
                                    filter = state.filter,
                                    totalCount = state.totalActiveCount,
                                    pinnedCount = state.pinnedCount,
                                    lockedCount = state.lockedCount,
                                    trashCount = state.trashCount,
                                    folders = state.folderList,
                                    folderCounts = state.folderCounts,
                                    tags = state.allTags,
                                    activeSound = state.activeSound,
                                    user = state.user,
                                    onSelectFilter = viewModel::selectFilter,
                                    onNewNote = { viewModel.createNewNote() },
                                    onAddFolder = { viewModel.openDialog(ActiveDialog.NewFolder) },
                                    onRenameFolder = { name -> viewModel.openDialog(ActiveDialog.RenameFolder(name)) },
                                    onDeleteFolder = { name -> viewModel.openDialog(ActiveDialog.ConfirmDeleteFolder(name)) },
                                    onSoundClick = { viewModel.openSheet(ActiveSheet.Sound) },
                                    onSettingsClick = { viewModel.openSheet(ActiveSheet.Settings) },
                                    onAccountClick = {
                                        if (state.user != null) {
                                            viewModel.openDialog(ActiveDialog.ConfirmLogout)
                                        } else {
                                            viewModel.openLoginFromApp()
                                        }
                                    },
                                    modifier = Modifier.width(248.dp)
                                )
                                VerticalDivider(color = palette.line)
                                NoteListPane(
                                    filter = state.filter,
                                    groupedNotes = state.groupedNotes,
                                    visibleCount = state.visibleCount,
                                    selectedNoteId = state.selectedNoteId,
                                    selectedIds = state.selectedIds,
                                    isSyncing = state.isSyncing,
                                    searchQuery = state.searchQuery,
                                    sortBy = state.prefs.sortBy,
                                    folders = state.folderList,
                                    activeSound = state.activeSound,
                                    showMenuButton = false,
                                    showFab = false,
                                    onOpenMenu = {},
                                    onSelectFilter = viewModel::selectFilter,
                                    onOpenSound = { viewModel.openSheet(ActiveSheet.Sound) },
                                    onRefresh = { viewModel.syncNow(silent = false) },
                                    onSearchChanged = viewModel::updateSearchQuery,
                                    onSortChanged = viewModel::updateSort,
                                    onSelectNote = { id -> viewModel.openNote(id) },
                                    onToggleSelectId = viewModel::toggleSelectNote,
                                    onSelectAllVisible = viewModel::selectAllVisible,
                                    onClearSelection = viewModel::clearSelection,
                                    onPinSelected = viewModel::pinSelectedNotes,
                                    onMoveSelected = { viewModel.openDialog(ActiveDialog.MoveSelectedToFolder) },
                                    onTrashSelected = viewModel::trashSelectedNotes,
                                    onRestoreSelected = viewModel::restoreSelectedNotes,
                                    onDeleteSelectedForever = { viewModel.openDialog(ActiveDialog.ConfirmDeleteSelectedForever) },
                                    onSwipePinOrRestore = { id ->
                                        if (state.filter is NoteFilter.Trash) viewModel.restoreNoteById(id)
                                        else viewModel.togglePinById(id)
                                    },
                                    onSwipeTrashOrDelete = { item ->
                                        if (state.filter is NoteFilter.Trash) {
                                            viewModel.openDialog(ActiveDialog.ConfirmDeleteForever(item.note.id, item.displayTitle))
                                        } else {
                                            viewModel.trashNoteById(item.note.id)
                                        }
                                    },
                                    onNewNote = { viewModel.createNewNote() },
                                    onOpenTemplates = { viewModel.openSheet(ActiveSheet.Templates) },
                                    onEmptyTrash = { viewModel.openDialog(ActiveDialog.ConfirmEmptyTrash) },
                                    modifier = Modifier.width(328.dp).fillMaxHeight()
                                )
                                VerticalDivider(color = palette.line)
                            }
                            EditorPaneHost(
                                viewModel = viewModel,
                                state = state,
                                showBackButton = false,
                                showDictationButton = true,
                                isDictating = dictation.isListening,
                                isDictationProcessing = dictation.isProcessing,
                                dictationPartial = dictation.partialText,
                                dictationRmsLevel = dictation.rmsLevel,
                                onLaunchSpeech = dictation::toggle,
                                onStopDictation = dictation::stopAndCommit,
                                onCancelDictation = dictation::cancel,
                                onPickImage = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onBiometricUnlock = ::triggerBiometricUnlock,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    } else {
                        // Compact Handheld Phone Layout: ModalNavigationDrawer + List <-> Editor
                        ModalNavigationDrawer(
                            drawerState = drawerState,
                            gesturesEnabled = !state.isEditorOpenOnCompact,
                            drawerContent = {
                                ModalDrawerSheet(
                                    drawerContainerColor = palette.side,
                                    drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                                    modifier = Modifier.width(292.dp)
                                ) {
                                    SidebarContent(
                                        filter = state.filter,
                                        totalCount = state.totalActiveCount,
                                        pinnedCount = state.pinnedCount,
                                        lockedCount = state.lockedCount,
                                        trashCount = state.trashCount,
                                        folders = state.folderList,
                                        folderCounts = state.folderCounts,
                                        tags = state.allTags,
                                        activeSound = state.activeSound,
                                        user = state.user,
                                        onSelectFilter = { f ->
                                            viewModel.selectFilter(f)
                                            scope.launch { drawerState.close() }
                                        },
                                        onNewNote = {
                                            viewModel.createNewNote()
                                            scope.launch { drawerState.close() }
                                        },
                                        onAddFolder = {
                                            scope.launch { drawerState.close() }
                                            viewModel.openDialog(ActiveDialog.NewFolder)
                                        },
                                        onRenameFolder = { name ->
                                            scope.launch { drawerState.close() }
                                            viewModel.openDialog(ActiveDialog.RenameFolder(name))
                                        },
                                        onDeleteFolder = { name ->
                                            scope.launch { drawerState.close() }
                                            viewModel.openDialog(ActiveDialog.ConfirmDeleteFolder(name))
                                        },
                                        onSoundClick = {
                                            scope.launch { drawerState.close() }
                                            viewModel.openSheet(ActiveSheet.Sound)
                                        },
                                        onSettingsClick = {
                                            scope.launch { drawerState.close() }
                                            viewModel.openSheet(ActiveSheet.Settings)
                                        },
                                        onAccountClick = {
                                            scope.launch { drawerState.close() }
                                            if (state.user != null) {
                                                viewModel.openDialog(ActiveDialog.ConfirmLogout)
                                            } else {
                                                viewModel.openLoginFromApp()
                                            }
                                        }
                                    )
                                }
                            }
                        ) {
                            AnimatedContent(
                                targetState = state.isEditorOpenOnCompact,
                                transitionSpec = {
                                    if (targetState) {
                                        (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                                            (slideOutHorizontally { -it / 6 } + fadeOut())
                                    } else {
                                        (slideInHorizontally { -it / 6 } + fadeIn()) togetherWith
                                            (slideOutHorizontally { it / 4 } + fadeOut())
                                    }
                                },
                                label = "listEditorSwitch"
                            ) { showingEditor ->
                                if (showingEditor) {
                                    BackHandler(enabled = true) {
                                        if (state.isFocusMode) {
                                            viewModel.toggleFocusMode()
                                        } else {
                                            viewModel.closeEditorToList()
                                        }
                                    }
                                    EditorPaneHost(
                                        viewModel = viewModel,
                                        state = state,
                                        showBackButton = true,
                                        showDictationButton = true,
                                        isDictating = dictation.isListening,
                                        isDictationProcessing = dictation.isProcessing,
                                        dictationPartial = dictation.partialText,
                                        dictationRmsLevel = dictation.rmsLevel,
                                        onLaunchSpeech = dictation::toggle,
                                        onStopDictation = dictation::stopAndCommit,
                                        onCancelDictation = dictation::cancel,
                                        onPickImage = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onBiometricUnlock = ::triggerBiometricUnlock
                                    )
                                } else {
                                    BackHandler(enabled = state.selectedIds.isNotEmpty()) {
                                        viewModel.clearSelection()
                                    }
                                    NoteListPane(
                                        filter = state.filter,
                                        groupedNotes = state.groupedNotes,
                                        visibleCount = state.visibleCount,
                                        selectedNoteId = state.selectedNoteId,
                                        selectedIds = state.selectedIds,
                                        isSyncing = state.isSyncing,
                                        searchQuery = state.searchQuery,
                                        sortBy = state.prefs.sortBy,
                                        folders = state.folderList,
                                        activeSound = state.activeSound,
                                        showMenuButton = true,
                                        showFab = true,
                                        showBottomBar = true,
                                        onOpenMenu = { scope.launch { drawerState.open() } },
                                        onSelectFilter = viewModel::selectFilter,
                                        onOpenSound = { viewModel.openSheet(ActiveSheet.Sound) },
                                        onRefresh = { viewModel.syncNow(silent = false) },
                                        onSearchChanged = viewModel::updateSearchQuery,
                                        onSortChanged = viewModel::updateSort,
                                        onSelectNote = { id -> viewModel.openNote(id) },
                                        onToggleSelectId = viewModel::toggleSelectNote,
                                        onSelectAllVisible = viewModel::selectAllVisible,
                                        onClearSelection = viewModel::clearSelection,
                                        onPinSelected = viewModel::pinSelectedNotes,
                                        onMoveSelected = { viewModel.openDialog(ActiveDialog.MoveSelectedToFolder) },
                                        onTrashSelected = viewModel::trashSelectedNotes,
                                        onRestoreSelected = viewModel::restoreSelectedNotes,
                                        onDeleteSelectedForever = { viewModel.openDialog(ActiveDialog.ConfirmDeleteSelectedForever) },
                                        onSwipePinOrRestore = { id ->
                                            if (state.filter is NoteFilter.Trash) viewModel.restoreNoteById(id)
                                            else viewModel.togglePinById(id)
                                        },
                                        onSwipeTrashOrDelete = { item ->
                                            if (state.filter is NoteFilter.Trash) {
                                                viewModel.openDialog(ActiveDialog.ConfirmDeleteForever(item.note.id, item.displayTitle))
                                            } else {
                                                viewModel.trashNoteById(item.note.id)
                                            }
                                        },
                                        onNewNote = { viewModel.createNewNote() },
                                        onOpenTemplates = { viewModel.openSheet(ActiveSheet.Templates) },
                                        onEmptyTrash = { viewModel.openDialog(ActiveDialog.ConfirmEmptyTrash) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Sheets & Dialogs
            TeduhSheets(
                state = state,
                onDismiss = viewModel::closeSheet,
                onSavePrefs = viewModel::savePrefs,
                onToggleBiometric = viewModel::setBiometricEnabled,
                onOpenBiometricSettings = ::openBiometricSystemSettings,
                onExportAll = viewModel::requestExportAll,
                onImportAll = viewModel::requestImportAll,
                onSyncNow = {
                    viewModel.closeSheet()
                    viewModel.syncNow()
                },
                onOpenLogin = viewModel::openLoginFromApp,
                onSelectSound = viewModel::setAmbientSound,
                onVolumeChange = viewModel::setAmbientVolume,
                onPickTemplate = { tpl ->
                    viewModel.closeSheet()
                    viewModel.createNewNote(tpl)
                },
                onPickColor = viewModel::setNoteColor,
                onExportCurrent = viewModel::requestExportSelectedNote,
                onToggleNoteType = viewModel::toggleNoteType,
                onDuplicateNote = viewModel::duplicateSelectedNote,
                onRequestLock = { id -> viewModel.openDialog(ActiveDialog.LockNote(id)) },
                onRequestUnlock = { id -> viewModel.openDialog(ActiveDialog.UnlockNote(id)) },
                onRelock = viewModel::relockSelectedNote,
                onRemoveLock = viewModel::removeLockFromSelected,
                onTrashNote = viewModel::trashSelectedNote,
                onRestoreNote = viewModel::restoreSelectedNote,
                onRequestDeleteForever = { note ->
                    viewModel.openDialog(ActiveDialog.ConfirmDeleteForever(note.id, note.title))
                },
                onRequestReminder = { note ->
                    viewModel.openDialog(
                        ActiveDialog.ReminderPicker(
                            noteId = note.id,
                            noteTitle = note.title,
                            currentTriggerMs = state.reminders[note.id]?.triggerAtMs
                        )
                    )
                },
                onRunAiAction = viewModel::runAiAction
            )

            TeduhDialogs(
                dialog = state.activeDialog,
                folders = state.folderList,
                selectedCount = state.selectedIds.size,
                canBiometricUnlock = viewModel::canBiometricUnlock,
                isBiometricReady = state.isBiometricAvailable && state.isBiometricEnabled,
                getPinHint = viewModel::getPinHint,
                onDismiss = viewModel::dismissDialog,
                onCreateFolder = viewModel::createFolder,
                onRenameFolder = viewModel::renameFolder,
                onDeleteFolder = viewModel::deleteFolder,
                onMoveSelectedToFolder = viewModel::moveSelectedToFolder,
                onSetReminder = ::scheduleReminderWithPermission,
                onClearReminder = { id -> viewModel.clearReminder(context, id) },
                onLockNote = viewModel::lockNote,
                onUnlockNote = viewModel::unlockNote,
                onBiometricUnlock = ::triggerBiometricUnlock,
                onDeleteForever = { id -> viewModel.deleteForever(id, context) },
                onDeleteSelectedForever = { viewModel.deleteSelectedForever(context) },
                onEmptyTrash = viewModel::emptyTrash,
                onLogout = {
                    state.reminders.keys.forEach { reminderNoteId ->
                        runCatching { ReminderScheduler.cancel(context, reminderNoteId) }
                    }
                    viewModel.confirmLogout()
                }
            )

            // Microphone permission explanation / settings dialog for voice dictation
            val micDialogMode = dictation.permissionDialogMode
            if (micDialogMode != null) {
                val isOpenSettings = micDialogMode == MicPermissionDialogMode.OPEN_SETTINGS
                AlertDialog(
                    onDismissRequest = dictation::dismissPermissionDialog,
                    shape = RoundedCornerShape(26.dp),
                    containerColor = palette.surface,
                    icon = {
                        Surface(
                            shape = CircleShape,
                            color = palette.accentSoft,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = "Izin mikrofon",
                                    tint = palette.accent,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    },
                    title = {
                        Text(
                            text = if (isOpenSettings) "Izin mikrofon belum aktif" else "Izinkan akses mikrofon",
                            style = MaterialTheme.typography.titleMedium.copy(color = palette.ink)
                        )
                    },
                    text = {
                        Text(
                            text = if (isOpenSettings) {
                                "Izin mikrofon sedang dinonaktifkan untuk Teduh. Buka setelan aplikasi lalu aktifkan Mikrofon agar dikte suara bisa digunakan."
                            } else {
                                "Teduh memerlukan izin mikrofon agar kamu bisa menulis catatan lewat dikte suara secara langsung."
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(color = palette.ink2)
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = dictation::confirmPermissionDialog,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.accentInk
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("mic_permission_confirm_button")
                        ) {
                            Text(
                                text = if (isOpenSettings) "Buka Setelan" else "Izinkan",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = dictation::dismissPermissionDialog,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("mic_permission_cancel_button")
                        ) {
                            Text(
                                text = if (isOpenSettings) "Batal" else "Nanti",
                                color = palette.ink2
                            )
                        }
                    }
                )
            }

            // Floating Pill Toast / Snackbar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(99.dp),
                    containerColor = palette.ink,
                    contentColor = palette.bg
                )
            }
        }
    }
}

@Composable
private fun EditorPaneHost(
    viewModel: TeduhViewModel,
    state: TeduhUiState,
    showBackButton: Boolean,
    showDictationButton: Boolean,
    isDictating: Boolean,
    isDictationProcessing: Boolean,
    dictationPartial: String,
    dictationRmsLevel: Float,
    onLaunchSpeech: () -> Unit,
    onStopDictation: () -> Unit,
    onCancelDictation: () -> Unit,
    onPickImage: () -> Unit,
    onBiometricUnlock: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val selId = state.selectedNoteId
    val canBio = remember(selId, state.isSelectedNoteLockedClosed, state.isBiometricEnabled, state.isBiometricAvailable) {
        selId != null && viewModel.canBiometricUnlock(selId)
    }
    val pinHint = remember(selId, state.isSelectedNoteLockedClosed) {
        selId?.let { viewModel.getPinHint(it) }.orEmpty()
    }

    EditorPane(
        note = state.selectedNote,
        title = editorState.title,
        body = editorState.body,
        titleRevision = editorState.titleRevision,
        bodyRevision = editorState.bodyRevision,
        isLockedClosed = state.isSelectedNoteLockedClosed,
        isPreviewMode = state.isPreviewMode,
        isFocusMode = state.isFocusMode,
        canUndo = editorState.canUndo,
        canRedo = editorState.canRedo,
        folderList = state.folderList,
        allTags = state.allTags,
        activeSound = state.activeSound,
        showBackButton = showBackButton,
        showDictationButton = showDictationButton,
        isDictating = isDictating,
        isDictationProcessing = isDictationProcessing,
        dictationPartial = dictationPartial,
        dictationRmsLevel = dictationRmsLevel,
        onBack = viewModel::closeEditorToList,
        onTitleChanged = viewModel::onTitleChanged,
        onBodyChanged = { viewModel.onBodyChanged(it) },
        onUndo = viewModel::undo,
        onRedo = viewModel::redo,
        onFormat = viewModel::applyMarkdownFormat,
        onInsertLink = viewModel::insertMarkdownLink,
        onPickImage = onPickImage,
        onInsertHtmlSkeleton = viewModel::insertHtml5Skeleton,
        onInsertHtmlIndent = { viewModel.insertAtCursor("  ") },
        onCopy = viewModel::copySelectedNote,
        onShare = viewModel::shareSelectedNote,
        onDictate = onLaunchSpeech,
        onStopDictation = onStopDictation,
        onCancelDictation = onCancelDictation,
        aiState = aiState,
        onOpenAi = { viewModel.openSheet(ActiveSheet.AiAssistant) },
        onApplyAi = viewModel::applyAiResult,
        onCopyAi = viewModel::copyAiResult,
        onDismissAi = viewModel::dismissAiPanel,
        onOpenSound = { viewModel.openSheet(ActiveSheet.Sound) },
        onOpenColor = { viewModel.openSheet(ActiveSheet.ColorPicker) },
        onTogglePreview = viewModel::togglePreviewMode,
        onTogglePin = viewModel::togglePin,
        onToggleFocus = viewModel::toggleFocusMode,
        onOpenMore = { viewModel.openSheet(ActiveSheet.NoteMore) },
        onSave = viewModel::saveAndPreview,
        onSelectFolder = viewModel::setNoteFolder,
        onRequestNewFolderForNote = { id ->
            viewModel.openDialog(ActiveDialog.AddFolderForNote(id))
        },
        onAddTags = viewModel::addTagsToSelected,
        onRemoveTag = viewModel::removeTagFromSelected,
        onToggleTask = viewModel::toggleTaskCheckbox,
        canBiometricUnlock = canBio,
        pinHint = pinHint,
        onUnlock = {
            selId?.let {
                viewModel.openDialog(ActiveDialog.UnlockNote(it))
            }
        },
        onBiometricUnlock = {
            selId?.let(onBiometricUnlock)
        },
        modifier = modifier
    )
}
