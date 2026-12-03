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

    const val DEFAULT_IPTV_USER_AGENT = "IPTVSmartersPro"
    const val FALLBACK_VLC_USER_AGENT = "VLC/3.0.20 LibVLC/3.0.20"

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
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .sslSocketFactory(sslContext.socketFactory, permissiveTrustManager)
            .hostnameVerifier { _, _ -> true }
            .build()
    }

    /**
     * Extracts embedded Kodi/VLC style headers (`url|User-Agent=...&Referer=...&Origin=...`),
     * returns a clean playable URL, and guarantees a compatible IPTV User-Agent.
     */
    fun parseStreamSpec(
        rawUrl: String,
        configuredUserAgent: String,
        extraHeaders: Map<String, String> = emptyMap(),
        useVlcFallbackUa: Boolean = false
    ): CleanStreamSpec {
        val trimmed = rawUrl.trim()
        val pipeIndex = trimmed.indexOf('|')
        val cleanUrl = (if (pipeIndex > 0) trimmed.substring(0, pipeIndex).trim() else trimmed)
            .replace(" ", "%20")

        val headers = LinkedHashMap<String, String>()
        extraHeaders.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) headers[k.trim()] = v.trim()
        }

        var inlineUserAgent = ""
        if (pipeIndex > 0 && pipeIndex + 1 < trimmed.length) {
            val rawHeaderPart = trimmed.substring(pipeIndex + 1).trim()
            // Support `&` separated pairs (Kodi standard: url|User-Agent=X&Referer=Y)
            val pairs = rawHeaderPart.split("&")
            for (pair in pairs) {
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    val key = pair.substring(0, eq).trim()
                    val rawVal = pair.substring(eq + 1).trim()
                    val decodedVal = runCatching { URLDecoder.decode(rawVal, "UTF-8") }.getOrDefault(rawVal)
                    if (key.equals("User-Agent", ignoreCase = true) || key.equals("http-user-agent", ignoreCase = true)) {
                        inlineUserAgent = decodedVal
                    } else if (key.isNotBlank() && decodedVal.isNotBlank()) {
                        headers[normalizeHeaderName(key)] = decodedVal
                    }
                }
            }
        }

        // Upgrade legacy ZuekoTV/1.0 or blank User-Agent to IPTVSmartersPro / VLC
        val normalizedConfiguredUa = configuredUserAgent.trim().takeUnless {
            it.isEmpty() || it.startsWith("ZuekoTV/", ignoreCase = true)
        }

        val resolvedUa = when {
            inlineUserAgent.isNotBlank() -> inlineUserAgent
            useVlcFallbackUa -> FALLBACK_VLC_USER_AGENT
            !normalizedConfiguredUa.isNullOrBlank() -> normalizedConfiguredUa
            else -> DEFAULT_IPTV_USER_AGENT
        }

        headers["User-Agent"] = resolvedUa
        return CleanStreamSpec(
            cleanUrl = cleanUrl,
            userAgent = resolvedUa,
            headers = headers
        )
    }

    private fun normalizeHeaderName(key: String): String {
        return when (key.lowercase()) {
            "referer", "http-referrer", "referrer" -> "Referer"
            "origin" -> "Origin"
            "cookie" -> "Cookie"
            "authorization" -> "Authorization"
            else -> key
        }
    }

    @OptIn(UnstableApi::class)
    fun describePlaybackError(error: PlaybackException): String {
        var cause: Throwable? = error
        while (cause != null) {
            when (cause) {
                is HttpDataSource.InvalidResponseCodeException -> {
                    return when (cause.responseCode) {
                        401 -> "HTTP 401 (No autorizado)"
                        403 -> "HTTP 403 (Bloqueado / Token vencido)"
                        404 -> "HTTP 404 (Canal no encontrado)"
                        458, 459 -> "HTTP ${cause.responseCode} (Límite de conexiones)"
                        in 500..599 -> "HTTP ${cause.responseCode} (Error del servidor IPTV)"
                        else -> "HTTP ${cause.responseCode}"
                    }
                }
                is SocketTimeoutException -> return "Timeout (Servidor lento o sin respuesta)"
                is UnknownHostException -> return "DNS / Servidor no disponible"
                is SSLException -> return "Error SSL / Certificado"
            }
            cause = cause.cause
        }

        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> "Error de códec (prueba botón Externo)"
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED -> "Formato de stream inválido o caído"
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED -> "Sin conexión con el servidor"
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Timeout de red"
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW -> "Sincronizando ventana en vivo..."
            else -> {
                val rootCause = error.cause
                if (rootCause is IOException) "Error de red (${rootCause.javaClass.simpleName})"
                else "Código ${error.errorCodeName}"
            }
        }
    }
}
