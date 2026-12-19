package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val releaseNotes: String,
    val commitSha: String = "",
    val publishedAt: String = "",
    val sha256: String = "",
)

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data object UpToDate : UpdateStatus
    data class Available(val info: AppUpdateInfo) : UpdateStatus
    data class Downloading(
        val info: AppUpdateInfo,
        val progress: Float,
        val downloadedMb: Float,
        val totalMb: Float,
    ) : UpdateStatus
    data class NeedsInstallPermission(
        val info: AppUpdateInfo,
        val apkFile: File,
    ) : UpdateStatus
    data class ReadyToInstall(
        val info: AppUpdateInfo,
        val apkFile: File,
    ) : UpdateStatus
    data class Error(val message: String) : UpdateStatus
}

data class UpdateUiState(
    val configuredRepo: String = "",
    val currentVersionName: String = BuildConfig.VERSION_NAME,
    val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    val status: UpdateStatus = UpdateStatus.Idle,
    val dismissedVersionCode: Int? = null,
)

/**
 * Lightweight, zero-dependency HTTPS in-app updater targeting the repo's moving `latest` GitHub Release.
 * - Reads `version.json` directly from `releases/download/latest/version.json` (no API rate limit).
 * - Falls back to GitHub Releases REST API (`repos/<owner>/<repo>/releases/tags/latest`) if needed.
 * - Streams APK to `cacheDir/updates/BoardSync-latest.apk`, verifies optional SHA-256, and opens Android's installer.
 */
class AppUpdateManager(private val context: Context) {
    companion object {
        private const val PREFS_NAME = "boardsync_updater"
        private const val KEY_REPO = "github_repo"
        private const val KEY_LAST_SHA = "last_installed_sha"
        private const val UPDATE_DIR = "updates"
        private const val APK_FILE_NAME = "BoardSync-latest.apk"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 20_000
        private val REPO_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(
        UpdateUiState(configuredRepo = loadEffectiveRepo())
    )
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    init {
        cleanupStaleApks()
    }

    private fun loadEffectiveRepo(): String {
        val saved = prefs.getString(KEY_REPO, null)?.trim().orEmpty()
        if (saved.isNotEmpty()) return saved
        return BuildConfig.UPDATE_REPO.trim()
    }

    fun setRepository(rawRepo: String): Boolean {
        val normalized = normalizeRepo(rawRepo)
        if (normalized == null) {
            _state.update { it.copy(status = UpdateStatus.Error("Use format owner/repository (e.g. anant/BoardSync)")) }
            return false
        }
        prefs.edit().putString(KEY_REPO, normalized).apply()
        _state.update {
            it.copy(
                configuredRepo = normalized,
                dismissedVersionCode = null,
                status = UpdateStatus.Idle,
            )
        }
        return true
    }

    fun normalizeRepo(input: String): String? {
        val trimmed = input.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        return if (REPO_REGEX.matches(trimmed)) trimmed else null
    }

    fun dismissUpdateBanner() {
        val availableCode = (_state.value.status as? UpdateStatus.Available)?.info?.versionCode ?: return
        _state.update { it.copy(dismissedVersionCode = availableCode) }
    }

    fun clearStatusError() {
        if (_state.value.status is UpdateStatus.Error) {
            _state.update { it.copy(status = UpdateStatus.Idle) }
        }
    }

    suspend fun checkForUpdates(silentIfUnconfigured: Boolean = false) {
        val repo = _state.value.configuredRepo.trim()
        if (repo.isEmpty()) {
            if (!silentIfUnconfigured) {
                _state.update {
                    it.copy(status = UpdateStatus.Error("Set your GitHub repo (owner/repo) in Settings to enable updates."))
                }
            }
            return
        }
        _state.update { it.copy(status = UpdateStatus.Checking) }

        withContext(Dispatchers.IO) {
            runCatching {
                fetchFromVersionManifest(repo) ?: fetchFromGitHubApi(repo)
            }.onSuccess { info ->
                if (info == null) {
                    if (!silentIfUnconfigured) {
                        _state.update { it.copy(status = UpdateStatus.Error("No 'latest' APK release found for $repo yet.")) }
                    } else {
                        _state.update { it.copy(status = UpdateStatus.Idle) }
                    }
                    return@onSuccess
                }
                val isNewer = isUpdateNewer(info)
                if (isNewer) {
                    _state.update {
                        it.copy(
                            status = UpdateStatus.Available(info),
                            dismissedVersionCode = if (it.dismissedVersionCode == info.versionCode) it.dismissedVersionCode else null,
                        )
                    }
                } else {
                    _state.update { it.copy(status = UpdateStatus.UpToDate) }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                if (silentIfUnconfigured) {
                    _state.update { it.copy(status = UpdateStatus.Idle) }
                } else {
                    _state.update {
                        it.copy(status = UpdateStatus.Error("Update check failed: ${err.message ?: "No connection"}"))
                    }
                }
            }
        }
    }

    private fun isUpdateNewer(remote: AppUpdateInfo): Boolean {
        if (remote.versionCode > BuildConfig.VERSION_CODE) return true
        val lastSha = prefs.getString(KEY_LAST_SHA, "").orEmpty()
        if (remote.versionCode == BuildConfig.VERSION_CODE &&
            remote.commitSha.isNotBlank() &&
            lastSha.isNotBlank() &&
            remote.commitSha != lastSha
        ) {
            return true
        }
        return false
    }

    private fun fetchFromVersionManifest(repo: String): AppUpdateInfo? {
        val url = "https://github.com/$repo/releases/download/latest/version.json?t=${System.currentTimeMillis()}"
        val body = httpGetString(url) ?: return null
        val o = JSONObject(body)
        val apkUrl = o.optString("apkUrl", "").trim()
        if (!apkUrl.startsWith("https://")) return null
        return AppUpdateInfo(
            versionCode = o.optInt("versionCode", 0),
            versionName = o.optString("versionName", "latest"),
            apkUrl = apkUrl,
            releaseNotes = o.optString("releaseNotes", "Bug fixes and improvements"),
            commitSha = o.optString("commitSha", ""),
            publishedAt = o.optString("publishedAt", ""),
            sha256 = o.optString("sha256", "").lowercase(),
        )
    }

    private fun fetchFromGitHubApi(repo: String): AppUpdateInfo? {
        val url = "https://api.github.com/repos/$repo/releases/tags/latest"
        val body = httpGetString(url, accept = "application/vnd.github+json") ?: return null
        val o = JSONObject(body)
        val assets = o.optJSONArray("assets") ?: return null
        var apkUrl: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val dl = asset.optString("browser_download_url", "")
            if (name.endsWith(".apk", ignoreCase = true) && dl.startsWith("https://")) {
                apkUrl = dl
                break
            }
        }
        val finalUrl = apkUrl ?: return null
        val tag = o.optString("name", "Latest")
        val extractedCode = Regex("build\\s+(\\d+)", RegexOption.IGNORE_CASE)
            .find(o.optString("body", ""))
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: (BuildConfig.VERSION_CODE + 1)
        return AppUpdateInfo(
            versionCode = extractedCode,
            versionName = tag,
            apkUrl = finalUrl,
            releaseNotes = o.optString("body", "New APK available").take(240),
            publishedAt = o.optString("published_at", ""),
        )
    }

    suspend fun downloadAndOpenUpdate(info: AppUpdateInfo) {
        if (!info.apkUrl.startsWith("https://")) {
            _state.update { it.copy(status = UpdateStatus.Error("Blocked insecure non-HTTPS update URL.")) }
            return
        }

        _state.update {
            it.copy(status = UpdateStatus.Downloading(info, progress = 0f, downloadedMb = 0f, totalMb = 0f))
        }

        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            var targetFile: File? = null
            try {
                val updatesDir = File(context.cacheDir, UPDATE_DIR).apply { mkdirs() }
                cleanupStaleApks()
                val outFile = File(updatesDir, APK_FILE_NAME)
                targetFile = outFile

                conn = openFollowingRedirects(info.apkUrl)
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("Server returned HTTP $code")
                }

                val totalBytes = conn.contentLengthLong.coerceAtLeast(0L)
                val digest = if (info.sha256.isNotBlank()) MessageDigest.getInstance("SHA-256") else null
                val buffer = ByteArray(16 * 1024)
                var downloadedBytes = 0L
                var lastReportMs = 0L

                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            digest?.update(buffer, 0, read)
                            downloadedBytes += read
                            val now = System.currentTimeMillis()
                            if (now - lastReportMs >= 100L || downloadedBytes == totalBytes) {
                                lastReportMs = now
                                val progress = if (totalBytes > 0L) {
                                    (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                                _state.update {
                                    it.copy(
                                        status = UpdateStatus.Downloading(
                                            info = info,
                                            progress = progress,
                                            downloadedMb = downloadedBytes / (1024f * 1024f),
                                            totalMb = totalBytes / (1024f * 1024f),
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                if (outFile.length() < 10_000L) {
                    outFile.delete()
                    throw IllegalStateException("Downloaded APK is incomplete or invalid.")
                }

                if (digest != null && info.sha256.isNotBlank()) {
                    val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actualHex.equals(info.sha256, ignoreCase = true)) {
                        outFile.delete()
                        throw IllegalStateException("APK integrity verification failed (SHA-256 mismatch).")
                    }
                }

                if (info.commitSha.isNotBlank()) {
                    prefs.edit().putString(KEY_LAST_SHA, info.commitSha).apply()
                }

                withContext(Dispatchers.Main) {
                    openDownloadedApk(info, outFile)
                }
            } catch (e: CancellationException) {
                targetFile?.delete()
                throw e
            } catch (e: Exception) {
                targetFile?.delete()
                _state.update {
                    it.copy(status = UpdateStatus.Error("Download failed: ${e.message ?: "Unknown error"}"))
                }
            } finally {
                conn?.disconnect()
            }
        }
    }

    fun openDownloadedApk(info: AppUpdateInfo, apkFile: File) {
        if (!apkFile.exists()) {
            _state.update { it.copy(status = UpdateStatus.Error("Update file missing. Please download again.")) }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            _state.update { it.copy(status = UpdateStatus.NeedsInstallPermission(info, apkFile)) }
            return
        }

        val launched = runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess

        if (launched) {
            _state.update { it.copy(status = UpdateStatus.ReadyToInstall(info, apkFile)) }
        } else {
            _state.update {
                it.copy(status = UpdateStatus.Error("Could not launch Android installer for this APK."))
            }
        }
    }

    fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun retryInstallAfterPermission() {
        val st = _state.value.status
        val (info, file) = when (st) {
            is UpdateStatus.NeedsInstallPermission -> st.info to st.apkFile
            is UpdateStatus.ReadyToInstall -> st.info to st.apkFile
            else -> return
        }
        openDownloadedApk(info, file)
    }

    private fun httpGetString(urlString: String, accept: String = "application/json"): String? {
        val conn = openFollowingRedirects(urlString, accept)
        return try {
            val code = conn.responseCode
            if (code == 404) return null
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun openFollowingRedirects(
        startUrl: String,
        accept: String = "*/*",
        maxRedirects: Int = 5,
    ): HttpURLConnection {
        var current = startUrl
        repeat(maxRedirects + 1) {
            if (!current.startsWith("https://")) {
                throw SecurityException("Only HTTPS URLs are permitted for updates.")
            }
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", "BoardSync-Android/${BuildConfig.VERSION_NAME}")
                useCaches = false
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw IllegalStateException("Redirect missing Location header")
                current = if (loc.startsWith("http")) loc else URL(URL(current), loc).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects")
    }

    private fun cleanupStaleApks() {
        runCatching {
            val dir = File(context.cacheDir, UPDATE_DIR)
            if (dir.exists()) {
                dir.listFiles()?.forEach { file ->
                    if (file.name.endsWith(".apk", ignoreCase = true)) file.delete()
                }
            }
        }
    }
}
