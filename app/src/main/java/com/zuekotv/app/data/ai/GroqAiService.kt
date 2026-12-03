package com.zuekotv.app.data.ai

import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.AiRecommendation
import com.zuekotv.app.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class GroqAiService(private val httpClient: OkHttpClient) {

    companion object {
        const val PRIMARY_MODEL = "openai/gpt-oss-120b"
        const val FALLBACK_MODEL = "openai/gpt-oss-20b"
        private val EXCLUDED_MODEL_TOKENS = listOf("whisper", "orpheus", "guard", "tts", "embed", "vision-preview")
    }

    @Volatile
    private var discoveredFallbackModel: String? = null

    private class GroqApiException(
        val httpCode: Int,
        val errorCode: String,
        override val message: String
    ) : IllegalStateException(message) {
        val isModelIssue: Boolean
            get() {
                val lowerMsg = message.lowercase()
                val lowerCode = errorCode.lowercase()
                return httpCode == 404 ||
                    lowerCode.contains("model") ||
                    lowerMsg.contains("model") ||
                    lowerMsg.contains("decommissioned") ||
                    lowerMsg.contains("does not exist") ||
                    lowerMsg.contains("not found") ||
                    lowerMsg.contains("access")
            }

        val isJsonFormatIssue: Boolean
            get() {
                val lowerMsg = message.lowercase()
                return httpCode == 400 && (lowerMsg.contains("response_format") || lowerMsg.contains("json_object") || lowerMsg.contains("json_validate_failed"))
            }
    }

    suspend fun recommendWhatToWatch(
        apiKey: String,
        model: String,
        moodPrompt: String,
        candidates: List<MediaItemEntity>
    ): Result<List<AiRecommendation>> = withContext(Dispatchers.IO) {
        runCatching {
            if (apiKey.isBlank()) {
                throw IllegalStateException("Configura tu API Key de Groq (gsk_...) en Ajustes.")
            }
            if (candidates.isEmpty()) {
                throw IllegalStateException("Primero agrega una lista M3U / M3U8 en 'Listas' para recomendar títulos reales.")
            }

            val byKey = candidates.associateBy { it.streamKey }
            val catalogLines = candidates.joinToString("\n") { item ->
                val title = item.seriesName.ifBlank { item.cleanTitle.ifBlank { item.title } }
                "${item.streamKey} | ${item.mediaType.name} | $title | ${item.category} ${item.genre}".trim()
            }

            val systemPrompt = """
Eres el curador experto de cine y televisión de ZUEKO TV.
REGLA ESTRICTA: Recomienda ÚNICAMENTE títulos presentes en la lista de candidatos proporcionada por el usuario usando su streamKey exacto. Nunca inventes títulos externos.
Devuelve EXCLUSIVAMENTE un objeto JSON válido (sin texto adicional fuera del JSON) con la forma:
{"recommendations":[{"streamKey":"...","reason":"Por qué verlo en 1 frase","synopsisEs":"Sinopsis breve en español sin spoilers"}]}
Selecciona entre 3 y 5 opciones ideales según la preferencia pedida.
            """.trimIndent()

            val userContent = """
Preferencia actual: ${moodPrompt.ifBlank { "Sorpréndeme con lo mejor disponible hoy" }}

Catálogo disponible del usuario (streamKey | tipo | título | categoría):
$catalogLines
            """.trimIndent()

            val rawReply = executeResilientChat(
                apiKey = apiKey,
                preferredModel = model,
                systemPrompt = systemPrompt,
                userPrompt = userContent,
                jsonMode = true
            )

            val jsonObj = extractJsonObject(rawReply)
            val arr = jsonObj.optJSONArray("recommendations") ?: JSONArray()
            val validRecs = ArrayList<AiRecommendation>()

            for (i in 0 until arr.length()) {
                val rec = arr.optJSONObject(i) ?: continue
                val key = rec.optString("streamKey").trim()
                val matched = byKey[key] ?: continue
                val displayTitle = matched.seriesName.ifBlank { matched.cleanTitle.ifBlank { matched.title } }
                validRecs.add(
                    AiRecommendation(
                        streamKey = matched.streamKey,
                        title = displayTitle,
                        mediaType = matched.mediaType,
                        reason = rec.optString("reason", "Recomendado de tu catálogo"),
                        synopsisEs = rec.optString("synopsisEs", matched.synopsis)
                    )
                )
            }

            if (validRecs.isEmpty()) {
                throw IllegalStateException("No se pudieron emparejar recomendaciones válidas. Intenta de nuevo.")
            }
            validRecs
        }
    }

    suspend fun generateSpanishSynopsis(
        apiKey: String,
        model: String,
        title: String,
        mediaType: MediaType,
        year: String,
        genre: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (apiKey.isBlank()) {
                throw IllegalStateException("Agrega tu API Key de Groq en Ajustes para generar sinopsis.")
            }
            val typeEs = when (mediaType) {
                MediaType.MOVIE -> "película"
                MediaType.SERIES -> "serie"
                MediaType.LIVE -> "canal o programa de televisión"
            }
            val system = "Eres un redactor de cine y TV. Escribe una sinopsis atractiva en español neutro (máximo 3 oraciones, sin spoilers, texto plano sin comillas)."
            val user = "Genera la sinopsis en español de la $typeEs \"$title\" ${if (year.isNotBlank()) "($year)" else ""} ${if (genre.isNotBlank()) "género: $genre" else ""}."

            executeResilientChat(
                apiKey = apiKey,
                preferredModel = model,
                systemPrompt = system,
                userPrompt = user,
                jsonMode = false
            ).trim()
        }
    }

    /**
     * Tries preferredModel (default `openai/gpt-oss-120b`) -> `openai/gpt-oss-20b` ->
     * auto-discovers first active chat model via `GET /openai/v1/models` (excluding whisper, orpheus, guard).
     */
    private fun executeResilientChat(
        apiKey: String,
        preferredModel: String,
        systemPrompt: String,
        userPrompt: String,
        jsonMode: Boolean
    ): String {
        val cleanPreferred = preferredModel.trim().takeUnless {
            it.isEmpty() || it.startsWith("llama-3.3-70b", ignoreCase = true)
        } ?: PRIMARY_MODEL

        val candidateModels = linkedSetOf(
            cleanPreferred,
            PRIMARY_MODEL,
            FALLBACK_MODEL
        )
        discoveredFallbackModel?.let { candidateModels.add(it) }

        var lastError: Throwable? = null
        for (mdl in candidateModels) {
            try {
                return callChatWithJsonFallback(apiKey, mdl, systemPrompt, userPrompt, jsonMode)
            } catch (e: GroqApiException) {
                lastError = e
                if (!e.isModelIssue) throw e
            }
        }

        // Both primary & fallback models failed due to model availability -> dynamically query /v1/models
        val dynamicModel = fetchFirstActiveChatModel(apiKey, exclude = candidateModels)
        if (dynamicModel != null) {
            discoveredFallbackModel = dynamicModel
            return callChatWithJsonFallback(apiKey, dynamicModel, systemPrompt, userPrompt, jsonMode)
        }

        throw (lastError ?: IllegalStateException("No se encontró un modelo de chat activo en tu cuenta de Groq."))
    }

    private fun callChatWithJsonFallback(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        jsonMode: Boolean
    ): String {
        return try {
            callChatCompletions(apiKey, model, systemPrompt, userPrompt, jsonMode)
        } catch (e: GroqApiException) {
            if (jsonMode && e.isJsonFormatIssue) {
                callChatCompletions(apiKey, model, systemPrompt, userPrompt, jsonMode = false)
            } else {
                throw e
            }
        }
    }

    private fun fetchFirstActiveChatModel(apiKey: String, exclude: Set<String>): String? {
        val req = Request.Builder()
            .url("https://api.groq.com/openai/v1/models")
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .get()
            .build()

        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val data = JSONObject(body).optJSONArray("data") ?: return@use null
                val validIds = ArrayList<String>()
                for (i in 0 until data.length()) {
                    val m = data.optJSONObject(i) ?: continue
                    if (!m.optBoolean("active", true)) continue
                    val id = m.optString("id").trim()
                    if (id.isBlank() || exclude.contains(id)) continue
                    val lower = id.lowercase()
                    if (EXCLUDED_MODEL_TOKENS.any { lower.contains(it) }) continue
                    validIds.add(id)
                }
                // Prefer gpt-oss or versatile/chat models first if present
                validIds.firstOrNull { it.contains("gpt-oss", ignoreCase = true) }
                    ?: validIds.firstOrNull { it.contains("versatile", ignoreCase = true) || it.contains("instant", ignoreCase = true) }
                    ?: validIds.firstOrNull()
            }
        }.getOrNull()
    }

    private fun callChatCompletions(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        jsonMode: Boolean
    ): String {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt))
            .put(JSONObject().put("role", "user").put("content", userPrompt))

        val payload = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", 0.5)
            .put("max_tokens", 1000)

        if (jsonMode) {
            payload.put("response_format", JSONObject().put("type", "json_object"))
        }

        val request = Request.Builder()
            .url("https://api.groq.com/openai/v1/chat/completions")
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val errObj = runCatching { JSONObject(bodyStr).optJSONObject("error") }.getOrNull()
                val errMsg = errObj?.optString("message").orEmpty().ifBlank { "Groq HTTP ${resp.code}" }
                val errCode = errObj?.optString("code").orEmpty()
                throw GroqApiException(resp.code, errCode, errMsg)
            }
            val root = JSONObject(bodyStr)
            return root.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
        }
    }

    private fun extractJsonObject(raw: String): JSONObject {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        val slice = if (start >= 0 && end > start) raw.substring(start, end + 1) else raw
        return JSONObject(slice)
    }
}
