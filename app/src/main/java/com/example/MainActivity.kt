package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.example.data.ai.configureAppCheck
import com.example.ui.TeduhApp
import com.example.ui.TeduhViewModel

class MainActivity : FragmentActivity() {
    private val viewModel: TeduhViewModel by viewModels {
        val app = application as TeduhApplication
        TeduhViewModel.Factory(app.noteRepository, app.ambientSoundEngine, app.biometricKeyStore)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent before any Compose UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        handleIncomingIntent(intent)
        setContent {
            TeduhApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        viewModel.flushPendingSave()
        if (!isChangingConfigurations) {
            viewModel.stopAmbientSound()
        }
    }

    override fun onDestroy() {
        if (isFinishing || !isChangingConfigurations) {
            viewModel.stopAmbientSound()
        }
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val uri = intent.data
        if (uri != null &&
            uri.scheme.equals("teduh", ignoreCase = true) &&
            uri.host.equals("auth", ignoreCase = true)
        ) {
            intent.data = null
            setIntent(Intent(intent).apply { data = null })
            viewModel.handleOAuthCallback(uri)
            return
        }
        val openNoteId = intent.getStringExtra(EXTRA_OPEN_NOTE_ID)
        if (!openNoteId.isNullOrBlank()) {
            intent.removeExtra(EXTRA_OPEN_NOTE_ID)
            viewModel.openNoteWhenReady(openNoteId)
            return
        }
        if (intent.getBooleanExtra(EXTRA_ACTION_NEW_NOTE, false)) {
            intent.removeExtra(EXTRA_ACTION_NEW_NOTE)
            viewModel.createNewNote()
        }
    }

    companion object {
        const val EXTRA_OPEN_NOTE_ID = "extra_open_note_id"
        const val EXTRA_ACTION_NEW_NOTE = "extra_action_new_note"
    }
}
