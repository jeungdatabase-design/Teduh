package com.example

import android.app.Application
import com.example.data.audio.AmbientSoundEngine
import com.example.data.crypto.BiometricKeyStore
import com.example.data.local.PrefsStore
import com.example.data.local.TeduhDatabase
import com.example.data.remote.SupabaseAuthClient
import com.example.data.remote.SupabaseRestClient
import com.example.data.repository.NoteRepository
import com.example.widget.TeduhAppWidgetProvider
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class TeduhApplication : Application() {
    private val httpClient: OkHttpClient by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        OkHttpClient.Builder()
            .connectionPool(ConnectionPool(4, 5, TimeUnit.MINUTES))
            .retryOnConnectionFailure(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    val biometricKeyStore: BiometricKeyStore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        BiometricKeyStore(this)
    }

    val noteRepository: NoteRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        val database = TeduhDatabase.getInstance(this)
        val prefsStore = PrefsStore(this)
        NoteRepository(
            dao = database.teduhDao(),
            prefsStore = prefsStore,
            authClient = SupabaseAuthClient(httpClient),
            restClient = SupabaseRestClient(httpClient),
            onNotesChanged = { TeduhAppWidgetProvider.refreshAll(this) }
        )
    }

    val ambientSoundEngine: AmbientSoundEngine by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AmbientSoundEngine()
    }
}
