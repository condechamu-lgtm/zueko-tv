package com.zuekotv.app.ui.components

import android.content.Context
import android.os.Process
import android.os.SystemClock
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuekotv.app.data.model.WeatherConditionKind
import com.zuekotv.app.data.model.WeatherInfo
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoEmerald
import com.zuekotv.app.ui.theme.ZuekoSky
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import com.zuekotv.app.ui.theme.ZuekoViolet
import com.zuekotv.app.util.BestUrlSelectorEngine
import com.zuekotv.app.util.SmartCacheCleaner
import com.zuekotv.app.util.SmartCacheUsageSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
data class IsolatedTelemetrySnapshot(
    val availRamMb: Long = 0L,
    val totalRamMb: Long = 0L,
    val freeDiskMb: Long = 0L,
    val cpuUsagePercent: Int = 0,
    val coilCacheMbText: String = "0.0 MB",
    val torrentBufferMbText: String = "0.0 MB"
) {
    fun formatCompactLine(): String {
        return "RAM libre: $availRamMb/$totalRamMb MB • CPU: ${cpuUsagePercent}% • Caché: $coilCacheMbText • Torrents: $torrentBufferMbText"
    }
}

/**
 * Pure, SELinux-safe telemetry sampler for Android TV & Mobile.
 * Computes normalized process CPU % from elapsed CPU time vs wall-clock delta and reads RAM/Cache on Dispatchers.IO.
 */
object SystemLiveTelemetrySampler {

    fun computeNormalizedCpuPercent(
        deltaCpuMs: Long,
        deltaWallMs: Long,
        coreCount: Int
    ): Int {
        if (deltaWallMs <= 0L || deltaCpuMs <= 0L) return 0
        val safeCores = coreCount.coerceAtLeast(1)
        val rawPct = (deltaCpuMs.toDouble() / (deltaWallMs.toDouble() * safeCores.toDouble())) * 100.0
        return rawPct.roundToInt().coerceIn(0, 100)
    }

    suspend fun sampleOnIo(
        context: Context,
        reportedTorrentBytes: Long,
        prevCpuMs: Long,
        prevWallMs: Long
    ): Triple<IsolatedTelemetrySnapshot, Long, Long> = withContext(Dispatchers.IO) {
        val nowCpuMs = runCatching { Process.getElapsedCpuTime() }.getOrDefault(0L)
        val nowWallMs = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
        val cores = runCatching { Runtime.getRuntime().availableProcessors() }.getOrDefault(4)

        val cpuPct = if (prevWallMs > 0L && nowWallMs > prevWallMs) {
            computeNormalizedCpuPercent(
                deltaCpuMs = (nowCpuMs - prevCpuMs).coerceAtLeast(0L),
                deltaWallMs = nowWallMs - prevWallMs,
                coreCount = cores
            )
        } else {
            0
        }

        val cacheSnap = runCatching {
            SmartCacheCleaner.measureUsage(context, reportedTorrentBytes)
        }.getOrDefault(SmartCacheUsageSnapshot())

        val health = runCatching {
            BestUrlSelectorEngine.readDeviceHealthTelemetry(context)
        }.getOrNull()

        val snapshot = IsolatedTelemetrySnapshot(
            availRamMb = health?.availRamMb ?: 0L,
            totalRamMb = health?.totalRamMb ?: 0L,
            freeDiskMb = health?.freeDiskMb ?: 0L,
            cpuUsagePercent = cpuPct,
            coilCacheMbText = cacheSnap.coilImageCacheMbText,
            torrentBufferMbText = cacheSnap.torrentBufferMbText
        )
        Triple(snapshot, nowCpuMs, nowWallMs)
    }
}

/**
 * Completely isolated live clock + weather capsule for TopStatusBar.
 * Minute ticks recompose ONLY this leaf Composable — NEVER TopStatusBar, navigation tabs, or lists.
 */
@Composable
fun IsolatedLiveClockAndWeatherPill(
    weatherInfo: WeatherInfo?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            val delayToNextMinute = (60_000L - (nowMs % 60_000L)).coerceIn(1_000L, 60_000L)
            delay(delayToNextMinute)
        }
    }

    val is24Hour = DateFormat.is24HourFormat(context)
    val esLocale = remember { Locale("es", "ES") }
    val timeText = remember(nowMs / 60_000L, is24Hour) {
        val pattern = if (is24Hour) "HH:mm" else "h:mm a"
        SimpleDateFormat(pattern, esLocale).format(Date(nowMs))
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xDD0D1224))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        ZuekoViolet.copy(alpha = 0.55f),
                        ZuekoSky.copy(alpha = 0.65f)
                    )
                ),
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = timeText,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.5.sp,
            maxLines = 1,
            softWrap = false
        )

        if (weatherInfo != null) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(13.dp)
                    .background(Color.White.copy(alpha = 0.22f))
            )
            val (wIcon, wTint) = when (weatherInfo.condition) {
                WeatherConditionKind.SUN -> ZuekoIcons.WeatherSun to ZuekoAmber
                WeatherConditionKind.NIGHT -> ZuekoIcons.WeatherNight to ZuekoViolet
                WeatherConditionKind.CLOUD -> ZuekoIcons.WeatherCloud to ZuekoSky
                WeatherConditionKind.RAIN -> ZuekoIcons.WeatherRain to ZuekoCyan
                WeatherConditionKind.SNOW -> ZuekoIcons.WeatherSnow to Color.White
            }
            Icon(
                imageVector = wIcon,
                contentDescription = null,
                tint = wTint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "${weatherInfo.temperatureC}°C",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Isolated compact header clock badge for SettingsScreen.
 * Updates once per minute in its own leaf scope without touching parent layouts.
 */
@Composable
fun IsolatedCompactClockBadge(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            val waitMs = (60_000L - (nowMs % 60_000L)).coerceIn(1_000L, 60_000L)
            delay(waitMs)
        }
    }

    val is24Hour = DateFormat.is24HourFormat(context)
    val esLocale = remember { Locale("es", "ES") }
    val timeText = remember(nowMs / 60_000L, is24Hour) {
        val pattern = if (is24Hour) "HH:mm" else "h:mm a"
        SimpleDateFormat(pattern, esLocale).format(Date(nowMs))
    }

    Box(
        modifier = modifier
            .widthIn(min = 66.dp)
            .height(22.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0x880B1022))
            .border(1.dp, ZuekoSky.copy(alpha = 0.40f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = timeText,
            color = ZuekoSky,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Isolated standalone live telemetry strip (`RAM libre`, `CPU`, `Caché`, `Torrents`).
 * Periodic updates run on Dispatchers.IO inside this leaf Composable and NEVER recompose parent screens or lists.
 */
@Composable
fun IsolatedSystemTelemetryBar(
    reportedTorrentBytes: Long,
    refreshTick: Int = 0,
    pollIntervalMs: Long = 5_000L,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var telemetry by remember { mutableStateOf(IsolatedTelemetrySnapshot()) }

    LaunchedEffect(reportedTorrentBytes, refreshTick) {
        if (refreshTick > 0) delay(400L)
        var lastCpuMs = runCatching { Process.getElapsedCpuTime() }.getOrDefault(0L)
        var lastWallMs = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
        // Initial immediate sample + brief 350ms CPU delta window
        val (firstSnap, c0, w0) = SystemLiveTelemetrySampler.sampleOnIo(
            context = context,
            reportedTorrentBytes = reportedTorrentBytes,
            prevCpuMs = lastCpuMs,
            prevWallMs = lastWallMs
        )
        telemetry = firstSnap
        lastCpuMs = c0
        lastWallMs = w0

        delay(350L)
        val (secondSnap, c1, w1) = SystemLiveTelemetrySampler.sampleOnIo(
            context = context,
            reportedTorrentBytes = reportedTorrentBytes,
            prevCpuMs = lastCpuMs,
            prevWallMs = lastWallMs
        )
        telemetry = secondSnap
        lastCpuMs = c1
        lastWallMs = w1

        if (pollIntervalMs > 0L) {
            while (true) {
                delay(pollIntervalMs)
                val (nextSnap, cn, wn) = SystemLiveTelemetrySampler.sampleOnIo(
                    context = context,
                    reportedTorrentBytes = reportedTorrentBytes,
                    prevCpuMs = lastCpuMs,
                    prevWallMs = lastWallMs
                )
                if (nextSnap != telemetry) {
                    telemetry = nextSnap
                }
                lastCpuMs = cn
                lastWallMs = wn
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = telemetry.formatCompactLine(),
            fontSize = 11.5.sp,
            color = ZuekoEmerald,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Isolated telemetry details block for Doctor Zueko AI (`Ajustes` & `Centro Zueko AI`).
 */
@Composable
fun IsolatedDoctorLiveMetricsSummary(
    reportedTorrentBytes: Long,
    refreshTick: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var telemetry by remember { mutableStateOf(IsolatedTelemetrySnapshot()) }

    LaunchedEffect(reportedTorrentBytes, refreshTick) {
        if (refreshTick > 0) delay(400L)
        var lastCpuMs = runCatching { Process.getElapsedCpuTime() }.getOrDefault(0L)
        var lastWallMs = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
        delay(250L)
        val (snap, c1, w1) = SystemLiveTelemetrySampler.sampleOnIo(
            context = context,
            reportedTorrentBytes = reportedTorrentBytes,
            prevCpuMs = lastCpuMs,
            prevWallMs = lastWallMs
        )
        telemetry = snap
        lastCpuMs = c1
        lastWallMs = w1

        while (true) {
            delay(5_000L)
            val (nextSnap, cn, wn) = SystemLiveTelemetrySampler.sampleOnIo(
                context = context,
                reportedTorrentBytes = reportedTorrentBytes,
                prevCpuMs = lastCpuMs,
                prevWallMs = lastWallMs
            )
            if (nextSnap != telemetry) {
                telemetry = nextSnap
            }
            lastCpuMs = cn
            lastWallMs = wn
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Monitor en tiempo real: RAM libre ${telemetry.availRamMb}/${telemetry.totalRamMb} MB • CPU ${telemetry.cpuUsagePercent}% • Disco libre ${telemetry.freeDiskMb} MB",
            color = ZuekoSky,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "• Caché de imágenes (Coil): ${telemetry.coilCacheMbText}   • Buffers temporales de torrents: ${telemetry.torrentBufferMbText}",
            color = ZuekoEmerald,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "Borra únicamente archivos temporales en caché sin tocar perfiles, favoritos, fondos propios, complementos Stremio ni listas M3U.",
            color = ZuekoTextSecondary,
            fontSize = 11.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
