package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.api.AcademicPeriod
import com.example.api.AcademicTranscript
import com.example.api.AcademicYear
import com.example.api.AcademicYearDebt
import com.example.api.AnnualTranscriptSummary
import com.example.api.AuthResponse
import com.example.api.ContinuousAssessment
import com.example.api.CourseCoefficient
import com.example.api.CourseSession
import com.example.api.Enrollment
import com.example.api.ExamResult
import com.example.api.ProgresEndpoints
import com.example.api.ProgresSchemaValidator
import com.example.api.SchemaValidationException
import com.example.api.StudentBasicInfo
import com.example.api.StudentDetailedInfo
import com.example.api.StudentDischarge
import com.example.api.StudentGroup
import com.example.security.EncryptedAcademicCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.UnknownServiceException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import javax.net.ssl.SSLHandshakeException
import kotlin.random.Random

/**
 * Five explicit network failure classifications requested by specification:
 * (a) CORS / blocked by browser or preview environment
 * (b) Timeout (25s with 1 automatic retry & exponential backoff)
 * (c) DNS / no internet
 * (d) HTTP status code (401/403/404/5xx) with status text
 * (e) Invalid / unreadable response
 */
enum class NetworkFailureCategory(val codeLabel: String) {
    CORS_OR_PREVIEW_BLOCKED("(a) CORS / Blocked by preview or firewall"),
    TIMEOUT("(b) Timeout (25s + 1 automatic retry)"),
    DNS_OR_NO_INTERNET("(c) DNS / No internet"),
    HTTP_STATUS_CODE("(d) HTTP status code"),
    INVALID_UNREADABLE_RESPONSE("(e) Invalid / unreadable response")
}

/**
 * Privacy-safe technical metadata for the "Technical details" expandable panel.
 * Contains ONLY host name, sanitized endpoint path, HTTP method, status code/text,
 * timeout/retry count, and failure classification — NEVER passwords, tokens, or personal data.
 */
data class NetworkTechnicalDetails(
    val category: NetworkFailureCategory,
    val host: String,
    val endpointPath: String,
    val httpMethod: String,
    val httpStatusCode: Int? = null,
    val httpStatusText: String? = null,
    val timeoutSeconds: Int = ProgresApiClient.TIMEOUT_SECONDS.toInt(),
    val attemptCount: Int = 1,
    val diagnosticSummary: String
) {
    fun formatMultiLineReport(): String = buildString {
        appendLine("Category: ${category.codeLabel}")
        appendLine("Host: $host")
        appendLine("Endpoint: $httpMethod $endpointPath")
        if (httpStatusCode != null) {
            appendLine("HTTP Status: $httpStatusCode ${httpStatusText ?: ""}".trim())
        } else {
            appendLine("HTTP Status: — (no HTTP response received)")
        }
        appendLine("Timeout & Retry: ${timeoutSeconds}s timeout • $attemptCount attempt(s) (exponential backoff)")
        append("Details: $diagnosticSummary")
    }
}

/**
 * Typed outcomes for every PROGRES API call.
 * Every failure carries both a specific user-facing message and a privacy-sanitized
 * `NetworkTechnicalDetails` object for the "Technical details" button.
 */
sealed class ProgresResult<out T> {
    data class Success<T>(
        val data: T,
        val lastSyncedIso: String,
        val isStaleOffline: Boolean
    ) : ProgresResult<T>()

    sealed class Failure : ProgresResult<Nothing>() {
        abstract val technicalDetails: NetworkTechnicalDetails

        data class CorsOrPreviewBlocked(
            override val technicalDetails: NetworkTechnicalDetails
        ) : Failure()

        data class Timeout(
            override val technicalDetails: NetworkTechnicalDetails
        ) : Failure()

        data class DnsOrNoInternet(
            override val technicalDetails: NetworkTechnicalDetails
        ) : Failure()

        data class WrongCredentials(
            val statusCode: Int,
            val statusText: String,
            override val technicalDetails: NetworkTechnicalDetails
        ) : Failure()

        data class SessionExpired(
            val statusCode: Int,
            val statusText: String,
            override val technicalDetails: NetworkTechnicalDetails
        ) : Failure()

        data class HttpStatusError(
            val statusCode: Int,
            val statusText: String,
            override val technicalDetails: NetworkTechnicalDetails
        ) : Failure()

        data class InvalidOrUnreadableResponse(
            val schemaName: String,
            val reason: String,
            override val technicalDetails: NetworkTechnicalDetails
        ) : Failure()

        fun toUserFacingMessage(): String = when (this) {
            is CorsOrPreviewBlocked ->
                "This preview cannot reach the server; it will work in the installed Android app. " +
                    "(Connection to ${technicalDetails.host}${technicalDetails.endpointPath} was blocked by CORS or the preview firewall.)"

            is Timeout ->
                "Request to ${technicalDetails.host} (${technicalDetails.endpointPath}) timed out after " +
                    "${technicalDetails.timeoutSeconds}s (${technicalDetails.attemptCount} attempts with exponential backoff). " +
                    "If you are in the browser preview, progres.mesrs.dz often drops cloud-preview connections: " +
                    "This preview cannot reach the server; it will work in the installed Android app."

            is DnsOrNoInternet ->
                "DNS lookup failed or no internet connection: could not reach ${technicalDetails.host} (${technicalDetails.endpointPath})."

            is WrongCredentials ->
                "HTTP $statusCode $statusText — Wrong registration number or password rejected by ${technicalDetails.host} (${technicalDetails.endpointPath})."

            is SessionExpired ->
                "HTTP $statusCode $statusText — Your PROGRES session expired on ${technicalDetails.host}. Please sign in again."

            is HttpStatusError ->
                "HTTP $statusCode $statusText — Official server ${technicalDetails.host} returned an error for ${technicalDetails.endpointPath}."

            is InvalidOrUnreadableResponse ->
                "Couldn't read data from the server – not showing possibly wrong numbers. " +
                    "(Schema/parse mismatch on $schemaName at ${technicalDetails.host}${technicalDetails.endpointPath}: $reason)"
        }

        fun toDiagnosticReason(): String = when (this) {
            is CorsOrPreviewBlocked -> "${technicalDetails.category.codeLabel}: ${technicalDetails.diagnosticSummary}"
            is Timeout -> "${technicalDetails.category.codeLabel} on ${technicalDetails.endpointPath}"
            is DnsOrNoInternet -> "${technicalDetails.category.codeLabel}: ${technicalDetails.diagnosticSummary}"
            is WrongCredentials -> "HTTP $statusCode $statusText (Wrong credentials)"
            is SessionExpired -> "HTTP $statusCode $statusText (Session expired)"
            is HttpStatusError -> "HTTP $statusCode $statusText on ${technicalDetails.endpointPath}"
            is InvalidOrUnreadableResponse -> "Invalid response on $schemaName ($reason)"
        }
    }
}

/**
 * Production HTTPS client for the official PROGRES / WebEtu (MESRS) portal.
 *
 * Verified against attached source (`lib/core/network/api_client.dart` & `auth_repository_impl.dart`):
 * - Base URL: `https://progres.mesrs.dz/api` (`https://quittance.mesrs.dz/api` for discharge)
 * - Login Endpoint: `POST /authentication/v1/`
 * - Headers: `Content-Type: application/json`, `authorization: <token>` (raw token, no Bearer prefix)
 * - Request Body: `{"username":"<username>","password":"<password>"}`
 * - Timeout: 25 seconds (within 20-30s requirement, matching Dio's 30s timeout)
 * - Retry Policy: 1 automatic retry (2 total attempts) with exponential backoff on timeout, transient network error, or HTTP 5xx/429.
 */
class ProgresApiClient(
    private val context: Context,
    private val encryptedCache: EncryptedAcademicCache
) {
    /**
     * Network interceptor that verifies any redirect stays strictly on HTTPS and within
     * `ProgresEndpoints.ALLOWED_HOSTS` (`progres.mesrs.dz` or `quittance.mesrs.dz`).
     */
    private val hostAllowlistInterceptor = Interceptor { chain ->
        val request = chain.request()
        val url = request.url
        if (!url.isHttps || url.host !in ProgresEndpoints.ALLOWED_HOSTS) {
            throw SecurityException("Blocked request to untrusted host: ${url.host}")
        }
        chain.proceed(request)
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
        .followRedirects(true)
        .followSslRedirects(true)
        .addNetworkInterceptor(hostAllowlistInterceptor)
        .build()

    fun isNetworkAvailable(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    private fun currentIsoTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private fun validateOfficialUrl(fullUrl: String): Pair<String, String> {
        val parsed = fullUrl.toHttpUrlOrNull()
            ?: throw SecurityException("Malformed URL rejected")
        if (!parsed.isHttps) {
            throw SecurityException("Cleartext HTTP is strictly prohibited")
        }
        if (parsed.host !in ProgresEndpoints.ALLOWED_HOSTS) {
            throw SecurityException("Untrusted host rejected: ${parsed.host}")
        }
        return parsed.host to sanitizeEndpointPath(parsed.encodedPath)
    }

    /**
     * Executes an OkHttp request with 1 automatic retry and exponential backoff (1,500ms + jitter)
     * when a timeout, transient socket error, or HTTP 5xx/429/408 occurs.
     */
    private suspend fun executeWithRetry(request: Request): Pair<Response, Int> {
        var attempt = 1
        var lastException: Exception? = null

        while (attempt <= MAX_ATTEMPTS) {
            try {
                val response = okHttpClient.newCall(request).execute()
                val code = response.code
                val isTransientHttp = code == 408 || code == 429 || code in 500..599
                if (isTransientHttp && attempt < MAX_ATTEMPTS) {
                    response.close()
                    val backoffMs = INITIAL_RETRY_BACKOFF_MS * (1L shl (attempt - 1)) + Random.nextLong(100L, 450L)
                    delay(backoffMs)
                    attempt += 1
                    continue
                }
                return response to attempt
            } catch (e: Exception) {
                lastException = e
                val isRetryable = e is SocketTimeoutException ||
                    e is InterruptedIOException ||
                    e is ConnectException ||
                    e is SocketException
                if (isRetryable && attempt < MAX_ATTEMPTS) {
                    val backoffMs = INITIAL_RETRY_BACKOFF_MS * (1L shl (attempt - 1)) + Random.nextLong(100L, 450L)
                    delay(backoffMs)
                    attempt += 1
                } else {
                    throw RetryExhaustedException(attempt, e)
                }
            }
        }
        throw RetryExhaustedException(attempt, lastException ?: IOException("Request failed after $attempt attempts"))
    }

    private class RetryExhaustedException(
        val attemptsMade: Int,
        override val cause: Exception
    ) : Exception(cause.message, cause)

    /**
     * Authenticates with the student's PROGRES credentials:
     * - URL: `https://progres.mesrs.dz/api/authentication/v1/`
     * - Method: `POST`
     * - Headers: `Content-Type: application/json`
     * - Body: `{"username":"<username>","password":"<password>"}`
     * Never stores the password; stores only token, uuid, and etablissementId in AES-GCM storage.
     */
    suspend fun login(username: String, password: String): ProgresResult<AuthResponse> =
        withContext(Dispatchers.IO) {
            val fullUrl = "${ProgresEndpoints.PROGRES_BASE_URL}${ProgresEndpoints.login()}"
            val host = "progres.mesrs.dz"
            val safePath = "/api/authentication/v1/"
            val method = "POST"

            if (!isNetworkAvailable()) {
                return@withContext ProgresResult.Failure.DnsOrNoInternet(
                    NetworkTechnicalDetails(
                        category = NetworkFailureCategory.DNS_OR_NO_INTERNET,
                        host = host,
                        endpointPath = safePath,
                        httpMethod = method,
                        attemptCount = 0,
                        diagnosticSummary = "Device reports no active internet connection"
                    )
                )
            }

            var attemptsUsed = 1
            try {
                validateOfficialUrl(fullUrl)

                val payload = JSONObject().apply {
                    put("username", username.trim())
                    put("password", password)
                }.toString()

                val requestBuilder = Request.Builder()
                    .url(fullUrl)
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")

                val (response, attempts) = executeWithRetry(requestBuilder.build())
                attemptsUsed = attempts

                response.use { resp ->
                    val code = resp.code
                    val statusText = resolveHttpStatusText(code, resp.message)
                    val bodyStr = resp.body?.string() ?: ""

                    if (code == 401 || code == 403) {
                        return@withContext ProgresResult.Failure.WrongCredentials(
                            statusCode = code,
                            statusText = statusText,
                            technicalDetails = NetworkTechnicalDetails(
                                category = NetworkFailureCategory.HTTP_STATUS_CODE,
                                host = host,
                                endpointPath = safePath,
                                httpMethod = method,
                                httpStatusCode = code,
                                httpStatusText = statusText,
                                attemptCount = attemptsUsed,
                                diagnosticSummary = "HTTP $code $statusText returned by authentication endpoint"
                            )
                        )
                    }

                    if (!resp.isSuccessful) {
                        return@withContext ProgresResult.Failure.HttpStatusError(
                            statusCode = code,
                            statusText = statusText,
                            technicalDetails = NetworkTechnicalDetails(
                                category = NetworkFailureCategory.HTTP_STATUS_CODE,
                                host = host,
                                endpointPath = safePath,
                                httpMethod = method,
                                httpStatusCode = code,
                                httpStatusText = statusText,
                                attemptCount = attemptsUsed,
                                diagnosticSummary = "HTTP $code $statusText from $host"
                            )
                        )
                    }

                    if (bodyStr.isBlank()) {
                        return@withContext ProgresResult.Failure.InvalidOrUnreadableResponse(
                            schemaName = "AuthResponse",
                            reason = "Empty response body from server",
                            technicalDetails = NetworkTechnicalDetails(
                                category = NetworkFailureCategory.INVALID_UNREADABLE_RESPONSE,
                                host = host,
                                endpointPath = safePath,
                                httpMethod = method,
                                httpStatusCode = code,
                                httpStatusText = statusText,
                                attemptCount = attemptsUsed,
                                diagnosticSummary = "HTTP $code returned an empty body instead of AuthResponse JSON"
                            )
                        )
                    }

                    val auth = ProgresSchemaValidator.parseAuthResponse(bodyStr)
                    val syncedAt = currentIsoTimestamp()
                    encryptedCache.saveSession(
                        token = auth.token,
                        uuid = auth.uuid,
                        etablissementId = auth.etablissementId ?: 0,
                        userName = auth.userName,
                        expirationDate = auth.expirationDate ?: ""
                    )
                    ProgresResult.Success(
                        data = auth,
                        lastSyncedIso = syncedAt,
                        isStaleOffline = false
                    )
                }
            } catch (e: RetryExhaustedException) {
                classifyExceptionFailure(
                    exception = e.cause,
                    host = host,
                    safePath = safePath,
                    httpMethod = method,
                    attempts = e.attemptsMade
                )
            } catch (e: Exception) {
                classifyExceptionFailure(
                    exception = e,
                    host = host,
                    safePath = safePath,
                    httpMethod = method,
                    attempts = attemptsUsed
                )
            }
        }

    /**
     * Executes an authenticated GET against the official PROGRES or Quittance host,
     * with a 25s timeout, 1 automatic retry with exponential backoff, runtime schema validation,
     * and encrypted offline-first cache fallback.
     */
    private suspend fun <T> getWithEncryptedCache(
        baseUrl: String = ProgresEndpoints.PROGRES_BASE_URL,
        path: String,
        parser: (String) -> T
    ): ProgresResult<T> = withContext(Dispatchers.IO) {
        val fullUrl = "$baseUrl$path"
        val cacheKey = "$baseUrl$path"
        val (host, safePath) = try {
            validateOfficialUrl(fullUrl)
        } catch (e: SecurityException) {
            return@withContext ProgresResult.Failure.CorsOrPreviewBlocked(
                NetworkTechnicalDetails(
                    category = NetworkFailureCategory.CORS_OR_PREVIEW_BLOCKED,
                    host = "progres.mesrs.dz",
                    endpointPath = sanitizeEndpointPath(path),
                    httpMethod = "GET",
                    attemptCount = 0,
                    diagnosticSummary = sanitizeDiagnosticMessage(e.message ?: "Host policy rejection")
                )
            )
        }

        val token = encryptedCache.getToken()
        if (token.isNullOrBlank()) {
            return@withContext ProgresResult.Failure.SessionExpired(
                statusCode = 401,
                statusText = "Unauthorized (Missing Session Token)",
                technicalDetails = NetworkTechnicalDetails(
                    category = NetworkFailureCategory.HTTP_STATUS_CODE,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = "GET",
                    httpStatusCode = 401,
                    httpStatusText = "Unauthorized",
                    attemptCount = 0,
                    diagnosticSummary = "No active session token in Android Keystore"
                )
            )
        }

        if (!isNetworkAvailable()) {
            val offlineFailure = ProgresResult.Failure.DnsOrNoInternet(
                NetworkTechnicalDetails(
                    category = NetworkFailureCategory.DNS_OR_NO_INTERNET,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = "GET",
                    attemptCount = 0,
                    diagnosticSummary = "Device offline (no active internet capability)"
                )
            )
            return@withContext readFromCacheOrFail(cacheKey, host, safePath, parser, offlineFailure)
        }

        val requestBuilder = Request.Builder()
            .url(fullUrl)
            .get()
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .header("authorization", token)

        var attemptsUsed = 1
        try {
            val (response, attempts) = executeWithRetry(requestBuilder.build())
            attemptsUsed = attempts

            response.use { resp ->
                val code = resp.code
                val statusText = resolveHttpStatusText(code, resp.message)

                if (code == 401 || code == 403) {
                    return@withContext ProgresResult.Failure.SessionExpired(
                        statusCode = code,
                        statusText = statusText,
                        technicalDetails = NetworkTechnicalDetails(
                            category = NetworkFailureCategory.HTTP_STATUS_CODE,
                            host = host,
                            endpointPath = safePath,
                            httpMethod = "GET",
                            httpStatusCode = code,
                            httpStatusText = statusText,
                            attemptCount = attemptsUsed,
                            diagnosticSummary = "HTTP $code $statusText (session token expired or rejected)"
                        )
                    )
                }

                if (!resp.isSuccessful) {
                    val httpFailure = ProgresResult.Failure.HttpStatusError(
                        statusCode = code,
                        statusText = statusText,
                        technicalDetails = NetworkTechnicalDetails(
                            category = NetworkFailureCategory.HTTP_STATUS_CODE,
                            host = host,
                            endpointPath = safePath,
                            httpMethod = "GET",
                            httpStatusCode = code,
                            httpStatusText = statusText,
                            attemptCount = attemptsUsed,
                            diagnosticSummary = "HTTP $code $statusText from $host"
                        )
                    )
                    return@withContext readFromCacheOrFail(cacheKey, host, safePath, parser, httpFailure)
                }

                val rawBody = resp.body?.string() ?: ""
                val parsed = parser(rawBody)
                val syncedAt = currentIsoTimestamp()
                encryptedCache.putCachedResponse(cacheKey, rawBody, syncedAt)
                ProgresResult.Success(
                    data = parsed,
                    lastSyncedIso = syncedAt,
                    isStaleOffline = false
                )
            }
        } catch (e: RetryExhaustedException) {
            val classified = classifyExceptionFailure(
                exception = e.cause,
                host = host,
                safePath = safePath,
                httpMethod = "GET",
                attempts = e.attemptsMade
            )
            if (classified is ProgresResult.Failure.InvalidOrUnreadableResponse) {
                classified
            } else {
                readFromCacheOrFail(cacheKey, host, safePath, parser, classified)
            }
        } catch (e: Exception) {
            val classified = classifyExceptionFailure(
                exception = e,
                host = host,
                safePath = safePath,
                httpMethod = "GET",
                attempts = attemptsUsed
            )
            if (classified is ProgresResult.Failure.InvalidOrUnreadableResponse) {
                classified
            } else {
                readFromCacheOrFail(cacheKey, host, safePath, parser, classified)
            }
        }
    }

    /**
     * Maps any exception into one of the 5 strict user-requested categories:
     * (a) CORS / Blocked by preview or firewall
     * (b) Timeout
     * (c) DNS / No internet
     * (d) HTTP status code
     * (e) Invalid / unreadable response
     */
    private fun classifyExceptionFailure(
        exception: Exception,
        host: String,
        safePath: String,
        httpMethod: String,
        attempts: Int
    ): ProgresResult.Failure {
        val safeMsg = sanitizeDiagnosticMessage(exception.message ?: exception.javaClass.simpleName)

        return when (exception) {
            is SchemaValidationException -> {
                val cleanReason = sanitizeDiagnosticMessage(exception.reason)
                ProgresResult.Failure.InvalidOrUnreadableResponse(
                    schemaName = exception.schemaName,
                    reason = cleanReason,
                    technicalDetails = NetworkTechnicalDetails(
                        category = NetworkFailureCategory.INVALID_UNREADABLE_RESPONSE,
                        host = host,
                        endpointPath = safePath,
                        httpMethod = httpMethod,
                        attemptCount = attempts,
                        diagnosticSummary = "SchemaValidationException on ${exception.schemaName}: $cleanReason"
                    )
                )
            }

            is JSONException -> {
                ProgresResult.Failure.InvalidOrUnreadableResponse(
                    schemaName = "JSON",
                    reason = "Malformed JSON response",
                    technicalDetails = NetworkTechnicalDetails(
                        category = NetworkFailureCategory.INVALID_UNREADABLE_RESPONSE,
                        host = host,
                        endpointPath = safePath,
                        httpMethod = httpMethod,
                        attemptCount = attempts,
                        diagnosticSummary = "JSONException: response body is not valid JSON ($safeMsg)"
                    )
                )
            }

            is SocketTimeoutException, is InterruptedIOException -> {
                ProgresResult.Failure.Timeout(
                    NetworkTechnicalDetails(
                        category = NetworkFailureCategory.TIMEOUT,
                        host = host,
                        endpointPath = safePath,
                        httpMethod = httpMethod,
                        attemptCount = attempts,
                        diagnosticSummary = "${exception.javaClass.simpleName}: timed out after ${TIMEOUT_SECONDS}s × $attempts attempt(s)"
                    )
                )
            }

            is UnknownHostException, is NoRouteToHostException -> {
                ProgresResult.Failure.DnsOrNoInternet(
                    NetworkTechnicalDetails(
                        category = NetworkFailureCategory.DNS_OR_NO_INTERNET,
                        host = host,
                        endpointPath = safePath,
                        httpMethod = httpMethod,
                        attemptCount = attempts,
                        diagnosticSummary = "${exception.javaClass.simpleName}: DNS lookup or route to $host failed"
                    )
                )
            }

            is ConnectException, is SocketException, is UnknownServiceException, is SSLHandshakeException, is SSLException, is SecurityException -> {
                ProgresResult.Failure.CorsOrPreviewBlocked(
                    NetworkTechnicalDetails(
                        category = NetworkFailureCategory.CORS_OR_PREVIEW_BLOCKED,
                        host = host,
                        endpointPath = safePath,
                        httpMethod = httpMethod,
                        attemptCount = attempts,
                        diagnosticSummary = "${exception.javaClass.simpleName}: connection blocked/refused by preview network or TLS policy ($safeMsg)"
                    )
                )
            }

            else -> {
                if (safeMsg.contains("timeout", ignoreCase = true) || safeMsg.contains("timed out", ignoreCase = true)) {
                    ProgresResult.Failure.Timeout(
                        NetworkTechnicalDetails(
                            category = NetworkFailureCategory.TIMEOUT,
                            host = host,
                            endpointPath = safePath,
                            httpMethod = httpMethod,
                            attemptCount = attempts,
                            diagnosticSummary = "${exception.javaClass.simpleName}: $safeMsg"
                        )
                    )
                } else {
                    ProgresResult.Failure.CorsOrPreviewBlocked(
                        NetworkTechnicalDetails(
                            category = NetworkFailureCategory.CORS_OR_PREVIEW_BLOCKED,
                            host = host,
                            endpointPath = safePath,
                            httpMethod = httpMethod,
                            attemptCount = attempts,
                            diagnosticSummary = "${exception.javaClass.simpleName}: $safeMsg"
                        )
                    )
                }
            }
        }
    }

    private fun <T> readFromCacheOrFail(
        cacheKey: String,
        host: String,
        safePath: String,
        parser: (String) -> T,
        defaultFailure: ProgresResult.Failure
    ): ProgresResult<T> {
        val cached = encryptedCache.getCachedResponse(cacheKey) ?: return defaultFailure
        return try {
            val parsed = parser(cached.rawJson)
            ProgresResult.Success(
                data = parsed,
                lastSyncedIso = cached.lastSyncedIso,
                isStaleOffline = true
            )
        } catch (e: SchemaValidationException) {
            val cleanReason = sanitizeDiagnosticMessage(e.reason)
            ProgresResult.Failure.InvalidOrUnreadableResponse(
                schemaName = e.schemaName,
                reason = cleanReason,
                technicalDetails = NetworkTechnicalDetails(
                    category = NetworkFailureCategory.INVALID_UNREADABLE_RESPONSE,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = "GET",
                    attemptCount = 1,
                    diagnosticSummary = "Cached payload failed schema check on ${e.schemaName}: $cleanReason"
                )
            )
        } catch (e: Exception) {
            defaultFailure
        }
    }

    // --- Typed Endpoint Calls ---

    suspend fun getStudentBasicInfo(uuid: String): ProgresResult<StudentBasicInfo> =
        getWithEncryptedCache(
            path = ProgresEndpoints.studentBasicInfo(uuid),
            parser = ProgresSchemaValidator::parseStudentBasicInfo
        )

    suspend fun getStudentEnrollments(uuid: String): ProgresResult<List<Enrollment>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.studentEnrollments(uuid),
            parser = ProgresSchemaValidator::parseEnrollments
        )

    suspend fun getCurrentAcademicYear(): ProgresResult<AcademicYear> =
        getWithEncryptedCache(
            path = ProgresEndpoints.currentAcademicYear(),
            parser = ProgresSchemaValidator::parseAcademicYear
        )

    suspend fun getStudentDetailedInfo(uuid: String, academicYearId: Int): ProgresResult<StudentDetailedInfo> =
        getWithEncryptedCache(
            path = ProgresEndpoints.studentDetailedInfo(uuid, academicYearId),
            parser = ProgresSchemaValidator::parseStudentDetailedInfo
        )

    suspend fun getStudentProfileImage(uuid: String): ProgresResult<String> =
        getWithEncryptedCache(
            path = ProgresEndpoints.studentProfileImage(uuid),
            parser = { raw -> ProgresSchemaValidator.sanitizeServerText(raw.trim('"')) }
        )

    suspend fun getInstitutionLogo(etablissementId: Int): ProgresResult<String> =
        getWithEncryptedCache(
            path = ProgresEndpoints.institutionLogo(etablissementId),
            parser = { raw -> ProgresSchemaValidator.sanitizeServerText(raw.trim('"')) }
        )

    suspend fun getAcademicPeriods(niveauId: Int): ProgresResult<List<AcademicPeriod>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.academicPeriods(niveauId),
            parser = ProgresSchemaValidator::parseAcademicPeriods
        )

    suspend fun getExamResults(cardId: Int): ProgresResult<List<ExamResult>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.examResults(cardId),
            parser = ProgresSchemaValidator::parseExamResults
        )

    suspend fun getContinuousAssessments(cardId: Int): ProgresResult<List<ContinuousAssessment>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.continuousAssessments(cardId),
            parser = ProgresSchemaValidator::parseContinuousAssessments
        )

    suspend fun getAcademicTranscripts(uuid: String, enrollmentId: Int): ProgresResult<List<AcademicTranscript>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.academicTranscripts(uuid, enrollmentId),
            parser = ProgresSchemaValidator::parseAcademicTranscripts
        )

    suspend fun getAnnualTranscriptSummary(uuid: String, enrollmentId: Int): ProgresResult<List<AnnualTranscriptSummary>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.annualTranscriptSummary(uuid, enrollmentId),
            parser = ProgresSchemaValidator::parseAnnualTranscriptSummaries
        )

    suspend fun getCourseCoefficients(ouvertureOffreFormationId: Int, niveauId: Int): ProgresResult<List<CourseCoefficient>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.courseCoefficients(ouvertureOffreFormationId, niveauId),
            parser = ProgresSchemaValidator::parseCourseCoefficients
        )

    suspend fun getStudentGroups(cardId: Int): ProgresResult<List<StudentGroup>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.studentGroups(cardId),
            parser = ProgresSchemaValidator::parseStudentGroups
        )

    suspend fun getWeeklyTimetable(enrollmentId: Int): ProgresResult<List<CourseSession>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.weeklyTimetable(enrollmentId),
            parser = ProgresSchemaValidator::parseCourseSessions
        )

    suspend fun getStudentDebts(uuid: String): ProgresResult<List<AcademicYearDebt>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.studentDebts(uuid),
            parser = ProgresSchemaValidator::parseAcademicYearDebts
        )

    suspend fun getStudentDischarge(uuid: String): ProgresResult<List<StudentDischarge>> =
        getWithEncryptedCache(
            baseUrl = ProgresEndpoints.QUITTANCE_BASE_URL,
            path = ProgresEndpoints.studentDischarge(uuid),
            parser = ProgresSchemaValidator::parseStudentDischarges
        )

    companion object {
        const val TIMEOUT_SECONDS = 25L
        const val MAX_ATTEMPTS = 2 // 1 initial attempt + 1 automatic retry with exponential backoff
        const val INITIAL_RETRY_BACKOFF_MS = 1_500L

        private val JWT_PATTERN = Regex("eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+")
        private val UUID_PATTERN = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
        private val NUMERIC_ID_SEGMENT_PATTERN = Regex("/\\d{4,}(?=/|$)")
        private val SECRET_KEY_VALUE_PATTERN = Regex("(?i)(password|token|authorization|secret|nss|username)\\s*[:=]\\s*[^\\s,;]+")

        /**
         * Strips UUIDs and student card/enrollment numeric IDs from endpoint paths
         * so technical details show only the canonical endpoint template (e.g. `/api/infos/bac/{uuid}/dias`).
         */
        fun sanitizeEndpointPath(rawPath: String): String {
            return rawPath
                .replace(UUID_PATTERN, "{uuid}")
                .replace(NUMERIC_ID_SEGMENT_PATTERN, "/{id}")
        }

        /**
         * Resolves standard HTTP status text when HTTP/2 omits the reason phrase.
         */
        fun resolveHttpStatusText(code: Int, rawMessage: String?): String {
            if (!rawMessage.isNullOrBlank() && !rawMessage.equals("OK", ignoreCase = true)) {
                return sanitizeDiagnosticMessage(rawMessage)
            }
            return when (code) {
                200 -> "OK"
                400 -> "Bad Request"
                401 -> "Unauthorized"
                403 -> "Forbidden"
                404 -> "Not Found"
                405 -> "Method Not Allowed"
                408 -> "Request Timeout"
                429 -> "Too Many Requests"
                500 -> "Internal Server Error"
                502 -> "Bad Gateway"
                503 -> "Service Unavailable"
                504 -> "Gateway Timeout"
                else -> "HTTP Status $code"
            }
        }

        /**
         * Strips any tokens, UUIDs, passwords, or personal identifiers from diagnostic messages
         * before they are displayed in the UI or ErrorBoundary.
         */
        fun sanitizeDiagnosticMessage(raw: String): String {
            return raw
                .replace(JWT_PATTERN, "[REDACTED_TOKEN]")
                .replace(UUID_PATTERN, "{uuid}")
                .replace(SECRET_KEY_VALUE_PATTERN, "$1=[REDACTED]")
                .take(240)
        }
    }
}
