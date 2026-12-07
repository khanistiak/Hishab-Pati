package com.example.data.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicBoolean

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseName: String,
    val releaseNotes: String,
    val publishedAt: String,
    val apkDownloadUrl: String,
    val apkAssetName: String,
    val apkSizeBytes: Long
) {
    fun toJsonString(): String {
        val obj = org.json.JSONObject()
        obj.put("tag_name", tagName)
        obj.put("name", releaseName)
        obj.put("body", releaseNotes)
        obj.put("published_at", publishedAt)
        val asset = org.json.JSONObject()
        asset.put("name", apkAssetName)
        asset.put("browser_download_url", apkDownloadUrl)
        asset.put("size", apkSizeBytes)
        val assetsArray = org.json.JSONArray()
        assetsArray.put(asset)
        obj.put("assets", assetsArray)
        return obj.toString()
    }
}

sealed class UpdateState {
    data object Idle : UpdateState()
    data object Checking : UpdateState()
    data object UpToDate : UpdateState()
    data class Available(val releaseInfo: GitHubReleaseInfo) : UpdateState()
    data class Downloading(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val releaseInfo: GitHubReleaseInfo? = null
    ) : UpdateState()
    data class ReadyToInstall(
        val apkFile: File,
        val releaseInfo: GitHubReleaseInfo? = null
    ) : UpdateState()
    data class Error(val message: String) : UpdateState()
}

enum class InstallApkResult {
    LAUNCHED,
    NEEDS_UNKNOWN_SOURCES_PERMISSION,
    FILE_MISSING,
    ERROR
}

class GitHubUpdateManager {

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val downloadCancelled = AtomicBoolean(false)

    fun resetToIdle() {
        _updateState.value = UpdateState.Idle
    }

    fun setAvailable(releaseInfo: GitHubReleaseInfo) {
        _updateState.value = UpdateState.Available(releaseInfo)
    }

    fun cancelDownload(fallbackRelease: GitHubReleaseInfo? = null) {
        downloadCancelled.set(true)
        if (fallbackRelease != null) {
            _updateState.value = UpdateState.Available(fallbackRelease)
        } else {
            _updateState.value = UpdateState.Idle
        }
    }

    fun cleanupOldApks(context: Context, keepFileName: String? = null) {
        val updatesDir = File(context.cacheDir, UPDATES_DIR_NAME)
        if (!updatesDir.exists() || !updatesDir.isDirectory) return
        updatesDir.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.endsWith(".apk", ignoreCase = true) || file.name.endsWith(".tmp", ignoreCase = true))) {
                if (keepFileName == null || file.name != keepFileName) {
                    runCatching { file.delete() }
                }
            }
        }
    }

    suspend fun checkForUpdate(
        context: Context,
        emitCheckingState: Boolean = true
    ): UpdateState = withContext(Dispatchers.IO) {
        val previousState = _updateState.value
        if (emitCheckingState) {
            _updateState.value = UpdateState.Checking
        }
        try {
            val currentVersion = getInstalledVersionName(context)
            val currentVersionCode = getInstalledVersionCode(context)

            val latestResult = fetchGitHubJson(GITHUB_LATEST_RELEASE_URL)
            var usedFallback = false
            val resolvedOutcome = when (latestResult) {
                is HttpFetchResult.Success -> {
                    val parsedLatest = parseLatestRelease(latestResult.body)
                    if (parsedLatest != null) {
                        ResolveOutcome.Found(parsedLatest)
                    } else {
                        usedFallback = true
                        val fallbackOutcome = fetchFromReleasesFallback()
                        if (fallbackOutcome is ResolveOutcome.Found) {
                            fallbackOutcome
                        } else {
                            val reason = diagnoseLatestParseFailure(latestResult.body)
                                ?: (fallbackOutcome as? ResolveOutcome.Failure)?.message
                                ?: "Unable to parse release information from GitHub."
                            ResolveOutcome.Failure(reason)
                        }
                    }
                }
                is HttpFetchResult.HttpError -> {
                    if (latestResult.code == HttpURLConnection.HTTP_NOT_FOUND ||
                        latestResult.code == HttpURLConnection.HTTP_FORBIDDEN
                    ) {
                        usedFallback = true
                        val fallback = fetchFromReleasesFallback()
                        if (fallback is ResolveOutcome.Found || latestResult.code == HttpURLConnection.HTTP_NOT_FOUND) {
                            fallback
                        } else {
                            ResolveOutcome.Failure(
                                formatHttpErrorMessage(latestResult.code, latestResult.message)
                            )
                        }
                    } else {
                        ResolveOutcome.Failure(
                            formatHttpErrorMessage(latestResult.code, latestResult.message)
                        )
                    }
                }
            }

            val nextState = when (resolvedOutcome) {
                is ResolveOutcome.Found -> {
                    val candidate = resolvedOutcome.releaseInfo
                    val candidateVersionText = candidate.versionName.ifBlank {
                        candidate.tagName.ifBlank { candidate.releaseName }
                    }
                    if (parseVersionComponents(candidateVersionText) == null) {
                        UpdateState.Error("Invalid release version tag '${candidate.tagName}'.")
                    } else if (isNewerVersion(
                            remoteTag = candidateVersionText,
                            currentVersion = currentVersion,
                            currentVersionCode = currentVersionCode
                        )
                    ) {
                        UpdateState.Available(candidate)
                    } else {
                        val fallbackRelease = if (!usedFallback) {
                            (runCatching { fetchFromReleasesFallback() }.getOrNull()
                                as? ResolveOutcome.Found)?.releaseInfo
                        } else {
                            null
                        }
                        val fallbackVersionText = fallbackRelease?.let {
                            it.versionName.ifBlank { it.tagName.ifBlank { it.releaseName } }
                        }
                        if (fallbackRelease != null &&
                            !fallbackVersionText.isNullOrBlank() &&
                            parseVersionComponents(fallbackVersionText) != null &&
                            isNewerVersion(
                                remoteTag = fallbackVersionText,
                                currentVersion = currentVersion,
                                currentVersionCode = currentVersionCode
                            )
                        ) {
                            UpdateState.Available(fallbackRelease)
                        } else {
                            cleanupOldApks(context)
                            UpdateState.UpToDate
                        }
                    }
                }
                is ResolveOutcome.Failure -> {
                    UpdateState.Error(resolvedOutcome.message)
                }
            }
            if (!emitCheckingState && nextState is UpdateState.Error && previousState is UpdateState.Available) {
                _updateState.value = previousState
            } else {
                _updateState.value = nextState
            }
            nextState
        } catch (ce: CancellationException) {
            if (!emitCheckingState && previousState is UpdateState.Available) {
                _updateState.value = previousState
            }
            throw ce
        } catch (e: Exception) {
            val errorState = UpdateState.Error(formatExceptionMessage(e))
            if (!emitCheckingState && previousState is UpdateState.Available) {
                _updateState.value = previousState
            } else {
                _updateState.value = errorState
            }
            errorState
        }
    }

    private sealed class HttpFetchResult {
        data class Success(val body: String) : HttpFetchResult()
        data class HttpError(val code: Int, val message: String?) : HttpFetchResult()
    }

    private sealed class ResolveOutcome {
        data class Found(val releaseInfo: GitHubReleaseInfo) : ResolveOutcome()
        data class Failure(val message: String) : ResolveOutcome()
    }

    private fun fetchGitHubJson(urlString: String): HttpFetchResult {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                useCaches = false
                defaultUseCaches = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", buildUserAgent())
                setRequestProperty("Cache-Control", "no-cache, no-store, max-age=0")
                setRequestProperty("Pragma", "no-cache")
            }

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                HttpFetchResult.Success(body)
            } else {
                val errorBody = runCatching {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
                val apiMessage = errorBody?.let { extractGitHubErrorMessage(it) }
                HttpFetchResult.HttpError(responseCode, apiMessage)
            }
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun fetchFromReleasesFallback(): ResolveOutcome {
        return when (val listResult = fetchGitHubJson(GITHUB_RELEASES_URL)) {
            is HttpFetchResult.Success -> {
                val parsedList = runCatching {
                    SimpleJsonParser.parse(listResult.body) as? List<*>
                }.getOrNull()
                if (parsedList == null) {
                    ResolveOutcome.Failure("Unable to parse releases list from GitHub.")
                } else if (parsedList.isEmpty()) {
                    ResolveOutcome.Failure("No published releases found on GitHub.")
                } else {
                    val candidates = parseReleasesList(listResult.body).orEmpty()
                    val best = selectLatestRelease(candidates)
                    if (best != null) {
                        ResolveOutcome.Found(best)
                    } else {
                        ResolveOutcome.Failure("No downloadable APK asset found in GitHub releases.")
                    }
                }
            }
            is HttpFetchResult.HttpError -> {
                ResolveOutcome.Failure(formatHttpErrorMessage(listResult.code, listResult.message))
            }
        }
    }

    private fun extractGitHubErrorMessage(errorBody: String): String? {
        if (errorBody.isBlank()) return null
        val map = runCatching { SimpleJsonParser.parse(errorBody) as? Map<*, *> }.getOrNull()
            ?: return null
        return (map["message"] as? String)?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun diagnoseLatestParseFailure(body: String): String? {
        if (body.isBlank()) return "Empty response received from GitHub."
        val root = runCatching { SimpleJsonParser.parse(body) as? Map<*, *> }.getOrNull()
            ?: return "Unable to parse GitHub release response."
        val tagName = (root["tag_name"] as? String)?.trim().orEmpty()
        if (tagName.isBlank()) return "GitHub release response is missing a version tag."
        return "Release $tagName does not contain a downloadable APK asset."
    }

    private fun formatHttpErrorMessage(code: Int, apiMessage: String?): String {
        if ((code == HttpURLConnection.HTTP_FORBIDDEN || code == 429) &&
            apiMessage?.contains("rate limit", ignoreCase = true) == true
        ) {
            return "GitHub API rate limit exceeded. Please try again later."
        }
        return if (!apiMessage.isNullOrBlank()) {
            "Unable to check for updates (HTTP $code): $apiMessage"
        } else {
            "Unable to check for updates (HTTP $code)."
        }
    }

    private fun formatExceptionMessage(e: Exception): String {
        return when (e) {
            is UnknownHostException -> "No internet connection or unable to reach GitHub."
            is SocketTimeoutException -> "Update check timed out. Please try again."
            else -> e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Network error while checking for updates."
        }
    }

    suspend fun downloadApk(
        context: Context,
        releaseInfo: GitHubReleaseInfo
    ): File? = withContext(Dispatchers.IO) {
        downloadCancelled.set(false)
        cleanupOldApks(context)

        val updatesDir = File(context.cacheDir, UPDATES_DIR_NAME).apply { mkdirs() }
        val safeVersion = releaseInfo.versionName
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "latest" }
        val targetFile = File(updatesDir, "HishabPati-$safeVersion.apk")
        val tempFile = File(updatesDir, "HishabPati-$safeVersion.apk.tmp")

        var connection: HttpURLConnection? = null
        try {
            _updateState.value = UpdateState.Downloading(
                progress = 0f,
                downloadedBytes = 0L,
                totalBytes = releaseInfo.apkSizeBytes.coerceAtLeast(0L),
                releaseInfo = releaseInfo
            )

            connection = openFollowingRedirects(releaseInfo.apkDownloadUrl)
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IllegalStateException("Download failed with HTTP $responseCode")
            }

            val headerLength = connection.contentLengthLong
            val totalBytes = when {
                headerLength > 0L -> headerLength
                releaseInfo.apkSizeBytes > 0L -> releaseInfo.apkSizeBytes
                else -> -1L
            }

            var downloadedBytes = 0L
            var lastEmittedBytes = 0L

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        ensureActive()
                        if (downloadCancelled.get()) {
                            throw CancellationException("Download cancelled by user")
                        }
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read

                        if (downloadedBytes - lastEmittedBytes >= 64 * 1024 ||
                            (totalBytes > 0L && downloadedBytes >= totalBytes)
                        ) {
                            lastEmittedBytes = downloadedBytes
                            val progress = if (totalBytes > 0L) {
                                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            _updateState.value = UpdateState.Downloading(
                                progress = progress,
                                downloadedBytes = downloadedBytes,
                                totalBytes = if (totalBytes > 0L) totalBytes else downloadedBytes,
                                releaseInfo = releaseInfo
                            )
                        }
                    }
                    output.flush()
                }
            }

            if (downloadCancelled.get()) {
                runCatching { tempFile.delete() }
                _updateState.value = UpdateState.Available(releaseInfo)
                return@withContext null
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            _updateState.value = UpdateState.ReadyToInstall(
                apkFile = targetFile,
                releaseInfo = releaseInfo
            )
            targetFile
        } catch (ce: CancellationException) {
            runCatching { tempFile.delete() }
            if (_updateState.value is UpdateState.Downloading) {
                _updateState.value = UpdateState.Available(releaseInfo)
            }
            if (!downloadCancelled.get()) throw ce
            null
        } catch (e: Exception) {
            runCatching { tempFile.delete() }
            _updateState.value = UpdateState.Error(
                e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Failed to download update."
            )
            null
        } finally {
            connection?.disconnect()
        }
    }

    fun installApk(context: Context, apkFile: File): InstallApkResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            _updateState.value = UpdateState.Error("Downloaded APK file is missing or incomplete.")
            return InstallApkResult.FILE_MISSING
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            return try {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(settingsIntent)
                InstallApkResult.NEEDS_UNKNOWN_SOURCES_PERMISSION
            } catch (e: Exception) {
                _updateState.value = UpdateState.Error(
                    e.localizedMessage ?: "Unable to open install permission settings."
                )
                InstallApkResult.ERROR
            }
        }

        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(installIntent)
            InstallApkResult.LAUNCHED
        } catch (e: Exception) {
            _updateState.value = UpdateState.Error(
                e.localizedMessage ?: "Unable to launch package installer."
            )
            InstallApkResult.ERROR
        }
    }

    private fun openFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                instanceFollowRedirects = false
                useCaches = false
                defaultUseCaches = false
                setRequestProperty("User-Agent", buildUserAgent())
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("Cache-Control", "no-cache")
            }
            val code = conn.responseCode
            if (code in listOf(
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
                    throw IllegalStateException("Redirect missing Location header")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects while downloading update")
    }

    companion object {
        const val GITHUB_REPO = "khanistiak/Hishab-Pati"
        const val GITHUB_LATEST_RELEASE_URL =
            "https://api.github.com/repos/khanistiak/Hishab-Pati/releases/latest"
        const val GITHUB_RELEASES_URL =
            "https://api.github.com/repos/khanistiak/Hishab-Pati/releases"
        private const val UPDATES_DIR_NAME = "updates"
        private const val USER_AGENT = "HishabPati-Android"
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000
        private const val MAX_REDIRECTS = 6

        private fun buildUserAgent(): String {
            val version = runCatching { BuildConfig.VERSION_NAME }
                .getOrNull()
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "1.0"
            return "$USER_AGENT/$version"
        }

        private val STRICT_SEMVER_TOKEN_REGEX =
            Regex("""(?i)(?:^|[^0-9.])v?\s*(\d+\.\d+(?:\.\d+)?)(?=$|[^0-9.])""")
        private val SINGLE_VER_TOKEN_REGEX =
            Regex("""(?i)^\s*v?\s*(\d+)\s*$""")

        fun getInstalledVersionName(context: Context? = null): String {
            val buildConfigVer = runCatching { BuildConfig.VERSION_NAME }
                .getOrNull()
                ?.trim()
                ?.takeIf { it.isNotBlank() && it != "0.0.0" }
            val pkgVersion = runCatching {
                val ctx = context ?: return@runCatching null
                val pm = ctx.packageManager
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(ctx.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(ctx.packageName, 0)
                }
                pkgInfo.versionName?.trim()?.takeIf {
                    it.isNotBlank() && it != "0.0.0" && parseVersionComponents(it) != null
                }
            }.getOrNull()
            return pkgVersion ?: buildConfigVer ?: "0.0.0"
        }

        fun getInstalledVersionCode(context: Context? = null): Long {
            val buildConfigCode = runCatching { BuildConfig.VERSION_CODE.toLong() }.getOrDefault(0L)
            val pkgCode = runCatching {
                val ctx = context ?: return@runCatching null
                val pm = ctx.packageManager
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(ctx.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(ctx.packageName, 0)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pkgInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    pkgInfo.versionCode.toLong()
                }
            }.getOrNull()
            return when {
                pkgCode != null && pkgCode > 1L -> pkgCode
                buildConfigCode > 0L -> buildConfigCode
                pkgCode != null && pkgCode > 0L -> pkgCode
                else -> 0L
            }
        }

        fun normalizeVersionTag(tag: String): String {
            val trimmed = tag.trim()
            if (trimmed.isBlank()) return ""
            val directWithoutPrefix = trimmed.trimStart { it == 'v' || it == 'V' || it.isWhitespace() }
                .substringBefore('-')
                .substringBefore('+')
                .substringBefore(' ')
                .trim()
            if (directWithoutPrefix.isNotEmpty() && directWithoutPrefix.all { it.isDigit() || it == '.' }) {
                val segments = directWithoutPrefix.split('.')
                return if (segments.size in 1..3 && segments.all { it.isNotEmpty() && it.all(Char::isDigit) }) {
                    directWithoutPrefix
                } else {
                    // Reject 4+ segment or malformed dot-number strings (e.g. "v1.2.3.4", "1..2")
                    directWithoutPrefix
                }
            }
            val tokenMatch = STRICT_SEMVER_TOKEN_REGEX.find(trimmed)
            if (tokenMatch != null) {
                val extracted = tokenMatch.groupValues.getOrNull(1)?.trim().orEmpty()
                val segments = extracted.split('.')
                if (extracted.isNotBlank() && segments.size in 2..3 && segments.all { it.isNotEmpty() && it.all(Char::isDigit) }) {
                    return extracted
                }
            }
            val singleMatch = SINGLE_VER_TOKEN_REGEX.matchEntire(trimmed)
            if (singleMatch != null) {
                return singleMatch.groupValues[1]
            }
            return directWithoutPrefix
        }

        internal fun parseVersionComponents(tag: String): List<Int>? {
            val cleaned = normalizeVersionTag(tag)
            if (cleaned.isBlank()) return null
            val parts = cleaned.split('.')
            if (parts.isEmpty() || parts.size > 3) return null
            val numbers = ArrayList<Int>(parts.size)
            for (part in parts) {
                val trimmedPart = part.trim()
                if (trimmedPart.isEmpty() || !trimmedPart.all { it.isDigit() }) return null
                val value = trimmedPart.toIntOrNull() ?: return null
                numbers.add(value)
            }
            return numbers
        }

        internal fun parseSemanticVersion(tag: String): Triple<Int, Int, Int>? {
            val parts = parseVersionComponents(tag) ?: return null
            val major = parts.getOrElse(0) { return null }
            val minor = parts.getOrElse(1) { 0 }
            val patch = parts.getOrElse(2) { 0 }
            return Triple(major, minor, patch)
        }

        internal fun computeSyntheticVersionCode(tag: String): Long? {
            val semver = parseSemanticVersion(tag) ?: return null
            val (major, minor, patch) = semver
            return (major.toLong() * 100L) + (minor.toLong() * 10L) + patch.toLong()
        }

        fun isNewerVersion(
            remoteTag: String,
            currentVersion: String = BuildConfig.VERSION_NAME
        ): Boolean {
            return isNewerVersion(
                remoteTag = remoteTag,
                currentVersion = currentVersion,
                currentVersionCode = null
            )
        }

        fun isNewerVersion(
            remoteTag: String,
            currentVersion: String,
            currentVersionCode: Long?
        ): Boolean {
            val remote = parseVersionComponents(remoteTag) ?: return false
            val current = parseVersionComponents(currentVersion) ?: return false
            val maxLen = maxOf(remote.size, current.size, 3)
            for (i in 0 until maxLen) {
                val r = remote.getOrElse(i) { 0 }
                val c = current.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            if (currentVersionCode != null && currentVersionCode > 0L) {
                val remoteCode = computeSyntheticVersionCode(remoteTag)
                val currentSyntheticCode = computeSyntheticVersionCode(currentVersion)
                if (remoteCode != null && currentSyntheticCode == currentVersionCode && remoteCode > currentVersionCode) {
                    return true
                }
            }
            return false
        }

        @Suppress("UNCHECKED_CAST")
        internal fun parseReleaseMap(
            root: Map<String, Any?>,
            allowPrerelease: Boolean = true
        ): GitHubReleaseInfo? = runCatching {
            if ((root["draft"] as? Boolean) == true) return@runCatching null
            if (!allowPrerelease && (root["prerelease"] as? Boolean) == true) return@runCatching null

            val rawTagName = (root["tag_name"] as? String)?.trim().orEmpty()
            val rawReleaseName = (root["name"] as? String)?.trim().orEmpty()
            val tagName = rawTagName.ifBlank { rawReleaseName }
            if (tagName.isBlank()) return@runCatching null

            val releaseName = rawReleaseName.ifBlank { tagName }
            val releaseNotes = (root["body"] as? String)?.trim().orEmpty()
            val publishedAt = (root["published_at"] as? String)?.trim().orEmpty()
            val assets = root["assets"] as? List<Any?> ?: emptyList()

            var fallbackUrl = ""
            var fallbackName = ""
            var fallbackSize = 0L

            var preferredUrl = ""
            var preferredName = ""
            var preferredSize = 0L

            for (item in assets) {
                val assetMap = item as? Map<String, Any?> ?: continue
                val assetName = (assetMap["name"] as? String)?.trim().orEmpty()
                val downloadUrl = (assetMap["browser_download_url"] as? String)?.trim().orEmpty()
                val contentType = (assetMap["content_type"] as? String)?.trim().orEmpty()
                if (downloadUrl.isBlank()) continue

                val urlPath = downloadUrl.substringBefore('?').substringBefore('#')
                val isApk = assetName.endsWith(".apk", ignoreCase = true) ||
                    urlPath.endsWith(".apk", ignoreCase = true) ||
                    contentType.equals("application/vnd.android.package-archive", ignoreCase = true)
                if (!isApk) continue

                val resolvedName = assetName.ifBlank {
                    urlPath.substringAfterLast('/').ifBlank { "app-release.apk" }
                }
                val assetSize = (assetMap["size"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L

                if (fallbackUrl.isBlank()) {
                    fallbackUrl = downloadUrl
                    fallbackName = resolvedName
                    fallbackSize = assetSize
                }
                if (!resolvedName.contains("debug", ignoreCase = true)) {
                    preferredUrl = downloadUrl
                    preferredName = resolvedName
                    preferredSize = assetSize
                    break
                }
            }

            val matchedUrl = preferredUrl.ifBlank { fallbackUrl }
            val matchedName = preferredName.ifBlank { fallbackName }
            val matchedSize = if (preferredUrl.isNotBlank()) preferredSize else fallbackSize

            if (matchedUrl.isBlank()) return@runCatching null

            val normalizedFromTag = normalizeVersionTag(tagName)
            val normalizedFromName = normalizeVersionTag(releaseName)
            val normalizedFromAsset = normalizeVersionTag(matchedName)
            val normalizedVersion = when {
                parseVersionComponents(normalizedFromTag) != null -> normalizedFromTag
                parseVersionComponents(normalizedFromName) != null -> normalizedFromName
                parseVersionComponents(normalizedFromAsset) != null -> normalizedFromAsset
                else -> normalizedFromTag.ifBlank { tagName }
            }
            val effectiveTagName = if (parseVersionComponents(tagName) != null) {
                tagName
            } else {
                "v$normalizedVersion"
            }

            GitHubReleaseInfo(
                tagName = effectiveTagName,
                versionName = normalizedVersion,
                releaseName = releaseName,
                releaseNotes = releaseNotes,
                publishedAt = publishedAt,
                apkDownloadUrl = matchedUrl,
                apkAssetName = matchedName,
                apkSizeBytes = matchedSize
            )
        }.getOrNull()

        @Suppress("UNCHECKED_CAST")
        fun parseLatestRelease(jsonString: String): GitHubReleaseInfo? {
            if (jsonString.isBlank()) return null
            val root = runCatching { SimpleJsonParser.parse(jsonString) as? Map<String, Any?> }
                .getOrNull() ?: return null
            return parseReleaseMap(root)
        }

        @Suppress("UNCHECKED_CAST")
        internal fun parseReleasesList(jsonString: String): List<GitHubReleaseInfo>? {
            if (jsonString.isBlank()) return null
            val list = runCatching { SimpleJsonParser.parse(jsonString) as? List<Any?> }
                .getOrNull() ?: return null

            val stableReleases = ArrayList<GitHubReleaseInfo>()
            val prereleases = ArrayList<GitHubReleaseInfo>()

            for (item in list) {
                val map = item as? Map<String, Any?> ?: continue
                if ((map["draft"] as? Boolean) == true) continue
                val info = parseReleaseMap(map) ?: continue
                if ((map["prerelease"] as? Boolean) == true) {
                    prereleases.add(info)
                } else {
                    stableReleases.add(info)
                }
            }

            return if (stableReleases.isNotEmpty()) stableReleases else prereleases
        }

        internal fun selectLatestRelease(releases: List<GitHubReleaseInfo>): GitHubReleaseInfo? {
            if (releases.isEmpty()) return null
            var best = releases.first()
            for (i in 1 until releases.size) {
                val candidate = releases[i]
                if (isNewerVersion(candidate.tagName, best.tagName)) {
                    best = candidate
                }
            }
            return best
        }
    }
}

/**
 * Pure-Kotlin JSON parser used for GitHub Releases API payloads so parsing and unit tests
 * work identically on Android devices and pure JVM test environments without Android stub issues.
 */
internal object SimpleJsonParser {

    fun parse(json: String): Any? {
        val parser = Cursor(json.trimStart('\uFEFF'))
        parser.skipWhitespace()
        val value = parser.readValue()
        parser.skipWhitespace()
        return value
    }

    private class Cursor(private val input: String) {
        private var index = 0

        fun skipWhitespace() {
            while (index < input.length && input[index].isWhitespace()) {
                index++
            }
        }

        fun readValue(): Any? {
            skipWhitespace()
            if (index >= input.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val ch = input[index]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't', 'f' -> readBoolean()
                'n' -> readNull()
                '-', in '0'..'9' -> readNumber()
                else -> throw IllegalArgumentException("Unexpected character '$ch' at $index")
            }
        }

        private fun readObject(): Map<String, Any?> {
            val result = LinkedHashMap<String, Any?>()
            index++ // consume '{'
            skipWhitespace()
            if (index < input.length && input[index] == '}') {
                index++
                return result
            }
            while (index < input.length) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                if (index >= input.length || input[index] != ':') {
                    throw IllegalArgumentException("Expected ':' at $index")
                }
                index++ // consume ':'
                val value = readValue()
                result[key] = value
                skipWhitespace()
                if (index < input.length && input[index] == ',') {
                    index++
                    continue
                }
                if (index < input.length && input[index] == '}') {
                    index++
                    return result
                }
                throw IllegalArgumentException("Expected ',' or '}' at $index")
            }
            throw IllegalArgumentException("Unterminated JSON object")
        }

        private fun readArray(): List<Any?> {
            val result = ArrayList<Any?>()
            index++ // consume '['
            skipWhitespace()
            if (index < input.length && input[index] == ']') {
                index++
                return result
            }
            while (index < input.length) {
                val value = readValue()
                result.add(value)
                skipWhitespace()
                if (index < input.length && input[index] == ',') {
                    index++
                    continue
                }
                if (index < input.length && input[index] == ']') {
                    index++
                    return result
                }
                throw IllegalArgumentException("Expected ',' or ']' at $index")
            }
            throw IllegalArgumentException("Unterminated JSON array")
        }

        private fun readString(): String {
            if (index >= input.length || input[index] != '"') {
                throw IllegalArgumentException("Expected '\"' at $index")
            }
            index++ // consume opening quote
            val sb = StringBuilder()
            while (index < input.length) {
                val ch = input[index++]
                if (ch == '"') return sb.toString()
                if (ch == '\\') {
                    if (index >= input.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = input[index++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (index + 4 > input.length) throw IllegalArgumentException("Invalid unicode escape")
                            val hex = input.substring(index, index + 4)
                            sb.append(hex.toInt(16).toChar())
                            index += 4
                        }
                        else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                    }
                } else {
                    sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun readBoolean(): Boolean {
            return if (input.startsWith("true", index)) {
                index += 4
                true
            } else if (input.startsWith("false", index)) {
                index += 5
                false
            } else {
                throw IllegalArgumentException("Invalid boolean at $index")
            }
        }

        private fun readNull(): Any? {
            if (input.startsWith("null", index)) {
                index += 4
                return null
            }
            throw IllegalArgumentException("Invalid null at $index")
        }

        private fun readNumber(): Number {
            val start = index
            if (input[index] == '-') index++
            while (index < input.length && input[index].isDigit()) index++
            var isFloating = false
            if (index < input.length && input[index] == '.') {
                isFloating = true
                index++
                while (index < input.length && input[index].isDigit()) index++
            }
            if (index < input.length && (input[index] == 'e' || input[index] == 'E')) {
                isFloating = true
                index++
                if (index < input.length && (input[index] == '+' || input[index] == '-')) index++
                while (index < input.length && input[index].isDigit()) index++
            }
            val token = input.substring(start, index)
            return if (isFloating) token.toDouble() else token.toLong()
        }
    }
}
