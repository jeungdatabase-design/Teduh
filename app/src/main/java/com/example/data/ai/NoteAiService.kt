package com.example.data.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

enum class AiAction(val label: String, val description: String) {
    SUMMARIZE("Ringkas catatan", "Poin-poin inti maksimal 5 baris"),
    PROOFREAD("Rapikan tulisan", "Perbaiki ejaan & tanda baca tanpa ubah makna"),
    EXTRACT_TASKS("Ambil daftar tugas", "Ubah tindak lanjut jadi checklist"),
    SUGGEST_TITLE_TAGS("Sarankan judul & tag", "Judul singkat + maksimal 3 tag relevan")
}

data class TitleTagsSuggestion(
    val title: String,
    val tags: List<String>
)

sealed interface AiPanelState {
    data object Hidden : AiPanelState
    data class Loading(val action: AiAction) : AiPanelState
    data class Streaming(val action: AiAction, val text: String) : AiPanelState
    data class Success(
        val action: AiAction,
        val text: String,
        val suggestion: TitleTagsSuggestion? = null
    ) : AiPanelState
    data class Error(val action: AiAction, val message: String) : AiPanelState
}

/**
 * Gemini note assistant powered by Firebase AI Logic + App Check (no client API key required).
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) on transient availability errors.
 */
class NoteAiService {
    private val primaryTextModel: GenerativeModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel: GenerativeModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val titleTagsSchema: Schema = Schema.obj(
        properties = mapOf(
            "judul" to Schema.string(description = "Judul singkat maksimal 8 kata dalam bahasa Indonesia"),
            "tag" to Schema.array(
                items = Schema.string(description = "Satu kata huruf kecil bahasa Indonesia tanpa #"),
                description = "Maksimal 3 tag paling relevan"
            )
        )
    )

    private val primaryTagModel: GenerativeModel by lazy {
        createTagModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTagModel: GenerativeModel by lazy {
        createTagModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createTagModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = titleTagsSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    suspend fun streamTextAction(
        action: AiAction,
        noteText: String,
        onPartial: (String) -> Unit
    ): String {
        val instruction = when (action) {
            AiAction.SUMMARIZE ->
                "Ringkas catatan berikut dalam bahasa Indonesia menjadi paling banyak 5 poin singkat berawalan \"- \". Balas hanya dengan poin-poin itu."
            AiAction.PROOFREAD ->
                "Rapikan ejaan, tanda baca, dan tata bahasa catatan berikut tanpa mengubah makna atau menambah informasi. Pertahankan bahasa aslinya dan format Markdown. Balas hanya dengan teks hasilnya."
            AiAction.EXTRACT_TASKS ->
                "Ambil semua tugas atau tindak lanjut dari catatan berikut sebagai daftar Markdown berformat \"- [ ] tugas\". Balas hanya dengan daftar itu. Jika tidak ada, balas \"Tidak ada tindak lanjut.\""
            AiAction.SUGGEST_TITLE_TAGS ->
                throw IllegalArgumentException("Gunakan suggestTitleAndTags untuk aksi ini.")
        }
        val prompt = "$instruction\n\n---\n${noteText.take(8_000)}"
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val acc = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    onPartial(acc.toString())
                }
            }
            acc.toString().trim()
        }
    }

    suspend fun suggestTitleAndTags(noteText: String): TitleTagsSuggestion {
        val prompt = "Baca catatan ini lalu berikan judul singkat maksimal 8 kata dan maksimal 3 tag huruf kecil satu kata bahasa Indonesia.\n\n---\n${noteText.take(6_000)}"
        val rawJson = runWithFallback(primaryTagModel, fallbackTagModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString().trim()
        }
        if (rawJson.isBlank()) {
            throw IllegalStateException("Respons model kosong.")
        }
        val obj = JSONObject(rawJson)
        val title = obj.optString("judul", "").trim().take(120)
        val tagsArr = obj.optJSONArray("tag")
        val tags = buildList {
            if (tagsArr != null) {
                for (i in 0 until minOf(tagsArr.length(), 3)) {
                    val cleaned = tagsArr.optString(i, "")
                        .trim()
                        .trimStart('#')
                        .lowercase()
                        .replace(TAG_CLEAN_REGEX, "")
                        .take(24)
                    if (cleaned.isNotEmpty() && cleaned !in this) add(cleaned)
                }
            }
        }
        return TitleTagsSuggestion(title = title, tags = tags)
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_STATUS.containsMatchIn(msg)) return false
            return TRANSIENT_STATUS.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    companion object {
        private const val TAG = "NoteAiService"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_STATUS = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_STATUS = Regex("\\b(?:400|401|403)\\b")
        private val TAG_CLEAN_REGEX = Regex("[^\\p{L}\\p{N}_-]")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
