package com.example.data.remote

import android.net.Uri
import com.example.BuildConfig
import com.example.data.AppThemeMode
import com.example.data.Note
import com.example.data.NoteColor
import com.example.data.NoteFont
import com.example.data.NoteLock
import com.example.data.NoteType
import com.example.data.SortMode
import com.example.data.UserPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Lightweight PostgREST client for the existing Teduh Supabase schema:
 * - folders (id, name, user_id)
 * - notes (id, user_id, title, body, type, folder_id, tags, color, pinned, lock, trashed_at, created_at, updated_at)
 * - user_settings (user_id, theme, hue, font, font_size, sort_by, sound_volume, seeded)
 */
class SupabaseRestClient(
    private val http: OkHttpClient,
    private val baseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/'),
    private val apiKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    data class RemoteFolder(val id: String, val name: String)
    data class RemoteSettings(val prefs: UserPrefs, val seeded: Boolean)

    class UnauthorizedException : Exception("Sesi Supabase berakhir.")

    private fun Request.Builder.authHeaders(accessToken: String): Request.Builder =
        addHeader("apikey", apiKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")

    suspend fun fetchFolders(accessToken: String): List<RemoteFolder> = withContext(Dispatchers.IO) {
        val url = "$baseUrl/rest/v1/folders?select=id,name"
        val req = Request.Builder().url(url).authHeaders(accessToken).get().build()
        http.newCall(req).execute().use { res ->
            if (res.code == 401) throw UnauthorizedException()
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Gagal memuat folder (HTTP ${res.code})")
            val arr = JSONArray(body)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.optString("id")
                    val name = o.optString("name")
                    if (id.isNotBlank() && name.isNotBlank()) add(RemoteFolder(id, name))
                }
            }
        }
    }

    suspend fun ensureFolder(accessToken: String, userId: String, name: String): RemoteFolder = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("name", name)
            .put("user_id", userId)
            .toString()
        val insertReq = Request.Builder()
            .url("$baseUrl/rest/v1/folders?select=id,name")
            .authHeaders(accessToken)
            .addHeader("Prefer", "return=representation")
            .post(payload.toRequestBody(jsonMedia))
            .build()
        http.newCall(insertReq).execute().use { res ->
            if (res.code == 401) throw UnauthorizedException()
            val body = res.body?.string().orEmpty()
            if (res.isSuccessful) {
                val arr = JSONArray(body)
                if (arr.length() > 0) {
                    val o = arr.getJSONObject(0)
                    return@withContext RemoteFolder(o.getString("id"), o.getString("name"))
                }
            }
            if (res.code != 409 && res.code != 200 && res.code != 201) {
                throw IllegalStateException("Gagal membuat folder (${formatPostgrestError(body, res.code)})")
            }
        }
        // Fetch existing on duplicate key (409 / 23505)
        val encodedName = Uri.encode(name)
        val selectReq = Request.Builder()
            .url("$baseUrl/rest/v1/folders?select=id,name&name=eq.$encodedName&limit=1")
            .authHeaders(accessToken)
            .get()
            .build()
        http.newCall(selectReq).execute().use { res ->
            if (res.code == 401) throw UnauthorizedException()
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Gagal mengambil folder (${formatPostgrestError(body, res.code)})")
            val arr = JSONArray(body)
            if (arr.length() == 0) {
                throw IllegalStateException("Folder \"$name\" tidak ditemukan setelah dibuat.")
            }
            val o = arr.getJSONObject(0)
            RemoteFolder(o.getString("id"), o.getString("name"))
        }
    }

    suspend fun renameFolder(accessToken: String, folderId: String, newName: String): Unit =
        withContext(Dispatchers.IO) {
            val encodedId = Uri.encode(folderId)
            val payload = JSONObject().put("name", newName).toString()
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/folders?id=eq.$encodedId")
                .authHeaders(accessToken)
                .patch(payload.toRequestBody(jsonMedia))
                .build()
            http.newCall(req).execute().use { res ->
                if (res.code == 401) throw UnauthorizedException()
                if (!res.isSuccessful) throw IllegalStateException("Gagal mengubah nama folder (HTTP ${res.code})")
            }
        }

    suspend fun deleteFolder(accessToken: String, folderId: String): Unit =
        withContext(Dispatchers.IO) {
            val encodedId = Uri.encode(folderId)
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/folders?id=eq.$encodedId")
                .authHeaders(accessToken)
                .delete()
                .build()
            http.newCall(req).execute().use { res ->
                if (res.code == 401) throw UnauthorizedException()
                if (!res.isSuccessful) throw IllegalStateException("Gagal menghapus folder (HTTP ${res.code})")
            }
        }

    suspend fun fetchAllNotes(accessToken: String, folderNamesById: Map<String, String>): List<Note> =
        withContext(Dispatchers.IO) {
            val all = mutableListOf<Note>()
            var offset = 0
            val pageSize = 500
            while (true) {
                val url = "$baseUrl/rest/v1/notes?select=*&order=updated_at.desc&limit=$pageSize&offset=$offset"
                val req = Request.Builder()
                    .url(url)
                    .authHeaders(accessToken)
                    .get()
                    .build()
                val batch = http.newCall(req).execute().use { res ->
                    if (res.code == 401) throw UnauthorizedException()
                    val body = res.body?.string().orEmpty()
                    if (!res.isSuccessful) throw IllegalStateException("Gagal memuat catatan (${formatPostgrestError(body, res.code)})")
                    val arr = JSONArray(body)
                    buildList(arr.length()) {
                        for (i in 0 until arr.length()) {
                            add(noteFromJson(arr.getJSONObject(i), folderNamesById))
                        }
                    }
                }
                all.addAll(batch)
                if (batch.size < pageSize) break
                offset += pageSize
            }
            all
        }

    suspend fun upsertNote(
        accessToken: String,
        userId: String,
        note: Note,
        folderId: String?
    ): Unit = withContext(Dispatchers.IO) {
        val tagsArr = JSONArray()
        note.tags.take(12).forEach { tagsArr.put(it) }
        val obj = JSONObject()
            .put("id", note.id)
            .put("user_id", userId)
            .put("title", note.title.take(200))
            .put("body", note.body.take(200_000))
            .put("type", note.type.key)
            .put("folder_id", folderId ?: JSONObject.NULL)
            .put("tags", tagsArr)
            .put("color", note.color.key)
            .put("pinned", note.pinned)
            .put(
                "lock",
                note.lock?.let {
                    JSONObject().put("s", it.s).put("iv", it.iv).put("ct", it.ct)
                } ?: JSONObject.NULL
            )
            .put("trashed_at", if (note.trashed > 0L) formatIso(note.trashed) else JSONObject.NULL)
            .put("created_at", formatIso(note.created))
            .put("updated_at", formatIso(note.updated))

        val req = Request.Builder()
            .url("$baseUrl/rest/v1/notes?on_conflict=id")
            .authHeaders(accessToken)
            .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(obj.toString().toRequestBody(jsonMedia))
            .build()
        http.newCall(req).execute().use { res ->
            if (res.code == 401) throw UnauthorizedException()
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Gagal menyimpan catatan (${formatPostgrestError(body, res.code)})")
        }
    }

    suspend fun deleteNote(accessToken: String, noteId: String): Unit = withContext(Dispatchers.IO) {
        val encodedId = Uri.encode(noteId)
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/notes?id=eq.$encodedId")
            .authHeaders(accessToken)
            .delete()
            .build()
        http.newCall(req).execute().use { res ->
            if (res.code == 401) throw UnauthorizedException()
            if (!res.isSuccessful) throw IllegalStateException("Gagal menghapus catatan (HTTP ${res.code})")
        }
    }

    suspend fun fetchSettings(accessToken: String): RemoteSettings? = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/user_settings?select=*&limit=1")
            .authHeaders(accessToken)
            .get()
            .build()
        http.newCall(req).execute().use { res ->
            if (res.code == 401) throw UnauthorizedException()
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Gagal memuat pengaturan (HTTP ${res.code})")
            val arr = JSONArray(body)
            if (arr.length() == 0) return@withContext null
            val o = arr.getJSONObject(0)
            RemoteSettings(
                prefs = UserPrefs(
                    theme = AppThemeMode.fromKey(o.optString("theme", "system")),
                    hue = o.optInt("hue", 185),
                    font = NoteFont.fromKey(o.optString("font", "sans")),
                    fontSize = o.optInt("font_size", 17).coerceIn(14, 24),
                    sortBy = SortMode.fromKey(o.optString("sort_by", "upd")),
                    soundVolume = o.optDouble("sound_volume", 0.7).toFloat().coerceIn(0f, 1f)
                ),
                seeded = o.optBoolean("seeded", false)
            )
        }
    }

    suspend fun upsertSettings(
        accessToken: String,
        userId: String,
        prefs: UserPrefs,
        seeded: Boolean
    ): Unit = withContext(Dispatchers.IO) {
        val roundedVol = kotlin.math.round(prefs.soundVolume * 1000.0) / 1000.0
        val obj = JSONObject()
            .put("user_id", userId)
            .put("theme", prefs.theme.key)
            .put("hue", prefs.hue)
            .put("font", prefs.font.key)
            .put("font_size", prefs.fontSize.coerceIn(14, 24))
            .put("sort_by", prefs.sortBy.key)
            .put("sound_volume", roundedVol)
            .put("seeded", seeded)

        val req = Request.Builder()
            .url("$baseUrl/rest/v1/user_settings?on_conflict=user_id")
            .authHeaders(accessToken)
            .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(obj.toString().toRequestBody(jsonMedia))
            .build()
        http.newCall(req).execute().use { res ->
            if (res.code == 401) throw UnauthorizedException()
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Gagal menyimpan pengaturan (${formatPostgrestError(body, res.code)})")
        }
    }

    private fun noteFromJson(o: JSONObject, folderNamesById: Map<String, String>): Note {
        val tagsList = mutableListOf<String>()
        val tagsArr = o.optJSONArray("tags")
        if (tagsArr != null) {
            for (i in 0 until tagsArr.length()) {
                val t = tagsArr.optString(i).trim()
                if (t.isNotEmpty()) tagsList.add(t)
            }
        }
        val lockObj = o.optJSONObject("lock")
        val lock = if (lockObj != null) {
            val s = lockObj.optString("s")
            val iv = lockObj.optString("iv")
            val ct = lockObj.optString("ct")
            if (s.isNotEmpty() && iv.isNotEmpty() && ct.isNotEmpty()) NoteLock(s, iv, ct) else null
        } else null
        val folderId = if (o.isNull("folder_id")) null else o.optString("folder_id")
        val trashedStr = if (o.isNull("trashed_at")) null else o.optString("trashed_at")
        val now = System.currentTimeMillis()
        return Note(
            id = o.getString("id"),
            title = if (o.isNull("title")) "" else o.optString("title", ""),
            body = if (o.isNull("body")) "" else o.optString("body", ""),
            folder = folderId?.let { folderNamesById[it] }.orEmpty(),
            tags = tagsList,
            color = NoteColor.fromKey(o.optString("color", "none")),
            type = NoteType.fromKey(o.optString("type", "md")),
            pinned = o.optBoolean("pinned", false),
            lock = lock,
            trashed = parseIso(trashedStr),
            created = parseIso(o.optString("created_at", "")).takeIf { it > 0L } ?: now,
            updated = parseIso(o.optString("updated_at", "")).takeIf { it > 0L } ?: now
        )
    }

    private fun formatPostgrestError(body: String, code: Int): String {
        val msg = runCatching {
            val o = JSONObject(body)
            o.optString("message").ifBlank { o.optString("details") }.ifBlank { o.optString("code") }
        }.getOrDefault("")
        return if (msg.isNotBlank()) "HTTP $code: $msg" else "HTTP $code"
    }

    companion object {
        private val isoFracRegex = Regex("(\\.\\d{3})\\d+")
        private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")
        private val isoFormatPatterns = arrayOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ssX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )

        private val outputFormatter = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat =
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                    timeZone = utcZone
                }
        }

        private val parseFormatters = object : ThreadLocal<Array<SimpleDateFormat>>() {
            override fun initialValue(): Array<SimpleDateFormat> =
                Array(isoFormatPatterns.size) { idx ->
                    SimpleDateFormat(isoFormatPatterns[idx], Locale.US).apply {
                        timeZone = utcZone
                    }
                }
        }

        fun formatIso(epochMs: Long): String =
            outputFormatter.get()!!.format(Date(epochMs))

        fun parseIso(iso: String?): Long {
            if (iso.isNullOrBlank()) return 0L
            // Normalize fractional seconds beyond milliseconds (Supabase sends microseconds)
            val normalized = iso.replace(isoFracRegex, "$1")
            val formatters = parseFormatters.get()!!
            for (sdf in formatters) {
                try {
                    val parsed = sdf.parse(normalized)
                    if (parsed != null) return parsed.time
                } catch (_: Exception) {
                }
            }
            return 0L
        }
    }
}
