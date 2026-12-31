package com.example.meals

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.network.ProgresApiClient
import com.example.network.ProgresResult
import com.example.security.EncryptedAcademicCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class MealAutoBookOutcome {
    data class Booked(
        val bookedCount: Int,
        val bookedDates: List<String>,
        val skippedExisting: Int,
        val skippedLeadTime: Int,
        val partialErrors: List<String>,
        val summaryText: String,
        val shouldRetry: Boolean = false
    ) : MealAutoBookOutcome()

    data class NothingToBook(val summaryText: String) : MealAutoBookOutcome()
    data class SkippedAlreadyRanToday(val dateIso: String) : MealAutoBookOutcome()
    data class Failed(
        val errorMessage: String,
        val shouldRetry: Boolean = false
    ) : MealAutoBookOutcome()
}

/**
 * Shared executor for ONOU weekly auto-booking used by both AlarmManager
 * (`MealAutoBookReceiver`) and the manual "Run Auto-Book Now" button.
 */
object MealAutoBookExecutor {
    private const val CHANNEL_ID = "daraja_onou_autobook_channel"
    private const val NOTIFICATION_ID = 5301

    const val TRIGGER_AUTO = "auto"
    const val TRIGGER_RETRY = "retry"
    const val TRIGGER_MANUAL = "manual"

    const val STATUS_BOOKED = "booked"
    const val STATUS_SKIPPED = "skipped"
    const val STATUS_RETRY = "retry"
    const val STATUS_FAILED = "failed"
    const val STATUS_SESSION_EXPIRED = "session_expired"

    suspend fun execute(
        context: Context,
        encryptedCache: EncryptedAcademicCache = EncryptedAcademicCache(context),
        apiClient: ProgresApiClient = ProgresApiClient(context, encryptedCache),
        wilayaOverride: String? = null,
        residenceOverride: String? = null,
        forceManual: Boolean = false,
        ignoreDailyGuard: Boolean = false,
        trigger: String = if (forceManual) TRIGGER_MANUAL else TRIGGER_AUTO,
        nowMillis: Long = System.currentTimeMillis()
    ): MealAutoBookOutcome = withContext(Dispatchers.IO) {
        val config = MealAutoBookConfig.fromJson(encryptedCache.getMealAutoBookConfigJson())
        val lang = encryptedCache.getLanguage()
        val todayIso = MealAutoBookPlanner.formatIsoDateAlgeria(nowMillis)

        if (!forceManual && !config.enabled) {
            MealAutoBookDiagnostics.saveRun(
                context = context,
                fireTimeMs = nowMillis,
                trigger = trigger,
                tokenStatus = "skipped (disabled)",
                checkedDates = emptyList(),
                bookedDates = emptyList(),
                resultText = "الحجز التلقائي معطّل",
                isError = false
            )
            return@withContext MealAutoBookOutcome.NothingToBook("Auto-booking disabled")
        }

        if (!forceManual && !ignoreDailyGuard && config.lastAutoBookDate == todayIso) {
            return@withContext MealAutoBookOutcome.SkippedAlreadyRanToday(todayIso)
        }

        val progresToken = encryptedCache.getToken()
        val uuid = encryptedCache.getUuid()
        if (progresToken.isNullOrBlank() || uuid.isNullOrBlank()) {
            val msg = localizedText(
                lang,
                "انتهت صلاحية الجلسة — افتح درجة لتفعيل الحجز التلقائي",
                "Session expirée — ouvrez Daraja pour réactiver la réservation automatique",
                "Session expired — open Daraja to reactivate auto-booking"
            )
            MealAutoBookDiagnostics.saveRun(
                context = context,
                fireTimeMs = nowMillis,
                trigger = trigger,
                tokenStatus = "session_expired",
                checkedDates = emptyList(),
                bookedDates = emptyList(),
                resultText = msg,
                isError = true
            )
            saveRunResult(
                context = context,
                cache = encryptedCache,
                current = config,
                newLastDate = null,
                summary = msg,
                nowMillis = nowMillis,
                trigger = trigger,
                status = STATUS_SESSION_EXPIRED,
                resetRetry = true
            )
            showNotification(context, lang, msg, isError = true)
            return@withContext MealAutoBookOutcome.Failed(msg, shouldRetry = false)
        }

        val (savedWilaya, savedResidence) = encryptedCache.getOnouContext()
        var wilaya = wilayaOverride?.takeIf { it.isNotBlank() } ?: savedWilaya
        var residence = residenceOverride?.takeIf { it.isNotBlank() } ?: savedResidence
        if (wilaya.isNullOrBlank() && residence.isNullOrBlank()) {
            // Fallback: inspect cached PROGRES enrollments / wilaya / accommodation records
            val enrollments = encryptedCache.getCachedResponse(com.example.api.ProgresEndpoints.studentEnrollments(uuid))
                ?.rawJson?.let { runCatching { com.example.api.ProgresSchemaValidator.parseEnrollments(it) }.getOrNull() }
                .orEmpty()
            val savedYearId = encryptedCache.getSelectedYearId()
            val activeDia = enrollments.sortedByDescending { it.anneeAcademiqueId }
                .firstOrNull { it.anneeAcademiqueId == savedYearId }?.id
                ?: enrollments.maxByOrNull { it.anneeAcademiqueId }?.id
            if (activeDia != null) {
                val cachedWilaya = encryptedCache.getCachedResponse(com.example.api.ProgresEndpoints.wilayaInscription(activeDia))
                    ?.rawJson?.let { runCatching { com.example.api.ProgresSchemaValidator.parseWilayaInscription(it) }.getOrNull() }
                if (!cachedWilaya?.wilayaCode.isNullOrBlank()) {
                    wilaya = cachedWilaya?.wilayaCode
                }
            }
            val cachedAcc = encryptedCache.getCachedResponse(com.example.api.ProgresEndpoints.accommodationRequests(uuid))
                ?.rawJson?.let { runCatching { com.example.api.ProgresSchemaValidator.parseAccommodations(it) }.getOrNull() }
                .orEmpty()
                .firstOrNull()
            if (wilaya.isNullOrBlank()) {
                wilaya = cachedAcc?.wilayaCode?.takeIf { it.isNotBlank() }
                    ?: cachedAcc?.wilayaId?.takeIf { it.isNotBlank() }
            }
            if (residence.isNullOrBlank()) {
                residence = cachedAcc?.idResidance?.takeIf { it.isNotBlank() }
                    ?: cachedAcc?.residenceCode?.takeIf { it.isNotBlank() }
            }
            if (!wilaya.isNullOrBlank() || !residence.isNullOrBlank()) {
                encryptedCache.saveOnouContext(wilaya, residence)
            }
        }
        if (wilaya.isNullOrBlank() && residence.isNullOrBlank()) {
            val msg = localizedText(
                lang,
                "تعذر الحجز التلقائي: بيانات الولاية أو الإقامة غير متوفرة",
                "Wilaya ou résidence introuvable pour la réservation automatique",
                "Wilaya or residence info missing for auto-booking"
            )
            MealAutoBookDiagnostics.saveRun(
                context = context,
                fireTimeMs = nowMillis,
                trigger = trigger,
                tokenStatus = "missing_wilaya_residence",
                checkedDates = emptyList(),
                bookedDates = emptyList(),
                resultText = msg,
                isError = true
            )
            saveRunResult(
                context = context,
                cache = encryptedCache,
                current = config,
                newLastDate = null,
                summary = msg,
                nowMillis = nowMillis,
                trigger = trigger,
                status = STATUS_FAILED,
                resetRetry = true
            )
            showNotification(context, lang, msg, isError = true)
            return@withContext MealAutoBookOutcome.Failed(msg, shouldRetry = false)
        }

        // Fast offline guard so BroadcastReceiver.goAsync() exits promptly and schedules a retry
        if (!apiClient.isNetworkAvailable()) {
            val baseMsg = localizedText(
                lang,
                "لا يوجد اتصال بالإنترنت أثناء موعد الحجز التلقائي",
                "Aucune connexion Internet lors de la réservation automatique",
                "No internet connection during scheduled auto-booking"
            )
            MealAutoBookDiagnostics.saveRun(
                context = context,
                fireTimeMs = nowMillis,
                trigger = trigger,
                tokenStatus = "offline",
                checkedDates = emptyList(),
                bookedDates = emptyList(),
                resultText = baseMsg,
                isError = true
            )
            return@withContext recordFailureWithRetry(
                context = context,
                cache = encryptedCache,
                config = config,
                lang = lang,
                todayIso = todayIso,
                baseError = baseMsg,
                retryable = true,
                forceManual = forceManual,
                trigger = trigger,
                nowMillis = nowMillis
            )
        }

        // Refresh config/ONOU base URL safely (uses 24h cache when available)
        apiClient.fetchConfiguration()

        // Proactively refresh the ONOU session token via POST /loginpwebetu (HMAC-SHA256 signed)
        var tokenStatus = "refreshed"
        val onouToken = when (val loginRes = apiClient.loginOnou(uuid, wilaya, residence, progresToken)) {
            is ProgresResult.Success -> loginRes.data
            is ProgresResult.Failure -> {
                val authErr = isAuthError(loginRes)
                tokenStatus = if (authErr) "session_expired" else "failed: ${loginRes.technicalDetails.diagnosticSummary}"
                val baseMsg = if (authErr) {
                    localizedText(
                        lang,
                        "انتهت صلاحية الجلسة — افتح درجة لتفعيل الحجز التلقائي",
                        "Session expirée — ouvrez Daraja pour réactiver la réservation automatique",
                        "Session expired — open Daraja to reactivate auto-booking"
                    )
                } else {
                    formatFailure("ONOU login", loginRes, null)
                }
                MealAutoBookDiagnostics.saveRun(
                    context = context,
                    fireTimeMs = nowMillis,
                    trigger = trigger,
                    tokenStatus = tokenStatus,
                    checkedDates = emptyList(),
                    bookedDates = emptyList(),
                    resultText = baseMsg,
                    isError = true
                )
                if (authErr) {
                    saveRunResult(
                        context = context,
                        cache = encryptedCache,
                        current = config,
                        newLastDate = null,
                        summary = baseMsg,
                        nowMillis = nowMillis,
                        trigger = trigger,
                        status = STATUS_SESSION_EXPIRED,
                        resetRetry = true
                    )
                    MealAutoBookDiagnostics.clearOfflineRetry(context)
                    showNotification(context, lang, baseMsg, isError = true)
                    return@withContext MealAutoBookOutcome.Failed(baseMsg, shouldRetry = false)
                }
                return@withContext recordFailureWithRetry(
                    context = context,
                    cache = encryptedCache,
                    config = config,
                    lang = lang,
                    todayIso = todayIso,
                    baseError = baseMsg,
                    retryable = isRetryableFailure(loginRes),
                    forceManual = forceManual,
                    trigger = trigger,
                    nowMillis = nowMillis
                )
            }
        }

        // 1. Sync existing reservations via GET /meal-reservations/student
        val (existingResResult, resLoginErr) = apiClient.getOnouReservations(
            uuid = uuid,
            wilaya = wilaya,
            residence = residence,
            progresToken = progresToken,
            onouToken = onouToken,
            allowForceRefresh = true
        )

        val existingReservations = when (existingResResult) {
            is ProgresResult.Success -> existingResResult.data
            is ProgresResult.Failure -> {
                val baseMsg = formatFailure("Sync reservations", existingResResult, resLoginErr)
                MealAutoBookDiagnostics.saveRun(
                    context = context,
                    fireTimeMs = nowMillis,
                    trigger = trigger,
                    tokenStatus = tokenStatus,
                    checkedDates = emptyList(),
                    bookedDates = emptyList(),
                    resultText = baseMsg,
                    isError = true
                )
                return@withContext recordFailureWithRetry(
                    context = context,
                    cache = encryptedCache,
                    config = config,
                    lang = lang,
                    todayIso = todayIso,
                    baseError = baseMsg,
                    retryable = isRetryableFailure(existingResResult) || (resLoginErr != null && isRetryableFailure(resLoginErr)),
                    forceManual = forceManual,
                    trigger = trigger,
                    nowMillis = nowMillis
                )
            }
        }

        // 2. Fallback depot lookup if none explicitly picked in plan
        var fallbackDepotId = config.defaultDepotId
        if (fallbackDepotId == null) {
            val (depotsRes, _) = apiClient.getOnouDepots(
                uuid = uuid,
                wilaya = wilaya,
                residence = residence,
                progresToken = progresToken,
                onouToken = encryptedCache.getOnouToken() ?: onouToken,
                allowForceRefresh = true
            )
            if (depotsRes is ProgresResult.Success) {
                fallbackDepotId = depotsRes.data.firstOrNull()?.idDepot
            }
        }

        // 3. Plan strictly `today + 1`, `today + 2`, `today + 3` for enabled weekdays not yet booked
        val plan = MealAutoBookPlanner.planUpcomingMeals(
            config = config,
            existingReservations = existingReservations,
            nowMillis = nowMillis,
            fallbackDepotId = fallbackDepotId,
            enforce24hLeadTime = false
        )

        if (plan.batches.isEmpty()) {
            val missingDepot = plan.skippedMissingDepotCount > 0
            val summary = when {
                missingDepot -> localizedText(
                    lang,
                    "لا يوجد مطعم محدد للحجز التلقائي",
                    "Aucun restaurant sélectionné pour la réservation automatique",
                    "No restaurant selected for auto-booking"
                )
                plan.skippedExistingCount > 0 -> localizedText(
                    lang,
                    "جميع وجبات الأيام القادمة محجوزة مسبقاً (${plan.skippedExistingCount})",
                    "Tous les repas prévus sont déjà réservés (${plan.skippedExistingCount})",
                    "All planned meals are already booked (${plan.skippedExistingCount})"
                )
                else -> localizedText(
                    lang,
                    "لا توجد وجبات مبرمجة في الأيام الثلاثة القادمة (${plan.checkedDates.joinToString(", ")})",
                    "Aucun repas prévu pour les 3 prochains jours",
                    "No meals scheduled in the next 3 days"
                )
            }
            val newLastDate = if (!forceManual && !missingDepot) todayIso else config.lastAutoBookDate
            if (!missingDepot) {
                MealAutoBookScheduler.cancelRetry(context)
            }
            MealAutoBookDiagnostics.saveRun(
                context = context,
                fireTimeMs = nowMillis,
                trigger = trigger,
                tokenStatus = tokenStatus,
                checkedDates = plan.checkedDates,
                bookedDates = emptyList(),
                resultText = summary,
                isError = missingDepot
            )
            saveRunResult(
                context = context,
                cache = encryptedCache,
                current = config,
                newLastDate = newLastDate,
                summary = summary,
                nowMillis = nowMillis,
                trigger = trigger,
                status = if (missingDepot) STATUS_FAILED else STATUS_SKIPPED,
                resetRetry = !missingDepot
            )
            showNotification(context, lang, summary, isError = missingDepot)
            return@withContext MealAutoBookOutcome.NothingToBook(summary)
        }

        // 4. Execute grouped batches (max 3 dates per batch) via POST /reservemeal
        var activeToken = encryptedCache.getOnouToken()?.takeIf { it.isNotBlank() } ?: onouToken
        var bookedCount = 0
        val bookedDates = linkedSetOf<String>()
        val failedDates = linkedSetOf<String>()
        val batchErrors = mutableListOf<String>()
        var anyRetryableBatchError = false
        var sessionExpiredInBatch = false

        for (batch in plan.batches) {
            var result = apiClient.reserveMeals(
                uuid = uuid,
                wilaya = wilaya,
                residence = residence,
                progresToken = progresToken,
                onouToken = activeToken,
                meals = batch.toApiMeals()
            )
            if (result is ProgresResult.Failure && isAuthError(result)) {
                tokenStatus = "refreshed_after_401"
                encryptedCache.clearOnouToken()
                when (val refreshed = apiClient.loginOnou(uuid, wilaya, residence, progresToken)) {
                    is ProgresResult.Success -> {
                        activeToken = refreshed.data
                        result = apiClient.reserveMeals(
                            uuid = uuid,
                            wilaya = wilaya,
                            residence = residence,
                            progresToken = progresToken,
                            onouToken = refreshed.data,
                            meals = batch.toApiMeals()
                        )
                    }
                    is ProgresResult.Failure -> {
                        val authErr = isAuthError(refreshed)
                        if (authErr) sessionExpiredInBatch = true
                        tokenStatus = if (authErr) "session_expired" else "refresh_failed: ${refreshed.technicalDetails.diagnosticSummary}"
                        if (!authErr && isRetryableFailure(refreshed)) anyRetryableBatchError = true
                        failedDates.addAll(batch.dates)
                        batchErrors.add(formatFailure("ONOU login", refreshed, null))
                        continue
                    }
                }
            }
            when (result) {
                is ProgresResult.Success -> {
                    bookedCount += batch.dates.size
                    bookedDates.addAll(batch.dates)
                }
                is ProgresResult.Failure -> {
                    val authErr = isAuthError(result)
                    if (authErr) sessionExpiredInBatch = true
                    if (!authErr && isRetryableFailure(result)) anyRetryableBatchError = true
                    failedDates.addAll(batch.dates)
                    batchErrors.add(formatFailure("Reserve (${batch.dates.joinToString(",")})", result, null))
                }
            }
        }

        val sortedDates = bookedDates.toList().sorted()
        val remainingCount = failedDates.size
        return@withContext if (bookedCount > 0) {
            val datesStr = sortedDates.joinToString(", ")
            val summary = formatBookedSummary(
                lang = lang,
                bookedCount = bookedCount,
                datesStr = datesStr,
                errorCount = batchErrors.size
            )
            val usedRetries = config.retriesUsedForDate(todayIso)
            val shouldKeepRetry = !forceManual &&
                !sessionExpiredInBatch &&
                batchErrors.isNotEmpty() &&
                anyRetryableBatchError &&
                usedRetries < MealAutoBookConfig.MAX_RETRIES_PER_DAY
            val nextRetryCount = if (shouldKeepRetry) usedRetries + 1 else usedRetries
            val displaySummary = when {
                shouldKeepRetry -> localizedText(
                    lang,
                    "تم حجز $bookedCount بنجاح وتبقى $remainingCount — ستُعاد المحاولة خلال 5 دقائق",
                    "$bookedCount réservé(s), $remainingCount restant(s) — nouvelle tentative dans 5 min",
                    "Booked $bookedCount, $remainingCount remaining — retrying in 5 min"
                )
                sessionExpiredInBatch -> localizedText(
                    lang,
                    "تم حجز $bookedCount بنجاح وتبقى $remainingCount — انتهت صلاحية الجلسة، افتح درجة للتفعيل",
                    "$bookedCount réservé(s), $remainingCount restant(s) — session expirée, ouvrez Daraja",
                    "Booked $bookedCount, $remainingCount remaining — session expired, open Daraja"
                )
                batchErrors.isNotEmpty() -> localizedText(
                    lang,
                    "تم حجز $bookedCount بنجاح وتبقى $remainingCount بسبب خطأ",
                    "$bookedCount réservé(s), $remainingCount en échec",
                    "Booked $bookedCount, $remainingCount failed"
                )
                else -> summary
            }
            val finalStatus = when {
                shouldKeepRetry -> STATUS_RETRY
                sessionExpiredInBatch -> STATUS_SESSION_EXPIRED
                else -> STATUS_BOOKED
            }
            val markDayComplete = batchErrors.isEmpty() || (!shouldKeepRetry && !sessionExpiredInBatch)
            val isPartialError = batchErrors.isNotEmpty()

            if (shouldKeepRetry) {
                MealAutoBookDiagnostics.markOfflineRetryPending(
                    context = context,
                    attempts = nextRetryCount,
                    notified = true
                )
            } else {
                MealAutoBookDiagnostics.clearOfflineRetry(context)
                MealAutoBookScheduler.cancelRetry(context)
            }
            MealAutoBookDiagnostics.saveRun(
                context = context,
                fireTimeMs = nowMillis,
                trigger = trigger,
                tokenStatus = tokenStatus,
                checkedDates = plan.checkedDates,
                bookedDates = sortedDates,
                resultText = if (batchErrors.isEmpty()) displaySummary else "$displaySummary | ${batchErrors.joinToString("; ")}",
                isError = isPartialError
            )
            saveRunResult(
                context = context,
                cache = encryptedCache,
                current = config,
                newLastDate = if (markDayComplete) todayIso else null,
                summary = displaySummary,
                nowMillis = nowMillis,
                trigger = trigger,
                status = finalStatus,
                resetRetry = !shouldKeepRetry,
                retryDateIso = if (shouldKeepRetry) todayIso else config.retryDateIso,
                retryCountToday = if (shouldKeepRetry) nextRetryCount else usedRetries,
                newBookedDates = sortedDates
            )
            showNotification(context, lang, displaySummary, isError = isPartialError)
            MealAutoBookOutcome.Booked(
                bookedCount = bookedCount,
                bookedDates = sortedDates,
                skippedExisting = plan.skippedExistingCount,
                skippedLeadTime = plan.skippedLeadTimeCount,
                partialErrors = batchErrors,
                summaryText = displaySummary,
                shouldRetry = shouldKeepRetry
            )
        } else {
            val errSummary = batchErrors.distinct().joinToString(" | ").ifBlank { "Auto-booking failed" }
            MealAutoBookDiagnostics.saveRun(
                context = context,
                fireTimeMs = nowMillis,
                trigger = trigger,
                tokenStatus = tokenStatus,
                checkedDates = plan.checkedDates,
                bookedDates = emptyList(),
                resultText = errSummary,
                isError = true
            )
            recordFailureWithRetry(
                context = context,
                cache = encryptedCache,
                config = config,
                lang = lang,
                todayIso = todayIso,
                baseError = errSummary,
                retryable = anyRetryableBatchError,
                forceManual = forceManual,
                trigger = trigger,
                nowMillis = nowMillis
            )
        }
    }

    /**
     * Records a receiver-level timeout or unexpected exception so the user always sees
     * a log entry and local notification, and schedules a retry when permitted.
     */
    fun recordReceiverTimeout(
        context: Context,
        trigger: String,
        nowMillis: Long = System.currentTimeMillis(),
        errorDetail: String? = null
    ): Boolean {
        val cache = EncryptedAcademicCache(context)
        val config = MealAutoBookConfig.fromJson(cache.getMealAutoBookConfigJson())
        val lang = cache.getLanguage()
        val todayIso = MealAutoBookPlanner.formatIsoDateAlgeria(nowMillis)
        val baseMsg = if (!errorDetail.isNullOrBlank()) {
            localizedText(
                lang,
                "خطأ أثناء تنفيذ الحجز التلقائي: $errorDetail",
                "Erreur lors de la réservation automatique : $errorDetail",
                "Error during background auto-booking: $errorDetail"
            )
        } else {
            localizedText(
                lang,
                "انتهت مهلة تنفيذ الحجز التلقائي في الخلفية",
                "Délai dépassé lors de la réservation automatique",
                "Background auto-booking timed out"
            )
        }
        MealAutoBookDiagnostics.saveRun(
            context = context,
            fireTimeMs = nowMillis,
            trigger = trigger,
            tokenStatus = "timeout_or_error",
            checkedDates = emptyList(),
            bookedDates = emptyList(),
            resultText = baseMsg,
            isError = true
        )
        val outcome = recordFailureWithRetry(
            context = context,
            cache = cache,
            config = config,
            lang = lang,
            todayIso = todayIso,
            baseError = baseMsg,
            retryable = true,
            forceManual = false,
            trigger = trigger,
            nowMillis = nowMillis
        )
        return outcome.shouldRetry
    }

    internal fun isRetryableFailure(failure: ProgresResult.Failure): Boolean = when (failure) {
        is ProgresResult.Failure.DnsOrNoInternet,
        is ProgresResult.Failure.Timeout -> true
        is ProgresResult.Failure.HttpStatusError ->
            failure.statusCode == 429 || failure.statusCode in 500..599
        is ProgresResult.Failure.CorsOrPreviewBlocked,
        is ProgresResult.Failure.WrongCredentials,
        is ProgresResult.Failure.SessionExpired,
        is ProgresResult.Failure.InvalidOrUnreadableResponse -> false
    }

    internal fun formatBookedSummary(
        lang: String,
        bookedCount: Int,
        datesStr: String,
        errorCount: Int
    ): String {
        val arBase = when {
            bookedCount == 1 -> "تم حجز وجبة واحدة بنجاح"
            bookedCount == 2 -> "تم حجز وجبتين بنجاح"
            bookedCount in 3..10 -> "تم حجز $bookedCount وجبات بنجاح"
            else -> "تم حجز $bookedCount وجبة بنجاح"
        }
        val frBase = "$bookedCount repas réservé(s) avec succès"
        val enBase = "Booked $bookedCount meal(s) successfully"
        val suffixAr = if (errorCount > 0) " • مع $errorCount خطأ" else ""
        val suffixFr = if (errorCount > 0) " • $errorCount erreur(s)" else ""
        val suffixEn = if (errorCount > 0) " • $errorCount error(s)" else ""
        return localizedText(
            lang,
            "$arBase ($datesStr)$suffixAr",
            "$frBase ($datesStr)$suffixFr",
            "$enBase ($datesStr)$suffixEn"
        )
    }

    private fun recordFailureWithRetry(
        context: Context,
        cache: EncryptedAcademicCache,
        config: MealAutoBookConfig,
        lang: String,
        todayIso: String,
        baseError: String,
        retryable: Boolean,
        forceManual: Boolean,
        trigger: String,
        nowMillis: Long
    ): MealAutoBookOutcome.Failed {
        val usedRetries = config.retriesUsedForDate(todayIso)
        val canRetry = !forceManual && retryable && usedRetries < MealAutoBookConfig.MAX_RETRIES_PER_DAY
        val nextRetryCount = if (canRetry) usedRetries + 1 else usedRetries
        val alreadyNotifiedOffline = canRetry && MealAutoBookDiagnostics.isOfflineRetryNotified(context)
        val finalMsg = if (canRetry) {
            localizedText(
                lang,
                "بانتظار الإنترنت لإتمام الحجز التلقائي...",
                "En attente d'Internet pour finaliser la réservation...",
                "Waiting for internet to finish auto-booking..."
            )
        } else {
            baseError
        }

        saveRunResult(
            context = context,
            cache = cache,
            current = config,
            newLastDate = null,
            summary = finalMsg,
            nowMillis = nowMillis,
            trigger = trigger,
            status = if (canRetry) STATUS_RETRY else STATUS_FAILED,
            resetRetry = false,
            retryDateIso = if (canRetry) todayIso else config.retryDateIso,
            retryCountToday = if (canRetry) nextRetryCount else usedRetries
        )
        if (canRetry) {
            MealAutoBookDiagnostics.markOfflineRetryPending(
                context = context,
                attempts = nextRetryCount,
                notified = true
            )
            if (!alreadyNotifiedOffline) {
                showQuietOfflineNotification(context, lang)
            }
        } else {
            MealAutoBookDiagnostics.clearOfflineRetry(context)
            showNotification(context, lang, finalMsg, isError = true)
        }
        return MealAutoBookOutcome.Failed(errorMessage = finalMsg, shouldRetry = canRetry)
    }

    private fun isAuthError(failure: ProgresResult.Failure): Boolean =
        failure is ProgresResult.Failure.SessionExpired ||
            failure is ProgresResult.Failure.WrongCredentials ||
            (failure is ProgresResult.Failure.HttpStatusError && (failure.statusCode == 401 || failure.statusCode == 403))

    private fun formatFailure(
        stage: String,
        primary: ProgresResult.Failure,
        loginFailure: ProgresResult.Failure?
    ): String {
        val base = "$stage: ${primary.technicalDetails.diagnosticSummary}"
        return if (loginFailure != null) {
            "ONOU login: ${loginFailure.technicalDetails.diagnosticSummary} | $base"
        } else {
            base
        }
    }

    private fun saveRunResult(
        context: Context,
        cache: EncryptedAcademicCache,
        current: MealAutoBookConfig,
        newLastDate: String?,
        summary: String,
        nowMillis: Long,
        trigger: String,
        status: String,
        resetRetry: Boolean,
        retryDateIso: String? = null,
        retryCountToday: Int = 0,
        newBookedDates: List<String>? = null
    ) {
        val entry = MealAutoBookLogEntry(
            timestampMs = nowMillis,
            trigger = trigger,
            status = status,
            message = summary
        )
        val updated = current.copy(
            lastAutoBookDate = newLastDate ?: current.lastAutoBookDate,
            lastRunSummary = summary,
            lastRunTimestampMs = nowMillis,
            lastBookedDates = newBookedDates?.takeIf { it.isNotEmpty() } ?: current.lastBookedDates,
            retryDateIso = if (resetRetry) null else retryDateIso,
            retryCountToday = if (resetRetry) 0 else retryCountToday
        ).withLogEntry(entry)
        cache.saveMealAutoBookConfigJson(updated.toJson())
        com.example.background.DarajaBackgroundHelper.recordLastAutoBookingRun(
            context = context,
            status = status,
            isError = status == STATUS_FAILED || status == STATUS_SESSION_EXPIRED,
            timestampMs = nowMillis
        )
    }

    private fun localizedText(lang: String, ar: String, fr: String, en: String): String = when (lang) {
        "ar" -> ar
        "fr" -> fr
        else -> en
    }

    fun showNotification(
        context: Context,
        langCode: String,
        body: String,
        isError: Boolean
    ) {
        try {
            if (!com.example.background.DarajaBackgroundHelper.isNotificationsEnabled(context)) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val activeSound = com.example.notifications.NotificationSoundManager.getSelectedSound(context)
            val mealsChannelId = com.example.notifications.NotificationSoundManager.ensureChannel(
                context = context,
                channelId = com.example.notifications.NotificationSoundManager.CHANNEL_MEALS,
                nameAr = "حجز الوجبات التلقائي (ONOU)",
                descriptionAr = "نتائج وتنبيهات الحجز التلقائي للوجبات الجامعية",
                sound = activeSound
            )
            val title = if (isError) {
                localizedText(
                    langCode,
                    "تنبيه الحجز التلقائي للوجبات",
                    "Alerte réservation automatique",
                    "Meal Auto-Booking Notice"
                )
            } else {
                localizedText(
                    langCode,
                    "الحجز التلقائي للوجبات (ONOU)",
                    "Réservation automatique (ONOU)",
                    "ONOU Meal Auto-Booking"
                )
            }
            val openIntent = android.content.Intent(context, com.example.MainActivity::class.java).apply {
                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                    android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPi = android.app.PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                openIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, mealsChannelId)
                .setSmallIcon(R.drawable.ic_stat_daraja)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setSound(com.example.notifications.NotificationSoundManager.soundUriFor(context, activeSound))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(contentPi)
                .setAutoCancel(true)
                .build()
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {
            // Never crash on notification issues
        }
    }

    /**
     * Quiet, non-spamming status notification sent AT MOST ONCE when offline retry begins.
     */
    fun showQuietOfflineNotification(
        context: Context,
        langCode: String
    ) {
        try {
            if (!com.example.background.DarajaBackgroundHelper.isNotificationsEnabled(context)) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channelId = "daraja_meals_status_quiet"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(channelId) == null) {
                val channel = NotificationChannel(
                    channelId,
                    "حالة الحجز التلقائي",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "إشعار هادئ عند انتظار الإنترنت لإتمام الحجز التلقائي"
                    setSound(null, null)
                    enableVibration(false)
                }
                manager.createNotificationChannel(channel)
            }
            val body = localizedText(
                langCode,
                "بانتظار الإنترنت لإتمام الحجز التلقائي...",
                "En attente d'Internet pour finaliser la réservation...",
                "Waiting for internet to finish auto-booking..."
            )
            val title = localizedText(
                langCode,
                "الحجز التلقائي للوجبات",
                "Réservation automatique",
                "Meal Auto-Booking"
            )
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_daraja)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setAutoCancel(true)
                .build()
            manager.notify(NOTIFICATION_ID + 1, notification)
        } catch (_: Exception) {
            // Never crash on notification issues
        }
    }
}
