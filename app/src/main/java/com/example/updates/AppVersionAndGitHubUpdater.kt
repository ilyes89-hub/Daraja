package com.example.updates

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Single source of truth for the live installed app version & build number.
 * Always reads versionName and longVersionCode (API 28+, fallback versionCode)
 * directly from PackageManager.getPackageInfo(packageName, 0).
 */
object AppVersionInfo {
    data class Details(
        val versionName: String,
        val versionCode: Long
    ) {
        val normalizedName: String
            get() = SemanticVersion.stripPrefix(versionName)
    }

    fun current(context: Context): Details {
        val appContext = context.applicationContext
        return runCatching {
            val pm = appContext.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(appContext.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(appContext.packageName, 0)
            }
            val liveName = pkgInfo.versionName?.trim()?.takeIf { it.isNotEmpty() } ?: "1.0.0"
            val liveCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
            Details(
                versionName = SemanticVersion.stripPrefix(liveName),
                versionCode = if (liveCode > 0L) liveCode else 1L
            )
        }.getOrElse {
            Details(versionName = "1.0.0", versionCode = 1L)
        }
    }

    /** Convenience alias kept for existing call sites. */
    fun get(context: Context): Details = current(context)
}

/**
 * Strict integer-segment semantic version parser & comparator.
 * Strips any leading "v"/"V" and compares numeric segments cleanly so:
 * - "1.2.10" > "1.2.2"
 * - "v1.3.0" > "1.2.0"
 * - "v1.2" == "1.2.0"
 */
data class SemanticVersion(
    val segments: List<Int>
) : Comparable<SemanticVersion> {

    val major: Int get() = segments.getOrElse(0) { 0 }
    val minor: Int get() = segments.getOrElse(1) { 0 }
    val patch: Int get() = segments.getOrElse(2) { 0 }

    override fun compareTo(other: SemanticVersion): Int {
        val maxLen = maxOf(segments.size, other.segments.size)
        for (i in 0 until maxLen) {
            val a = segments.getOrElse(i) { 0 }
            val b = other.segments.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val NUMERIC_PREFIX_REGEX = Regex("^(\\d+(?:\\.\\d+)*)")

        fun stripPrefix(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V").trim()

        fun parse(raw: String): SemanticVersion? {
            val cleaned = stripPrefix(raw)
            if (cleaned.isEmpty()) return null
            val match = NUMERIC_PREFIX_REGEX.find(cleaned) ?: return null
            val nums = match.groupValues[1]
                .split('.')
                .mapNotNull { it.toIntOrNull() }
            if (nums.isEmpty()) return null
            return SemanticVersion(nums)
        }

        /**
         * Returns positive if [remote] > [local], 0 if equal, negative if [remote] < [local].
         */
        fun compare(remote: String, local: String): Int {
            val r = parse(remote)
            val l = parse(local)
            if (r != null && l != null) return r.compareTo(l)
            return stripPrefix(remote).compareTo(stripPrefix(local), ignoreCase = true)
        }

        /**
         * Strips leading "v"/"V" and returns true strictly when [latestTag] > [currentInstalledVersionName].
         */
        fun isNewerVersion(latestTag: String, currentInstalledVersionName: String): Boolean =
            compare(latestTag, currentInstalledVersionName) > 0
    }
}

data class GitHubReleaseInfo(
    val tagName: String,
    val cleanVersion: String,
    val title: String,
    val notes: String,
    val publishedAt: String?,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long?,
    val apkName: String?
)

sealed class UpdateCheckResult {
    data object Idle : UpdateCheckResult()
    data object Checking : UpdateCheckResult()
    data class UpdateAvailable(
        val release: GitHubReleaseInfo,
        val localVersion: String
    ) : UpdateCheckResult()
    data class UpToDate(
        val localVersion: String,
        val latestTag: String?
    ) : UpdateCheckResult()
    data class NoReleasePublished(
        val releasesUrl: String = GitHubUpdateChecker.RELEASES_PAGE_URL
    ) : UpdateCheckResult()
    data class Error(
        val messageAr: String,
        val releasesUrl: String = GitHubUpdateChecker.RELEASES_PAGE_URL
    ) : UpdateCheckResult()
}

/**
 * Lightweight GitHub Releases update checker & release notes fetcher for `ilyes89-hub/Daraja`.
 * Uses a standalone OkHttpClient WITHOUT any PROGRES HMAC headers.
 */
object GitHubUpdateChecker {
    const val REPO_RELEASES_LIST_URL =
        "https://api.github.com/repos/ilyes89-hub/Daraja/releases"
    const val REPO_LATEST_RELEASE_URL =
        "https://api.github.com/repos/ilyes89-hub/Daraja/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/ilyes89-hub/Daraja/releases"
    const val ALLOWED_RELEASE_APK_PREFIX =
        "https://github.com/ilyes89-hub/Daraja/releases/download/"
    private const val ALLOWED_HTML_URL_PREFIX =
        "https://github.com/ilyes89-hub/Daraja/"
    private const val ACCEPT_HEADER = "application/vnd.github+json"
    private const val USER_AGENT_HEADER = "Daraja-Android-App"

    /**
     * Strictly accepts only HTTPS APK download URLs hosted directly under
     * `https://github.com/ilyes89-hub/Daraja/releases/download/`.
     */
    fun isTrustedApkDownloadUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith(ALLOWED_RELEASE_APK_PREFIX)) return false
        if (trimmed.contains('\\') || trimmed.contains("..") || trimmed.any { it.isWhitespace() }) return false
        val parsed = trimmed.toHttpUrlOrNull() ?: return false
        return parsed.isHttps &&
            parsed.host.equals("github.com", ignoreCase = true) &&
            parsed.username.isEmpty() &&
            parsed.password.isEmpty() &&
            parsed.encodedPath.startsWith("/ilyes89-hub/Daraja/releases/download/") &&
            parsed.encodedPath.lowercase(Locale.ROOT).endsWith(".apk")
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun checkForUpdates(currentVersionName: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(REPO_LATEST_RELEASE_URL)
                    .get()
                    .header("Accept", ACCEPT_HEADER)
                    .header("User-Agent", USER_AGENT_HEADER)
                    .build()

                client.newCall(request).execute().use { response ->
                    val code = response.code
                    when {
                        code == 404 -> {
                            return@withContext UpdateCheckResult.NoReleasePublished(RELEASES_PAGE_URL)
                        }
                        code == 403 || code == 429 -> {
                            return@withContext UpdateCheckResult.Error(
                                messageAr = "تم تجاوز حد الطلبات من GitHub مؤقتاً أو المستودع خاص. يرجى المحاولة لاحقاً."
                            )
                        }
                        !response.isSuccessful -> {
                            return@withContext UpdateCheckResult.Error(
                                messageAr = "تعذر التحقق من التحديثات حالياً (رمز الخادم HTTP $code)."
                            )
                        }
                    }

                    val rawBody = response.body?.string().orEmpty()
                    val release = parseReleaseJson(rawBody)
                        ?: return@withContext UpdateCheckResult.Error(
                            messageAr = "وصلت استجابة غير متوقعة من GitHub. يرجى المحاولة مجدداً."
                        )

                    if (SemanticVersion.isNewerVersion(release.cleanVersion, currentVersionName)) {
                        UpdateCheckResult.UpdateAvailable(
                            release = release,
                            localVersion = SemanticVersion.stripPrefix(currentVersionName)
                        )
                    } else {
                        UpdateCheckResult.UpToDate(
                            localVersion = SemanticVersion.stripPrefix(currentVersionName),
                            latestTag = release.cleanVersion
                        )
                    }
                }
            } catch (_: UnknownHostException) {
                UpdateCheckResult.Error(
                    messageAr = "لا يوجد اتصال بالإنترنت. تحقق من الشبكة وحاول مجدداً."
                )
            } catch (_: SocketTimeoutException) {
                UpdateCheckResult.Error(
                    messageAr = "انتهت مهلة الاتصال بـ GitHub. يرجى المحاولة مرة أخرى."
                )
            } catch (_: IOException) {
                UpdateCheckResult.Error(
                    messageAr = "تعذر الاتصال بخادم GitHub الآن. تحقق من الاتصال وحاول مجدداً."
                )
            } catch (_: Exception) {
                UpdateCheckResult.Error(
                    messageAr = "حدث خطأ غير متوقع أثناء البحث عن تحديثات."
                )
            }
        }

    /**
     * Fetches release notes from `/releases`:
     * 1. Matches the currently installed version tag first (normalized semver match).
     * 2. Falls back to `/releases/latest` (or first non-draft release).
     * Caches the result locally in SharedPreferences keyed by version tag.
     */
    suspend fun fetchReleaseNotesForVersion(
        context: Context,
        currentVersionName: String
    ): GitHubReleaseInfo? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val normalizedCurrent = SemanticVersion.stripPrefix(currentVersionName)
        try {
            val listRequest = Request.Builder()
                .url("$REPO_RELEASES_LIST_URL?per_page=20")
                .get()
                .header("Accept", ACCEPT_HEADER)
                .header("User-Agent", USER_AGENT_HEADER)
                .build()

            val releases = client.newCall(listRequest).execute().use { response ->
                if (!response.isSuccessful) emptyList()
                else parseReleasesArray(response.body?.string().orEmpty())
            }

            if (releases.isNotEmpty()) {
                val exactMatch = releases.firstOrNull {
                    SemanticVersion.compare(it.cleanVersion, normalizedCurrent) == 0 ||
                        it.cleanVersion.equals(normalizedCurrent, ignoreCase = true)
                }
                val chosen = exactMatch ?: releases.first()
                AppUpdatePreferences.cacheReleaseNotes(appContext, normalizedCurrent, chosen)
                if (chosen.cleanVersion != normalizedCurrent) {
                    AppUpdatePreferences.cacheReleaseNotes(appContext, chosen.cleanVersion, chosen)
                }
                return@withContext chosen
            }

            // Fallback to /releases/latest
            val latestRequest = Request.Builder()
                .url(REPO_LATEST_RELEASE_URL)
                .get()
                .header("Accept", ACCEPT_HEADER)
                .header("User-Agent", USER_AGENT_HEADER)
                .build()

            val latest = client.newCall(latestRequest).execute().use { response ->
                if (!response.isSuccessful) null
                else parseReleaseJson(response.body?.string().orEmpty())
            }
            if (latest != null) {
                AppUpdatePreferences.cacheReleaseNotes(appContext, normalizedCurrent, latest)
                if (latest.cleanVersion != normalizedCurrent) {
                    AppUpdatePreferences.cacheReleaseNotes(appContext, latest.cleanVersion, latest)
                }
                return@withContext latest
            }
        } catch (_: Exception) {
            // Fall through to cached notes
        }
        AppUpdatePreferences.getCachedReleaseNotes(appContext, normalizedCurrent)
    }

    internal fun parseReleasesArray(rawJson: String): List<GitHubReleaseInfo> = runCatching {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val array = JSONArray(trimmed)
        val out = mutableListOf<GitHubReleaseInfo>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            if (obj.optBoolean("draft", false)) continue
            val parsed = parseReleaseObject(obj) ?: continue
            out.add(parsed)
        }
        out
    }.getOrDefault(emptyList())

    internal fun parseReleaseJson(rawJson: String): GitHubReleaseInfo? = runCatching {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) return null
        parseReleaseObject(JSONObject(trimmed))
    }.getOrNull()

    private fun parseReleaseObject(obj: JSONObject): GitHubReleaseInfo? {
        val rawTag = obj.optString("tag_name", "").trim()
        if (rawTag.isBlank()) return null
        val cleanVersion = SemanticVersion.stripPrefix(rawTag)
        val title = obj.optString("name", "").trim().ifBlank { "v$cleanVersion" }
        val notes = obj.optString("body", "").trim()
        val publishedAt = obj.optString("published_at", "").trim().takeIf { it.isNotEmpty() }
        val htmlUrl = obj.optString("html_url", "")
            .trim()
            .takeIf { it.startsWith(ALLOWED_HTML_URL_PREFIX) }
            ?: RELEASES_PAGE_URL

        var apkUrl: String? = null
        var apkSize: Long? = null
        var apkName: String? = null
        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "").trim()
                val dlUrl = asset.optString("browser_download_url", "").trim()
                if (name.lowercase(Locale.ROOT).endsWith(".apk") && isTrustedApkDownloadUrl(dlUrl)) {
                    apkUrl = dlUrl
                    apkName = name
                    val size = asset.optLong("size", -1L)
                    apkSize = if (size > 0L) size else null
                    break
                }
            }
        }

        return GitHubReleaseInfo(
            tagName = rawTag,
            cleanVersion = cleanVersion,
            title = title,
            notes = notes,
            publishedAt = publishedAt,
            htmlUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            apkSizeBytes = apkSize,
            apkName = apkName
        )
    }

    fun formatPublishedDate(iso: String?): String? {
        if (iso.isNullOrBlank()) return null
        val datePart = iso.substringBefore("T").trim()
        return datePart.takeIf { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) }
    }

    fun formatFileSize(bytes: Long?): String? {
        if (bytes == null || bytes <= 0L) return null
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun openExternalUrl(context: Context, url: String) {
        val safeUrl = url.trim()
        if (!safeUrl.startsWith("https://")) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
