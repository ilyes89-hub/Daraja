package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AuroraBackground
import com.example.ui.components.DarajaTab
import com.example.ui.components.FloatingGlassBottomNav
import com.example.ui.components.GlobalErrorBoundaryScreen
import com.example.ui.screens.AcademicDebtsSubScreen
import com.example.ui.screens.AcademicDischargeSubScreen
import com.example.ui.screens.AppLockOverlayScreen
import com.example.ui.screens.EstimatedAverageSubScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.GradesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ServerContractAuditSubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TranscriptsScreen
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.DarajaAuroraTheme
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeCoral
import com.example.ui.theme.LocalDarajaStrings
import com.example.viewmodel.BannerNotice
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState
import com.example.viewmodel.DarajaViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: DarajaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Catch any uncaught main-thread exceptions and route them into the visible Global ErrorBoundary
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                viewModel.recordGlobalErrorBoundary(
                    step = "UI rendering / main thread",
                    throwable = throwable
                )
            } catch (_: Exception) {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }

        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            // Apply FLAG_SECURE only when explicitly enabled in Settings so streaming emulators
            // never render a black surface after login.
            LaunchedEffect(uiState.screenshotProtectionEnabled) {
                if (uiState.screenshotProtectionEnabled) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                        Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            DarajaAuroraTheme(
                darkTheme = uiState.isDarkTheme,
                language = uiState.language
            ) {
                DarajaRootApp(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
fun DarajaRootApp(
    uiState: DarajaUiState,
    viewModel: DarajaViewModel
) {
    var selectedTab by rememberSaveable { mutableStateOf(DarajaTab.HOME) }
    val scrollState = rememberScrollState()
    var previousScrollOffset by remember { mutableIntStateOf(0) }

    val isScrollingDown by remember {
        derivedStateOf {
            val current = scrollState.value
            val down = current > previousScrollOffset + 12 && current > 40
            previousScrollOffset = current
            down
        }
    }

    AuroraBackground {
        val boundaryError = uiState.globalErrorBoundaryMessage
        when {
            boundaryError != null -> {
                GlobalErrorBoundaryScreen(
                    diagnosticMessage = boundaryError,
                    onRetrySync = {
                        viewModel.clearGlobalErrorBoundary()
                        if (uiState.isLoggedIn) {
                            viewModel.refreshAllOfficialData(false)
                        }
                    },
                    onSignOutAndReset = viewModel::wipeAllDataAndLogout
                )
            }

            uiState.isAppLocked -> {
                AppLockOverlayScreen(
                    onUnlockWithPin = viewModel::unlockWithPin,
                    onWipeAndLogout = viewModel::wipeAllDataAndLogout
                )
            }

            uiState.activeSubScreen == DarajaSubScreen.SERVER_CONTRACT_AUDIT -> {
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    ServerContractAuditSubScreen(
                        onBack = viewModel::closeSubScreen,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }
            }

            !uiState.isLoggedIn -> {
                LoginScreen(
                    uiState = uiState,
                    onLogin = viewModel::login,
                    onSelectLanguage = viewModel::setLanguage,
                    onToggleTheme = viewModel::setDarkTheme,
                    onOpenContractAudit = {
                        viewModel.openSubScreen(DarajaSubScreen.SERVER_CONTRACT_AUDIT)
                    }
                )
            }

            else -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        ) {
                            if (uiState.isLoading) {
                                LinearProgressIndicator(
                                    color = AuroraCyan,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp)
                                        .testTag("sync_progress_indicator")
                                )
                            }

                            // Active Banner Notice (StepFailure, SchemaMismatch, ServerDown, UnverifiedFeature, etc.)
                            val activeNotice = uiState.activeBannerNotice
                            if (activeNotice != null) {
                                ActiveNoticeBanner(
                                    notice = activeNotice,
                                    onDismiss = viewModel::dismissBannerNotice
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            // Direct deterministic screen rendering (never relies on initial opacity 0 animations)
                            when (uiState.activeSubScreen) {
                                DarajaSubScreen.ESTIMATED_AVERAGE -> {
                                    EstimatedAverageSubScreen(
                                        uiState = uiState,
                                        onBack = viewModel::closeSubScreen
                                    )
                                }

                                DarajaSubScreen.ACADEMIC_DEBTS -> {
                                    AcademicDebtsSubScreen(
                                        uiState = uiState,
                                        onBack = viewModel::closeSubScreen
                                    )
                                }

                                DarajaSubScreen.ACADEMIC_DISCHARGE -> {
                                    AcademicDischargeSubScreen(
                                        uiState = uiState,
                                        onBack = viewModel::closeSubScreen
                                    )
                                }

                                DarajaSubScreen.SERVER_CONTRACT_AUDIT -> {
                                    ServerContractAuditSubScreen(
                                        onBack = viewModel::closeSubScreen
                                    )
                                }

                                DarajaSubScreen.NONE -> {
                                    when (selectedTab) {
                                        DarajaTab.HOME -> HomeScreen(
                                            uiState = uiState,
                                            onSelectEnrollment = viewModel::selectEnrollment,
                                            onRefresh = { viewModel.refreshAllOfficialData(false) },
                                            onOpenSubScreen = viewModel::openSubScreen,
                                            onNavigateTab = { selectedTab = it }
                                        )

                                        DarajaTab.GRADES -> GradesScreen(
                                            uiState = uiState,
                                            onRefresh = { viewModel.refreshAllOfficialData(false) },
                                            onOpenSubScreen = viewModel::openSubScreen
                                        )

                                        DarajaTab.EXAMS -> ExamsScreen(
                                            uiState = uiState,
                                            onRefresh = { viewModel.refreshAllOfficialData(false) },
                                            onTriggerUnverifiedExamSchedule = viewModel::attemptExamRoomScheduleFetch
                                        )

                                        DarajaTab.TRANSCRIPTS -> TranscriptsScreen(
                                            uiState = uiState,
                                            onRefresh = { viewModel.refreshAllOfficialData(false) },
                                            onAttemptPdfDownload = viewModel::attemptTranscriptPdfDownload
                                        )

                                        DarajaTab.SETTINGS -> SettingsScreen(
                                            uiState = uiState,
                                            onSelectLanguage = viewModel::setLanguage,
                                            onToggleTheme = viewModel::setDarkTheme,
                                            onConfigurePin = viewModel::configurePinLock,
                                            onDisablePin = viewModel::disablePinLock,
                                            onToggleScreenshotProtection = viewModel::setScreenshotProtectionEnabled,
                                            onToggleNotifications = viewModel::setNotificationsEnabled,
                                            onCheckGradesNow = viewModel::triggerManualGradeCheck,
                                            onOpenSubScreen = viewModel::openSubScreen,
                                            onWipeAndLogout = viewModel::wipeAllDataAndLogout
                                        )
                                    }
                                }
                            }

                            // Generous bottom padding so nothing is hidden behind the Floating Glass Bottom Nav
                            Spacer(modifier = Modifier.height(112.dp))
                        }
                    }

                    // Detached Floating Glass Bottom Nav
                    FloatingGlassBottomNav(
                        selectedTab = selectedTab,
                        onSelectTab = { newTab ->
                            viewModel.closeSubScreen()
                            selectedTab = newTab
                        },
                        isScrollingDown = isScrollingDown,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveNoticeBanner(
    notice: BannerNotice,
    onDismiss: () -> Unit
) {
    val strings = LocalDarajaStrings.current
    var showTechDetails by rememberSaveable(notice.hashCode()) { mutableStateOf(false) }

    val (text, color) = when (notice) {
        is BannerNotice.ClassifiedFailure -> notice.userMessage to GradeCoral
        is BannerNotice.StepFailure -> "Login OK → ${notice.stepSummary}" to GradeCoral
        is BannerNotice.SchemaMismatch ->
            "Login OK → loading ${notice.endpoint} failed: ${strings.schemaValidationError}" to GradeCoral
        is BannerNotice.UnverifiedFeature -> "NotConfiguredError (${notice.featureName}): ${notice.message}" to GradeAmber
        is BannerNotice.ServerDown -> "Login OK → ${strings.serverDownError}" to GradeAmber
        is BannerNotice.NoNetwork -> "Login OK → ${strings.noNetworkError}" to GradeAmber
        is BannerNotice.SessionExpired -> strings.sessionExpiredError to GradeCoral
        is BannerNotice.WrongCredentials -> strings.wrongCredentialsError to GradeCoral
    }

    val techDetails = when (notice) {
        is BannerNotice.ClassifiedFailure -> notice.technicalDetails
        is BannerNotice.StepFailure -> notice.technicalDetails
        else -> null
    }

    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_notice_banner")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = color,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (techDetails != null) {
                androidx.compose.material3.OutlinedButton(
                    onClick = { showTechDetails = !showTechDetails },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_technical_details_button")
                ) {
                    Text(
                        text = if (showTechDetails) "Hide Technical details" else "Technical details",
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraCyan
                    )
                }

                if (showTechDetails) {
                    Surface(
                        color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = techDetails.formatMultiLineReport(),
                            style = com.example.ui.theme.TabularGradeTextStyle,
                            color = AuroraCyan,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
