package com.zuekotv.app.data.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.zuekotv.app.BuildConfig
import com.zuekotv.app.data.model.UpdateReleaseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class AppUpdater(
    private val context: Context,
    private val httpClient: OkHttpClient
) {

    suspend fun checkLatestRelease(): Result<UpdateReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val body = fetchReleaseJson(BuildConfig.GITHUB_RELEASES_URL)
                ?: fetchReleaseJson(BuildConfig.GITHUB_ROLLING_LATEST_URL)
                ?: throw IllegalStateException("No se pudo conectar con GitHub Releases")

            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "1.0.0")
            val releaseName = json.optString("name", tagName)
            val notes = json.optString("body", "Mejoras de rendimiento y estabilidad en ZUEKO TV.")

            val versionCandidate = extractSemVer(tagName)
                ?: extractSemVer(releaseName)
                ?: extractSemVer(notes)
                ?: BuildConfig.VERSION_NAME

            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name")
                    val dl = a.optString("browser_download_url")
                    if (name.equals("ZUEKO-TV.apk", ignoreCase = true)) {
                        apkUrl = dl
                        apkSize = a.optLong("size", 0L)
                        break
                    } else if (name.endsWith(".apk", ignoreCase = true) && apkUrl.isBlank()) {
                        apkUrl = dl
                        apkSize = a.optLong("size", 0L)
                    }
                }
            }
            if (apkUrl.isBlank()) {
                apkUrl = "https://github.com/condechamu-lgtm/zueko-tv/releases/download/latest/ZUEKO-TV.apk"
            }

            val isNewer = isRemoteVersionNewer(
                current = BuildConfig.VERSION_NAME,
                remote = versionCandidate
            ) && apkUrl.isNotBlank()

            UpdateReleaseInfo(
                tagName = tagName,
                versionClean = versionCandidate,
                releaseName = releaseName,
                releaseNotes = notes,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSize,
                isNewer = isNewer
            )
        }
    }

    private fun fetchReleaseJson(endpoint: String): String? {
        val req = Request.Builder()
            .url(endpoint)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "ZuekoTV-Updater/${BuildConfig.VERSION_NAME}")
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }

    suspend fun downloadApk(
        downloadUrl: String,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val tempApk = File(updatesDir, "ZUEKO-TV.apk.part")
            val targetApk = File(updatesDir, "ZUEKO-TV.apk")

            val req = Request.Builder()
                .url(downloadUrl)
                .header("User-Agent", "ZuekoTV-Updater/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Error descargando APK (HTTP ${resp.code})")
                }
                val body = resp.body ?: throw IllegalStateException("Archivo APK vacío")
                val totalBytes = body.contentLength()

                body.byteStream().use { input ->
                    FileOutputStream(tempApk).use { output ->
                        val buffer = ByteArray(32_768)
                        var downloaded = 0L
                        var lastReported = -1
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastReported) {
                                    lastReported = pct
                                    onProgress(pct)
                                }
                            }
                        }
                        output.flush()
                    }
                }
            }
            if (targetApk.exists()) targetApk.delete()
            if (!tempApk.renameTo(targetApk)) {
                tempApk.copyTo(targetApk, overwrite = true)
                tempApk.delete()
            }
            onProgress(100)
            targetApk
        }
    }

    fun launchPackageInstaller(apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(permIntent)
                return false
            }
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )

        // In-place update using identical permanent zueko-fixed.jks signature & applicationId:
        // replaces APK cleanly without ever uninstalling or touching Room DB, DataStore, M3U lists, or custom_backgrounds.
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
            putExtra(Intent.EXTRA_INSTALLER_PACKAGE_NAME, context.packageName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }

    private fun extractSemVer(text: String): String? {
        val m = Regex("""\bv?(\d+\.\d+(?:\.\d+)?)\b""").find(text)
        return m?.groupValues?.getOrNull(1)
    }

    fun isRemoteVersionNewer(current: String, remote: String): Boolean {
        val curParts = current.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val remParts = remote.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(curParts.size, remParts.size)
        for (i in 0 until maxLen) {
            val c = curParts.getOrElse(i) { 0 }
            val r = remParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
