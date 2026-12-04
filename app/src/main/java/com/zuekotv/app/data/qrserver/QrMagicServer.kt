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

class QrMagicServer(
    private val onAddM3uUrl: suspend (name: String, url: String, epgUrl: String, ua: UserAgentPreset) -> Result<Int>,
    private val onAddM3uContent: suspend (name: String, content: String, ua: UserAgentPreset) -> Result<Int>,
    private val onAddVodAddonUrl: suspend (manifestUrl: String) -> Result<String>,
    private val onUploadWallpaperBytes: suspend (bytes: ByteArray) -> Result<String>,
    private val onExportBackupJson: suspend () -> Result<String>,
    private val onImportBackupJson: suspend (rawJson: String) -> Result<String>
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
            val path = parts.getOrNull(1)?.substringBefore('?').orEmpty()

            var contentLength = 0
            for (line in lines.drop(1)) {
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                }
            }

            val safeLen = contentLength.coerceIn(0, 25 * 1024 * 1024)
            val bodyBytes = ByteArray(safeLen)
            var readTotal = 0
            while (readTotal < safeLen) {
                val n = input.read(bodyBytes, readTotal, safeLen - readTotal)
                if (n <= 0) break
                readTotal += n
            }
            val bodyString = String(bodyBytes, 0, readTotal, Charsets.UTF_8)

            when {
                method == "GET" && (path == "/" || path == "/index.html") -> {
                    writeResponse(output, 200, "text/html; charset=utf-8", PORTAL_HTML)
                }

                method == "GET" && path == "/api/backup/export" -> {
                    val res = onExportBackupJson()
                    res.fold(
                        onSuccess = { jsonText ->
                            writeResponse(
                                output = output,
                                status = 200,
                                contentType = "application/json; charset=utf-8",
                                body = jsonText,
                                extraHeader = "Content-Disposition: attachment; filename=\"zueko-tv-config.json\"\r\n"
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
                    if (manifestUrl.isBlank()) {
                        writeJson(output, 400, false, "Pega una URL manifest.json válida")
                        return
                    }
                    val res = onAddVodAddonUrl(manifestUrl)
                    res.fold(
                        onSuccess = { addonName ->
                            writeJson(output, 200, true, "¡Add-on VOD \"$addonName\" instalado en ZUEKO TV!")
                        },
                        onFailure = { err ->
                            writeJson(output, 500, false, err.message ?: "Error validando manifest.json")
                        }
                    )
                }

                method == "POST" && path == "/api/wallpaper" -> {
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
                    val res = onUploadWallpaperBytes(decoded)
                    res.fold(
                        onSuccess = { writeJson(output, 200, true, "¡Fondo aplicado en ZUEKO TV al instante!") },
                        onFailure = { err -> writeJson(output, 500, false, err.message ?: "Error guardando fondo") }
                    )
                }

                else -> {
                    writeJson(output, 404, false, "Ruta no encontrada")
                }
            }
        }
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
        private val PORTAL_HTML = """
<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>ZUEKO TV — QR Celular</title>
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
  .brand h1 { margin: 0; font-size: 26px; letter-spacing: 2px; background: linear-gradient(90deg,#00f0ff,#a855f7); -webkit-background-clip: text; -webkit-text-fill-color: transparent; }
  .brand p { margin: 6px 0 0; color: #94a3b8; font-size: 14px; }
  .card {
    background: rgba(30, 41, 59, 0.55);
    border: 1px solid rgba(255,255,255,0.18);
    border-radius: 18px; padding: 18px; margin-bottom: 16px;
    backdrop-filter: blur(14px);
  }
  h2 { margin: 0 0 12px; font-size: 16px; color: #38bdf8; }
  label { display: block; font-size: 12px; color: #cbd5e1; margin: 10px 0 4px; }
  input, select {
    width: 100%; padding: 11px 12px; border-radius: 10px;
    border: 1px solid rgba(255,255,255,0.18);
    background: rgba(15,23,42,0.75); color: #fff; font-size: 14px;
  }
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
    <h1>ZUEKO TV</h1>
    <p>Enviar M3U, Add-on VOD, Fondo o Respaldo .json &rarr; TV</p>
  </div>

  <div class="card">
    <h2>1. Enviar Lista M3U / M3U8 (URL o Archivo)</h2>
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
    <h2>2. Enviar Extensión VOD (Add-on manifest.json)</h2>
    <label>URL del Add-on (https://... o stremio://.../manifest.json)</label>
    <input id="addonUrl" placeholder="https://ejemplo.com/manifest.json" />
    <button onclick="sendAddon(this)">Instalar Add-on VOD en el TV</button>
  </div>

  <div class="card">
    <h2>3. Enviar Fondo Personalizado (Liquid Glass)</h2>
    <label>Elige cualquier imagen de tu galería</label>
    <input type="file" id="bgFile" accept="image/*" />
    <button onclick="sendWallpaper(this)">Aplicar Fondo en el TV</button>
  </div>

  <div class="card">
    <h2>4. Respaldo / Restauración de Configuración (.json)</h2>
    <a class="btn-link btn-secondary" href="/api/backup/export" download="zueko-tv-config.json">Descargar configuración del TV (.json)</a>
    <label style="margin-top:14px">Restaurar archivo .json en el TV:</label>
    <input type="file" id="backupFile" accept=".json,application/json" />
    <button onclick="sendBackupJson(this)">Restaurar Configuración en el TV</button>
  </div>
</div>
<div id="toast"></div>

<script>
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
function sendWallpaper(btn) {
  const f = document.getElementById('bgFile').files[0];
  if (!f) return showToast('Elige una imagen primero', false);
  const img = new Image();
  const url = URL.createObjectURL(f);
  img.onload = () => {
    const maxW = 1920;
    const scale = Math.min(1, maxW / img.width);
    const c = document.createElement('canvas');
    c.width = Math.round(img.width * scale);
    c.height = Math.round(img.height * scale);
    c.getContext('2d').drawImage(img, 0, 0, c.width, c.height);
    const b64 = c.toDataURL('image/jpeg', 0.88);
    URL.revokeObjectURL(url);
    postJson('/api/wallpaper', { imageBase64: b64 }, btn);
  };
  img.src = url;
}
function sendBackupJson(btn) {
  const f = document.getElementById('backupFile').files[0];
  if (!f) return showToast('Selecciona un archivo .json', false);
  const reader = new FileReader();
  reader.onload = () => postJson('/api/backup/import', {
    backupJson: reader.result
  }, btn);
  reader.readAsText(f);
}
</script>
</body>
</html>
        """.trimIndent()
    }
}
