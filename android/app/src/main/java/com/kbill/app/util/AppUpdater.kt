package com.kbill.app.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class AppUpdateInfo(
    val available: Boolean,
    val versionCode: Int,
    val versionName: String,
    val fileSize: Long,
    val updatedAt: String,
    val apkUrl: String,
    val isNewerVersion: Boolean
)

object AppUpdater {

    const val GITHUB_OWNER = "ExpectedNinja"
    const val GITHUB_REPO = "K-Bill"
    const val GITHUB_REPO_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"

    fun currentVersionCode(context: Context): Int {
        return try {
            val pInfo = getPackageInfoCompat(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode
            }
        } catch (_: Exception) {
            1
        }
    }

    fun currentVersionName(context: Context): String {
        return try {
            getPackageInfoCompat(context).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    private fun currentLastUpdateTimeMs(context: Context): Long {
        return try {
            getPackageInfoCompat(context).lastUpdateTime
        } catch (_: Exception) {
            0L
        }
    }

    private fun getPackageInfoCompat(context: Context) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }

    private fun parseIsoTimeMs(raw: String): Long {
        val cleaned = raw.trim().replace(Regex("\\.\\d+(?=[Z+\\-])"), "")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (p in patterns) {
            try {
                val sdf = SimpleDateFormat(p, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    private fun openWithRedirects(urlString: String, connectTimeoutMs: Int, readTimeoutMs: Int): HttpURLConnection {
        var current = urlString
        repeat(5) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("Accept", "application/vnd.github+json, application/json, */*")
                setRequestProperty("User-Agent", "K-Bill-Android")
            }
            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (!loc.isNullOrBlank()) {
                    current = URL(URL(current), loc).toString()
                    return@repeat
                }
            }
            return conn
        }
        return (URL(current).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
        }
    }

    suspend fun checkForUpdate(context: Context): Result<AppUpdateInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val currentCode = currentVersionCode(context)
                val installedMs = currentLastUpdateTimeMs(context)
                val manifestUrl = "$GITHUB_REPO_URL/releases/latest/download/latest.json"

                val conn = openWithRedirects(manifestUrl, 8000, 8000)
                val code = conn.responseCode
                if (code in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    conn.disconnect()
                    val json = JSONObject(body)
                    val remoteVersionCode = json.optInt("versionCode", 1)
                    val remoteVersionName = json.optString("versionName", "1.0.0")
                    val available = json.optBoolean("available", true)
                    val fileSize = json.optLong("fileSize", 0L)
                    val updatedAt = json.optString("updatedAt", "")
                    val rawApkUrl = json.optString("apkUrl", "K-Bill-release.apk")
                    val resolvedApkUrl = if (rawApkUrl.startsWith("https://") || rawApkUrl.startsWith("http://")) {
                        rawApkUrl
                    } else {
                        "$GITHUB_REPO_URL/releases/latest/download/${rawApkUrl.trimStart('/')}"
                    }
                    val remoteMs = parseIsoTimeMs(updatedAt)
                    val newerByVersion = remoteVersionCode > currentCode
                    val newerByTime = remoteVersionCode == currentCode && remoteMs > installedMs + 60_000L
                    return@runCatching AppUpdateInfo(
                        available = available && resolvedApkUrl.isNotBlank(),
                        versionCode = remoteVersionCode,
                        versionName = remoteVersionName,
                        fileSize = fileSize,
                        updatedAt = updatedAt,
                        apkUrl = resolvedApkUrl,
                        isNewerVersion = newerByVersion || newerByTime
                    )
                }
                conn.disconnect()

                // Fallback: GitHub Releases API
                val apiUrl = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
                val apiConn = openWithRedirects(apiUrl, 8000, 8000)
                val apiCode = apiConn.responseCode
                if (apiCode == 404) {
                    apiConn.disconnect()
                    return@runCatching AppUpdateInfo(
                        available = false,
                        versionCode = currentCode,
                        versionName = currentVersionName(context),
                        fileSize = 0L,
                        updatedAt = "",
                        apkUrl = "",
                        isNewerVersion = false
                    )
                }
                if (apiCode !in 200..299) {
                    apiConn.disconnect()
                    throw IllegalStateException("GitHub Releases returned HTTP $apiCode")
                }
                val apiBody = apiConn.inputStream.bufferedReader().use { it.readText() }
                apiConn.disconnect()
                val root = JSONObject(apiBody)
                val assets = root.optJSONArray("assets")
                var bestAsset: JSONObject? = null
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val item = assets.optJSONObject(i) ?: continue
                        val name = item.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            if (bestAsset == null || name.equals("K-Bill-release.apk", ignoreCase = true)) {
                                bestAsset = item
                                if (name.equals("K-Bill-release.apk", ignoreCase = true)) break
                            }
                        }
                    }
                }
                if (bestAsset == null) {
                    return@runCatching AppUpdateInfo(
                        available = false,
                        versionCode = currentCode,
                        versionName = currentVersionName(context),
                        fileSize = 0L,
                        updatedAt = "",
                        apkUrl = "",
                        isNewerVersion = false
                    )
                }
                val fileName = bestAsset.optString("name", "K-Bill-release.apk")
                val size = bestAsset.optLong("size", 0L)
                val updatedOn = bestAsset.optString("updated_at", root.optString("published_at", ""))
                val dlUrl = bestAsset.optString("browser_download_url", "")
                    .ifBlank { "$GITHUB_REPO_URL/releases/latest/download/$fileName" }
                val remoteMs = parseIsoTimeMs(updatedOn)
                AppUpdateInfo(
                    available = true,
                    versionCode = currentCode,
                    versionName = fileName.removeSuffix(".apk"),
                    fileSize = size,
                    updatedAt = updatedOn,
                    apkUrl = dlUrl,
                    isNewerVersion = remoteMs > installedMs + 60_000L
                )
            }
        }

    suspend fun downloadAndInstallApk(
        context: Context,
        apkUrl: String,
        onProgress: (Int) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(updatesDir, "K-Bill-update.apk")
            val conn = openWithRedirects(apkUrl, 12000, 45000)
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                throw IllegalStateException("APK download failed (HTTP $code)")
            }
            val totalBytes = conn.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                        onProgress(pct)
                    }
                }
            }
            conn.disconnect()

            withContext(Dispatchers.Main) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    !context.packageManager.canRequestPackageInstalls()
                ) {
                    val permIntent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(permIntent)
                    throw IllegalStateException("Allow 'Install unknown apps' for K-Bill, then tap Download & Install again.")
                }

                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
            }
        }
    }
}
