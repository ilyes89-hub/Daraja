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
        val summaryText: String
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
                "يرجى تسجيل الدخول إلى PROGRES لتفعيل الحجز التلقائي",
                "Connectez-vous à PROGRES pour la réservation automatique",
                "Please sign in to PROGRES for auto-booking"
            )
            saveRunResult(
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
            saveRunResult(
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

        // Proactively refresh the ONOU session token before syncing reservations or booking
        val onouToken = when (val loginRes = apiClient.loginOnou(uuid, wilaya, residence, progresToken)) {
            is ProgresResult.Success -> loginRes.data
            is ProgresResult.Failure -> {
                val baseMsg = if (isAuthError(loginRes)) {
                    localizedText(
                        lang,
                        "انتهت صلاحية جلسة PROGRES/ONOU — يرجى تسجيل الدخول مجدداً (${loginRes.technicalDetails.diagnosticSummary})",
                        "Session PROGRES/ONOU expirée — reconnectez-vous (${loginRes.technicalDetails.diagnosticSummary})",
                        "PROGRES/ONOU session expired — please sign in again (${loginRes.technicalDetails.diagnosticSummary})"
                    )
                } else {
                    formatFailure("ONOU login", loginRes, null)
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

        // 1. Sync existing reservations to avoid double-booking
        val (existingResResult, resLoginErr) = apiClient.getOnouReservations(
            uuid = uuid,
            wilaya = wilaya,
            residence = residence,
            progresToken = progresToken,
            onouToken = onouToken,
            allowForceRefresh = false
        )

        val existingReservations = when (existingResResult) {
            is ProgresResult.Success -> existingResResult.data
            is ProgresResult.Failure -> {
                val baseMsg = formatFailure("Sync reservations", existingResResult, resLoginErr)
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
                allowForceRefresh = false
            )
            if (depotsRes is ProgresResult.Success) {
                fallbackDepotId = depotsRes.data.firstOrNull()?.idDepot
            }
        }

        // 3. Plan rolling 3-day window (today + 1..3) with day-of-week & >= 24h lead time
        val plan = MealAutoBookPlanner.planUpcomingMeals(
            config = config,
            existingReservations = existingReservations,
            nowMillis = nowMillis,
            fallbackDepotId = fallbackDepotId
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
                plan.skippedExistingCount > 0 && plan.skippedLeadTimeCount == 0 -> localizedText(
                    lang,
                    "جميع وجبات الأيام القادمة محجوزة مسبقاً (${plan.skippedExistingCount})",
                    "Tous les repas prévus sont déjà réservés (${plan.skippedExistingCount})",
                    "All planned meals are already booked (${plan.skippedExistingCount})"
                )
                plan.skippedLeadTimeCount > 0 -> localizedText(
                    lang,
                    "تم تجاوز ${plan.skippedLeadTimeCount} وجبة (أقل من 24 ساعة)",
                    "${plan.skippedLeadTimeCount} repas ignoré(s) (délai < 24h)",
                    "Skipped ${plan.skippedLeadTimeCount} meal(s) (< 24h lead time)"
                )
                else -> localizedText(
                    lang,
                    "لا توجد وجبات مبرمجة في الأيام الثلاثة القادمة",
                    "Aucun repas prévu pour les 3 prochains jours",
                    "No meals scheduled in the next 3 days"
                )
            }
            // Only mark today completed if nothing was blocked by a missing depot choice
            val newLastDate = if (!forceManual && !missingDepot) todayIso else config.lastAutoBookDate
            if (!missingDepot) {
                MealAutoBookScheduler.cancelRetry(context)
            }
            saveRunResult(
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

        // 4. Execute grouped batches (max 3 dates per batch)
        var activeToken = encryptedCache.getOnouToken()?.takeIf { it.isNotBlank() } ?: onouToken
        var bookedCount = 0
        val bookedDates = linkedSetOf<String>()
        val batchErrors = mutableListOf<String>()
        var anyRetryableBatchError = false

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
                        if (isRetryableFailure(refreshed)) anyRetryableBatchError = true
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
                    if (isRetryableFailure(result)) anyRetryableBatchError = true
                    batchErrors.add(formatFailure("Reserve (${batch.dates.joinToString(",")})", result, null))
                }
            }
        }

        val sortedDates = bookedDates.toList().sorted()
        return@withContext if (bookedCount > 0) {
            val datesStr = sortedDates.joinToString(", ")
            val summary = formatBookedSummary(
                lang = lang,
                bookedCount = bookedCount,
                datesStr = datesStr,
                errorCount = batchErrors.size
            )
            MealAutoBookScheduler.cancelRetry(context)
            saveRunResult(
                cache = encryptedCache,
                current = config,
                newLastDate = todayIso,
                summary = summary,
                nowMillis = nowMillis,
                trigger = trigger,
                status = STATUS_BOOKED,
                resetRetry = true,
                newBookedDates = sortedDates
            )
            showNotification(context, lang, summary, isError = false)
            MealAutoBookOutcome.Booked(
                bookedCount = bookedCount,
                bookedDates = sortedDates,
                skippedExisting = plan.skippedExistingCount,
                skippedLeadTime = plan.skippedLeadTimeCount,
                partialErrors = batchErrors,
                summaryText = summary
            )
        } else {
            val errSummary = batchErrors.distinct().joinToString(" | ").ifBlank { "Auto-booking failed" }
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
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val cache = EncryptedAcademicCache(context)
        val config = MealAutoBookConfig.fromJson(cache.getMealAutoBookConfigJson())
        val lang = cache.getLanguage()
        val todayIso = MealAutoBookPlanner.formatIsoDateAlgeria(nowMillis)
        val baseMsg = localizedText(
            lang,
            "انتهت مهلة تنفيذ الحجز التلقائي في الخلفية",
            "Délai dépassé lors de la réservation automatique",
            "Background auto-booking timed out"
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
        val finalMsg = if (canRetry) {
            val retryNote = localizedText(
                lang,
                "ستتم إعادة المحاولة تلقائياً بعد ${MealAutoBookConfig.RETRY_DELAY_MINUTES} دقيقة ($nextRetryCount/${MealAutoBookConfig.MAX_RETRIES_PER_DAY})",
                "Nouvelle tentative dans ${MealAutoBookConfig.RETRY_DELAY_MINUTES} min ($nextRetryCount/${MealAutoBookConfig.MAX_RETRIES_PER_DAY})",
                "Retrying automatically in ${MealAutoBookConfig.RETRY_DELAY_MINUTES} min ($nextRetryCount/${MealAutoBookConfig.MAX_RETRIES_PER_DAY})"
            )
            "$baseError — $retryNote"
        } else {
            baseError
        }

        saveRunResult(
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
        showNotification(context, lang, finalMsg, isError = true)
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }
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
            val notification = NotificationCompat.Builder(context, mealsChannelId)
                .setSmallIcon(R.drawable.ic_stat_daraja)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setSound(com.example.notifications.NotificationSoundManager.soundUriFor(context, activeSound))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {
            // Never crash on notification issues
        }
    }
}
