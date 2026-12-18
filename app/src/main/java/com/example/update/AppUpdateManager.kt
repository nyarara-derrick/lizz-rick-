package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

data class GitHubReleaseUpdate(
    val tagName: String,
    val remoteBuildNumber: Int,
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long = 0L
)

sealed interface AppUpdateUiState {
    data object Hidden : AppUpdateUiState

    data class Available(
        val release: GitHubReleaseUpdate
    ) : AppUpdateUiState

    data class NeedsInstallPermission(
        val release: GitHubReleaseUpdate
    ) : AppUpdateUiState

    data class Downloading(
        val release: GitHubReleaseUpdate,
        val progress: Float?,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateUiState

    data class Error(
        val release: GitHubReleaseUpdate,
        val message: String
    ) : AppUpdateUiState
}

open class AppUpdateManager(
    private val context: Context
) {

    companion object {
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val MAX_REDIRECTS = 5
        private const val UPDATES_SUBDIR = "updates"
        private const val UPDATE_APK_FILENAME = "us-update.apk"
        private val BUILD_TAG_REGEX = Regex("(?i)build[_-]?(\\d+)")
        private val SEMVER_LAST_NUM_REGEX = Regex("^v?\\d+(?:\\.\\d+)*\\.(\\d+)$")
        private val PLAIN_INT_REGEX = Regex("^(\\d+)$")

        fun parseBuildNumber(tagName: String): Int? {
            val clean = tagName.trim()
            if (clean.isEmpty()) return null
            BUILD_TAG_REGEX.find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }
            SEMVER_LAST_NUM_REGEX.find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }
            PLAIN_INT_REGEX.find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }
            return null
        }

        fun isUpdateNewer(remoteBuildNumber: Int, currentVersionCode: Int): Boolean {
            return remoteBuildNumber > currentVersionCode
        }

        fun parseGitHubReleaseJson(
            jsonString: String,
            currentVersionCode: Int
        ): GitHubReleaseUpdate? {
            return runCatching {
                val root = JSONObject(jsonString)
                if (root.optBoolean("draft", false)) return@runCatching null

                val tagName = root.optString("tag_name", "").trim()
                val remoteBuild = parseBuildNumber(tagName) ?: return@runCatching null
                if (!isUpdateNewer(remoteBuild, currentVersionCode)) return@runCatching null

                val assets = root.optJSONArray("assets") ?: return@runCatching null
                var apkUrl: String? = null
                var apkSize = 0L
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name", "").trim()
                    val contentType = asset.optString("content_type", "").trim()
                    val downloadUrl = asset.optString("browser_download_url", "").trim()
                    val looksLikeApk = assetName.endsWith(".apk", ignoreCase = true) ||
                        contentType.equals("application/vnd.android.package-archive", ignoreCase = true) ||
                        downloadUrl.endsWith(".apk", ignoreCase = true)
                    if (looksLikeApk && downloadUrl.startsWith("https://")) {
                        apkUrl = downloadUrl
                        apkSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                        break
                    }
                }
                val resolvedApkUrl = apkUrl ?: return@runCatching null

                val versionTitle = root.optString("name", "").trim()
                    .ifBlank { "1.0.$remoteBuild" }
                val rawBody = root.optString("body", "").trim()
                val notes = if (rawBody.isNotBlank()) {
                    rawBody.take(1200)
                } else {
                    "New build ($tagName) is ready to install."
                }

                GitHubReleaseUpdate(
                    tagName = tagName,
                    remoteBuildNumber = remoteBuild,
                    versionName = versionTitle,
                    releaseNotes = notes,
                    apkDownloadUrl = resolvedApkUrl,
                    apkSizeBytes = apkSize
                )
            }.getOrNull()
        }
    }

    open suspend fun checkForLatestUpdate(
        repoSlug: String = BuildConfig.GITHUB_REPO,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): GitHubReleaseUpdate? = withContext(Dispatchers.IO) {
        val cleanRepo = repoSlug.trim().trim('/')
        if (!cleanRepo.contains('/')) return@withContext null

        runCatching {
            val apiUrl = URL("https://api.github.com/repos/$cleanRepo/releases/latest")
            val connection = (apiUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Us-Android-App")
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) return@runCatching null
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                parseGitHubReleaseJson(body, currentVersionCode)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    open suspend fun downloadApk(
        apkDownloadUrl: String,
        expectedSizeBytes: Long = 0L,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).apply {
                if (!exists()) mkdirs()
            }
            val tempFile = File(updatesDir, "$UPDATE_APK_FILENAME.part").apply {
                if (exists()) delete()
            }
            val targetFile = File(updatesDir, UPDATE_APK_FILENAME)

            val connection = openFollowingRedirects(apkDownloadUrl)
            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    error("Download failed with HTTP $code")
                }
                val contentLength = connection.contentLengthLong
                    .takeIf { it > 0L }
                    ?: expectedSizeBytes.coerceAtLeast(0L)

                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)
                var lastReportedAt = 0L
                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastReportedAt >= 80L || (contentLength > 0L && downloaded >= contentLength)) {
                                lastReportedAt = now
                                onProgress(downloaded, contentLength)
                            }
                        }
                        output.flush()
                    }
                }
                if (downloaded <= 0L) {
                    error("Downloaded APK file is empty.")
                }
                onProgress(downloaded, contentLength.coerceAtLeast(downloaded))
                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                targetFile
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun openFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS + 1) {
            val url = URL(currentUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", "Us-Android-App")
                setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive")
            }
            val code = conn.responseCode
            if (code in setOf(
                    HttpURLConnection.HTTP_MOVED_PERM,
                    HttpURLConnection.HTTP_MOVED_TEMP,
                    HttpURLConnection.HTTP_SEE_OTHER,
                    307,
                    308
                )
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    error("Redirect response missing Location header")
                }
                currentUrl = URL(url, location).toString()
            } else {
                return conn
            }
        }
        error("Too many redirects while downloading APK")
    }

    open fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createManageUnknownSourcesIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    open fun createInstallApkIntent(apkFile: File): Intent {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
