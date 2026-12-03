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
                throw IllegalStateException("Primero agrega una lista M3U, Xtream o Plugin para recomendar títulos reales.")
            }

            val byKey = candidates.associateBy { it.streamKey }
            val catalogLines = candidates.joinToString("\n") { item ->
                val title = item.seriesName.ifBlank { item.cleanTitle.ifBlank { item.title } }
                "${item.streamKey} | ${item.mediaType.name} | $title | ${item.category} ${item.genre}".trim()
            }

            val systemPrompt = """
Eres el curador experto de cine y televisión de ZUEKO TV.
REGLA ESTRICTA: Recomienda ÚNICAMENTE títulos presentes en la lista de candidatos proporcionada por el usuario usando su streamKey exacto. Nunca inventes títulos externos.
Devuelve EXCLUSIVAMENTE un objeto JSON válido con la forma:
{"recommendations":[{"streamKey":"...","reason":"Por qué verlo en 1 frase","synopsisEs":"Sinopsis breve en español sin spoilers"}]}
Selecciona entre 3 y 5 opciones ideales según la preferencia pedida.
            """.trimIndent()

            val userContent = """
Preferencia actual: ${moodPrompt.ifBlank { "Sorpréndeme con lo mejor disponible hoy" }}

Catálogo disponible del usuario (streamKey | tipo | título | categoría):
$catalogLines
            """.trimIndent()

            val rawReply = callChatCompletions(
                apiKey = apiKey,
                model = model,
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

            callChatCompletions(
                apiKey = apiKey,
                model = model,
                systemPrompt = system,
                userPrompt = user,
                jsonMode = false
            ).trim()
        }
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
            .put("model", model.ifBlank { "llama-3.3-70b-versatile" })
            .put("messages", messages)
            .put("temperature", 0.5)
            .put("max_tokens", 900)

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
                val errMsg = runCatching {
                    JSONObject(bodyStr).optJSONObject("error")?.optString("message")
                }.getOrNull()
                throw IllegalStateException(errMsg ?: "Groq HTTP ${resp.code}")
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
