package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.AbsenceRecord
import com.example.api.AcademicTranscript
import com.example.api.AcademicYear
import com.example.api.AcademicYearDebt
import com.example.api.AccommodationInfo
import com.example.api.AnnualTranscriptSummary
import com.example.api.BusLine
import com.example.api.BusStartTime
import com.example.api.ContinuousAssessment
import com.example.api.CourseCoefficient
import com.example.api.CourseSession
import com.example.api.Enrollment
import com.example.api.ExamResult
import com.example.api.ExamScheduleItem
import com.example.api.FavoriteBusLine
import com.example.api.MealReservation
import com.example.api.NotConfiguredError
import com.example.api.OnouDepot
import com.example.api.ProgresEndpoints
import com.example.api.StudentBasicInfo
import com.example.api.StudentDetailedInfo
import com.example.api.StudentDischarge
import com.example.api.StudentGroup
import com.example.api.TransportStatus
import com.example.api.WilayaInscription
import com.example.i18n.AlgeriaWilayas
import com.example.i18n.AppLanguage
import com.example.meals.MealAutoBookConfig
import com.example.meals.MealAutoBookExecutor
import com.example.meals.MealAutoBookOutcome
import com.example.meals.MealAutoBookScheduler
import com.example.network.NetworkFailureCategory
import com.example.network.NetworkTechnicalDetails
import com.example.network.ProgresApiClient
import com.example.network.ProgresResult
import com.example.network.StudentMediaCache
import com.example.notifications.DarajaNotificationSound
import com.example.notifications.GradeDiffEngine
import com.example.notifications.NotificationSoundManager
import com.example.notifications.PeriodicGradeCheckScheduler
import com.example.notifications.PeriodicGradeNotificationDispatcher
import com.example.security.BiometricLockHelper
import com.example.security.EncryptedAcademicCache
import com.example.timetable.ClassReminderScheduler
import com.example.timetable.CustomTimetableEntry
import com.example.timetable.CustomTimetableStore
import com.example.transport.LocationAndGeocodingHelper
import com.example.transport.StudentGpsLocation
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DarajaAccentPalette
import com.example.widgets.DarajaWidgetSnapshotStore
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import org.json.JSONArray
import org.json.JSONObject

enum class DarajaSubScreen {
    NONE,
    STUDENT_CARD,
    MEALS,
    TRANSPORT,
    REGISTRATIONS,
    SCHOLARSHIP,
    FEEDBACK,
    ESTIMATED_AVERAGE,
    ACADEMIC_DEBTS,
    ACADEMIC_DISCHARGE,
    ABSENCES,
    ENROLLMENT_CERTIFICATE,
    OTHER_SERVICES,
    AI_ASSISTANT,
    DOCUMENT_WALLET,
    GRADES,
    EXAMS,
    TIMETABLE,
    SERVER_CONTRACT_AUDIT
}

enum class StepStatus {
    LOADING,
    SUCCESS,
    CACHED_OFFLINE,
    FAILED
}

data class SyncStepDiagnostic(
    val stepName: String,
    val status: StepStatus,
    val detail: String,
    val technicalDetails: NetworkTechnicalDetails? = null
)

sealed class BannerNotice {
    data object WrongCredentials : BannerNotice()
    data object SessionExpired : BannerNotice()
    data object NoNetwork : BannerNotice()
    data class ServerDown(val statusCode: Int?) : BannerNotice()
    data class SchemaMismatch(val endpoint: String) : BannerNotice()
    data class StepFailure(
        val stepSummary: String,
        val technicalDetails: NetworkTechnicalDetails? = null
    ) : BannerNotice()
    data class ClassifiedFailure(
        val userMessage: String,
        val technicalDetails: NetworkTechnicalDetails
    ) : BannerNotice()
    data class UnverifiedFeature(val featureName: String, val message: String) : BannerNotice()
}

/**
 * Read-only, isolated snapshot of a selected/past academic year so browsing older
 * transcripts, certificates, or absences never mutates the student's active year on Home.
 */
data class HistoricalYearSnapshot(
    val enrollment: Enrollment,
    val detailedInfo: StudentDetailedInfo? = null,
    val examResults: List<ExamResult> = emptyList(),
    val continuousAssessments: List<ContinuousAssessment> = emptyList(),
    val transcripts: List<AcademicTranscript> = emptyList(),
    val annualSummary: AnnualTranscriptSummary? = null,
    val absenceRecords: List<AbsenceRecord> = emptyList(),
    val absencesLastSyncedIso: String? = null,
    val isAbsencesStaleOffline: Boolean = false,
    val absencesServerEndpointMissing: Boolean = false,
    val absencesErrorMessage: String? = null
)

data class DarajaUiState(
    val isLoggedIn: Boolean = false,
    val isLoading: Boolean = false,
    val currentLoadingStep: String? = null,
    val isSigningIn: Boolean = false,
    val language: AppLanguage = AppLanguage.ARABIC,
    val isDarkTheme: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val accentPalette: DarajaAccentPalette = DarajaAccentPalette.EMERALD,
    val notificationSound: DarajaNotificationSound = DarajaNotificationSound.ASCENDING,
    val isAppLocked: Boolean = false,
    val isPinConfigured: Boolean = false,
    val pinFailedAttempts: Int = 0,
    val pinLockoutUntilMs: Long = 0L,
    val isBiometricLockEnabled: Boolean = false,
    val showBiometricOptInDialog: Boolean = false,
    val screenshotProtectionEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,

    // Global Error Boundary & Step Diagnostics
    val globalErrorBoundaryMessage: String? = null,
    val syncStepDiagnostics: List<SyncStepDiagnostic> = emptyList(),
    val stepFailureMessages: List<String> = emptyList(),

    // Login & Backoff
    val failedLoginAttempts: Int = 0,
    val loginBackoffRemainingSeconds: Int = 0,
    val loginErrorNotice: BannerNotice? = null,

    // Provenance & Sync Status
    val lastSyncedIso: String? = null,
    val isStaleOffline: Boolean = false,
    val activeBannerNotice: BannerNotice? = null,

    // Official Verbatim Data from PROGRES
    val basicInfo: StudentBasicInfo? = null,
    val detailedInfo: StudentDetailedInfo? = null,
    val profileImageBase64: String? = null,
    val institutionLogoBase64: String? = null,
    val photoFetchDebugNote: String? = null,
    val enrollments: List<Enrollment> = emptyList(),
    val selectedEnrollment: Enrollment? = null,
    val groups: List<StudentGroup> = emptyList(),
    val examResults: List<ExamResult> = emptyList(),
    val continuousAssessments: List<ContinuousAssessment> = emptyList(),
    val courseCoefficients: List<CourseCoefficient> = emptyList(),
    val transcripts: List<AcademicTranscript> = emptyList(),
    val annualSummary: AnnualTranscriptSummary? = null,
    val weeklySessions: List<CourseSession> = emptyList(),
    val academicDebts: List<AcademicYearDebt> = emptyList(),
    val studentDischarge: StudentDischarge? = null,

    // Digital Cards (Student / Residence / Transport)
    val studentUuid: String? = null,
    val currentAcademicYear: AcademicYear? = null,
    val wilayaInscription: WilayaInscription? = null,
    val accommodations: List<AccommodationInfo> = emptyList(),
    val transportStatusList: List<TransportStatus> = emptyList(),

    // Official Exam Schedule
    val examSchedule: List<ExamScheduleItem> = emptyList(),

    // Official Absences & Exclusions
    val absenceRecords: List<AbsenceRecord> = emptyList(),
    val isAbsencesLoading: Boolean = false,
    val absencesLastSyncedIso: String? = null,
    val isAbsencesStaleOffline: Boolean = false,
    val absencesServerEndpointMissing: Boolean = false,
    val absencesErrorMessage: String? = null,
    val hasLoadedAbsences: Boolean = false,

    // ONOU Meals & Reservations
    val onouDepots: List<OnouDepot> = emptyList(),
    val mealReservations: List<MealReservation> = emptyList(),
    val isMealsLoading: Boolean = false,
    val isMealSubmitting: Boolean = false,
    val mealFeedbackMessage: String? = null,
    val mealFeedbackIsError: Boolean = false,
    val mealsErrorMessage: String? = null,
    val mealAutoBookConfig: MealAutoBookConfig = MealAutoBookConfig(),
    val isAutoBookRunning: Boolean = false,
    val autoBookFeedbackMessage: String? = null,
    val autoBookFeedbackIsError: Boolean = false,

    // MyBus University Transport
    val busSearchResults: List<BusLine> = emptyList(),
    val selectedBusLine: BusLine? = null,
    val busStartTimes: List<BusStartTime> = emptyList(),
    val busStartsByLine: Map<String, List<BusStartTime>> = emptyMap(),
    val favoriteBusLines: List<FavoriteBusLine> = emptyList(),
    val isBusLoading: Boolean = false,
    val userLocation: StudentGpsLocation? = null,
    val isLocatingUser: Boolean = false,
    val locationErrorMessage: String? = null,
    val isTransportOffline: Boolean = false,
    val hydratedLinesCount: Int = 0,
    val totalLinesToHydrate: Int = 0,
    val liveBuses: List<com.example.api.LiveBusPosition> = emptyList(),

    // Grade Appeals
    val isAppealSubmitting: Boolean = false,
    val appealFeedbackMessage: String? = null,
    val appealFeedbackIsError: Boolean = false,

    // Custom Editable Weekly Timetable
    val customTimetableEntries: List<CustomTimetableEntry> = emptyList(),
    val preferCustomTimetable: Boolean = false,

    // Navigation & Background Check Info
    val activeSubScreen: DarajaSubScreen = DarajaSubScreen.NONE,
    val nextBackgroundCheckMinutes: Int = 45,
    val consecutiveBackgroundErrors: Int = 0
)

class DarajaViewModel(application: Application) : AndroidViewModel(application) {

    private val encryptedCache = EncryptedAcademicCache(application)
    private val apiClient = ProgresApiClient(application, encryptedCache)
    private val notificationDispatcher = PeriodicGradeNotificationDispatcher(application)
    private val backgroundCheckMutex = Mutex()

    private val _uiState = MutableStateFlow(
        DarajaUiState(
            isLoggedIn = encryptedCache.isLoggedIn(),
            studentUuid = encryptedCache.getUuid(),
            language = AppLanguage.fromCode(encryptedCache.getLanguage()),
            isDarkTheme = encryptedCache.isDarkTheme(),
            themeMode = AppThemeMode.fromCode(encryptedCache.getThemeMode()),
            accentPalette = DarajaAccentPalette.fromCode(encryptedCache.getAccentPaletteCode()),
            notificationSound = DarajaNotificationSound.fromKey(encryptedCache.getNotificationSoundKey()),
            profileImageBase64 = StudentMediaCache.loadStudentPhotoBase64(application, encryptedCache.getUuid()),
            institutionLogoBase64 = StudentMediaCache.loadUniversityLogoBase64(application, encryptedCache.getEstablishmentId()),
            customTimetableEntries = CustomTimetableStore.loadEntries(application),
            preferCustomTimetable = CustomTimetableStore.isPreferCustom(application),
            isPinConfigured = encryptedCache.isLockEnabled(),
            pinFailedAttempts = encryptedCache.getPinFailedAttempts(),
            pinLockoutUntilMs = encryptedCache.getPinLockoutUntilMs(),
            isBiometricLockEnabled = encryptedCache.isBiometricLockEnabled(),
            isAppLocked = encryptedCache.isLoggedIn() && (encryptedCache.isLockEnabled() || encryptedCache.isBiometricLockEnabled()),
            screenshotProtectionEnabled = encryptedCache.isScreenshotProtectionEnabled(),
            notificationsEnabled = encryptedCache.isNotificationsEnabled(),
            mealAutoBookConfig = MealAutoBookConfig.fromJson(encryptedCache.getMealAutoBookConfigJson()),
            favoriteBusLines = loadFavoriteBusLinesFromCache()
        )
    )
    val uiState: StateFlow<DarajaUiState> = _uiState.asStateFlow()

    /**
     * Global CoroutineExceptionHandler ensures no unhandled exception in any coroutine
     * can ever crash the UI or cause a blank screen.
     */
    private val safeExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        recordGlobalErrorBoundary(
            step = _uiState.value.currentLoadingStep ?: "Post-login sync",
            throwable = throwable
        )
    }

    private var backoffTimerJob: Job? = null
    private var periodicCheckJob: Job? = null
    private var backgroundTimestampMs: Long? = null
    private var isAwaitingSystemBiometric: Boolean = false

    init {
        pushTimetableWidgetSnapshot()
        if (encryptedCache.isLoggedIn()) {
            refreshAllOfficialData()
            startPeriodicBackgroundGradeCheck()
            if (encryptedCache.isNotificationsEnabled()) {
                PeriodicGradeCheckScheduler.scheduleNext(application)
            }
        }
    }

    fun recordGlobalErrorBoundary(step: String, throwable: Throwable) {
        val safeReason = ProgresApiClient.sanitizeDiagnosticMessage(
            "${throwable.javaClass.simpleName}: ${throwable.message ?: "Unexpected runtime failure"}"
        )
        val formatted = "Login OK → $step failed: $safeReason"
        _uiState.update {
            it.copy(
                isLoading = false,
                isSigningIn = false,
                globalErrorBoundaryMessage = formatted,
                activeBannerNotice = BannerNotice.StepFailure(formatted)
            )
        }
    }

    fun clearGlobalErrorBoundary() {
        _uiState.update { it.copy(globalErrorBoundaryMessage = null) }
    }

    fun setLanguage(lang: AppLanguage) {
        encryptedCache.setLanguage(lang.code)
        _uiState.update { it.copy(language = lang) }
        DarajaWidgetSnapshotStore.updateLanguage(getApplication(), lang)
    }

    fun setDarkTheme(isDark: Boolean) {
        val mode = if (isDark) AppThemeMode.DARK else AppThemeMode.LIGHT
        encryptedCache.setThemeMode(mode.code)
        _uiState.update { it.copy(isDarkTheme = isDark, themeMode = mode) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        encryptedCache.setThemeMode(mode.code)
        _uiState.update {
            it.copy(
                themeMode = mode,
                isDarkTheme = if (mode == AppThemeMode.SYSTEM) it.isDarkTheme else (mode == AppThemeMode.DARK)
            )
        }
    }

    fun setScreenshotProtectionEnabled(enabled: Boolean) {
        encryptedCache.setScreenshotProtectionEnabled(enabled)
        _uiState.update { it.copy(screenshotProtectionEnabled = enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        encryptedCache.setNotificationsEnabled(enabled)
        _uiState.update { it.copy(notificationsEnabled = enabled) }
        if (enabled && _uiState.value.isLoggedIn) {
            startPeriodicBackgroundGradeCheck()
            PeriodicGradeCheckScheduler.scheduleNext(getApplication())
        } else {
            periodicCheckJob?.cancel()
            PeriodicGradeCheckScheduler.cancel(getApplication())
        }
    }

    fun setAccentPalette(palette: DarajaAccentPalette) {
        encryptedCache.setAccentPaletteCode(palette.code)
        _uiState.update { it.copy(accentPalette = palette) }
    }

    fun setNotificationSound(sound: DarajaNotificationSound) {
        encryptedCache.setNotificationSoundKey(sound.key)
        NotificationSoundManager.ensureActiveChannel(
            context = getApplication(),
            sound = sound,
            cleanupObsolete = true
        )
        _uiState.update { it.copy(notificationSound = sound) }
    }

    fun setPreferCustomTimetable(preferCustom: Boolean) {
        CustomTimetableStore.setPreferCustom(getApplication(), preferCustom)
        _uiState.update { it.copy(preferCustomTimetable = preferCustom) }
        pushTimetableWidgetSnapshot()
    }

    fun saveCustomTimetableEntry(entry: CustomTimetableEntry) {
        val current = _uiState.value.customTimetableEntries.toMutableList()
        val idx = current.indexOfFirst { it.id == entry.id }
        if (idx >= 0) current[idx] = entry else current.add(entry)
        val sorted = current.sortedWith(compareBy({ CustomTimetableStore.daySortOrder(it.dayId) }, { it.startTime }))
        CustomTimetableStore.saveEntries(getApplication(), sorted)
        ClassReminderScheduler.schedule(getApplication(), entry)
        _uiState.update { it.copy(customTimetableEntries = sorted) }
        pushTimetableWidgetSnapshot()
    }

    fun deleteCustomTimetableEntry(entryId: String) {
        ClassReminderScheduler.cancel(getApplication(), entryId)
        val updated = _uiState.value.customTimetableEntries.filterNot { it.id == entryId }
        CustomTimetableStore.saveEntries(getApplication(), updated)
        _uiState.update { it.copy(customTimetableEntries = updated) }
        pushTimetableWidgetSnapshot()
    }

    fun replaceCustomTimetableEntries(entries: List<CustomTimetableEntry>) {
        val existing = _uiState.value.customTimetableEntries
        existing.forEach { ClassReminderScheduler.cancel(getApplication(), it.id) }
        val sorted = entries.sortedWith(
            compareBy({ CustomTimetableStore.daySortOrder(it.dayId) }, { it.startTime })
        )
        CustomTimetableStore.saveEntries(getApplication(), sorted)
        CustomTimetableStore.setPreferCustom(getApplication(), true)
        _uiState.update {
            it.copy(
                customTimetableEntries = sorted,
                preferCustomTimetable = true
            )
        }
        pushTimetableWidgetSnapshot()
    }

    fun toggleCustomClassReminder(entry: CustomTimetableEntry, enabled: Boolean) {
        saveCustomTimetableEntry(entry.copy(reminderEnabled = enabled))
    }

    fun openSubScreen(subScreen: DarajaSubScreen) {
        _uiState.update { it.copy(activeSubScreen = subScreen) }
        if (subScreen == DarajaSubScreen.ABSENCES && !_uiState.value.hasLoadedAbsences && !_uiState.value.isAbsencesLoading) {
            refreshAbsences()
        }
    }

    fun closeSubScreen() {
        _uiState.update { it.copy(activeSubScreen = DarajaSubScreen.NONE) }
    }

    fun dismissBannerNotice() {
        _uiState.update {
            it.copy(
                activeBannerNotice = null,
                loginErrorNotice = null,
                stepFailureMessages = emptyList()
            )
        }
    }

    // --- App Lock (Biometric + Optional PIN) ---

    fun isNetworkAvailable(): Boolean = apiClient.isNetworkAvailable()

    fun setAwaitingSystemBiometric(awaiting: Boolean) {
        isAwaitingSystemBiometric = awaiting
    }

    fun onAppBackgrounded() {
        if (isAwaitingSystemBiometric) return
        backgroundTimestampMs = System.currentTimeMillis()
    }

    fun onAppForegrounded() {
        if (isAwaitingSystemBiometric) return
        val bgTime = backgroundTimestampMs ?: return
        backgroundTimestampMs = null
        val elapsed = System.currentTimeMillis() - bgTime
        if (!_uiState.value.isLoggedIn) return
        if (encryptedCache.isBiometricLockEnabled()) {
            // Re-lock immediately when returning after leaving the app (1s debounce ignores transient dialogs)
            if (elapsed >= 1_000L) {
                _uiState.update { it.copy(isAppLocked = true) }
            }
        } else if (elapsed >= EncryptedAcademicCache.AUTO_LOCK_BACKGROUND_MS && encryptedCache.isLockEnabled()) {
            _uiState.update { it.copy(isAppLocked = true) }
        }
    }

    fun acceptBiometricOptIn() {
        encryptedCache.setBiometricPromptShown(true)
        encryptedCache.setBiometricLockEnabled(true)
        _uiState.update {
            it.copy(
                isBiometricLockEnabled = true,
                showBiometricOptInDialog = false
            )
        }
    }

    fun declineBiometricOptIn() {
        encryptedCache.setBiometricPromptShown(true)
        encryptedCache.setBiometricLockEnabled(false)
        _uiState.update {
            it.copy(
                isBiometricLockEnabled = false,
                showBiometricOptInDialog = false
            )
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        encryptedCache.setBiometricPromptShown(true)
        encryptedCache.setBiometricLockEnabled(enabled)
        _uiState.update { it.copy(isBiometricLockEnabled = enabled) }
    }

    fun unlockWithBiometricSuccess() {
        isAwaitingSystemBiometric = false
        backgroundTimestampMs = null
        encryptedCache.resetPinLockoutState()
        _uiState.update { it.copy(isAppLocked = false, pinFailedAttempts = 0, pinLockoutUntilMs = 0L) }
    }

    fun fallbackToPasswordLogin() {
        isAwaitingSystemBiometric = false
        backgroundTimestampMs = null
        wipeAllDataAndLogout()
    }

    fun configurePinLock(pin: String) {
        if (pin.length == 4 && pin.all { it.isDigit() }) {
            encryptedCache.savePinHash(pin)
            _uiState.update {
                it.copy(
                    isPinConfigured = true,
                    isAppLocked = false,
                    pinFailedAttempts = 0,
                    pinLockoutUntilMs = 0L
                )
            }
        }
    }

    fun disablePinLock() {
        encryptedCache.clearPinLock()
        _uiState.update {
            it.copy(
                isPinConfigured = false,
                isAppLocked = false,
                pinFailedAttempts = 0,
                pinLockoutUntilMs = 0L
            )
        }
    }

    fun unlockWithPin(pin: String): Boolean {
        val valid = encryptedCache.verifyPin(pin)
        if (valid) {
            _uiState.update {
                it.copy(isAppLocked = false, pinFailedAttempts = 0, pinLockoutUntilMs = 0L)
            }
        } else {
            _uiState.update {
                it.copy(
                    pinFailedAttempts = encryptedCache.getPinFailedAttempts(),
                    pinLockoutUntilMs = encryptedCache.getPinLockoutUntilMs()
                )
            }
        }
        return valid
    }

    // --- Authentication with Exponential Backoff ---

    fun login(username: String, password: String) {
        if (_uiState.value.loginBackoffRemainingSeconds > 0 || _uiState.value.isSigningIn) {
            return
        }
        val cleanUser = username.trim()
        if (cleanUser.isEmpty() || password.isEmpty()) {
            return
        }

        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update {
                it.copy(
                    isSigningIn = true,
                    loginErrorNotice = null,
                    globalErrorBoundaryMessage = null
                )
            }

            when (val res = apiClient.login(cleanUser, password)) {
                is ProgresResult.Success -> {
                    val shouldAskBiometric = !encryptedCache.hasBiometricPromptBeenShown() &&
                        BiometricLockHelper.canAuthenticate(getApplication())
                    _uiState.update {
                        it.copy(
                            isSigningIn = false,
                            isLoggedIn = true,
                            studentUuid = res.data.uuid,
                            isLoading = true,
                            showBiometricOptInDialog = shouldAskBiometric,
                            currentLoadingStep = "Login OK → loading student profile & enrollments...",
                            failedLoginAttempts = 0,
                            loginBackoffRemainingSeconds = 0,
                            lastSyncedIso = res.lastSyncedIso,
                            isStaleOffline = false,
                            loginErrorNotice = null,
                            syncStepDiagnostics = listOf(
                                SyncStepDiagnostic(
                                    stepName = "Authentication (/authentication/v1/)",
                                    status = StepStatus.SUCCESS,
                                    detail = "Login OK"
                                )
                            ),
                            stepFailureMessages = emptyList()
                        )
                    }
                    refreshAllOfficialData()
                    startPeriodicBackgroundGradeCheck()
                    if (encryptedCache.isNotificationsEnabled()) {
                        PeriodicGradeCheckScheduler.scheduleNext(getApplication())
                    }
                }
                is ProgresResult.Failure -> {
                    val isWrongCreds = res is ProgresResult.Failure.WrongCredentials
                    val attempts = if (isWrongCreds) _uiState.value.failedLoginAttempts + 1 else _uiState.value.failedLoginAttempts
                    val backoffMs = if (isWrongCreds) EncryptedAcademicCache.calculateLoginBackoffMs(attempts) else 0L
                    val notice = mapFailureToNotice("Authentication (/authentication/v1/)", res)
                    _uiState.update {
                        it.copy(
                            isSigningIn = false,
                            failedLoginAttempts = attempts,
                            loginBackoffRemainingSeconds = (backoffMs / 1000L).toInt(),
                            loginErrorNotice = notice
                        )
                    }
                    if (backoffMs > 0L) {
                        startBackoffCountdown((backoffMs / 1000L).toInt())
                    }
                }
            }
        }
    }

    private fun startBackoffCountdown(seconds: Int) {
        backoffTimerJob?.cancel()
        backoffTimerJob = viewModelScope.launch(safeExceptionHandler) {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _uiState.update { it.copy(loginBackoffRemainingSeconds = remaining) }
            }
        }
    }

    // --- Fetching & Validating Official PROGRES Data with Step-by-Step Diagnostics ---

    private fun recordStepOutcome(
        stepLabel: String,
        status: StepStatus,
        detail: String,
        technicalDetails: NetworkTechnicalDetails? = null,
        isPrimaryDataStep: Boolean = true
    ) {
        _uiState.update { state ->
            val updatedList = state.syncStepDiagnostics
                .filterNot { it.stepName == stepLabel } +
                SyncStepDiagnostic(
                    stepName = stepLabel,
                    status = status,
                    detail = detail,
                    technicalDetails = technicalDetails
                )

            val updatedFailures = if (status == StepStatus.FAILED && isPrimaryDataStep) {
                val msg = "Login OK → loading $stepLabel failed: $detail"
                (state.stepFailureMessages + msg).distinct()
            } else {
                state.stepFailureMessages
            }

            val firstTechDetails = updatedList.firstOrNull { it.technicalDetails != null }?.technicalDetails
            val updatedBanner = if (updatedFailures.isNotEmpty()) {
                BannerNotice.StepFailure(
                    stepSummary = updatedFailures.joinToString("\n"),
                    technicalDetails = technicalDetails ?: firstTechDetails
                )
            } else {
                state.activeBannerNotice
            }

            state.copy(
                syncStepDiagnostics = updatedList,
                stepFailureMessages = updatedFailures,
                activeBannerNotice = updatedBanner
            )
        }
    }

    fun selectEnrollment(enrollment: Enrollment) {
        val current = resolveCurrentEnrollment(_uiState.value.enrollments)
        if (current != null && enrollment.id != current.id) {
            // Never overwrite the student's active/current academic year when browsing past years.
            return
        }
        encryptedCache.saveSelectedYear(enrollment.anneeAcademiqueId, enrollment.anneeAcademiqueCode)
        _uiState.update { it.copy(selectedEnrollment = enrollment, isLoading = true) }
        viewModelScope.launch(safeExceptionHandler) {
            val uuid = encryptedCache.getUuid() ?: return@launch
            loadEnrollmentScopedData(uuid, enrollment, notifyOnDiff = false)
            _uiState.update { it.copy(isLoading = false, currentLoadingStep = null) }
            pushWidgetSnapshot()
        }
    }

    /**
     * Resolves the student's actual current/latest enrollment.
     * Prefers matching `currentAcademicYear` when loaded; otherwise falls back to the highest
     * `anneeAcademiqueId` (newest enrollment year).
     */
    fun resolveCurrentEnrollment(
        enrollments: List<Enrollment>,
        currentYear: AcademicYear? = _uiState.value.currentAcademicYear
    ): Enrollment? {
        if (enrollments.isEmpty()) return null
        val sorted = enrollments.sortedByDescending { it.anneeAcademiqueId }
        return currentYear?.let { yr ->
            sorted.firstOrNull { it.anneeAcademiqueId == yr.id || it.anneeAcademiqueCode == yr.code }
        } ?: sorted.firstOrNull()
    }

    /**
     * Loads a past/selected academic year strictly into an isolated snapshot without mutating
     * `_uiState.selectedEnrollment`, `_uiState.transcripts`, Home GPA, or `encryptedCache`.
     */
    suspend fun fetchHistoricalYearSnapshot(enrollment: Enrollment): HistoricalYearSnapshot {
        val uuid = encryptedCache.getUuid() ?: _uiState.value.studentUuid
        if (uuid.isNullOrBlank()) {
            return HistoricalYearSnapshot(enrollment = enrollment)
        }
        val cardId = enrollment.id
        return coroutineScope {
            val detDeferred = async { apiClient.getStudentDetailedInfo(uuid, enrollment.anneeAcademiqueId) }
            val exDeferred = async { apiClient.getExamResults(cardId) }
            val ccDeferred = async { apiClient.getContinuousAssessments(cardId) }
            val trDeferred = async { apiClient.getAcademicTranscripts(uuid, cardId) }
            val annDeferred = async { apiClient.getAnnualTranscriptSummary(uuid, cardId) }

            val detRes = detDeferred.await()
            val exRes = exDeferred.await()
            val ccRes = ccDeferred.await()
            val trRes = trDeferred.await()
            val annRes = annDeferred.await()

            HistoricalYearSnapshot(
                enrollment = enrollment,
                detailedInfo = (detRes as? ProgresResult.Success)?.data,
                examResults = (exRes as? ProgresResult.Success)?.data.orEmpty(),
                continuousAssessments = (ccRes as? ProgresResult.Success)?.data.orEmpty(),
                transcripts = (trRes as? ProgresResult.Success)?.data.orEmpty(),
                annualSummary = (annRes as? ProgresResult.Success)?.data?.firstOrNull()
            )
        }
    }

    /**
     * Loads `StudentDetailedInfo` for an older enrollment without modifying global state.
     */
    suspend fun fetchHistoricalDetailedInfo(enrollment: Enrollment): StudentDetailedInfo? {
        val uuid = encryptedCache.getUuid() ?: _uiState.value.studentUuid
        if (uuid.isNullOrBlank()) return null
        return (apiClient.getStudentDetailedInfo(uuid, enrollment.anneeAcademiqueId) as? ProgresResult.Success)?.data
    }

    /**
     * Loads absences/exclusions for an older enrollment strictly into an isolated snapshot.
     */
    suspend fun fetchHistoricalAbsencesSnapshot(enrollment: Enrollment): HistoricalYearSnapshot {
        val uuid = encryptedCache.getUuid() ?: _uiState.value.studentUuid
        if (uuid.isNullOrBlank()) {
            return HistoricalYearSnapshot(
                enrollment = enrollment,
                absencesErrorMessage = when (_uiState.value.language) {
                    AppLanguage.ARABIC -> "لا يوجد تسجيل جامعي نشط حالياً."
                    AppLanguage.FRENCH -> "Aucune inscription universitaire active."
                    AppLanguage.ENGLISH -> "No active university registration found."
                }
            )
        }
        return when (val absRes = apiClient.getStudentAbsences(uuid, enrollment.id)) {
            is ProgresResult.Success -> HistoricalYearSnapshot(
                enrollment = enrollment,
                absenceRecords = absRes.data.records,
                absencesLastSyncedIso = absRes.lastSyncedIso,
                isAbsencesStaleOffline = absRes.isStaleOffline,
                absencesServerEndpointMissing = absRes.data.serverEndpointMissing,
                absencesErrorMessage = null
            )
            is ProgresResult.Failure -> {
                if (absRes is ProgresResult.Failure.SessionExpired) {
                    handleSessionExpired(absRes)
                }
                val fallbackMsg = when (_uiState.value.language) {
                    AppLanguage.ARABIC -> "تعذّر تحديث الغيابات الآن. يمكنك المحاولة مجدداً."
                    AppLanguage.FRENCH -> "Impossible d'actualiser les absences pour le moment."
                    AppLanguage.ENGLISH -> "Could not refresh absences right now. Please try again."
                }
                HistoricalYearSnapshot(
                    enrollment = enrollment,
                    absencesErrorMessage = absRes.toDiagnosticReason().ifBlank { fallbackMsg }
                )
            }
        }
    }

    fun refreshAllOfficialData(notifyOnDiff: Boolean = false) {
        val uuid = encryptedCache.getUuid()
        if (uuid.isNullOrBlank()) {
            handleSessionExpired()
            return
        }

        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    currentLoadingStep = "Login OK → loading student profile & enrollments...",
                    activeBannerNotice = null,
                    stepFailureMessages = emptyList(),
                    syncStepDiagnostics = listOf(
                        SyncStepDiagnostic(
                            stepName = "Authentication (/authentication/v1/)",
                            status = StepStatus.SUCCESS,
                            detail = "Login OK"
                        )
                    )
                )
            }

            // Launch independent profile, photo, debts, and discharge calls concurrently
            // while fetching enrollments so nothing blocks the main grades/transcripts flow!
            coroutineScope {
                launch {
                    val step = "student profile (/infos/bac/{uuid}/individu)"
                    when (val basicRes = apiClient.getStudentBasicInfo(uuid)) {
                        is ProgresResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    basicInfo = basicRes.data,
                                    lastSyncedIso = basicRes.lastSyncedIso,
                                    isStaleOffline = it.isStaleOffline || basicRes.isStaleOffline
                                )
                            }
                            recordStepOutcome(
                                stepLabel = step,
                                status = if (basicRes.isStaleOffline) StepStatus.CACHED_OFFLINE else StepStatus.SUCCESS,
                                detail = "OK"
                            )
                        }
                        is ProgresResult.Failure -> {
                            if (basicRes is ProgresResult.Failure.SessionExpired) {
                                handleSessionExpired(basicRes)
                            } else {
                                recordStepOutcome(step, StepStatus.FAILED, basicRes.toDiagnosticReason(), basicRes.technicalDetails)
                            }
                        }
                    }
                }

                launch {
                    when (val imgRes = apiClient.getStudentProfileImage(uuid)) {
                        is ProgresResult.Success -> _uiState.update {
                            it.copy(profileImageBase64 = imgRes.data, photoFetchDebugNote = null)
                        }
                        is ProgresResult.Failure -> _uiState.update {
                            it.copy(photoFetchDebugNote = imgRes.toDiagnosticReason())
                        }
                    }
                }

                launch {
                    val etabId = encryptedCache.getEstablishmentId()
                    if (etabId != null && etabId > 0) {
                        when (val logoRes = apiClient.getInstitutionLogo(etabId)) {
                            is ProgresResult.Success -> _uiState.update { it.copy(institutionLogoBase64 = logoRes.data) }
                            is ProgresResult.Failure -> Unit
                        }
                    }
                }

                launch {
                    val step = "academic debts (/infos/dettes/{uuid})"
                    when (val debtsRes = apiClient.getStudentDebts(uuid)) {
                        is ProgresResult.Success -> {
                            _uiState.update { it.copy(academicDebts = debtsRes.data) }
                            recordStepOutcome(step, StepStatus.SUCCESS, "${debtsRes.data.size} year(s)", isPrimaryDataStep = false)
                        }
                        is ProgresResult.Failure -> {
                            recordStepOutcome(step, StepStatus.FAILED, debtsRes.toDiagnosticReason(), isPrimaryDataStep = false)
                        }
                    }
                }

                launch {
                    val step = "academic discharge (/qitus)"
                    when (val disRes = apiClient.getStudentDischarge(uuid)) {
                        is ProgresResult.Success -> {
                            _uiState.update { it.copy(studentDischarge = disRes.data.firstOrNull()) }
                            recordStepOutcome(step, StepStatus.SUCCESS, "OK", isPrimaryDataStep = false)
                        }
                        is ProgresResult.Failure -> {
                            recordStepOutcome(step, StepStatus.FAILED, disRes.toDiagnosticReason(), isPrimaryDataStep = false)
                        }
                    }
                }

                launch {
                    apiClient.fetchConfiguration()
                }

                launch {
                    when (val yrRes = apiClient.getCurrentAcademicYear()) {
                        is ProgresResult.Success -> _uiState.update { it.copy(currentAcademicYear = yrRes.data) }
                        is ProgresResult.Failure -> Unit
                    }
                }

                launch {
                    when (val accRes = apiClient.getAccommodationRequests(uuid)) {
                        is ProgresResult.Success -> {
                            _uiState.update { it.copy(accommodations = accRes.data) }
                            val ctx = resolveOnouContext()
                            if (ctx != null) encryptedCache.saveOnouContext(ctx.second, ctx.third)
                        }
                        is ProgresResult.Failure -> Unit
                    }
                }

                // Primary flow: Enrollments -> Grades, CC, Transcripts, Groups, Timetable
                launch {
                    val step = "enrollments (/infos/bac/{uuid}/dias)"
                    when (val enrollRes = apiClient.getStudentEnrollments(uuid)) {
                        is ProgresResult.Success -> {
                            val enrollments = enrollRes.data.sortedByDescending { it.anneeAcademiqueId }
                            // Always keep the main app pinned to the student's actual current/latest enrollment.
                            val chosen = resolveCurrentEnrollment(enrollments)
                            if (chosen != null) {
                                encryptedCache.saveSelectedYear(chosen.anneeAcademiqueId, chosen.anneeAcademiqueCode)
                            }

                            _uiState.update {
                                it.copy(
                                    enrollments = enrollments,
                                    selectedEnrollment = chosen,
                                    lastSyncedIso = enrollRes.lastSyncedIso,
                                    isStaleOffline = it.isStaleOffline || enrollRes.isStaleOffline,
                                    currentLoadingStep = "Login OK → loading grades, transcripts & schedule..."
                                )
                            }
                            recordStepOutcome(
                                stepLabel = step,
                                status = if (enrollRes.isStaleOffline) StepStatus.CACHED_OFFLINE else StepStatus.SUCCESS,
                                detail = "${enrollments.size} enrollment(s) loaded"
                            )
                            if (chosen != null) {
                                loadEnrollmentScopedData(uuid, chosen, notifyOnDiff)
                            }
                        }
                        is ProgresResult.Failure -> {
                            if (enrollRes is ProgresResult.Failure.SessionExpired) {
                                handleSessionExpired(enrollRes)
                            } else {
                                recordStepOutcome(step, StepStatus.FAILED, enrollRes.toDiagnosticReason(), enrollRes.technicalDetails)
                            }
                        }
                    }
                }
            }

            _uiState.update { it.copy(isLoading = false, currentLoadingStep = null) }
            pushWidgetSnapshot()
        }
    }

    private suspend fun loadEnrollmentScopedData(
        uuid: String,
        enrollment: Enrollment,
        notifyOnDiff: Boolean
    ) = coroutineScope {
        val cardId = enrollment.id
        val previousExams = _uiState.value.examResults
        val previousCcs = _uiState.value.continuousAssessments
        val previousTranscripts = _uiState.value.transcripts

        // Run all enrollment-scoped endpoints in parallel so slow endpoints never block grades
        launch {
            val step = "registration details (/anneeAcademique/{id}/dia)"
            when (val detRes = apiClient.getStudentDetailedInfo(uuid, enrollment.anneeAcademiqueId)) {
                is ProgresResult.Success -> {
                    _uiState.update { it.copy(detailedInfo = detRes.data) }
                    recordStepOutcome(step, StepStatus.SUCCESS, "OK", isPrimaryDataStep = false)
                }
                is ProgresResult.Failure -> {
                    recordStepOutcome(step, StepStatus.FAILED, detRes.toDiagnosticReason(), isPrimaryDataStep = false)
                }
            }
        }

        launch {
            val step = "groups & sections (/infos/dia/{cardId}/groups)"
            when (val grpRes = apiClient.getStudentGroups(cardId)) {
                is ProgresResult.Success -> {
                    _uiState.update { it.copy(groups = grpRes.data) }
                    recordStepOutcome(step, StepStatus.SUCCESS, "${grpRes.data.size} group(s)", isPrimaryDataStep = false)
                }
                is ProgresResult.Failure -> {
                    recordStepOutcome(step, StepStatus.FAILED, grpRes.toDiagnosticReason(), isPrimaryDataStep = false)
                }
            }
        }

        launch {
            val step = "exam grades (/noteExamens)"
            when (val exRes = apiClient.getExamResults(cardId)) {
                is ProgresResult.Success -> {
                    if (notifyOnDiff && !exRes.isStaleOffline && previousExams.isNotEmpty()) {
                        val diffs = GradeDiffEngine.diffExamResults(previousExams, exRes.data)
                        notificationDispatcher.dispatchNotifications(diffs, _uiState.value.language.code)
                    }
                    _uiState.update {
                        it.copy(
                            examResults = exRes.data,
                            lastSyncedIso = exRes.lastSyncedIso,
                            isStaleOffline = it.isStaleOffline || exRes.isStaleOffline
                        )
                    }
                    recordStepOutcome(
                        stepLabel = step,
                        status = if (exRes.isStaleOffline) StepStatus.CACHED_OFFLINE else StepStatus.SUCCESS,
                        detail = "${exRes.data.size} module(s)"
                    )
                }
                is ProgresResult.Failure -> {
                    if (exRes is ProgresResult.Failure.SessionExpired) {
                        handleSessionExpired(exRes)
                    } else {
                        recordStepOutcome(step, StepStatus.FAILED, exRes.toDiagnosticReason(), exRes.technicalDetails)
                    }
                }
            }
        }

        launch {
            val step = "continuous assessments (/notesCC)"
            when (val ccRes = apiClient.getContinuousAssessments(cardId)) {
                is ProgresResult.Success -> {
                    if (notifyOnDiff && !ccRes.isStaleOffline && previousCcs.isNotEmpty()) {
                        val diffs = GradeDiffEngine.diffContinuousAssessments(previousCcs, ccRes.data)
                        notificationDispatcher.dispatchNotifications(diffs, _uiState.value.language.code)
                    }
                    _uiState.update { it.copy(continuousAssessments = ccRes.data) }
                    recordStepOutcome(
                        stepLabel = step,
                        status = if (ccRes.isStaleOffline) StepStatus.CACHED_OFFLINE else StepStatus.SUCCESS,
                        detail = "${ccRes.data.size} item(s)"
                    )
                }
                is ProgresResult.Failure -> {
                    recordStepOutcome(step, StepStatus.FAILED, ccRes.toDiagnosticReason(), ccRes.technicalDetails)
                }
            }
        }

        launch {
            if (enrollment.ouvertureOffreFormationId > 0 && enrollment.niveauId > 0) {
                val step = "subject coefficients (/Coefficients)"
                when (val coeffRes = apiClient.getCourseCoefficients(enrollment.ouvertureOffreFormationId, enrollment.niveauId)) {
                    is ProgresResult.Success -> {
                        _uiState.update { it.copy(courseCoefficients = coeffRes.data) }
                        recordStepOutcome(step, StepStatus.SUCCESS, "${coeffRes.data.size} subject(s)", isPrimaryDataStep = false)
                    }
                    is ProgresResult.Failure -> {
                        recordStepOutcome(step, StepStatus.FAILED, coeffRes.toDiagnosticReason(), coeffRes.technicalDetails, isPrimaryDataStep = false)
                    }
                }
            }
        }

        launch {
            val step = "semester transcripts (/periode/bilans)"
            when (val trRes = apiClient.getAcademicTranscripts(uuid, cardId)) {
                is ProgresResult.Success -> {
                    if (notifyOnDiff && !trRes.isStaleOffline && previousTranscripts.isNotEmpty()) {
                        val diffs = GradeDiffEngine.diffTranscripts(previousTranscripts, trRes.data)
                        notificationDispatcher.dispatchNotifications(diffs, _uiState.value.language.code)
                    }
                    _uiState.update { it.copy(transcripts = trRes.data) }
                    recordStepOutcome(
                        stepLabel = step,
                        status = if (trRes.isStaleOffline) StepStatus.CACHED_OFFLINE else StepStatus.SUCCESS,
                        detail = "${trRes.data.size} semester(s)"
                    )
                }
                is ProgresResult.Failure -> {
                    recordStepOutcome(step, StepStatus.FAILED, trRes.toDiagnosticReason(), trRes.technicalDetails)
                }
            }
        }

        launch {
            val step = "annual summary (/annuel/bilan)"
            when (val annRes = apiClient.getAnnualTranscriptSummary(uuid, cardId)) {
                is ProgresResult.Success -> {
                    _uiState.update { it.copy(annualSummary = annRes.data.firstOrNull()) }
                    recordStepOutcome(step, StepStatus.SUCCESS, "OK", isPrimaryDataStep = false)
                }
                is ProgresResult.Failure -> {
                    recordStepOutcome(step, StepStatus.FAILED, annRes.toDiagnosticReason(), annRes.technicalDetails, isPrimaryDataStep = false)
                }
            }
        }

        launch {
            val step = "weekly timetable (/seanceEmploi)"
            when (val timeRes = apiClient.getWeeklyTimetable(cardId)) {
                is ProgresResult.Success -> {
                    _uiState.update { it.copy(weeklySessions = timeRes.data) }
                    pushTimetableWidgetSnapshot()
                    recordStepOutcome(step, StepStatus.SUCCESS, "${timeRes.data.size} session(s)", isPrimaryDataStep = false)
                }
                is ProgresResult.Failure -> {
                    recordStepOutcome(step, StepStatus.FAILED, timeRes.toDiagnosticReason(), timeRes.technicalDetails, isPrimaryDataStep = false)
                }
            }
        }

        launch {
            when (val wRes = apiClient.getWilayaInscription(cardId)) {
                is ProgresResult.Success -> {
                    _uiState.update { it.copy(wilayaInscription = wRes.data) }
                    val ctx = resolveOnouContext()
                    if (ctx != null) encryptedCache.saveOnouContext(ctx.second, ctx.third)
                }
                is ProgresResult.Failure -> Unit
            }
        }

        launch {
            when (val tRes = apiClient.getTransportStatus(uuid, cardId)) {
                is ProgresResult.Success -> _uiState.update { it.copy(transportStatusList = tRes.data) }
                is ProgresResult.Failure -> Unit
            }
        }

        launch {
            if (enrollment.ouvertureOffreFormationId > 0 && enrollment.niveauId > 0) {
                val step = "exam schedule (/infos/Examens)"
                when (val schedRes = apiClient.getExamSchedule(enrollment.ouvertureOffreFormationId, enrollment.niveauId)) {
                    is ProgresResult.Success -> {
                        _uiState.update { it.copy(examSchedule = schedRes.data) }
                        recordStepOutcome(step, StepStatus.SUCCESS, "${schedRes.data.size} exam(s)", isPrimaryDataStep = false)
                    }
                    is ProgresResult.Failure -> {
                        recordStepOutcome(step, StepStatus.FAILED, schedRes.toDiagnosticReason(), schedRes.technicalDetails, isPrimaryDataStep = false)
                    }
                }
            }
        }

        launch {
            fetchAbsencesForEnrollment(uuid = uuid, diaId = cardId)
        }
    }

    fun refreshAbsences() {
        val uuid = encryptedCache.getUuid() ?: _uiState.value.studentUuid
        val diaId = _uiState.value.selectedEnrollment?.id
        if (uuid.isNullOrBlank() || diaId == null) {
            _uiState.update {
                it.copy(
                    isAbsencesLoading = false,
                    hasLoadedAbsences = true,
                    absencesErrorMessage = if (_uiState.value.language == AppLanguage.ARABIC) {
                        "لا يوجد تسجيل جامعي نشط حالياً."
                    } else if (_uiState.value.language == AppLanguage.FRENCH) {
                        "Aucune inscription universitaire active."
                    } else {
                        "No active university registration found."
                    }
                )
            }
            return
        }
        viewModelScope.launch(safeExceptionHandler) {
            fetchAbsencesForEnrollment(uuid = uuid, diaId = diaId)
        }
    }

    private suspend fun fetchAbsencesForEnrollment(uuid: String, diaId: Int) {
        val step = "absences & exclusions (/infos/bac/{uuid}/dias/{diaId}/absences)"
        _uiState.update {
            it.copy(
                isAbsencesLoading = true,
                absencesErrorMessage = null
            )
        }
        when (val absRes = apiClient.getStudentAbsences(uuid, diaId)) {
            is ProgresResult.Success -> {
                _uiState.update {
                    it.copy(
                        absenceRecords = absRes.data.records,
                        isAbsencesLoading = false,
                        absencesLastSyncedIso = absRes.lastSyncedIso,
                        isAbsencesStaleOffline = absRes.isStaleOffline,
                        absencesServerEndpointMissing = absRes.data.serverEndpointMissing,
                        absencesErrorMessage = null,
                        hasLoadedAbsences = true
                    )
                }
                recordStepOutcome(
                    stepLabel = step,
                    status = if (absRes.isStaleOffline) StepStatus.CACHED_OFFLINE else StepStatus.SUCCESS,
                    detail = "${absRes.data.records.size} record(s)",
                    isPrimaryDataStep = false
                )
            }
            is ProgresResult.Failure -> {
                if (absRes is ProgresResult.Failure.SessionExpired) {
                    handleSessionExpired(absRes)
                }
                val fallbackMsg = when (_uiState.value.language) {
                    AppLanguage.ARABIC -> "تعذّر تحديث الغيابات الآن. يمكنك المحاولة مجدداً."
                    AppLanguage.FRENCH -> "Impossible d'actualiser les absences pour le moment."
                    AppLanguage.ENGLISH -> "Could not refresh absences right now. Please try again."
                }
                _uiState.update {
                    it.copy(
                        isAbsencesLoading = false,
                        absencesErrorMessage = fallbackMsg,
                        hasLoadedAbsences = true
                    )
                }
                recordStepOutcome(
                    stepLabel = step,
                    status = StepStatus.FAILED,
                    detail = absRes.toDiagnosticReason(),
                    isPrimaryDataStep = false
                )
            }
        }
    }

    // --- Unverified Endpoint Invocations ---

    fun attemptTranscriptPdfDownload() {
        try {
            ProgresEndpoints.requireTranscriptPdfEndpoint()
        } catch (e: NotConfiguredError) {
            _uiState.update {
                it.copy(
                    activeBannerNotice = BannerNotice.UnverifiedFeature(
                        featureName = e.featureName,
                        message = e.message
                    )
                )
            }
        }
    }

    fun refreshExamSchedule() {
        val enrollment = _uiState.value.selectedEnrollment ?: return
        if (enrollment.ouvertureOffreFormationId <= 0 || enrollment.niveauId <= 0) return
        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update { it.copy(isLoading = true) }
            when (val schedRes = apiClient.getExamSchedule(enrollment.ouvertureOffreFormationId, enrollment.niveauId)) {
                is ProgresResult.Success -> _uiState.update { it.copy(examSchedule = schedRes.data) }
                is ProgresResult.Failure -> Unit
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    // --- Grade Appeals ---

    fun submitGradeAppeal(category: String, diaId: Int, mcId: Int, motif: String) {
        val cleanMotif = motif.trim()
        if (cleanMotif.isEmpty() || _uiState.value.isAppealSubmitting) return
        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update {
                it.copy(isAppealSubmitting = true, appealFeedbackMessage = null, appealFeedbackIsError = false)
            }
            when (apiClient.submitGradeAppeal(category, diaId, mcId, cleanMotif)) {
                is ProgresResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isAppealSubmitting = false,
                            appealFeedbackMessage = "appeal_ok",
                            appealFeedbackIsError = false
                        )
                    }
                    val uuid = encryptedCache.getUuid()
                    val enroll = _uiState.value.selectedEnrollment
                    if (!uuid.isNullOrBlank() && enroll != null) {
                        loadEnrollmentScopedData(uuid, enroll, notifyOnDiff = false)
                    }
                }
                is ProgresResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isAppealSubmitting = false,
                            appealFeedbackMessage = "appeal_err",
                            appealFeedbackIsError = true
                        )
                    }
                }
            }
        }
    }

    fun clearAppealFeedback() {
        _uiState.update { it.copy(appealFeedbackMessage = null, appealFeedbackIsError = false) }
    }

    // --- ONOU Meals & Reservations ---

    private fun todayAlgeriaIso(): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        sdf.timeZone = java.util.TimeZone.getTimeZone("GMT+1")
        return sdf.format(java.util.Date())
    }

    private fun pickMatchingAccommodation(): AccommodationInfo? {
        val list = _uiState.value.accommodations
        if (list.isEmpty()) return null
        val targetAnneeId = _uiState.value.selectedEnrollment?.anneeAcademiqueId
        if (targetAnneeId != null && targetAnneeId > 0) {
            list.firstOrNull { it.idAnneeAcademique == targetAnneeId }?.let { return it }
        }
        return list.lastOrNull { !it.idResidance.isNullOrBlank() } ?: list.last()
    }

    private fun resolveOnouContext(): Triple<String, String?, String?>? {
        val uuid = encryptedCache.getUuid() ?: return null
        val acc = pickMatchingAccommodation()
        val (savedWilaya, savedResidence) = encryptedCache.getOnouContext()
        val wilaya = _uiState.value.wilayaInscription?.wilayaCode
            ?: acc?.wilayaId
            ?: acc?.wilayaCode
            ?: savedWilaya
        val residence = acc?.idResidance ?: acc?.residenceCode ?: savedResidence
        if (!wilaya.isNullOrBlank() || !residence.isNullOrBlank()) {
            encryptedCache.saveOnouContext(wilaya, residence)
        }
        return Triple(uuid, wilaya, residence)
    }

    private fun formatOnouFailure(stage: String, failure: ProgresResult.Failure): String {
        val detail = failure.technicalDetails.diagnosticSummary
        return if (failure.technicalDetails.httpStatusCode != null && detail.startsWith("HTTP ")) {
            "$stage: $detail"
        } else {
            val status = failure.technicalDetails.httpStatusCode?.let { "HTTP $it" } ?: failure.technicalDetails.category.name
            "$stage ($status): $detail"
        }
    }

    private fun enrichReservationsWithDepots(
        reservations: List<MealReservation>,
        depots: List<OnouDepot>
    ): List<MealReservation> {
        val today = todayAlgeriaIso()
        val depotById = depots.associateBy { it.idDepot }
        return reservations
            .filter { it.dateReserve.length >= 10 && it.dateReserve >= today }
            .map { res ->
                val matched = res.idDepot?.let { depotById[it] }
                if (matched == null) {
                    res
                } else {
                    res.copy(
                        depotName = res.depotName ?: matched.name,
                        depotNameAr = res.depotNameAr ?: matched.nameAr ?: matched.name,
                        depotNameFr = res.depotNameFr ?: matched.nameFr ?: matched.name
                    )
                }
            }
            .sortedWith(compareBy({ it.dateReserve }, { it.menuType }))
    }

    private fun isOnouAuthFailure(result: ProgresResult.Failure): Boolean {
        return result is ProgresResult.Failure.SessionExpired ||
            (result is ProgresResult.Failure.HttpStatusError && (result.statusCode == 401 || result.statusCode == 403))
    }

    private suspend fun ensureOnouToken(
        uuid: String,
        wilaya: String?,
        residence: String?,
        progresToken: String,
        forceRefresh: Boolean = false
    ): Pair<String?, ProgresResult.Failure?> {
        if (forceRefresh) {
            encryptedCache.clearOnouToken()
        } else {
            encryptedCache.getOnouToken()?.takeIf { it.isNotBlank() }?.let { return it to null }
        }
        if (wilaya.isNullOrBlank() && residence.isNullOrBlank()) {
            return null to null
        }
        return when (val loginRes = apiClient.loginOnou(uuid, wilaya, residence, progresToken)) {
            is ProgresResult.Success -> loginRes.data to null
            is ProgresResult.Failure -> null to loginRes
        }
    }

    fun loadMealsData() {
        val progresToken = encryptedCache.getToken() ?: run {
            _uiState.update { it.copy(mealsErrorMessage = "Missing PROGRES session token") }
            return
        }
        val ctx = resolveOnouContext() ?: run {
            _uiState.update { it.copy(mealsErrorMessage = "Missing student UUID") }
            return
        }
        val (uuid, wilaya, residence) = ctx
        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update { it.copy(isMealsLoading = true, mealsErrorMessage = null) }
            val errors = mutableListOf<String>()
            val hasWilayaOrResidence = !wilaya.isNullOrBlank() || !residence.isNullOrBlank()
            if (!hasWilayaOrResidence) {
                errors.add("Missing PROGRES data: wilaya=—, residence=—")
            }

            val cachedBeforeLoad = encryptedCache.getOnouToken()?.takeIf { it.isNotBlank() }
            val (onouToken, loginErr) = ensureOnouToken(uuid, wilaya, residence, progresToken)
            if (loginErr != null) {
                errors.add(formatOnouFailure("ONOU login", loginErr))
            }
            // Allow force-refresh inside GETs only if we didn't just call loginpwebetu in this cycle
            val allowRefreshOn401 = hasWilayaOrResidence && cachedBeforeLoad != null && loginErr == null

            var loadedDepots = _uiState.value.onouDepots
            var loadedReservations = _uiState.value.mealReservations
            var reservationsLoadedOk = false

            coroutineScope {
                launch {
                    val (dRes, dLoginErr) = apiClient.getOnouDepots(
                        uuid = uuid,
                        wilaya = wilaya,
                        residence = residence,
                        progresToken = progresToken,
                        onouToken = onouToken,
                        allowForceRefresh = allowRefreshOn401
                    )
                    if (dLoginErr != null) {
                        errors.add(formatOnouFailure("ONOU login", dLoginErr))
                    }
                    when (dRes) {
                        is ProgresResult.Success -> loadedDepots = dRes.data
                        is ProgresResult.Failure -> errors.add(formatOnouFailure("Restaurants", dRes))
                    }
                }
                launch {
                    val (rRes, rLoginErr) = apiClient.getOnouReservations(
                        uuid = uuid,
                        wilaya = wilaya,
                        residence = residence,
                        progresToken = progresToken,
                        onouToken = onouToken,
                        allowForceRefresh = allowRefreshOn401
                    )
                    if (rLoginErr != null) {
                        errors.add(formatOnouFailure("ONOU login", rLoginErr))
                    }
                    when (rRes) {
                        is ProgresResult.Success -> {
                            loadedReservations = rRes.data
                            reservationsLoadedOk = true
                        }
                        is ProgresResult.Failure -> errors.add(formatOnouFailure("Reservations", rRes))
                    }
                }
            }

            val latestAutoBookConfig = MealAutoBookConfig.fromJson(encryptedCache.getMealAutoBookConfigJson())
            _uiState.update {
                it.copy(
                    onouDepots = loadedDepots,
                    mealReservations = enrichReservationsWithDepots(loadedReservations, loadedDepots),
                    mealAutoBookConfig = latestAutoBookConfig,
                    isMealsLoading = false,
                    mealsErrorMessage = errors.distinct().takeIf { list -> list.isNotEmpty() }?.joinToString("\n")
                )
            }
            pushWidgetSnapshot(mealsLoaded = if (reservationsLoadedOk) true else null)
        }
    }

    fun reserveMeals(meals: List<Triple<String, Int, Int>>) {
        if (meals.isEmpty() || _uiState.value.isMealSubmitting) return
        val progresToken = encryptedCache.getToken() ?: return
        val ctx = resolveOnouContext() ?: return
        val (uuid, wilaya, residence) = ctx
        if (wilaya.isNullOrBlank() && residence.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    mealsErrorMessage = "Missing PROGRES data: wilaya=—, residence=—",
                    mealFeedbackMessage = "meal_err",
                    mealFeedbackIsError = true
                )
            }
            return
        }
        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update { it.copy(isMealSubmitting = true, mealFeedbackMessage = null, mealFeedbackIsError = false, mealsErrorMessage = null) }
            val (onouToken, loginErr) = ensureOnouToken(uuid, wilaya, residence, progresToken)
            if (onouToken.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        isMealSubmitting = false,
                        mealFeedbackMessage = "meal_err",
                        mealFeedbackIsError = true,
                        mealsErrorMessage = loginErr?.let { e -> formatOnouFailure("ONOU login", e) } ?: "ONOU login failed"
                    )
                }
                return@launch
            }
            var res = apiClient.reserveMeals(uuid, wilaya, residence, progresToken, onouToken, meals)
            if (res is ProgresResult.Failure && isOnouAuthFailure(res)) {
                val (refreshed, _) = ensureOnouToken(uuid, wilaya, residence, progresToken, forceRefresh = true)
                if (!refreshed.isNullOrBlank()) {
                    res = apiClient.reserveMeals(uuid, wilaya, residence, progresToken, refreshed, meals)
                }
            }
            when (res) {
                is ProgresResult.Success -> {
                    _uiState.update {
                        it.copy(isMealSubmitting = false, mealFeedbackMessage = "meal_reserved", mealFeedbackIsError = false)
                    }
                    loadMealsData()
                }
                is ProgresResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMealSubmitting = false,
                            mealFeedbackMessage = "meal_err",
                            mealFeedbackIsError = true,
                            mealsErrorMessage = formatOnouFailure("Reserve meal", res)
                        )
                    }
                }
            }
        }
    }

    fun cancelMealReservation(reservationId: String) {
        if (_uiState.value.isMealSubmitting) return
        val progresToken = encryptedCache.getToken() ?: return
        val ctx = resolveOnouContext() ?: return
        val (uuid, wilaya, residence) = ctx
        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update { it.copy(isMealSubmitting = true, mealFeedbackMessage = null, mealFeedbackIsError = false, mealsErrorMessage = null) }
            val (onouToken, loginErr) = ensureOnouToken(uuid, wilaya, residence, progresToken)
            if (onouToken.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        isMealSubmitting = false,
                        mealFeedbackMessage = "meal_err",
                        mealFeedbackIsError = true,
                        mealsErrorMessage = loginErr?.let { e -> formatOnouFailure("ONOU login", e) } ?: "ONOU login failed"
                    )
                }
                return@launch
            }
            var res = apiClient.cancelMealReservation(reservationId, uuid, wilaya, residence, progresToken, onouToken)
            if (res is ProgresResult.Failure && isOnouAuthFailure(res)) {
                val (refreshed, _) = ensureOnouToken(uuid, wilaya, residence, progresToken, forceRefresh = true)
                if (!refreshed.isNullOrBlank()) {
                    res = apiClient.cancelMealReservation(reservationId, uuid, wilaya, residence, progresToken, refreshed)
                }
            }
            when (res) {
                is ProgresResult.Success -> {
                    _uiState.update {
                        it.copy(isMealSubmitting = false, mealFeedbackMessage = "meal_cancelled", mealFeedbackIsError = false)
                    }
                    loadMealsData()
                }
                is ProgresResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMealSubmitting = false,
                            mealFeedbackMessage = "meal_err",
                            mealFeedbackIsError = true,
                            mealsErrorMessage = formatOnouFailure("Cancel meal", res)
                        )
                    }
                }
            }
        }
    }

    fun clearMealFeedback() {
        _uiState.update { it.copy(mealFeedbackMessage = null, mealFeedbackIsError = false) }
    }

    // --- Smart Weekly Meal Auto-Booking ---

    fun updateMealAutoBookConfig(config: MealAutoBookConfig) {
        val persisted = MealAutoBookConfig.fromJson(encryptedCache.getMealAutoBookConfigJson())
        val merged = config.copy(
            lastAutoBookDate = persisted.lastAutoBookDate ?: config.lastAutoBookDate,
            lastRunSummary = persisted.lastRunSummary ?: config.lastRunSummary,
            lastRunTimestampMs = maxOf(persisted.lastRunTimestampMs, config.lastRunTimestampMs),
            lastBookedDates = if (persisted.lastBookedDates.isNotEmpty()) persisted.lastBookedDates else config.lastBookedDates,
            retryDateIso = if (config.enabled) persisted.retryDateIso else null,
            retryCountToday = if (config.enabled) persisted.retryCountToday else 0,
            runLog = if (persisted.runLog.isNotEmpty()) persisted.runLog else config.runLog
        )
        encryptedCache.saveMealAutoBookConfigJson(merged.toJson())
        if (merged.enabled) {
            MealAutoBookScheduler.scheduleNext(getApplication(), merged)
        } else {
            MealAutoBookScheduler.cancel(getApplication())
        }
        _uiState.update { it.copy(mealAutoBookConfig = merged) }
    }

    /**
     * Persists enabled weekdays + chosen booking time, schedules AlarmManager,
     * and runs a smart immediate check for currently eligible upcoming dates (today + 1..3)
     * without double-booking already reserved meals.
     */
    fun applyAutoBookDaysAndCheckNow(config: MealAutoBookConfig) {
        val persisted = MealAutoBookConfig.fromJson(encryptedCache.getMealAutoBookConfigJson())
        val merged = config.copy(
            enabled = true,
            lastAutoBookDate = persisted.lastAutoBookDate ?: config.lastAutoBookDate,
            lastRunSummary = persisted.lastRunSummary ?: config.lastRunSummary,
            lastRunTimestampMs = maxOf(persisted.lastRunTimestampMs, config.lastRunTimestampMs),
            lastBookedDates = if (persisted.lastBookedDates.isNotEmpty()) persisted.lastBookedDates else config.lastBookedDates,
            retryDateIso = null,
            retryCountToday = 0,
            runLog = if (persisted.runLog.isNotEmpty()) persisted.runLog else config.runLog
        )
        encryptedCache.saveMealAutoBookConfigJson(merged.toJson())
        MealAutoBookScheduler.scheduleNext(getApplication(), merged)
        _uiState.update { it.copy(mealAutoBookConfig = merged) }

        if (_uiState.value.isAutoBookRunning) return
        val ctx = resolveOnouContext()
        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update {
                it.copy(
                    isAutoBookRunning = true,
                    autoBookFeedbackMessage = null,
                    autoBookFeedbackIsError = false
                )
            }
            val outcome = com.example.meals.MealAutoBookReceiver.runBookingTask(
                context = getApplication(),
                trigger = MealAutoBookExecutor.TRIGGER_AUTO,
                forceManual = false,
                wilayaOverride = ctx?.second,
                residenceOverride = ctx?.third
            )
            val refreshedCfg = MealAutoBookConfig.fromJson(encryptedCache.getMealAutoBookConfigJson())
            when (outcome) {
                is MealAutoBookOutcome.Booked -> {
                    _uiState.update {
                        it.copy(
                            isAutoBookRunning = false,
                            mealAutoBookConfig = refreshedCfg,
                            autoBookFeedbackMessage = outcome.summaryText,
                            autoBookFeedbackIsError = outcome.partialErrors.isNotEmpty()
                        )
                    }
                    loadMealsData()
                }
                is MealAutoBookOutcome.NothingToBook -> {
                    _uiState.update {
                        it.copy(
                            isAutoBookRunning = false,
                            mealAutoBookConfig = refreshedCfg,
                            autoBookFeedbackMessage = outcome.summaryText,
                            autoBookFeedbackIsError = false
                        )
                    }
                }
                is MealAutoBookOutcome.SkippedAlreadyRanToday -> {
                    _uiState.update {
                        it.copy(
                            isAutoBookRunning = false,
                            mealAutoBookConfig = refreshedCfg,
                            autoBookFeedbackMessage = "تم حفظ الأيام وجدولة الحجز التلقائي بنجاح",
                            autoBookFeedbackIsError = false
                        )
                    }
                }
                is MealAutoBookOutcome.Failed -> {
                    _uiState.update {
                        it.copy(
                            isAutoBookRunning = false,
                            mealAutoBookConfig = refreshedCfg,
                            autoBookFeedbackMessage = outcome.errorMessage,
                            autoBookFeedbackIsError = true
                        )
                    }
                }
            }
        }
    }

    fun runAutoBookMealsNow() {
        if (_uiState.value.isAutoBookRunning) return
        val ctx = resolveOnouContext()
        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update {
                it.copy(
                    isAutoBookRunning = true,
                    autoBookFeedbackMessage = null,
                    autoBookFeedbackIsError = false
                )
            }
            val outcome = com.example.meals.MealAutoBookReceiver.runBookingTask(
                context = getApplication(),
                trigger = MealAutoBookExecutor.TRIGGER_MANUAL,
                forceManual = true,
                wilayaOverride = ctx?.second,
                residenceOverride = ctx?.third
            )
            val refreshedCfg = MealAutoBookConfig.fromJson(encryptedCache.getMealAutoBookConfigJson())
            when (outcome) {
                is MealAutoBookOutcome.Booked -> {
                    _uiState.update {
                        it.copy(
                            isAutoBookRunning = false,
                            mealAutoBookConfig = refreshedCfg,
                            autoBookFeedbackMessage = outcome.summaryText,
                            autoBookFeedbackIsError = outcome.partialErrors.isNotEmpty()
                        )
                    }
                    loadMealsData()
                }
                is MealAutoBookOutcome.NothingToBook -> {
                    _uiState.update {
                        it.copy(
                            isAutoBookRunning = false,
                            mealAutoBookConfig = refreshedCfg,
                            autoBookFeedbackMessage = outcome.summaryText,
                            autoBookFeedbackIsError = false
                        )
                    }
                }
                is MealAutoBookOutcome.SkippedAlreadyRanToday -> {
                    val skippedMsg = when (_uiState.value.language) {
                        AppLanguage.ARABIC -> "تم تنفيذ الحجز التلقائي اليوم (${outcome.dateIso})"
                        AppLanguage.FRENCH -> "Déjà exécuté aujourd'hui (${outcome.dateIso})"
                        AppLanguage.ENGLISH -> "Already ran today (${outcome.dateIso})"
                    }
                    _uiState.update {
                        it.copy(
                            isAutoBookRunning = false,
                            mealAutoBookConfig = refreshedCfg,
                            autoBookFeedbackMessage = skippedMsg,
                            autoBookFeedbackIsError = false
                        )
                    }
                }
                is MealAutoBookOutcome.Failed -> {
                    _uiState.update {
                        it.copy(
                            isAutoBookRunning = false,
                            mealAutoBookConfig = refreshedCfg,
                            autoBookFeedbackMessage = outcome.errorMessage,
                            autoBookFeedbackIsError = true
                        )
                    }
                }
            }
        }
    }

    // --- MyBus University Transport ---

    fun setLocationPermissionDenied() {
        val msg = when (_uiState.value.language) {
            AppLanguage.ARABIC -> "تم رفض إذن الموقع. تم استخدام الولاية المسجلة كبديل."
            AppLanguage.FRENCH -> "Permission de localisation refusée. Utilisation de votre wilaya."
            AppLanguage.ENGLISH -> "Location permission denied. Falling back to your wilaya."
        }
        _uiState.update { it.copy(isLocatingUser = false, locationErrorMessage = msg) }
        autoSuggestBusByWilaya()
    }

    fun locateUserAndLoadAllBusLines() {
        if (_uiState.value.isLocatingUser) return
        val fallbackWilayaCode = _uiState.value.wilayaInscription?.wilayaCode
            ?: pickMatchingAccommodation()?.wilayaId
            ?: pickMatchingAccommodation()?.wilayaCode
        val isOnline = apiClient.isNetworkAvailable()

        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update {
                it.copy(
                    isLocatingUser = true,
                    isBusLoading = true,
                    locationErrorMessage = null,
                    isTransportOffline = !isOnline,
                    hydratedLinesCount = 0,
                    totalLinesToHydrate = 0
                )
            }

            val loc = LocationAndGeocodingHelper.fetchCurrentLocationAndPlace(
                context = getApplication(),
                fallbackWilayaCode = fallbackWilayaCode
            )
            if (loc != null) {
                _uiState.update { it.copy(userLocation = loc) }
            } else {
                val fallbackMsg = when (_uiState.value.language) {
                    AppLanguage.ARABIC -> "تعذر تحديد GPS حالياً، تم جلب خطوط ولايتك المسجلة."
                    AppLanguage.FRENCH -> "GPS indisponible, recherche par votre wilaya."
                    AppLanguage.ENGLISH -> "GPS unavailable right now; searching by your wilaya."
                }
                _uiState.update { it.copy(locationErrorMessage = fallbackMsg) }
            }

            val queries = linkedSetOf<String>()
            loc?.communeFr?.takeIf { it.isNotBlank() }?.let { queries.add(it) }
            loc?.communeAr?.takeIf { it.isNotBlank() }?.let { queries.add(it) }
            (loc?.wilayaFr ?: AlgeriaWilayas.resolveName(fallbackWilayaCode, isArabic = false))
                ?.takeIf { it.isNotBlank() }?.let { queries.add(it) }
            (loc?.wilayaAr ?: AlgeriaWilayas.resolveName(fallbackWilayaCode, isArabic = true))
                ?.takeIf { it.isNotBlank() }?.let { queries.add(it) }
            _uiState.value.selectedEnrollment?.llEtablissementLatin
                ?.takeIf { it.isNotBlank() }?.let { queries.add(it) }
            _uiState.value.selectedEnrollment?.llEtablissementArabe
                ?.takeIf { it.isNotBlank() }?.let { queries.add(it) }
            if (queries.isEmpty()) queries.add("Alger")

            val dedupedById = linkedMapOf<String, BusLine>()
            for (q in queries) {
                when (val res = apiClient.searchBusLines(q)) {
                    is ProgresResult.Success -> {
                        for (line in res.data) {
                            dedupedById.putIfAbsent(line.id, line)
                        }
                    }
                    is ProgresResult.Failure -> Unit
                }
            }

            val allLines = dedupedById.values.toList()
            _uiState.update {
                it.copy(
                    busSearchResults = allLines,
                    isLocatingUser = false,
                    totalLinesToHydrate = allLines.size,
                    hydratedLinesCount = 0
                )
            }

            hydrateAllBusStartsAndGeocode(
                lines = allLines,
                wilayaHint = loc?.wilayaFr ?: AlgeriaWilayas.resolveName(fallbackWilayaCode, isArabic = false)
            )
            _uiState.update { it.copy(isBusLoading = false) }
        }
    }

    private suspend fun hydrateAllBusStartsAndGeocode(
        lines: List<BusLine>,
        wilayaHint: String?
    ) = coroutineScope {
        val startsSemaphore = kotlinx.coroutines.sync.Semaphore(3)
        var completedCount = 0

        // Hydrate paginated departure times for ALL lines (no cap of 8) with concurrency max 3
        lines.forEach { line ->
            launch {
                val startsRes = startsSemaphore.let { sem ->
                    sem.acquire()
                    try {
                        apiClient.getAllBusStarts(line.id, maxPages = 5)
                    } finally {
                        sem.release()
                    }
                }
                completedCount += 1
                if (startsRes is ProgresResult.Success) {
                    _uiState.update { st ->
                        val updatedMap = st.busStartsByLine + (line.id to startsRes.data)
                        st.copy(
                            busStartsByLine = updatedMap,
                            busStartTimes = if (st.selectedBusLine?.id == line.id) startsRes.data else st.busStartTimes,
                            hydratedLinesCount = completedCount
                        )
                    }
                } else {
                    _uiState.update { it.copy(hydratedLinesCount = completedCount) }
                }
            }
        }

        // Lazily geocode lines missing origin/destination coordinates via Nominatim (cached locally)
        launch {
            val missing = lines.filter { it.originLat == null || it.originLng == null || (it.endStation != null && (it.destLat == null || it.destLng == null)) }
            for (line in missing.take(25)) {
                var oLat = line.originLat
                var oLng = line.originLng
                var dLat = line.destLat
                var dLng = line.destLng
                val originText = line.startStation ?: line.stops.firstOrNull() ?: line.name.substringBefore("-").trim()
                val destText = line.endStation ?: line.stops.lastOrNull() ?: line.name.substringAfter("-", "").trim()

                if ((oLat == null || oLng == null) && originText.length >= 2) {
                    LocationAndGeocodingHelper.geocodePlaceWithCache(encryptedCache, originText, wilayaHint)?.let {
                        oLat = it.lat
                        oLng = it.lng
                    }
                }
                if ((dLat == null || dLng == null) && destText.length >= 2 && destText != originText) {
                    LocationAndGeocodingHelper.geocodePlaceWithCache(encryptedCache, destText, wilayaHint)?.let {
                        dLat = it.lat
                        dLng = it.lng
                    }
                }

                if (oLat != line.originLat || oLng != line.originLng || dLat != line.destLat || dLng != line.destLng) {
                    _uiState.update { st ->
                        val updated = st.busSearchResults.map { existing ->
                            if (existing.id == line.id) {
                                existing.copy(
                                    originLat = oLat,
                                    originLng = oLng,
                                    destLat = dLat,
                                    destLng = dLng
                                )
                            } else existing
                        }
                        st.copy(
                            busSearchResults = updated,
                            selectedBusLine = if (st.selectedBusLine?.id == line.id) {
                                st.selectedBusLine.copy(originLat = oLat, originLng = oLng, destLat = dLat, destLng = dLng)
                            } else st.selectedBusLine
                        )
                    }
                }
            }
        }
    }

    fun searchBusLines(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val isOnline = apiClient.isNetworkAvailable()
        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update { it.copy(isBusLoading = true, isTransportOffline = !isOnline) }
            when (val res = apiClient.searchBusLines(clean)) {
                is ProgresResult.Success -> {
                    val lines = res.data.distinctBy { it.id }
                    _uiState.update {
                        it.copy(
                            busSearchResults = lines,
                            totalLinesToHydrate = lines.size,
                            hydratedLinesCount = 0
                        )
                    }
                    val wCode = _uiState.value.wilayaInscription?.wilayaCode
                        ?: pickMatchingAccommodation()?.wilayaId
                        ?: pickMatchingAccommodation()?.wilayaCode
                    hydrateAllBusStartsAndGeocode(
                        lines = lines,
                        wilayaHint = AlgeriaWilayas.resolveName(wCode, isArabic = false)
                    )
                }
                is ProgresResult.Failure -> _uiState.update { it.copy(busSearchResults = emptyList()) }
            }
            _uiState.update { it.copy(isBusLoading = false) }
        }
    }

    fun autoSuggestBusByWilaya() {
        val isAr = _uiState.value.language == AppLanguage.ARABIC
        val wCode = _uiState.value.wilayaInscription?.wilayaCode
            ?: pickMatchingAccommodation()?.wilayaId
            ?: pickMatchingAccommodation()?.wilayaCode
        val query = AlgeriaWilayas.resolveName(wCode, isArabic = false)
            ?: _uiState.value.wilayaInscription?.let { if (isAr) it.wilayaLabelAr else it.wilayaLabelFr }
            ?: _uiState.value.selectedEnrollment?.let { if (isAr) it.llEtablissementArabe ?: it.llEtablissementLatin else it.llEtablissementLatin ?: it.llEtablissementArabe }
            ?: "Alger"
        searchBusLines(query)
    }

    fun selectBusLine(line: BusLine) {
        val cachedStarts = _uiState.value.busStartsByLine[line.id].orEmpty()
        _uiState.update {
            it.copy(
                selectedBusLine = line,
                isBusLoading = cachedStarts.isEmpty(),
                busStartTimes = cachedStarts
            )
        }
        viewModelScope.launch(safeExceptionHandler) {
            when (val res = apiClient.getAllBusStarts(line.id, maxPages = 5)) {
                is ProgresResult.Success -> _uiState.update {
                    it.copy(
                        busStartTimes = res.data,
                        busStartsByLine = it.busStartsByLine + (line.id to res.data)
                    )
                }
                is ProgresResult.Failure -> if (cachedStarts.isEmpty()) {
                    _uiState.update { it.copy(busStartTimes = emptyList()) }
                }
            }
            _uiState.update { it.copy(isBusLoading = false) }
        }
    }

    fun refreshLiveBusPositions() {
        val state = _uiState.value
        val targetLines = buildList {
            state.selectedBusLine?.id?.let { add(it) }
            state.busSearchResults.map { it.id }.filter { it !in this }.take(3).forEach { add(it) }
        }.take(4)
        if (targetLines.isEmpty()) {
            if (state.liveBuses.isNotEmpty()) {
                _uiState.update { it.copy(liveBuses = emptyList()) }
            }
            return
        }
        viewModelScope.launch(safeExceptionHandler) {
            val isOnline = apiClient.isNetworkAvailable()
            if (!isOnline) {
                _uiState.update { it.copy(isTransportOffline = true, liveBuses = emptyList()) }
                return@launch
            }
            val collected = mutableListOf<com.example.api.LiveBusPosition>()
            for (lineId in targetLines) {
                collected.addAll(apiClient.getLiveBusPositions(lineId))
            }
            val distinct = collected.distinctBy { "${it.lineId}_${it.busId}" }
            _uiState.update {
                it.copy(
                    liveBuses = distinct,
                    isTransportOffline = false
                )
            }
        }
    }

    fun toggleFavoriteBusLine(line: BusLine) {
        val current = _uiState.value.favoriteBusLines.toMutableList()
        val existingIdx = current.indexOfFirst { it.id == line.id }
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
        } else {
            current.add(FavoriteBusLine(line.id, line.name, line.startStation, line.endStation))
        }
        saveFavoriteBusLinesToCache(current)
        _uiState.update { it.copy(favoriteBusLines = current) }
    }

    private fun saveFavoriteBusLinesToCache(list: List<FavoriteBusLine>) {
        val arr = JSONArray()
        for (fav in list) {
            arr.put(
                JSONObject().apply {
                    put("id", fav.id)
                    put("name", fav.name)
                    if (!fav.startStation.isNullOrBlank()) put("start", fav.startStation)
                    if (!fav.endStation.isNullOrBlank()) put("end", fav.endStation)
                }
            )
        }
        encryptedCache.saveFavoriteBusLinesJson(arr.toString())
    }

    private fun loadFavoriteBusLinesFromCache(): List<FavoriteBusLine> {
        val raw = encryptedCache.getFavoriteBusLinesJson() ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        FavoriteBusLine(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            startStation = o.optString("start").takeIf { it.isNotBlank() },
                            endStation = o.optString("end").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    // --- Periodic Background Check (30-60 min with jitter + exponential backoff, no parallel bursts) ---

    private fun startPeriodicBackgroundGradeCheck() {
        periodicCheckJob?.cancel()
        if (!_uiState.value.notificationsEnabled) return

        periodicCheckJob = viewModelScope.launch(safeExceptionHandler) {
            while (_uiState.value.isLoggedIn && _uiState.value.notificationsEnabled) {
                val delayMs = GradeDiffEngine.computeNextCheckDelayMs(
                    consecutiveServerErrors = _uiState.value.consecutiveBackgroundErrors
                )
                _uiState.update {
                    it.copy(nextBackgroundCheckMinutes = (delayMs / 60_000L).toInt().coerceAtLeast(30))
                }
                delay(delayMs)
                runSingleFlightGradeCheck()
            }
        }
    }

    fun triggerManualGradeCheck() {
        viewModelScope.launch(safeExceptionHandler) {
            runSingleFlightGradeCheck()
        }
    }

    private suspend fun runSingleFlightGradeCheck() {
        if (!backgroundCheckMutex.tryLock()) return
        try {
            val uuid = encryptedCache.getUuid() ?: return
            val enrollment = _uiState.value.selectedEnrollment ?: return
            loadEnrollmentScopedData(uuid, enrollment, notifyOnDiff = true)
            _uiState.update { it.copy(consecutiveBackgroundErrors = 0) }
        } catch (_: Exception) {
            _uiState.update {
                it.copy(consecutiveBackgroundErrors = it.consecutiveBackgroundErrors + 1)
            }
        } finally {
            backgroundCheckMutex.unlock()
        }
    }

    // --- Wipe All Data & Logout ---

    fun wipeAllDataAndLogout() {
        periodicCheckJob?.cancel()
        backoffTimerJob?.cancel()
        PeriodicGradeCheckScheduler.cancel(getApplication())
        MealAutoBookScheduler.cancel(getApplication())
        com.example.meals.MealAutoBookDiagnostics.clearOfflineRetry(getApplication())
        com.example.meals.MealAutoBookDiagnostics.clearNextAlarm(getApplication())
        com.example.background.DarajaBackgroundHelper.clearOnLogout(getApplication())
        com.example.ai.DarajaAiStore.clearAllOnLogout(getApplication())
        com.example.wallet.StudentWalletStore.clearAllOnLogout(getApplication())
        StudentMediaCache.clearAll(getApplication())
        encryptedCache.wipeAllSessionAndAcademicData()
        DarajaWidgetSnapshotStore.clearOnLogout(getApplication())
        _uiState.update {
            DarajaUiState(
                isLoggedIn = false,
                language = it.language,
                isDarkTheme = it.isDarkTheme,
                themeMode = it.themeMode,
                accentPalette = it.accentPalette,
                notificationSound = it.notificationSound,
                customTimetableEntries = it.customTimetableEntries,
                preferCustomTimetable = it.preferCustomTimetable,
                isPinConfigured = false,
                isBiometricLockEnabled = false,
                showBiometricOptInDialog = false,
                isAppLocked = false,
                screenshotProtectionEnabled = it.screenshotProtectionEnabled
            )
        }
    }

    /**
     * Explicit user action when tapping "Refresh Login" on the non-destructive
     * session-expired banner. Opens Login while preserving theme, language, and
     * custom timetable settings.
     */
    fun openReloginFromExpiredBanner() {
        _uiState.update {
            it.copy(
                isLoggedIn = false,
                isLoading = false,
                activeBannerNotice = null,
                loginErrorNotice = BannerNotice.SessionExpired
            )
        }
    }

    /**
     * Non-destructive HTTP 401 handler:
     * Keeps all locally cached academic data, widgets, and auto-booking configuration intact,
     * and shows a polite "Session expired — tap to refresh login" banner instead of abruptly
     * kicking the user out to Login or wiping their cache.
     */
    private fun handleSessionExpired(failure: ProgresResult.Failure? = null) {
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                currentLoadingStep = null,
                activeBannerNotice = BannerNotice.SessionExpired,
                isStaleOffline = true
            )
        }
        runCatching {
            com.example.background.DarajaBackgroundHelper.recordLastBackgroundRun(
                context = getApplication(),
                source = "session",
                status = "expired_${failure?.technicalDetails?.httpStatusCode ?: 401}",
                isError = true
            )
        }
    }

    private fun pushWidgetSnapshot(mealsLoaded: Boolean? = null) {
        val state = _uiState.value
        runCatching {
            DarajaWidgetSnapshotStore.saveSnapshot(
                context = getApplication(),
                isLoggedIn = state.isLoggedIn,
                language = state.language,
                examSchedule = state.examSchedule,
                weeklySessions = state.weeklySessions,
                customTimetableEntries = state.customTimetableEntries,
                preferCustomTimetable = state.preferCustomTimetable,
                mealReservations = state.mealReservations,
                mealsLoaded = mealsLoaded,
                examResults = state.examResults
            )
        }
    }

    private fun pushTimetableWidgetSnapshot() {
        val state = _uiState.value
        runCatching {
            DarajaWidgetSnapshotStore.saveTimetableSnapshot(
                context = getApplication(),
                language = state.language,
                weeklySessions = state.weeklySessions,
                customTimetableEntries = state.customTimetableEntries,
                preferCustomTimetable = state.preferCustomTimetable
            )
        }
    }

    private fun mapFailureToNotice(stepName: String, failure: ProgresResult.Failure): BannerNotice {
        return BannerNotice.ClassifiedFailure(
            userMessage = failure.toUserFacingMessage(),
            technicalDetails = failure.technicalDetails
        )
    }
}
