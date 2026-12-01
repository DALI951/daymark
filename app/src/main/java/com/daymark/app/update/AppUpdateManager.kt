package com.daymark.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.daymark.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class GitHubReleaseAsset(
    val name: String = "",
    @SerialName("browser_download_url") val downloadUrl: String = ""
)

@Serializable
data class GitHubReleaseResponse(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    val assets: List<GitHubReleaseAsset> = emptyList()
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data object UpToDate : UpdateCheckState
    data class Downloading(val version: String, val progressPercent: Int) : UpdateCheckState
    data class ReadyToInstall(
        val version: String,
        val apkFile: File,
        val features: List<String>
    ) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

class AppUpdateManager(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private val updatesDir: File
        get() = File(context.filesDir, "updates").apply { mkdirs() }

    suspend fun checkAndAutoDownload(
        currentVersion: String = BuildConfig.VERSION_NAME,
        onProgress: (String, Int) -> Unit = { _, _ -> }
    ): UpdateCheckState = withContext(Dispatchers.IO) {
        try {
            val apiUrl = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "DayMark-Android/$currentVersion")
            }

            val code = conn.responseCode
            if (code == 404) {
                return@withContext UpdateCheckState.UpToDate
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckState.Error("Unable to check updates right now (HTTP $code)")
            }

            val bodyStr = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val release = json.decodeFromString<GitHubReleaseResponse>(bodyStr)
            val remoteVersion = release.tagName.removePrefix("v").removePrefix("V")
            if (remoteVersion.isBlank() || !ReleaseNotesParser.isNewerVersion(release.tagName, currentVersion)) {
                return@withContext UpdateCheckState.UpToDate
            }

            val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                ?: return@withContext UpdateCheckState.UpToDate

            val features = ReleaseNotesParser.extractCleanFeatureBullets(release.body).ifEmpty {
                listOf("Performance improvements and bug fixes")
            }

            // Cache APK by version so tapping "Later" never re-downloads
            val cachedApk = File(updatesDir, "daymark-$remoteVersion.apk")
            if (cachedApk.exists() && cachedApk.length() > 100_000L) {
                return@withContext UpdateCheckState.ReadyToInstall(
                    version = remoteVersion,
                    apkFile = cachedApk,
                    features = features
                )
            }

            // Clean older cached APKs
            updatesDir.listFiles()?.forEach { old ->
                if (old.name != cachedApk.name) old.delete()
            }

            val tempFile = File(updatesDir, "daymark-$remoteVersion.apk.tmp")
            val dlConn = (URL(apkAsset.downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "DayMark-Android/$currentVersion")
            }

            if (dlConn.responseCode !in 200..299) {
                dlConn.disconnect()
                return@withContext UpdateCheckState.Error("Failed to download update package")
            }

            val totalBytes = dlConn.contentLengthLong
            dlConn.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var read: Int
                    var lastReported = -1
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastReported && pct % 5 == 0) {
                                lastReported = pct
                                onProgress(remoteVersion, pct)
                            }
                        }
                    }
                }
            }
            dlConn.disconnect()

            if (cachedApk.exists()) cachedApk.delete()
            tempFile.renameTo(cachedApk)

            UpdateCheckState.ReadyToInstall(
                version = remoteVersion,
                apkFile = cachedApk,
                features = features
            )
        } catch (e: Exception) {
            UpdateCheckState.Error(e.message ?: "Could not check for updates")
        }
    }

    fun installApk(apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }
}
