package com.zuekotv.app.util

import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import okhttp3.OkHttpClient
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLDecoder
import java.net.UnknownHostException
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLException
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class CleanStreamSpec(
    val cleanUrl: String,
    val userAgent: String,
    val headers: Map<String, String>
)

/**
 * Dedicated IPTV video streaming HTTP client and Kodi/VLC inline pipe header parser.
 * Uses a permissive TrustManager EXCLUSIVELY for video playback so IPTV servers with
 * self-signed or expired SSL certificates play without SSLHandshakeException.
 */
object StreamPlayerHttp {

    const val DEFAULT_IPTV_USER_AGENT = "VLC/3.0.18 LibVLC/3.0.18"
    const val FALLBACK_VLC_USER_AGENT = "VLC/3.0.18 LibVLC/3.0.18"
    const val DEFAULT_HTTP_TIMEOUT_MS = 15_000

    val streamingOkHttpClient: OkHttpClient by lazy {
        val permissiveTrustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }

        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(permissiveTrustManager), SecureRandom())
        }

        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .sslSocketFactory(sslContext.socketFactory, permissiveTrustManager)
            .hostnameVerifier { _, _ -> true }
            .build()
    }

    /**
     * Sanitizes an HTTP header name to strict RFC 7230 token characters (`0x21..0x7E` excluding separators)
     * so OkHttp `Headers.checkName` and `DefaultHttpDataSource` never throw `IllegalArgumentException`.
     */
    fun sanitizeHeaderName(rawKey: String?): String {
        val trimmed = rawKey?.trim()?.trim('"', '\'').orEmpty()
        if (trimmed.isEmpty()) return ""
        val sb = StringBuilder(trimmed.length)
        for (ch in trimmed) {
            if (ch in '\u0021'..'\u007e' && ch != ':' && ch != ' ' && ch != '\t' && ch != '"' && ch != ';') {
                sb.append(ch)
            }
        }
        val clean = sb.toString()
        return if (clean.isEmpty()) "" else normalizeHeaderName(clean)
    }

    /**
     * Sanitizes an HTTP header value so OkHttp `Headers.checkValue` (`\t` or `0x20..0x7E`) never throws
     * `IllegalArgumentException` when wild M3U / Stremio headers carry `\r`, `\n`, control chars or accents.
     * For URL-like headers (`Referer`, `Origin`), non-ASCII UTF-8 bytes are percent-encoded.
     */
    fun sanitizeHeaderValue(rawValue: String?, isUrlLike: Boolean = false): String {
        val trimmed = rawValue
            ?.replace("\r", "")
            ?.replace("\n", "")
            ?.trim()
            ?.trim('"')
            .orEmpty()
        if (trimmed.isEmpty()) return ""
        val sb = StringBuilder(trimmed.length + 8)
        for (ch in trimmed) {
            when {
                ch == '\t' || ch in '\u0020'..'\u007e' -> {
                    if (isUrlLike && ch == ' ') sb.append("%20") else sb.append(ch)
                }
                isUrlLike && ch.code > 0x7e -> {
                    for (b in ch.toString().toByteArray(Charsets.UTF_8)) {
                        sb.append('%')
                        sb.append(String.format(java.util.Locale.US, "%02X", b.toInt() and 0xFF))
                    }
                }
                // Non-ASCII / control chars in non-URL headers (e.g. User-Agent) are dropped safely
            }
        }
        return sb.toString().trim()
    }

    fun sanitizeUserAgent(rawUa: String?, fallback: String = DEFAULT_IPTV_USER_AGENT): String {
        val safeFallback = sanitizeHeaderValue(fallback, isUrlLike = false).ifBlank { DEFAULT_IPTV_USER_AGENT }
        return sanitizeHeaderValue(rawUa, isUrlLike = false).ifBlank { safeFallback }
    }

    /**
     * Extracts embedded Kodi/VLC style headers (`url|User-Agent=...&Referer=...&Origin=...`),
     * returns a clean playable URL, and defaults User-Agent to `"VLC/3.0.18 LibVLC/3.0.18"`
     * whenever `#EXTVLCOPT` or inline headers did not define a custom User-Agent.
     */
    fun parseStreamSpec(
        rawUrl: String?,
        configuredUserAgent: String?,
        extraHeaders: Map<String, String>? = emptyMap(),
        useVlcFallbackUa: Boolean = false
    ): CleanStreamSpec {
        val trimmed = rawUrl
            ?.replace("\r", "")
            ?.replace("\n", "")
            ?.trim()
            .orEmpty()
        val pipeIndex = trimmed.indexOf('|')
        val cleanUrl = (if (pipeIndex >= 0) trimmed.substring(0, pipeIndex).trim() else trimmed)
            .replace(" ", "%20")

        val headers = LinkedHashMap<String, String>()
        var extraUserAgent = ""
        extraHeaders?.forEach { (k, v) ->
            val safeKey = sanitizeHeaderName(k)
            if (safeKey.isEmpty()) return@forEach
            val isUrlHeader = safeKey.equals("Referer", ignoreCase = true) || safeKey.equals("Origin", ignoreCase = true)
            val safeVal = sanitizeHeaderValue(v, isUrlLike = isUrlHeader)
            if (safeVal.isEmpty()) return@forEach
            if (safeKey.equals("User-Agent", ignoreCase = true)) {
                extraUserAgent = safeVal
            } else {
                headers[safeKey] = safeVal
            }
        }

        var inlineUserAgent = ""
        if (pipeIndex >= 0 && pipeIndex + 1 < trimmed.length) {
            val rawHeaderPart = trimmed.substring(pipeIndex + 1).trim()
            val pairs = rawHeaderPart.split("&")
            for (pair in pairs) {
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    val rawKey = pair.substring(0, eq).trim()
                    val rawVal = pair.substring(eq + 1).trim()
                    val decodedVal = runCatching { URLDecoder.decode(rawVal, "UTF-8") }.getOrDefault(rawVal)
                    val safeKey = sanitizeHeaderName(rawKey)
                    if (safeKey.isEmpty()) continue
                    if (safeKey.equals("User-Agent", ignoreCase = true)) {
                        val cleanUa = sanitizeHeaderValue(decodedVal, isUrlLike = false)
                        if (cleanUa.isNotEmpty()) inlineUserAgent = cleanUa
                    } else {
                        val isUrlHeader = safeKey.equals("Referer", ignoreCase = true) || safeKey.equals("Origin", ignoreCase = true)
                        val safeVal = sanitizeHeaderValue(decodedVal, isUrlLike = isUrlHeader)
                        if (safeVal.isNotEmpty()) {
                            headers[safeKey] = safeVal
                        }
                    }
                }
            }
        }

        // Upgrade legacy ZuekoTV/1.0, blank, or previous IPTVSmartersPro default to VLC/3.0.18 LibVLC/3.0.18
        val cleanConfiguredUa = sanitizeHeaderValue(configuredUserAgent, isUrlLike = false).takeUnless {
            it.isEmpty() ||
                it.startsWith("ZuekoTV/", ignoreCase = true) ||
                it.equals("IPTVSmartersPro", ignoreCase = true) ||
                it.equals("DefaultUA", ignoreCase = true)
        }

        val resolvedUa = when {
            inlineUserAgent.isNotBlank() -> inlineUserAgent
            useVlcFallbackUa -> FALLBACK_VLC_USER_AGENT
            extraUserAgent.isNotBlank() -> extraUserAgent
            !cleanConfiguredUa.isNullOrBlank() -> cleanConfiguredUa
            else -> DEFAULT_IPTV_USER_AGENT
        }

        headers["User-Agent"] = resolvedUa
        return CleanStreamSpec(
            cleanUrl = cleanUrl,
            userAgent = resolvedUa,
            headers = headers
        )
    }

    /**
     * Parses raw `#EXTVLCOPT:` or `#KODIPROP:` lines safely without ever throwing on null/malformed input.
     * Supports `http-user-agent`, `http-referrer` / `http-referer`, `http-origin`, `http-cookie`, and `Authorization`.
     */
    fun parseExtVlcOptHeaders(lines: Iterable<String?>?): Map<String, String> {
        if (lines == null) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (rawLine in lines) {
            val line = rawLine?.trim().orEmpty()
            if (line.isEmpty()) continue
            val payload = when {
                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> line.substringAfter(':')
                line.startsWith("EXTVLCOPT:", ignoreCase = true) -> line.substringAfter(':')
                line.startsWith("#KODIPROP:", ignoreCase = true) -> line.substringAfter(':')
                else -> line
            }.trim()
            val eq = payload.indexOf('=')
            if (eq <= 0) continue
            val rawKey = payload.substring(0, eq).trim()
            val rawVal = payload.substring(eq + 1).trim()
            val cleanKey = sanitizeHeaderName(rawKey)
            if (cleanKey.isEmpty()) continue
            val isUrlHeader = cleanKey.equals("Referer", ignoreCase = true) || cleanKey.equals("Origin", ignoreCase = true)
            val cleanVal = sanitizeHeaderValue(rawVal, isUrlLike = isUrlHeader)
            if (cleanVal.isNotEmpty()) {
                out[cleanKey] = cleanVal
            }
        }
        return out
    }

    /**
     * v1.4.2 PRO — Null-safe [androidx.media3.datasource.DefaultHttpDataSource.Factory] configured with
     * `setAllowCrossProtocolRedirects(true)`, `15_000 ms` connect & read timeouts, and `"VLC/3.0.18 LibVLC/3.0.18"`
     * default User-Agent when `#EXTVLCOPT` does not specify another.
     */
    @OptIn(UnstableApi::class)
    fun buildNullSafeHttpDataSourceFactory(
        spec: CleanStreamSpec,
        connectTimeoutMs: Int = DEFAULT_HTTP_TIMEOUT_MS,
        readTimeoutMs: Int = DEFAULT_HTTP_TIMEOUT_MS
    ): androidx.media3.datasource.DefaultHttpDataSource.Factory {
        val safeUa = sanitizeUserAgent(spec.userAgent, DEFAULT_IPTV_USER_AGENT)
        val safeProps = LinkedHashMap<String, String>(spec.headers.size)
        spec.headers.forEach { (k, v) ->
            val ck = sanitizeHeaderName(k)
            val cv = sanitizeHeaderValue(
                v,
                isUrlLike = ck.equals("Referer", ignoreCase = true) || ck.equals("Origin", ignoreCase = true)
            )
            if (ck.isNotEmpty() && cv.isNotEmpty()) {
                safeProps[ck] = cv
            }
        }
        return androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setUserAgent(safeUa)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(connectTimeoutMs)
            .setReadTimeoutMs(readTimeoutMs)
            .apply {
                if (safeProps.isNotEmpty()) {
                    setDefaultRequestProperties(safeProps)
                }
            }
    }

    private fun normalizeHeaderName(key: String): String {
        return when (key.lowercase()) {
            "user-agent", "http-user-agent" -> "User-Agent"
            "referer", "http-referrer", "http-referer", "referrer" -> "Referer"
            "origin", "http-origin" -> "Origin"
            "cookie", "http-cookie" -> "Cookie"
            "authorization", "http-authorization" -> "Authorization"
            else -> key
        }
    }

    fun formatExactErrorCodeTag(
        errorCodeName: String,
        errorCode: Int,
        httpStatusCode: Int? = null
    ): String {
        val safeName = errorCodeName.ifBlank { "ERROR_UNKNOWN" }
        return if (httpStatusCode != null && httpStatusCode > 0) {
            "HTTP $httpStatusCode [$safeName #$errorCode]"
        } else {
            "[$safeName #$errorCode]"
        }
    }

    @OptIn(UnstableApi::class)
    fun describePlaybackError(error: PlaybackException): String {
        val exactTag = formatExactErrorCodeTag(error.errorCodeName, error.errorCode)
        var cause: Throwable? = error
        while (cause != null) {
            when (cause) {
                is HttpDataSource.InvalidResponseCodeException -> {
                    val httpTag = formatExactErrorCodeTag(error.errorCodeName, error.errorCode, cause.responseCode)
                    return when (cause.responseCode) {
                        401 -> "$httpTag — No autorizado"
                        403 -> "$httpTag — Bloqueado o token vencido"
                        404 -> "$httpTag — Stream no encontrado"
                        458, 459 -> "$httpTag — Límite de conexiones"
                        in 500..599 -> "$httpTag — Error del servidor IPTV"
                        else -> httpTag
                    }
                }
                is SocketTimeoutException -> return "Timeout 15s (Servidor sin respuesta) $exactTag"
                is UnknownHostException -> return "DNS / Servidor no disponible $exactTag"
                is SSLException -> return "Error SSL / Certificado $exactTag"
            }
            cause = cause.cause
        }

        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> "Error de códec $exactTag"
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED -> "Formato de stream inválido o caído $exactTag"
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED -> "Sin conexión con el servidor $exactTag"
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Timeout de red $exactTag"
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW -> "Sincronizando ventana en vivo $exactTag"
            else -> {
                val rootCause = error.cause
                if (rootCause is IOException) "Error de red (${rootCause.javaClass.simpleName}) $exactTag"
                else "Error de reproducción $exactTag"
            }
        }
    }
}
