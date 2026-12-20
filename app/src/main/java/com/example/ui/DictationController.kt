package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale

private const val ERROR_SERVER_DISCONNECTED = 11
private const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
private const val ERROR_LANGUAGE_UNAVAILABLE = 13
private const val ERROR_CANNOT_CHECK_SUPPORT = 14
private const val ERROR_TOO_MANY_REQUESTS = 10

private const val FINALIZE_TIMEOUT_MS = 1500L
private const val END_OF_SPEECH_TIMEOUT_MS = 1800L
private const val POST_PERMISSION_START_DELAY_MS = 350L

enum class MicPermissionDialogMode {
    REQUEST,
    OPEN_SETTINGS
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Stable
class DictationController(
    val isListening: Boolean,
    val isProcessing: Boolean,
    val partialText: String,
    val rmsLevel: Float,
    val permissionDialogMode: MicPermissionDialogMode?,
    private val onToggle: () -> Unit,
    private val onStopAndCommit: () -> Unit,
    private val onCancel: () -> Unit,
    private val onLifecycleStop: () -> Unit,
    private val onDismissPermissionDialog: () -> Unit,
    private val onConfirmPermissionDialog: () -> Unit
) {
    fun toggle() = onToggle()
    fun stopAndCommit() = onStopAndCommit()
    fun cancel() = onCancel()
    fun onHostStop() = onLifecycleStop()
    fun dismissPermissionDialog() = onDismissPermissionDialog()
    fun confirmPermissionDialog() = onConfirmPermissionDialog()
}

@Composable
fun rememberDictationController(
    currentNoteId: String?,
    canDictateHere: Boolean,
    onCommitText: (noteId: String?, text: String) -> Unit,
    onToast: (String) -> Unit
): DictationController {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val latestContext by rememberUpdatedState(context)
    val latestLifecycleOwner by rememberUpdatedState(lifecycleOwner)
    val latestNoteId by rememberUpdatedState(currentNoteId)
    val latestCanDictate by rememberUpdatedState(canDictateHere)
    val latestOnCommit by rememberUpdatedState(onCommitText)
    val latestOnToast by rememberUpdatedState(onToast)

    var isListening by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var partialText by remember { mutableStateOf("") }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var permissionDialogMode by remember { mutableStateOf<MicPermissionDialogMode?>(null) }

    val sessionState = remember {
        object {
            var activeRecognizer: SpeechRecognizer? = null
            var sessionId: Int = 0
            var targetNoteId: String? = null
            var fallbackTargetNoteId: String? = null
            var lastPartial: String = ""
            var hasReceivedReady: Boolean = false
            var finalized: Boolean = false
            var cancelled: Boolean = false
            var disposed: Boolean = false
            var fallbackLaunched: Boolean = false
            var usedDefaultLocaleFallback: Boolean = false
            var timeoutRunnable: Runnable? = null
            var startRunnable: Runnable? = null
            var destroyRunnable: Runnable? = null

            fun clearTimeout() {
                timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                timeoutRunnable = null
            }

            fun clearPendingStart() {
                startRunnable?.let { mainHandler.removeCallbacks(it) }
                startRunnable = null
            }

            fun clearPendingDestroy() {
                destroyRunnable?.let { mainHandler.removeCallbacks(it) }
                destroyRunnable = null
            }

            fun destroyRecognizerImmediate() {
                clearPendingDestroy()
                val sr = activeRecognizer
                activeRecognizer = null
                if (sr != null) {
                    runCatching { sr.setRecognitionListener(null) }
                    runCatching { sr.cancel() }
                    runCatching { sr.destroy() }
                }
            }

            /**
             * Tears down SpeechRecognizer on the next main-looper tick so we never destroy
             * the recognizer re-entrantly inside one of its own RecognitionListener callbacks
             * (which can trigger NPE/DeadObjectException crashes on Android 12–16).
             */
            fun scheduleDestroyRecognizer() {
                val sr = activeRecognizer ?: return
                activeRecognizer = null
                runCatching { sr.setRecognitionListener(null) }
                clearPendingDestroy()
                val r = Runnable {
                    destroyRunnable = null
                    runCatching { sr.cancel() }
                    runCatching { sr.destroy() }
                }
                destroyRunnable = r
                mainHandler.post(r)
            }
        }
    }

    fun resetUiState() {
        isListening = false
        isProcessing = false
        partialText = ""
        rmsLevel = 0f
    }

    fun isHostAliveAndStarted(): Boolean {
        if (sessionState.disposed) return false
        val activity = latestContext.findActivity()
        if (activity != null && (activity.isFinishing || activity.isDestroyed)) return false
        return latestLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED)
    }

    fun commitTextIfAllowed(targetId: String?, rawText: String): Boolean {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return false
        if (targetId != null && latestNoteId != targetId) return false
        runCatching { latestOnCommit(targetId, cleaned) }
        return true
    }

    fun finishSessionAndDestroy(deferDestroy: Boolean) {
        sessionState.clearTimeout()
        sessionState.clearPendingStart()
        if (deferDestroy) {
            sessionState.scheduleDestroyRecognizer()
        } else {
            sessionState.destroyRecognizerImmediate()
        }
        resetUiState()
    }

    fun buildSpeechIntent(useDeviceDefaultLocale: Boolean): Intent {
        val localeTag = if (useDeviceDefaultLocale) {
            Locale.getDefault().toLanguageTag().ifBlank { "id-ID" }
        } else {
            "id-ID"
        }
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
        }
    }

    val fallbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val targetId = sessionState.fallbackTargetNoteId
        sessionState.fallbackTargetNoteId = null
        sessionState.fallbackLaunched = false
        resetUiState()
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = runCatching {
                result.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
            }.getOrDefault("")
            if (!commitTextIfAllowed(targetId, spoken)) {
                latestOnToast("Suara tidak terdengar jelas, coba lagi.")
            }
        }
    }

    fun launchSystemFallback(targetId: String?) {
        if (sessionState.fallbackLaunched || !isHostAliveAndStarted()) return
        sessionState.clearTimeout()
        sessionState.clearPendingStart()
        sessionState.scheduleDestroyRecognizer()
        resetUiState()
        sessionState.fallbackLaunched = true
        sessionState.fallbackTargetNoteId = targetId

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Bicara untuk menulis catatan…")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching {
            fallbackLauncher.launch(intent)
        }.onFailure {
            val genericIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Bicara untuk menulis catatan…")
            }
            runCatching {
                fallbackLauncher.launch(genericIntent)
            }.onFailure {
                sessionState.fallbackLaunched = false
                sessionState.fallbackTargetNoteId = null
                latestOnToast("Layanan dikte suara belum aktif di perangkat ini. Aktifkan Google Voice Typing di setelan HP.")
            }
        }
    }

    fun scheduleFinalizeTimeout(sessionId: Int, delayMs: Long) {
        sessionState.clearTimeout()
        val runnable = Runnable {
            if (sessionState.disposed || sessionState.sessionId != sessionId || sessionState.finalized || sessionState.cancelled) return@Runnable
            sessionState.finalized = true
            val pending = sessionState.lastPartial
            val targetId = sessionState.targetNoteId
            finishSessionAndDestroy(deferDestroy = false)
            if (!commitTextIfAllowed(targetId, pending)) {
                latestOnToast("Tidak ada suara terdeteksi.")
            }
        }
        sessionState.timeoutRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    lateinit var startInAppSession: (useDefaultLocale: Boolean, delayMs: Long) -> Unit

    startInAppSession = { useDefaultLocale, delayMs ->
        sessionState.clearPendingStart()
        val runnable = Runnable {
            sessionState.startRunnable = null
            if (!isHostAliveAndStarted()) return@Runnable
            if (!latestCanDictate || latestNoteId == null) return@Runnable

            val ctx = latestContext
            val hasMic = runCatching {
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
            if (!hasMic) {
                latestOnToast("Izin mikrofon belum aktif.")
                return@Runnable
            }

            // Re-check recognition availability safely on main thread after permission settles
            val available = runCatching {
                SpeechRecognizer.isRecognitionAvailable(ctx.applicationContext)
            }.getOrDefault(false)
            if (!available) {
                launchSystemFallback(latestNoteId)
                return@Runnable
            }

            sessionState.clearTimeout()
            sessionState.destroyRecognizerImmediate()

            val newSessionId = sessionState.sessionId + 1
            sessionState.sessionId = newSessionId
            sessionState.targetNoteId = latestNoteId
            sessionState.lastPartial = ""
            sessionState.hasReceivedReady = false
            sessionState.finalized = false
            sessionState.cancelled = false
            sessionState.usedDefaultLocaleFallback = useDefaultLocale

            val recognizerHost = ctx.findActivity() ?: ctx.applicationContext
            val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(recognizerHost) }.getOrNull()
                ?: runCatching { SpeechRecognizer.createSpeechRecognizer(ctx.applicationContext) }.getOrNull()
            if (sr == null) {
                launchSystemFallback(latestNoteId)
                return@Runnable
            }
            sessionState.activeRecognizer = sr

            val listenerResult = runCatching {
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        if (sessionState.disposed || sessionState.sessionId != newSessionId || sessionState.cancelled) return
                        sessionState.hasReceivedReady = true
                        isListening = true
                        isProcessing = false
                    }

                    override fun onBeginningOfSpeech() {
                        if (sessionState.disposed || sessionState.sessionId != newSessionId || sessionState.cancelled) return
                        isListening = true
                        isProcessing = false
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        if (sessionState.disposed || sessionState.sessionId != newSessionId || sessionState.cancelled || isProcessing) return
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        rmsLevel = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        if (sessionState.disposed || sessionState.sessionId != newSessionId || sessionState.finalized || sessionState.cancelled) return
                        isProcessing = true
                        rmsLevel = 0f
                        scheduleFinalizeTimeout(newSessionId, END_OF_SPEECH_TIMEOUT_MS)
                    }

                    override fun onError(error: Int) {
                        if (sessionState.disposed || sessionState.sessionId != newSessionId || sessionState.finalized || sessionState.cancelled) return
                        sessionState.clearTimeout()

                        val savedPartial = sessionState.lastPartial
                        val targetId = sessionState.targetNoteId
                        if (savedPartial.isNotBlank() && (
                                isProcessing ||
                                    error == SpeechRecognizer.ERROR_NO_MATCH ||
                                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                                    error == SpeechRecognizer.ERROR_CLIENT ||
                                    error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                                )
                        ) {
                            sessionState.finalized = true
                            finishSessionAndDestroy(deferDestroy = true)
                            commitTextIfAllowed(targetId, savedPartial)
                            return
                        }

                        if (!sessionState.usedDefaultLocaleFallback && (
                                error == ERROR_LANGUAGE_NOT_SUPPORTED ||
                                    error == ERROR_LANGUAGE_UNAVAILABLE
                                )
                        ) {
                            sessionState.finalized = true
                            finishSessionAndDestroy(deferDestroy = true)
                            startInAppSession(true, 180L)
                            return
                        }

                        val shouldFallbackToDialog = !sessionState.hasReceivedReady && (
                            error == SpeechRecognizer.ERROR_CLIENT ||
                                error == SpeechRecognizer.ERROR_SERVER ||
                                error == ERROR_SERVER_DISCONNECTED ||
                                error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                                error == SpeechRecognizer.ERROR_AUDIO ||
                                error == ERROR_TOO_MANY_REQUESTS ||
                                error == ERROR_LANGUAGE_NOT_SUPPORTED ||
                                error == ERROR_LANGUAGE_UNAVAILABLE ||
                                error == ERROR_CANNOT_CHECK_SUPPORT
                            )

                        sessionState.finalized = true
                        finishSessionAndDestroy(deferDestroy = true)

                        if (shouldFallbackToDialog) {
                            launchSystemFallback(targetId)
                            return
                        }

                        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                            val activity = latestContext.findActivity()
                            val canShowRationale = activity != null && runCatching {
                                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
                            }.getOrDefault(false)
                            permissionDialogMode = if (canShowRationale) {
                                MicPermissionDialogMode.REQUEST
                            } else {
                                MicPermissionDialogMode.OPEN_SETTINGS
                            }
                            return
                        }

                        val msg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Gagal merekam suara. Periksa mikrofon."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Koneksi internet dibutuhkan untuk dikte suara."
                            SpeechRecognizer.ERROR_NO_MATCH -> "Suara belum dikenali, coba bicara lebih dekat."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Tidak ada suara terdeteksi."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Dikte sedang sibuk, coba sebentar lagi."
                            ERROR_SERVER_DISCONNECTED -> "Layanan suara terputus. Coba lagi."
                            ERROR_LANGUAGE_NOT_SUPPORTED, ERROR_LANGUAGE_UNAVAILABLE -> "Bahasa dikte belum tersedia di perangkat ini."
                            SpeechRecognizer.ERROR_CLIENT -> null
                            else -> "Dikte suara gagal. Coba lagi."
                        }
                        if (msg != null) latestOnToast(msg)
                    }

                    override fun onResults(results: Bundle?) {
                        if (sessionState.disposed || sessionState.sessionId != newSessionId || sessionState.finalized || sessionState.cancelled) return
                        sessionState.finalized = true
                        val recognized = runCatching {
                            results
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                ?.trim()
                                .orEmpty()
                        }.getOrDefault("")
                        val best = recognized.ifBlank { sessionState.lastPartial }
                        val targetId = sessionState.targetNoteId
                        finishSessionAndDestroy(deferDestroy = true)
                        if (!commitTextIfAllowed(targetId, best)) {
                            latestOnToast("Suara belum dikenali, coba lagi.")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        if (sessionState.disposed || sessionState.sessionId != newSessionId || sessionState.finalized || sessionState.cancelled) return
                        val stable = runCatching {
                            partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                ?.trim()
                                .orEmpty()
                        }.getOrDefault("")
                        if (stable.isNotEmpty()) {
                            sessionState.lastPartial = stable
                            partialText = stable
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            if (listenerResult.isFailure) {
                sessionState.finalized = true
                finishSessionAndDestroy(deferDestroy = true)
                launchSystemFallback(latestNoteId)
                return@Runnable
            }

            partialText = ""
            rmsLevel = 0f
            isProcessing = false
            isListening = true

            runCatching {
                sr.startListening(buildSpeechIntent(useDefaultLocale))
            }.onFailure {
                sessionState.finalized = true
                finishSessionAndDestroy(deferDestroy = true)
                launchSystemFallback(latestNoteId)
            }
        }
        sessionState.startRunnable = runnable
        if (delayMs > 0L) {
            mainHandler.postDelayed(runnable, delayMs)
        } else {
            mainHandler.post(runnable)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (sessionState.disposed) return@rememberLauncherForActivityResult
        if (granted) {
            permissionDialogMode = null
            // Wait briefly after Android 14–16 permission dialog closes so the system
            // speech recognition service sees the updated RECORD_AUDIO grant & resumed state.
            startInAppSession(false, POST_PERMISSION_START_DELAY_MS)
        } else {
            val activity = latestContext.findActivity()
            val canAskAgain = activity != null && runCatching {
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
            }.getOrDefault(false)
            if (!canAskAgain) {
                permissionDialogMode = MicPermissionDialogMode.OPEN_SETTINGS
            } else {
                latestOnToast("Izin mikrofon dibutuhkan untuk menulis lewat dikte suara.")
            }
        }
    }

    fun openAppSettingsForMic() {
        val ctx = latestContext
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", ctx.packageName, null)
            if (ctx.findActivity() == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { ctx.startActivity(intent) }.onFailure {
            latestOnToast("Buka Setelan HP → Aplikasi → Teduh → Izin untuk mengaktifkan mikrofon.")
        }
    }

    fun confirmPermissionDialog() {
        val mode = permissionDialogMode
        permissionDialogMode = null
        when (mode) {
            MicPermissionDialogMode.REQUEST -> {
                runCatching {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }.onFailure {
                    latestOnToast("Gagal meminta izin mikrofon. Coba aktifkan melalui Setelan HP.")
                }
            }
            MicPermissionDialogMode.OPEN_SETTINGS -> {
                openAppSettingsForMic()
            }
            null -> Unit
        }
    }

    fun stopAndCommit() {
        mainHandler.post {
            if (sessionState.disposed || !isListening || sessionState.finalized || sessionState.cancelled) return@post
            val currentSessionId = sessionState.sessionId
            isProcessing = true
            rmsLevel = 0f
            val sr = sessionState.activeRecognizer
            if (sr != null) {
                val stopped = runCatching { sr.stopListening() }.isSuccess
                if (stopped) {
                    scheduleFinalizeTimeout(currentSessionId, FINALIZE_TIMEOUT_MS)
                } else {
                    sessionState.finalized = true
                    val pending = sessionState.lastPartial
                    val targetId = sessionState.targetNoteId
                    finishSessionAndDestroy(deferDestroy = true)
                    if (!commitTextIfAllowed(targetId, pending)) {
                        latestOnToast("Tidak ada suara terdeteksi.")
                    }
                }
            } else {
                sessionState.finalized = true
                val pending = sessionState.lastPartial
                val targetId = sessionState.targetNoteId
                finishSessionAndDestroy(deferDestroy = false)
                if (!commitTextIfAllowed(targetId, pending)) {
                    latestOnToast("Tidak ada suara terdeteksi.")
                }
            }
        }
    }

    fun cancelActiveInApp() {
        mainHandler.post {
            sessionState.clearPendingStart()
            if (sessionState.activeRecognizer == null && !isListening) return@post
            sessionState.cancelled = true
            sessionState.lastPartial = ""
            finishSessionAndDestroy(deferDestroy = true)
        }
    }

    fun toggle() {
        if (!latestCanDictate || latestNoteId == null) return
        if (isListening) {
            stopAndCommit()
            return
        }
        val ctx = latestContext
        val hasMic = runCatching {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (!hasMic) {
            permissionDialogMode = MicPermissionDialogMode.REQUEST
            return
        }
        val available = runCatching {
            SpeechRecognizer.isRecognitionAvailable(ctx.applicationContext)
        }.getOrDefault(false)
        if (!available) {
            launchSystemFallback(latestNoteId)
            return
        }
        startInAppSession(false, 0L)
    }

    DisposableEffect(Unit) {
        sessionState.disposed = false
        onDispose {
            sessionState.disposed = true
            sessionState.cancelled = true
            sessionState.clearPendingStart()
            sessionState.clearTimeout()
            sessionState.destroyRecognizerImmediate()
        }
    }

    return DictationController(
        isListening = isListening,
        isProcessing = isProcessing,
        partialText = partialText,
        rmsLevel = rmsLevel,
        permissionDialogMode = permissionDialogMode,
        onToggle = ::toggle,
        onStopAndCommit = ::stopAndCommit,
        onCancel = ::cancelActiveInApp,
        onLifecycleStop = ::cancelActiveInApp,
        onDismissPermissionDialog = { permissionDialogMode = null },
        onConfirmPermissionDialog = ::confirmPermissionDialog
    )
}
