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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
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
import com.example.ui.screens.MealsScreen
import com.example.ui.screens.ServerContractAuditSubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudentCardScreen
import com.example.ui.screens.TranscriptsScreen
import com.example.ui.screens.TransportScreen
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

            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !uiState.isDarkTheme
                controller.isAppearanceLightNavigationBars = !uiState.isDarkTheme
            }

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
                        .padding(16.dp)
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
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        ) {
                            if (uiState.isLoading) {
                                LinearProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                        .testTag("sync_progress_indicator")
                                )
                            }

                            val activeNotice = uiState.activeBannerNotice
                            if (activeNotice != null) {
                                ActiveNoticeBanner(
                                    notice = activeNotice,
                                    onRetry = {
                                        viewModel.dismissBannerNotice()
                                        viewModel.refreshAllOfficialData(false)
                                    },
                                    onDismiss = viewModel::dismissBannerNotice
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            when (uiState.activeSubScreen) {
                                DarajaSubScreen.STUDENT_CARD -> {
                                    StudentCardScreen(
                                        uiState = uiState,
                                        onBack = viewModel::closeSubScreen
                                    )
                                }

                                DarajaSubScreen.MEALS -> {
                                    MealsScreen(
                                        uiState = uiState,
                                        onBack = viewModel::closeSubScreen,
                                        onLoadMeals = viewModel::loadMealsData,
                                        onReserveMeals = viewModel::reserveMeals,
                                        onCancelMeal = viewModel::cancelMealReservation,
                                        onClearFeedback = viewModel::clearMealFeedback,
                                        onUpdateAutoBookConfig = viewModel::updateMealAutoBookConfig,
                                        onRunAutoBookNow = viewModel::runAutoBookMealsNow
                                    )
                                }

                                DarajaSubScreen.TRANSPORT -> {
                                    TransportScreen(
                                        uiState = uiState,
                                        onBack = viewModel::closeSubScreen,
                                        onSearchLines = viewModel::searchBusLines,
                                        onAutoSuggestWilaya = viewModel::autoSuggestBusByWilaya,
                                        onLocateAndLoadAll = viewModel::locateUserAndLoadAllBusLines,
                                        onLocationPermissionDenied = viewModel::setLocationPermissionDenied,
                                        onSelectLine = viewModel::selectBusLine,
                                        onToggleFavorite = viewModel::toggleFavoriteBusLine
                                    )
                                }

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
                                            onOpenSubScreen = viewModel::openSubScreen,
                                            onSubmitAppeal = viewModel::submitGradeAppeal,
                                            onClearAppealFeedback = viewModel::clearAppealFeedback
                                        )

                                        DarajaTab.EXAMS -> ExamsScreen(
                                            uiState = uiState,
                                            onRefresh = { viewModel.refreshAllOfficialData(false) },
                                            onTriggerUnverifiedExamSchedule = viewModel::refreshExamSchedule
                                        )

                                        DarajaTab.TRANSCRIPTS -> TranscriptsScreen(
                                            uiState = uiState,
                                            onRefresh = { viewModel.refreshAllOfficialData(false) },
                                            onAttemptPdfDownload = viewModel::attemptTranscriptPdfDownload,
                                            onOpenSubScreen = viewModel::openSubScreen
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
                            Spacer(modifier = Modifier.height(120.dp))
                        }
                    }

                    // Detached Floating Glass Bottom Nav (kept as is)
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
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalDarajaStrings.current

    val (text, color) = when (notice) {
        is BannerNotice.ClassifiedFailure -> strings.serverDownError to GradeCoral
        is BannerNotice.StepFailure -> strings.serverDownError to GradeCoral
        is BannerNotice.SchemaMismatch -> strings.schemaValidationError to GradeCoral
        is BannerNotice.UnverifiedFeature -> strings.notPublishedYet to GradeAmber
        is BannerNotice.ServerDown -> strings.serverDownError to GradeAmber
        is BannerNotice.NoNetwork -> strings.noNetworkError to GradeAmber
        is BannerNotice.SessionExpired -> strings.sessionExpiredError to GradeCoral
        is BannerNotice.WrongCredentials -> strings.wrongCredentialsError to GradeCoral
    }

    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_notice_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = color,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
                modifier = Modifier.testTag("banner_retry_button")
            ) {
                Text(
                    text = strings.retryButton,
                    style = MaterialTheme.typography.bodySmall,
                    color = color
                )
            }
            IconButton(
                onClick = onDismiss
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = strings.retryButton,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
