package com.zuekotv.app.data.ai

import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.model.AiRecommendation
import com.zuekotv.app.data.model.AiSemanticTitleSuggestion
import com.zuekotv.app.data.model.AiStreamAdvice
import com.zuekotv.app.data.model.AiWhatIsItAboutInfo
import com.zuekotv.app.data.model.GroqMoodChip
import com.zuekotv.app.data.model.MediaType
import com.zuekotv.app.data.model.SmartFolderKind
import com.zuekotv.app.data.model.TodayForYouMood
import com.zuekotv.app.data.model.TodayForYouPick
import com.zuekotv.app.data.model.VodAddonStream
import com.zuekotv.app.data.model.VodCatalogCardItem
import com.zuekotv.app.data.model.ZuekoAiUniversalReply
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

typealias GroqService = GroqAiService

class GroqAiService(baseHttpClient: OkHttpClient) {

    private val groqClient: OkHttpClient = baseHttpClient.newBuilder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    companion object {
        const val MODEL_GPT_OSS_120B = "openai/gpt-oss-120b"
        const val MODEL_GPT_OSS_20B = "openai/gpt-oss-20b"
        const val WHISPER_MODEL = "whisper-large-v3-turbo"

        val AVAILABLE_CHAT_MODELS = listOf(
            MODEL_GPT_OSS_120B to "openai/gpt-oss-120b · Calidad (Recomendado)",
            MODEL_GPT_OSS_20B to "openai/gpt-oss-20b · Máxima velocidad"
        )

        private val EXCLUDED_MODEL_TOKENS = listOf(
            "whisper",
            "orpheus",
            "playai",
            "guard",
            "safeguard",
            "tts",
            "embed",
            "rerank",
            "moderation",
            "vision-preview",
            "audio"
        )

        private val ENGLISH_STOPWORDS = setOf(
            "the", "and", "with", "from", "when", "their", "after", "into", "while",
            "his", "her", "they", "who", "must", "world", "life", "young", "story", "through", "between"
        )
        private val SPANISH_STOPWORDS = setOf(
            "el", "la", "los", "las", "una", "con", "para", "por", "del", "que",
            "como", "pero", "sus", "vida", "cuando", "entre", "historia", "mundo", "después", "sobre"
        )

        /**
         * Parses `GET https://api.groq.com/openai/v1/models` and returns active chat models in order,
         * excluding Whisper/TTS/Guard/Safeguard/Embedding models and any model IDs in [exclude].
         */
        fun selectActiveChatModels(rawModelsJson: String, exclude: Set<String> = emptySet()): List<String> {
            return runCatching {
                val data = JSONObject(rawModelsJson).optJSONArray("data") ?: return emptyList()
                val excludedLower = exclude.map { it.lowercase(Locale.ROOT) }.toHashSet()
                val activeChatModels = ArrayList<String>()
                for (i in 0 until data.length()) {
                    val m = data.optJSONObject(i) ?: continue
                    if (!m.optBoolean("active", true)) continue
                    val id = m.optString("id").trim()
                    if (id.isBlank()) continue
                    val lower = id.lowercase(Locale.ROOT)
                    if (excludedLower.contains(lower)) continue
                    if (EXCLUDED_MODEL_TOKENS.any { lower.contains(it) }) continue
                    if (!activeChatModels.contains(id)) {
                        activeChatModels.add(id)
                    }
                }
                activeChatModels
            }.getOrDefault(emptyList())
        }

        /**
         * Normalizes stored or legacy retired Llama model IDs to [MODEL_GPT_OSS_120B].
         */
        fun normalizeConfiguredChatModel(rawModel: String): String {
            val clean = rawModel.trim()
            return if (clean.isBlank() || clean.contains("llama", ignoreCase = true)) {
                MODEL_GPT_OSS_120B
            } else {
                clean
            }
        }

        /**
         * Fast local check to determine whether a synopsis is written in English and should be translated.
         */
        fun looksLikeEnglishSynopsis(text: String): Boolean {
            val clean = text.trim()
            if (clean.length < 28) return false
            if (clean.any { it in "áéíóúñ¿¡ÁÉÍÓÚÑ" }) {
                val words = clean.lowercase(Locale.ROOT).split(Regex("[^a-záéíóúñ]+")).filter { it.length >= 2 }
                val esHits = words.count { it in SPANISH_STOPWORDS }
                val enHits = words.count { it in ENGLISH_STOPWORDS }
                if (esHits >= enHits) return false
            }
            val words = clean.lowercase(Locale.ROOT).split(Regex("[^a-z]+")).filter { it.length >= 2 }
            if (words.size < 5) return false
            val enCount = words.count { it in ENGLISH_STOPWORDS }
            val esCount = words.count { it in SPANISH_STOPWORDS }
            return enCount >= 2 && enCount > esCount * 2
        }

        /**
         * Detects natural/conversational queries (e.g. from voice dictation) vs direct 1-3 word title searches.
         */
        fun isDescriptiveVoiceOrSearchQuery(query: String): Boolean {
            val trimmed = query.trim()
            if (trimmed.isBlank()) return false
            val words = trimmed.lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.size >= 5) return true
            val intentHints = setOf(
                "pelicula", "película", "peliculas", "películas", "serie", "series",
                "recomienda", "recomendacion", "algo", "sobre", "trate", "como", "parecida",
                "parecido", "quiero", "buscar", "viajes", "final", "suspenso", "terror", "reir", "reír"
            )
            return words.size >= 3 && words.any { it in intentHints }
        }

        data class SubtitleCueBlock(
            val index: Int,
            val timingLine: String,
            val textLines: List<String>
        )

        fun parseSubtitleBlocks(rawContent: String): List<SubtitleCueBlock> {
            val normalized = rawContent
                .removePrefix("\uFEFF")
                .replace("\r\n", "\n")
                .replace("\r", "\n")

            val chunks = normalized.split(Regex("\n{2,}"))
            val cues = ArrayList<SubtitleCueBlock>()
            var seq = 1

            for (chunk in chunks) {
                val lines = chunk.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
                if (lines.isEmpty()) continue
                if (lines.first().startsWith("WEBVTT", ignoreCase = true) ||
                    lines.first().startsWith("NOTE", ignoreCase = true) ||
                    lines.first().startsWith("STYLE", ignoreCase = true)
                ) {
                    continue
                }
                val arrowIdx = lines.indexOfFirst { it.contains("-->") }
                if (arrowIdx < 0) continue

                val rawTiming = lines[arrowIdx]
                val srtTiming = normalizeTimingToSrt(rawTiming)
                val dialogue = lines.drop(arrowIdx + 1)
                if (dialogue.isEmpty()) continue

                cues.add(
                    SubtitleCueBlock(
                        index = seq++,
                        timingLine = srtTiming,
                        textLines = dialogue
                    )
                )
            }
            return cues
        }

        private fun normalizeTimingToSrt(timingLine: String): String {
            val parts = timingLine.split("-->")
            if (parts.size < 2) return timingLine
            val start = normalizeTimestampToken(parts[0].trim())
            val endRaw = parts[1].trim().substringBefore(' ').trim()
            val end = normalizeTimestampToken(endRaw)
            return "$start --> $end"
        }

        private fun normalizeTimestampToken(token: String): String {
            val commaForm = token.replace('.', ',')
            val colonCount = commaForm.count { it == ':' }
            return if (colonCount == 1) "00:$commaForm" else commaForm
        }

        fun parseCueStartMs(timingLine: String): Long {
            val startToken = timingLine.substringBefore("-->").trim().replace('.', ',')
            val mainAndMillis = startToken.split(',')
            val millis = mainAndMillis.getOrNull(1)?.padEnd(3, '0')?.take(3)?.toLongOrNull() ?: 0L
            val hms = mainAndMillis.firstOrNull().orEmpty().split(':')
            val hours: Long
            val mins: Long
            val secs: Long
            when (hms.size) {
                3 -> {
                    hours = hms[0].trim().toLongOrNull() ?: 0L
                    mins = hms[1].trim().toLongOrNull() ?: 0L
                    secs = hms[2].trim().toLongOrNull() ?: 0L
                }
                2 -> {
                    hours = 0L
                    mins = hms[0].trim().toLongOrNull() ?: 0L
                    secs = hms[1].trim().toLongOrNull() ?: 0L
                }
                else -> {
                    hours = 0L
                    mins = 0L
                    secs = hms.firstOrNull()?.trim()?.toLongOrNull() ?: 0L
                }
            }
            return ((hours * 3600L + mins * 60L + secs) * 1000L) + millis
        }

        /**
         * Splits [cues] into ~25-cue batches and orders them so the batch around [currentPositionMs]
         * is translated FIRST (for near-instant Spanish subtitles on screen), followed by subsequent
         * forward batches and finally any earlier batches.
         */
        fun orderBatchesAroundPlaybackPosition(
            cues: List<SubtitleCueBlock>,
            currentPositionMs: Long,
            batchSize: Int = 25
        ): List<List<SubtitleCueBlock>> {
            if (cues.isEmpty()) return emptyList()
            val safeBatchSize = batchSize.coerceIn(10, 50)
            val allBatches = cues.chunked(safeBatchSize)
            if (allBatches.size <= 1 || currentPositionMs <= 0L) return allBatches

            val activeBatchIdx = allBatches.indexOfFirst { batch ->
                val lastStartMs = parseCueStartMs(batch.last().timingLine)
                lastStartMs + 15_000L >= currentPositionMs
            }.let { idx -> if (idx < 0) allBatches.lastIndex else idx }

            val ordered = ArrayList<List<SubtitleCueBlock>>(allBatches.size)
            for (i in activeBatchIdx until allBatches.size) {
                ordered.add(allBatches[i])
            }
            for (i in 0 until activeBatchIdx) {
                ordered.add(allBatches[i])
            }
            return ordered
        }

        fun clearTranslatedSubtitlesCache(cacheDir: File): Long {
            val subsDir = File(cacheDir, "subs_es")
            if (!subsDir.exists()) return 0L
            var freed = 0L
            runCatching {
                subsDir.listFiles()?.forEach { f ->
                    freed += f.length()
                    f.deleteRecursively()
                }
            }
            return freed
        }

        fun reassembleSrt(cues: List<SubtitleCueBlock>, translatedByIndex: Map<Int, String>): String {
            val sb = StringBuilder()
            for (cue in cues) {
                val text = translatedByIndex[cue.index]?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: cue.textLines.joinToString("\n")
                sb.append(cue.index).append('\n')
                sb.append(cue.timingLine).append('\n')
                sb.append(text).append("\n\n")
            }
            return sb.toString()
        }
    }

    private val unavailableModels: MutableSet<String> = ConcurrentHashMap.newKeySet()

    @Volatile
    private var discoveredFallbackModel: String? = null

    @Volatile
    var lastResolvedChatModel: String = MODEL_GPT_OSS_120B
        private set

    private class GroqApiException(
        val httpCode: Int,
        val errorCode: String,
        override val message: String
    ) : IllegalStateException(message) {
        val isModelIssue: Boolean
            get() {
                val lowerMsg = message.lowercase(Locale.ROOT)
                val lowerCode = errorCode.lowercase(Locale.ROOT)
                if (httpCode == 404) return true
                if (lowerCode.contains("model")) return true
                if (lowerMsg.contains("decommissioned") ||
                    lowerMsg.contains("does not exist") ||
                    lowerMsg.contains("do not have access") ||
                    lowerMsg.contains("don't have access") ||
                    lowerMsg.contains("not have access") ||
                    lowerMsg.contains("model_not_found") ||
                    lowerMsg.contains("model not found")
                ) {
                    return true
                }
                if ((httpCode == 400 || httpCode == 403) && lowerMsg.contains("model")) {
                    return true
                }
                return false
            }

        val isJsonFormatIssue: Boolean
            get() {
                val lowerMsg = message.lowercase(Locale.ROOT)
                return httpCode == 400 && (
                    lowerMsg.contains("response_format") ||
                        lowerMsg.contains("json_object") ||
                        lowerMsg.contains("json_validate_failed") ||
                        lowerMsg.contains("structured")
                    )
            }
    }

    private fun mapFriendlyError(err: Throwable): Throwable {
        return when (err) {
            is GroqApiException -> when (err.httpCode) {
                401, 403 -> IllegalStateException("API Key de Groq inválida o sin permisos (HTTP ${err.httpCode}). Verifica tu clave gsk_... en Ajustes.")
                429 -> IllegalStateException("Límite de velocidad de Groq alcanzado (HTTP 429). Espera unos segundos e inténtalo de nuevo.")
                else -> IllegalStateException("Groq respondió HTTP ${err.httpCode}: ${err.message}")
            }
            is SocketTimeoutException -> IllegalStateException("Tiempo de espera agotado (12s) al conectar con Groq.")
            is UnknownHostException -> IllegalStateException("Sin conexión a Internet para contactar con Groq.")
            is IOException -> IllegalStateException("Error de red al conectar con Groq: ${err.message ?: "conexión interrumpida"}")
            else -> err
        }
    }

    // --- 1. Connection & Latency Test ("Probar conexión") ---

    suspend fun testConnection(apiKey: String, model: String): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                throw IllegalStateException("Ingresa tu API Key de Groq (gsk_...) primero.")
            }
            val startNs = System.nanoTime()
            val reply = executeResilientChat(
                apiKey = cleanKey,
                preferredModel = model.ifBlank { MODEL_GPT_OSS_120B },
                systemPrompt = "Responde únicamente con la palabra OK.",
                userPrompt = "Ping",
                jsonMode = false,
                maxTokens = 256
            )
            if (reply.isBlank()) {
                throw IllegalStateException("Respuesta vacía de Groq")
            }
            ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- 2. Groq Whisper Voice Transcription (`whisper-large-v3-turbo`) ---

    suspend fun transcribeAudioWhisper(apiKey: String, audioFile: File): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                throw IllegalStateException("Configura tu API Key de Groq para usar dictado Whisper.")
            }
            if (!audioFile.exists() || audioFile.length() < 256L) {
                throw IllegalStateException("No se detectó audio suficiente. Habla cerca del micrófono e intenta de nuevo.")
            }

            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",
                    audioFile.name,
                    audioFile.asRequestBody("audio/mp4".toMediaType())
                )
                .addFormDataPart("model", WHISPER_MODEL)
                .addFormDataPart("language", "es")
                .addFormDataPart("response_format", "json")
                .build()

            val request = Request.Builder()
                .url("https://api.groq.com/openai/v1/audio/transcriptions")
                .header("Authorization", "Bearer $cleanKey")
                .post(multipart)
                .build()

            groqClient.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errObj = runCatching { JSONObject(bodyStr).optJSONObject("error") }.getOrNull()
                    val msg = errObj?.optString("message").orEmpty().ifBlank { "HTTP ${resp.code}" }
                    throw GroqApiException(resp.code, errObj?.optString("code").orEmpty(), msg)
                }
                val text = JSONObject(bodyStr).optString("text").trim()
                if (text.isBlank()) {
                    throw IllegalStateException("No se escuchó ninguna frase clara.")
                }
                text
            }
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- 3. Semantic / Conversational Search ("Preguntar a IA" -> `openai/gpt-oss-120b`) ---

    suspend fun semanticSearchTitles(
        apiKey: String,
        model: String,
        userQuery: String
    ): Result<List<AiSemanticTitleSuggestion>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                throw IllegalStateException("Activa tu API Key de Groq en Ajustes para usar Búsqueda Inteligente.")
            }
            val systemPrompt = """
Eres el experto cinéfilo de ZUEKO TV. El usuario describirá qué quiere ver con lenguaje natural.
Devuelve EXCLUSIVAMENTE un objeto JSON válido con hasta 6 películas o series reales que encajen exactamente:
{"results":[{"title":"Título conocido en español o internacional","originalTitle":"Título original exacto en inglés/idioma original","year":"2020","type":"MOVIE","reason":"1 frase breve en español sin spoilers de por qué encaja"}]}
Usa "MOVIE" o "SERIES" en el campo "type".
            """.trimIndent()

            val raw = executeResilientChat(
                apiKey = cleanKey,
                preferredModel = model.ifBlank { MODEL_GPT_OSS_120B },
                systemPrompt = systemPrompt,
                userPrompt = "Búsqueda del usuario: ${userQuery.trim()}",
                jsonMode = true,
                maxTokens = 1400
            )

            val arr = extractJsonObject(raw).optJSONArray("results") ?: JSONArray()
            val out = ArrayList<AiSemanticTitleSuggestion>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                val orig = o.optString("originalTitle").trim()
                if (title.isBlank() && orig.isBlank()) continue
                val typeStr = o.optString("type").uppercase(Locale.ROOT)
                val mType = if (typeStr.contains("SERIE") || typeStr == "TV") MediaType.SERIES else MediaType.MOVIE
                out.add(
                    AiSemanticTitleSuggestion(
                        title = title.ifBlank { orig },
                        originalTitle = orig.ifBlank { title },
                        year = o.optString("year").take(4).trim(),
                        mediaType = mType,
                        reason = o.optString("reason").trim()
                    )
                )
            }
            if (out.isEmpty()) {
                throw IllegalStateException("La IA no encontró títulos claros para esa consulta.")
            }
            out.take(6)
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- 4. Groq-Powered "¿Qué veo hoy?" Personalized Mood Roulette (`openai/gpt-oss-120b`) ---

    suspend fun recommendMoodRoulette(
        apiKey: String,
        model: String,
        mood: GroqMoodChip,
        userTasteTitles: List<String>,
        excludedTitles: Set<String> = emptySet(),
        tasteDnaContext: String = ""
    ): Result<AiSemanticTitleSuggestion> = recommendOrbitalRouletteWithDna(
        apiKey = apiKey,
        model = model,
        filterLabel = mood.label,
        filterPromptHint = mood.promptHint,
        userTasteTitles = userTasteTitles,
        excludedTitles = excludedTitles,
        tasteDnaContext = tasteDnaContext
    )

    suspend fun recommendOrbitalRouletteWithDna(
        apiKey: String,
        model: String,
        filterLabel: String,
        filterPromptHint: String,
        userTasteTitles: List<String>,
        excludedTitles: Set<String> = emptySet(),
        tasteDnaContext: String = ""
    ): Result<AiSemanticTitleSuggestion> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                throw IllegalStateException("Configura tu API Key de Groq en Ajustes.")
            }
            val tasteSummary = userTasteTitles.take(15).joinToString(", ").ifBlank { "Cine variado de alta calificación" }
            val avoidSummary = excludedTitles.take(16).joinToString(", ")

            val systemPrompt = """
Eres el motor "ADN Cinéfilo" y Ruleta Orbital de ZUEKO TV. Elige UNA sola película o serie real sobresaliente aplicando 75% de afinidad al ADN Cinéfilo del usuario y 25% de descubrimiento/joya oculta.
No repitas ningún título del historial completado, abandonado ni de la lista de excluidos.
Devuelve EXCLUSIVAMENTE un objeto JSON válido:
{"title":"Título en español","originalTitle":"Título original exacto para buscar en catálogo","year":"2023","type":"MOVIE","reason":"2 líneas breves en español neutro (sin spoilers) explicando por qué encaja con su ADN Cinéfilo"}
Si el filtro pide "< 95 min", elige sí o sí una película menor a 95 minutos. Si pide "Serie adictiva", elige "SERIES".
            """.trimIndent()

            val userPrompt = buildString {
                append("Filtro de Ruleta Orbital: ").append(filterLabel).append(" — ").append(filterPromptHint).append('\n')
                if (tasteDnaContext.isNotBlank()) {
                    append(tasteDnaContext).append('\n')
                }
                append("Títulos favoritos/recientes: ").append(tasteSummary).append('\n')
                if (avoidSummary.isNotBlank()) {
                    append("NO repetir estos títulos: ").append(avoidSummary)
                }
            }

            val raw = executeResilientChat(
                apiKey = cleanKey,
                preferredModel = model.ifBlank { MODEL_GPT_OSS_120B },
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                jsonMode = true,
                temperature = 0.8,
                maxTokens = 900
            )
            val obj = extractJsonObject(raw)
            val title = obj.optString("title").trim()
            val orig = obj.optString("originalTitle").trim()
            if (title.isBlank() && orig.isBlank()) {
                throw IllegalStateException("No se recibió sugerencia válida")
            }
            val tStr = obj.optString("type").uppercase(Locale.ROOT)
            val mType = if (tStr.contains("SERIE") || tStr == "TV") MediaType.SERIES else MediaType.MOVIE
            AiSemanticTitleSuggestion(
                title = title.ifBlank { orig },
                originalTitle = orig.ifBlank { title },
                year = obj.optString("year").take(4).trim(),
                mediaType = mType,
                reason = obj.optString("reason").trim()
            )
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- 5. Fast English -> Spanish Synopsis Auto-Translation (`openai/gpt-oss-20b`) ---

    suspend fun translateSynopsisToSpanish(
        apiKey: String,
        englishSynopsis: String,
        title: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) throw IllegalStateException("Sin API Key de Groq")
            val systemPrompt = """
Traduce la siguiente sinopsis de cine/TV al español latino natural, fluido y sin spoilers.
Devuelve únicamente la traducción en texto plano, sin comillas ni notas adicionales.
            """.trimIndent()
            val userPrompt = if (title.isNotBlank()) {
                "Título: $title\nSinopsis: ${englishSynopsis.trim()}"
            } else {
                englishSynopsis.trim()
            }
            executeResilientChat(
                apiKey = cleanKey,
                preferredModel = MODEL_GPT_OSS_20B,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                jsonMode = false,
                temperature = 0.25,
                maxTokens = 900
            ).trim().removeSurrounding("\"")
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- 6. "¿De qué trata? (IA)" Spoiler-Free Premise + Tone + 3 Similar Titles ---

    suspend fun explainWhatIsItAbout(
        apiKey: String,
        model: String,
        title: String,
        year: String,
        mediaType: MediaType,
        genres: String,
        synopsis: String
    ): Result<AiWhatIsItAboutInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                throw IllegalStateException("Configura tu API Key de Groq en Ajustes.")
            }
            val kind = if (mediaType == MediaType.SERIES) "serie" else "película"
            val systemPrompt = """
Eres el crítico sin spoilers de ZUEKO TV. Explica de qué trata esta obra en 2 líneas claras y atrapantes en español neutro, indica 3 o 4 etiquetas cortas de tono/ritmo, y sugiere 3 títulos reales muy similares.
Devuelve EXCLUSIVAMENTE un objeto JSON válido:
{"premise":"Resumen atrapante de 2 líneas sin spoilers","toneTags":["Tono 1","Ritmo 2","Estilo 3"],"similar":[{"title":"Título en español","originalTitle":"Título original","year":"2019","type":"MOVIE","reason":"Por qué se parece"}]}
            """.trimIndent()

            val userPrompt = """
Obra: $title ${if (year.isNotBlank()) "($year)" else ""} [$kind]
Géneros: $genres
Sinopsis base: $synopsis
            """.trimIndent()

            val raw = executeResilientChat(
                apiKey = cleanKey,
                preferredModel = model.ifBlank { MODEL_GPT_OSS_120B },
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                jsonMode = true,
                maxTokens = 1200
            )
            val obj = extractJsonObject(raw)
            val premise = obj.optString("premise").trim()
            val tags = ArrayList<String>()
            obj.optJSONArray("toneTags")?.let { tArr ->
                for (i in 0 until tArr.length()) {
                    val tag = tArr.optString(i).trim()
                    if (tag.isNotBlank()) tags.add(tag)
                }
            }
            val sim = ArrayList<AiSemanticTitleSuggestion>()
            obj.optJSONArray("similar")?.let { sArr ->
                for (i in 0 until sArr.length()) {
                    val s = sArr.optJSONObject(i) ?: continue
                    val st = s.optString("title").trim()
                    val so = s.optString("originalTitle").trim()
                    if (st.isBlank() && so.isBlank()) continue
                    val tp = if (s.optString("type").uppercase(Locale.ROOT).contains("SERIE")) MediaType.SERIES else MediaType.MOVIE
                    sim.add(
                        AiSemanticTitleSuggestion(
                            title = st.ifBlank { so },
                            originalTitle = so.ifBlank { st },
                            year = s.optString("year").take(4).trim(),
                            mediaType = tp,
                            reason = s.optString("reason").trim()
                        )
                    )
                }
            }
            AiWhatIsItAboutInfo(
                title = title,
                premise = premise.ifBlank { synopsis.ifBlank { "Una historia imperdible disponible en tu catálogo." } },
                toneTags = tags.take(4),
                similarTitles = sim.take(3)
            )
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- 7. Progressive Live External Subtitle Translator (~25 cues/batch, active playback minute FIRST) ---

    suspend fun translateSubtitleUrlToSpanishFile(
        apiKey: String,
        subtitleUrl: String,
        cacheSubDir: File,
        onBatchProgress: (doneCues: Int, totalCues: Int) -> Unit = { _, _ -> }
    ): Result<File> = translateSubtitleProgressivelyToSpanish(
        apiKey = apiKey,
        subtitleUrl = subtitleUrl,
        cacheSubDir = cacheSubDir,
        currentPositionMs = 0L,
        onFirstWindowReady = {},
        onBatchProgress = onBatchProgress
    )

    suspend fun translateSubtitleProgressivelyToSpanish(
        apiKey: String,
        subtitleUrl: String,
        cacheSubDir: File,
        currentPositionMs: Long = 0L,
        onFirstWindowReady: (File) -> Unit = {},
        onBatchProgress: (doneCues: Int, totalCues: Int) -> Unit = { _, _ -> }
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                throw IllegalStateException("Configura tu API Key de Groq en Ajustes para traducir subtítulos.")
            }
            cacheSubDir.mkdirs()
            val urlHash = MessageDigest.getInstance("SHA-256")
                .digest(subtitleUrl.toByteArray(Charsets.UTF_8))
                .take(8)
                .joinToString("") { "%02x".format(it) }
            val outFile = File(cacheSubDir, "sub_es_$urlHash.srt")
            val doneMarker = File(cacheSubDir, "sub_es_$urlHash.done")

            // Local temp cache hit: seeking, rewinding, or pausing never re-consumes Groq calls
            if (doneMarker.exists() && outFile.exists() && outFile.length() > 64L) {
                onFirstWindowReady(outFile)
                return@runCatching outFile
            }

            val dlReq = Request.Builder()
                .url(subtitleUrl)
                .header("User-Agent", "ZuekoTV/1.2.1")
                .get()
                .build()

            val rawSub = groqClient.newCall(dlReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("No se pudo descargar el subtítulo original (HTTP ${resp.code})")
                }
                resp.body?.string().orEmpty()
            }

            val cues = parseSubtitleBlocks(rawSub)
            if (cues.isEmpty()) {
                throw IllegalStateException("El archivo de subtítulos no tiene formato .srt / .vtt válido.")
            }

            val translatedMap = ConcurrentHashMap<Int, String>(cues.size)
            val orderedBatches = orderBatchesAroundPlaybackPosition(
                cues = cues,
                currentPositionMs = currentPositionMs,
                batchSize = 25
            )
            var processed = 0
            var firstWindowEmitted = false

            val systemPrompt = """
Traduce estos bloques de subtítulos al español latino natural y conciso, respetando saltos de línea breves y etiquetas básicas como <i>.
Devuelve EXCLUSIVAMENTE un objeto JSON válido con la forma:
{"items":[{"i":1,"t":"Texto traducido"}]}
No cambies ni omitas ningún índice numérico "i".
            """.trimIndent()

            for (batch in orderedBatches) {
                val inputArr = JSONArray()
                for (cue in batch) {
                    inputArr.put(
                        JSONObject()
                            .put("i", cue.index)
                            .put("t", cue.textLines.joinToString("\n"))
                    )
                }

                val rawReply = executeResilientChat(
                    apiKey = cleanKey,
                    preferredModel = MODEL_GPT_OSS_20B,
                    systemPrompt = systemPrompt,
                    userPrompt = inputArr.toString(),
                    jsonMode = true,
                    temperature = 0.2,
                    maxTokens = 3200
                )

                val itemsArr = runCatching { extractJsonObject(rawReply).optJSONArray("items") }.getOrNull()
                if (itemsArr != null) {
                    for (k in 0 until itemsArr.length()) {
                        val item = itemsArr.optJSONObject(k) ?: continue
                        val idx = item.optInt("i", -1)
                        val txt = item.optString("t").trim()
                        if (idx > 0 && txt.isNotBlank()) {
                            translatedMap[idx] = txt
                        }
                    }
                }

                processed += batch.size
                // Write progressive SRT snapshot preserving 100% of indices and exact timestamps
                val snapshotSrt = reassembleSrt(cues, translatedMap)
                outFile.writeText(snapshotSrt, Charsets.UTF_8)

                if (!firstWindowEmitted) {
                    firstWindowEmitted = true
                    onFirstWindowReady(outFile)
                }
                onBatchProgress(processed.coerceAtMost(cues.size), cues.size)
            }

            runCatching { doneMarker.writeText("ok", Charsets.UTF_8) }
            outFile
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- 8. Anti-RAM / Anti-Cache Smart Stream Assistant ("⚡ Mejor URL para TV (IA)") ---

    suspend fun pickBestStreamForDevice(
        apiKey: String,
        model: String,
        streams: List<VodAddonStream>,
        deviceRamMb: Long,
        isTvDevice: Boolean,
        bufferProfileLabel: String,
        freeDiskMb: Long = 2048L
    ): Result<AiStreamAdvice> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                throw IllegalStateException("Configura tu API Key de Groq en Ajustes.")
            }
            val playable = streams.take(15)
            if (playable.isEmpty()) {
                throw IllegalStateException("No hay fuentes disponibles para analizar.")
            }

            val streamSummary = playable.mapIndexed { idx, s ->
                val delivery = when {
                    s.requiresExternalApp -> "EXTERNO"
                    s.isYouTube -> "YOUTUBE"
                    s.isDebrid -> "DEBRID_DIRECTO"
                    s.isTorrent -> "TORRENT(seeds=${s.seeders ?: "?"})"
                    else -> "HTTP_HLS_DIRECTO"
                }
                "[$idx] ${s.addonName} | ${s.qualityBadge} | ${s.languageBadge} | $delivery | tam=${s.sizeLabel.ifBlank { "N/A" }} | ${s.title.take(65)}"
            }.joinToString("\n")

            val deviceDesc = "${if (isTvDevice) "Android TV / Google TV" else "Celular/Tablet"} con RAM libre=${deviceRamMb}MB, Disco libre=${freeDiskMb}MB, búfer=$bufferProfileLabel"
            val systemPrompt = """
Eres el motor Anti-RAM y Anti-Caché de ZUEKO TV. Aplica estas reglas estrictas de salud del TV:
1. Prioriza flujos HTTP/HLS directos o Debrid rápidos (ej. NoTorrent, LAT-ADD, Muvibox) porque usan 0 MB de caché P2P en disco y arrancan al instante.
2. Si eliges un Torrent, DESCARTA archivos desproporcionados o Remux (18–60 GB) que saturan la RAM/caché del TV Box; elige el equilibrio óptimo 1080p/4K ligero de 1.2–3.8 GB, altos seeders, códec H.264/HEVC acelerado por hardware e idioma Español Latino / Dual.
Devuelve EXCLUSIVAMENTE un objeto JSON válido:
{"index":0,"explanation":"Resumen de 1 línea corta (ej: 1080p Español Latino · Directo rápido / 180 seeders · Seguro para RAM del TV)"}
            """.trimIndent()

            val raw = executeResilientChat(
                apiKey = cleanKey,
                preferredModel = model.ifBlank { MODEL_GPT_OSS_120B },
                systemPrompt = systemPrompt,
                userPrompt = "Salud TV: $deviceDesc\nFuentes:\n$streamSummary",
                jsonMode = true,
                temperature = 0.15,
                maxTokens = 650
            )
            val obj = extractJsonObject(raw)
            val chosen = obj.optInt("index", 0).coerceIn(0, playable.lastIndex)
            val reason = obj.optString("explanation").trim()
                .ifBlank { "1080p Español Latino · Óptimo y seguro para RAM del TV." }
            AiStreamAdvice(recommendedIndex = chosen, explanation = reason)
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- 8B. Dedicated "✨ ¿Qué ver hoy? (IA)" Daily 5-Pick Engine ---

    suspend fun recommendTodayFivePicks(
        apiKey: String,
        model: String,
        tastePromptContext: String,
        recentHistoryTitles: List<String>,
        timeOfDaySlotEs: String,
        mood: TodayForYouMood,
        vodCandidates: List<VodCatalogCardItem>,
        m3uCandidates: List<MediaItemEntity>
    ): Result<List<TodayForYouPick>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                throw IllegalStateException("Sin API Key de Groq configurada.")
            }

            data class CandidateRef(
                val id: String,
                val line: String,
                val vod: VodCatalogCardItem? = null,
                val m3u: MediaItemEntity? = null
            )

            val pool = ArrayList<CandidateRef>()
            vodCandidates.distinctBy { it.effectiveId }.take(34).forEachIndexed { idx, card ->
                val refId = "V$idx"
                pool.add(
                    CandidateRef(
                        id = refId,
                        line = "$refId | ${card.mediaType.name} | ${card.title} (${card.year.ifBlank { "Reciente" }}) | ★${card.rating.ifBlank { "7.6" }} | ${card.genre.take(36)}",
                        vod = card
                    )
                )
            }
            m3uCandidates.take(12).forEachIndexed { idx, item ->
                val refId = "M$idx"
                val display = item.seriesName.ifBlank { item.cleanTitle.ifBlank { item.title } }
                pool.add(
                    CandidateRef(
                        id = refId,
                        line = "$refId | ${item.mediaType.name}_M3U | $display | ${item.category.take(30)}",
                        m3u = item
                    )
                )
            }

            if (pool.isEmpty()) {
                throw IllegalStateException("Aún no hay catálogos cargados.")
            }

            val byRef = pool.associateBy { it.id }
            val recentText = recentHistoryTitles.take(10).joinToString(", ").ifBlank { "Exploración inicial" }

            val systemPrompt = """
Eres el curador personal "¿Qué ver hoy?" de ZUEKO TV.
Elige EXACTAMENTE 5 títulos del listado de candidatos que mejor encajen HOY cruzando:
- El ADN Cinéfilo del usuario y lo último que vio.
- El momento actual ($timeOfDaySlotEs).
- El ánimo elegido: ${mood.label} (${mood.promptHint}).
Para cada uno escribe en "reasonTodayEs" UNA frase corta, cálida y específica en español explicando por qué encaja hoy (ej. "Ideal para esta noche: suspenso ágil de 98 min muy parecido a lo último que terminaste").
Devuelve EXCLUSIVAMENTE JSON válido:
{"picks":[{"ref":"V0","reasonTodayEs":"..."}]}
            """.trimIndent()

            val userPrompt = """
$tastePromptContext
Últimos títulos vistos: $recentText
Momento actual: $timeOfDaySlotEs | Ánimo: ${mood.label}
Candidatos reales disponibles:
${pool.joinToString("\n") { it.line }}
            """.trimIndent()

            val raw = executeResilientChat(
                apiKey = cleanKey,
                preferredModel = model.ifBlank { MODEL_GPT_OSS_120B },
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                jsonMode = true,
                temperature = 0.5,
                maxTokens = 1200
            )
            val arr = extractJsonObject(raw).optJSONArray("picks") ?: JSONArray()
            val picks = ArrayList<TodayForYouPick>(5)
            val usedRefs = HashSet<String>()

            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val ref = obj.optString("ref").trim()
                if (!usedRefs.add(ref)) continue
                val cand = byRef[ref] ?: continue
                val reason = obj.optString("reasonTodayEs").trim()
                    .ifBlank { "Ideal para $timeOfDaySlotEs según tu ADN Cinéfilo." }

                if (cand.vod != null) {
                    val v = cand.vod
                    picks.add(
                        TodayForYouPick(
                            key = "vod:${v.effectiveId}",
                            title = v.title,
                            year = v.year,
                            rating = v.rating,
                            mediaType = v.mediaType,
                            posterUrl = v.posterUrl,
                            backdropUrl = v.backdropUrl.ifBlank { v.posterUrl },
                            reasonTodayEs = reason,
                            sourceBadge = v.sourceAddonName.ifBlank { "Stremio" },
                            vodCard = v
                        )
                    )
                } else if (cand.m3u != null) {
                    val m = cand.m3u
                    val display = m.seriesName.ifBlank { m.cleanTitle.ifBlank { m.title } }
                    picks.add(
                        TodayForYouPick(
                            key = m.streamKey,
                            title = display,
                            year = m.year,
                            rating = m.rating,
                            mediaType = m.mediaType,
                            posterUrl = m.logoUrl,
                            backdropUrl = m.backdropUrl.ifBlank { m.logoUrl },
                            reasonTodayEs = reason,
                            sourceBadge = "M3U Directo",
                            m3uStreamKey = m.streamKey
                        )
                    )
                }
                if (picks.size >= 5) break
            }

            if (picks.isEmpty()) {
                throw IllegalStateException("Sin coincidencias válidas en respuesta IA.")
            }
            picks
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- 8C. Doctor Zueko AI Plain-Spanish Health Diagnosis ---

    suspend fun diagnoseAppHealthWithGroq(
        apiKey: String,
        model: String,
        technicalReport: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) throw IllegalStateException("Sin API Key de Groq.")
            val systemPrompt = """
Eres "Doctor Zueko AI", el ingeniero de diagnóstico de ZUEKO TV en Android TV y móvil.
Lee el reporte técnico real y responde en español muy simple y directo (máximo 2-3 oraciones cortas, sin markdown pesado) resumiendo el estado de red, addons, listas M3U y RAM/caché del TV, e indicando qué mejora aplicar si hay alguna alerta.
            """.trimIndent()
            executeResilientChat(
                apiKey = cleanKey,
                preferredModel = MODEL_GPT_OSS_20B,
                systemPrompt = systemPrompt,
                userPrompt = technicalReport,
                jsonMode = false,
                temperature = 0.25,
                maxTokens = 450
            ).trim()
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- 9. Technical Error Explainer ("Explicar con IA" -> `openai/gpt-oss-20b`) ---

    suspend fun explainTechnicalError(
        apiKey: String,
        model: String,
        contextTitle: String,
        rawTechnicalError: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                throw IllegalStateException("Configura tu API Key de Groq en Ajustes.")
            }
            val systemPrompt = """
Eres soporte técnico amigable de ZUEKO TV. Explica en español sencillo (máximo 3 oraciones cortas, sin tecnicismos confusos) qué causó este error y qué acción concreta puede hacer el usuario ahora mismo (ej. probar siguiente fuente, revisar URL del add-on, cambiar User-Agent o verificar conexión).
            """.trimIndent()
            val userPrompt = "Contexto: $contextTitle\nError técnico: $rawTechnicalError"
            executeResilientChat(
                apiKey = cleanKey,
                preferredModel = MODEL_GPT_OSS_20B,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                jsonMode = false,
                temperature = 0.3,
                maxTokens = 700
            ).trim()
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- Legacy M3U Catalog Helpers Kept Compatible ---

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
                throw IllegalStateException("Primero agrega una lista M3U / M3U8 en 'Listas'.")
            }

            val byKey = candidates.associateBy { it.streamKey }
            val catalogLines = candidates.joinToString("\n") { item ->
                val title = item.seriesName.ifBlank { item.cleanTitle.ifBlank { item.title } }
                "${item.streamKey} | ${item.mediaType.name} | $title | ${item.category} ${item.genre}".trim()
            }

            val systemPrompt = """
Eres el curador experto de cine y televisión de ZUEKO TV.
REGLA ESTRICTA: Recomienda ÚNICAMENTE títulos presentes en la lista de candidatos proporcionada por el usuario usando su streamKey exacto.
Devuelve EXCLUSIVAMENTE un objeto JSON válido:
{"recommendations":[{"streamKey":"...","reason":"Por qué verlo en 1 frase","synopsisEs":"Sinopsis breve en español sin spoilers"}]}
            """.trimIndent()

            val userContent = """
Preferencia actual: ${moodPrompt.ifBlank { "Sorpréndeme con lo mejor disponible hoy" }}
Catálogo disponible:
$catalogLines
            """.trimIndent()

            val rawReply = executeResilientChat(
                apiKey = apiKey,
                preferredModel = model.ifBlank { MODEL_GPT_OSS_120B },
                systemPrompt = systemPrompt,
                userPrompt = userContent,
                jsonMode = true,
                maxTokens = 1200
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
                throw IllegalStateException("No se pudieron emparejar recomendaciones válidas.")
            }
            validRecs
        }.recoverCatching { throw mapFriendlyError(it) }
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
                preferredModel = MODEL_GPT_OSS_20B,
                systemPrompt = system,
                userPrompt = user,
                jsonMode = false,
                maxTokens = 800
            ).trim()
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- 10. Transverse "Zueko AI" Orbital Assistant (Voice & Text across M3U + Addons) ---

    suspend fun askUniversalZuekoAssistant(
        apiKey: String,
        model: String,
        userPromptText: String,
        m3uContextLines: List<String>
    ): Result<ZuekoAiUniversalReply> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                throw IllegalStateException("Configura tu API Key de Groq en Ajustes para respuestas generativas.")
            }
            val compactM3u = m3uContextLines.take(45).joinToString("\n").ifBlank { "Sin canales M3U cargados aún." }
            val systemPrompt = """
Eres Zueko AI, el asistente espacial inteligente de ZUEKO TV. El usuario puede pedir películas/series de catálogos VOD (ej. "Ponme una película de acción en español latino") o preguntar por sus canales M3U cargados (ej. "¿Qué canales de deportes tengo?").
Tienes un extracto de sus canales/contenidos M3U actuales y también puedes recomendar hasta 5 películas o series reales de catálogo.
Devuelve EXCLUSIVAMENTE un objeto JSON válido:
{
  "answerEs": "Respuesta breve, cálida y directa en español (máximo 2 oraciones)",
  "matchedM3uKeys": ["streamKey1", "streamKey2"],
  "recommendedTitles": [{"title":"Título en español","originalTitle":"Título original","year":"2023","type":"MOVIE","reason":"Motivo breve"}]
}
Usa en "matchedM3uKeys" SOLO claves exactas que aparezcan en el extracto M3U si encajan con la petición.
            """.trimIndent()

            val userMsg = """
Petición del usuario: ${userPromptText.trim()}
Extracto de su lista M3U activa (streamKey | Tipo | Nombre | Categoría):
$compactM3u
            """.trimIndent()

            val raw = executeResilientChat(
                apiKey = cleanKey,
                preferredModel = model.ifBlank { MODEL_GPT_OSS_120B },
                systemPrompt = systemPrompt,
                userPrompt = userMsg,
                jsonMode = true,
                maxTokens = 1400
            )
            val obj = extractJsonObject(raw)
            val answer = obj.optString("answerEs").trim()
                .ifBlank { "Aquí tienes las mejores opciones encontradas en tus listas y complementos." }

            val matchedKeys = ArrayList<String>()
            obj.optJSONArray("matchedM3uKeys")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val k = arr.optString(i).trim()
                    if (k.isNotBlank()) matchedKeys.add(k)
                }
            }

            val recs = ArrayList<AiSemanticTitleSuggestion>()
            obj.optJSONArray("recommendedTitles")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val t = o.optString("title").trim()
                    val orig = o.optString("originalTitle").trim()
                    if (t.isBlank() && orig.isBlank()) continue
                    val tp = if (o.optString("type").uppercase(Locale.ROOT).contains("SERIE")) MediaType.SERIES else MediaType.MOVIE
                    recs.add(
                        AiSemanticTitleSuggestion(
                            title = t.ifBlank { orig },
                            originalTitle = orig.ifBlank { t },
                            year = o.optString("year").take(4).trim(),
                            mediaType = tp,
                            reason = o.optString("reason").trim()
                        )
                    )
                }
            }

            ZuekoAiUniversalReply(
                answerEs = answer,
                matchedM3uKeys = matchedKeys.take(12),
                recommendedTitles = recs.take(6)
            )
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- 11. AI M3U Dirty Channel Name Cleaner & Smart Folder Organizer (`openai/gpt-oss-20b`) ---

    suspend fun cleanAndClassifyIptvBatch(
        apiKey: String,
        items: List<MediaItemEntity>
    ): Result<Map<String, Pair<String, SmartFolderKind>>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank() || items.isEmpty()) return@runCatching emptyMap()

            val arrIn = JSONArray()
            items.take(35).forEach { item ->
                arrIn.put(
                    JSONObject()
                        .put("k", item.streamKey)
                        .put("n", item.title.take(70))
                        .put("g", item.category.take(40))
                )
            }

            val systemPrompt = """
Limpia nombres sucios de canales IPTV (quita prefijos/símbolos como "|ES| HD -", "[VIP]", "FHD", "HEVC", códigos de país) dejando solo el nombre limpio del canal, y clasifícalo en UNA carpeta exacta:
SPORTS, MOVIES_SERIES, KIDS, NEWS, MUSIC, ALL_LISTS.
Devuelve EXCLUSIVAMENTE un objeto JSON válido:
{"items":[{"k":"streamKey","clean":"ESPN 2","folder":"SPORTS"}]}
            """.trimIndent()

            val raw = executeResilientChat(
                apiKey = cleanKey,
                preferredModel = MODEL_GPT_OSS_20B,
                systemPrompt = systemPrompt,
                userPrompt = arrIn.toString(),
                jsonMode = true,
                temperature = 0.15,
                maxTokens = 2400
            )
            val out = HashMap<String, Pair<String, SmartFolderKind>>()
            val resArr = extractJsonObject(raw).optJSONArray("items") ?: JSONArray()
            for (i in 0 until resArr.length()) {
                val o = resArr.optJSONObject(i) ?: continue
                val key = o.optString("k").trim()
                val clean = o.optString("clean").trim()
                val folderStr = o.optString("folder").trim().uppercase(Locale.ROOT)
                if (key.isBlank() || clean.isBlank()) continue
                val folder = runCatching { SmartFolderKind.valueOf(folderStr) }
                    .getOrDefault(SmartFolderKind.ALL_LISTS)
                out[key] = clean to folder
            }
            out
        }.recoverCatching { throw mapFriendlyError(it) }
    }

    // --- Resilient OpenAI-Compatible Groq Chat Client (Auto HTTP 404 -> GET /openai/v1/models Fallback) ---

    private fun executeResilientChat(
        apiKey: String,
        preferredModel: String,
        systemPrompt: String,
        userPrompt: String,
        jsonMode: Boolean,
        temperature: Double = 0.45,
        maxTokens: Int = 1200
    ): String {
        val cleanPreferred = normalizeConfiguredChatModel(preferredModel)

        // 1. Try the requested model first (or cached working fallback if preferred already returned 404)
        val initialModel = if (unavailableModels.contains(cleanPreferred)) {
            discoveredFallbackModel?.takeUnless { unavailableModels.contains(it) } ?: cleanPreferred
        } else {
            cleanPreferred
        }

        var lastError: Throwable? = null
        try {
            val reply = callChatWithJsonFallback(
                apiKey = apiKey,
                model = initialModel,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                jsonMode = jsonMode,
                temperature = temperature,
                maxTokens = maxTokens
            )
            lastResolvedChatModel = initialModel
            return reply
        } catch (e: GroqApiException) {
            lastError = e
            if (!e.isModelIssue) throw e
            unavailableModels.add(initialModel)
        }

        // 2. Model returned HTTP 404 / does not exist / no access -> query GET /openai/v1/models
        //    and retry transparently with the first active chat model available.
        val liveActiveModels = fetchActiveChatModels(apiKey, exclude = unavailableModels)
        val fallbackQueue = LinkedHashSet<String>()
        liveActiveModels.forEach { fallbackQueue.add(it) }
        // Also keep sibling gpt-oss model as a safety net if /models couldn't be listed
        if (!unavailableModels.contains(MODEL_GPT_OSS_120B)) fallbackQueue.add(MODEL_GPT_OSS_120B)
        if (!unavailableModels.contains(MODEL_GPT_OSS_20B)) fallbackQueue.add(MODEL_GPT_OSS_20B)

        for (candidate in fallbackQueue) {
            if (unavailableModels.contains(candidate)) continue
            try {
                val reply = callChatWithJsonFallback(
                    apiKey = apiKey,
                    model = candidate,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    jsonMode = jsonMode,
                    temperature = temperature,
                    maxTokens = maxTokens
                )
                discoveredFallbackModel = candidate
                lastResolvedChatModel = candidate
                return reply
            } catch (e: GroqApiException) {
                lastError = e
                if (!e.isModelIssue) throw e
                unavailableModels.add(candidate)
            }
        }

        throw (lastError ?: IllegalStateException("No se encontró ningún modelo de chat activo disponible en Groq."))
    }

    private fun callChatWithJsonFallback(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        jsonMode: Boolean,
        temperature: Double,
        maxTokens: Int
    ): String {
        return try {
            callChatCompletions(apiKey, model, systemPrompt, userPrompt, jsonMode, temperature, maxTokens)
        } catch (e: GroqApiException) {
            if (jsonMode && e.isJsonFormatIssue) {
                callChatCompletions(apiKey, model, systemPrompt, userPrompt, jsonMode = false, temperature = temperature, maxTokens = maxTokens)
            } else {
                throw e
            }
        }
    }

    private fun fetchActiveChatModels(apiKey: String, exclude: Set<String>): List<String> {
        val req = Request.Builder()
            .url("https://api.groq.com/openai/v1/models")
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .get()
            .build()

        return runCatching {
            groqClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                selectActiveChatModels(body, exclude = exclude)
            }
        }.getOrDefault(emptyList())
    }

    private fun callChatCompletions(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        jsonMode: Boolean,
        temperature: Double,
        maxTokens: Int
    ): String {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt))
            .put(JSONObject().put("role", "user").put("content", userPrompt))

        val payload = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", temperature)
            .put("max_tokens", maxTokens)

        if (jsonMode) {
            payload.put("response_format", JSONObject().put("type", "json_object"))
        }

        val request = Request.Builder()
            .url("https://api.groq.com/openai/v1/chat/completions")
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        groqClient.newCall(request).execute().use { resp ->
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
