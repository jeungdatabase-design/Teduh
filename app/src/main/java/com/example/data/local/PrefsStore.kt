package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.AppThemeMode
import com.example.data.AuthSession
import com.example.data.MoodHue
import com.example.data.NoteFont
import com.example.data.SortMode
import com.example.data.SupabaseUser
import com.example.data.UserPrefs
import com.example.reminder.NoteReminder
import org.json.JSONObject

/**
 * App-private preference storage.
 * OAuth tokens live in `teduh_auth_prefs`, which is excluded from Android cloud backup
 * via backup_rules.xml and data_extraction_rules.xml.
 */
class PrefsStore(context: Context) {
    private val uiPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
    private val authPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE)

    fun loadUserPrefs(): UserPrefs = UserPrefs(
        theme = AppThemeMode.fromKey(uiPrefs.getString(KEY_THEME, AppThemeMode.SYSTEM.key)),
        hue = uiPrefs.getInt(KEY_HUE, MoodHue.EMBUN.hue),
        font = NoteFont.fromKey(uiPrefs.getString(KEY_FONT, NoteFont.SANS.key)),
        fontSize = uiPrefs.getInt(KEY_FONT_SIZE, 17).coerceIn(14, 24),
        sortBy = SortMode.fromKey(uiPrefs.getString(KEY_SORT, SortMode.UPD.key)),
        soundVolume = uiPrefs.getFloat(KEY_SOUND_VOL, 0.7f).coerceIn(0f, 1f)
    )

    fun saveUserPrefs(prefs: UserPrefs) {
        uiPrefs.edit()
            .putString(KEY_THEME, prefs.theme.key)
            .putInt(KEY_HUE, prefs.hue)
            .putString(KEY_FONT, prefs.font.key)
            .putInt(KEY_FONT_SIZE, prefs.fontSize.coerceIn(14, 24))
            .putString(KEY_SORT, prefs.sortBy.key)
            .putFloat(KEY_SOUND_VOL, prefs.soundVolume.coerceIn(0f, 1f))
            .apply()
    }

    var isSeeded: Boolean
        get() = uiPrefs.getBoolean(KEY_SEEDED, false)
        set(value) {
            uiPrefs.edit().putBoolean(KEY_SEEDED, value).apply()
        }

    var isLocalModeChosen: Boolean
        get() = uiPrefs.getBoolean(KEY_LOCAL_MODE, false)
        set(value) {
            uiPrefs.edit().putBoolean(KEY_LOCAL_MODE, value).apply()
        }

    fun savePendingPkceVerifier(verifier: String) {
        authPrefs.edit().putString(KEY_PKCE_VERIFIER, verifier).commit()
    }

    fun consumePendingPkceVerifier(): String? {
        val v = authPrefs.getString(KEY_PKCE_VERIFIER, null)
        authPrefs.edit().remove(KEY_PKCE_VERIFIER).commit()
        return v
    }

    fun saveSession(session: AuthSession) {
        authPrefs.edit()
            .putString(KEY_ACCESS_TOKEN, session.accessToken)
            .putString(KEY_REFRESH_TOKEN, session.refreshToken)
            .putLong(KEY_EXPIRES_AT, session.expiresAtEpochSec)
            .putString(KEY_USER_ID, session.user.id)
            .putString(KEY_USER_EMAIL, session.user.email)
            .putString(KEY_USER_NAME, session.user.fullName)
            .commit()
    }

    fun loadSession(): AuthSession? {
        val access = authPrefs.getString(KEY_ACCESS_TOKEN, null) ?: return null
        val refresh = authPrefs.getString(KEY_REFRESH_TOKEN, null) ?: return null
        val uid = authPrefs.getString(KEY_USER_ID, null) ?: return null
        return AuthSession(
            accessToken = access,
            refreshToken = refresh,
            expiresAtEpochSec = authPrefs.getLong(KEY_EXPIRES_AT, 0L),
            user = SupabaseUser(
                id = uid,
                email = authPrefs.getString(KEY_USER_EMAIL, "").orEmpty(),
                fullName = authPrefs.getString(KEY_USER_NAME, "").orEmpty()
            )
        )
    }

    var lastUserId: String?
        get() = authPrefs.getString(KEY_LAST_USER_ID, null)
        set(value) {
            authPrefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_LAST_USER_ID) else putString(KEY_LAST_USER_ID, value)
            }.commit()
        }

    fun clearSession() {
        authPrefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_EXPIRES_AT)
            .remove(KEY_USER_ID)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_USER_NAME)
            .remove(KEY_PKCE_VERIFIER)
            .commit()
    }

    fun clearReminders() {
        uiPrefs.edit().remove(KEY_REMINDERS).apply()
    }

    fun resetAccountUiState() {
        uiPrefs.edit()
            .remove(KEY_SEEDED)
            .remove(KEY_REMINDERS)
            .remove(KEY_LOCAL_MODE)
            .remove(KEY_SORT)
            .remove(KEY_FONT)
            .remove(KEY_FONT_SIZE)
            .remove(KEY_HUE)
            .remove(KEY_THEME)
            .remove(KEY_SOUND_VOL)
            .apply()
    }

    fun loadReminders(): Map<String, NoteReminder> {
        val raw = uiPrefs.getString(KEY_REMINDERS, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val out = LinkedHashMap<String, NoteReminder>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val obj = root.optJSONObject(id) ?: continue
                val trigger = obj.optLong("t", 0L)
                if (trigger > 0L) {
                    out[id] = NoteReminder(
                        noteId = id,
                        title = obj.optString("title", ""),
                        triggerAtMs = trigger
                    )
                }
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun saveReminder(reminder: NoteReminder) {
        val map = loadReminders().toMutableMap()
        map[reminder.noteId] = reminder
        persistReminders(map)
    }

    fun removeReminder(noteId: String) {
        val map = loadReminders().toMutableMap()
        if (map.remove(noteId) != null) {
            persistReminders(map)
        }
    }

    private fun persistReminders(map: Map<String, NoteReminder>) {
        val root = JSONObject()
        for ((id, r) in map) {
            root.put(id, JSONObject().put("t", r.triggerAtMs).put("title", r.title.take(120)))
        }
        uiPrefs.edit().putString(KEY_REMINDERS, root.toString()).apply()
    }

    companion object {
        private const val UI_PREFS_NAME = "teduh_ui_prefs"
        private const val AUTH_PREFS_NAME = "teduh_auth_prefs"

        private const val KEY_THEME = "theme"
        private const val KEY_HUE = "hue"
        private const val KEY_FONT = "font"
        private const val KEY_FONT_SIZE = "font_size"
        private const val KEY_SORT = "sort_by"
        private const val KEY_SOUND_VOL = "sound_vol"
        private const val KEY_SEEDED = "seeded"
        private const val KEY_LOCAL_MODE = "local_mode"
        private const val KEY_REMINDERS = "reminders_json"

        private const val KEY_PKCE_VERIFIER = "pkce_verifier"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_EXPIRES_AT = "expires_at"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_LAST_USER_ID = "last_user_id"
    }
}
