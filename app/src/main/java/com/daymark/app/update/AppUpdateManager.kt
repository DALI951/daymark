package com.daymark.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import com.daymark.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class GitHubReleaseAsset(
    val name: String = "",
    val size: Long = 0L,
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
    data class Downloading(
        val version: String,
        val features: List<String>,
        val progressPercent: Int
    ) : UpdateCheckState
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
        get() = File(context.cacheDir, "updates").apply { mkdirs() }

    private fun apkFileFor(version: String): File {
        val safe = version.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(updatesDir, "DayMark-$safe.apk")
    }

    private fun isValidApkFile(file: File, expectedSizeBytes: Long): Boolean {
        if (!file.exists() || file.length() < 100_000L) return false
        if (expectedSizeBytes > 0L && file.length() != expectedSizeBytes) return false
        // Verify APK is a valid ZIP archive (magic bytes "PK\x03\x04")
        return runCatching {
            file.inputStream().use { input ->
                val header = ByteArray(4)
                input.read(header) == 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    private fun openFollowingRedirects(startUrl: String, userAgent: String, accept: String? = null): HttpURLConnection {
        var currentUrl = startUrl
        var redirects = 0
        while (redirects < 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", userAgent)
                if (accept != null && redirects == 0) {
                    setRequestProperty("Accept", accept)
                }
            }
            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) error("Redirect without Location header")
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
            } else {
                return conn
            }
        }
        error("Too many HTTP redirects while downloading update")
    }

    suspend fun checkAndAutoDownload(
        currentVersion: String = BuildConfig.VERSION_NAME,
        onState: (UpdateCheckState) -> Unit = {}
    ): UpdateCheckState = withContext(Dispatchers.IO) {
        try {
            val userAgent = "DayMark-Android/$currentVersion"
            val apiUrl = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"
            val conn = openFollowingRedirects(apiUrl, userAgent, accept = "application/vnd.github+json")
            val code = conn.responseCode
            if (code == 404) {
                conn.disconnect()
                return@withContext UpdateCheckState.UpToDate
            }
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext UpdateCheckState.Error("Unable to check updates (HTTP $code)")
            }

            val bodyStr = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val release = json.decodeFromString<GitHubReleaseResponse>(bodyStr)
            val remoteVersion = release.tagName.trim().removePrefix("v").removePrefix("V")
            if (remoteVersion.isBlank() || !ReleaseNotesParser.isNewerVersion(release.tagName, currentVersion)) {
                return@withContext UpdateCheckState.UpToDate
            }

            val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                ?: return@withContext UpdateCheckState.UpToDate

            val features = ReleaseNotesParser.extractCleanFeatureBullets(release.body).ifEmpty {
                listOf("New improvements, UI refinements, and bug fixes")
            }

            // Cache APK by version so tapping "Later" never re-downloads
            val cachedApk = apkFileFor(remoteVersion)
            if (isValidApkFile(cachedApk, apkAsset.size)) {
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

            onState(UpdateCheckState.Downloading(remoteVersion, features, 0))

            val tempFile = File(updatesDir, "${cachedApk.name}.part")
            if (tempFile.exists()) tempFile.delete()

            val dlConn = openFollowingRedirects(apkAsset.downloadUrl, userAgent)
            val dlCode = dlConn.responseCode
            if (dlCode !in 200..299) {
                dlConn.disconnect()
                return@withContext UpdateCheckState.Error("Update download failed (HTTP $dlCode)")
            }

            val totalBytes = dlConn.contentLengthLong.takeIf { it > 0L } ?: apkAsset.size
            dlConn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var read: Int
                    var lastReported = -1
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastReported && (pct % 4 == 0 || pct == 100)) {
                                lastReported = pct
                                onState(UpdateCheckState.Downloading(remoteVersion, features, pct))
                            }
                        }
                    }
                    output.flush()
                }
            }
            dlConn.disconnect()

            if (!isValidApkFile(tempFile, apkAsset.size)) {
                tempFile.delete()
                return@withContext UpdateCheckState.Error("Downloaded update package was incomplete")
            }

            if (cachedApk.exists()) cachedApk.delete()
            if (!tempFile.renameTo(cachedApk)) {
                tempFile.copyTo(cachedApk, overwrite = true)
                tempFile.delete()
            }

            UpdateCheckState.ReadyToInstall(
                version = remoteVersion,
                apkFile = cachedApk,
                features = features
            )
        } catch (e: Exception) {
            UpdateCheckState.Error(e.message ?: "Could not check for updates")
        }
    }

    /**
     * Installs the cached APK. Returns true if installer launched, or false if the user
     * was sent to Android Settings to grant "Install unknown apps" permission first.
     */
    fun installApk(apkFile: File): Boolean {
        if (!apkFile.exists()) {
            Toast.makeText(context, "Update file missing — please tap Check for Updates", Toast.LENGTH_LONG).show()
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            Toast.makeText(
                context,
                "Allow 'Install unknown apps' for DayMark, then return to install.",
                Toast.LENGTH_LONG
            ).show()
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return false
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
        return true
    }
}
