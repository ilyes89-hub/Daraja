package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.AcademicTranscript
import com.example.api.AcademicYearDebt
import com.example.api.AnnualTranscriptSummary
import com.example.api.ContinuousAssessment
import com.example.api.CourseCoefficient
import com.example.api.CourseSession
import com.example.api.Enrollment
import com.example.api.ExamResult
import com.example.api.NotConfiguredError
import com.example.api.ProgresEndpoints
import com.example.api.StudentBasicInfo
import com.example.api.StudentDetailedInfo
import com.example.api.StudentDischarge
import com.example.api.StudentGroup
import com.example.i18n.AppLanguage
import com.example.network.NetworkFailureCategory
import com.example.network.NetworkTechnicalDetails
import com.example.network.ProgresApiClient
import com.example.network.ProgresResult
import com.example.notifications.GradeDiffEngine
import com.example.notifications.PeriodicGradeNotificationDispatcher
import com.example.security.EncryptedAcademicCache
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

enum class DarajaSubScreen {
    NONE,
    ESTIMATED_AVERAGE,
    ACADEMIC_DEBTS,
    ACADEMIC_DISCHARGE,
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

data class DarajaUiState(
    val isLoggedIn: Boolean = false,
    val isLoading: Boolean = false,
    val currentLoadingStep: String? = null,
    val isSigningIn: Boolean = false,
    val language: AppLanguage = AppLanguage.ARABIC,
    val isDarkTheme: Boolean = true,
    val isAppLocked: Boolean = false,
    val isPinConfigured: Boolean = false,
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
            language = AppLanguage.fromCode(encryptedCache.getLanguage()),
            isDarkTheme = encryptedCache.isDarkTheme(),
            isPinConfigured = encryptedCache.isLockEnabled(),
            isAppLocked = encryptedCache.isLockEnabled(),
            screenshotProtectionEnabled = encryptedCache.isScreenshotProtectionEnabled(),
            notificationsEnabled = encryptedCache.isNotificationsEnabled()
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

    init {
        if (encryptedCache.isLoggedIn()) {
            refreshAllOfficialData()
            startPeriodicBackgroundGradeCheck()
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
    }

    fun setDarkTheme(isDark: Boolean) {
        encryptedCache.setDarkTheme(isDark)
        _uiState.update { it.copy(isDarkTheme = isDark) }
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
        } else {
            periodicCheckJob?.cancel()
        }
    }

    fun openSubScreen(subScreen: DarajaSubScreen) {
        _uiState.update { it.copy(activeSubScreen = subScreen) }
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

    // --- App Lock & Background 60s Auto-Lock ---

    fun onAppBackgrounded() {
        backgroundTimestampMs = System.currentTimeMillis()
    }

    fun onAppForegrounded() {
        val bgTime = backgroundTimestampMs ?: return
        backgroundTimestampMs = null
        val elapsed = System.currentTimeMillis() - bgTime
        if (elapsed >= EncryptedAcademicCache.AUTO_LOCK_BACKGROUND_MS && encryptedCache.isLockEnabled()) {
            _uiState.update { it.copy(isAppLocked = true) }
        }
    }

    fun configurePinLock(pin: String) {
        if (pin.length == 4 && pin.all { it.isDigit() }) {
            encryptedCache.savePinHash(pin)
            _uiState.update { it.copy(isPinConfigured = true, isAppLocked = false) }
        }
    }

    fun disablePinLock() {
        encryptedCache.clearPinLock()
        _uiState.update { it.copy(isPinConfigured = false, isAppLocked = false) }
    }

    fun unlockWithPin(pin: String): Boolean {
        val valid = encryptedCache.verifyPin(pin)
        if (valid) {
            _uiState.update { it.copy(isAppLocked = false) }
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
                    _uiState.update {
                        it.copy(
                            isSigningIn = false,
                            isLoggedIn = true,
                            isLoading = true,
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
        encryptedCache.saveSelectedYear(enrollment.anneeAcademiqueId, enrollment.anneeAcademiqueCode)
        _uiState.update { it.copy(selectedEnrollment = enrollment, isLoading = true) }
        viewModelScope.launch(safeExceptionHandler) {
            val uuid = encryptedCache.getUuid() ?: return@launch
            loadEnrollmentScopedData(uuid, enrollment, notifyOnDiff = false)
            _uiState.update { it.copy(isLoading = false, currentLoadingStep = null) }
        }
    }

    fun refreshAllOfficialData(notifyOnDiff: Boolean = false) {
        val uuid = encryptedCache.getUuid()
        if (uuid.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    isLoggedIn = false,
                    isLoading = false,
                    activeBannerNotice = BannerNotice.SessionExpired
                )
            }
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
                        is ProgresResult.Success -> _uiState.update { it.copy(profileImageBase64 = imgRes.data) }
                        is ProgresResult.Failure -> Unit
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

                // Primary flow: Enrollments -> Grades, CC, Transcripts, Groups, Timetable
                launch {
                    val step = "enrollments (/infos/bac/{uuid}/dias)"
                    when (val enrollRes = apiClient.getStudentEnrollments(uuid)) {
                        is ProgresResult.Success -> {
                            val enrollments = enrollRes.data.sortedByDescending { it.anneeAcademiqueId }
                            val savedYearId = encryptedCache.getSelectedYearId()
                            val chosen = enrollments.firstOrNull { it.anneeAcademiqueId == savedYearId }
                                ?: enrollments.firstOrNull()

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
                    recordStepOutcome(step, StepStatus.SUCCESS, "${timeRes.data.size} session(s)", isPrimaryDataStep = false)
                }
                is ProgresResult.Failure -> {
                    recordStepOutcome(step, StepStatus.FAILED, timeRes.toDiagnosticReason(), timeRes.technicalDetails, isPrimaryDataStep = false)
                }
            }
        }
    }

    // --- Unverified Endpoint Invocations (Strictly Throw & Surface NotConfiguredError) ---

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

    fun attemptExamRoomScheduleFetch() {
        try {
            ProgresEndpoints.requireExamScheduleTimetableEndpoint()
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
        encryptedCache.wipeAllSessionAndAcademicData()
        _uiState.update {
            DarajaUiState(
                isLoggedIn = false,
                language = it.language,
                isDarkTheme = it.isDarkTheme,
                isPinConfigured = false,
                isAppLocked = false,
                screenshotProtectionEnabled = it.screenshotProtectionEnabled
            )
        }
    }

    private fun handleSessionExpired(failure: ProgresResult.Failure? = null) {
        encryptedCache.wipeAllSessionAndAcademicData()
        val notice = if (failure != null) {
            BannerNotice.ClassifiedFailure(
                userMessage = failure.toUserFacingMessage(),
                technicalDetails = failure.technicalDetails
            )
        } else {
            BannerNotice.SessionExpired
        }
        _uiState.update {
            it.copy(
                isLoggedIn = false,
                isLoading = false,
                loginErrorNotice = notice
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
