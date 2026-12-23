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
    data class Failed(val errorMessage: String) : MealAutoBookOutcome()
}

/**
 * Shared executor for ONOU weekly auto-booking used by both AlarmManager
 * (`MealAutoBookReceiver`) and the manual "Run Auto-Book Now" button.
 */
object MealAutoBookExecutor {
    private const val CHANNEL_ID = "daraja_onou_autobook_channel"
    private const val NOTIFICATION_ID = 5301

    suspend fun execute(
        context: Context,
        encryptedCache: EncryptedAcademicCache = EncryptedAcademicCache(context),
        apiClient: ProgresApiClient = ProgresApiClient(context, encryptedCache),
        wilayaOverride: String? = null,
        residenceOverride: String? = null,
        forceManual: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): MealAutoBookOutcome = withContext(Dispatchers.IO) {
        val config = MealAutoBookConfig.fromJson(encryptedCache.getMealAutoBookConfigJson())
        val lang = encryptedCache.getLanguage()
        val todayIso = MealAutoBookPlanner.formatIsoDateAlgeria(nowMillis)

        if (!forceManual && !config.enabled) {
            return@withContext MealAutoBookOutcome.NothingToBook("Auto-booking disabled")
        }

        if (!forceManual && config.lastAutoBookDate == todayIso) {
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
            saveRunResult(encryptedCache, config, null, msg, nowMillis)
            showNotification(context, lang, msg, isError = true)
            return@withContext MealAutoBookOutcome.Failed(msg)
        }

        val (savedWilaya, savedResidence) = encryptedCache.getOnouContext()
        val wilaya = wilayaOverride?.takeIf { it.isNotBlank() } ?: savedWilaya
        val residence = residenceOverride?.takeIf { it.isNotBlank() } ?: savedResidence
        if (wilaya.isNullOrBlank() && residence.isNullOrBlank()) {
            val msg = localizedText(
                lang,
                "تعذر الحجز التلقائي: بيانات الولاية أو الإقامة غير متوفرة",
                "Wilaya ou résidence introuvable pour la réservation automatique",
                "Wilaya or residence info missing for auto-booking"
            )
            saveRunResult(encryptedCache, config, null, msg, nowMillis)
            showNotification(context, lang, msg, isError = true)
            return@withContext MealAutoBookOutcome.Failed(msg)
        }

        // Refresh config/ONOU base URL safely (uses 24h cache when available)
        apiClient.fetchConfiguration()

        // Ensure ONOU Bearer token
        var onouToken = encryptedCache.getOnouToken()?.takeIf { it.isNotBlank() }
        var loginFailure: ProgresResult.Failure? = null
        if (onouToken.isNullOrBlank()) {
            when (val loginRes = apiClient.loginOnou(uuid, wilaya, residence, progresToken)) {
                is ProgresResult.Success -> onouToken = loginRes.data
                is ProgresResult.Failure -> loginFailure = loginRes
            }
        }

        // 1. Sync existing reservations to avoid double-booking
        val (existingResResult, resLoginErr) = apiClient.getOnouReservations(
            uuid = uuid,
            wilaya = wilaya,
            residence = residence,
            progresToken = progresToken,
            onouToken = onouToken,
            allowForceRefresh = loginFailure == null
        )
        if (resLoginErr != null) loginFailure = resLoginErr

        val existingReservations = when (existingResResult) {
            is ProgresResult.Success -> existingResResult.data
            is ProgresResult.Failure -> {
                val errText = formatFailure("Sync reservations", existingResResult, loginFailure)
                saveRunResult(encryptedCache, config, null, errText, nowMillis)
                showNotification(context, lang, errText, isError = true)
                return@withContext MealAutoBookOutcome.Failed(errText)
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

        // 3. Plan rolling 3-day window with day-of-week & >= 24h lead time
        val plan = MealAutoBookPlanner.planUpcomingMeals(
            config = config,
            existingReservations = existingReservations,
            nowMillis = nowMillis,
            fallbackDepotId = fallbackDepotId
        )

        if (plan.batches.isEmpty()) {
            val summary = when {
                plan.skippedMissingDepotCount > 0 -> localizedText(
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
            saveRunResult(encryptedCache, config, if (!forceManual) todayIso else config.lastAutoBookDate, summary, nowMillis)
            showNotification(context, lang, summary, isError = false)
            return@withContext MealAutoBookOutcome.NothingToBook(summary)
        }

        // Ensure we have a valid ONOU token before calling POST /reservemeal
        var activeToken = encryptedCache.getOnouToken()?.takeIf { it.isNotBlank() } ?: onouToken
        if (activeToken.isNullOrBlank()) {
            when (val retryLogin = apiClient.loginOnou(uuid, wilaya, residence, progresToken)) {
                is ProgresResult.Success -> activeToken = retryLogin.data
                is ProgresResult.Failure -> {
                    val errText = formatFailure("ONOU login", retryLogin, null)
                    saveRunResult(encryptedCache, config, null, errText, nowMillis)
                    showNotification(context, lang, errText, isError = true)
                    return@withContext MealAutoBookOutcome.Failed(errText)
                }
            }
        }

        // 4. Execute grouped batches (max 3 dates per batch)
        var bookedCount = 0
        val bookedDates = linkedSetOf<String>()
        val batchErrors = mutableListOf<String>()

        for (batch in plan.batches) {
            val tokenToUse = activeToken ?: break
            var result = apiClient.reserveMeals(
                uuid = uuid,
                wilaya = wilaya,
                residence = residence,
                progresToken = progresToken,
                onouToken = tokenToUse,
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
                        batchErrors.add(formatFailure("ONOU login", refreshed, null))
                    }
                }
            }
            when (result) {
                is ProgresResult.Success -> {
                    bookedCount += batch.dates.size
                    bookedDates.addAll(batch.dates)
                }
                is ProgresResult.Failure -> {
                    batchErrors.add(formatFailure("Reserve (${batch.dates.joinToString(",")})", result, null))
                }
            }
        }

        val sortedDates = bookedDates.toList().sorted()
        return@withContext if (bookedCount > 0) {
            val datesStr = sortedDates.joinToString(", ")
            val summary = localizedText(
                lang,
                "تم حجز $bookedCount وجبة تلقائياً ($datesStr)" + if (batchErrors.isNotEmpty()) " • مع ${batchErrors.size} خطأ" else "",
                "$bookedCount repas réservé(s) automatiquement ($datesStr)" + if (batchErrors.isNotEmpty()) " • ${batchErrors.size} erreur(s)" else "",
                "Auto-booked $bookedCount meal(s) ($datesStr)" + if (batchErrors.isNotEmpty()) " • ${batchErrors.size} error(s)" else ""
            )
            saveRunResult(encryptedCache, config, todayIso, summary, nowMillis)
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
            saveRunResult(encryptedCache, config, null, errSummary, nowMillis)
            showNotification(context, lang, errSummary, isError = true)
            MealAutoBookOutcome.Failed(errSummary)
        }
    }

    private fun isAuthError(failure: ProgresResult.Failure): Boolean =
        failure is ProgresResult.Failure.SessionExpired ||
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
        nowMillis: Long
    ) {
        val updated = current.copy(
            lastAutoBookDate = newLastDate ?: current.lastAutoBookDate,
            lastRunSummary = summary,
            lastRunTimestampMs = nowMillis
        )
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Daraja ONOU Auto-Booking",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Confirms automated ONOU meal reservations"
                }
                manager.createNotificationChannel(channel)
            }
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
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {
            // Never crash on notification issues
        }
    }
}
