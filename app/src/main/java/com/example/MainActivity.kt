package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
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
import com.example.i18n.AppLanguage
import com.example.ui.components.AuroraBackground
import com.example.ui.components.DarajaLanguageTransitionOverlay
import com.example.ui.components.DarajaSlowNetworkLoader
import com.example.ui.components.DarajaSplashScreen
import com.example.ui.components.DarajaTab
import com.example.ui.components.DarajaTopHeaderBar
import com.example.ui.components.FloatingGlassBottomNav
import com.example.ui.components.GlobalErrorBoundaryScreen
import kotlinx.coroutines.delay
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
import com.example.ui.screens.TimetableScreen
import com.example.ui.screens.TransportScreen
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DarajaAuroraTheme
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MatteCardBorder
import com.example.ui.theme.MatteDarkBorder
import com.example.ui.theme.MatteDarkTinted
import com.example.ui.theme.MatteTintedSurface
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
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
            val systemDark = isSystemInDarkTheme()
            val effectiveDark = when (uiState.themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !effectiveDark
                controller.isAppearanceLightNavigationBars = !effectiveDark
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
                darkTheme = effectiveDark,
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
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var showSlowLoaderPreview by remember { mutableStateOf(false) }
    var langOverlayVisible by remember { mutableStateOf(false) }
    var langOverlayTarget by remember { mutableStateOf(uiState.language) }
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

    LaunchedEffect(langOverlayVisible, langOverlayTarget) {
        if (langOverlayVisible) {
            delay(650)
            langOverlayVisible = false
        }
    }

    val handleSelectLanguage: (AppLanguage) -> Unit = { newLang ->
        if (newLang != uiState.language) {
            langOverlayTarget = newLang
            langOverlayVisible = true
            viewModel.setLanguage(newLang)
        }
    }

    AuroraBackground {
        val boundaryError = uiState.globalErrorBoundaryMessage
        when {
            showSplash && boundaryError == null -> {
                DarajaSplashScreen(onFinished = { showSplash = false })
            }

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
                    onSelectLanguage = handleSelectLanguage,
                    onToggleTheme = viewModel::setDarkTheme,
                    onReplaySplash = { showSplash = true },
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
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        ) {
                            DarajaTopHeaderBar(
                                isOnline = !uiState.isStaleOffline,
                                isSyncing = uiState.isLoading
                            )

                            if (uiState.isLoading) {
                                LinearProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = if (uiState.isDarkTheme) MatteDarkTinted else MatteTintedSurface,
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
                                            onTriggerUnverifiedExamSchedule = viewModel::refreshExamSchedule,
                                            onOpenAppeals = { selectedTab = DarajaTab.GRADES }
                                        )

                                        DarajaTab.TIMETABLE -> TimetableScreen(
                                            uiState = uiState,
                                            onRefresh = { viewModel.refreshAllOfficialData(false) }
                                        )

                                        DarajaTab.SETTINGS -> SettingsScreen(
                                            uiState = uiState,
                                            onSelectLanguage = handleSelectLanguage,
                                            onToggleTheme = viewModel::setDarkTheme,
                                            onSelectThemeMode = viewModel::setThemeMode,
                                            onConfigurePin = viewModel::configurePinLock,
                                            onDisablePin = viewModel::disablePinLock,
                                            onToggleScreenshotProtection = viewModel::setScreenshotProtectionEnabled,
                                            onToggleNotifications = viewModel::setNotificationsEnabled,
                                            onCheckGradesNow = viewModel::triggerManualGradeCheck,
                                            onOpenSubScreen = viewModel::openSubScreen,
                                            onReplaySplash = { showSplash = true },
                                            onPreviewLoader = { showSlowLoaderPreview = true },
                                            onWipeAndLogout = viewModel::wipeAllDataAndLogout
                                        )
                                    }
                                }
                            }

                            // Generous bottom padding so nothing is hidden behind the Floating Liquid-Glass Nav
                            Spacer(modifier = Modifier.height(128.dp))
                        }
                    }

                    // Detached Frosted Liquid-Glass Bottom Nav (fixed physical LTR order)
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

        // Global Language-Switch Transition Overlay (AR / FR / EN)
        DarajaLanguageTransitionOverlay(
            visible = langOverlayVisible,
            targetLanguage = langOverlayTarget
        )

        // Branded Slow-Network Wave Loader ("موجة الدرجات") preview / dialog
        DarajaSlowNetworkLoader(
            visible = showSlowLoaderPreview,
            onDismiss = { showSlowLoaderPreview = false }
        )
    }
}

@Composable
private fun ActiveNoticeBanner(
    notice: BannerNotice,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalDarajaStrings.current
    val isDark = LocalIsDarkTheme.current
    val borderColor = if (isDark) MatteDarkBorder else MatteCardBorder

    val (text, isError) = when (notice) {
        is BannerNotice.ClassifiedFailure -> strings.serverDownError to true
        is BannerNotice.StepFailure -> strings.serverDownError to true
        is BannerNotice.SchemaMismatch -> strings.schemaValidationError to true
        is BannerNotice.UnverifiedFeature -> strings.notPublishedYet to false
        is BannerNotice.ServerDown -> strings.serverDownError to false
        is BannerNotice.NoNetwork -> strings.noNetworkError to false
        is BannerNotice.SessionExpired -> strings.sessionExpiredError to true
        is BannerNotice.WrongCredentials -> strings.wrongCredentialsError to true
    }

    val fgColor = if (isError) {
        if (isDark) Color(0xFFE58288) else StatusErrorFg
    } else {
        if (isDark) Color(0xFFE8A472) else StatusWarningFg
    }
    val bgColor = if (isError) {
        if (isDark) Color(0xFF3C1A1E) else StatusErrorBg
    } else {
        if (isDark) Color(0xFF3A281A) else StatusWarningBg
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_notice_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = fgColor,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, fgColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = fgColor),
                modifier = Modifier.testTag("banner_retry_button")
            ) {
                Text(
                    text = strings.retryButton,
                    style = MaterialTheme.typography.bodySmall,
                    color = fgColor
                )
            }
            IconButton(
                onClick = onDismiss
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.retryButton,
                    tint = fgColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
