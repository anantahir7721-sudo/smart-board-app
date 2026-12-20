package com.example.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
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
    val assetApiUrl: String = "",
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
    data class Error(
        val message: String,
        val showInBanner: Boolean = false,
    ) : UpdateStatus
}

sealed interface ApkCompatibilityResult {
    data object Compatible : ApkCompatibilityResult
    data class Incompatible(val message: String) : ApkCompatibilityResult
}

internal fun evaluateApkCompatibility(
    expectedPackage: String,
    installedVersionCode: Long?,
    installedCertSha256s: Set<String>,
    archivePackage: String?,
    archiveVersionCode: Long?,
    archiveCertSha256s: Set<String>,
): ApkCompatibilityResult {
    if (archivePackage.isNullOrBlank()) {
        return ApkCompatibilityResult.Incompatible(
            "The downloaded APK appears corrupted or unreadable. Please download again."
        )
    }
    if (archivePackage != expectedPackage) {
        return ApkCompatibilityResult.Incompatible(
            "Package mismatch: this update is for $archivePackage, not $expectedPackage."
        )
    }
    if (installedVersionCode != null && archiveVersionCode != null && archiveVersionCode < installedVersionCode) {
        return ApkCompatibilityResult.Incompatible(
            "Downloaded update (build $archiveVersionCode) is older than your installed version (build $installedVersionCode)."
        )
    }
    if (installedCertSha256s.isNotEmpty() && archiveCertSha256s.isNotEmpty()) {
        val normalizedInstalled = installedCertSha256s.map { it.uppercase() }.toSet()
        val normalizedArchive = archiveCertSha256s.map { it.uppercase() }.toSet()
        if (normalizedInstalled.intersect(normalizedArchive).isEmpty()) {
            val installedShort = normalizedInstalled.first().take(8)
            val updateShort = normalizedArchive.first().take(8)
            return ApkCompatibilityResult.Incompatible(
                "This update was signed with a different key than the installed app (installed: $installedShort, update: $updateShort). Uninstall BoardSync once and install the latest APK—future updates will then install directly without uninstalling."
            )
        }
    }
    return ApkCompatibilityResult.Compatible
}

data class UpdateUiState(
    val configuredRepo: String = "",
    val hasToken: Boolean = false,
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
        private const val KEY_TOKEN = "github_token"
        private const val KEY_LAST_SHA = "last_installed_sha"
        private const val UPDATE_DIR = "updates"
        private const val APK_FILE_NAME = "BoardSync-latest.apk"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 20_000
        private val REPO_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(
        UpdateUiState(
            configuredRepo = loadEffectiveRepo(),
            hasToken = loadToken().isNotBlank(),
        )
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

    private fun loadToken(): String = prefs.getString(KEY_TOKEN, null)?.trim().orEmpty()

    fun setGitHubToken(rawToken: String) {
        val clean = rawToken.trim()
        if (clean.isEmpty()) {
            prefs.edit().remove(KEY_TOKEN).apply()
        } else {
            prefs.edit().putString(KEY_TOKEN, clean).apply()
        }
        _state.update {
            it.copy(hasToken = clean.isNotEmpty(), status = UpdateStatus.Idle)
        }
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
        when (val st = _state.value.status) {
            is UpdateStatus.Available -> {
                _state.update { it.copy(dismissedVersionCode = st.info.versionCode) }
            }
            is UpdateStatus.Error -> {
                if (st.showInBanner) {
                    _state.update { it.copy(status = UpdateStatus.Idle) }
                }
            }
            else -> Unit
        }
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
                    it.copy(status = UpdateStatus.Error("Updates are not configured for this build."))
                }
            }
            return
        }
        _state.update { it.copy(status = UpdateStatus.Checking) }

        withContext(Dispatchers.IO) {
            runCatching {
                val token = loadToken().takeIf { it.isNotBlank() }
                // For private repos with a token, query GitHub API directly (release downloads redirect to auth-gated URLs).
                if (token != null) {
                    fetchFromGitHubApi(repo, token)
                } else {
                    fetchFromVersionManifest(repo) ?: fetchFromGitHubApi(repo, null)
                }
            }.onSuccess { info ->
                if (info == null) {
                    if (!silentIfUnconfigured) {
                        val hint = if (loadToken().isBlank()) {
                            "No update is available right now. Please try again later."
                        } else {
                            "No update found with the saved access token. Please check token permissions."
                        }
                        _state.update { it.copy(status = UpdateStatus.Error(hint)) }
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
        return runCatching {
            val url = "https://github.com/$repo/releases/download/latest/version.json?t=${System.currentTimeMillis()}"
            val body = httpGetString(url) ?: return null
            val o = JSONObject(body)
            val apkUrl = o.optString("apkUrl", "").trim()
            if (!apkUrl.startsWith("https://")) return null
            AppUpdateInfo(
                versionCode = o.optInt("versionCode", 0),
                versionName = o.optString("versionName", "latest"),
                apkUrl = apkUrl,
                releaseNotes = o.optString("releaseNotes", "Bug fixes and improvements"),
                commitSha = o.optString("commitSha", ""),
                publishedAt = o.optString("publishedAt", ""),
                sha256 = o.optString("sha256", "").lowercase(),
            )
        }.getOrNull()
    }

    private fun fetchFromGitHubApi(repo: String, token: String?): AppUpdateInfo? {
        // Try exact 'latest' tag, then GitHub's 'latest' release pointer, then newest non-draft release
        val candidates = listOf(
            "https://api.github.com/repos/$repo/releases/tags/latest",
            "https://api.github.com/repos/$repo/releases/latest",
            "https://api.github.com/repos/$repo/releases?per_page=1",
        )
        for (url in candidates) {
            val body = httpGetString(
                url,
                accept = "application/vnd.github+json",
                bearerToken = token,
            ) ?: continue
            val releaseObj = runCatching {
                val trimmed = body.trim()
                if (trimmed.startsWith("[")) {
                    val arr = org.json.JSONArray(trimmed)
                    var firstPublished: JSONObject? = null
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        if (!item.optBoolean("draft", false)) {
                            firstPublished = item
                            break
                        }
                    }
                    firstPublished
                } else {
                    JSONObject(trimmed)
                }
            }.getOrNull() ?: continue

            val parsed = parseReleaseObject(releaseObj)
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseReleaseObject(o: JSONObject): AppUpdateInfo? {
        val assets = o.optJSONArray("assets") ?: return null
        var apkUrl: String? = null
        var assetApiUrl = ""
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val dl = asset.optString("browser_download_url", "")
            if (name.endsWith(".apk", ignoreCase = true) && dl.startsWith("https://")) {
                apkUrl = dl
                assetApiUrl = asset.optString("url", "")
                break
            }
        }
        val finalUrl = apkUrl ?: return null
        val tag = o.optString("name", "").ifBlank { o.optString("tag_name", "Latest") }
        val bodyText = o.optString("body", "")
        val extractedCode = Regex("build\\s+(\\d+)", RegexOption.IGNORE_CASE)
            .find(bodyText)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: (BuildConfig.VERSION_CODE + 1)
        return AppUpdateInfo(
            versionCode = extractedCode,
            versionName = tag,
            apkUrl = finalUrl,
            releaseNotes = bodyText.ifBlank { "New APK available" }.take(240),
            publishedAt = o.optString("published_at", ""),
            assetApiUrl = assetApiUrl,
        )
    }

    suspend fun downloadAndOpenUpdate(info: AppUpdateInfo) {
        if (!info.apkUrl.startsWith("https://")) {
            _state.update {
                it.copy(status = UpdateStatus.Error("Blocked insecure non-HTTPS update URL.", showInBanner = true))
            }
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

                val token = loadToken().takeIf { it.isNotBlank() }
                val downloadUrl = if (token != null && info.assetApiUrl.startsWith("https://")) {
                    info.assetApiUrl
                } else {
                    info.apkUrl
                }
                val downloadAccept = if (token != null && info.assetApiUrl.startsWith("https://")) {
                    "application/octet-stream"
                } else {
                    "*/*"
                }
                conn = openFollowingRedirects(downloadUrl, accept = downloadAccept, bearerToken = token)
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

                withContext(Dispatchers.Main) {
                    openDownloadedApk(info, outFile)
                }
            } catch (e: CancellationException) {
                targetFile?.delete()
                throw e
            } catch (e: Exception) {
                targetFile?.delete()
                _state.update {
                    it.copy(
                        status = UpdateStatus.Error(
                            message = "Download failed: ${e.message ?: "Unknown error"}",
                            showInBanner = true,
                        )
                    )
                }
            } finally {
                conn?.disconnect()
            }
        }
    }

    fun openDownloadedApk(info: AppUpdateInfo, apkFile: File) {
        if (!apkFile.exists()) {
            _state.update {
                it.copy(status = UpdateStatus.Error("Update file missing. Please download again.", showInBanner = true))
            }
            return
        }

        val compatibility = verifyApkCompatibility(apkFile)
        if (compatibility is ApkCompatibilityResult.Incompatible) {
            _state.update {
                it.copy(status = UpdateStatus.Error(compatibility.message, showInBanner = true))
            }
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
            if (info.commitSha.isNotBlank()) {
                prefs.edit().putString(KEY_LAST_SHA, info.commitSha).apply()
            }
            _state.update { it.copy(status = UpdateStatus.ReadyToInstall(info, apkFile)) }
        } else {
            _state.update {
                it.copy(
                    status = UpdateStatus.Error(
                        message = "Could not launch Android installer for this APK.",
                        showInBanner = true,
                    )
                )
            }
        }
    }

    private fun verifyApkCompatibility(apkFile: File): ApkCompatibilityResult {
        val archiveInfo = getPackageInfoForArchive(apkFile)
            ?: return ApkCompatibilityResult.Incompatible(
                "The downloaded APK appears corrupted or unreadable. Please download again."
            )
        val installedInfo = getInstalledPackageInfo()
        return evaluateApkCompatibility(
            expectedPackage = context.packageName,
            installedVersionCode = installedInfo?.let { PackageInfoCompat.getLongVersionCode(it) },
            installedCertSha256s = installedInfo?.let { extractSigningCertSha256s(it) }.orEmpty(),
            archivePackage = archiveInfo.packageName,
            archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo),
            archiveCertSha256s = extractSigningCertSha256s(archiveInfo),
        )
    }

    private fun signingQueryFlags(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
    }

    private fun getPackageInfoForArchive(apkFile: File): PackageInfo? {
        val pm = context.packageManager
        val flags = signingQueryFlags()
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(flags.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            }
        }.getOrNull()
    }

    private fun getInstalledPackageInfo(): PackageInfo? {
        val pm = context.packageManager
        val flags = signingQueryFlags()
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(flags.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, flags)
            }
        }.getOrNull()
    }

    private fun extractSigningCertSha256s(info: PackageInfo): Set<String> {
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            val sigBytesList: List<ByteArray> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = info.signingInfo
                when {
                    signingInfo == null -> emptyList()
                    signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners.map { it.toByteArray() }
                    else -> signingInfo.signingCertificateHistory?.map { it.toByteArray() } ?: emptyList()
                }
            } else {
                @Suppress("DEPRECATION")
                info.signatures?.map { it.toByteArray() } ?: emptyList()
            }
            sigBytesList.map { bytes ->
                digest.reset()
                digest.digest(bytes).joinToString("") { "%02X".format(it) }
            }.toSet()
        }.getOrDefault(emptySet())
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

    private fun httpGetString(
        urlString: String,
        accept: String = "application/json",
        bearerToken: String? = null,
    ): String? {
        val conn = openFollowingRedirects(urlString, accept, bearerToken = bearerToken)
        return try {
            val code = conn.responseCode
            if (code == 404) return null
            if (code == 401) throw IllegalStateException("Access token invalid or expired (HTTP 401)")
            if (code == 403 || code == 429) throw IllegalStateException("Update server rate limit or access denied (HTTP $code)")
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
        bearerToken: String? = null,
    ): HttpURLConnection {
        var current = startUrl
        val originHost = runCatching { URL(startUrl).host }.getOrDefault("")
        repeat(maxRedirects + 1) {
            if (!current.startsWith("https://")) {
                throw SecurityException("Only HTTPS URLs are permitted for updates.")
            }
            val currentHost = runCatching { URL(current).host }.getOrDefault("")
            val sendAuth = bearerToken != null && (currentHost.equals(originHost, ignoreCase = true) ||
                currentHost.endsWith("github.com", ignoreCase = true))
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", "BoardSync-Android/${BuildConfig.VERSION_NAME}")
                if (sendAuth) {
                    setRequestProperty("Authorization", "Bearer $bearerToken")
                }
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
