package com.zuekotv.app.data.qrserver

import android.util.Base64
import com.zuekotv.app.data.model.UserAgentPreset
import com.zuekotv.app.util.QrCodeGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder

class QrMagicServer(
    private val onAddM3uUrl: suspend (name: String, url: String, epgUrl: String, ua: UserAgentPreset) -> Result<Int>,
    private val onAddM3uContent: suspend (name: String, content: String, ua: UserAgentPreset) -> Result<Int>,
    private val onAddOrUpdateVodAddonUrl: suspend (manifestUrl: String, replaceAddonId: Long?) -> Result<String>,
    private val onSetGroqApiKey: suspend (apiKey: String) -> Result<String>,
    private val onUploadWallpaperBytes: suspend (bytes: ByteArray) -> Result<String>,
    private val onExportBackupJson: suspend (includeGroqKey: Boolean) -> Result<String>,
    private val onImportBackupJson: suspend (rawJson: String) -> Result<String>,
    private val onUploadGalleryBackgroundBytes: suspend (bytes: ByteArray) -> Result<String> = onUploadWallpaperBytes,
    private val onSendRemoteSearch: suspend (query: String) -> Result<String> = { Result.success("Búsqueda enviada al TV") },
    /** v1.3.0: "📱 Control Remoto Zueko" — D-pad / OK / Atrás / Inicio / text / TV Colombia / Zueko AI commands. */
    private val onRemoteCommand: suspend (cmd: String, arg: String) -> Result<String> = { _, _ -> Result.success("OK") },
    /** v1.3.1: Automatic crash log (`filesDir/last_crash.txt`) surfaced in Puente QR for immediate diagnostics. */
    private val onReadLastCrash: suspend () -> String = { "" },
    private val onClearLastCrash: suspend () -> Result<String> = { Result.success("Limpio") },
    private val onAddExternalPremiumM3uUrl: suspend (url: String) -> Result<String> = { Result.success("URL vinculada") }
) {
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var activePort: Int = 0
        private set

    val serverUrl: String
        get() {
            val ip = QrCodeGenerator.findLocalLanIp()
            return if (activePort > 0) "http://$ip:$activePort" else ""
        }

    fun buildAddonConfigureBridgeUrl(addonId: Long, addonName: String, configureUrl: String): String {
        val base = start()
        if (base.isBlank()) return configureUrl
        val encName = runCatching { URLEncoder.encode(addonName, "UTF-8") }.getOrElse { addonName }
        val encUrl = runCatching { URLEncoder.encode(configureUrl, "UTF-8") }.getOrElse { configureUrl }
        return "$base/addon-config?id=$addonId&name=$encName&url=$encUrl"
    }

    fun start(): String {
        if (serverSocket != null && serverSocket?.isClosed == false) {
            return serverUrl
        }
        val socket = bindAvailablePort()
        serverSocket = socket
        activePort = socket.localPort

        acceptJob = scope.launch {
            while (isActive && !socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                launch { handleClient(client) }
            }
        }
        return serverUrl
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        activePort = 0
    }

    private fun bindAvailablePort(): ServerSocket {
        for (port in listOf(8765, 8766, 8767, 8780, 0)) {
            val bound = runCatching { ServerSocket(port) }.getOrNull()
            if (bound != null) return bound
        }
        return ServerSocket(0)
    }

    private suspend fun handleClient(socket: Socket) {
        socket.use { s ->
            s.soTimeout = 20_000
            val input = BufferedInputStream(s.getInputStream())
            val output = s.getOutputStream()

            val headerBytes = ByteArrayOutputStream()
            var prev3 = 0
            var prev2 = 0
            var prev1 = 0
            while (true) {
                val b = input.read()
                if (b == -1) break
                headerBytes.write(b)
                if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) {
                    break
                }
                if (headerBytes.size() > 32_768) break
                prev3 = prev2
                prev2 = prev1
                prev1 = b
            }

            val headerStr = headerBytes.toString("UTF-8")
            val lines = headerStr.split("\r\n")
            val requestLine = lines.firstOrNull().orEmpty()
            val parts = requestLine.split(" ")
            val method = parts.getOrNull(0)?.uppercase().orEmpty()
            val rawTarget = parts.getOrNull(1).orEmpty()
            val path = rawTarget.substringBefore('?')
            val queryParams = parseQueryParams(rawTarget.substringAfter('?', ""))

            var contentLength = 0
            for (line in lines.drop(1)) {
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                }
            }

            if (contentLength > MAX_UPLOAD_BYTES) {
                writeJson(output, 413, false, "La imagen o archivo supera el límite máximo de 25 MB")
                return
            }

            val safeLen = contentLength.coerceIn(0, MAX_UPLOAD_BYTES)
            val bodyBytes = ByteArray(safeLen)
            var readTotal = 0
            while (readTotal < safeLen) {
                val n = input.read(bodyBytes, readTotal, safeLen - readTotal)
                if (n <= 0) break
                readTotal += n
            }
            val bodyString = if (path == "/api/wallpaper-raw") {
                ""
            } else {
                String(bodyBytes, 0, readTotal, Charsets.UTF_8)
            }

            when {
                method == "GET" && (path == "/" || path == "/index.html") -> {
                    writeResponse(output, 200, "text/html; charset=utf-8", PORTAL_HTML)
                }

                method == "GET" && path == "/addon-config" -> {
                    val addonId = queryParams["id"]?.toLongOrNull() ?: 0L
                    val addonName = queryParams["name"].orEmpty().ifBlank { "Add-on VOD" }
                    val cfgUrl = queryParams["url"].orEmpty()
                    writeResponse(
                        output = output,
                        status = 200,
                        contentType = "text/html; charset=utf-8",
                        body = buildAddonConfigureBridgeHtml(addonId, addonName, cfgUrl)
                    )
                }

                method == "GET" && (path == "/api/backup/export" || path == "/zueko-backup.json") -> {
                    val includeKey = queryParams["includeGroqKey"] == "1" || queryParams["includeGroqKey"] == "true"
                    val res = onExportBackupJson(includeKey)
                    res.fold(
                        onSuccess = { jsonText ->
                            writeResponse(
                                output = output,
                                status = 200,
                                contentType = "application/json; charset=utf-8",
                                body = jsonText,
                                extraHeader = "Content-Disposition: attachment; filename=\"zueko-backup.json\"\r\n"
                            )
                        },
                        onFailure = { err ->
                            writeJson(output, 500, false, err.message ?: "Error exportando respaldo")
                        }
                    )
                }

                method == "POST" && path == "/api/backup/import" -> {
                    val json = runCatching { JSONObject(bodyString) }.getOrDefault(JSONObject())
                    val rawBackup = json.optString("backupJson").trim()
                    if (rawBackup.isBlank()) {
                        writeJson(output, 400, false, "Selecciona un archivo .json de configuración válido")
                        return
                    }
                    val res = onImportBackupJson(rawBackup)
                    res.fold(
                        onSuccess = { msg -> writeJson(output, 200, true, msg) },
                        onFailure = { err -> writeJson(output, 500, false, err.message ?: "Archivo .json inválido") }
                    )
                }

                method == "POST" && path == "/api/m3u" -> {
                    val json = runCatching { JSONObject(bodyString) }.getOrDefault(JSONObject())
                    val name = json.optString("name", "Lista desde Celular").ifBlank { "Lista desde Celular" }
                    val url = json.optString("url").trim()
                    val epg = json.optString("epgUrl").trim()
                    val ua = runCatching { UserAgentPreset.valueOf(json.optString("ua", "DEFAULT")) }
                        .getOrDefault(UserAgentPreset.DEFAULT)

                    if (url.isBlank()) {
                        writeJson(output, 400, false, "Ingresa una URL M3U / M3U8 válida")
                        return
                    }
                    val res = onAddM3uUrl(name, url, epg, ua)
                    res.fold(
                        onSuccess = { count -> writeJson(output, 200, true, "¡Lista \"$name\" cargada ($count elementos)!") },
                        onFailure = { err -> writeJson(output, 500, false, err.message ?: "Error al procesar M3U") }
                    )
                }

                method == "POST" && path == "/api/m3u-file" -> {
                    val json = runCatching { JSONObject(bodyString) }.getOrDefault(JSONObject())
                    val name = json.optString("name", "Archivo M3U Celular").ifBlank { "Archivo M3U Celular" }
                    val content = json.optString("content")
                    val ua = runCatching { UserAgentPreset.valueOf(json.optString("ua", "DEFAULT")) }
                        .getOrDefault(UserAgentPreset.DEFAULT)

                    if (content.isBlank()) {
                        writeJson(output, 400, false, "El archivo M3U está vacío")
                        return
                    }
                    val res = onAddM3uContent(name, content, ua)
                    res.fold(
                        onSuccess = { count -> writeJson(output, 200, true, "¡Archivo \"$name\" importado ($count elementos)!") },
                        onFailure = { err -> writeJson(output, 500, false, err.message ?: "Error al importar M3U") }
                    )
                }

                method == "POST" && path == "/api/addon" -> {
                    val json = runCatching { JSONObject(bodyString) }.getOrDefault(JSONObject())
                    val manifestUrl = json.optString("manifestUrl").trim()
                    val replaceAddonId = json.optLong("replaceAddonId", 0L).takeIf { it > 0L }
                    if (manifestUrl.isBlank()) {
                        writeJson(output, 400, false, "Pega una URL stremio:// o manifest.json válida")
                        return
                    }
                    val res = onAddOrUpdateVodAddonUrl(manifestUrl, replaceAddonId)
                    res.fold(
                        onSuccess = { addonName ->
                            val actionWord = if (replaceAddonId != null) "actualizado" else "instalado"
                            writeJson(output, 200, true, "¡Add-on \"$addonName\" $actionWord en ZUEKO TV!")
                        },
                        onFailure = { err ->
                            writeJson(output, 500, false, err.message ?: "Error validando manifest.json")
                        }
                    )
                }

                method == "POST" && path == "/api/groq-key" -> {
                    val json = runCatching { JSONObject(bodyString) }.getOrDefault(JSONObject())
                    val key = json.optString("apiKey").trim()
                    if (key.isBlank()) {
                        writeJson(output, 400, false, "Pega tu API Key de Groq (gsk_...)")
                        return
                    }
                    val res = onSetGroqApiKey(key)
                    res.fold(
                        onSuccess = { msg -> writeJson(output, 200, true, msg) },
                        onFailure = { err -> writeJson(output, 500, false, err.message ?: "Error guardando API Key") }
                    )
                }

                method == "POST" && (path == "/api/wallpaper" || path == "/api/wallpaper-gallery") -> {
                    val json = runCatching { JSONObject(bodyString) }.getOrDefault(JSONObject())
                    val base64Data = json.optString("imageBase64").substringAfter("base64,", json.optString("imageBase64"))
                    if (base64Data.isBlank()) {
                        writeJson(output, 400, false, "Selecciona una imagen válida")
                        return
                    }
                    val decoded = runCatching { Base64.decode(base64Data, Base64.DEFAULT) }.getOrNull()
                    if (decoded == null || decoded.isEmpty()) {
                        writeJson(output, 400, false, "No se pudo decodificar la imagen")
                        return
                    }
                    val res = if (path == "/api/wallpaper-gallery") {
                        onUploadGalleryBackgroundBytes(decoded)
                    } else {
                        onUploadWallpaperBytes(decoded)
                    }
                    res.fold(
                        onSuccess = { writeJson(output, 200, true, "¡Foto 4K guardada en el TV!") },
                        onFailure = { err -> writeJson(output, 500, false, err.message ?: "Error guardando fondo") }
                    )
                }

                method == "POST" && path == "/api/wallpaper-raw" -> {
                    if (readTotal <= 0) {
                        writeJson(output, 400, false, "Selecciona una imagen válida (máx. 25 MB)")
                        return
                    }
                    val rawBytes = if (readTotal == bodyBytes.size) bodyBytes else bodyBytes.copyOf(readTotal)
                    val mode = queryParams["mode"].orEmpty()
                    val res = if (mode == "gallery") {
                        onUploadGalleryBackgroundBytes(rawBytes)
                    } else {
                        onUploadWallpaperBytes(rawBytes)
                    }
                    res.fold(
                        onSuccess = { writeJson(output, 200, true, "¡Foto original (EXIF + hasta 4K) aplicada en ZUEKO TV!") },
                        onFailure = { err -> writeJson(output, 500, false, err.message ?: "Error procesando foto 4K") }
                    )
                }

                method == "POST" && path == "/api/search" -> {
                    val json = runCatching { JSONObject(bodyString) }.getOrDefault(JSONObject())
                    val q = json.optString("query").trim()
                    if (q.isBlank()) {
                        writeJson(output, 400, false, "Escribe qué deseas buscar en el TV")
                        return
                    }
                    val res = onSendRemoteSearch(q)
                    res.fold(
                        onSuccess = { msg -> writeJson(output, 200, true, msg) },
                        onFailure = { err -> writeJson(output, 500, false, err.message ?: "Error enviando búsqueda") }
                    )
                }

                method == "POST" && path == "/api/remote" -> {
                    val json = runCatching { JSONObject(bodyString) }.getOrDefault(JSONObject())
                    val cmd = json.optString("cmd").trim()
                    if (cmd.isBlank() || cmd.length > 24) {
                        writeJson(output, 400, false, "Comando vacío")
                        return
                    }
                    val res = onRemoteCommand(cmd, json.optString("text").take(160))
                    res.fold(
                        onSuccess = { msg -> writeJson(output, 200, true, msg) },
                        onFailure = { err -> writeJson(output, 400, false, err.message ?: "Comando no soportado") }
                    )
                }

                method == "GET" && path == "/api/crash-log" -> {
                    val logText = runCatching { onReadLastCrash() }.getOrDefault("")
                    val payload = JSONObject()
                        .put("ok", true)
                        .put("hasCrash", logText.isNotBlank())
                        .put("log", logText)
                        .toString()
                    writeResponse(output, 200, "application/json; charset=utf-8", payload)
                }

                method == "POST" && path == "/api/crash-log/clear" -> {
                    val res = runCatching { onClearLastCrash() }.getOrElse { Result.failure(it) }
                    res.fold(
                        onSuccess = { msg -> writeJson(output, 200, true, msg) },
                        onFailure = { err -> writeJson(output, 500, false, err.message ?: "Error limpiando reporte") }
                    )
                }

                method == "POST" && path == "/api/premium-m3u" -> {
                    val json = runCatching { JSONObject(bodyString) }.getOrDefault(JSONObject())
                    val url = json.optString("url").trim()
                    if (!url.startsWith("http", ignoreCase = true)) {
                        writeJson(output, 400, false, "Ingresa una URL http:// o https:// válida")
                        return
                    }
                    val res = runCatching { onAddExternalPremiumM3uUrl(url) }.getOrElse { Result.failure(it) }
                    res.fold(
                        onSuccess = { msg -> writeJson(output, 200, true, msg) },
                        onFailure = { err -> writeJson(output, 500, false, err.message ?: "Error vinculando URL") }
                    )
                }

                else -> {
                    writeJson(output, 404, false, "Ruta no encontrada")
                }
            }
        }
    }

    private fun parseQueryParams(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) return emptyMap()
        val out = HashMap<String, String>()
        for (pair in rawQuery.split('&')) {
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val k = runCatching { URLDecoder.decode(pair.substring(0, idx), "UTF-8") }.getOrElse { pair.substring(0, idx) }
                val v = runCatching { URLDecoder.decode(pair.substring(idx + 1), "UTF-8") }.getOrElse { pair.substring(idx + 1) }
                out[k] = v
            }
        }
        return out
    }

    private fun writeJson(output: OutputStream, status: Int, ok: Boolean, message: String) {
        val payload = JSONObject()
            .put("ok", ok)
            .put("message", message)
            .toString()
        writeResponse(output, status, "application/json; charset=utf-8", payload)
    }

    private fun writeResponse(
        output: OutputStream,
        status: Int,
        contentType: String,
        body: String,
        extraHeader: String = ""
    ) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val statusText = if (status == 200) "OK" else "ERR"
        val headers = buildString {
            append("HTTP/1.1 $status $statusText\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            if (extraHeader.isNotBlank()) append(extraHeader)
            append("Connection: close\r\n")
            append("Access-Control-Allow-Origin: *\r\n\r\n")
        }
        output.write(headers.toByteArray(Charsets.UTF_8))
        output.write(bytes)
        output.flush()
    }

    companion object {
        const val MAX_UPLOAD_BYTES = 25 * 1024 * 1024

        private fun escapeHtml(s: String): String = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

        private fun buildAddonConfigureBridgeHtml(addonId: Long, addonName: String, configureUrl: String): String {
            val safeName = escapeHtml(addonName)
            val safeUrl = escapeHtml(configureUrl)
            return """
<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>Configurar $safeName — ZUEKO TV</title>
<style>
  :root { color-scheme: dark; }
  * { box-sizing: border-box; font-family: system-ui, -apple-system, sans-serif; }
  body { margin: 0; padding: 20px; background: radial-gradient(circle at top right, #1e1b4b, #050816 65%); color: #f8fafc; min-height: 100vh; }
  .wrap { max-width: 500px; margin: 0 auto; }
  .card { background: rgba(30, 41, 59, 0.62); border: 1px solid rgba(255,255,255,0.18); border-radius: 18px; padding: 18px; margin-bottom: 16px; backdrop-filter: blur(14px); }
  h1 { margin: 0 0 6px; font-size: 22px; color: #38bdf8; }
  p { margin: 6px 0 12px; color: #cbd5e1; font-size: 14px; line-height: 1.45; }
  input { width: 100%; padding: 12px; border-radius: 10px; border: 1px solid rgba(255,255,255,0.22); background: rgba(15,23,42,0.8); color: #fff; font-size: 14px; }
  button, .btn-link { display: block; text-align: center; text-decoration: none; margin-top: 12px; width: 100%; padding: 13px; border: 0; border-radius: 12px; background: linear-gradient(90deg, #0284c7, #7c3aed); color: #fff; font-weight: 700; font-size: 14px; cursor: pointer; }
  .btn-outline { background: rgba(15,23,42,0.85); border: 1px solid rgba(56,189,248,0.55); }
  #toast { margin-top: 14px; padding: 12px; border-radius: 12px; display: none; font-weight: 600; text-align: center; }
</style>
</head>
<body>
<div class="wrap">
  <div class="card">
    <h1>Configurar: $safeName</h1>
    <p>1. Abre la página de configuración del add-on, elige tus opciones/idiomas y copia el enlace de instalación (<code>stremio://...</code> o <code>https://.../manifest.json</code>).</p>
    <a class="btn-link btn-outline" href="$safeUrl" target="_blank" rel="noopener">Abrir página /configure del Add-on &nearr;</a>
  </div>
  <div class="card">
    <p>2. Pega aquí el enlace generado para actualizar el add-on al instante en tu ZUEKO TV:</p>
    <input id="cfgManifest" placeholder="stremio://... o https://.../manifest.json" />
    <button onclick="applyConfig(this)">Actualizar Add-on en el TV</button>
    <div id="toast"></div>
  </div>
</div>
<script>
async function applyConfig(btn) {
  const val = document.getElementById('cfgManifest').value.trim();
  const t = document.getElementById('toast');
  if (!val) { t.style.display='block'; t.style.background='#dc2626'; t.textContent='Pega el enlace primero'; return; }
  btn.disabled = true;
  try {
    const r = await fetch('/api/addon', {
      method: 'POST',
      headers: {'Content-Type':'application/json'},
      body: JSON.stringify({ manifestUrl: val, replaceAddonId: $addonId })
    });
    const d = await r.json();
    t.style.display = 'block';
    t.style.background = d.ok ? '#059669' : '#dc2626';
    t.textContent = d.message || 'Listo';
  } catch (e) {
    t.style.display = 'block';
    t.style.background = '#dc2626';
    t.textContent = 'Error conectando con el TV';
  } finally {
    btn.disabled = false;
  }
}
</script>
</body>
</html>
            """.trimIndent()
        }

        private val PORTAL_HTML = """
<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>ZUEKO TV PRO — Puente QR Móvil ↔ TV</title>
<style>
  :root { color-scheme: dark; }
  * { box-sizing: border-box; font-family: system-ui, -apple-system, sans-serif; }
  body {
    margin: 0; padding: 20px;
    background: radial-gradient(circle at top right, #1e1b4b, #050816 65%);
    color: #f8fafc; min-height: 100vh;
  }
  .wrap { max-width: 500px; margin: 0 auto; }
  .brand { text-align: center; margin-bottom: 20px; }
  .brand h1 { margin: 0; font-size: 26px; letter-spacing: 2px; background: linear-gradient(90deg,#38bdf8,#a855f7); -webkit-background-clip: text; -webkit-text-fill-color: transparent; }
  .brand p { margin: 6px 0 0; color: #94a3b8; font-size: 14px; }
  .card {
    background: rgba(10, 13, 24, 0.72);
    border: 1px solid rgba(168,85,247,0.35);
    border-radius: 18px; padding: 18px; margin-bottom: 16px;
    backdrop-filter: blur(14px);
  }
  h2 { margin: 0 0 12px; font-size: 16px; color: #38bdf8; }
  label { display: block; font-size: 12px; color: #cbd5e1; margin: 10px 0 4px; }
  input:not([type="checkbox"]), select {
    width: 100%; padding: 11px 12px; border-radius: 10px;
    border: 1px solid rgba(255,255,255,0.18);
    background: rgba(15,23,42,0.75); color: #fff; font-size: 14px;
  }
  .chk-row { display: flex; align-items: center; gap: 8px; margin-top: 10px; font-size: 13px; color: #cbd5e1; }
  button, .btn-link {
    display: block; text-align: center; text-decoration: none;
    margin-top: 12px; width: 100%; padding: 12px; border: 0; border-radius: 12px;
    background: linear-gradient(90deg, #0284c7, #7c3aed);
    color: #fff; font-weight: 700; font-size: 14px; cursor: pointer;
  }
  .btn-secondary {
    background: rgba(15, 23, 42, 0.85);
    border: 1px solid rgba(56, 189, 248, 0.5);
  }
  button:disabled { opacity: 0.5; }
  .tabs { display: flex; gap: 8px; margin-bottom: 16px; position: sticky; top: 0; z-index: 5; padding: 6px 0; background: rgba(5,8,22,0.85); }
  .tab { flex: 1; margin: 0; padding: 12px 8px; border-radius: 12px; background: rgba(15,23,42,0.85); border: 1px solid rgba(56,189,248,0.35); font-size: 14px; }
  .tab.active { background: linear-gradient(90deg, #0284c7, #7c3aed); border-color: transparent; }
  .pane { display: none; }
  .pane.active { display: block; }
  .pad { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; max-width: 320px; margin: 6px auto 0; }
  .pad button { margin: 0; height: 74px; font-size: 26px; border-radius: 18px; background: rgba(15,23,42,0.9); border: 1px solid rgba(168,85,247,0.45); touch-action: manipulation; }
  .pad button.ok { background: linear-gradient(135deg, #0284c7, #7c3aed); font-size: 20px; border-radius: 50%; }
  .pad .blank { visibility: hidden; }
  .row3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; margin-top: 14px; }
  .row3 button, .row2 button { margin: 0; padding: 14px 6px; }
  .row2 { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; margin-top: 12px; }
  .co { background: linear-gradient(90deg, #facc15, #2563eb 55%, #dc2626) !important; color: #0b1020 !important; }
  #toast {
    position: fixed; bottom: 18px; left: 18px; right: 18px; max-width: 460px; margin: 0 auto;
    padding: 13px 16px; border-radius: 12px; display: none; font-weight: 600; font-size: 14px;
    text-align: center; z-index: 99;
  }
</style>
</head>
<body>
<div class="wrap">
  <div class="brand">
    <h1>🪐 ZUEKO TV PRO</h1>
    <p>Puente QR Celular &harr; Android TV (M3U, Add-ons, Fotos de Fondo, Búsqueda e IA)</p>
  </div>

  <div class="tabs">
    <button class="tab active" id="tabSend" onclick="showPane('send')">📤 Enviar al TV</button>
    <button class="tab" id="tabRemote" onclick="showPane('remote')">📱 Control Remoto Zueko</button>
  </div>

  <div class="pane" id="paneRemote">
    <div class="card">
      <h2>📱 Control Remoto Zueko</h2>
      <div class="pad">
        <button class="blank">.</button>
        <button onclick="rc('up')">▲</button>
        <button class="blank">.</button>
        <button onclick="rc('left')">◀</button>
        <button class="ok" onclick="rc('ok')">OK</button>
        <button onclick="rc('right')">▶</button>
        <button class="blank">.</button>
        <button onclick="rc('down')">▼</button>
        <button class="blank">.</button>
      </div>
      <div class="row3">
        <button class="btn-secondary" onclick="rc('back')">↩ Atrás</button>
        <button class="btn-secondary" onclick="rc('home')">🏠 Inicio</button>
        <button class="btn-secondary" onclick="rc('playpause')">⏯ Play/Pausa</button>
      </div>
    </div>
    <div class="card">
      <h2>⌨️ Escribir en el TV (búsqueda al instante)</h2>
      <input id="rcText" placeholder="Escribe con el teclado de tu celular..." oninput="rcTextChanged()" autocomplete="off" />
      <button onclick="rcSendText(true)">Buscar en el TV</button>
    </div>
    <div class="card">
      <h2>⚡ Accesos directos</h2>
      <div class="row2">
        <button class="co" onclick="rc('colombia')">🇨🇴 TV Colombia</button>
        <button onclick="rc('ai')">✨ Zueko AI</button>
      </div>
    </div>
  </div>

  <div class="pane active" id="paneSend">

  <div class="card">
    <h2>🖼️ Subir fotos de fondo 4K al TV (hasta 25 MB, EXIF auto)</h2>
    <label>Selecciona una o varias fotos en calidad original (hasta 4K 3840px y 25 MB sin recortes)</label>
    <input type="file" id="bgGalleryFiles" accept="image/*" multiple />
    <button onclick="sendSingleFixedWallpaper(this)">Fijar 1ª foto como fondo inmediato (4K)</button>
    <button class="btn-secondary" onclick="sendGalleryWallpapers(this)">Subir fotos a la rotación del TV</button>
  </div>

  <div class="card">
    <h2>🔍 Enviar Búsqueda Rápida al TV</h2>
    <label>Busca películas, series o canales M3U sin usar el teclado del control remoto</label>
    <input id="remoteQuery" placeholder="Ej: Dune, ESPN, película de ciencia ficción..." />
    <button onclick="sendSearchToTv(this)">Buscar en el TV ahora</button>
  </div>

  <div class="card">
    <h2>⭐ Vincular URL M3U Remota a TV Premium / Personalizada</h2>
    <label>Sincronización automática cada 12h en la Fila 3 de Esferas Neón M3U</label>
    <input id="premM3uUrl" placeholder="https://ejemplo.com/mi-lista-premium.m3u8" />
    <button onclick="sendPremiumM3uUrl(this)">Vincular a ⭐ TV Premium en el TV</button>
  </div>

  <div class="card">
    <h2>📺 Añadir Lista M3U / M3U8 (URL o Archivo)</h2>
    <label>Nombre de la lista</label>
    <input id="m3uName" placeholder="Ej: Mi IPTV M3U" />
    <label>URL M3U / M3U8</label>
    <input id="m3uUrl" placeholder="http://servidor.com/playlist.m3u8" />
    <label>URL Guía EPG XMLTV (opcional)</label>
    <input id="m3uEpg" placeholder="http://servidor.com/epg.xml" />
    <label>User-Agent</label>
    <select id="m3uUa">
      <option value="DEFAULT">Por defecto (IPTVSmartersPro)</option>
      <option value="VLC">VLC Media Player</option>
      <option value="IPTV_SMARTERS">IPTV Smarters</option>
    </select>
    <button onclick="sendM3uUrl(this)">Enviar URL M3U al TV</button>
    <label style="margin-top:14px">O subir archivo .m3u / .m3u8 del celular:</label>
    <input type="file" id="m3uFile" accept=".m3u,.m3u8,text/plain" />
    <button onclick="sendM3uFile(this)">Subir Archivo M3U</button>
  </div>

  <div class="card">
    <h2>🧩 Instalar Complemento Stremio (manifest.json)</h2>
    <label>URL del Add-on (Torrents, HTTP Directo o Debrid)</label>
    <input id="addonUrl" placeholder="https://ejemplo.com/manifest.json" />
    <button onclick="sendAddon(this)">Instalar Complemento en el TV</button>
  </div>

  <div class="card">
    <h2>🤖 Enviar API Key de IA Groq (Opcional)</h2>
    <label>Clave Groq (gsk_...) para ADN Cinéfilo, Ruleta Orbital, Whisper y Mejor URL IA</label>
    <input id="groqKey" type="password" placeholder="gsk_..." autocomplete="off" />
    <button onclick="sendGroqKey(this)">Guardar API Key Groq en el TV</button>
  </div>

  <div class="card">
    <h2>💾 Respaldo 1-Clic (zueko-backup.json)</h2>
    <p style="margin:0 0 8px;font-size:12px;color:#94a3b8;">Incluye listas M3U personalizadas, addons de Stremio, favoritos y preferencias de interfaz/fondos.</p>
    <label class="chk-row">
      <input type="checkbox" id="incGroqKey" />
      <span>Incluir API Key de Groq en zueko-backup.json</span>
    </label>
    <button class="btn-secondary" onclick="downloadBackup()">⬇ Exportar zueko-backup.json</button>
    <label style="margin-top:14px">Importar zueko-backup.json en el TV:</label>
    <input type="file" id="backupFile" accept=".json,application/json" />
    <button onclick="sendBackupJson(this)">⬆ Restaurar zueko-backup.json</button>
  </div>

  <div class="card">
    <h2>🩺 Diagnóstico de Cierres (last_crash.txt)</h2>
    <p id="crashStatus" style="margin:0 0 8px;font-size:13px;color:#34d399;">Consultando estado en el TV...</p>
    <pre id="crashBox" style="display:none;max-height:240px;overflow:auto;padding:10px;border-radius:10px;background:rgba(5,8,22,0.92);border:1px solid rgba(244,63,94,0.45);color:#fecdd3;font-size:11px;white-space:pre-wrap;word-break:break-word;"></pre>
    <div class="row3">
      <button class="btn-secondary" onclick="loadCrashLog(true)">Actualizar</button>
      <button class="btn-secondary" onclick="copyCrashLog()">Copiar</button>
      <button class="btn-secondary" onclick="clearCrashLog()">Limpiar</button>
    </div>
  </div>
  </div>
</div>
<div id="toast"></div>

<script>
let lastCrashCache = '';
async function loadCrashLog(showFeedback) {
  try {
    const r = await fetch('/api/crash-log');
    const d = await r.json();
    const st = document.getElementById('crashStatus');
    const box = document.getElementById('crashBox');
    lastCrashCache = (d && d.log) ? d.log : '';
    if (d && d.hasCrash && lastCrashCache) {
      st.style.color = '#fb7185';
      st.textContent = '⚠️ Se encontró un reporte en last_crash.txt:';
      box.style.display = 'block';
      box.textContent = lastCrashCache;
    } else {
      st.style.color = '#34d399';
      st.textContent = '✓ Sin cierres inesperados registrados en last_crash.txt.';
      box.style.display = 'none';
      box.textContent = '';
    }
    if (showFeedback) showToast('Diagnóstico actualizado', true);
  } catch (e) {
    if (showFeedback) showToast('Error consultando last_crash.txt', false);
  }
}
async function copyCrashLog() {
  if (!lastCrashCache) return showToast('No hay reporte para copiar', false);
  try {
    await navigator.clipboard.writeText(lastCrashCache);
    showToast('Stacktrace copiado al portapapeles', true);
  } catch (e) {
    showToast('Mantén pulsado sobre el recuadro para copiar', false);
  }
}
async function clearCrashLog() {
  try {
    const r = await fetch('/api/crash-log/clear', { method: 'POST' });
    const d = await r.json();
    showToast(d.message || 'Reporte limpiado', !!d.ok);
    loadCrashLog(false);
  } catch (e) {
    showToast('Error limpiando last_crash.txt', false);
  }
}
setTimeout(function () { loadCrashLog(false); }, 150);
function showPane(which) {
  const remote = which === 'remote';
  document.getElementById('paneRemote').className = remote ? 'pane active' : 'pane';
  document.getElementById('paneSend').className = remote ? 'pane' : 'pane active';
  document.getElementById('tabRemote').className = remote ? 'tab active' : 'tab';
  document.getElementById('tabSend').className = remote ? 'tab' : 'tab active';
  try { localStorage.setItem('zuekoPane', which); } catch (e) {}
  if (remote) rc('ping', '', true);
}
async function rc(cmd, text, quiet) {
  try { if (navigator.vibrate) navigator.vibrate(18); } catch (e) {}
  try {
    const r = await fetch('/api/remote', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({ cmd: cmd, text: text || '' }) });
    const d = await r.json();
    if (!d.ok || (!quiet && cmd !== 'up' && cmd !== 'down' && cmd !== 'left' && cmd !== 'right' && cmd !== 'ok')) showToast(d.message || 'Listo', !!d.ok);
  } catch (e) {
    showToast('Sin conexión con el TV (misma red Wi-Fi)', false);
  }
}
let rcTimer = null;
function rcTextChanged() {
  if (rcTimer) clearTimeout(rcTimer);
  rcTimer = setTimeout(function () { rcSendText(false); }, 650);
}
function rcSendText(loud) {
  const v = document.getElementById('rcText').value.trim();
  if (!v) return;
  rc('text', v, !loud);
}
try { if (localStorage.getItem('zuekoPane') === 'remote') setTimeout(function () { showPane('remote'); }, 0); } catch (e) {}
function showToast(msg, ok) {
  const t = document.getElementById('toast');
  t.style.display = 'block';
  t.style.background = ok ? '#059669' : '#dc2626';
  t.textContent = msg;
  setTimeout(() => { t.style.display = 'none'; }, 4500);
}
async function postJson(path, body, btn) {
  btn.disabled = true;
  const orig = btn.textContent;
  btn.textContent = 'Enviando a ZUEKO TV...';
  try {
    const r = await fetch(path, { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify(body) });
    const data = await r.json();
    showToast(data.message || 'Listo', !!data.ok);
  } catch (e) {
    showToast('Error de red con el TV', false);
  } finally {
    btn.disabled = false;
    btn.textContent = orig;
  }
}
function sendSearchToTv(btn) {
  postJson('/api/search', { query: document.getElementById('remoteQuery').value }, btn);
}
function sendM3uUrl(btn) {
  postJson('/api/m3u', {
    name: document.getElementById('m3uName').value,
    url: document.getElementById('m3uUrl').value,
    epgUrl: document.getElementById('m3uEpg').value,
    ua: document.getElementById('m3uUa').value
  }, btn);
}
function sendM3uFile(btn) {
  const f = document.getElementById('m3uFile').files[0];
  if (!f) return showToast('Selecciona un archivo .m3u o .m3u8', false);
  const reader = new FileReader();
  reader.onload = () => postJson('/api/m3u-file', {
    name: document.getElementById('m3uName').value || f.name,
    content: reader.result,
    ua: document.getElementById('m3uUa').value
  }, btn);
  reader.readAsText(f);
}
function sendAddon(btn) {
  postJson('/api/addon', {
    manifestUrl: document.getElementById('addonUrl').value
  }, btn);
}
function sendGroqKey(btn) {
  postJson('/api/groq-key', {
    apiKey: document.getElementById('groqKey').value
  }, btn);
}
function downloadBackup() {
  const inc = document.getElementById('incGroqKey').checked ? '1' : '0';
  window.location.href = '/zueko-backup.json?includeGroqKey=' + inc;
}
function compressImage4kBase64(file) {
  return new Promise((resolve, reject) => {
    const img = new Image();
    const url = URL.createObjectURL(file);
    img.onload = () => {
      const maxDim = 3840;
      const longest = Math.max(img.width, img.height);
      const scale = longest > maxDim ? (maxDim / longest) : 1;
      const c = document.createElement('canvas');
      c.width = Math.max(1, Math.round(img.width * scale));
      c.height = Math.max(1, Math.round(img.height * scale));
      c.getContext('2d').drawImage(img, 0, 0, c.width, c.height);
      const b64 = c.toDataURL('image/jpeg', 0.95);
      URL.revokeObjectURL(url);
      resolve(b64);
    };
    img.onerror = () => { URL.revokeObjectURL(url); reject(new Error('Imagen inválida')); };
    img.src = url;
  });
}
async function uploadPhotoPreservingQuality(file, mode) {
  const maxBytes = 25 * 1024 * 1024;
  const mime = (file.type || '').toLowerCase();
  const isDirectSupported = mime === 'image/jpeg' || mime === 'image/jpg' || mime === 'image/png' || mime === 'image/webp';
  if (file.size > 0 && file.size <= maxBytes && isDirectSupported) {
    const r = await fetch('/api/wallpaper-raw?mode=' + encodeURIComponent(mode), {
      method: 'POST',
      headers: { 'Content-Type': 'application/octet-stream' },
      body: file
    });
    return await r.json();
  }
  const b64 = await compressImage4kBase64(file);
  const endpoint = mode === 'gallery' ? '/api/wallpaper-gallery' : '/api/wallpaper';
  const r = await fetch(endpoint, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ imageBase64: b64 })
  });
  return await r.json();
}
async function sendGalleryWallpapers(btn) {
  const files = Array.from(document.getElementById('bgGalleryFiles').files || []);
  if (!files.length) return showToast('Selecciona al menos una foto primero', false);
  btn.disabled = true;
  const orig = btn.textContent;
  let okCount = 0;
  try {
    for (let i = 0; i < files.length; i++) {
      btn.textContent = 'Subiendo foto 4K ' + (i + 1) + ' de ' + files.length + '...';
      const d = await uploadPhotoPreservingQuality(files[i], 'gallery');
      if (d && d.ok) okCount++;
    }
    showToast('¡' + okCount + ' foto(s) 4K añadidas a la rotación del TV!', okCount > 0);
  } catch (e) {
    showToast('Error enviando fotos al TV', false);
  } finally {
    btn.disabled = false;
    btn.textContent = orig;
  }
}
async function sendSingleFixedWallpaper(btn) {
  const f = (document.getElementById('bgGalleryFiles').files || [])[0];
  if (!f) return showToast('Elige una imagen primero', false);
  if (f.size > 25 * 1024 * 1024) return showToast('La foto supera el límite de 25 MB', false);
  btn.disabled = true;
  const orig = btn.textContent;
  btn.textContent = 'Enviando foto 4K original...';
  try {
    const d = await uploadPhotoPreservingQuality(f, 'fixed');
    showToast((d && d.message) || 'Foto aplicada', !!(d && d.ok));
  } catch (e) {
    showToast('Error enviando foto al TV', false);
  } finally {
    btn.disabled = false;
    btn.textContent = orig;
  }
}
function sendBackupJson(btn) {
  const f = document.getElementById('backupFile').files[0];
  if (!f) return showToast('Selecciona zueko-backup.json', false);
  const reader = new FileReader();
  reader.onload = () => postJson('/api/backup/import', {
    backupJson: reader.result
  }, btn);
  reader.readAsText(f);
}
function sendPremiumM3uUrl(btn) {
  const u = (document.getElementById('premM3uUrl').value || '').trim();
  if (!u) return showToast('Pega una URL M3U remota válida', false);
  postJson('/api/premium-m3u', { url: u }, btn);
}
</script>
</body>
</html>
        """.trimIndent()
    }
}
