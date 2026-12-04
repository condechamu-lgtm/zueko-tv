package com.zuekotv.app.data.weather

import com.zuekotv.app.data.model.WeatherConditionKind
import com.zuekotv.app.data.model.WeatherInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class WeatherService(baseClient: OkHttpClient) {

    private data class IpGeoPoint(
        val latitude: Double,
        val longitude: Double,
        val city: String
    )

    private val client: OkHttpClient = baseClient.newBuilder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val mutex = Mutex()
    @Volatile
    private var memoryCache: WeatherInfo? = null

    suspend fun getWeatherCached(
        persistedCache: WeatherInfo?,
        nowMs: Long = System.currentTimeMillis(),
        onSaveCache: suspend (WeatherInfo) -> Unit
    ): WeatherInfo? = mutex.withLock {
        val mem = memoryCache
        if (mem != null && isCacheFresh(mem.fetchedAtMs, nowMs)) {
            return@withLock mem
        }
        if (persistedCache != null && isCacheFresh(persistedCache.fetchedAtMs, nowMs)) {
            memoryCache = persistedCache
            return@withLock persistedCache
        }

        val fresh = fetchCurrentWeatherFromIp(nowMs)
        if (fresh != null) {
            memoryCache = fresh
            runCatching { onSaveCache(fresh) }
            return@withLock fresh
        }

        null
    }

    private suspend fun fetchCurrentWeatherFromIp(nowMs: Long): WeatherInfo? = withContext(Dispatchers.IO) {
        val geo = fetchGeoJs() ?: fetchIpWhoIs() ?: fetchIpApiCo() ?: return@withContext null
        val url = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,is_day&timezone=auto",
            geo.latitude,
            geo.longitude
        )

        val body = httpGet(url) ?: return@withContext null
        runCatching {
            val root = JSONObject(body)
            val current = root.optJSONObject("current") ?: return@runCatching null
            if (!current.has("temperature_2m")) return@runCatching null
            val tempC = current.optDouble("temperature_2m", Double.NaN)
            if (tempC.isNaN()) return@runCatching null

            val code = current.optInt("weather_code", 0)
            val isDay = current.optInt("is_day", 1) == 1
            WeatherInfo(
                temperatureC = tempC.roundToInt(),
                city = geo.city,
                condition = mapWeatherCondition(code, isDay),
                fetchedAtMs = nowMs
            )
        }.getOrNull()
    }

    private fun fetchGeoJs(): IpGeoPoint? = runCatching {
        val raw = httpGet("https://get.geojs.io/v1/ip/geo.json") ?: return null
        val json = JSONObject(raw)
        val lat = json.optString("latitude").toDoubleOrNull() ?: return null
        val lon = json.optString("longitude").toDoubleOrNull() ?: return null
        val city = json.optString("city").trim()
            .ifBlank { json.optString("region").trim() }
            .ifBlank { json.optString("country").trim() }
        IpGeoPoint(lat, lon, city)
    }.getOrNull()

    private fun fetchIpWhoIs(): IpGeoPoint? = runCatching {
        val raw = httpGet("https://ipwho.is/") ?: return null
        val json = JSONObject(raw)
        if (!json.optBoolean("success", true)) return null
        val lat = json.optDouble("latitude", Double.NaN)
        val lon = json.optDouble("longitude", Double.NaN)
        if (lat.isNaN() || lon.isNaN()) return null
        val city = json.optString("city").trim()
            .ifBlank { json.optString("region").trim() }
            .ifBlank { json.optString("country").trim() }
        IpGeoPoint(lat, lon, city)
    }.getOrNull()

    private fun fetchIpApiCo(): IpGeoPoint? = runCatching {
        val raw = httpGet("https://ipapi.co/json/") ?: return null
        val json = JSONObject(raw)
        val lat = json.optDouble("latitude", Double.NaN)
        val lon = json.optDouble("longitude", Double.NaN)
        if (lat.isNaN() || lon.isNaN()) return null
        val city = json.optString("city").trim()
            .ifBlank { json.optString("region").trim() }
            .ifBlank { json.optString("country_name").trim() }
        IpGeoPoint(lat, lon, city)
    }.getOrNull()

    private fun httpGet(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "ZuekoTV/1.0.3")
            .header("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string()
        }
    }.getOrNull()

    companion object {
        const val CACHE_TTL_MS: Long = 30L * 60L * 1000L // 30 minutes

        fun isCacheFresh(fetchedAtMs: Long, nowMs: Long): Boolean {
            return fetchedAtMs > 0L && (nowMs - fetchedAtMs) in 0L..CACHE_TTL_MS
        }

        fun mapWeatherCondition(weatherCode: Int, isDay: Boolean): WeatherConditionKind {
            return when (weatherCode) {
                0, 1 -> if (isDay) WeatherConditionKind.SUN else WeatherConditionKind.NIGHT
                2, 3, 45, 48 -> WeatherConditionKind.CLOUD
                in 71..77, 85, 86 -> WeatherConditionKind.SNOW
                in 51..67, in 80..82, in 95..99 -> WeatherConditionKind.RAIN
                else -> if (isDay) WeatherConditionKind.CLOUD else WeatherConditionKind.NIGHT
            }
        }
    }
}
