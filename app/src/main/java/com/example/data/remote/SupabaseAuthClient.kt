package com.example.data.remote

import android.net.Uri
import android.util.Base64
import com.example.BuildConfig
import com.example.data.AuthSession
import com.example.data.SupabaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Lightweight Supabase GoTrue PKCE OAuth client using OkHttp.
 * Connects directly to the existing Teduh Supabase backend configured via BuildConfig.
 */
class SupabaseAuthClient(
    private val http: OkHttpClient,
    private val baseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/'),
    private val apiKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
    val redirectUri: String = BuildConfig.SUPABASE_REDIRECT_URI
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val random = SecureRandom()

    data class PkceChallenge(val verifier: String, val challenge: String, val authUrl: Uri)

    fun createGoogleOAuthRequest(): PkceChallenge {
        val verifierBytes = ByteArray(32).also(random::nextBytes)
        val verifier = Base64.encodeToString(
            verifierBytes,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        val challenge = Base64.encodeToString(
            digest,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        val url = Uri.parse("$baseUrl/auth/v1/authorize")
            .buildUpon()
            .appendQueryParameter("provider", "google")
            .appendQueryParameter("redirect_to", redirectUri)
            .appendQueryParameter("prompt", "select_account")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .build()
        return PkceChallenge(verifier = verifier, challenge = challenge, authUrl = url)
    }

    suspend fun exchangePkceCode(code: String, codeVerifier: String): Result<AuthSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("auth_code", code)
                    .put("code_verifier", codeVerifier)
                val request = Request.Builder()
                    .url("$baseUrl/auth/v1/token?grant_type=pkce")
                    .addHeader("apikey", apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                http.newCall(request).execute().use { res ->
                    val bodyStr = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        throw IllegalStateException(parseAuthError(bodyStr, res.code))
                    }
                    parseSessionJson(bodyStr)
                }
            }
        }

    suspend fun refreshSession(refreshToken: String): Result<AuthSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().put("refresh_token", refreshToken)
                val request = Request.Builder()
                    .url("$baseUrl/auth/v1/token?grant_type=refresh_token")
                    .addHeader("apikey", apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                http.newCall(request).execute().use { res ->
                    val bodyStr = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        throw IllegalStateException(parseAuthError(bodyStr, res.code))
                    }
                    parseSessionJson(bodyStr)
                }
            }
        }

    suspend fun fetchUserSession(
        accessToken: String,
        refreshToken: String,
        expiresAtEpochSec: Long
    ): Result<AuthSession> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/user")
                .addHeader("apikey", apiKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            http.newCall(request).execute().use { res ->
                val bodyStr = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    throw IllegalStateException(parseAuthError(bodyStr, res.code))
                }
                val userObj = JSONObject(bodyStr)
                val meta = userObj.optJSONObject("user_metadata")
                val fullName = meta?.optString("full_name")?.ifBlank { meta.optString("name", "") }.orEmpty()
                AuthSession(
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    expiresAtEpochSec = expiresAtEpochSec,
                    user = SupabaseUser(
                        id = userObj.optString("id", ""),
                        email = userObj.optString("email", ""),
                        fullName = fullName
                    )
                )
            }
        }
    }

    suspend fun signOut(accessToken: String): Unit = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/logout")
                .addHeader("apikey", apiKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .post("".toRequestBody(null))
                .build()
            http.newCall(request).execute().close()
        }
    }

    private fun parseSessionJson(bodyStr: String): AuthSession {
        val obj = JSONObject(bodyStr)
        val access = obj.getString("access_token")
        val refresh = obj.getString("refresh_token")
        val expiresIn = obj.optLong("expires_in", 3600L)
        val expiresAt = obj.optLong("expires_at", (System.currentTimeMillis() / 1000L) + expiresIn)
        val userObj = obj.optJSONObject("user") ?: JSONObject()
        val meta = userObj.optJSONObject("user_metadata")
        val fullName = meta?.optString("full_name")?.ifBlank { meta.optString("name", "") }.orEmpty()
        return AuthSession(
            accessToken = access,
            refreshToken = refresh,
            expiresAtEpochSec = expiresAt,
            user = SupabaseUser(
                id = userObj.optString("id", ""),
                email = userObj.optString("email", ""),
                fullName = fullName
            )
        )
    }

    private fun parseAuthError(bodyStr: String, code: Int): String {
        val raw = try {
            val obj = JSONObject(bodyStr)
            obj.optString("error_description")
                .ifBlank { obj.optString("msg") }
                .ifBlank { obj.optString("message") }
                .ifBlank { obj.optString("error_code") }
                .ifBlank { "HTTP $code" }
        } catch (_: Exception) {
            "HTTP $code"
        }
        val lower = raw.lowercase()
        return when {
            "flow_state_not_found" in lower || "invalid flow state" in lower || "code verifier" in lower ->
                "Sesi login kedaluwarsa atau sudah dipakai. Silakan ketuk Masuk dengan Google lagi."
            "access_denied" in lower ->
                "Login dibatalkan di halaman Google."
            "bad_oauth" in lower ->
                "Balasan Google tidak valid ($raw). Coba masuk lagi."
            else -> raw
        }
    }
}
