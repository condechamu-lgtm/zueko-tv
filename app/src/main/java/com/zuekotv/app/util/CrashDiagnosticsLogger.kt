package com.zuekotv.app.util

import android.content.Context
import android.os.Build
import com.zuekotv.app.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * v1.3.1 — Ultra-light uncaught crash recorder (`filesDir/last_crash.txt`).
 *
 * Installed first in `ZuekoApplication.onCreate()`. Saves the stacktrace synchronously inside
 * `runCatching` and immediately delegates to the previous system handler. Surfaced in:
 *  - Ajustes → Doctor Zueko AI
 *  - Puente QR Web (`GET /api/crash-log`)
 */
object CrashDiagnosticsLogger {

    const val CRASH_FILE_NAME = "last_crash.txt"
    const val MAX_CRASH_CHARS = 16_000

    private val installed = AtomicBoolean(false)
    private val handlingCrash = AtomicBoolean(false)

    fun install(context: Context) {
        if (!installed.compareAndSet(false, true)) return
        val filesDir = runCatching { context.applicationContext.filesDir }.getOrNull() ?: return
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (handlingCrash.compareAndSet(false, true)) {
                runCatching {
                    val deviceSummary = runCatching {
                        "${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
                    }.getOrDefault("Android Device")
                    val report = formatCrashReport(
                        threadName = thread?.name ?: "unknown",
                        throwable = throwable,
                        versionName = BuildConfig.VERSION_NAME,
                        versionCode = BuildConfig.VERSION_CODE,
                        deviceSummary = deviceSummary
                    )
                    writeLastCrash(filesDir, report)
                }
            }
            if (previousHandler != null) {
                previousHandler.uncaughtException(thread, throwable)
            }
        }
    }

    fun formatCrashReport(
        threadName: String,
        throwable: Throwable,
        versionName: String = BuildConfig.VERSION_NAME,
        versionCode: Int = BuildConfig.VERSION_CODE,
        deviceSummary: String = "Android",
        timestampMs: Long = System.currentTimeMillis()
    ): String {
        val dateText = runCatching {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date(timestampMs))
        }.getOrDefault(timestampMs.toString())

        val sw = StringWriter(2048)
        PrintWriter(sw).use { pw ->
            throwable.printStackTrace(pw)
        }
        val stack = sw.toString()

        val full = buildString(stack.length + 256) {
            appendLine("=== ZUEKO TV CRASH REPORT ===")
            appendLine("Fecha: $dateText")
            appendLine("Versión: v$versionName (code $versionCode)")
            appendLine("Dispositivo: $deviceSummary")
            appendLine("Hilo: $threadName")
            appendLine("Excepción: ${throwable.javaClass.name}: ${throwable.message.orEmpty()}")
            appendLine("--- Stacktrace ---")
            append(stack)
        }
        return if (full.length <= MAX_CRASH_CHARS) full else full.take(MAX_CRASH_CHARS) + "\n...[truncado]"
    }

    fun writeLastCrash(filesDir: File, reportText: String) {
        runCatching {
            if (!filesDir.exists()) filesDir.mkdirs()
            File(filesDir, CRASH_FILE_NAME).writeText(reportText, Charsets.UTF_8)
        }
    }

    fun readLastCrash(filesDir: File): String = runCatching {
        val f = File(filesDir, CRASH_FILE_NAME)
        if (!f.exists() || !f.isFile) return@runCatching ""
        val text = f.readText(Charsets.UTF_8).trim()
        if (text.length <= MAX_CRASH_CHARS) text else text.take(MAX_CRASH_CHARS)
    }.getOrDefault("")

    fun clearLastCrash(filesDir: File) {
        runCatching {
            val f = File(filesDir, CRASH_FILE_NAME)
            if (f.exists()) {
                f.writeText("", Charsets.UTF_8)
            }
        }
    }
}
