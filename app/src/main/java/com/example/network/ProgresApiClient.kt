package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.api.AbsenceRecord
import com.example.api.AbsenceStanding
import com.example.api.AbsencesPayload
import com.example.api.AcademicPeriod
import com.example.api.AcademicTranscript
import com.example.api.AcademicYear
import com.example.api.AcademicYearDebt
import com.example.api.AccommodationInfo
import com.example.api.AnnualTranscriptSummary
import com.example.api.AppConfiguration
import com.example.api.AuthResponse
import com.example.api.BusLine
import com.example.api.BusStartTime
import com.example.api.ContinuousAssessment
import com.example.api.CourseCoefficient
import com.example.api.CourseSession
import com.example.api.Enrollment
import com.example.api.ExamResult
import com.example.api.ExamScheduleItem
import com.example.api.MealReservation
import com.example.api.OnouDepot
import com.example.api.ProgresEndpoints
import com.example.api.ProgresSchemaValidator
import com.example.api.SchemaValidationException
import com.example.api.StudentBasicInfo
import com.example.api.StudentDetailedInfo
import com.example.api.StudentDischarge
import com.example.api.StudentGroup
import com.example.api.TransportStatus
import com.example.api.WilayaInscription
import com.example.security.EncryptedAcademicCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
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
import java.util.concurrent.ConcurrentHashMap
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
     * `*.mesrs.dz` / `*.onou.dz` allowed hosts.
     */
    private val hostAllowlistInterceptor = Interceptor { chain ->
        val request = chain.request()
        val url = request.url
        if (!url.isHttps || !ProgresEndpoints.isAllowedHost(url.host)) {
            throw SecurityException("Blocked request to untrusted host: ${url.host}")
        }
        val signedTag = request.tag(WebetuCrypto.SignedBodyTag::class.java)
        val outgoing = if (signedTag != null) {
            // Guarantee a brand-new unique X-Nonce, X-Timestamp, and X-Signature on every wire
            // attempt, including OkHttp internal retries and HTTP redirects.
            WebetuCrypto.applyTo(request.newBuilder(), signedTag.bodyJson).build()
        } else {
            request
        }
        chain.proceed(outgoing)
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .retryOnConnectionFailure(true)
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
        .followRedirects(true)
        .followSslRedirects(true)
        .addNetworkInterceptor(hostAllowlistInterceptor)
        .build()

    // Throttle concurrent API calls to max 3 with 120ms minimum spacing
    private val requestSemaphore = Semaphore(MAX_CONCURRENT_REQUESTS)
    private val requestSpacingMutex = Mutex()
    @Volatile
    private var lastRequestStartMs: Long = 0L

    // 5-minute cooldown per host after HTTP 429 / 502 / 503 / 504
    private val hostCooldownUntilMs = ConcurrentHashMap<String, Long>()

    // Prevent concurrent loginpwebetu stampedes when parallel ONOU GETs hit 401/403
    private val onouRefreshMutex = Mutex()

    @Volatile
    private var resolvedOnouBaseUrl: String =
        ProgresEndpoints.ensureTrailingApi(
            encryptedCache.getOnouBaseUrl() ?: ProgresEndpoints.DEFAULT_ONOU_BASE_URL
        )

    @Volatile
    private var resolvedBusBaseUrl: String =
        ProgresEndpoints.ensureTrailingApi(
            encryptedCache.getBusBaseUrl() ?: ProgresEndpoints.DEFAULT_BUS_BASE_URL
        )

    fun getOnouBaseUrl(): String = resolvedOnouBaseUrl
    fun getBusBaseUrl(): String = resolvedBusBaseUrl

    fun remainingCooldownSeconds(host: String): Int {
        val until = hostCooldownUntilMs[host] ?: return 0
        val diff = until - System.currentTimeMillis()
        return if (diff > 0) (diff / 1000L).toInt().coerceAtLeast(1) else 0
    }

    fun isInCooldown(host: String): Boolean = remainingCooldownSeconds(host) > 0

    private fun recordCooldownIfNeeded(host: String, statusCode: Int) {
        if (statusCode in COOLDOWN_STATUS_CODES) {
            hostCooldownUntilMs[host] = System.currentTimeMillis() + SERVER_COOLDOWN_MS
        }
    }

    fun clearCooldownForTesting() {
        hostCooldownUntilMs.clear()
    }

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
        if (!ProgresEndpoints.isAllowedHost(parsed.host)) {
            throw SecurityException("Untrusted host rejected: ${parsed.host}")
        }
        return parsed.host to sanitizeEndpointPath(parsed.encodedPath)
    }

    private suspend fun awaitRequestSpacing() {
        requestSpacingMutex.withLock {
            val now = System.currentTimeMillis()
            val elapsed = now - lastRequestStartMs
            if (elapsed in 0 until MIN_REQUEST_SPACING_MS) {
                delay(MIN_REQUEST_SPACING_MS - elapsed)
            }
            lastRequestStartMs = System.currentTimeMillis()
        }
    }

    /**
     * Executes an OkHttp request throttled to max 3 concurrent requests with 120ms spacing,
     * 1 automatic retry & exponential backoff on transient failures, plus a 5-minute
     * cooldown recorded when HTTP 429/502/503/504 is returned.
     */
    private suspend fun executeWithRetry(request: Request): Pair<Response, Int> =
        executeWithRetry { request }

    private suspend fun executeWithRetry(requestFactory: () -> Request): Pair<Response, Int> =
        requestSemaphore.withPermit {
            var attempt = 1
            var lastException: Exception? = null

            while (attempt <= MAX_ATTEMPTS) {
                val request = requestFactory()
                val host = request.url.host
                try {
                    awaitRequestSpacing()
                    val response = okHttpClient.newCall(request).execute()
                    val code = response.code
                    val isCooldownCode = code in COOLDOWN_STATUS_CODES
                    val isTransientHttp = code == 408 || code == 429 || code in 500..599
                    if (isTransientHttp && !isCooldownCode && attempt < MAX_ATTEMPTS) {
                        response.close()
                        val backoffMs = INITIAL_RETRY_BACKOFF_MS * (1L shl (attempt - 1)) + Random.nextLong(100L, 450L)
                        delay(backoffMs)
                        attempt += 1
                        continue
                    }
                    if (isCooldownCode) {
                        recordCooldownIfNeeded(host, code)
                    }
                    return@withPermit response to attempt
                } catch (e: Exception) {
                    lastException = e
                    val msg = e.message.orEmpty()
                    val isStreamReset = e is IOException && (
                        msg.contains("REFUSED_STREAM", ignoreCase = true) ||
                            msg.contains("stream was reset", ignoreCase = true) ||
                            msg.contains("unexpected end of stream", ignoreCase = true)
                        )
                    val isRetryable = e is SocketTimeoutException ||
                        e is InterruptedIOException ||
                        e is ConnectException ||
                        e is SocketException ||
                        isStreamReset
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

    private fun isNetworkIoFailure(e: Throwable): Boolean =
        e is IOException || (e is RetryExhaustedException && e.cause is IOException)

    /**
     * Tries the primary WebEtu API host first and falls back to the secondary PROGRES host
     * ONLY when the primary host fails with a network IOException (never on HTTP 4xx/5xx).
     */
    private suspend fun executeWithWebetuFallback(
        primaryUrl: String,
        fallbackUrl: String?,
        buildRequest: (String) -> Request
    ): Triple<Response, Int, String> {
        return try {
            val (resp, attempts) = executeWithRetry { buildRequest(primaryUrl) }
            Triple(resp, attempts, primaryUrl)
        } catch (e: Exception) {
            if (!fallbackUrl.isNullOrBlank() && fallbackUrl != primaryUrl && isNetworkIoFailure(e)) {
                val (resp, attempts) = executeWithRetry { buildRequest(fallbackUrl) }
                Triple(resp, attempts, fallbackUrl)
            } else {
                throw e
            }
        }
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
            val primaryUrl = "${ProgresEndpoints.WEBETU_API_BASE_URL}${ProgresEndpoints.login()}"
            val fallbackUrl = "${ProgresEndpoints.PROGRES_BASE_URL}${ProgresEndpoints.login()}"
            var host = "api-webetu.mesrs.dz"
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
                validateOfficialUrl(primaryUrl)
                validateOfficialUrl(fallbackUrl)

                val payload = JSONObject().apply {
                    put("username", username.trim())
                    put("password", password)
                }.toString()

                val (response, attempts, usedUrl) = executeWithWebetuFallback(
                    primaryUrl = primaryUrl,
                    fallbackUrl = fallbackUrl
                ) { url ->
                    val builder = Request.Builder()
                        .url(url)
                        .post(payload.toRequestBody("application/json".toMediaType()))
                    WebetuCrypto.applyTo(builder, payload).build()
                }
                host = usedUrl.toHttpUrlOrNull()?.host ?: host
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
        baseUrl: String = ProgresEndpoints.WEBETU_API_BASE_URL,
        path: String,
        signRequest: Boolean = true,
        fallbackBaseUrl: String? = if (baseUrl == ProgresEndpoints.WEBETU_API_BASE_URL) ProgresEndpoints.PROGRES_BASE_URL else null,
        parser: (String) -> T
    ): ProgresResult<T> = withContext(Dispatchers.IO) {
        val primaryUrl = "$baseUrl$path"
        val fallbackUrl = fallbackBaseUrl?.let { "$it$path" }
        val cacheKey = if (baseUrl == ProgresEndpoints.WEBETU_API_BASE_URL || baseUrl == ProgresEndpoints.PROGRES_BASE_URL) {
            "webetu_$path"
        } else {
            "$baseUrl$path"
        }
        val (initialHost, safePath) = try {
            validateOfficialUrl(primaryUrl).also {
                if (!fallbackUrl.isNullOrBlank()) validateOfficialUrl(fallbackUrl)
            }
        } catch (e: SecurityException) {
            return@withContext ProgresResult.Failure.CorsOrPreviewBlocked(
                NetworkTechnicalDetails(
                    category = NetworkFailureCategory.CORS_OR_PREVIEW_BLOCKED,
                    host = "api-webetu.mesrs.dz",
                    endpointPath = sanitizeEndpointPath(path),
                    httpMethod = "GET",
                    attemptCount = 0,
                    diagnosticSummary = sanitizeDiagnosticMessage(e.message ?: "Host policy rejection")
                )
            )
        }
        var host = initialHost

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

        if (isInCooldown(host)) {
            val secs = remainingCooldownSeconds(host)
            val cooldownFailure = ProgresResult.Failure.HttpStatusError(
                statusCode = 503,
                statusText = "Service Cooling Down (${secs}s)",
                technicalDetails = NetworkTechnicalDetails(
                    category = NetworkFailureCategory.HTTP_STATUS_CODE,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = "GET",
                    httpStatusCode = 503,
                    httpStatusText = "Cooldown",
                    attemptCount = 0,
                    diagnosticSummary = "Server cooldown active for ${secs}s after 429/502/503/504"
                )
            )
            return@withContext readFromCacheOrFail(cacheKey, host, safePath, parser, cooldownFailure)
        }

        var attemptsUsed = 1
        try {
            val (response, attempts, usedUrl) = executeWithWebetuFallback(
                primaryUrl = primaryUrl,
                fallbackUrl = fallbackUrl
            ) { url ->
                val builder = Request.Builder()
                    .url(url)
                    .get()
                    .header("authorization", token)
                if (signRequest) {
                    WebetuCrypto.applyTo(builder, "").build()
                } else {
                    builder
                        .header("Content-Type", WebetuCrypto.CONTENT_TYPE)
                        .header("Accept", WebetuCrypto.ACCEPT)
                        .build()
                }
            }
            host = usedUrl.toHttpUrlOrNull()?.host ?: host
            attemptsUsed = attempts

            response.use { resp ->
                val code = resp.code
                val statusText = resolveHttpStatusText(code, resp.message)

                if (code == 401) {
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
        fetchOfficialMediaBase64(
            path = ProgresEndpoints.studentProfileImage(uuid),
            readLocal = { StudentMediaCache.loadStudentPhotoBase64(context, uuid) },
            saveBytes = { bytes -> StudentMediaCache.saveStudentPhotoBytes(context, uuid, bytes) },
            saveBase64 = { b64 -> StudentMediaCache.saveStudentPhotoBase64(context, uuid, b64) }
        )

    suspend fun getInstitutionLogo(etablissementId: Int): ProgresResult<String> =
        fetchOfficialMediaBase64(
            path = ProgresEndpoints.institutionLogo(etablissementId),
            readLocal = { StudentMediaCache.loadUniversityLogoBase64(context, etablissementId) },
            saveBytes = { bytes -> StudentMediaCache.saveUniversityLogoBytes(context, etablissementId, bytes) },
            saveBase64 = { b64 -> StudentMediaCache.saveUniversityLogoBase64(context, etablissementId, b64) }
        )

    private suspend fun fetchOfficialMediaBase64(
        path: String,
        readLocal: () -> String?,
        saveBytes: (ByteArray) -> String?,
        saveBase64: (String) -> String?
    ): ProgresResult<String> = withContext(Dispatchers.IO) {
        val localCached = readLocal()
        val token = encryptedCache.getToken()
        if (token.isNullOrBlank() || !isNetworkAvailable()) {
            return@withContext if (!localCached.isNullOrBlank()) {
                ProgresResult.Success(localCached, lastSyncedIso = currentIsoTimestamp(), isStaleOffline = true)
            } else {
                ProgresResult.Failure.DnsOrNoInternet(
                    NetworkTechnicalDetails(
                        category = NetworkFailureCategory.DNS_OR_NO_INTERNET,
                        host = "api-webetu.mesrs.dz",
                        endpointPath = sanitizeEndpointPath(path),
                        httpMethod = "GET",
                        attemptCount = 0,
                        diagnosticSummary = "Offline and no local media cache"
                    )
                )
            }
        }

        val urls = listOf(
            "${ProgresEndpoints.WEBETU_API_BASE_URL}$path",
            "${ProgresEndpoints.PROGRES_BASE_URL}$path"
        )
        var lastStatusCode = 0
        var lastStatusText = "Unavailable"
        var lastDiagnostic = "Official image unavailable"
        for (url in urls) {
            try {
                validateOfficialUrl(url)
                val reqBuilder = Request.Builder()
                    .url(url)
                    .get()
                    .header("authorization", token)
                RequestSigner.applyTo(reqBuilder, "")
                // Set image-friendly Accept and explicit okhttp UA AFTER signing so signer doesn't overwrite Accept
                reqBuilder
                    .header("User-Agent", RequestSigner.USER_AGENT)
                    .header("Accept", "image/jpeg, image/png, image/*, text/plain, application/json")
                    .removeHeader("Content-Type")
                val response = requestSemaphore.withPermit {
                    okHttpClient.newCall(reqBuilder.build()).execute()
                }
                response.use { resp ->
                    lastStatusCode = resp.code
                    lastStatusText = resp.message.ifBlank { "HTTP ${resp.code}" }
                    if (resp.isSuccessful) {
                        val contentType = resp.header("Content-Type").orEmpty().lowercase(Locale.US)
                        val bytes = resp.body?.bytes() ?: ByteArray(0)
                        val saved = if (contentType.startsWith("image/")) {
                            saveBytes(bytes)
                        } else {
                            // Try raw bytes first (some MESRS servers return JPEG/PNG with text/plain or octet-stream),
                            // then plain Base64 / data URI / JSON wrapper.
                            saveBytes(bytes) ?: run {
                                val asText = String(bytes, Charsets.UTF_8).trim()
                                saveBase64(asText)
                            }
                        }
                        if (!saved.isNullOrBlank()) {
                            return@withContext ProgresResult.Success(
                                data = saved,
                                lastSyncedIso = currentIsoTimestamp(),
                                isStaleOffline = false
                            )
                        } else {
                            lastDiagnostic = "HTTP ${resp.code} ($contentType, ${bytes.size}B) could not be decoded"
                        }
                    } else {
                        lastDiagnostic = "HTTP ${resp.code} $lastStatusText"
                    }
                }
            } catch (e: Exception) {
                lastDiagnostic = "${e.javaClass.simpleName}: ${e.message ?: "Request failed"}"
            }
        }

        if (!localCached.isNullOrBlank()) {
            ProgresResult.Success(localCached, lastSyncedIso = currentIsoTimestamp(), isStaleOffline = true)
        } else {
            ProgresResult.Failure.HttpStatusError(
                statusCode = if (lastStatusCode > 0) lastStatusCode else 404,
                statusText = lastStatusText,
                technicalDetails = NetworkTechnicalDetails(
                    category = NetworkFailureCategory.HTTP_STATUS_CODE,
                    host = "api-webetu.mesrs.dz",
                    endpointPath = sanitizeEndpointPath(path),
                    httpMethod = "GET",
                    httpStatusCode = if (lastStatusCode > 0) lastStatusCode else 404,
                    httpStatusText = lastStatusText,
                    attemptCount = urls.size,
                    diagnosticSummary = sanitizeDiagnosticMessage(lastDiagnostic)
                )
            )
        }
    }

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

    suspend fun getStudentDischarge(uuid: String): ProgresResult<List<StudentDischarge>> {
        val primary = getWithEncryptedCache(
            baseUrl = ProgresEndpoints.WEBETU_API_BASE_URL,
            path = ProgresEndpoints.studentDischargeWebetu(uuid),
            signRequest = true,
            fallbackBaseUrl = ProgresEndpoints.PROGRES_BASE_URL,
            parser = ProgresSchemaValidator::parseStudentDischarges
        )
        if (primary is ProgresResult.Success) {
            return primary
        }
        return getWithEncryptedCache(
            baseUrl = ProgresEndpoints.QUITTANCE_BASE_URL,
            path = ProgresEndpoints.studentDischarge(uuid),
            signRequest = true,
            fallbackBaseUrl = null,
            parser = ProgresSchemaValidator::parseStudentDischarges
        )
    }

    // --- Dynamic Configuration (/infos/configuration, cached 24h) ---

    suspend fun fetchConfiguration(forceRefresh: Boolean = false): ProgresResult<AppConfiguration> =
        withContext(Dispatchers.IO) {
            val ageMs = System.currentTimeMillis() - encryptedCache.getConfigFetchedAtMs()
            val hasCachedUrls = !encryptedCache.getOnouBaseUrl().isNullOrBlank() &&
                !encryptedCache.getBusBaseUrl().isNullOrBlank()
            if (!forceRefresh && hasCachedUrls && ageMs in 0 until CONFIG_CACHE_TTL_MS) {
                return@withContext ProgresResult.Success(
                    AppConfiguration(resolvedOnouBaseUrl, resolvedBusBaseUrl),
                    currentIsoTimestamp(),
                    false
                )
            }

            val fullUrl = ProgresEndpoints.WEBETU_CONFIGURATION_URL
            val (host, _) = try {
                validateOfficialUrl(fullUrl)
            } catch (_: SecurityException) {
                return@withContext ProgresResult.Success(
                    AppConfiguration(resolvedOnouBaseUrl, resolvedBusBaseUrl),
                    currentIsoTimestamp(),
                    true
                )
            }
            if (!isNetworkAvailable() || isInCooldown(host)) {
                return@withContext ProgresResult.Success(
                    AppConfiguration(resolvedOnouBaseUrl, resolvedBusBaseUrl),
                    currentIsoTimestamp(),
                    true
                )
            }
            try {
                val token = encryptedCache.getToken()
                val (response, _) = executeWithRetry {
                    val builder = Request.Builder()
                        .url(fullUrl)
                        .get()
                    if (!token.isNullOrBlank()) {
                        builder.header("authorization", token)
                    }
                    WebetuCrypto.applyTo(builder, "").build()
                }
                response.use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext ProgresResult.Success(
                            AppConfiguration(resolvedOnouBaseUrl, resolvedBusBaseUrl),
                            currentIsoTimestamp(),
                            true
                        )
                    }
                    val rawBody = resp.body?.string().orEmpty()
                    val config = ProgresSchemaValidator.parseAppConfiguration(rawBody)
                    val normalizedOnou = ProgresEndpoints.ensureTrailingApi(config.urlApiOnou)
                    if (normalizedOnou.toHttpUrlOrNull()?.host?.let { ProgresEndpoints.isAllowedHost(it) } == true) {
                        resolvedOnouBaseUrl = normalizedOnou
                        encryptedCache.saveOnouBaseUrl(normalizedOnou)
                    }
                    val normalizedBus = ProgresEndpoints.ensureTrailingApi(config.urlApiTrans)
                    if (normalizedBus.toHttpUrlOrNull()?.host?.let { ProgresEndpoints.isAllowedHost(it) } == true) {
                        resolvedBusBaseUrl = normalizedBus
                        encryptedCache.saveBusBaseUrl(normalizedBus)
                    }
                    encryptedCache.saveConfigFetchedAtMs(System.currentTimeMillis())
                    val synced = currentIsoTimestamp()
                    encryptedCache.putCachedResponse(fullUrl, rawBody, synced)
                    ProgresResult.Success(
                        AppConfiguration(resolvedOnouBaseUrl, resolvedBusBaseUrl),
                        synced,
                        false
                    )
                }
            } catch (_: Exception) {
                ProgresResult.Success(
                    AppConfiguration(resolvedOnouBaseUrl, resolvedBusBaseUrl),
                    currentIsoTimestamp(),
                    true
                )
            }
        }

    // --- Digital Card Support Endpoints ---

    suspend fun getWilayaInscription(diaId: Int): ProgresResult<WilayaInscription?> =
        getWithEncryptedCache(
            path = ProgresEndpoints.wilayaInscription(diaId),
            signRequest = true,
            parser = ProgresSchemaValidator::parseWilayaInscription
        )

    suspend fun getAccommodationRequests(uuid: String): ProgresResult<List<AccommodationInfo>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.accommodationRequests(uuid),
            signRequest = true,
            parser = ProgresSchemaValidator::parseAccommodations
        )

    suspend fun getTransportStatus(uuid: String, diaId: Int): ProgresResult<List<TransportStatus>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.transportStatus(uuid, diaId),
            signRequest = true,
            parser = ProgresSchemaValidator::parseTransportStatusList
        )

    // --- Absences & Exclusions (defensive, cached in EncryptedAcademicCache) ---

    suspend fun getStudentAbsences(uuid: String, diaId: Int): ProgresResult<AbsencesPayload> {
        val primary = getWithEncryptedCache(
            baseUrl = ProgresEndpoints.WEBETU_API_BASE_URL,
            path = ProgresEndpoints.studentAbsences(uuid, diaId),
            signRequest = true,
            fallbackBaseUrl = ProgresEndpoints.PROGRES_BASE_URL,
            parser = ProgresSchemaValidator::parseAbsenceRecords
        )
        val exclusions = runCatching {
            val excRes = getWithEncryptedCache(
                baseUrl = ProgresEndpoints.WEBETU_API_BASE_URL,
                path = ProgresEndpoints.studentExclusions(diaId),
                signRequest = true,
                fallbackBaseUrl = ProgresEndpoints.PROGRES_BASE_URL,
                parser = ProgresSchemaValidator::parseExclusionRecords
            )
            if (excRes is ProgresResult.Success) excRes.data else emptyList()
        }.getOrDefault(emptyList())

        return when (primary) {
            is ProgresResult.Success -> {
                val merged = mergeAbsencesAndExclusions(primary.data, exclusions)
                ProgresResult.Success(
                    data = AbsencesPayload(records = merged, serverEndpointMissing = false),
                    lastSyncedIso = primary.lastSyncedIso,
                    isStaleOffline = primary.isStaleOffline
                )
            }
            is ProgresResult.Failure.HttpStatusError -> {
                if (primary.statusCode == 404 || primary.statusCode == 405) {
                    ProgresResult.Success(
                        data = AbsencesPayload(
                            records = exclusions,
                            serverEndpointMissing = exclusions.isEmpty()
                        ),
                        lastSyncedIso = currentIsoTimestamp(),
                        isStaleOffline = false
                    )
                } else if (exclusions.isNotEmpty()) {
                    ProgresResult.Success(
                        data = AbsencesPayload(records = exclusions, serverEndpointMissing = false),
                        lastSyncedIso = currentIsoTimestamp(),
                        isStaleOffline = false
                    )
                } else {
                    primary
                }
            }
            is ProgresResult.Failure -> {
                if (exclusions.isNotEmpty()) {
                    ProgresResult.Success(
                        data = AbsencesPayload(records = exclusions, serverEndpointMissing = false),
                        lastSyncedIso = currentIsoTimestamp(),
                        isStaleOffline = false
                    )
                } else {
                    primary
                }
            }
        }
    }

    private fun mergeAbsencesAndExclusions(
        absences: List<AbsenceRecord>,
        exclusions: List<AbsenceRecord>
    ): List<AbsenceRecord> {
        if (exclusions.isEmpty()) return absences
        val existingIds = absences.map { it.id }.toSet()
        val combined = absences.toMutableList()
        val excludedKeys = exclusions
            .map { normalizeModuleKey(it.moduleNameFr.ifBlank { it.moduleNameAr }) }
            .toSet()

        for (i in combined.indices) {
            val rec = combined[i]
            val key = normalizeModuleKey(rec.moduleNameFr.ifBlank { rec.moduleNameAr })
            if (key in excludedKeys && rec.standing != AbsenceStanding.EXCLUDED) {
                val match = exclusions.firstOrNull {
                    normalizeModuleKey(it.moduleNameFr.ifBlank { it.moduleNameAr }) == key
                }
                combined[i] = rec.copy(
                    standing = AbsenceStanding.EXCLUDED,
                    exclusionNote = rec.exclusionNote ?: match?.exclusionNote ?: match?.reason
                )
            }
        }

        val coveredKeys = combined
            .filter { it.standing == AbsenceStanding.EXCLUDED }
            .map { normalizeModuleKey(it.moduleNameFr.ifBlank { it.moduleNameAr }) }
            .toSet()

        for (exc in exclusions) {
            val key = normalizeModuleKey(exc.moduleNameFr.ifBlank { exc.moduleNameAr })
            if (exc.id !in existingIds && key !in coveredKeys) {
                combined.add(exc)
            }
        }
        return combined
    }

    private fun normalizeModuleKey(name: String): String =
        name.trim().lowercase(Locale.ROOT).replace(WHITESPACE_PATTERN, " ")

    // --- Exam Schedule & Grade Appeals ---

    suspend fun getExamSchedule(
        ouvertureOffreFormationId: Int,
        niveauId: Int
    ): ProgresResult<List<ExamScheduleItem>> =
        getWithEncryptedCache(
            path = ProgresEndpoints.examSchedule(ouvertureOffreFormationId, niveauId),
            parser = ProgresSchemaValidator::parseExamSchedule
        )

    suspend fun submitGradeAppeal(
        category: String,
        diaId: Int,
        mcId: Int,
        motif: String
    ): ProgresResult<String> = withContext(Dispatchers.IO) {
        val path = ProgresEndpoints.gradeAppeal(category, diaId, mcId, motif)
        val fullUrl = "${ProgresEndpoints.PROGRES_BASE_URL}$path"
        val (host, safePath) = try {
            validateOfficialUrl(fullUrl)
        } catch (e: SecurityException) {
            return@withContext ProgresResult.Failure.CorsOrPreviewBlocked(
                NetworkTechnicalDetails(
                    category = NetworkFailureCategory.CORS_OR_PREVIEW_BLOCKED,
                    host = "progres.mesrs.dz",
                    endpointPath = sanitizeEndpointPath(path),
                    httpMethod = "POST",
                    attemptCount = 0,
                    diagnosticSummary = sanitizeDiagnosticMessage(e.message ?: "Host policy rejection")
                )
            )
        }
        val token = encryptedCache.getToken()
        if (token.isNullOrBlank()) {
            return@withContext ProgresResult.Failure.SessionExpired(
                statusCode = 401,
                statusText = "Unauthorized",
                technicalDetails = NetworkTechnicalDetails(
                    category = NetworkFailureCategory.HTTP_STATUS_CODE,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = "POST",
                    httpStatusCode = 401,
                    httpStatusText = "Unauthorized",
                    attemptCount = 0,
                    diagnosticSummary = "Missing session token"
                )
            )
        }
        if (!isNetworkAvailable()) {
            return@withContext ProgresResult.Failure.DnsOrNoInternet(
                NetworkTechnicalDetails(
                    category = NetworkFailureCategory.DNS_OR_NO_INTERNET,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = "POST",
                    attemptCount = 0,
                    diagnosticSummary = "Device offline"
                )
            )
        }
        if (isInCooldown(host)) {
            return@withContext ProgresResult.Failure.HttpStatusError(
                statusCode = 503,
                statusText = "Cooldown",
                technicalDetails = NetworkTechnicalDetails(
                    category = NetworkFailureCategory.HTTP_STATUS_CODE,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = "POST",
                    httpStatusCode = 503,
                    httpStatusText = "Cooldown",
                    attemptCount = 0,
                    diagnosticSummary = "Server cooldown active"
                )
            )
        }
        try {
            val emptyBody = ""
            val fallbackUrl = "${ProgresEndpoints.PROGRES_BASE_URL}$path"
            val primaryUrl = "${ProgresEndpoints.WEBETU_API_BASE_URL}$path"
            val (response, attempts, _) = executeWithWebetuFallback(
                primaryUrl = primaryUrl,
                fallbackUrl = fallbackUrl
            ) { url ->
                val builder = Request.Builder()
                    .url(url)
                    .post(emptyBody.toRequestBody("application/json".toMediaType()))
                    .header("authorization", token)
                WebetuCrypto.applyTo(builder, emptyBody).build()
            }
            response.use { resp ->
                val code = resp.code
                val statusText = resolveHttpStatusText(code, resp.message)
                val bodyStr = resp.body?.string().orEmpty()
                if (code == 401) {
                    return@withContext ProgresResult.Failure.SessionExpired(
                        statusCode = code,
                        statusText = statusText,
                        technicalDetails = NetworkTechnicalDetails(
                            category = NetworkFailureCategory.HTTP_STATUS_CODE,
                            host = host,
                            endpointPath = safePath,
                            httpMethod = "POST",
                            httpStatusCode = code,
                            httpStatusText = statusText,
                            attemptCount = attempts,
                            diagnosticSummary = "HTTP $code $statusText"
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
                            httpMethod = "POST",
                            httpStatusCode = code,
                            httpStatusText = statusText,
                            attemptCount = attempts,
                            diagnosticSummary = "HTTP $code $statusText"
                        )
                    )
                }
                ProgresResult.Success(bodyStr, currentIsoTimestamp(), false)
            }
        } catch (e: RetryExhaustedException) {
            classifyExceptionFailure(e.cause, host, safePath, "POST", e.attemptsMade)
        } catch (e: Exception) {
            classifyExceptionFailure(e, host, safePath, "POST", 1)
        }
    }

    // --- ONOU Meals & Reservations (Bearer token + HMAC signed) ---

    suspend fun loginOnou(
        uuid: String,
        wilaya: String?,
        residence: String?,
        progresToken: String
    ): ProgresResult<String> = withContext(Dispatchers.IO) {
        val base = resolvedOnouBaseUrl
        val path = ProgresEndpoints.onouLogin()
        val fullUrl = "$base$path"
        val (host, safePath) = try {
            validateOfficialUrl(fullUrl)
        } catch (e: SecurityException) {
            return@withContext ProgresResult.Failure.CorsOrPreviewBlocked(
                NetworkTechnicalDetails(
                    category = NetworkFailureCategory.CORS_OR_PREVIEW_BLOCKED,
                    host = "gs-api.onou.dz",
                    endpointPath = sanitizeEndpointPath(path),
                    httpMethod = "POST",
                    attemptCount = 0,
                    diagnosticSummary = sanitizeDiagnosticMessage(e.message ?: "Host policy rejection")
                )
            )
        }
        if (!isNetworkAvailable()) {
            return@withContext ProgresResult.Failure.DnsOrNoInternet(
                NetworkTechnicalDetails(
                    category = NetworkFailureCategory.DNS_OR_NO_INTERNET,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = "POST",
                    attemptCount = 0,
                    diagnosticSummary = "Device offline"
                )
            )
        }
        if (isInCooldown(host)) {
            return@withContext ProgresResult.Failure.HttpStatusError(
                statusCode = 503,
                statusText = "Cooldown",
                technicalDetails = NetworkTechnicalDetails(
                    category = NetworkFailureCategory.HTTP_STATUS_CODE,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = "POST",
                    httpStatusCode = 503,
                    httpStatusText = "Cooldown",
                    attemptCount = 0,
                    diagnosticSummary = "ONOU cooldown active"
                )
            )
        }
        val payload = buildOnouLoginPayload(uuid, wilaya, residence, progresToken)
        try {
            val (response, attempts) = executeWithRetry {
                val builder = Request.Builder()
                    .url(fullUrl)
                    .post(payload.toRequestBody("application/json".toMediaType()))
                WebetuCrypto.applyTo(builder, payload).build()
            }
            response.use { resp ->
                val code = resp.code
                val statusText = resolveHttpStatusText(code, resp.message)
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val snippet = redactAndTruncateBodySnippet(bodyStr, maxLen = 120)
                    return@withContext ProgresResult.Failure.HttpStatusError(
                        statusCode = code,
                        statusText = statusText,
                        technicalDetails = NetworkTechnicalDetails(
                            category = NetworkFailureCategory.HTTP_STATUS_CODE,
                            host = host,
                            endpointPath = safePath,
                            httpMethod = "POST",
                            httpStatusCode = code,
                            httpStatusText = statusText,
                            attemptCount = attempts,
                            diagnosticSummary = "HTTP $code $statusText — $snippet"
                        )
                    )
                }
                val onouToken = ProgresSchemaValidator.parseOnouLoginToken(bodyStr)
                if (onouToken.isNullOrBlank()) {
                    val snippet = redactAndTruncateBodySnippet(bodyStr, maxLen = 120)
                    return@withContext ProgresResult.Failure.InvalidOrUnreadableResponse(
                        schemaName = "OnouLogin",
                        reason = "Missing ONOU token in response",
                        technicalDetails = NetworkTechnicalDetails(
                            category = NetworkFailureCategory.INVALID_UNREADABLE_RESPONSE,
                            host = host,
                            endpointPath = safePath,
                            httpMethod = "POST",
                            httpStatusCode = code,
                            httpStatusText = statusText,
                            attemptCount = attempts,
                            diagnosticSummary = "HTTP $code $statusText (no token) — $snippet"
                        )
                    )
                }
                encryptedCache.saveOnouToken(onouToken)
                ProgresResult.Success(onouToken, currentIsoTimestamp(), false)
            }
        } catch (e: RetryExhaustedException) {
            classifyExceptionFailure(e.cause, host, safePath, "POST", e.attemptsMade)
        } catch (e: Exception) {
            classifyExceptionFailure(e, host, safePath, "POST", 1)
        }
    }

    private suspend fun <T> executeOnouGet(
        fullUrl: String,
        bearerToken: String,
        parser: (String) -> T
    ): ProgresResult<T> = withContext(Dispatchers.IO) {
        val (host, safePath) = try {
            validateOfficialUrl(fullUrl)
        } catch (e: SecurityException) {
            return@withContext ProgresResult.Failure.CorsOrPreviewBlocked(
                NetworkTechnicalDetails(
                    category = NetworkFailureCategory.CORS_OR_PREVIEW_BLOCKED,
                    host = "gs-api.onou.dz",
                    endpointPath = sanitizeEndpointPath(fullUrl),
                    httpMethod = "GET",
                    attemptCount = 0,
                    diagnosticSummary = sanitizeDiagnosticMessage(e.message ?: "Host policy rejection")
                )
            )
        }
        val cacheKey = fullUrl.substringBefore("?") + "_onou_" + fullUrl.hashCode()
        if (!isNetworkAvailable() || isInCooldown(host)) {
            val fallback = ProgresResult.Failure.DnsOrNoInternet(
                NetworkTechnicalDetails(
                    category = if (isInCooldown(host)) NetworkFailureCategory.HTTP_STATUS_CODE else NetworkFailureCategory.DNS_OR_NO_INTERNET,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = "GET",
                    attemptCount = 0,
                    diagnosticSummary = "Offline or ONOU cooldown active"
                )
            )
            return@withContext readFromCacheOrFail(cacheKey, host, safePath, parser, fallback)
        }
        try {
            fun buildSignedGetRequest(): Request {
                val builder = Request.Builder()
                    .url(fullUrl)
                    .get()
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .header("authorization", "Bearer $bearerToken")
                return WebetuCrypto.applyTo(builder, "").build()
            }
            var (response, attempts) = executeWithRetry { buildSignedGetRequest() }
            var replayRetried = false
            var finalResult: ProgresResult<T>? = null
            while (finalResult == null) {
                var retryForReplay = false
                val outcome: ProgresResult<T>? = response.use { resp ->
                    val code = resp.code
                    val statusText = resolveHttpStatusText(code, resp.message)
                    if (!resp.isSuccessful) {
                        val bodyStr = resp.body?.string().orEmpty()
                        if (code == 403 && !replayRetried && bodyStr.contains("replay detected", ignoreCase = true)) {
                            replayRetried = true
                            retryForReplay = true
                            return@use null
                        }
                        val snippet = redactAndTruncateBodySnippet(bodyStr, maxLen = 120)
                        val failure = ProgresResult.Failure.HttpStatusError(
                            statusCode = code,
                            statusText = statusText,
                            technicalDetails = NetworkTechnicalDetails(
                                category = NetworkFailureCategory.HTTP_STATUS_CODE,
                                host = host,
                                endpointPath = safePath,
                                httpMethod = "GET",
                                httpStatusCode = code,
                                httpStatusText = statusText,
                                attemptCount = attempts,
                                diagnosticSummary = "HTTP $code $statusText — $snippet"
                            )
                        )
                        return@use if (code == 401 || code == 403) failure
                        else readFromCacheOrFail(cacheKey, host, safePath, parser, failure)
                    }
                    val rawBody = resp.body?.string().orEmpty()
                    val parsed = parser(rawBody)
                    val synced = currentIsoTimestamp()
                    encryptedCache.putCachedResponse(cacheKey, rawBody, synced)
                    ProgresResult.Success(parsed, synced, false)
                }
                if (retryForReplay) {
                    delay(250L)
                    val retried = executeWithRetry { buildSignedGetRequest() }
                    response = retried.first
                    attempts += retried.second
                } else {
                    finalResult = outcome
                }
            }
            finalResult
        } catch (e: RetryExhaustedException) {
            val f = classifyExceptionFailure(e.cause, host, safePath, "GET", e.attemptsMade)
            readFromCacheOrFail(cacheKey, host, safePath, parser, f)
        } catch (e: Exception) {
            val f = classifyExceptionFailure(e, host, safePath, "GET", 1)
            readFromCacheOrFail(cacheKey, host, safePath, parser, f)
        }
    }

    private suspend fun refreshOnouTokenSynchronized(
        uuid: String,
        wilaya: String?,
        residence: String?,
        progresToken: String,
        staleToken: String?
    ): ProgresResult<String> = onouRefreshMutex.withLock {
        val currentCached = encryptedCache.getOnouToken()
        if (!currentCached.isNullOrBlank() && currentCached != staleToken) {
            return@withLock ProgresResult.Success(currentCached, currentIsoTimestamp(), false)
        }
        encryptedCache.clearOnouToken()
        loginOnou(uuid, wilaya, residence, progresToken)
    }

    private fun isAuthHttpFailure(result: ProgresResult<*>): Boolean =
        result is ProgresResult.Failure.SessionExpired ||
            (result is ProgresResult.Failure.HttpStatusError && (result.statusCode == 401 || result.statusCode == 403))

    private suspend fun <T : Collection<*>> executeOnouGetWithAuthFallback(
        fullUrl: String,
        uuid: String,
        wilaya: String?,
        residence: String?,
        progresToken: String,
        initialOnouToken: String?,
        allowForceRefresh: Boolean,
        parser: (String) -> T
    ): Pair<ProgresResult<T>, ProgresResult.Failure?> {
        var loginError: ProgresResult.Failure? = null
        var activeOnouToken = initialOnouToken?.takeIf { it.isNotBlank() }
        var lastTriedToken: String? = null
        var lastAttempt: ProgresResult<T>? = null

        if (activeOnouToken.isNullOrBlank() && allowForceRefresh && (!wilaya.isNullOrBlank() || !residence.isNullOrBlank())) {
            when (val loginRes = refreshOnouTokenSynchronized(uuid, wilaya, residence, progresToken, staleToken = null)) {
                is ProgresResult.Success -> activeOnouToken = loginRes.data
                is ProgresResult.Failure -> loginError = loginRes
            }
        }

        if (!activeOnouToken.isNullOrBlank()) {
            lastTriedToken = activeOnouToken
            val firstAttempt = executeOnouGet(fullUrl, activeOnouToken, parser)
            if (firstAttempt is ProgresResult.Success && firstAttempt.data.isNotEmpty()) {
                return firstAttempt to null
            }
            lastAttempt = firstAttempt

            if (isAuthHttpFailure(firstAttempt) && allowForceRefresh && (!wilaya.isNullOrBlank() || !residence.isNullOrBlank())) {
                when (val refreshRes = refreshOnouTokenSynchronized(uuid, wilaya, residence, progresToken, staleToken = activeOnouToken)) {
                    is ProgresResult.Success -> {
                        val freshToken = refreshRes.data
                        lastTriedToken = freshToken
                        val retryAttempt = executeOnouGet(fullUrl, freshToken, parser)
                        if (retryAttempt is ProgresResult.Success && retryAttempt.data.isNotEmpty()) {
                            return retryAttempt to null
                        }
                        lastAttempt = retryAttempt
                    }
                    is ProgresResult.Failure -> {
                        loginError = refreshRes
                    }
                }
            }
        }

        // Fallback: try Bearer <progresToken>
        if (progresToken.isNotBlank() && progresToken != lastTriedToken) {
            val fallbackAttempt = executeOnouGet(fullUrl, progresToken, parser)
            val chosen = when {
                fallbackAttempt is ProgresResult.Success && fallbackAttempt.data.isNotEmpty() -> fallbackAttempt
                lastAttempt is ProgresResult.Success -> lastAttempt
                fallbackAttempt is ProgresResult.Success -> fallbackAttempt
                lastAttempt != null -> lastAttempt
                else -> fallbackAttempt
            }
            return chosen to loginError
        }

        val finalResult = lastAttempt ?: executeOnouGet(fullUrl, progresToken, parser)
        return finalResult to loginError
    }

    suspend fun getOnouDepots(
        uuid: String,
        wilaya: String?,
        residence: String?,
        progresToken: String,
        onouToken: String?,
        allowForceRefresh: Boolean = true
    ): Pair<ProgresResult<List<OnouDepot>>, ProgresResult.Failure?> {
        val fullUrl = "$resolvedOnouBaseUrl${ProgresEndpoints.onouDepots(uuid, progresToken, wilaya, residence)}"
        return executeOnouGetWithAuthFallback(
            fullUrl = fullUrl,
            uuid = uuid,
            wilaya = wilaya,
            residence = residence,
            progresToken = progresToken,
            initialOnouToken = onouToken,
            allowForceRefresh = allowForceRefresh,
            parser = ProgresSchemaValidator::parseOnouDepots
        )
    }

    suspend fun getOnouReservations(
        uuid: String,
        wilaya: String?,
        residence: String?,
        progresToken: String,
        onouToken: String?,
        allowForceRefresh: Boolean = true
    ): Pair<ProgresResult<List<MealReservation>>, ProgresResult.Failure?> {
        val fullUrl = "$resolvedOnouBaseUrl${ProgresEndpoints.onouReservations(uuid, progresToken, wilaya, residence)}"
        return executeOnouGetWithAuthFallback(
            fullUrl = fullUrl,
            uuid = uuid,
            wilaya = wilaya,
            residence = residence,
            progresToken = progresToken,
            initialOnouToken = onouToken,
            allowForceRefresh = allowForceRefresh,
            parser = ProgresSchemaValidator::parseMealReservations
        )
    }

    /**
     * Batch reserve ONOU meals.
     * `meals`: list of Triple(dateReserve "YYYY-MM-DD", menuType 1|2|3, idDepot)
     * Encodes `details` as a JSONArray of JSON-stringified strings as required by ONOU API.
     */
    suspend fun reserveMeals(
        uuid: String,
        wilaya: String?,
        residence: String?,
        progresToken: String,
        onouToken: String,
        meals: List<Triple<String, Int, Int>>
    ): ProgresResult<String> = withContext(Dispatchers.IO) {
        val fullUrl = "$resolvedOnouBaseUrl${ProgresEndpoints.onouReserveMeal()}"
        val (host, safePath) = try {
            validateOfficialUrl(fullUrl)
        } catch (e: SecurityException) {
            return@withContext ProgresResult.Failure.CorsOrPreviewBlocked(
                NetworkTechnicalDetails(
                    category = NetworkFailureCategory.CORS_OR_PREVIEW_BLOCKED,
                    host = "gs-api.onou.dz",
                    endpointPath = "/reservemeal",
                    httpMethod = "POST",
                    attemptCount = 0,
                    diagnosticSummary = sanitizeDiagnosticMessage(e.message ?: "Host policy rejection")
                )
            )
        }
        if (!isNetworkAvailable()) {
            return@withContext ProgresResult.Failure.DnsOrNoInternet(
                NetworkTechnicalDetails(
                    category = NetworkFailureCategory.DNS_OR_NO_INTERNET,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = "POST",
                    attemptCount = 0,
                    diagnosticSummary = "Device offline"
                )
            )
        }
        val detailsArray = JSONArray()
        for ((dateReserve, menuType, idDepot) in meals) {
            val itemJson = JSONObject().apply {
                put("date_reserve", dateReserve)
                put("menu_type", menuType)
                put("idDepot", idDepot)
            }.toString()
            detailsArray.put(itemJson)
        }
        val payload = JSONObject().apply {
            put("uuid", uuid)
            put("wilaya", wilaya?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            put("residence", residence?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            put("token", progresToken)
            put("details", detailsArray)
        }.toString()
        try {
            val (response, attempts) = executeWithRetry {
                val builder = Request.Builder()
                    .url(fullUrl)
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header("authorization", "Bearer $onouToken")
                WebetuCrypto.applyTo(builder, payload).build()
            }
            response.use { resp ->
                val code = resp.code
                val statusText = resolveHttpStatusText(code, resp.message)
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val snippet = redactAndTruncateBodySnippet(bodyStr, maxLen = 120)
                    return@withContext ProgresResult.Failure.HttpStatusError(
                        statusCode = code,
                        statusText = statusText,
                        technicalDetails = NetworkTechnicalDetails(
                            category = NetworkFailureCategory.HTTP_STATUS_CODE,
                            host = host,
                            endpointPath = safePath,
                            httpMethod = "POST",
                            httpStatusCode = code,
                            httpStatusText = statusText,
                            attemptCount = attempts,
                            diagnosticSummary = "HTTP $code $statusText — $snippet"
                        )
                    )
                }
                val bodyFailure = validateOnouMutationResponse(
                    bodyStr = bodyStr,
                    schemaName = "OnouReserveMeal",
                    host = host,
                    safePath = safePath,
                    httpMethod = "POST",
                    statusCode = code,
                    statusText = statusText,
                    attempts = attempts
                )
                if (bodyFailure != null) {
                    return@withContext bodyFailure
                }
                ProgresResult.Success(bodyStr, currentIsoTimestamp(), false)
            }
        } catch (e: RetryExhaustedException) {
            classifyExceptionFailure(e.cause, host, safePath, "POST", e.attemptsMade)
        } catch (e: Exception) {
            classifyExceptionFailure(e, host, safePath, "POST", 1)
        }
    }

    suspend fun cancelMealReservation(
        reservationId: String,
        uuid: String,
        wilaya: String?,
        residence: String?,
        progresToken: String,
        onouToken: String
    ): ProgresResult<String> = withContext(Dispatchers.IO) {
        val path = ProgresEndpoints.onouCancelMeal(reservationId)
        val fullUrl = "$resolvedOnouBaseUrl$path"
        val (host, safePath) = try {
            validateOfficialUrl(fullUrl)
        } catch (e: SecurityException) {
            return@withContext ProgresResult.Failure.CorsOrPreviewBlocked(
                NetworkTechnicalDetails(
                    category = NetworkFailureCategory.CORS_OR_PREVIEW_BLOCKED,
                    host = "gs-api.onou.dz",
                    endpointPath = sanitizeEndpointPath(path),
                    httpMethod = "DELETE",
                    attemptCount = 0,
                    diagnosticSummary = sanitizeDiagnosticMessage(e.message ?: "Host policy rejection")
                )
            )
        }
        val payload = JSONObject().apply {
            put("uuid", uuid)
            if (!wilaya.isNullOrBlank()) put("wilaya", wilaya)
            if (!residence.isNullOrBlank()) put("residence", residence)
            put("token", progresToken)
        }.toString()
        try {
            val (response, attempts) = executeWithRetry {
                val builder = Request.Builder()
                    .url(fullUrl)
                    .delete(payload.toRequestBody("application/json".toMediaType()))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header("authorization", "Bearer $onouToken")
                WebetuCrypto.applyTo(builder, payload).build()
            }
            response.use { resp ->
                val code = resp.code
                val statusText = resolveHttpStatusText(code, resp.message)
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val snippet = redactAndTruncateBodySnippet(bodyStr, maxLen = 120)
                    return@withContext ProgresResult.Failure.HttpStatusError(
                        statusCode = code,
                        statusText = statusText,
                        technicalDetails = NetworkTechnicalDetails(
                            category = NetworkFailureCategory.HTTP_STATUS_CODE,
                            host = host,
                            endpointPath = safePath,
                            httpMethod = "DELETE",
                            httpStatusCode = code,
                            httpStatusText = statusText,
                            attemptCount = attempts,
                            diagnosticSummary = "HTTP $code $statusText — $snippet"
                        )
                    )
                }
                val bodyFailure = validateOnouMutationResponse(
                    bodyStr = bodyStr,
                    schemaName = "OnouCancelMeal",
                    host = host,
                    safePath = safePath,
                    httpMethod = "DELETE",
                    statusCode = code,
                    statusText = statusText,
                    attempts = attempts,
                    allowPlainTextSuccess = true
                )
                if (bodyFailure != null) {
                    return@withContext bodyFailure
                }
                ProgresResult.Success(bodyStr, currentIsoTimestamp(), false)
            }
        } catch (e: RetryExhaustedException) {
            classifyExceptionFailure(e.cause, host, safePath, "DELETE", e.attemptsMade)
        } catch (e: Exception) {
            classifyExceptionFailure(e, host, safePath, "DELETE", 1)
        }
    }

    /**
     * Validates HTTP 2xx responses from ONOU mutation endpoints (reserve / cancel) so
     * empty bodies, HTML/non-JSON payloads, or JSON error objects never report false success.
     * When [allowPlainTextSuccess] is enabled (used solely by DELETE cancel-meal), empty bodies
     * and safe plain-text confirmations such as `"Deleted"` are accepted while HTML error pages
     * and failure keywords remain strictly rejected.
     */
    internal fun validateOnouMutationResponse(
        bodyStr: String,
        schemaName: String,
        host: String,
        safePath: String,
        httpMethod: String,
        statusCode: Int,
        statusText: String,
        attempts: Int,
        allowPlainTextSuccess: Boolean = false
    ): ProgresResult.Failure.InvalidOrUnreadableResponse? {
        fun reject(reason: String): ProgresResult.Failure.InvalidOrUnreadableResponse {
            val snippet = redactAndTruncateBodySnippet(bodyStr, maxLen = 120)
            return ProgresResult.Failure.InvalidOrUnreadableResponse(
                schemaName = schemaName,
                reason = reason,
                technicalDetails = NetworkTechnicalDetails(
                    category = NetworkFailureCategory.INVALID_UNREADABLE_RESPONSE,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = httpMethod,
                    httpStatusCode = statusCode,
                    httpStatusText = statusText,
                    attemptCount = attempts,
                    diagnosticSummary = "HTTP $statusCode $statusText ($reason) — $snippet"
                )
            )
        }

        val trimmed = bodyStr.trim()
        if (trimmed.isEmpty()) {
            return if (allowPlainTextSuccess) null else reject("Empty response body")
        }
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
            if (allowPlainTextSuccess && isAcceptedPlainTextCancelBody(trimmed)) {
                return null
            }
            return reject("Non-JSON response body")
        }

        return try {
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                if (arr.length() == 0) {
                    return reject("Empty result array")
                }
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val itemRejection = inspectOnouJsonObjectForError(item)
                    if (itemRejection != null) {
                        return reject(itemRejection)
                    }
                }
                null
            } else {
                val obj = JSONObject(trimmed)
                val rejection = inspectOnouJsonObjectForError(obj)
                if (rejection != null) reject(rejection) else null
            }
        } catch (_: JSONException) {
            reject("Malformed JSON response")
        }
    }

    private fun inspectOnouJsonObjectForError(obj: JSONObject): String? {
        if (obj.length() == 0) {
            return "Empty JSON object"
        }

        var hasPositiveFlag = false
        for (flagKey in listOf("success", "ok", "status", "statut", "etat")) {
            if (!obj.has(flagKey) || obj.isNull(flagKey)) continue
            when (val value = obj.opt(flagKey)) {
                is Boolean -> {
                    if (!value) return "$flagKey=false"
                    hasPositiveFlag = true
                }
                is Number -> {
                    val asInt = value.toInt()
                    if (asInt == 0 || asInt >= 400) return "$flagKey=$asInt"
                    if (asInt == 1 || asInt in 200..299) hasPositiveFlag = true
                }
                is String -> {
                    val lower = value.trim().lowercase(Locale.ROOT)
                    if (lower in ONOU_ERROR_STATUS_VALUES) return "$flagKey=$lower"
                    if (lower in ONOU_OK_STATUS_VALUES) hasPositiveFlag = true
                }
            }
        }

        for (codeKey in listOf("code", "statusCode", "status_code")) {
            if (!obj.has(codeKey) || obj.isNull(codeKey)) continue
            val codeVal = when (val raw = obj.opt(codeKey)) {
                is Number -> raw.toInt()
                is String -> raw.trim().toIntOrNull()
                else -> null
            }
            if (codeVal != null && codeVal >= 400) {
                return "$codeKey=$codeVal"
            }
            if (codeVal != null && codeVal in 200..299) {
                hasPositiveFlag = true
            }
        }

        for (errKey in listOf("error", "errors", "err")) {
            if (!obj.has(errKey) || obj.isNull(errKey)) continue
            val hasErr = when (val value = obj.opt(errKey)) {
                is Boolean -> value
                is String -> {
                    val lower = value.trim().lowercase(Locale.ROOT)
                    lower.isNotEmpty() && lower != "false" && lower != "null" && lower != "none"
                }
                is JSONArray -> value.length() > 0
                is JSONObject -> value.length() > 0
                else -> true
            }
            if (hasErr) {
                return "Server returned $errKey"
            }
        }

        var hasPositiveData = false
        for (dataKey in listOf("data", "reservation", "reservations", "result", "results")) {
            if (!obj.has(dataKey) || obj.isNull(dataKey)) continue
            when (val value = obj.opt(dataKey)) {
                is JSONArray -> if (value.length() > 0) hasPositiveData = true
                is JSONObject -> if (value.length() > 0) hasPositiveData = true
                is String -> if (value.isNotBlank()) hasPositiveData = true
                is Number -> hasPositiveData = true
                is Boolean -> if (value) hasPositiveData = true
            }
        }
        for (idKey in listOf("id", "idReservation", "reservationId", "id_reservation")) {
            if (!obj.has(idKey) || obj.isNull(idKey)) continue
            val idStr = obj.opt(idKey)?.toString()?.trim().orEmpty()
            if (idStr.isNotEmpty() && idStr != "0" && !idStr.equals("null", ignoreCase = true)) {
                hasPositiveData = true
            }
        }

        val messageText = listOf("message", "msg", "detail", "details")
            .firstNotNullOfOrNull { key ->
                if (obj.has(key) && !obj.isNull(key)) {
                    (obj.opt(key) as? String)?.trim()?.takeIf { it.isNotEmpty() }
                } else null
            }

        if (!hasPositiveFlag && !hasPositiveData) {
            if (messageText == null) {
                return "Unconfirmed reservation response"
            }
            val lowerMsg = messageText.lowercase(Locale.ROOT)
            val looksError = ONOU_ERROR_MESSAGE_KEYWORDS.any { lowerMsg.contains(it) }
            val looksSuccess = ONOU_SUCCESS_MESSAGE_KEYWORDS.any { lowerMsg.contains(it) }
            if (looksError || !looksSuccess) {
                return "Unconfirmed message: ${messageText.take(60)}"
            }
        } else if (!hasPositiveFlag && hasPositiveData && messageText != null) {
            val lowerMsg = messageText.lowercase(Locale.ROOT)
            if (ONOU_ERROR_MESSAGE_KEYWORDS.any { lowerMsg.contains(it) } &&
                ONOU_SUCCESS_MESSAGE_KEYWORDS.none { lowerMsg.contains(it) }
            ) {
                return "Server message indicates error"
            }
        }

        return null
    }

    // --- MyBus University Transport (strictly UNSIGNED) ---

    private suspend fun <T> executeUnsignedBusGet(
        fullUrl: String,
        parser: (String) -> T
    ): ProgresResult<T> = withContext(Dispatchers.IO) {
        val (host, safePath) = try {
            validateOfficialUrl(fullUrl)
        } catch (e: SecurityException) {
            return@withContext ProgresResult.Failure.CorsOrPreviewBlocked(
                NetworkTechnicalDetails(
                    category = NetworkFailureCategory.CORS_OR_PREVIEW_BLOCKED,
                    host = "mybus.mesrs.dz",
                    endpointPath = sanitizeEndpointPath(fullUrl),
                    httpMethod = "GET",
                    attemptCount = 0,
                    diagnosticSummary = sanitizeDiagnosticMessage(e.message ?: "Host policy rejection")
                )
            )
        }
        val cacheKey = "bus_$fullUrl"
        if (!isNetworkAvailable() || isInCooldown(host)) {
            val fallback = ProgresResult.Failure.DnsOrNoInternet(
                NetworkTechnicalDetails(
                    category = if (isInCooldown(host)) NetworkFailureCategory.HTTP_STATUS_CODE else NetworkFailureCategory.DNS_OR_NO_INTERNET,
                    host = host,
                    endpointPath = safePath,
                    httpMethod = "GET",
                    attemptCount = 0,
                    diagnosticSummary = "Offline or MyBus cooldown active"
                )
            )
            return@withContext readFromCacheOrFail(cacheKey, host, safePath, parser, fallback)
        }
        try {
            // Explicitly DO NOT call RequestSigner.applyTo for MyBus requests
            val request = Request.Builder()
                .url(fullUrl)
                .get()
                .header("Accept", "application/json")
                .build()
            val (response, attempts) = executeWithRetry(request)
            response.use { resp ->
                val code = resp.code
                val statusText = resolveHttpStatusText(code, resp.message)
                if (!resp.isSuccessful) {
                    val failure = ProgresResult.Failure.HttpStatusError(
                        statusCode = code,
                        statusText = statusText,
                        technicalDetails = NetworkTechnicalDetails(
                            category = NetworkFailureCategory.HTTP_STATUS_CODE,
                            host = host,
                            endpointPath = safePath,
                            httpMethod = "GET",
                            httpStatusCode = code,
                            httpStatusText = statusText,
                            attemptCount = attempts,
                            diagnosticSummary = "HTTP $code $statusText"
                        )
                    )
                    return@withContext readFromCacheOrFail(cacheKey, host, safePath, parser, failure)
                }
                val rawBody = resp.body?.string().orEmpty()
                val parsed = parser(rawBody)
                val synced = currentIsoTimestamp()
                encryptedCache.putCachedResponse(cacheKey, rawBody, synced)
                ProgresResult.Success(parsed, synced, false)
            }
        } catch (e: RetryExhaustedException) {
            val f = classifyExceptionFailure(e.cause, host, safePath, "GET", e.attemptsMade)
            readFromCacheOrFail(cacheKey, host, safePath, parser, f)
        } catch (e: Exception) {
            val f = classifyExceptionFailure(e, host, safePath, "GET", 1)
            readFromCacheOrFail(cacheKey, host, safePath, parser, f)
        }
    }

    suspend fun searchBusLines(query: String): ProgresResult<List<BusLine>> {
        val fullUrl = "$resolvedBusBaseUrl${ProgresEndpoints.busSearchLines(query.trim())}"
        return executeUnsignedBusGet(fullUrl, ProgresSchemaValidator::parseBusLines)
    }

    suspend fun getBusStarts(lineId: String, page: Int = 1): ProgresResult<List<BusStartTime>> {
        val fullUrl = "$resolvedBusBaseUrl${ProgresEndpoints.busStarts(lineId, page)}"
        return executeUnsignedBusGet(fullUrl, ProgresSchemaValidator::parseBusStarts)
    }

    /**
     * Paginates `GET {busBase}/starts/{lineId}?page=1..maxPages` until an empty page
     * is returned or `maxPages` (default 5) is reached. Deduplicates and sorts times ascending.
     */
    suspend fun getAllBusStarts(lineId: String, maxPages: Int = 5): ProgresResult<List<BusStartTime>> {
        val combined = linkedMapOf<String, BusStartTime>()
        var lastSynced = currentIsoTimestamp()
        var isStale = false
        var lastFailure: ProgresResult.Failure? = null

        for (page in 1..maxPages.coerceAtLeast(1)) {
            when (val res = getBusStarts(lineId, page = page)) {
                is ProgresResult.Success -> {
                    lastSynced = res.lastSyncedIso
                    isStale = isStale || res.isStaleOffline
                    if (res.data.isEmpty()) break
                    var addedNew = false
                    for (item in res.data) {
                        if (!combined.containsKey(item.time)) {
                            combined[item.time] = item
                            addedNew = true
                        }
                    }
                    // If server repeats the exact same page, stop early
                    if (!addedNew && page > 1) break
                }
                is ProgresResult.Failure -> {
                    lastFailure = res
                    break
                }
            }
        }

        return if (combined.isNotEmpty() || lastFailure == null) {
            ProgresResult.Success(
                data = combined.values.sortedBy { it.time },
                lastSyncedIso = lastSynced,
                isStaleOffline = isStale
            )
        } else {
            lastFailure
        }
    }

    /**
     * Performs a lightweight, unsigned single GET for active live vehicles on a MyBus line.
     * Returns an empty list gracefully when the server reports 404/empty/offline so we never
     * fabricate bus positions or disrupt line schedules.
     */
    suspend fun getLiveBusPositions(lineId: String): List<com.example.api.LiveBusPosition> = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable() || lineId.isBlank()) return@withContext emptyList()
        val fullUrl = "$resolvedBusBaseUrl${ProgresEndpoints.busLivePositions(lineId)}"
        try {
            val (host, _) = validateOfficialUrl(fullUrl)
            if (isInCooldown(host)) return@withContext emptyList()
            val request = Request.Builder()
                .url(fullUrl)
                .get()
                .header("Accept", "application/json")
                .build()
            okHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val rawBody = resp.body?.string().orEmpty()
                ProgresSchemaValidator.parseLiveBusPositions(rawBody, defaultLineId = lineId)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        const val TIMEOUT_SECONDS = 25L
        const val MAX_ATTEMPTS = 2 // 1 initial attempt + 1 automatic retry with exponential backoff
        const val INITIAL_RETRY_BACKOFF_MS = 1_500L
        const val MAX_CONCURRENT_REQUESTS = 3
        const val MIN_REQUEST_SPACING_MS = 120L
        const val CONFIG_CACHE_TTL_MS = 24L * 60L * 60L * 1000L // 24 hours
        const val SERVER_COOLDOWN_MS = 5 * 60 * 1000L // 5 minutes
        val COOLDOWN_STATUS_CODES = setOf(429, 502, 503, 504)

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

        private val BEARER_TOKEN_PATTERN = Regex("(?i)Bearer\\s+[A-Za-z0-9._~+/=-]+")
        private val JSON_SECRET_FIELD_PATTERN = Regex("(?i)\"(access_?token|onou_?token|token|jwt|authorization|password|secret)\"\\s*:\\s*\"[^\"]*\"")
        private val WHITESPACE_PATTERN = Regex("\\s+")

        private val ONOU_ERROR_STATUS_VALUES = setOf(
            "false", "0", "error", "err", "fail", "failed", "failure", "ko", "nok",
            "denied", "forbidden", "unauthorized", "rejected", "invalid", "echec", "échec"
        )
        private val ONOU_OK_STATUS_VALUES = setOf(
            "true", "1", "ok", "success", "succeeded", "confirmed", "booked",
            "created", "deleted", "cancelled", "canceled", "reserved"
        )
        private val ONOU_ERROR_MESSAGE_KEYWORDS = listOf(
            "error", "erreur", "fail", "échec", "echec", "invalid", "invalide",
            "unauthorized", "forbidden", "interdit", "refus", "rejected", "denied",
            "expired", "expir", "impossible", "cannot", "can't", "not allowed",
            "already", "déjà", "deja", "missing", "required", "quota", "closed",
            "fermé", "ferme", "خطأ", "فشل", "رفض", "غير", "ممنوع", "لا يمكن", "منته", "انته", "مغلق", "مسبق"
        )
        private val ONOU_SUCCESS_MESSAGE_KEYWORDS = listOf(
            "success", "succès", "succes", "réservé", "reserve", "booked", "created",
            "deleted", "supprim", "cancelled", "canceled", "annul", "confirmed", "confirmé",
            "effectu", "enregistr", "ajouté", "ajoute", "validé", "saved", "done",
            "réussi", "reussi", "بنجاح", "تمت", "تم"
        )
        private val ONOU_CANCEL_PLAIN_TEXT_OK_VALUES = setOf(
            "deleted", "ok", "success", "supprimé", "supprime"
        )
        private val ONOU_CANCEL_PLAIN_TEXT_REJECT_KEYWORDS = listOf(
            "error", "erreur", "failed", "fail", "échec", "echec",
            "unauthorized", "forbidden", "replay", "invalid", "invalide",
            "denied", "refus", "exception", "not found", "interdit"
        )

        internal fun isAcceptedPlainTextCancelBody(bodyStr: String): Boolean {
            val trimmed = bodyStr.trim()
            if (trimmed.isEmpty()) return true
            val lower = trimmed.lowercase(Locale.ROOT)
            if (lower.contains("<html") || lower.contains("<!doctype") ||
                lower.contains("<body") || lower.contains("<head") ||
                (lower.contains('<') && lower.contains('>'))
            ) {
                return false
            }
            if (ONOU_CANCEL_PLAIN_TEXT_REJECT_KEYWORDS.any { lower.contains(it) }) {
                return false
            }
            val normalized = lower.trim('"', '\'', '.', '!', ' ', '\t', '\r', '\n')
            return normalized in ONOU_CANCEL_PLAIN_TEXT_OK_VALUES
        }

        /**
         * Builds the exact JSON body required by `POST {onouBase}/loginpwebetu`,
         * emitting JSON `null` for `residence` (or `wilaya`) when absent.
         */
        fun buildOnouLoginPayload(
            uuid: String,
            wilaya: String?,
            residence: String?,
            progresToken: String
        ): String = JSONObject().apply {
            put("uuid", uuid)
            put("wilaya", wilaya?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            put("residence", residence?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            put("token", progresToken)
        }.toString()

        /**
         * Redacts tokens, JWTs, UUIDs, and secret fields from an HTTP response body
         * and caps the snippet at `maxLen` characters (default 120) for error banners.
         */
        fun redactAndTruncateBodySnippet(rawBody: String, maxLen: Int = 120): String {
            val normalized = rawBody.replace(WHITESPACE_PATTERN, " ").trim()
            if (normalized.isEmpty()) return "<empty body>"
            val redacted = normalized
                .replace(JWT_PATTERN, "[REDACTED]")
                .replace(UUID_PATTERN, "{uuid}")
                .replace(JSON_SECRET_FIELD_PATTERN, "\"$1\":\"[REDACTED]\"")
                .replace(SECRET_KEY_VALUE_PATTERN, "$1=[REDACTED]")
                .replace(BEARER_TOKEN_PATTERN, "Bearer [REDACTED]")
            return if (redacted.length > maxLen) {
                redacted.take((maxLen - 1).coerceAtLeast(1)) + "…"
            } else {
                redacted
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
                .replace(BEARER_TOKEN_PATTERN, "Bearer [REDACTED]")
                .take(240)
        }
    }
}
