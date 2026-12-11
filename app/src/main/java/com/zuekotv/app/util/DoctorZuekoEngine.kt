package com.zuekotv.app.util

import android.content.Context
import com.zuekotv.app.data.ai.GroqAiService
import com.zuekotv.app.data.local.MediaItemEntity
import com.zuekotv.app.data.local.PlaylistSourceEntity
import com.zuekotv.app.data.local.VodAddonEntity
import com.zuekotv.app.data.model.DoctorActionFix
import com.zuekotv.app.data.model.DoctorActionKind
import com.zuekotv.app.data.model.DoctorHealthLevel
import com.zuekotv.app.data.model.DoctorZuekoReport
import com.zuekotv.app.data.model.SourceType
import com.zuekotv.app.data.prefs.AppSettingsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * "🩺 Diagnóstico Inteligente IA" ("Doctor Zueko AI"):
 * Executes real parallel telemetry checks on `Dispatchers.IO`:
 * 1. Latency and HTTP status of every active Stremio addon (`manifest.json`).
 * 2. Validity and active channel count of enabled M3U playlists.
 * 3. Groq API connectivity & active chat model resolution (`/openai/v1/models`).
 * 4. Real network latency probe.
 * 5. Available TV RAM (`ActivityManager.MemoryInfo`), free internal storage (`StatFs`),
 *    and current cache consumption (Torrents + Coil images + translated subtitles).
 * Produces a Green / Yellow / Red diagnosis in plain Spanish with 1-tap actionable fixes.
 */
object DoctorZuekoEngine {

    data class AddonPingCheck(
        val addonId: Long,
        val name: String,
        val isHealthy: Boolean,
        val latencyMs: Long,
        val httpCode: Int
    )

    suspend fun runFullDiagnostics(
        context: Context,
        httpClient: OkHttpClient,
        groqAiService: GroqAiService,
        settings: AppSettingsState,
        addons: List<VodAddonEntity>,
        m3uSources: List<PlaylistSourceEntity>,
        activeMediaItems: List<MediaItemEntity>
    ): DoctorZuekoReport = withContext(Dispatchers.IO) {
        val fastClient = httpClient.newBuilder()
            .connectTimeout(3500, TimeUnit.MILLISECONDS)
            .readTimeout(3500, TimeUnit.MILLISECONDS)
            .callTimeout(4000, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .build()

        val health = BestUrlSelectorEngine.readDeviceHealthTelemetry(context)
        val subsCacheMb = computeDirectoryBytes(File(context.cacheDir, "subs_es")) / (1024L * 1024L)
        val totalCacheMb = health.torrentCacheMb + health.imageCacheMb + subsCacheMb

        val enabledAddons = addons.filter { it.isEnabled }
        val activeM3u = m3uSources.filter { it.isEnabled }

        coroutineScope {
            // 1. Parallel Stremio Addon `manifest.json` checks
            val addonDeferreds = enabledAddons.map { addon ->
                async(Dispatchers.IO) {
                    val url = addon.manifestUrl.trim()
                    val start = System.currentTimeMillis()
                    val probe = withTimeoutOrNull(4000L) {
                        runCatching {
                            fastClient.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                                val body = resp.body?.string().orEmpty()
                                val ok = resp.isSuccessful && body.contains("\"id\"")
                                Triple(ok, (System.currentTimeMillis() - start).coerceAtLeast(1L), resp.code)
                            }
                        }.getOrNull()
                    }
                    AddonPingCheck(
                        addonId = addon.id,
                        name = addon.name,
                        isHealthy = probe?.first == true,
                        latencyMs = probe?.second ?: 4000L,
                        httpCode = probe?.third ?: -1
                    )
                }
            }

            // 2. Parallel M3U URL validity checks
            val m3uUrlDeferreds = activeM3u.filter { it.type == SourceType.M3U_URL && it.url.startsWith("http", true) }
                .take(5)
                .map { src ->
                    async(Dispatchers.IO) {
                        val probe = BestUrlSelectorEngine.probeHttpStream(fastClient, src.url)
                        src.name to probe.isHealthy
                    }
                }

            // 3. Real Network Latency Probe
            val netDeferred = async(Dispatchers.IO) {
                val t0 = System.currentTimeMillis()
                val ok = withTimeoutOrNull(3500L) {
                    runCatching {
                        fastClient.newCall(
                            Request.Builder().url("https://v3-cinemeta.strem.io/manifest.json").get().build()
                        ).execute().use { it.isSuccessful }
                    }.getOrDefault(false)
                } == true
                if (ok) (System.currentTimeMillis() - t0).coerceAtLeast(1L) else -1L
            }

            // 4. Groq API & Active Model Verification
            val groqDeferred = async(Dispatchers.IO) {
                if (!settings.isGroqReady) {
                    Triple(false, "Sin API Key configurada (modo local activo)", settings.groqModel)
                } else {
                    val ping = groqAiService.testConnection(settings.groqApiKey, settings.groqModel)
                    ping.fold(
                        onSuccess = { ms ->
                            val resolved = groqAiService.lastResolvedChatModel
                            Triple(true, "Conectado (${ms} ms)", resolved)
                        },
                        onFailure = { err ->
                            Triple(false, "Error: ${err.message?.take(60) ?: "Verifica API Key"}", settings.groqModel)
                        }
                    )
                }
            }

            val addonChecks = addonDeferreds.awaitAll()
            val m3uUrlChecks = m3uUrlDeferreds.awaitAll()
            val netLatencyMs = netDeferred.await()
            val (groqOk, groqStatus, resolvedModel) = groqDeferred.await()

            buildReportAndAskAi(
                settings = settings,
                health = health,
                totalCacheMb = totalCacheMb,
                addonChecks = addonChecks,
                activeM3uCount = activeM3u.size,
                brokenM3uNames = m3uUrlChecks.filter { !it.second }.map { it.first },
                totalChannels = activeMediaItems.size,
                netLatencyMs = netLatencyMs,
                groqOk = groqOk,
                groqStatusEs = groqStatus,
                resolvedGroqModel = resolvedModel,
                groqAiService = groqAiService
            )
        }
    }

    fun evaluateRulesLocally(
        turboTvEnabled: Boolean,
        isTvOrLowRam: Boolean,
        availRamMb: Long,
        totalRamMb: Long,
        freeDiskMb: Long,
        totalCacheMb: Long,
        addonChecks: List<AddonPingCheck>,
        activeM3uCount: Int,
        brokenM3uNames: List<String>,
        totalChannels: Int,
        netLatencyMs: Long,
        groqConfigured: Boolean,
        groqOk: Boolean,
        configuredGroqModel: String,
        resolvedGroqModel: String
    ): Pair<DoctorHealthLevel, List<DoctorActionFix>> {
        val fixes = ArrayList<DoctorActionFix>()
        var severity = 0 // 0=GREEN, 1=YELLOW, 2=RED

        val deadAddons = addonChecks.filter { !it.isHealthy }
        if (deadAddons.isNotEmpty()) {
            severity = maxOf(severity, if (deadAddons.size == addonChecks.size && addonChecks.isNotEmpty()) 2 else 1)
            val names = deadAddons.take(2).joinToString(", ") { it.name }
            fixes.add(
                DoctorActionFix(
                    kind = DoctorActionKind.DISABLE_DEAD_ADDONS,
                    buttonLabel = "Desactivar addon caído (${deadAddons.size})",
                    descriptionEs = "Desactiva $names para evitar esperas de 4s al abrir películas.",
                    targetAddonIds = deadAddons.map { it.addonId }
                )
            )
        }

        if (totalCacheMb >= 65L || freeDiskMb < 800L || availRamMb < 420L) {
            severity = maxOf(severity, if (freeDiskMb < 450L || availRamMb < 280L) 2 else 1)
            fixes.add(
                DoctorActionFix(
                    kind = DoctorActionKind.CLEAR_CACHE_AND_RAM,
                    buttonLabel = "Limpiar caché y liberar RAM (${totalCacheMb} MB)",
                    descriptionEs = "Vacía temporales de torrents, subtítulos e imágenes en memoria al instante."
                )
            )
        }

        if (groqConfigured && (!groqOk || !resolvedGroqModel.equals(configuredGroqModel, ignoreCase = true))) {
            severity = maxOf(severity, 1)
            fixes.add(
                DoctorActionFix(
                    kind = DoctorActionKind.RECOVER_GROQ_MODEL,
                    buttonLabel = "Cambiar a modelo Groq activo",
                    descriptionEs = "Sincroniza automáticamente el primer modelo activo en /openai/v1/models."
                )
            )
        }

        if (isTvOrLowRam && !turboTvEnabled) {
            severity = maxOf(severity, 1)
            fixes.add(
                DoctorActionFix(
                    kind = DoctorActionKind.ENABLE_TURBO_TV,
                    buttonLabel = "Activar Modo Turbo TV",
                    descriptionEs = "Limita búfer a 24 MB, desactiva efectos pesados y asegura 60 FPS en tu TV."
                )
            )
        }

        if (netLatencyMs < 0L || brokenM3uNames.isNotEmpty()) {
            severity = maxOf(severity, if (netLatencyMs < 0L) 2 else 1)
        }

        val level = when (severity) {
            0 -> DoctorHealthLevel.GREEN
            1 -> DoctorHealthLevel.YELLOW
            else -> DoctorHealthLevel.RED
        }
        return level to fixes
    }

    private suspend fun buildReportAndAskAi(
        settings: AppSettingsState,
        health: com.zuekotv.app.data.model.DeviceHealthTelemetry,
        totalCacheMb: Long,
        addonChecks: List<AddonPingCheck>,
        activeM3uCount: Int,
        brokenM3uNames: List<String>,
        totalChannels: Int,
        netLatencyMs: Long,
        groqOk: Boolean,
        groqStatusEs: String,
        resolvedGroqModel: String,
        groqAiService: GroqAiService
    ): DoctorZuekoReport {
        val (level, fixes) = evaluateRulesLocally(
            turboTvEnabled = settings.turboTvModeEnabled,
            isTvOrLowRam = health.isTvOrLowRam,
            availRamMb = health.availRamMb,
            totalRamMb = health.totalRamMb,
            freeDiskMb = health.freeDiskMb,
            totalCacheMb = totalCacheMb,
            addonChecks = addonChecks,
            activeM3uCount = activeM3uCount,
            brokenM3uNames = brokenM3uNames,
            totalChannels = totalChannels,
            netLatencyMs = netLatencyMs,
            groqConfigured = settings.isGroqReady,
            groqOk = groqOk,
            configuredGroqModel = settings.groqModel,
            resolvedGroqModel = resolvedGroqModel
        )

        val healthyAddons = addonChecks.count { it.isHealthy }
        val avgAddonMs = addonChecks.filter { it.isHealthy }.map { it.latencyMs }.average().let {
            if (it.isNaN()) 0L else it.toLong()
        }

        val headline = when (level) {
            DoctorHealthLevel.GREEN -> "Estado Óptimo: TV rápida, RAM protegida y fuentes listas"
            DoctorHealthLevel.YELLOW -> "Estado Estable con mejoras rápidas disponibles en 1 toque"
            DoctorHealthLevel.RED -> "Atención: Se detectaron fuentes lentas o memoria ajustada"
        }

        val fallbackSummary = buildString {
            append("Red: ${if (netLatencyMs > 0) "${netLatencyMs} ms" else "Sin respuesta"}. ")
            append("Addons Stremio: $healthyAddons/${addonChecks.size} activos")
            if (avgAddonMs > 0) append(" (${avgAddonMs} ms prom.)")
            append(". Listas M3U: $activeM3uCount activas ($totalChannels canales). ")
            append("RAM libre: ${health.availRamMb}/${health.totalRamMb} MB · Espacio libre: ${health.freeDiskMb} MB · Caché: ${totalCacheMb} MB.")
            if (brokenM3uNames.isNotEmpty()) {
                append(" Revisa lista M3U: ${brokenM3uNames.joinToString(", ")}.")
            }
        }

        val aiDiagnosis = if (settings.isGroqReady && groqOk) {
            val techPayload = """
Nivel=${level.name} | Red=${netLatencyMs}ms | RAM=${health.availRamMb}/${health.totalRamMb}MB | DiscoLibre=${health.freeDiskMb}MB | CacheActual=${totalCacheMb}MB | TurboTV=${settings.turboTvModeEnabled}
Addons=${addonChecks.joinToString("; ") { "${it.name}:${if (it.isHealthy) "OK(${it.latencyMs}ms)" else "CAIDO(HTTP ${it.httpCode})"}" }.ifBlank { "Ninguno instalado" }}
M3U=${activeM3uCount} listas ($totalChannels canales), caídas=${brokenM3uNames.joinToString().ifBlank { "0" }}
Groq=${groqStatusEs} (modelo=$resolvedGroqModel)
            """.trimIndent()
            groqAiService.diagnoseAppHealthWithGroq(
                apiKey = settings.groqApiKey,
                model = resolvedGroqModel,
                technicalReport = techPayload
            ).getOrDefault(fallbackSummary)
        } else {
            fallbackSummary
        }

        return DoctorZuekoReport(
            level = level,
            headlineEs = headline,
            aiDiagnosisEs = aiDiagnosis,
            addonsChecked = addonChecks.size,
            addonsHealthy = healthyAddons,
            avgAddonLatencyMs = avgAddonMs,
            m3uListsActive = activeM3uCount,
            m3uChannelsTotal = totalChannels,
            groqStatusEs = groqStatusEs,
            activeGroqModel = resolvedGroqModel,
            networkLatencyMs = netLatencyMs,
            availRamMb = health.availRamMb,
            totalRamMb = health.totalRamMb,
            freeDiskMb = health.freeDiskMb,
            cacheUsedMb = totalCacheMb,
            actions = fixes
        )
    }

    private fun computeDirectoryBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var sum = 0L
        runCatching {
            dir.walkTopDown().forEach { f ->
                if (f.isFile) sum += f.length()
            }
        }
        return sum
    }
}
