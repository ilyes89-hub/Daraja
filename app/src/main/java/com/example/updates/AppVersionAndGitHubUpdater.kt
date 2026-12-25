package com.example.updates

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Single source of truth for the live installed app version & build number.
 * Always reads from PackageInfo first, falling back to BuildConfig.
 */
object AppVersionInfo {
    data class Details(
        val versionName: String,
        val versionCode: Long
    )

    fun get(context: Context): Details {
        return runCatching {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            val liveName = pkgInfo.versionName?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
            val liveCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
            Details(
                versionName = liveName.trim(),
                versionCode = if (liveCode > 0L) liveCode else BuildConfig.VERSION_CODE.toLong()
            )
        }.getOrElse {
            Details(
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE.toLong()
            )
        }
    }
}

/**
 * Strict integer-based semantic version parser & comparator (major.minor.patch).
 * Examples:
 * - "1.10.0" > "1.2.0"
 * - "v2.0.0" > "1.9.9"
 * - "v1.2" == "1.2.0"
 */
data class SemanticVersion(
    val major: Int,
    val minor: Int,
    val patch: Int
) : Comparable<SemanticVersion> {

    override fun compareTo(other: SemanticVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        return patch.compareTo(other.patch)
    }

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val SEMVER_REGEX = Regex("^(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?")

        fun stripPrefix(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V").trim()

        fun parse(raw: String): SemanticVersion? {
            val cleaned = stripPrefix(raw)
            if (cleaned.isEmpty()) return null
            val match = SEMVER_REGEX.find(cleaned) ?: return null
            val maj = match.groupValues[1].toIntOrNull() ?: return null
            val min = match.groupValues.getOrNull(2)?.takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
            val pat = match.groupValues.getOrNull(3)?.takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
            return SemanticVersion(maj, min, pat)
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
    }
}

data class GitHubReleaseInfo(
    val tagName: String,
    val cleanVersion: String,
    val title: String,
    val notes: String,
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
 * Lightweight GitHub Releases update checker for `ilyes89-hub/Daraja`.
 * Uses a standalone OkHttpClient WITHOUT any PROGRES HMAC headers.
 */
object GitHubUpdateChecker {
    const val REPO_LATEST_RELEASE_URL =
        "https://api.github.com/repos/ilyes89-hub/Daraja/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/ilyes89-hub/Daraja/releases"
    private const val ACCEPT_HEADER = "application/vnd.github+json"
    private const val USER_AGENT_HEADER = "Daraja-Android-App"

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

                    val cmp = SemanticVersion.compare(release.cleanVersion, currentVersionName)
                    if (cmp > 0) {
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

    internal fun parseReleaseJson(rawJson: String): GitHubReleaseInfo? = runCatching {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) return null
        val obj = JSONObject(trimmed)
        val rawTag = obj.optString("tag_name", "").trim()
        if (rawTag.isBlank()) return null
        val cleanVersion = SemanticVersion.stripPrefix(rawTag)
        val title = obj.optString("name", "").trim().ifBlank { "v$cleanVersion" }
        val notes = obj.optString("body", "").trim()
        val htmlUrl = obj.optString("html_url", "")
            .trim()
            .takeIf { it.startsWith("https://") }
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
                if (name.lowercase(Locale.ROOT).endsWith(".apk") && dlUrl.startsWith("https://")) {
                    apkUrl = dlUrl
                    apkName = name
                    val size = asset.optLong("size", -1L)
                    apkSize = if (size > 0L) size else null
                    break
                }
            }
        }

        GitHubReleaseInfo(
            tagName = rawTag,
            cleanVersion = cleanVersion,
            title = title,
            notes = notes,
            htmlUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            apkSizeBytes = apkSize,
            apkName = apkName
        )
    }.getOrNull()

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
